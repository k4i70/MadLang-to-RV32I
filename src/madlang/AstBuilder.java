package madlang;

import madlang.gen.MadLangBaseVisitor;
import madlang.gen.MadLangParser;

import java.util.ArrayList;
import java.util.List;

/**
 * Walks the ANTLR parse tree produced by MadLangParser and builds an AST
 * made of {@link Stmt} and {@link Expr} nodes that the interpreter can execute.
 *
 * Every created AST node has its {@code line} / {@code col} fields set from the
 * corresponding source token so that the ErrorReporter can produce gcc-style
 * diagnostics (bonus).
 */
class AstBuilder extends MadLangBaseVisitor<Object> {

    // ─── Program ──────────────────────────────────────────────────────────────

    @Override
    @SuppressWarnings("unchecked")
    public List<Stmt> visitProgram(MadLangParser.ProgramContext ctx) {
        List<Stmt> stmts = new ArrayList<>();
        for (MadLangParser.DeclarationContext d : ctx.declaration()) {
            stmts.add(visitDeclaration(d));
        }
        return stmts;
    }

    @Override
    public Stmt visitDeclaration(MadLangParser.DeclarationContext ctx) {
        if (ctx.funcDecl() != null)
            return visitFuncDecl(ctx.funcDecl());
        if (ctx.varDecl() != null)
            return visitVarDecl(ctx.varDecl());
        return (Stmt) visit(ctx.statement());
    }

    // ─── Function declaration ─────────────────────────────────────────────────

    @Override
    public Stmt visitFuncDecl(MadLangParser.FuncDeclContext ctx) {
        String name = ctx.IDENT().getText();
        VarType returnType = (VarType) visit(ctx.varType());

        List<Stmt.Parameter> params = new ArrayList<>();
        if (ctx.paramList() != null) {
            for (MadLangParser.ParamContext p : ctx.paramList().param()) {
                params.add(new Stmt.Parameter(
                        p.IDENT().getText(),
                        (VarType) visit(p.varType())));
            }
        }

        List<Stmt> body = new ArrayList<>();
        for (MadLangParser.DeclarationContext d : ctx.declaration()) {
            body.add(visitDeclaration(d));
        }

        Stmt.Function fn = new Stmt.Function(name, returnType, params, body);
        fn.line = ctx.start.getLine();
        fn.col = ctx.start.getCharPositionInLine() + 1;
        return fn;
    }

    // ─── Variable declaration ─────────────────────────────────────────────────

    @Override
    public Stmt visitVarDecl(MadLangParser.VarDeclContext ctx) {
        String name = ctx.IDENT().getText();
        VarType type = (VarType) visit(ctx.varType());
        Expr init = (ctx.expr() != null) ? (Expr) visit(ctx.expr()) : null;

        Stmt.Var v = new Stmt.Var(name, type, init);
        v.line = ctx.start.getLine();
        v.col = ctx.start.getCharPositionInLine() + 1;
        return v;
    }

    // ─── Statements ───────────────────────────────────────────────────────────

    @Override
    public Stmt visitBlockStmt(MadLangParser.BlockStmtContext ctx) {
        List<Stmt> stmts = new ArrayList<>();
        for (MadLangParser.DeclarationContext d : ctx.declaration()) {
            stmts.add(visitDeclaration(d));
        }
        Stmt.Block b = new Stmt.Block(stmts);
        b.line = ctx.start.getLine();
        b.col = ctx.start.getCharPositionInLine() + 1;
        return b;
    }

    @Override
    public Stmt visitIfStmt(MadLangParser.IfStmtContext ctx) {
        Expr condition = (Expr) visit(ctx.expr());
        Stmt thenBranch = (Stmt) visit(ctx.statement(0));
        Stmt elseBranch = (ctx.statement().size() > 1)
                ? (Stmt) visit(ctx.statement(1))
                : null;
        Stmt.If i = new Stmt.If(condition, thenBranch, elseBranch);
        i.line = ctx.start.getLine();
        i.col = ctx.start.getCharPositionInLine() + 1;
        return i;
    }

    @Override
    public Stmt visitWhileStmt(MadLangParser.WhileStmtContext ctx) {
        Expr condition = (Expr) visit(ctx.expr());
        Stmt body = (Stmt) visit(ctx.statement());
        Stmt.While w = new Stmt.While(condition, body);
        w.line = ctx.start.getLine();
        w.col = ctx.start.getCharPositionInLine() + 1;
        return w;
    }

    @Override
    public Stmt visitReturnStmt(MadLangParser.ReturnStmtContext ctx) {
        Expr value = (Expr) visit(ctx.expr());
        Stmt.Return r = new Stmt.Return(value);
        r.line = ctx.start.getLine();
        r.col = ctx.start.getCharPositionInLine() + 1;
        return r;
    }

    @Override
    public Stmt visitAssignStmt(MadLangParser.AssignStmtContext ctx) {
        String name = ctx.IDENT().getText();
        Expr value = (Expr) visit(ctx.expr());
        Stmt.Assign a = new Stmt.Assign(name, value);
        a.line = ctx.start.getLine();
        a.col = ctx.start.getCharPositionInLine() + 1;
        return a;
    }

    @Override
    public Stmt visitExprStmt(MadLangParser.ExprStmtContext ctx) {
        Expr expr = (Expr) visit(ctx.expr());
        Stmt.Expression s = new Stmt.Expression(expr);
        s.line = ctx.start.getLine();
        s.col = ctx.start.getCharPositionInLine() + 1;
        return s;
    }

    // ─── Expressions — precedence pass-throughs ───────────────────────────────
    // (The pass-through alternatives just forward to their single child.)

    @Override
    public Object visitPassAndExpr(MadLangParser.PassAndExprContext ctx) {
        return visit(ctx.andExpr());
    }

    @Override
    public Object visitPassEqExpr(MadLangParser.PassEqExprContext ctx) {
        return visit(ctx.eqExpr());
    }

    @Override
    public Object visitPassRelExpr(MadLangParser.PassRelExprContext ctx) {
        return visit(ctx.relExpr());
    }

    @Override
    public Object visitPassAddExpr(MadLangParser.PassAddExprContext ctx) {
        return visit(ctx.addExpr());
    }

    @Override
    public Object visitPassMulExpr(MadLangParser.PassMulExprContext ctx) {
        return visit(ctx.mulExpr());
    }

    @Override
    public Object visitPassUnaryExpr(MadLangParser.PassUnaryExprContext ctx) {
        return visit(ctx.unaryExpr());
    }

    @Override
    public Object visitPassPrimary(MadLangParser.PassPrimaryContext ctx) {
        return visit(ctx.primary());
    }

    // ─── Expressions — binary operators ──────────────────────────────────────

    @Override
    public Object visitOrExpr(MadLangParser.OrExprContext ctx) {
        Expr left = (Expr) visit(ctx.expr());
        Expr right = (Expr) visit(ctx.andExpr());
        return buildBinary(ctx, left, Operator.OR, right);
    }

    @Override
    public Object visitAndExprRule(MadLangParser.AndExprRuleContext ctx) {
        Expr left = (Expr) visit(ctx.andExpr());
        Expr right = (Expr) visit(ctx.eqExpr());
        return buildBinary(ctx, left, Operator.AND, right);
    }

    @Override
    public Object visitEqExprRule(MadLangParser.EqExprRuleContext ctx) {
        Expr left = (Expr) visit(ctx.eqExpr());
        Expr right = (Expr) visit(ctx.relExpr());
        Operator op = (ctx.EQ() != null) ? Operator.EQUAL : Operator.NOT_EQUAL;
        return buildBinary(ctx, left, op, right);
    }

    @Override
    public Object visitRelExprRule(MadLangParser.RelExprRuleContext ctx) {
        Expr left = (Expr) visit(ctx.relExpr());
        Expr right = (Expr) visit(ctx.addExpr());
        Operator op;
        if (ctx.LT() != null)
            op = Operator.LESS;
        else if (ctx.LE() != null)
            op = Operator.LESS_EQUAL;
        else if (ctx.GT() != null)
            op = Operator.GREATER;
        else
            op = Operator.GREATER_EQUAL;
        return buildBinary(ctx, left, op, right);
    }

    @Override
    public Object visitAddExprRule(MadLangParser.AddExprRuleContext ctx) {
        Expr left = (Expr) visit(ctx.addExpr());
        Expr right = (Expr) visit(ctx.mulExpr());
        Operator op = (ctx.PLUS() != null) ? Operator.PLUS : Operator.MINUS;
        return buildBinary(ctx, left, op, right);
    }

    @Override
    public Object visitMulExprRule(MadLangParser.MulExprRuleContext ctx) {
        Expr left = (Expr) visit(ctx.mulExpr());
        Expr right = (Expr) visit(ctx.unaryExpr());
        Operator op;
        if (ctx.STAR() != null)
            op = Operator.MULTIPLY;
        else if (ctx.SLASH() != null)
            op = Operator.DIVIDE;
        else
            op = Operator.MODULO;
        return buildBinary(ctx, left, op, right);
    }

    // ─── Expressions — unary operators ───────────────────────────────────────

    @Override
    public Object visitNotExpr(MadLangParser.NotExprContext ctx) {
        Expr operand = (Expr) visit(ctx.unaryExpr());
        return buildUnary(ctx, Operator.NOT, operand);
    }

    @Override
    public Object visitNegExpr(MadLangParser.NegExprContext ctx) {
        Expr operand = (Expr) visit(ctx.unaryExpr());
        return buildUnary(ctx, Operator.MINUS, operand);
    }

    // ─── Primary expressions ──────────────────────────────────────────────────

    @Override
    public Object visitIntLit(MadLangParser.IntLitContext ctx) {
        int value;
        try {
            value = Integer.parseInt(ctx.INTEGER_LIT().getText());
        } catch (NumberFormatException e) {
            throw new RuntimeError("integer literal out of range: "
                    + ctx.INTEGER_LIT().getText(),
                    ctx.start.getLine(),
                    ctx.start.getCharPositionInLine() + 1);
        }
        return tagged(new Expr.Literal(value), ctx);
    }

    @Override
    public Object visitTrueLit(MadLangParser.TrueLitContext ctx) {
        return tagged(new Expr.Literal(true), ctx);
    }

    @Override
    public Object visitFalseLit(MadLangParser.FalseLitContext ctx) {
        return tagged(new Expr.Literal(false), ctx);
    }

    @Override
    public Object visitVarExpr(MadLangParser.VarExprContext ctx) {
        return tagged(new Expr.Variable(ctx.IDENT().getText()), ctx);
    }

    @Override
    public Object visitGroupExpr(MadLangParser.GroupExprContext ctx) {
        // Parentheses don't produce a node; the inner expression carries its own
        // position.
        return visit(ctx.expr());
    }

    @Override
    public Object visitCallExpr(MadLangParser.CallExprContext ctx) {
        String name = ctx.IDENT().getText();
        List<Expr> args = buildArgList(ctx.argList());
        return tagged(new Expr.Call(name, args), ctx);
    }

    @Override
    public Object visitOutputExpr(MadLangParser.OutputExprContext ctx) {
        List<Expr> args = List.of((Expr) visit(ctx.expr()));
        return tagged(new Expr.Call("output", args), ctx);
    }

    @Override
    public Object visitInputExpr(MadLangParser.InputExprContext ctx) {
        return tagged(new Expr.Call("input", List.of()), ctx);
    }

    // ─── Type helper ──────────────────────────────────────────────────────────

    @Override
    public Object visitVarType(MadLangParser.VarTypeContext ctx) {
        return (ctx.INT_TYPE() != null) ? VarType.INT : VarType.BOOL;
    }

    // ─── Utility helpers ──────────────────────────────────────────────────────

    /** Tag an Expr with source position from the given parse-tree context. */
    private <T extends Expr> T tagged(T node, org.antlr.v4.runtime.ParserRuleContext ctx) {
        node.line = ctx.start.getLine();
        node.col = ctx.start.getCharPositionInLine() + 1;
        return node;
    }

    private Expr buildBinary(org.antlr.v4.runtime.ParserRuleContext ctx,
            Expr left, Operator op, Expr right) {
        Expr.Binary b = new Expr.Binary(left, op, right);
        b.line = ctx.start.getLine();
        b.col = ctx.start.getCharPositionInLine() + 1;
        return b;
    }

    private Expr buildUnary(org.antlr.v4.runtime.ParserRuleContext ctx,
            Operator op, Expr operand) {
        Expr.Unary u = new Expr.Unary(op, operand);
        u.line = ctx.start.getLine();
        u.col = ctx.start.getCharPositionInLine() + 1;
        return u;
    }

    private List<Expr> buildArgList(MadLangParser.ArgListContext ctx) {
        List<Expr> args = new ArrayList<>();
        if (ctx != null) {
            for (MadLangParser.ExprContext arg : ctx.expr()) {
                args.add((Expr) visit(arg));
            }
        }
        return args;
    }
}
