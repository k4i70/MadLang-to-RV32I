# Running MadLang on the 552-RV32I CPU

The code generator (`src/madlang/CodeGenerator.java`) emits RV32I assembly, which runs on our ECE/CS 552 pipelined RISC-V core in `552-RV32I/`. One command handles the whole process: it compiles the program, assembles it with the course Docker image, simulates the core in Icarus Verilog, and prints the program's output.

**Requirements:** macOS or Linux, Docker running, `iverilog`, `xxd`, and Java. The first run downloads the `coderkalyan/ece552-tools` image, which takes a few minutes.

```bash
make -s cpu FILE=examples/sum_to_ten.madl                          # prints 55
make -s cpu FILE=examples/add_two.madl INPUT=examples/add_two.in   # input() values, one integer per line
make -s cpu-test                                                   # run every test on the CPU and compare with the interpreter
```

`make cpu` prints each `output()` value on its own line, then a summary line such as `[cpu] 422 cycles, 204 instructions retired, CPI 2.068627`. The full instruction trace is saved to `build/cpu/<name>/trace.txt`. The command fails if Docker is not running, if the program does not halt within 2,000,000 cycles, or if an instruction traps.

`make cpu-test` runs `examples/*.madl` and `cpu-tests/*.madl` on the CPU and checks each result against the MadLang interpreter (`madlang.Main`). To add a test, put a `.madl` file in `cpu-tests/`, with an optional `.in` file of the same name for its input.

How it works on the CPU:

| Data address | Use |
|---|---|
| `0x000–0x0FF` | `input()` buffer: up to 64 values from `INPUT`, loaded by the testbench |
| `0x100` | `output()`: the testbench prints each word stored here |
| up to `0x0FFF` | stack (`sp` starts at `0x1000`) |

Each program starts at `_start`, which sets up `sp`, calls `main`, then halts with `ebreak`. RV32I has no hardware multiply or divide, so `*`, `/` and `%` call software routines. Division or remainder by zero returns 0 on the CPU.
