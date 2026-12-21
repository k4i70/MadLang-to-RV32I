ifeq ($(OS),Windows_NT)
	CXX := g++
else
	CXX := c++
endif
BUILD_DIR := build
CLASS_DIR := build/classes
GEN_DIR := build/generated
SPIM_SRC_DIR := spim-src
SPIM_BIN := ./spim
SPIM_STAMP := build/.spim_ready

# Java/ANTLR setup (parser is pre-generated under src/madlang/gen)
ANTLR_VERSION := 4.13.2
ANTLR_JAR := P3/tools/antlr-$(ANTLR_VERSION)-complete.jar

ifeq ($(OS),Windows_NT)
	CP_SEP := ;
	MKDIR_P = if not exist $(subst /,\,$(1)) mkdir $(subst /,\,$(1))
else
	CP_SEP := :
	MKDIR_P = mkdir -p $(1)
endif

FILE ?=
ASM ?=
BASENAME := $(basename $(notdir $(FILE)))
OUT := $(GEN_DIR)/$(BASENAME).s

.PHONY: all build codegen spim run stats clean check-file check-asm cpu cpu-test check-docker

all: build

ifeq ($(OS),Windows_NT)
check-file:
	@powershell -NoProfile -Command "if ('$(FILE)' -eq '') { Write-Host 'Usage: make <target> FILE=path/to/program.madl'; exit 1 }"

check-asm:
	@powershell -NoProfile -Command "if ('$(ASM)' -eq '') { Write-Host 'Usage: make spim ASM=path/to/program.s'; exit 1 }"
else
check-file:
	@test -n "$(FILE)" || (echo "Usage: make <target> FILE=path/to/program.madl" && exit 1)

check-asm:
	@test -n "$(ASM)" || (echo "Usage: make spim ASM=path/to/program.s" && exit 1)
endif

JAVA_MAIN := $(wildcard src/madlang/*.java)
JAVA_GEN  := $(wildcard src/madlang/gen/*.java)

build:
	@$(call MKDIR_P,$(CLASS_DIR))
	javac -cp "$(ANTLR_JAR)" -d $(CLASS_DIR) $(JAVA_MAIN) $(JAVA_GEN)

$(SPIM_STAMP):
	@$(call MKDIR_P,$(BUILD_DIR))
	$(MAKE) -C $(SPIM_SRC_DIR) CXX='$(CXX)'
ifeq ($(OS),Windows_NT)
	@powershell -NoProfile -Command "Copy-Item -Force '$(SPIM_SRC_DIR)/spim' '$(SPIM_BIN)'"
	@powershell -NoProfile -Command "New-Item -ItemType File -Force '$(SPIM_STAMP)' | Out-Null"
else
	cp $(SPIM_SRC_DIR)/spim $(SPIM_BIN)
	touch $(SPIM_STAMP)
endif

codegen: check-file build
	@$(call MKDIR_P,$(GEN_DIR))
	java -cp "$(CLASS_DIR)$(CP_SEP)$(ANTLR_JAR)" madlang.CodegenMain $(FILE) $(OUT)

spim: check-asm $(SPIM_STAMP)
	$(SPIM_BIN) -file $(ASM)

run: check-file codegen $(SPIM_STAMP)
	$(SPIM_BIN) -file $(OUT)

stats: check-file codegen $(SPIM_STAMP)
	$(SPIM_BIN) -show_stats -file $(OUT)

# ─── MadLang on the 552-RV32I CPU (macOS/Linux; needs Docker, iverilog and xxd) ───
#   make -s cpu FILE=prog.madl [INPUT=numbers.txt]
#       Compile to RV32I, assemble with the course Docker image, simulate the CPU, then print
#       each output() value on its own line (the same format as the interpreter). A summary
#       line goes to stderr. The full instruction trace is in build/cpu/<name>/trace.txt.
#       INPUT holds input() values, one integer per line.
#   make cpu-test
#       Run every examples/*.madl and cpu-tests/*.madl on the CPU and compare the output with
#       the interpreter's (madlang.Main). <name>.in beside a program supplies its input.
RV_DIR      := 552-RV32I
RV_ASM_DIR  := $(RV_DIR)/tests/asm
RV_SIM_SRCS := $(wildcard $(RV_DIR)/rtl/*.v) $(RV_DIR)/tb/stall_mem_tb.v
CPU_DIR     := build/cpu
CPU_SIM     := $(CPU_DIR)/hart_tb.vvp
CPU_RUN_DIR := $(CPU_DIR)/$(BASENAME)
CPU_TESTS   := $(wildcard examples/*.madl) $(wildcard cpu-tests/*.madl)
INPUT ?=

check-docker:
	@docker info >/dev/null 2>&1 || (echo "Docker is not running. Start Docker Desktop, then retry." >&2 && exit 1)

# The simulator is rebuilt only when the RTL or the testbench changes.
$(CPU_SIM): $(RV_SIM_SRCS)
	@mkdir -p $(CPU_DIR)
	iverilog -o $@ $(RV_SIM_SRCS)

cpu: check-file check-docker codegen $(CPU_SIM)
	@mkdir -p $(CPU_RUN_DIR)
	@cp $(OUT) $(RV_ASM_DIR)/$(BASENAME).asm
	@$(MAKE) -s --no-print-directory -C $(RV_ASM_DIR) PROGRAM=$(BASENAME) \
		OUT=../../../$(CPU_RUN_DIR)/program.mem assemble > $(CPU_RUN_DIR)/assemble.log 2>&1 \
		|| (cat $(CPU_RUN_DIR)/assemble.log >&2 && exit 1)
	@if [ -n "$(INPUT)" ]; then cp "$(INPUT)" $(CPU_RUN_DIR)/input.txt; else rm -f $(CPU_RUN_DIR)/input.txt; fi
	@cd $(CPU_RUN_DIR) && vvp -n ../$(notdir $(CPU_SIM)) > trace.txt 2>&1
	@sed -n 's/^OUTPUT: //p' $(CPU_RUN_DIR)/trace.txt
	@trace=$(CPU_RUN_DIR)/trace.txt; \
	grep '^WARNING' $$trace >&2 || true; \
	cycles=$$(sed -n 's/^Program halted after *\([0-9]*\) cycles\./\1/p' $$trace); \
	retired=$$(sed -n 's/^Total instructions retired: *\([0-9]*\)/\1/p' $$trace); \
	cpi=$$(sed -n 's/^CPI: *//p' $$trace); \
	echo "[cpu] $$cycles cycles, $$retired instructions retired, CPI $$cpi (trace: $$trace)" >&2; \
	if grep -q 'did not halt' $$trace; then echo "[cpu] error: the program did not halt" >&2; exit 1; fi; \
	if grep -q ' TRAP' $$trace; then echo "[cpu] error: an instruction trapped" >&2; exit 1; fi

cpu-test: check-docker build $(CPU_SIM)
	@mkdir -p $(CPU_DIR)
	@pass=0; fail=0; \
	for f in $(CPU_TESTS); do \
		name=$$(basename $$f .madl); in=$${f%.madl}.in; \
		if [ -f $$in ]; then inarg="INPUT=$$in"; else inarg=""; in=/dev/null; fi; \
		expected=$$(java -cp "$(CLASS_DIR)$(CP_SEP)$(ANTLR_JAR)" madlang.Main $$f < $$in 2>&1); \
		actual=$$($(MAKE) -s --no-print-directory cpu FILE=$$f $$inarg 2> $(CPU_DIR)/$$name.log); \
		summary=$$(sed -n 's/^\[cpu\] \([0-9]* cycles\).*/\1/p' $(CPU_DIR)/$$name.log); \
		if [ "$$expected" = "$$actual" ]; then \
			pass=$$((pass + 1)); printf 'PASS  %-28s %s\n' $$name "$$summary"; \
		else \
			fail=$$((fail + 1)); printf 'FAIL  %-28s %s\n' $$name "$$summary"; \
			printf '      interpreter: %s\n      cpu:         %s\n' "$$(echo $$expected)" "$$(echo $$actual)"; \
			sed 's/^/      /' $(CPU_DIR)/$$name.log; \
		fi; \
	done; \
	echo "$$pass passed, $$fail failed"; [ $$fail -eq 0 ]

clean:
	$(MAKE) -C $(SPIM_SRC_DIR) clean
ifeq ($(OS),Windows_NT)
	@powershell -NoProfile -Command "if (Test-Path '$(BUILD_DIR)') { Remove-Item -Recurse -Force '$(BUILD_DIR)' }"
	@powershell -NoProfile -Command "if (Test-Path '$(SPIM_BIN)') { Remove-Item -Force '$(SPIM_BIN)' }"
else
	rm -rf $(BUILD_DIR) $(SPIM_BIN)
endif
