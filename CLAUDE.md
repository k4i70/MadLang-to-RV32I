# CLAUDE.md

This directory holds two related projects:

1. **MadLang compiler** (CS 536, P5). This is the root of the directory. It is a Java/ANTLR compiler for MadLang, a small custom language, and was first written to target MIPS (run on SPIM).
2. **552-RV32I**, in `552-RV32I/`. This is a Verilog RV32I CPU core (ECE/CS 552) with a 5-stage pipeline, instruction and data caches, a prefetcher and a branch predictor.

The two are being joined. `src/madlang/CodeGenerator.java` now emits **RV32I** assembly instead of MIPS, so that MadLang programs can run on the 552 core. That work is only partly done (see "Current state" below).

## Git
- This folder is the repo `git@github.com:k4i70/MadLang-to-RV32I.git` (branch `main`).
- `552-RV32I/` is a separate repo nested inside it (the 552 team repo). Its files are tracked in this repo too, as plain files, so a fresh clone has everything `make cpu` needs. The root `.gitignore` ignores `552-RV32I/` so that `git add .` never records it as an embedded repo. Stage edits to its files with `git add -u`, and new files with `git add -f <path>`. Committing or pushing to the team repo is a separate step, so never do it without being asked.

---

## Part 1: MadLang compiler

### Layout
- `src/madlang/MadLang.g4`: the ANTLR4 grammar.
- `src/madlang/gen/`: the **pre-generated** ANTLR lexer, parser and visitor. Regenerate it with `P3/tools/antlr-4.13.2-complete.jar` only if the grammar changes. Never hand-edit these files.
- `AstBuilder.java`: turns the ANTLR parse tree into the AST (`Stmt.java`, `Expr.java`, `Operator.java`, `VarType.java`). It lowers `input()` and `output(x)` to `Expr.Call("input"/"output")`.
- `CodeGenerator.java`: the main back end, about 1200 lines. It turns the AST into assembly text.
- `MipsEmitter.java`: a small text builder for assembly. Despite its name, it now emits RV32I.
- `CodegenMain.java`: the entry point used by `make codegen` (`<input.madl> <output.s>`).
- `Main.java`, `Interpreter.java`, `Environment.java`, `MadFunction.java`, `ReturnException.java`, `RuntimeError.java`, `ErrorReporter.java`: the tree-walking interpreter from earlier projects, with gcc-style diagnostics. `make` does not use it.
- `examples/*.madl`: sample programs, with matching reference **MIPS** `.s` files.
- `spim-src/`: a bundled, patched SPIM. With `-show_stats` it prints `SPIM_STATS instructions=N mem_ops=M`.
- `build/classes/`: javac output. `build/generated/`: generated `.s` files. Both directories may be stale.
- `README.md`: how to run MadLang on the 552 core (`make cpu` / `make cpu-test`). The original P5 assignment spec, its MIPS I/O reference and our bonus-optimization notes are in git history: `git show 5c24c04:README.md`. `static link.md`: the guide to nested functions and static links.

### The language
- Types: `int` and `bool`.
- Declarations: `name: type [= expr];` and `fn name(p: type, ...): type { ... }`.
- Statements: `if`/`else`, `while`, `return`, assignment, blocks, and expression statements.
- Operators, from lowest to highest precedence: `||`, `&&`, `== !=`, `< <= > >=`, `+ -`, `* / %`, then unary `! -`.
- Built-in I/O: `input(): int` and `output(x: int)`. `output` prints `x` followed by a newline.
- Functions can nest, and inner functions can read and write outer variables. The program must define a top-level `main`.

### Build and run (required by the grader; these must keep working from a fresh clone)
```bash
make build                                 # javac using the ANTLR jar on the classpath
make codegen FILE=examples/add_two.madl    # writes build/generated/add_two.s
make spim ASM=examples/sum_to_ten.s        # runs an existing .s on SPIM (expected output: 55)
make run FILE=prog.madl                    # codegen, then SPIM
make stats FILE=prog.madl                  # the same, plus SPIM_STATS (mem_ops is the bonus metric)
make clean
```
These targets depend on Java (`javac`/`java`) and a C++ compiler (to build SPIM).

### Run on the 552-RV32I CPU (macOS/Linux; needs Docker running, `iverilog` and `xxd`)
```bash
make -s cpu FILE=examples/sum_to_ten.madl                          # prints 55, then a [cpu] summary on stderr
make -s cpu FILE=examples/add_two.madl INPUT=examples/add_two.in   # INPUT: one integer per line
make -s cpu-test                                                   # every test on the CPU vs. the interpreter
```
- `make cpu` does the whole process: `codegen`, then copy the `.s` to `552-RV32I/tests/asm/<name>.asm`, then assemble **with the course Docker image** (always Docker, never the local toolchain), then build the simulator (`build/cpu/hart_tb.vvp`, rebuilt only when the RTL or the testbench changes), then run it in `build/cpu/<name>/`. stdout is exactly the `output()` values, one per line, the same as `madlang.Main`. The full instruction trace is in `build/cpu/<name>/trace.txt`. It exits non-zero if Docker is not running, the program does not halt within `MAX_CYCLES`, or an instruction traps.
- `make cpu-test` runs `examples/*.madl` and `cpu-tests/*.madl`, using `<name>.in` beside a program as its input, and compares the output with the interpreter's. To add a test, drop a `.madl` (and an optional `.in`) into `cpu-tests/`. Programs whose behavior is undefined on the CPU, such as division by zero (the interpreter errors, the CPU returns 0), cannot pass.
- A program that never halts takes about 55 s to time out and writes a trace of about 80 MB.
- The `.asm`/`.o`/`.hex` files left in `552-RV32I/tests/asm/` are gitignored scratch files.

### Code generator design (current RV32I version)
- An expression's result goes in `a0`. `s0` is the frame pointer.
- The prologue saves `ra` at `0(s0)` and the old `s0` at `4(s0)`.
- Frame layout: `[ra | s0 | static link (nested functions only) | params | locals]`. See `FrameLayout`.
- Calling convention: arguments go in registers first (`a0`–`a7`), and any further arguments go on the stack. Nested functions take a **hidden static link** as physical argument 0.
- Variables resolve to `LocalVar`, `ParamVar` or `OuterVar`. An `OuterVar` walks the static-link chain through `t0`.
- Function labels are mangled by `mangle()` so that nested and duplicate names stay unique.
- RV32I has no M extension, so `*`, `/` and `%` call the software helpers `__rv32_mul`, `__rv32_div` and `__rv32_rem`. Division by zero returns 0.
- Register rule: the `__rv32_*` helpers and the `input`/`output` stubs write only `t0`, `t1` and `a0`–`a4`, so values held in the expression temporaries `t2`–`t6` survive them. That works because no `a` register holds a value while an expression is evaluated: parameters are saved to the frame on entry, and arguments go into `a` registers only right before the `jal`. If a helper ever needs another register, choose it under the same rule, or `1 + 2 * 3` breaks again.
- Bonus optimization: the left operand of a binary operation is kept in a temporary register (`t2`–`t6`) rather than pushed to the stack. If the right operand could make a call (`exprMayCall`), the code falls back to pushing on the stack, because temporaries are caller-saved.
- Constants are loaded with `emitLoadImm`: `addi` when the value fits, otherwise `lui` plus `addi`.

### Current state and known gaps (check these before changing anything)
- **The Makefile and back end do not match.** `make run`/`make stats` still pass the output to SPIM, which is a MIPS simulator, but `CodeGenerator` now emits RV32I. The grader expects MIPS output on SPIM. Before submitting P5 or changing targets, confirm which target the user wants.
- **Startup and I/O** (done in `CodeGenerator`): `_start` is emitted first, at address 0. It sets `sp = 0x1000` and `s1 = 0` (the input pointer, which nothing else uses), runs `jal ra, main`, then `ebreak`. `input`/`output` resolve to `BuiltinCallable` stubs that follow the memory map below. The stubs and the `__rv32_*` helpers are emitted only when the program uses them.
- `build/generated/add_two.s` is old MIPS output, not RV32I.
- The examples' reference `.s` files are MIPS and use the stack-based convention from the original P5 spec (`$fp`/`$ra` saved, caller pops arguments; see `git show 5c24c04:README.md`). They are not models for the RV32I output.

---

## Part 2: 552-RV32I CPU core (`552-RV32I/`)

This folder is also its own git repo (`552-RV32I/.git`, remote `k4i70/552-RV32I`, the 552 team repo). The team was Andrew Miner, Trevor Hutchison and Mark Schimpf.

### Layout
- `rtl/`: the **current, final design**. Edit this one.
  - `hart.v`: the top level, about 950 lines. It holds the pipeline registers (IF/ID, ID/EX, EX/MEM, MEM/WB), the branch predictor, the icache and dcache instances, and the stall and freeze logic.
  - Stage modules: `fetch.v`, `decode.v`, `execute.v`, `memoryAccess.v` and `writeback.v`.
  - Datapath: `alu.v`, `barrelShifter.v`, `imm.v` (immediate generation), `rf.v` (register file), `branch.v` and `control.v`.
  - Hazards: `hazardDetection.v` (load-use stalls and `pipeline_freeze` on cache busy), `forwardingUnit.v` (EX→EX and MEM→EX) and `DEForwardingUnit.v` (WB→decode).
  - `cache.v`: 4-way set-associative with 16 sets, 4-word lines, 3-bit pseudo-LRU and a next-line prefetcher.
  - `tb_memory.v`: multi-cycle memory model (LATENCY=4, INTERVAL=2; it does not work with LATENCY=1).
- `project3/`, `project4-5/`, `project6-and-7/`: snapshots from earlier phases (single-cycle, then pipelined, then caches). They are for reference only. They differ from `rtl/`, so do not edit them by mistake.
- `tb/stall_mem_tb.v`: the main testbench. It loads `tb/program.mem` into memory at address 0 with `RESET_ADDR=0`, loads `input.txt` (one integer per line, at most 64) into the input buffer if that file exists, prints `OUTPUT: <n>` for each store to `0x100`, runs until the `ebreak` retires (`o_retire_halt`) or `MAX_CYCLES` (default 2,000,000; override with `iverilog -P hart_tb.MAX_CYCLES=N`) pass, and prints the cycle count, instructions retired and CPI. Both memories are 4 KiB (`MEM_SIZE`). It reads `program.mem` and `input.txt` from the directory it runs in.
- `tb/cache_tb.sv`: a standalone cache testbench. Its parameters (2-way, 32 sets) do not match the current `cache.v`.
- `tb/run_files`: the regression script. Its `cd` path is hard-coded to the original Linux machine, so adjust it before using it.
- `tests/asm/Makefile`: assembles `tests/asm/$(PROGRAM).asm` into `tb/program.mem`, padded to 4 KiB, using the Docker image `coderkalyan/ece552-tools` (the riscv64-unknown-elf toolchain, `-march=rv32i`). The image is `linux/amd64` only, so on this ARM Mac it runs under emulation (`--platform linux/amd64`). The first run downloads it (about 4 minutes); later runs take under a second. `$(CURDIR)` is quoted because the project path contains a space. Always assemble through this Docker flow, as the user asked. `OUT=<path>` (relative to `tests/asm/`) sends the memory image somewhere other than `tb/program.mem`. `make clean` deletes the tracked `tb/program.mem` and `tb/a.out`. The test `.asm` files are not checked in.
- `report.txt`: the bonus writeup (prefetcher, 4-way cache, and a 64-entry branch predictor with 2-bit counters that always predicts JAL as taken). `schematic.pdf`: the datapath diagram.
- `a.out` and `a 2.out` are compiled iverilog binaries. `*.vcd` and `traces/` are gitignored.

### Simulate
```bash
cd 552-RV32I
make -C tests/asm PROGRAM=<name> assemble     # needs Docker; writes tb/program.mem
iverilog rtl/*.v tb/stall_mem_tb.v -o tb/a.out
(cd tb && ./a.out)                            # reads program.mem from the current directory
```
The core implements base RV32I only (no M, no CSRs). `ebreak` halts. The `hart` module ports follow the course's retire interface (`o_retire_*`), which the testbench checks, so do not rename or remove those ports.

### Verilog conventions
- Plain Verilog-2001 under `` `default_nettype none ``. Use one module per file, named the same as the file, except `barrelShifter.v`, which defines `barrel_shifter`.
- Reset is synchronous and active-high (`i_rst`). The clock is `i_clk`.
- Pipeline registers use the prefixes `FD_`, `DE_`, `EM_` and `MW_`. When `pipeline_freeze` is high, every stage holds its values.
- Builds must stay iverilog-compatible.

---

## Running MadLang on the 552 core

Use `make cpu` / `make cpu-test` (see "Run on the 552-RV32I CPU" above). The pieces underneath them:

### Memory map (constants in `CodeGenerator.java` and `stall_mem_tb.v`; keep them in sync)
| Data address | Use |
|---|---|
| `0x000–0x0FF` | `input()` buffer (64 words), preloaded by the testbench |
| `0x100` | `output()` port: the testbench prints each word stored here (it watches the retire interface, because the dcache is write-back) |
| `…–0x0FFF` | stack, `sp` starts at `0x1000` and grows down |

Instruction memory and data memory are separate, 4 KiB each (`MEM_SIZE` in `stall_mem_tb.v`). Reading an address the testbench never loaded returns `x` (unknown) values, so an `input()` past the end of the provided input returns garbage.

### What `make cpu` runs, by hand
1. `make codegen FILE=prog.madl` writes RV32I to `build/generated/prog.s`, starting with `_start`.
2. Copy that file to `552-RV32I/tests/asm/prog.asm`, then run `make -C 552-RV32I/tests/asm PROGRAM=prog assemble`. That writes `tb/program.mem` (a tracked file) unless `OUT=<path>` points somewhere else.
3. Run the `stall_mem_tb.v` simulator in a folder that holds `program.mem` (and `input.txt` if the program reads input), then read the `OUTPUT:` lines.
