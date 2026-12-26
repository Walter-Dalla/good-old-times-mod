package com.goodoldtimes.redpower.control;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.control.Opcodes.Mode;
import com.goodoldtimes.redpower.control.Opcodes.Width;

/**
 * The processor of RedPower 2's computer: its registers, its first 8 KiB and its memory map. No Minecraft class; what
 * lies outside is asked of a {@link CpuBus}. {@link Opcodes} says what each instruction is.
 *
 * <p>It resembles a processor that was once sold and is not one: where the two differ, a program written for the
 * original counts on the difference, so nothing here is to be corrected by a manual. A register is masked only where
 * the original masks it, so several of them can hold more than 16 bits, or a negative number that came off the bus.
 */
public final class CpuCore {
	/** The memory the processor has of its own, in bytes; a bank beyond it is as large. */
	public static final int MEMORY = 8192;
	/** How many addresses a device of the bus covers. */
	private static final int WINDOW = 256;

	public final byte[] memory = new byte[MEMORY];

	/** The accumulator. While it is 8 bits wide, {@link #b} keeps its high half. */
	public int a;
	public int b;
	public int x;
	public int y;
	/** The stack pointer. It is on the last byte pushed, not on the free one below it. */
	public int sp;
	/** The pointer of the second stack, where a Forth keeps its return addresses. */
	public int rp;
	/** Where the next word of a Forth thread is. Never masked. */
	public int i;
	/** The high half of a product or of a dividend, and the remainder. */
	public int d;
	public int pc;

	public boolean carry;
	public boolean zero;
	public boolean interruptsOff;
	public boolean decimal;
	public boolean broke;
	public boolean overflow;
	public boolean negative;
	public boolean emulation;
	/** A and the memory it works with are 8 bits wide. */
	public boolean shortA;
	/** X and Y are 8 bits wide. */
	public boolean shortX;

	/** Where the break instruction goes. */
	public int breakAddress;
	/** Where a start goes when the processor is running. */
	public int startAddress;

	/** Where the 256 registers of a device show in the memory of the processor, while {@link #busEnabled}. */
	public int busBase;
	public boolean busEnabled;
	/** The bus address of the device that shows there. */
	public int deviceAddress;
	/** The memory other devices see when they ask this processor for its registers, while {@link #windowEnabled}. */
	public int windowBase;
	public boolean windowEnabled;

	/** How many instructions it may still run; below 0 the processor is halted. */
	public int debt = -1;

	/** The device that answered in this tick. The three fields from here on last one tick and are not saved. */
	public CpuBus.@Nullable Device device;
	/** No device answered, or the address changed while one was kept: the tick is over. */
	public boolean timedOut;
	/** The program asked to wait for the next tick. */
	public boolean waiting;

	/** The outside, while an instruction runs. */
	private CpuBus bus;

	/** Runs one instruction. What it asks of the bus may leave {@link #timedOut} set; it goes to its end all the same. */
	public void step(CpuBus bus) {
		this.bus = bus;
		int opcode = fetch();
		// A byte that a device answered below zero is no instruction.
		if (opcode >= 0 && opcode <= 255) {
			run(Opcodes.of(opcode));
		}
	}

	private void run(Opcodes.Row row) {
		switch (row.operation()) {
			case LOAD_A -> {
				a = operand(row);
				sign(a, row.flags());
			}
			case LOAD_X -> {
				x = operand(row);
				sign(x, row.flags());
			}
			case LOAD_Y -> {
				y = operand(row);
				sign(y, row.flags());
			}
			case STORE_A -> write(address(row.mode()), a, wide(row.width()));
			case STORE_X -> write(address(row.mode()), x, wide(row.width()));
			case STORE_Y -> write(address(row.mode()), y, wide(row.width()));
			case STORE_ZERO -> write(address(row.mode()), 0, wide(row.width()));
			case COMPARE_A -> compare(a, row);
			case COMPARE_X -> compare(x, row);
			case COMPARE_Y -> compare(y, row);
			case OR -> {
				a |= operand(row);
				sign(a, row.flags());
			}
			case AND -> {
				a &= operand(row);
				sign(a, row.flags());
			}
			case EXCLUSIVE_OR -> {
				a ^= operand(row);
				sign(a, row.flags());
			}
			case ADD -> {
				add(operand(row));
				sign(a, row.flags());
			}
			case SUBTRACT -> {
				subtract(operand(row));
				sign(a, row.flags());
			}
			case MULTIPLY -> multiply(operand(row));
			case DIVIDE -> divide(operand(row));
			case BIT_TEST -> {
				int value = operand(row);
				negative = (value & top(row.flags())) > 0;
				overflow = (value & top(row.flags()) >> 1) > 0;
				testBits(value);
			}
			// Both only change A: the memory they test is left as it was.
			case TEST_AND_SET -> {
				int value = operand(row);
				testBits(value);
				a |= value;
			}
			case TEST_AND_CLEAR -> {
				int value = operand(row);
				testBits(value);
				a &= ~value;
			}
			case SHIFT_LEFT, SHIFT_RIGHT, ROTATE_LEFT, ROTATE_RIGHT, INCREMENT, DECREMENT -> {
				int address = address(row.mode());
				int value = change(row.operation(), read(address, wide(row.width())));
				sign(value, row.flags());
				write(address, value, wide(row.width()));
			}
			case BRANCH_PLUS -> branch(!negative);
			case BRANCH_MINUS -> branch(negative);
			case BRANCH_NO_OVERFLOW -> branch(!overflow);
			case BRANCH_OVERFLOW -> branch(overflow);
			case BRANCH_NO_CARRY -> branch(!carry);
			case BRANCH_CARRY -> branch(carry);
			case BRANCH_NOT_ZERO -> branch(!zero);
			case BRANCH_ZERO -> branch(zero);
			case BRANCH_ALWAYS -> branch(true);
			case CLEAR_CARRY -> carry = false;
			case SET_CARRY -> carry = true;
			case CLEAR_INTERRUPT -> interruptsOff = false;
			case SET_INTERRUPT -> interruptsOff = true;
			case CLEAR_DECIMAL -> decimal = false;
			case SET_DECIMAL -> decimal = true;
			case CLEAR_OVERFLOW -> overflow = false;
			default -> throw new IllegalStateException("No such operation: " + row.operation());
		}
	}

	private boolean wide(Width width) {
		return !(width == Width.A ? shortA : shortX);
	}

	/** The top bit of a value of a width. */
	private int top(Width width) {
		return wide(width) ? 0x8000 : 0x80;
	}

	private int maskA() {
		return shortA ? 0xFF : 0xFFFF;
	}

	/** The negative and zero flags of a value. The zero flag looks at the whole of it, whatever its width. */
	private void sign(int value, Width width) {
		negative = (value & top(width)) > 0;
		zero = value == 0;
	}

	/** The zero flag of a test with memory is set when they do share a bit, the other way round from the immediate test. */
	private void testBits(int value) {
		zero = (value & a) > 0;
	}

	private void compare(int register, Opcodes.Row row) {
		int difference = register - operand(row);
		carry = difference >= 0;
		sign(difference, row.flags());
	}

	private void branch(boolean taken) {
		int distance = (byte) fetch();
		if (taken) {
			pc = pc + distance & 0xFFFF;
		}
	}

	/** What a shift, a rotation or a step of one makes of a value as wide as A, with the carry it leaves. */
	private int change(Opcodes.Operation operation, int value) {
		boolean carried = carry;
		return switch (operation) {
			case SHIFT_LEFT, ROTATE_LEFT -> {
				carry = (value & top(Width.A)) > 0;
				yield (value << 1 | (operation == Opcodes.Operation.ROTATE_LEFT && carried ? 1 : 0)) & maskA();
			}
			case SHIFT_RIGHT, ROTATE_RIGHT -> {
				carry = (value & 1) > 0;
				yield value >>> 1 | (operation == Opcodes.Operation.ROTATE_RIGHT && carried ? top(Width.A) : 0);
			}
			case INCREMENT -> value + 1 & maskA();
			case DECREMENT -> value - 1 & maskA();
			default -> throw new IllegalArgumentException("Changes no value: " + operation);
		};
	}

	private void add(int value) {
		if (shortA && decimal) {
			int low = (a & 0x0F) + (value & 0x0F) + (carry ? 1 : 0);
			if (low > 9) {
				low = (low + 6 & 0x0F) + 0x10;
			}
			int sum = (a & 0xF0) + (value & 0xF0) + low;
			// Above 160, not from it on: fifty and fifty stay A0.
			if (sum > 0xA0) {
				sum += 0x60;
			}
			// A plain hundred, so that the carry comes from the digits 65 on.
			carry = sum > 100;
			overflow = false;
			a = sum & 0xFF;
			return;
		}
		int sum = a + value + (carry ? 1 : 0);
		carry = sum > maskA();
		overflow = ((sum ^ a) & (sum ^ value) & top(Width.A)) > 0;
		a = sum & maskA();
	}

	private void subtract(int value) {
		int borrow = carry ? 0 : 1;
		if (shortA && decimal) {
			int low = (a & 0x0F) - (value & 0x0F) - borrow;
			if (low < 0) {
				low = (low - 6 & 0x0F) - 0x10;
			}
			int difference = (a & 0xF0) - (value & 0xF0) + low;
			if (difference < 0) {
				difference -= 0x60;
			}
			// The carry is that of a result below a plain hundred, whether it borrowed or not.
			carry = difference < 100;
			overflow = false;
			a = difference & 0xFF;
			return;
		}
		int difference = a - value - borrow;
		carry = (difference & maskA() + 1) == 0;
		overflow = ((difference ^ a) & (difference ^ -value) & top(Width.A)) > 0;
		a = difference & maskA();
	}

	/** A number as wide as A read with its sign. */
	private int signed(int value) {
		return shortA ? (byte) value : (short) value;
	}

	/** A times the value: the low half in A, the high half in D. The carry asks for numbers with a sign. */
	private void multiply(int value) {
		// Without a sign a product of two 16-bit numbers may still pass 31 bits and count as negative.
		int product = carry ? signed(value) * signed(a) : value * a;
		a = product & maskA();
		d = product >> (shortA ? 8 : 16) & maskA();
		negative = product < 0;
		zero = product == 0;
		overflow = d != 0 && d != maskA();
	}

	/** D and A together divided by the value: the quotient in A, the remainder in D. The carry asks for numbers with a sign. */
	private void divide(int value) {
		int divisor = carry ? signed(value) : value;
		// The second test is for a device that answers a number no byte holds; the original would stop the game.
		if (value == 0 || divisor == 0) {
			a = 0;
			d = 0;
			overflow = true;
			zero = false;
			negative = false;
			return;
		}
		int dividend = (carry ? signed(d) : d) << (shortA ? 8 : 16) | a;
		long quotient = carry ? dividend / divisor : (long) dividend / divisor;
		d = dividend % divisor & maskA();
		a = (int) quotient & maskA();
		overflow = carry ? quotient >= top(Width.A) || quotient < -top(Width.A) : quotient > maskA();
		zero = a == 0;
		negative = quotient < 0;
	}

	/** The value an instruction works with: what follows it, or what is at its address. */
	private int operand(Opcodes.Row row) {
		boolean wide = wide(row.width());
		return switch (row.mode()) {
			case IMMEDIATE_A, IMMEDIATE_X -> wide ? fetchWord() : fetch();
			default -> read(address(row.mode()), wide);
		};
	}

	/** Reads what follows an instruction and makes its address, or the word it stands for. */
	private int address(Mode mode) {
		return switch (mode) {
			case DIRECT -> fetch();
			case DIRECT_X -> direct(x);
			case DIRECT_Y -> direct(y);
			case STACK -> fetch() + sp & 0xFFFF;
			case RETURN -> fetch() + rp & 0xFFFF;
			case STACK_INDIRECT_Y -> word(fetch() + sp & 0xFFFF) + y & 0xFFFF;
			case RETURN_INDIRECT_Y -> word(fetch() + rp & 0xFFFF) + y & 0xFFFF;
			case DIRECT_INDIRECT -> word(fetch());
			case DIRECT_X_INDIRECT -> word(fetch() + x & 0xFF);
			case DIRECT_INDIRECT_Y -> word(fetch()) + y & 0xFFFF;
			case ABSOLUTE, IMMEDIATE_WORD -> fetchWord();
			case ABSOLUTE_X -> fetchWord() + x & 0xFFFF;
			case ABSOLUTE_Y -> fetchWord() + y & 0xFFFF;
			case ABSOLUTE_INDIRECT -> word(fetchWord());
			case ABSOLUTE_X_INDIRECT -> word(fetchWord() + x & 0xFFFF);
			case AHEAD -> {
				int distance = fetch();
				yield pc + distance;
			}
			case NONE, IMMEDIATE_A, IMMEDIATE_X, IMMEDIATE_BYTE, RELATIVE ->
				throw new IllegalArgumentException("Makes no address: " + mode);
		};
	}

	private int direct(int index) {
		int address = fetch() + index;
		return shortX ? address & 0xFF : address;
	}

	private int fetch() {
		int value = read(pc);
		pc = pc + 1 & 0xFFFF;
		return value;
	}

	private int fetchWord() {
		int low = fetch();
		return low | fetch() << 8;
	}

	private int word(int address) {
		return read(address, true);
	}

	private int read(int address, boolean wide) {
		int value = read(address);
		return wide ? value | read(address + 1) << 8 : value;
	}

	private void write(int address, int value, boolean wide) {
		write(address, value);
		if (wide) {
			write(address + 1, value >> 8);
		}
	}

	/** Reads one place: a register of the device in the bus window, as it answers it, or a byte of memory. */
	private int read(int address) {
		if (!onBus(address)) {
			return plainRead(bus, address);
		}
		CpuBus.Device found = device();
		return found == null ? 0 : found.read(address - busBase);
	}

	private void write(int address, int value) {
		if (!onBus(address)) {
			plainWrite(bus, address, value);
			return;
		}
		CpuBus.Device found = device();
		if (found != null) {
			found.write(address - busBase, value & 0xFF);
		}
	}

	/** Looks at the address as it is, before it wraps: one past 0xFFFF may still be in the window. */
	private boolean onBus(int address) {
		return busEnabled && address >= busBase && address < busBase + WINDOW;
	}

	/** The device of this tick, searched only while there is none. */
	private CpuBus.@Nullable Device device() {
		if (device == null) {
			device = bus.find(deviceAddress);
		}
		if (device == null) {
			timedOut = true;
		}
		return device;
	}

	private int plainRead(CpuBus bus, int address) {
		int place = address & 0xFFFF;
		return place < MEMORY ? memory[place] & 0xFF : bus.readBank(place / MEMORY - 1, place % MEMORY);
	}

	private void plainWrite(CpuBus bus, int address, int value) {
		int place = address & 0xFFFF;
		if (place < MEMORY) {
			memory[place] = (byte) value;
		} else {
			bus.writeBank(place / MEMORY - 1, place % MEMORY, value);
		}
	}
}
