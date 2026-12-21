package madlang;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * MadLang -> RV32I code generator.
 *
 * Design notes:
 * - Expression results are placed in a0.
 * - Arguments use a register-first calling convention: a0-a7 first,
 *   overflow args on the stack.
 * - Each function saves/restores s0 and ra.
 * - Nested functions use one hidden static-link argument (first physical arg).
 *
 * Target memory map (552 core, data memory in stall_mem_tb.v = 4 KiB):
 *   0x000 - 0x0FF  input() buffer, preloaded by the testbench (64 words)
 *   0x100          output() port: the testbench prints every word stored here
 *   ...  - 0xFFF   stack, sp starts at 0x1000 and grows down
 * Instruction memory is separate; programs are loaded at address 0.
 */
final class CodeGenerator {

    // Memory map constants. Keep in sync with 552-RV32I/tb/stall_mem_tb.v.
    private static final int INPUT_BASE = 0x000;
    private static final int INPUT_WORDS = 64;
    private static final int OUTPUT_ADDR = 0x100;
    private static final int STACK_TOP = 0x1000;

    private static final class FunctionInfo {
        final Stmt.Function ast;
        final FunctionInfo parent;
        final String label;

        FrameLayout frame;

        // Environment visible at the function definition site (lexical scoping).
        Map<String, VarRef> outerVars = Map.of();
        Map<String, Callable> outerFns = Map.of();

        FunctionInfo(Stmt.Function ast, FunctionInfo parent, String label) {
            this.ast = ast;
            this.parent = parent;
            this.label = label;
        }

        boolean hasStaticLink() {
            return parent != null;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private sealed interface Callable permits UserCallable, BuiltinCallable {
        String label();

        boolean hasStaticLink();

        int visibleArity();

        /** The lexical parent frame that the static-link should point to, or null. */
        FunctionInfo staticLinkParent();
    }

    private record UserCallable(FunctionInfo fn) implements Callable {
        @Override
        public String label() {
            return fn.label;
        }

        @Override
        public boolean hasStaticLink() {
            return fn.hasStaticLink();
        }

        @Override
        public int visibleArity() {
            return fn.ast.params.size();
        }

        @Override
        public FunctionInfo staticLinkParent() {
            return fn.parent;
        }
    }

    /** input() and output(x): runtime stubs emitted by this generator, never nested. */
    private record BuiltinCallable(String label, int visibleArity) implements Callable {
        @Override
        public boolean hasStaticLink() {
            return false;
        }

        @Override
        public FunctionInfo staticLinkParent() {
            return null;
        }
    }

    private static final BuiltinCallable INPUT_BUILTIN = new BuiltinCallable("input", 0);
    private static final BuiltinCallable OUTPUT_BUILTIN = new BuiltinCallable("output", 1);

    // Set while function bodies are emitted, so only the runtime code a program uses is emitted.
    private boolean usesInput;
    private boolean usesOutput;
    private boolean usesMul;
    private boolean usesDiv;
    private boolean usesRem;

    private static final class FrameLayout {
        final FunctionInfo fn;
        final IdentityHashMap<Stmt.Var, Integer> localOffsets = new IdentityHashMap<>();
        final int paramCount;
        final int hiddenSlotCount;
        final int paramBaseOffset;
        final int localBaseOffset;
        final int frameSize;

        FrameLayout(FunctionInfo fn, int localCount) {
            this.fn = fn;
            this.paramCount = fn.ast.params.size();
            this.hiddenSlotCount = fn.hasStaticLink() ? 1 : 0;
            this.paramBaseOffset = 8 + (hiddenSlotCount * 4);
            this.localBaseOffset = paramBaseOffset + (paramCount * 4);
            this.frameSize = localBaseOffset + (localCount * 4);
        }

        int staticLinkOffset() {
            if (!fn.hasStaticLink()) {
                throw new IllegalStateException("staticLinkOffset called on top-level function");
            }
            return 8;
        }

        int paramOffset(int visibleIndex) {
            if (visibleIndex < 0 || visibleIndex >= paramCount) {
                throw new IllegalArgumentException("visibleIndex out of range: " + visibleIndex);
            }
            return paramBaseOffset + (visibleIndex * 4);
        }

        int physicalArgIndexForVisibleParam(int visibleIndex) {
            return hiddenSlotCount + visibleIndex;
        }

        int stackArgOffset(int physicalArgIndex) {
            if (physicalArgIndex < 8) {
                throw new IllegalArgumentException("physicalArgIndex is register-passed: " + physicalArgIndex);
            }
            return frameSize + ((physicalArgIndex - 8) * 4);
        }

        int localOffsetFor(Stmt.Var decl) {
            Integer off = localOffsets.get(decl);
            if (off == null) {
                throw new IllegalStateException("missing local offset for decl " + decl.name);
            }
            return off;
        }
    }

    private sealed interface VarRef permits LocalVar, ParamVar, OuterVar {
        String name();

        FunctionInfo declaredIn();

        void loadIntoA0(MipsEmitter out, FunctionInfo currentFn);

        void storeFromA0(MipsEmitter out, FunctionInfo currentFn);
    }

    private record LocalVar(String name, FunctionInfo declaredIn, int offsetFromS0) implements VarRef {
        @Override
        public void loadIntoA0(MipsEmitter out, FunctionInfo currentFn) {
            out.instr("lw   a0, " + offsetFromS0 + "(s0)");
        }

        @Override
        public void storeFromA0(MipsEmitter out, FunctionInfo currentFn) {
            out.instr("sw   a0, " + offsetFromS0 + "(s0)");
        }
    }

    private record ParamVar(String name, FunctionInfo declaredIn, int offsetFromS0) implements VarRef {
        @Override
        public void loadIntoA0(MipsEmitter out, FunctionInfo currentFn) {
            out.instr("lw   a0, " + offsetFromS0 + "(s0)");
        }

        @Override
        public void storeFromA0(MipsEmitter out, FunctionInfo currentFn) {
            out.instr("sw   a0, " + offsetFromS0 + "(s0)");
        }
    }

    /** A variable declared in an outer lexical frame, accessed via static links. */
    private record OuterVar(String name, FunctionInfo declaredIn, int offsetFromDeclS0) implements VarRef {
        @Override
        public void loadIntoA0(MipsEmitter out, FunctionInfo currentFn) {
            String baseReg = loadDeclaringFramePointerIntoT0(out, currentFn);
            out.instr("lw   a0, " + offsetFromDeclS0 + "(" + baseReg + ")");
        }

        @Override
        public void storeFromA0(MipsEmitter out, FunctionInfo currentFn) {
            String baseReg = loadDeclaringFramePointerIntoT0(out, currentFn);
            out.instr("sw   a0, " + offsetFromDeclS0 + "(" + baseReg + ")");
        }

        private String loadDeclaringFramePointerIntoT0(MipsEmitter out, FunctionInfo currentFn) {
            FunctionInfo cursorFn = currentFn;
            out.instr("add  t0, s0, zero");

            while (cursorFn != null && cursorFn != declaredIn) {
                if (!cursorFn.hasStaticLink()) {
                    throw new IllegalStateException(
                            "attempting to follow static link past top-level frame while resolving '" + name + "'");
                }
                int slOff = cursorFn.frame.staticLinkOffset();
                out.instr("lw   t0, " + slOff + "(t0)");
                cursorFn = cursorFn.parent;
            }

            if (cursorFn != declaredIn) {
                throw new IllegalStateException(
                        "could not reach declaring frame for '" + name + "' from " + currentFn.label);
            }

            return "t0";
        }
    }

    private static final class Scope {
        final Scope enclosing;
        final Map<String, VarRef> vars = new HashMap<>();
        final Map<String, Callable> fns = new HashMap<>();

        Scope(Scope enclosing) {
            this.enclosing = enclosing;
        }

        VarRef lookupVar(String name) {
            if (vars.containsKey(name)) {
                return vars.get(name);
            }
            return enclosing != null ? enclosing.lookupVar(name) : null;
        }

        Callable lookupFn(String name) {
            if (fns.containsKey(name)) {
                return fns.get(name);
            }
            return enclosing != null ? enclosing.lookupFn(name) : null;
        }
    }

    private static final class LabelFactory {
        private int next = 0;

        String fresh(String prefix) {
            return prefix + "_L" + (next++);
        }
    }

    private final LabelFactory labels = new LabelFactory();

    String generate(List<Stmt> program) {
        BuiltProgram built = buildProgram(program);

        for (FunctionInfo fn : built.allFunctions) {
            fn.frame = computeFrameLayout(fn);
        }

        resolveOuterEnvironments(built);

        MipsEmitter out = new MipsEmitter();
        out.directive("        .text");

        if (built.entryCallable == null) {
            throw new IllegalStateException("program has no entrypoint 'main'");
        }

        // The core starts executing at address 0, so _start must be the first code emitted.
        emitStart(out, built.entryCallable);
        out.blankLine();

        for (FunctionInfo fn : built.allFunctions) {
            out.directive("        .globl " + fn.label);
            emitFunction(out, built, fn);
            out.blankLine();
        }

        if (usesInput) {
            emitInputBuiltin(out);
            out.blankLine();
        }
        if (usesOutput) {
            emitOutputBuiltin(out);
            out.blankLine();
        }
        if (usesMul) {
            emitMulHelper(out);
            out.blankLine();
        }
        if (usesDiv) {
            emitDivHelper(out);
            out.blankLine();
        }
        if (usesRem) {
            emitRemHelper(out);
        }

        return out.toString();
    }

    /** Sets up the stack and input pointer, runs main, then halts the core with ebreak. */
    private void emitStart(MipsEmitter out, Callable entry) {
        out.directive("        .globl _start");
        out.label("_start");
        emitLoadImm(out, "sp", STACK_TOP);
        emitLoadImm(out, "s1", INPUT_BASE); // s1 = next input() word; nothing else uses s1
        out.instr("jal  ra, " + entry.label());
        out.instr("ebreak");
    }

    /** input(): returns the next preloaded word. The testbench supplies at most INPUT_WORDS of them. */
    private void emitInputBuiltin(MipsEmitter out) {
        out.directive("        .globl " + INPUT_BUILTIN.label());
        out.label(INPUT_BUILTIN.label());
        out.instr("lw   a0, 0(s1)");
        out.instr("addi s1, s1, 4");
        out.instr("jalr zero, 0(ra)");
    }

    /**
     * output(x): stores x (in a0) to OUTPUT_ADDR, where the testbench reports it. Clobbers only t0;
     * callers never keep values in temporaries across a call (see exprMayCall).
     */
    private void emitOutputBuiltin(MipsEmitter out) {
        out.directive("        .globl " + OUTPUT_BUILTIN.label());
        out.label(OUTPUT_BUILTIN.label());
        emitLoadImm(out, "t0", OUTPUT_ADDR);
        out.instr("sw   a0, 0(t0)");
        out.instr("jalr zero, 0(ra)");
    }

    private static final class BuiltProgram {
        final List<Stmt> topLevel;
        final List<FunctionInfo> allFunctions;
        final Map<Stmt.Function, FunctionInfo> fnByAst;
        final Callable entryCallable;

        BuiltProgram(List<Stmt> topLevel, List<FunctionInfo> allFunctions, Map<Stmt.Function, FunctionInfo> fnByAst,
                Callable entryCallable) {
            this.topLevel = topLevel;
            this.allFunctions = allFunctions;
            this.fnByAst = fnByAst;
            this.entryCallable = entryCallable;
        }
    }

    private BuiltProgram buildProgram(List<Stmt> program) {
        Map<Stmt.Function, FunctionInfo> fnByAst = new IdentityHashMap<>();
        List<FunctionInfo> all = new ArrayList<>();
        Map<String, Integer> globalCounts = new HashMap<>();

        for (Stmt stmt : program) {
            if (stmt instanceof Stmt.Function fn) {
                String label = mangle(null, fn.name, globalCounts);
                FunctionInfo info = new FunctionInfo(fn, null, label);
                fnByAst.put(fn, info);
                all.add(info);
                collectNestedFunctions(info, fnByAst, all);
            }
        }

        Callable entry = null;
        for (FunctionInfo fn : all) {
            if (fn.parent == null && fn.ast.name.equals("main")) {
                entry = new UserCallable(fn);
                break;
            }
        }

        return new BuiltProgram(program, all, fnByAst, entry);
    }

    private void collectNestedFunctions(FunctionInfo parent, Map<Stmt.Function, FunctionInfo> fnByAst,
            List<FunctionInfo> all) {
        Map<String, Integer> counts = new HashMap<>();
        for (Stmt stmt : parent.ast.body) {
            collectNestedFunctionsInStmt(parent, stmt, counts, fnByAst, all);
        }
    }

    private void collectNestedFunctionsInStmt(
            FunctionInfo parent,
            Stmt stmt,
            Map<String, Integer> siblingCounts,
            Map<Stmt.Function, FunctionInfo> fnByAst,
            List<FunctionInfo> all) {

        if (stmt instanceof Stmt.Function fn) {
            String label = mangle(parent.label, fn.name, siblingCounts);
            FunctionInfo child = new FunctionInfo(fn, parent, label);
            fnByAst.put(fn, child);
            all.add(child);
            collectNestedFunctions(child, fnByAst, all);
            return;
        }

        if (stmt instanceof Stmt.Block b) {
            for (Stmt s : b.statements) {
                collectNestedFunctionsInStmt(parent, s, siblingCounts, fnByAst, all);
            }
        } else if (stmt instanceof Stmt.If i) {
            collectNestedFunctionsInStmt(parent, i.thenBranch, siblingCounts, fnByAst, all);
            if (i.elseBranch != null) {
                collectNestedFunctionsInStmt(parent, i.elseBranch, siblingCounts, fnByAst, all);
            }
        } else if (stmt instanceof Stmt.While w) {
            collectNestedFunctionsInStmt(parent, w.body, siblingCounts, fnByAst, all);
        }
    }

    private String mangle(String parentLabel, String name, Map<String, Integer> counts) {
        int n = counts.getOrDefault(name, 0);
        counts.put(name, n + 1);

        if (parentLabel == null) {
            return name;
        }
        if (n == 0) {
            return parentLabel + "__" + name;
        }
        return parentLabel + "__" + name + "_" + n;
    }

    private FrameLayout computeFrameLayout(FunctionInfo fn) {
        int localCount = countLocals(fn.ast.body);
        FrameLayout frame = new FrameLayout(fn, localCount);
        assignLocalOffsets(frame, fn.ast.body, frame.localBaseOffset);
        return frame;
    }

    private int countLocals(List<Stmt> stmts) {
        int count = 0;
        for (Stmt stmt : stmts) {
            count += countLocalsInStmt(stmt);
        }
        return count;
    }

    private int countLocalsInStmt(Stmt stmt) {
        if (stmt instanceof Stmt.Var) {
            return 1;
        }
        if (stmt instanceof Stmt.Function) {
            return 0;
        }
        if (stmt instanceof Stmt.Block b) {
            return countLocals(b.statements);
        }
        if (stmt instanceof Stmt.If i) {
            return countLocalsInStmt(i.thenBranch) + (i.elseBranch != null ? countLocalsInStmt(i.elseBranch) : 0);
        }
        if (stmt instanceof Stmt.While w) {
            return countLocalsInStmt(w.body);
        }
        return 0;
    }

    private int assignLocalOffsets(FrameLayout frame, List<Stmt> stmts, int nextOffset) {
        int offset = nextOffset;
        for (Stmt stmt : stmts) {
            offset = assignLocalOffsetsInStmt(frame, stmt, offset);
        }
        return offset;
    }

    private int assignLocalOffsetsInStmt(FrameLayout frame, Stmt stmt, int nextOffset) {
        int offset = nextOffset;

        if (stmt instanceof Stmt.Var v) {
            frame.localOffsets.put(v, offset);
            return offset + 4;
        }

        if (stmt instanceof Stmt.Function) {
            return offset;
        }

        if (stmt instanceof Stmt.Block b) {
            return assignLocalOffsets(frame, b.statements, offset);
        }

        if (stmt instanceof Stmt.If i) {
            offset = assignLocalOffsetsInStmt(frame, i.thenBranch, offset);
            if (i.elseBranch != null) {
                offset = assignLocalOffsetsInStmt(frame, i.elseBranch, offset);
            }
            return offset;
        }

        if (stmt instanceof Stmt.While w) {
            return assignLocalOffsetsInStmt(frame, w.body, offset);
        }

        return offset;
    }

    private void resolveOuterEnvironments(BuiltProgram built) {
        Scope global = new Scope(null);

        for (Stmt stmt : built.topLevel) {
            if (stmt instanceof Stmt.Function fnStmt) {
                FunctionInfo fn = built.fnByAst.get(fnStmt);
                Objects.requireNonNull(fn, "missing FunctionInfo");

                fn.outerVars = snapshotVars(global);
                fn.outerFns = snapshotFns(global);

                global.fns.put(fnStmt.name, new UserCallable(fn));
                resolveFunctionBodyEnvironments(built, fn, global);
            }
        }
    }

    private void resolveFunctionBodyEnvironments(BuiltProgram built, FunctionInfo fn, Scope outerScopeAtDefinition) {
        Scope fnScope = new Scope(outerScopeAtDefinition);
        fnScope.fns.put(fn.ast.name, new UserCallable(fn));

        for (int i = 0; i < fn.ast.params.size(); i++) {
            Stmt.Parameter p = fn.ast.params.get(i);
            fnScope.vars.put(p.name(), new ParamVar(p.name(), fn, fn.frame.paramOffset(i)));
        }

        resolveStmtListEnvironments(built, fn, fnScope, fn.ast.body);
    }

    private void resolveStmtListEnvironments(BuiltProgram built, FunctionInfo currentFn, Scope scope,
            List<Stmt> stmts) {
        for (Stmt stmt : stmts) {
            resolveStmtEnvironments(built, currentFn, scope, stmt);
        }
    }

    private void resolveStmtEnvironments(BuiltProgram built, FunctionInfo currentFn, Scope scope, Stmt stmt) {
        if (stmt instanceof Stmt.Function fnStmt) {
            FunctionInfo child = built.fnByAst.get(fnStmt);
            Objects.requireNonNull(child, "missing FunctionInfo for nested function");

            child.outerVars = snapshotVars(scope);
            child.outerFns = snapshotFns(scope);

            scope.fns.put(fnStmt.name, new UserCallable(child));
            resolveFunctionBodyEnvironments(built, child, scope);
            return;
        }

        if (stmt instanceof Stmt.Var v) {
            int off = currentFn.frame.localOffsetFor(v);
            scope.vars.put(v.name, new LocalVar(v.name, currentFn, off));
            return;
        }

        if (stmt instanceof Stmt.Block b) {
            Scope inner = new Scope(scope);
            resolveStmtListEnvironments(built, currentFn, inner, b.statements);
            return;
        }

        if (stmt instanceof Stmt.If i) {
            Scope thenScope = new Scope(scope);
            resolveStmtEnvironments(built, currentFn, thenScope, i.thenBranch);
            if (i.elseBranch != null) {
                Scope elseScope = new Scope(scope);
                resolveStmtEnvironments(built, currentFn, elseScope, i.elseBranch);
            }
            return;
        }

        if (stmt instanceof Stmt.While w) {
            Scope bodyScope = new Scope(scope);
            resolveStmtEnvironments(built, currentFn, bodyScope, w.body);
        }
    }

    private Map<String, VarRef> snapshotVars(Scope scope) {
        Map<String, VarRef> snap = new HashMap<>();
        for (Scope s = scope; s != null; s = s.enclosing) {
            for (var e : s.vars.entrySet()) {
                snap.putIfAbsent(e.getKey(), e.getValue());
            }
        }
        return snap;
    }

    private Map<String, Callable> snapshotFns(Scope scope) {
        Map<String, Callable> snap = new HashMap<>();
        for (Scope s = scope; s != null; s = s.enclosing) {
            for (var e : s.fns.entrySet()) {
                snap.putIfAbsent(e.getKey(), e.getValue());
            }
        }
        return snap;
    }

    private void emitFunction(MipsEmitter out, BuiltProgram built, FunctionInfo fn) {
        out.label(fn.label);

        out.instr("addi sp, sp, -" + fn.frame.frameSize);
        out.instr("sw   ra, 0(sp)");
        out.instr("sw   s0, 4(sp)");
        out.instr("add  s0, sp, zero");

        if (fn.hasStaticLink()) {
            out.instr("sw   a0, " + fn.frame.staticLinkOffset() + "(s0)");
        }

        for (int i = 0; i < fn.ast.params.size(); i++) {
            int physicalIndex = fn.frame.physicalArgIndexForVisibleParam(i);
            int destOff = fn.frame.paramOffset(i);
            if (physicalIndex < 8) {
                out.instr("sw   a" + physicalIndex + ", " + destOff + "(s0)");
            } else {
                out.instr("lw   t0, " + fn.frame.stackArgOffset(physicalIndex) + "(s0)");
                out.instr("sw   t0, " + destOff + "(s0)");
            }
        }

        String exitLabel = fn.label + "_exit";
        EmitterContext ctx = new EmitterContext(out, built, fn, exitLabel);
        ctx.emitStmtList(fn.ast.body);

        out.instr("addi a0, zero, 0");
        out.instr("jal  zero, " + exitLabel);

        out.label(exitLabel);
        out.instr("add  sp, s0, zero");
        out.instr("lw   s0, 4(sp)");
        out.instr("lw   ra, 0(sp)");
        out.instr("addi sp, sp, " + fn.frame.frameSize);
        out.instr("jalr zero, 0(ra)");
    }

    private final class EmitterContext implements Expr.Visitor<Void>, Stmt.Visitor<Void> {

        private final BuiltProgram built;
        private final FunctionInfo fn;
        private final String exitLabel;
        private final MipsEmitter out;

        // Expression temporaries. Values here survive calls to the __rv32_* helpers and the
        // input/output stubs, which write only t0, t1 and a0-a4. They do not survive calls to
        // user functions; exprMayCall makes binary expressions spill to the stack around those.
        private final String[] exprTempRegs = { "t2", "t3", "t4", "t5", "t6" };
        private final boolean[] exprTempInUse = new boolean[exprTempRegs.length];

        private Scope scope;

        EmitterContext(MipsEmitter out, BuiltProgram built, FunctionInfo fn, String exitLabel) {
            this.built = built;
            this.fn = fn;
            this.exitLabel = exitLabel;
            this.out = out;

            Scope outer = new Scope(null);
            outer.vars.putAll(fn.outerVars);
            outer.fns.putAll(fn.outerFns);

            this.scope = new Scope(outer);
            this.scope.fns.put(fn.ast.name, new UserCallable(fn));

            for (int i = 0; i < fn.ast.params.size(); i++) {
                Stmt.Parameter p = fn.ast.params.get(i);
                this.scope.vars.put(p.name(), new ParamVar(p.name(), fn, fn.frame.paramOffset(i)));
            }
        }

        void emitStmtList(List<Stmt> stmts) {
            for (Stmt s : stmts) {
                s.accept(this);
            }
        }

        @Override
        public Void visitFunctionStmt(Stmt.Function stmt) {
            FunctionInfo child = built.fnByAst.get(stmt);
            if (child == null) {
                throw new IllegalStateException("missing FunctionInfo for function decl");
            }
            scope.fns.put(stmt.name, new UserCallable(child));
            return null;
        }

        @Override
        public Void visitVarStmt(Stmt.Var stmt) {
            if (stmt.initializer != null) {
                stmt.initializer.accept(this);
            } else {
                emitLoadImm(out, "a0", 0);
            }

            int off = fn.frame.localOffsetFor(stmt);
            out.instr("sw   a0, " + off + "(s0)");

            scope.vars.put(stmt.name, new LocalVar(stmt.name, fn, off));
            return null;
        }

        @Override
        public Void visitAssignStmt(Stmt.Assign stmt) {
            stmt.value.accept(this);
            VarRef ref = resolveVar(stmt.name);
            ref.storeFromA0(out, fn);
            return null;
        }

        @Override
        public Void visitExpressionStmt(Stmt.Expression stmt) {
            stmt.expression.accept(this);
            return null;
        }

        @Override
        public Void visitBlockStmt(Stmt.Block stmt) {
            Scope previous = scope;
            try {
                scope = new Scope(previous);
                emitStmtList(stmt.statements);
            } finally {
                scope = previous;
            }
            return null;
        }

        @Override
        public Void visitIfStmt(Stmt.If stmt) {
            String elseLabel = labels.fresh(fn.label + "_else");
            String endLabel = labels.fresh(fn.label + "_endif");

            stmt.condition.accept(this);
            out.instr("beq  a0, zero, " + elseLabel);

            Scope previous = scope;
            try {
                scope = new Scope(previous);
                stmt.thenBranch.accept(this);
            } finally {
                scope = previous;
            }
            out.instr("jal  zero, " + endLabel);

            out.label(elseLabel);
            if (stmt.elseBranch != null) {
                Scope prev2 = scope;
                try {
                    scope = new Scope(prev2);
                    stmt.elseBranch.accept(this);
                } finally {
                    scope = prev2;
                }
            }
            out.label(endLabel);
            return null;
        }

        @Override
        public Void visitWhileStmt(Stmt.While stmt) {
            String testLabel = labels.fresh(fn.label + "_while_test");
            String endLabel = labels.fresh(fn.label + "_while_end");

            out.label(testLabel);
            stmt.condition.accept(this);
            out.instr("beq  a0, zero, " + endLabel);

            Scope previous = scope;
            try {
                scope = new Scope(previous);
                stmt.body.accept(this);
            } finally {
                scope = previous;
            }

            out.instr("jal  zero, " + testLabel);
            out.label(endLabel);
            return null;
        }

        @Override
        public Void visitReturnStmt(Stmt.Return stmt) {
            if (stmt.value != null) {
                stmt.value.accept(this);
            } else {
                emitLoadImm(out, "a0", 0);
            }
            out.instr("jal  zero, " + exitLabel);
            return null;
        }

        @Override
        public Void visitLiteralExpr(Expr.Literal expr) {
            if (expr.value instanceof Integer i) {
                emitLoadImm(out, "a0", i);
                return null;
            }
            if (expr.value instanceof Boolean b) {
                emitLoadImm(out, "a0", b ? 1 : 0);
                return null;
            }
            throw new IllegalStateException("unsupported literal: " + expr.value);
        }

        @Override
        public Void visitVariableExpr(Expr.Variable expr) {
            resolveVar(expr.name).loadIntoA0(out, fn);
            return null;
        }

        @Override
        public Void visitUnaryExpr(Expr.Unary expr) {
            expr.right.accept(this);
            switch (expr.operator) {
                case MINUS -> out.instr("sub  a0, zero, a0");
                case NOT -> out.instr("sltiu a0, a0, 1");
                default -> throw new IllegalStateException("unsupported unary op: " + expr.operator);
            }
            return null;
        }

        @Override
        public Void visitBinaryExpr(Expr.Binary expr) {
            if (expr.operator == Operator.AND) {
                String falseLabel = labels.fresh(fn.label + "_and_false");
                String endLabel = labels.fresh(fn.label + "_and_end");

                expr.left.accept(this);
                out.instr("beq  a0, zero, " + falseLabel);
                expr.right.accept(this);
                out.instr("beq  a0, zero, " + falseLabel);
                emitLoadImm(out, "a0", 1);
                out.instr("jal  zero, " + endLabel);
                out.label(falseLabel);
                emitLoadImm(out, "a0", 0);
                out.label(endLabel);
                return null;
            }

            if (expr.operator == Operator.OR) {
                String trueLabel = labels.fresh(fn.label + "_or_true");
                String endLabel = labels.fresh(fn.label + "_or_end");

                expr.left.accept(this);
                out.instr("bne  a0, zero, " + trueLabel);
                expr.right.accept(this);
                out.instr("bne  a0, zero, " + trueLabel);
                emitLoadImm(out, "a0", 0);
                out.instr("jal  zero, " + endLabel);
                out.label(trueLabel);
                emitLoadImm(out, "a0", 1);
                out.label(endLabel);
                return null;
            }

            expr.left.accept(this);
            boolean rhsMayCall = exprMayCall(expr.right);

            String leftReg = rhsMayCall ? null : tryAllocExprTemp();
            if (leftReg == null) {
                pushA0();
                expr.right.accept(this);
                popToT0();
                leftReg = "t0";
            } else {
                out.instr("add  " + leftReg + ", a0, zero");
                expr.right.accept(this);
            }

            switch (expr.operator) {
                case PLUS -> out.instr("add  a0, " + leftReg + ", a0");
                case MINUS -> out.instr("sub  a0, " + leftReg + ", a0");
                case MULTIPLY -> {
                    usesMul = true;
                    out.instr("add  a1, a0, zero");
                    out.instr("add  a0, " + leftReg + ", zero");
                    out.instr("jal  ra, __rv32_mul");
                }
                case DIVIDE -> {
                    usesDiv = true;
                    out.instr("add  a1, a0, zero");
                    out.instr("add  a0, " + leftReg + ", zero");
                    out.instr("jal  ra, __rv32_div");
                }
                case MODULO -> {
                    usesRem = true;
                    out.instr("add  a1, a0, zero");
                    out.instr("add  a0, " + leftReg + ", zero");
                    out.instr("jal  ra, __rv32_rem");
                }
                case LESS -> out.instr("slt  a0, " + leftReg + ", a0");
                case GREATER -> out.instr("slt  a0, a0, " + leftReg);
                case LESS_EQUAL -> {
                    out.instr("slt  a0, a0, " + leftReg);
                    out.instr("xori a0, a0, 1");
                }
                case GREATER_EQUAL -> {
                    out.instr("slt  a0, " + leftReg + ", a0");
                    out.instr("xori a0, a0, 1");
                }
                case EQUAL -> {
                    out.instr("sub  t1, " + leftReg + ", a0");
                    out.instr("sltiu a0, t1, 1");
                }
                case NOT_EQUAL -> {
                    out.instr("sub  t1, " + leftReg + ", a0");
                    out.instr("sltu a0, zero, t1");
                }
                default -> throw new IllegalStateException("unsupported binary op: " + expr.operator);
            }

            if (!leftReg.equals("t0")) {
                freeExprTemp(leftReg);
            }
            return null;
        }

        private boolean exprMayCall(Expr expr) {
            if (expr instanceof Expr.Call) {
                return true;
            }
            if (expr instanceof Expr.Literal || expr instanceof Expr.Variable) {
                return false;
            }
            if (expr instanceof Expr.Unary u) {
                return exprMayCall(u.right);
            }
            if (expr instanceof Expr.Binary b) {
                return exprMayCall(b.left) || exprMayCall(b.right);
            }
            throw new IllegalStateException("unknown Expr type: " + expr.getClass().getName());
        }

        private String tryAllocExprTemp() {
            for (int i = 0; i < exprTempRegs.length; i++) {
                if (!exprTempInUse[i]) {
                    exprTempInUse[i] = true;
                    return exprTempRegs[i];
                }
            }
            return null;
        }

        private void freeExprTemp(String reg) {
            for (int i = 0; i < exprTempRegs.length; i++) {
                if (exprTempRegs[i].equals(reg)) {
                    if (!exprTempInUse[i]) {
                        throw new IllegalStateException("double free of temp reg " + reg);
                    }
                    exprTempInUse[i] = false;
                    return;
                }
            }
            throw new IllegalArgumentException("unknown temp reg " + reg);
        }

        @Override
        public Void visitCallExpr(Expr.Call expr) {
            Callable target = resolveFn(expr.name);

            if (expr.arguments.size() != target.visibleArity()) {
                throw new IllegalStateException(
                        "wrong arg count for call to " + expr.name + ": expected " + target.visibleArity() + ", got "
                                + expr.arguments.size());
            }

            int totalPhysicalArgs = expr.arguments.size() + (target.hasStaticLink() ? 1 : 0);
            int reservedBytes = totalPhysicalArgs * 4;
            if (reservedBytes > 0) {
                out.instr("addi sp, sp, -" + reservedBytes);
            }

            int slotIndex = 0;
            if (target.hasStaticLink()) {
                FunctionInfo slParent = target.staticLinkParent();
                if (slParent == null) {
                    throw new IllegalStateException("call target claims static link but has no parent");
                }
                emitStaticLinkPointerTo(slParent);
                out.instr("sw   a0, 0(sp)");
                slotIndex = 1;
            }

            for (Expr arg : expr.arguments) {
                arg.accept(this);
                out.instr("sw   a0, " + (slotIndex * 4) + "(sp)");
                slotIndex++;
            }

            int registerArgs = Math.min(totalPhysicalArgs, 8);
            for (int i = 0; i < registerArgs; i++) {
                out.instr("lw   a" + i + ", " + (i * 4) + "(sp)");
            }

            if (totalPhysicalArgs > 8) {
                out.instr("addi sp, sp, 32");
            }

            out.instr("jal  ra, " + target.label());

            if (totalPhysicalArgs > 8) {
                out.instr("addi sp, sp, -32");
            }

            if (reservedBytes > 0) {
                out.instr("addi sp, sp, " + reservedBytes);
            }

            return null;
        }

        private void emitStaticLinkPointerTo(FunctionInfo slParent) {
            out.instr("add  a0, s0, zero");
            FunctionInfo cursor = fn;
            while (cursor != null && cursor != slParent) {
                if (!cursor.hasStaticLink()) {
                    throw new IllegalStateException(
                            "cannot compute static link to " + slParent.label + " from " + fn.label);
                }
                int slOff = cursor.frame.staticLinkOffset();
                out.instr("lw   a0, " + slOff + "(a0)");
                cursor = cursor.parent;
            }
            if (cursor != slParent) {
                throw new IllegalStateException("failed to reach static-link parent " + slParent.label);
            }
        }

        private void pushA0() {
            out.instr("addi sp, sp, -4");
            out.instr("sw   a0, 0(sp)");
        }

        private void popToT0() {
            out.instr("lw   t0, 0(sp)");
            out.instr("addi sp, sp, 4");
        }

        private VarRef resolveVar(String name) {
            VarRef ref = scope.lookupVar(name);
            if (ref == null) {
                ref = fn.outerVars.get(name);
            }
            if (ref == null) {
                throw new IllegalStateException("unbound variable: " + name);
            }

            if (ref.declaredIn() != fn) {
                if (ref instanceof OuterVar) {
                    return ref;
                }
                if (ref instanceof LocalVar lv) {
                    return new OuterVar(name, lv.declaredIn, lv.offsetFromS0);
                }
                if (ref instanceof ParamVar pv) {
                    return new OuterVar(name, pv.declaredIn, pv.offsetFromS0);
                }
                throw new IllegalStateException("unexpected VarRef kind for outer var: " + ref.getClass().getName());
            }

            return ref;
        }

        private Callable resolveFn(String name) {
            Callable local = scope.lookupFn(name);
            if (local != null) {
                return local;
            }
            Callable outer = fn.outerFns.get(name);
            if (outer != null) {
                return outer;
            }
            // input/output are keywords in the grammar, so user code can never shadow these.
            if (name.equals(INPUT_BUILTIN.label())) {
                usesInput = true;
                return INPUT_BUILTIN;
            }
            if (name.equals(OUTPUT_BUILTIN.label())) {
                usesOutput = true;
                return OUTPUT_BUILTIN;
            }
            throw new IllegalStateException("unbound function: " + name);
        }
    }

    private void emitLoadImm(MipsEmitter out, String reg, int value) {
        if (value >= -2048 && value <= 2047) {
            out.instr("addi " + reg + ", zero, " + value);
            return;
        }

        int upper = (value + 0x800) >>> 12;
        int lower = value - (upper << 12);

        out.instr("lui  " + reg + ", " + upper);
        if (lower != 0) {
            out.instr("addi " + reg + ", " + reg + ", " + lower);
        }
    }

    private void emitMulHelper(MipsEmitter out) {
        out.directive("        .globl __rv32_mul");
        out.label("__rv32_mul");
        out.instr("addi sp, sp, -8");
        out.instr("sw   ra, 0(sp)");
        out.instr("sw   s0, 4(sp)");
        out.instr("add  s0, sp, zero");

        out.instr("add  t0, a0, zero");
        out.instr("add  t1, a1, zero");
        out.instr("addi a2, zero, 0");
        out.instr("xor  a3, t0, t1");

        String mulLeftNeg = labels.fresh("mul_left_neg");
        String mulAfterLeft = labels.fresh("mul_after_left");
        String mulRightNeg = labels.fresh("mul_right_neg");
        String mulAfterRight = labels.fresh("mul_after_right");
        String mulLoop = labels.fresh("mul_loop");
        String mulSkipAdd = labels.fresh("mul_skip_add");
        String mulEndLoop = labels.fresh("mul_end_loop");
        String mulNegate = labels.fresh("mul_negate");
        String mulDone = labels.fresh("mul_done");

        out.instr("blt  t0, zero, " + mulLeftNeg);
        out.instr("jal  zero, " + mulAfterLeft);
        out.label(mulLeftNeg);
        out.instr("sub  t0, zero, t0");
        out.instr("jal  zero, " + mulAfterLeft);
        out.label(mulAfterLeft);

        out.instr("blt  t1, zero, " + mulRightNeg);
        out.instr("jal  zero, " + mulAfterRight);
        out.label(mulRightNeg);
        out.instr("sub  t1, zero, t1");
        out.instr("jal  zero, " + mulAfterRight);
        out.label(mulAfterRight);

        out.label(mulLoop);
        out.instr("beq  t1, zero, " + mulEndLoop);
        out.instr("andi a4, t1, 1");
        out.instr("beq  a4, zero, " + mulSkipAdd);
        out.instr("add  a2, a2, t0");
        out.label(mulSkipAdd);
        out.instr("slli t0, t0, 1");
        out.instr("srli t1, t1, 1");
        out.instr("jal  zero, " + mulLoop);
        out.label(mulEndLoop);

        out.instr("blt  a3, zero, " + mulNegate);
        out.instr("jal  zero, " + mulDone);
        out.label(mulNegate);
        out.instr("sub  a2, zero, a2");
        out.label(mulDone);
        out.instr("add  a0, a2, zero");
        out.instr("add  sp, s0, zero");
        out.instr("lw   s0, 4(sp)");
        out.instr("lw   ra, 0(sp)");
        out.instr("addi sp, sp, 8");
        out.instr("jalr zero, 0(ra)");
    }

    private void emitDivHelper(MipsEmitter out) {
        out.directive("        .globl __rv32_div");
        out.label("__rv32_div");
        out.instr("addi sp, sp, -8");
        out.instr("sw   ra, 0(sp)");
        out.instr("sw   s0, 4(sp)");
        out.instr("add  s0, sp, zero");

        out.instr("beq  a1, zero, __rv32_div_zero");
        out.instr("add  t0, a0, zero");
        out.instr("add  t1, a1, zero");
        out.instr("addi a2, zero, 0");
        out.instr("xor  a3, t0, t1");

        String divLeftNeg = labels.fresh("div_left_neg");
        String divAfterLeft = labels.fresh("div_after_left");
        String divRightNeg = labels.fresh("div_right_neg");
        String divAfterRight = labels.fresh("div_after_right");
        String divLoop = labels.fresh("div_loop");
        String divDone = labels.fresh("div_done");
        String divNegate = labels.fresh("div_negate");

        out.instr("blt  t0, zero, " + divLeftNeg);
        out.instr("jal  zero, " + divAfterLeft);
        out.label(divLeftNeg);
        out.instr("sub  t0, zero, t0");
        out.instr("jal  zero, " + divAfterLeft);
        out.label(divAfterLeft);

        out.instr("blt  t1, zero, " + divRightNeg);
        out.instr("jal  zero, " + divAfterRight);
        out.label(divRightNeg);
        out.instr("sub  t1, zero, t1");
        out.instr("jal  zero, " + divAfterRight);
        out.label(divAfterRight);

        out.label(divLoop);
        out.instr("bltu t0, t1, " + divDone);
        out.instr("sub  t0, t0, t1");
        out.instr("addi a2, a2, 1");
        out.instr("jal  zero, " + divLoop);
        out.label(divDone);
        out.instr("blt  a3, zero, " + divNegate);
        out.instr("jal  zero, __rv32_div_finish");
        out.label(divNegate);
        out.instr("sub  a2, zero, a2");
        out.instr("jal  zero, __rv32_div_finish");

        out.label("__rv32_div_zero");
        out.instr("addi a2, zero, 0");
        out.label("__rv32_div_finish");
        out.instr("add  a0, a2, zero");
        out.instr("add  sp, s0, zero");
        out.instr("lw   s0, 4(sp)");
        out.instr("lw   ra, 0(sp)");
        out.instr("addi sp, sp, 8");
        out.instr("jalr zero, 0(ra)");
    }

    private void emitRemHelper(MipsEmitter out) {
        out.directive("        .globl __rv32_rem");
        out.label("__rv32_rem");
        out.instr("addi sp, sp, -8");
        out.instr("sw   ra, 0(sp)");
        out.instr("sw   s0, 4(sp)");
        out.instr("add  s0, sp, zero");

        out.instr("beq  a1, zero, __rv32_rem_zero");
        out.instr("add  t0, a0, zero");
        out.instr("add  t1, a1, zero");

        String remLeftNeg = labels.fresh("rem_left_neg");
        String remAfterLeft = labels.fresh("rem_after_left");
        String remRightNeg = labels.fresh("rem_right_neg");
        String remAfterRight = labels.fresh("rem_after_right");
        String remLoop = labels.fresh("rem_loop");
        String remDone = labels.fresh("rem_done");

        out.instr("blt  t0, zero, " + remLeftNeg);
        out.instr("jal  zero, " + remAfterLeft);
        out.label(remLeftNeg);
        out.instr("sub  t0, zero, t0");
        out.instr("jal  zero, " + remAfterLeft);
        out.label(remAfterLeft);

        out.instr("blt  t1, zero, " + remRightNeg);
        out.instr("jal  zero, " + remAfterRight);
        out.label(remRightNeg);
        out.instr("sub  t1, zero, t1");
        out.instr("jal  zero, " + remAfterRight);
        out.label(remAfterRight);

        out.label(remLoop);
        out.instr("bltu t0, t1, " + remDone);
        out.instr("sub  t0, t0, t1");
        out.instr("jal  zero, " + remLoop);
        out.label(remDone);
        out.instr("blt  a0, zero, __rv32_rem_negate");
        out.instr("jal  zero, __rv32_rem_finish");
        out.label("__rv32_rem_negate");
        out.instr("sub  t0, zero, t0");
        out.label("__rv32_rem_finish");
        out.instr("add  a0, t0, zero");
        out.instr("add  sp, s0, zero");
        out.instr("lw   s0, 4(sp)");
        out.instr("lw   ra, 0(sp)");
        out.instr("addi sp, sp, 8");
        out.instr("jalr zero, 0(ra)");

        out.label("__rv32_rem_zero");
        out.instr("addi t0, zero, 0");
        out.instr("jal  zero, __rv32_rem_finish");
    }
}
