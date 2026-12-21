.ONESHELL:
SHELL := /bin/bash
.SHELLFLAGS := -eu -o pipefail -c
PROGRAM ?= add0
# Where the memory image goes. The MadLang `make cpu` flow points this at its own run folder.
OUT ?= ../../tb/program.mem


assemble:
	docker run --rm --platform linux/amd64 -v "$(CURDIR)":/src coderkalyan/ece552-tools:latest bash -c "\
		cd /src && \
		riscv64-unknown-elf-as -march=rv32i -mabi=ilp32 $(PROGRAM).asm -o $(PROGRAM).o && \
		riscv64-unknown-elf-objcopy -O binary -j .text --pad-to=0x1000 $(PROGRAM).o $(PROGRAM).hex \
	"
	xxd -g 1 -c 4 -p $(PROGRAM).hex | sed 's/../& /g' > "$(OUT)"

clean:
	rm -f *.o *.hex ../../tb/program.mem ../../tb/a.out
