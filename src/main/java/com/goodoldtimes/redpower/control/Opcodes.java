package com.goodoldtimes.redpower.control;

/**
 * The 256 instructions of the processor of RedPower 2, as its own switch has them, defects included. No Minecraft
 * class. Written by {@code tools/extract/redpower-opcodes.py}; do not edit: {@code --check} compares it with the original.
 */
public final class Opcodes {
	/** What an instruction does. First those that differ only in where the operand is, then the others. */
	public enum Operation {
		OR, TEST_AND_SET, SHIFT_LEFT, MULTIPLY, BRANCH_PLUS, TEST_AND_CLEAR, CLEAR_CARRY, AND, BIT_TEST, ROTATE_LEFT,
		BRANCH_MINUS, SET_CARRY, EXCLUSIVE_OR, SHIFT_RIGHT, DIVIDE, BRANCH_NO_OVERFLOW, CLEAR_INTERRUPT, ADD,
		STORE_ZERO, ROTATE_RIGHT, BRANCH_OVERFLOW, SET_INTERRUPT, BRANCH_ALWAYS, STORE_A, STORE_Y, STORE_X,
		BRANCH_NO_CARRY, LOAD_Y, LOAD_A, LOAD_X, BRANCH_CARRY, CLEAR_OVERFLOW, COMPARE_Y, COMPARE_A, DECREMENT,
		BRANCH_NOT_ZERO, CLEAR_DECIMAL, COMPARE_X, SUBTRACT, INCREMENT, BRANCH_ZERO, SET_DECIMAL,

		BREAK, THREAD_JUMP, PUSH_FLAGS, SHIFT_LEFT_A, RETURN_PUSH_I, INCREMENT_A, RETURN_PUSH_X, CALL, THREAD_ENTER,
		PULL_FLAGS, ROTATE_LEFT_A, RETURN_PULL_I, DECREMENT_A, RETURN_PULL_X, RETURN_FROM_BREAK, THREAD_LOAD_A,
		RETURN_PUSH_WORD, PUSH_A, SHIFT_RIGHT_A, RETURN_PUSH_A, JUMP, PUSH_Y, RETURN_PUSH_Y, X_TO_I, RETURN,
		PUSH_WORD, PULL_A, ROTATE_RIGHT_A, RETURN_PULL_A, PULL_Y, RETURN_PULL_Y, DECREMENT_Y, BIT_TEST_IMMEDIATE,
		X_TO_A, X_TO_R, CLEAR_HIGH_HALVES, Y_TO_A, X_TO_S, X_TO_Y, EXTEND_SIGN, A_TO_Y, A_TO_X, R_TO_X, D_TO_A,
		S_TO_X, Y_TO_X, A_TO_D, CLEAR_FLAGS, INCREMENT_Y, DECREMENT_X, WAIT, PULL_D, PUSH_X, HALT, I_TO_X, PUSH_D,
		SET_FLAGS, INCREMENT_X, NOTHING, EXCHANGE_HALVES, MEMORY_MAP, PULL_X, EXCHANGE_EMULATION
	}

	/** What follows the opcode, and the value or the address it makes. */
	public enum Mode {
		/** Nothing follows. */
		NONE,
		/** The value itself, as wide as A. */
		IMMEDIATE_A,
		/** The value itself, as wide as X and Y. */
		IMMEDIATE_X,
		/** The value itself, one byte. */
		IMMEDIATE_BYTE,
		/** The value itself, two bytes. */
		IMMEDIATE_WORD,
		/** A signed distance from the next instruction. */
		RELATIVE,
		/** A distance forward from the next instruction, 0 to 255. */
		AHEAD,
		/** An address in the first 256 bytes. */
		DIRECT,
		/** The byte plus X; stays in the first 256 bytes when X is 8 bits wide. */
		DIRECT_X,
		/** The byte plus Y; stays in the first 256 bytes when Y is 8 bits wide. */
		DIRECT_Y,
		/** The byte plus the stack pointer. */
		STACK,
		/** The byte plus the return stack pointer. */
		RETURN,
		/** The word at the byte plus the stack pointer, plus Y. */
		STACK_INDIRECT_Y,
		/** The word at the byte plus the return stack pointer, plus Y. */
		RETURN_INDIRECT_Y,
		/** The word at an address in the first 256 bytes. */
		DIRECT_INDIRECT,
		/** The word at the byte plus X, always in the first 256 bytes. */
		DIRECT_X_INDIRECT,
		/** The word at an address in the first 256 bytes, plus Y. */
		DIRECT_INDIRECT_Y,
		/** An address. */
		ABSOLUTE,
		/** An address plus X. */
		ABSOLUTE_X,
		/** An address plus Y. */
		ABSOLUTE_Y,
		/** The word at an address. */
		ABSOLUTE_INDIRECT,
		/** The word at an address plus X. */
		ABSOLUTE_X_INDIRECT
	}

	/** The register whose width counts: A, or X for both X and Y. */
	public enum Width {
		NONE, A, X
	}

	/**
	 * One instruction.
	 *
	 * @param width   how wide the value is that it reads or writes
	 * @param flags   the width whose top bit gives the negative flag; it is not always that of the value
	 * @param regular whether the original does it as one of the few shapes many instructions share
	 */
	public record Row(Operation operation, Mode mode, Width width, Width flags, boolean regular) {
	}

	private static final Row[] ROWS = {
			irregular(Operation.BREAK, Mode.NONE, Width.NONE, Width.NONE), // 0 brk
			regular(Operation.OR, Mode.DIRECT_X_INDIRECT, Width.A, Width.A), // 1 ora
			irregular(Operation.THREAD_JUMP, Mode.NONE, Width.NONE, Width.NONE), // 2 nxt
			regular(Operation.OR, Mode.STACK, Width.A, Width.A), // 3 ora
			regular(Operation.TEST_AND_SET, Mode.DIRECT, Width.A, Width.NONE), // 4 tsb
			regular(Operation.OR, Mode.DIRECT, Width.A, Width.A), // 5 ora
			regular(Operation.SHIFT_LEFT, Mode.DIRECT, Width.A, Width.A), // 6 asl
			regular(Operation.OR, Mode.RETURN, Width.A, Width.A), // 7 ora
			irregular(Operation.PUSH_FLAGS, Mode.NONE, Width.NONE, Width.NONE), // 8 php
			regular(Operation.OR, Mode.IMMEDIATE_A, Width.A, Width.A), // 9 ora
			irregular(Operation.SHIFT_LEFT_A, Mode.NONE, Width.A, Width.A), // 10 asl
			irregular(Operation.RETURN_PUSH_I, Mode.NONE, Width.NONE, Width.NONE), // 11 rhi
			regular(Operation.TEST_AND_SET, Mode.ABSOLUTE, Width.A, Width.NONE), // 12 tsb
			regular(Operation.OR, Mode.ABSOLUTE, Width.A, Width.A), // 13 ora
			regular(Operation.SHIFT_LEFT, Mode.ABSOLUTE, Width.A, Width.A), // 14 asl
			regular(Operation.MULTIPLY, Mode.DIRECT, Width.A, Width.NONE), // 15 mul
			regular(Operation.BRANCH_PLUS, Mode.RELATIVE, Width.NONE, Width.NONE), // 16 bpl
			regular(Operation.OR, Mode.DIRECT_INDIRECT_Y, Width.A, Width.A), // 17 ora
			regular(Operation.OR, Mode.DIRECT_INDIRECT, Width.A, Width.A), // 18 ora
			regular(Operation.OR, Mode.STACK_INDIRECT_Y, Width.A, Width.A), // 19 ora
			regular(Operation.TEST_AND_CLEAR, Mode.DIRECT, Width.A, Width.NONE), // 20 trb
			regular(Operation.OR, Mode.DIRECT_X, Width.A, Width.A), // 21 ora
			regular(Operation.SHIFT_LEFT, Mode.DIRECT_X, Width.A, Width.A), // 22 asl
			regular(Operation.OR, Mode.RETURN_INDIRECT_Y, Width.A, Width.A), // 23 ora
			regular(Operation.CLEAR_CARRY, Mode.NONE, Width.NONE, Width.NONE), // 24 clc
			regular(Operation.OR, Mode.ABSOLUTE_Y, Width.A, Width.A), // 25 ora
			irregular(Operation.INCREMENT_A, Mode.NONE, Width.A, Width.A), // 26 inc
			irregular(Operation.RETURN_PUSH_X, Mode.NONE, Width.X, Width.NONE), // 27 rhx
			regular(Operation.TEST_AND_CLEAR, Mode.ABSOLUTE, Width.A, Width.NONE), // 28 trb
			regular(Operation.OR, Mode.ABSOLUTE_X, Width.A, Width.A), // 29 ora
			regular(Operation.SHIFT_LEFT, Mode.ABSOLUTE_X, Width.A, Width.A), // 30 asl
			regular(Operation.MULTIPLY, Mode.DIRECT_X, Width.A, Width.NONE), // 31 mul
			irregular(Operation.CALL, Mode.ABSOLUTE, Width.NONE, Width.NONE), // 32 jsr
			regular(Operation.AND, Mode.DIRECT_X_INDIRECT, Width.A, Width.A), // 33 and
			irregular(Operation.THREAD_ENTER, Mode.ABSOLUTE, Width.NONE, Width.NONE), // 34 ent
			regular(Operation.AND, Mode.STACK, Width.A, Width.A), // 35 and
			regular(Operation.BIT_TEST, Mode.DIRECT, Width.A, Width.A), // 36 bit
			regular(Operation.AND, Mode.DIRECT, Width.A, Width.A), // 37 and
			regular(Operation.ROTATE_LEFT, Mode.DIRECT, Width.A, Width.A), // 38 rol
			regular(Operation.AND, Mode.RETURN, Width.A, Width.A), // 39 and
			irregular(Operation.PULL_FLAGS, Mode.NONE, Width.NONE, Width.NONE), // 40 plp
			regular(Operation.AND, Mode.IMMEDIATE_A, Width.A, Width.A), // 41 and
			irregular(Operation.ROTATE_LEFT_A, Mode.NONE, Width.A, Width.A), // 42 rol
			irregular(Operation.RETURN_PULL_I, Mode.NONE, Width.NONE, Width.X), // 43 rli
			regular(Operation.BIT_TEST, Mode.ABSOLUTE, Width.A, Width.A), // 44 bit
			regular(Operation.AND, Mode.ABSOLUTE, Width.A, Width.A), // 45 and
			regular(Operation.ROTATE_LEFT, Mode.ABSOLUTE, Width.A, Width.A), // 46 rol
			regular(Operation.MULTIPLY, Mode.ABSOLUTE, Width.A, Width.NONE), // 47 mul
			regular(Operation.BRANCH_MINUS, Mode.RELATIVE, Width.NONE, Width.NONE), // 48 bmi
			regular(Operation.AND, Mode.DIRECT_INDIRECT_Y, Width.A, Width.A), // 49 and
			regular(Operation.AND, Mode.DIRECT_INDIRECT, Width.A, Width.A), // 50 and
			regular(Operation.AND, Mode.STACK_INDIRECT_Y, Width.A, Width.A), // 51 and
			regular(Operation.BIT_TEST, Mode.DIRECT_X, Width.A, Width.A), // 52 bit
			regular(Operation.AND, Mode.DIRECT_X, Width.A, Width.A), // 53 and
			regular(Operation.ROTATE_LEFT, Mode.DIRECT_X, Width.A, Width.A), // 54 rol
			regular(Operation.AND, Mode.RETURN_INDIRECT_Y, Width.A, Width.A), // 55 and
			regular(Operation.SET_CARRY, Mode.NONE, Width.NONE, Width.NONE), // 56 sec
			regular(Operation.AND, Mode.ABSOLUTE_Y, Width.A, Width.A), // 57 and
			irregular(Operation.DECREMENT_A, Mode.NONE, Width.A, Width.A), // 58 dec
			irregular(Operation.RETURN_PULL_X, Mode.NONE, Width.X, Width.X), // 59 rlx
			regular(Operation.BIT_TEST, Mode.ABSOLUTE_X, Width.A, Width.A), // 60 bit
			regular(Operation.AND, Mode.ABSOLUTE_X, Width.A, Width.A), // 61 and
			regular(Operation.ROTATE_LEFT, Mode.ABSOLUTE_X, Width.A, Width.A), // 62 rol
			regular(Operation.MULTIPLY, Mode.ABSOLUTE_X, Width.A, Width.NONE), // 63 mul
			irregular(Operation.RETURN_FROM_BREAK, Mode.NONE, Width.NONE, Width.NONE), // 64 rti
			regular(Operation.EXCLUSIVE_OR, Mode.DIRECT_X_INDIRECT, Width.A, Width.A), // 65 eor
			irregular(Operation.THREAD_LOAD_A, Mode.NONE, Width.A, Width.NONE), // 66 nxa
			regular(Operation.EXCLUSIVE_OR, Mode.STACK, Width.A, Width.A), // 67 eor
			irregular(Operation.RETURN_PUSH_WORD, Mode.IMMEDIATE_WORD, Width.NONE, Width.NONE), // 68 rea
			regular(Operation.EXCLUSIVE_OR, Mode.DIRECT, Width.A, Width.A), // 69 eor
			regular(Operation.SHIFT_RIGHT, Mode.DIRECT, Width.A, Width.A), // 70 lsr
			regular(Operation.EXCLUSIVE_OR, Mode.RETURN, Width.A, Width.A), // 71 eor
			irregular(Operation.PUSH_A, Mode.NONE, Width.A, Width.NONE), // 72 pha
			regular(Operation.EXCLUSIVE_OR, Mode.IMMEDIATE_A, Width.A, Width.A), // 73 eor
			irregular(Operation.SHIFT_RIGHT_A, Mode.NONE, Width.A, Width.A), // 74 lsr
			irregular(Operation.RETURN_PUSH_A, Mode.NONE, Width.A, Width.NONE), // 75 rha
			irregular(Operation.JUMP, Mode.ABSOLUTE, Width.NONE, Width.NONE), // 76 jmp
			regular(Operation.EXCLUSIVE_OR, Mode.ABSOLUTE, Width.A, Width.A), // 77 eor
			regular(Operation.SHIFT_RIGHT, Mode.ABSOLUTE, Width.A, Width.A), // 78 lsr
			regular(Operation.DIVIDE, Mode.DIRECT, Width.A, Width.NONE), // 79 div
			regular(Operation.BRANCH_NO_OVERFLOW, Mode.RELATIVE, Width.NONE, Width.NONE), // 80 bvc
			regular(Operation.EXCLUSIVE_OR, Mode.DIRECT_INDIRECT_Y, Width.A, Width.A), // 81 eor
			regular(Operation.EXCLUSIVE_OR, Mode.DIRECT_INDIRECT, Width.A, Width.A), // 82 eor
			regular(Operation.EXCLUSIVE_OR, Mode.STACK_INDIRECT_Y, Width.A, Width.A), // 83 eor
			irregular(Operation.RETURN_PUSH_WORD, Mode.DIRECT_INDIRECT, Width.NONE, Width.NONE), // 84 rea
			regular(Operation.EXCLUSIVE_OR, Mode.DIRECT_X, Width.A, Width.A), // 85 eor
			regular(Operation.SHIFT_RIGHT, Mode.DIRECT_X, Width.A, Width.A), // 86 lsr
			regular(Operation.EXCLUSIVE_OR, Mode.RETURN_INDIRECT_Y, Width.A, Width.A), // 87 eor
			regular(Operation.CLEAR_INTERRUPT, Mode.NONE, Width.NONE, Width.NONE), // 88 cli
			regular(Operation.EXCLUSIVE_OR, Mode.ABSOLUTE_Y, Width.A, Width.A), // 89 eor
			irregular(Operation.PUSH_Y, Mode.NONE, Width.X, Width.NONE), // 90 phy
			irregular(Operation.RETURN_PUSH_Y, Mode.NONE, Width.X, Width.NONE), // 91 rhy
			irregular(Operation.X_TO_I, Mode.NONE, Width.X, Width.X), // 92 txi
			regular(Operation.EXCLUSIVE_OR, Mode.ABSOLUTE_X, Width.A, Width.A), // 93 eor
			regular(Operation.SHIFT_RIGHT, Mode.ABSOLUTE_X, Width.A, Width.A), // 94 lsr
			regular(Operation.DIVIDE, Mode.DIRECT_X, Width.A, Width.NONE), // 95 div
			irregular(Operation.RETURN, Mode.NONE, Width.NONE, Width.NONE), // 96 rts
			regular(Operation.ADD, Mode.DIRECT_X_INDIRECT, Width.A, Width.A), // 97 adc
			irregular(Operation.PUSH_WORD, Mode.AHEAD, Width.NONE, Width.NONE), // 98 pea
			regular(Operation.ADD, Mode.STACK, Width.A, Width.A), // 99 adc
			regular(Operation.STORE_ZERO, Mode.DIRECT, Width.A, Width.NONE), // 100 stz
			regular(Operation.ADD, Mode.DIRECT, Width.A, Width.A), // 101 adc
			regular(Operation.ROTATE_RIGHT, Mode.DIRECT, Width.A, Width.A), // 102 ror
			regular(Operation.ADD, Mode.RETURN, Width.A, Width.A), // 103 adc
			irregular(Operation.PULL_A, Mode.NONE, Width.A, Width.A), // 104 pla
			regular(Operation.ADD, Mode.IMMEDIATE_A, Width.A, Width.A), // 105 adc
			irregular(Operation.ROTATE_RIGHT_A, Mode.NONE, Width.A, Width.A), // 106 ror
			irregular(Operation.RETURN_PULL_A, Mode.NONE, Width.A, Width.A), // 107 rla
			irregular(Operation.JUMP, Mode.ABSOLUTE_INDIRECT, Width.NONE, Width.NONE), // 108 jmp
			regular(Operation.ADD, Mode.ABSOLUTE, Width.A, Width.A), // 109 adc
			regular(Operation.ROTATE_RIGHT, Mode.ABSOLUTE, Width.A, Width.A), // 110 ror
			regular(Operation.DIVIDE, Mode.ABSOLUTE, Width.A, Width.NONE), // 111 div
			regular(Operation.BRANCH_OVERFLOW, Mode.RELATIVE, Width.NONE, Width.NONE), // 112 bvs
			regular(Operation.ADD, Mode.DIRECT_INDIRECT_Y, Width.A, Width.A), // 113 adc
			regular(Operation.ADD, Mode.DIRECT_INDIRECT, Width.A, Width.A), // 114 adc
			regular(Operation.ADD, Mode.STACK_INDIRECT_Y, Width.A, Width.A), // 115 adc
			regular(Operation.STORE_ZERO, Mode.DIRECT_X, Width.A, Width.NONE), // 116 stz
			regular(Operation.ADD, Mode.DIRECT_X, Width.A, Width.A), // 117 adc
			regular(Operation.ROTATE_RIGHT, Mode.DIRECT_X, Width.A, Width.A), // 118 ror
			regular(Operation.ADD, Mode.RETURN_INDIRECT_Y, Width.A, Width.A), // 119 adc
			regular(Operation.SET_INTERRUPT, Mode.NONE, Width.NONE, Width.NONE), // 120 sei
			regular(Operation.ADD, Mode.ABSOLUTE_Y, Width.A, Width.A), // 121 adc
			irregular(Operation.PULL_Y, Mode.NONE, Width.X, Width.X), // 122 ply
			irregular(Operation.RETURN_PULL_Y, Mode.NONE, Width.X, Width.X), // 123 rly
			irregular(Operation.JUMP, Mode.ABSOLUTE_X_INDIRECT, Width.NONE, Width.NONE), // 124 jmp
			regular(Operation.ADD, Mode.ABSOLUTE_X, Width.A, Width.A), // 125 adc
			regular(Operation.ROTATE_RIGHT, Mode.ABSOLUTE_X, Width.A, Width.A), // 126 ror
			regular(Operation.DIVIDE, Mode.ABSOLUTE_X, Width.A, Width.NONE), // 127 div
			regular(Operation.BRANCH_ALWAYS, Mode.RELATIVE, Width.NONE, Width.NONE), // 128 bra
			regular(Operation.STORE_A, Mode.DIRECT_X_INDIRECT, Width.A, Width.NONE), // 129 sta
			irregular(Operation.RETURN_PUSH_WORD, Mode.AHEAD, Width.NONE, Width.NONE), // 130 rea
			regular(Operation.STORE_A, Mode.STACK, Width.A, Width.NONE), // 131 sta
			regular(Operation.STORE_Y, Mode.DIRECT, Width.X, Width.NONE), // 132 sty
			regular(Operation.STORE_A, Mode.DIRECT, Width.A, Width.NONE), // 133 sta
			regular(Operation.STORE_X, Mode.DIRECT, Width.X, Width.NONE), // 134 stx
			regular(Operation.STORE_A, Mode.RETURN, Width.A, Width.NONE), // 135 sta
			irregular(Operation.DECREMENT_Y, Mode.NONE, Width.X, Width.A), // 136 dey
			irregular(Operation.BIT_TEST_IMMEDIATE, Mode.IMMEDIATE_A, Width.A, Width.NONE), // 137 bit
			irregular(Operation.X_TO_A, Mode.NONE, Width.A, Width.A), // 138 txa
			irregular(Operation.X_TO_R, Mode.NONE, Width.X, Width.X), // 139 txr
			regular(Operation.STORE_Y, Mode.ABSOLUTE, Width.X, Width.NONE), // 140 sty
			regular(Operation.STORE_A, Mode.ABSOLUTE, Width.A, Width.NONE), // 141 sta
			regular(Operation.STORE_X, Mode.ABSOLUTE, Width.X, Width.NONE), // 142 stx
			irregular(Operation.CLEAR_HIGH_HALVES, Mode.NONE, Width.NONE, Width.NONE), // 143 zea
			regular(Operation.BRANCH_NO_CARRY, Mode.RELATIVE, Width.NONE, Width.NONE), // 144 bcc
			regular(Operation.STORE_A, Mode.DIRECT_INDIRECT_Y, Width.A, Width.NONE), // 145 sta
			regular(Operation.STORE_A, Mode.DIRECT_INDIRECT, Width.A, Width.NONE), // 146 sta
			regular(Operation.STORE_A, Mode.STACK_INDIRECT_Y, Width.A, Width.NONE), // 147 sta
			regular(Operation.STORE_Y, Mode.DIRECT_X, Width.X, Width.NONE), // 148 sty
			regular(Operation.STORE_A, Mode.DIRECT_X, Width.A, Width.NONE), // 149 sta
			regular(Operation.STORE_X, Mode.DIRECT_Y, Width.X, Width.NONE), // 150 stx
			regular(Operation.STORE_A, Mode.RETURN_INDIRECT_Y, Width.A, Width.NONE), // 151 sta
			irregular(Operation.Y_TO_A, Mode.NONE, Width.A, Width.X), // 152 tya
			regular(Operation.STORE_A, Mode.ABSOLUTE_Y, Width.A, Width.NONE), // 153 sta
			irregular(Operation.X_TO_S, Mode.NONE, Width.X, Width.X), // 154 txs
			irregular(Operation.X_TO_Y, Mode.NONE, Width.X, Width.X), // 155 txy
			regular(Operation.STORE_ZERO, Mode.ABSOLUTE, Width.A, Width.NONE), // 156 stz
			regular(Operation.STORE_A, Mode.ABSOLUTE_X, Width.A, Width.NONE), // 157 sta
			regular(Operation.STORE_ZERO, Mode.ABSOLUTE_X, Width.A, Width.NONE), // 158 stz
			irregular(Operation.EXTEND_SIGN, Mode.NONE, Width.A, Width.NONE), // 159 sea
			regular(Operation.LOAD_Y, Mode.IMMEDIATE_X, Width.X, Width.A), // 160 ldy
			regular(Operation.LOAD_A, Mode.DIRECT_X_INDIRECT, Width.A, Width.A), // 161 lda
			regular(Operation.LOAD_X, Mode.IMMEDIATE_X, Width.X, Width.A), // 162 ldx
			regular(Operation.LOAD_A, Mode.STACK, Width.A, Width.A), // 163 lda
			regular(Operation.LOAD_Y, Mode.DIRECT, Width.X, Width.A), // 164 ldy
			regular(Operation.LOAD_A, Mode.DIRECT, Width.A, Width.A), // 165 lda
			regular(Operation.LOAD_X, Mode.DIRECT, Width.X, Width.A), // 166 ldx
			regular(Operation.LOAD_A, Mode.RETURN, Width.A, Width.A), // 167 lda
			irregular(Operation.A_TO_Y, Mode.NONE, Width.X, Width.X), // 168 tay
			regular(Operation.LOAD_A, Mode.IMMEDIATE_A, Width.A, Width.A), // 169 lda
			irregular(Operation.A_TO_X, Mode.NONE, Width.X, Width.X), // 170 tax
			irregular(Operation.R_TO_X, Mode.NONE, Width.X, Width.X), // 171 trx
			regular(Operation.LOAD_Y, Mode.ABSOLUTE, Width.X, Width.A), // 172 ldy
			regular(Operation.LOAD_A, Mode.ABSOLUTE, Width.A, Width.A), // 173 lda
			regular(Operation.LOAD_X, Mode.ABSOLUTE, Width.X, Width.A), // 174 ldx
			irregular(Operation.D_TO_A, Mode.NONE, Width.A, Width.A), // 175 tda
			regular(Operation.BRANCH_CARRY, Mode.RELATIVE, Width.NONE, Width.NONE), // 176 bcs
			regular(Operation.LOAD_A, Mode.DIRECT_INDIRECT_Y, Width.A, Width.A), // 177 lda
			regular(Operation.LOAD_A, Mode.DIRECT_INDIRECT, Width.A, Width.A), // 178 lda
			regular(Operation.LOAD_A, Mode.STACK_INDIRECT_Y, Width.A, Width.A), // 179 lda
			regular(Operation.LOAD_Y, Mode.DIRECT_X, Width.X, Width.A), // 180 ldy
			regular(Operation.LOAD_A, Mode.DIRECT_X, Width.A, Width.A), // 181 lda
			regular(Operation.LOAD_X, Mode.DIRECT_Y, Width.X, Width.A), // 182 ldx
			regular(Operation.LOAD_A, Mode.RETURN_INDIRECT_Y, Width.A, Width.A), // 183 lda
			regular(Operation.CLEAR_OVERFLOW, Mode.NONE, Width.NONE, Width.NONE), // 184 clv
			regular(Operation.LOAD_A, Mode.ABSOLUTE_Y, Width.A, Width.A), // 185 lda
			irregular(Operation.S_TO_X, Mode.NONE, Width.X, Width.X), // 186 tsx
			irregular(Operation.Y_TO_X, Mode.NONE, Width.X, Width.X), // 187 tyx
			regular(Operation.LOAD_Y, Mode.ABSOLUTE_X, Width.X, Width.A), // 188 ldy
			regular(Operation.LOAD_A, Mode.ABSOLUTE_X, Width.A, Width.A), // 189 lda
			regular(Operation.LOAD_X, Mode.ABSOLUTE_Y, Width.X, Width.A), // 190 ldx
			irregular(Operation.A_TO_D, Mode.NONE, Width.A, Width.A), // 191 tad
			regular(Operation.COMPARE_Y, Mode.IMMEDIATE_X, Width.X, Width.X), // 192 cpy
			regular(Operation.COMPARE_A, Mode.DIRECT_X_INDIRECT, Width.A, Width.A), // 193 cmp
			irregular(Operation.CLEAR_FLAGS, Mode.IMMEDIATE_BYTE, Width.NONE, Width.NONE), // 194 rep
			regular(Operation.COMPARE_A, Mode.STACK, Width.A, Width.A), // 195 cmp
			regular(Operation.COMPARE_Y, Mode.DIRECT, Width.X, Width.X), // 196 cpy
			regular(Operation.COMPARE_A, Mode.DIRECT, Width.A, Width.A), // 197 cmp
			regular(Operation.DECREMENT, Mode.DIRECT, Width.A, Width.A), // 198 dec
			regular(Operation.COMPARE_A, Mode.RETURN, Width.A, Width.A), // 199 cmp
			irregular(Operation.INCREMENT_Y, Mode.NONE, Width.X, Width.A), // 200 iny
			regular(Operation.COMPARE_A, Mode.IMMEDIATE_A, Width.A, Width.A), // 201 cmp
			irregular(Operation.DECREMENT_X, Mode.NONE, Width.X, Width.A), // 202 dex
			irregular(Operation.WAIT, Mode.NONE, Width.NONE, Width.NONE), // 203 wai
			regular(Operation.COMPARE_Y, Mode.ABSOLUTE, Width.X, Width.X), // 204 cpy
			regular(Operation.COMPARE_A, Mode.ABSOLUTE, Width.A, Width.A), // 205 cmp
			regular(Operation.DECREMENT, Mode.ABSOLUTE, Width.A, Width.A), // 206 dec
			irregular(Operation.PULL_D, Mode.NONE, Width.A, Width.NONE), // 207 pld
			regular(Operation.BRANCH_NOT_ZERO, Mode.RELATIVE, Width.NONE, Width.NONE), // 208 bne
			regular(Operation.COMPARE_A, Mode.DIRECT_INDIRECT_Y, Width.A, Width.A), // 209 cmp
			regular(Operation.COMPARE_A, Mode.DIRECT_INDIRECT, Width.A, Width.A), // 210 cmp
			regular(Operation.COMPARE_A, Mode.STACK_INDIRECT_Y, Width.A, Width.A), // 211 cmp
			irregular(Operation.PUSH_WORD, Mode.DIRECT_INDIRECT, Width.NONE, Width.NONE), // 212 pea
			regular(Operation.COMPARE_A, Mode.DIRECT_X, Width.A, Width.A), // 213 cmp
			regular(Operation.DECREMENT, Mode.DIRECT_X, Width.A, Width.A), // 214 dec
			regular(Operation.COMPARE_A, Mode.RETURN_INDIRECT_Y, Width.A, Width.A), // 215 cmp
			regular(Operation.CLEAR_DECIMAL, Mode.NONE, Width.NONE, Width.NONE), // 216 cld
			regular(Operation.COMPARE_A, Mode.ABSOLUTE_Y, Width.A, Width.A), // 217 cmp
			irregular(Operation.PUSH_X, Mode.NONE, Width.X, Width.NONE), // 218 phx
			irregular(Operation.HALT, Mode.NONE, Width.NONE, Width.NONE), // 219 stp
			irregular(Operation.I_TO_X, Mode.NONE, Width.X, Width.X), // 220 tix
			regular(Operation.COMPARE_A, Mode.ABSOLUTE_X, Width.A, Width.A), // 221 cmp
			regular(Operation.DECREMENT, Mode.ABSOLUTE_X, Width.A, Width.A), // 222 dec
			irregular(Operation.PUSH_D, Mode.NONE, Width.A, Width.NONE), // 223 phd
			regular(Operation.COMPARE_X, Mode.IMMEDIATE_X, Width.X, Width.X), // 224 cpx
			regular(Operation.SUBTRACT, Mode.DIRECT_X_INDIRECT, Width.A, Width.A), // 225 sbc
			irregular(Operation.SET_FLAGS, Mode.IMMEDIATE_BYTE, Width.NONE, Width.NONE), // 226 sep
			regular(Operation.SUBTRACT, Mode.STACK, Width.A, Width.A), // 227 sbc
			regular(Operation.COMPARE_X, Mode.DIRECT, Width.X, Width.X), // 228 cpx
			regular(Operation.SUBTRACT, Mode.DIRECT, Width.A, Width.A), // 229 sbc
			regular(Operation.INCREMENT, Mode.DIRECT, Width.A, Width.A), // 230 inc
			regular(Operation.SUBTRACT, Mode.RETURN, Width.A, Width.A), // 231 sbc
			irregular(Operation.INCREMENT_X, Mode.NONE, Width.X, Width.A), // 232 inx
			regular(Operation.SUBTRACT, Mode.IMMEDIATE_A, Width.A, Width.A), // 233 sbc
			irregular(Operation.NOTHING, Mode.NONE, Width.NONE, Width.NONE), // 234 nop
			irregular(Operation.EXCHANGE_HALVES, Mode.NONE, Width.A, Width.NONE), // 235 xba
			regular(Operation.COMPARE_X, Mode.ABSOLUTE, Width.X, Width.X), // 236 cpx
			regular(Operation.SUBTRACT, Mode.ABSOLUTE, Width.A, Width.A), // 237 sbc
			regular(Operation.INCREMENT, Mode.ABSOLUTE, Width.A, Width.A), // 238 inc
			irregular(Operation.MEMORY_MAP, Mode.IMMEDIATE_BYTE, Width.NONE, Width.NONE), // 239 mmu
			regular(Operation.BRANCH_ZERO, Mode.RELATIVE, Width.NONE, Width.NONE), // 240 beq
			regular(Operation.SUBTRACT, Mode.DIRECT_INDIRECT_Y, Width.A, Width.A), // 241 sbc
			regular(Operation.SUBTRACT, Mode.DIRECT_INDIRECT, Width.A, Width.A), // 242 sbc
			regular(Operation.SUBTRACT, Mode.STACK_INDIRECT_Y, Width.A, Width.A), // 243 sbc
			irregular(Operation.PUSH_WORD, Mode.IMMEDIATE_WORD, Width.NONE, Width.NONE), // 244 pea
			regular(Operation.SUBTRACT, Mode.DIRECT_X, Width.A, Width.A), // 245 sbc
			regular(Operation.INCREMENT, Mode.DIRECT_X, Width.A, Width.A), // 246 inc
			regular(Operation.SUBTRACT, Mode.RETURN_INDIRECT_Y, Width.A, Width.A), // 247 sbc
			regular(Operation.SET_DECIMAL, Mode.NONE, Width.NONE, Width.NONE), // 248 sed
			regular(Operation.SUBTRACT, Mode.ABSOLUTE_Y, Width.A, Width.A), // 249 sbc
			irregular(Operation.PULL_X, Mode.NONE, Width.X, Width.X), // 250 plx
			irregular(Operation.EXCHANGE_EMULATION, Mode.NONE, Width.NONE, Width.NONE), // 251 xce
			irregular(Operation.CALL, Mode.ABSOLUTE_X_INDIRECT, Width.NONE, Width.NONE), // 252 jsr
			regular(Operation.SUBTRACT, Mode.ABSOLUTE_X, Width.A, Width.A), // 253 sbc
			regular(Operation.INCREMENT, Mode.ABSOLUTE_X, Width.A, Width.A), // 254 inc
			irregular(Operation.NOTHING, Mode.NONE, Width.NONE, Width.NONE) // 255 und
	};

	private Opcodes() {
	}

	/** The instruction of an opcode from 0 to 255. */
	public static Row of(int opcode) {
		return ROWS[opcode];
	}

	private static Row regular(Operation operation, Mode mode, Width width, Width flags) {
		return new Row(operation, mode, width, flags, true);
	}

	private static Row irregular(Operation operation, Mode mode, Width width, Width flags) {
		return new Row(operation, mode, width, flags, false);
	}
}
