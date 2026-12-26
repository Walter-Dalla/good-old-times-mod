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
	/** Where a cold boot puts its program, and how much of it the processor takes. */
	public static final int BOOT_PROGRAM = 1024;
	public static final int BOOT_LENGTH = 256;
	/** The instructions a tick adds to the debt, and the most it may reach. */
	private static final int PER_TICK = 1000;
	private static final int MOST_OWED = 100_000;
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

	/** The bus addresses of the disk drive and of the monitor the boot program is to use: a cold boot leaves them in bytes 0 and 1. */
	public int diskAddress = 2;
	public int consoleAddress = 1;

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

	/** A processor just placed: as after a cold boot, with no program. */
	public CpuCore() {
		coldBoot(new byte[0]);
	}

	/**
	 * Loads the boot program and halts. What the original leaves as it was stays so: the rest of the memory, the memory
	 * map, {@link #b} and {@link #i}.
	 */
	public void coldBoot(byte[] bootImage) {
		startAddress = MEMORY;
		breakAddress = MEMORY;
		resetStacks();
		pc = BOOT_PROGRAM;
		a = 0;
		x = 0;
		y = 0;
		d = 0;
		carry = false;
		zero = false;
		interruptsOff = false;
		decimal = false;
		broke = false;
		overflow = false;
		negative = false;
		emulation = true;
		shortA = true;
		shortX = true;
		memory[0] = (byte) diskAddress;
		memory[1] = (byte) consoleAddress;
		System.arraycopy(bootImage, 0, memory, BOOT_PROGRAM, Math.min(bootImage.length, BOOT_LENGTH));
		halt();
	}

	/** Starts: a halted processor goes on from where it stopped, a running one starts again at {@link #startAddress}. */
	public void warmBoot() {
		if (running()) {
			resetStacks();
			pc = startAddress;
		}
		debt = 0;
	}

	private void resetStacks() {
		sp = 0x200;
		rp = 0x300;
	}

	public void halt() {
		debt = -1;
	}

	public boolean running() {
		return debt >= 0;
	}

	/**
	 * One tick of the game: runs what is owed, until the program waits or the bus times out; what is left stays owed.
	 *
	 * @return how many instructions ran
	 */
	public int tick(CpuBus bus) {
		if (!running()) {
			return 0;
		}
		timedOut = false;
		device = null;
		waiting = false;
		debt = Math.min(debt + PER_TICK, MOST_OWED);
		int ran = 0;
		while (debt > 0 && !waiting && !timedOut) {
			debt--;
			step(bus);
			ran++;
		}
		return ran;
	}

	/** What the processor answers as a device of the bus: its plain memory, whatever its own bus window covers. */
	public int windowRead(CpuBus bus, int register) {
		return windowEnabled ? plainRead(bus, windowBase + register) : 0;
	}

	public void windowWrite(CpuBus bus, int register, int value) {
		if (windowEnabled) {
			plainWrite(bus, windowBase + register, value);
		}
	}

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
			default -> runOther(row);
		}
	}

	/** The instructions that share no shape with others. */
	private void runOther(Opcodes.Row row) {
		switch (row.operation()) {
			case NOTHING -> {
			}
			case BREAK -> {
				pushWord(pc);
				push(flags());
				broke = true;
				pc = breakAddress;
			}
			case RETURN_FROM_BREAK -> {
				flags(pull());
				pc = pullWord();
			}
			case JUMP -> pc = address(row.mode());
			case CALL -> {
				// The address kept is that of the last byte of the call, pushed before the operand is read.
				pushWord(pc + 1);
				pc = address(row.mode());
			}
			// Not masked: the next fetch asks for what lies past the end of the memory.
			case RETURN -> pc = pullWord() + 1;
			case WAIT -> waiting = true;
			case HALT -> {
				halt();
				bus.fire();
			}

			case THREAD_ENTER -> {
				returnPushWord(i);
				i = pc + 2;
				pc = word(pc);
			}
			case THREAD_JUMP -> {
				pc = word(i);
				i += 2;
			}
			case THREAD_LOAD_A -> {
				a = read(i, wide(row.width()));
				i += wide(row.width()) ? 2 : 1;
			}
			case X_TO_I -> {
				i = x;
				sign(x, row.flags());
			}
			case I_TO_X -> x = moved(i, row);

			case INCREMENT_A -> a = stepped(a, 1, row);
			case DECREMENT_A -> a = stepped(a, -1, row);
			case INCREMENT_X -> x = stepped(x, 1, row);
			case DECREMENT_X -> x = stepped(x, -1, row);
			case INCREMENT_Y -> y = stepped(y, 1, row);
			case DECREMENT_Y -> y = stepped(y, -1, row);
			case SHIFT_LEFT_A -> changeA(Opcodes.Operation.SHIFT_LEFT, row);
			case SHIFT_RIGHT_A -> changeA(Opcodes.Operation.SHIFT_RIGHT, row);
			case ROTATE_LEFT_A -> changeA(Opcodes.Operation.ROTATE_LEFT, row);
			case ROTATE_RIGHT_A -> changeA(Opcodes.Operation.ROTATE_RIGHT, row);
			// The one bit test whose zero flag means that no bit is shared.
			case BIT_TEST_IMMEDIATE -> zero = (operand(row) & a) == 0;

			case X_TO_A -> a = moved(x, row);
			case D_TO_A -> a = moved(d, row);
			case Y_TO_A -> {
				a = wide(row.width()) ? y : y & 0xFF;
				// Of Y, not of what A now holds.
				sign(y, row.flags());
			}
			case A_TO_X -> x = moved(a, row);
			case A_TO_Y -> y = moved(a, row);
			case S_TO_X -> x = moved(sp, row);
			case R_TO_X -> x = moved(rp, row);
			case X_TO_Y -> {
				y = x;
				sign(y, row.flags());
			}
			case Y_TO_X -> {
				x = y;
				sign(x, row.flags());
			}
			case X_TO_S -> {
				sp = wide(row.width()) ? x : sp & 0xFF00 | x & 0xFF;
				sign(x, row.flags());
			}
			case X_TO_R -> {
				if (wide(row.width())) {
					rp = x;
				} else {
					// With a short X it is the other stack pointer that moves, to the page of this one.
					sp = rp & 0xFF00 | x & 0xFF;
				}
				sign(rp, row.flags());
			}
			case A_TO_D -> {
				d = wide(row.width()) ? a : a | b << 8;
				sign(a, row.flags());
			}
			case CLEAR_HIGH_HALVES -> {
				d = 0;
				b = 0;
			}
			case EXTEND_SIGN -> {
				d = (a & top(row.width())) > 0 ? 0xFFFF : 0;
				b = d & 0xFF;
			}
			case EXCHANGE_HALVES -> {
				if (wide(row.width())) {
					a = a >> 8 & 0xFF | a << 8 & 0xFF00;
				} else {
					int low = a;
					a = b;
					b = low;
				}
			}

			case PUSH_FLAGS -> push(flags());
			case PULL_FLAGS -> flags(pull());
			case CLEAR_FLAGS -> {
				int kept = flags();
				flags(kept & ~fetch());
			}
			case SET_FLAGS -> {
				int kept = flags();
				flags(kept | fetch());
			}
			case EXCHANGE_EMULATION -> exchangeEmulation();
			case MEMORY_MAP -> map(fetch());

			case PUSH_A -> push(a, row);
			case PUSH_X -> push(x, row);
			case PUSH_Y -> push(y, row);
			case PUSH_D -> push(d, row);
			case PUSH_WORD -> pushWord(address(row.mode()));
			case PULL_A -> {
				a = pull(row);
				sign(a, row.flags());
			}
			case PULL_X -> {
				x = pull(row);
				sign(x, row.flags());
			}
			case PULL_Y -> {
				y = pull(row);
				sign(y, row.flags());
			}
			case PULL_D -> d = pull(row);

			case RETURN_PUSH_A -> returnPush(a, row);
			case RETURN_PUSH_X -> returnPush(x, row);
			case RETURN_PUSH_Y -> returnPush(y, row);
			case RETURN_PUSH_I -> returnPushWord(i);
			case RETURN_PUSH_WORD -> returnPushWord(address(row.mode()));
			case RETURN_PULL_A -> {
				a = returnPull(row);
				sign(a, row.flags());
			}
			case RETURN_PULL_X -> {
				x = returnPull(row);
				sign(x, row.flags());
			}
			case RETURN_PULL_Y -> {
				y = returnPull(row);
				sign(y, row.flags());
			}
			case RETURN_PULL_I -> {
				i = returnPullWord();
				sign(i, row.flags());
			}
			default -> throw new IllegalStateException("No such operation: " + row.operation());
		}
	}

	/** What a register takes from another: cut only when it is itself 8 bits wide. */
	private int moved(int value, Opcodes.Row row) {
		int taken = wide(row.width()) ? value : value & 0xFF;
		sign(taken, row.flags());
		return taken;
	}

	private int stepped(int value, int by, Opcodes.Row row) {
		int next = value + by & (wide(row.width()) ? 0xFFFF : 0xFF);
		sign(next, row.flags());
		return next;
	}

	private void changeA(Opcodes.Operation operation, Opcodes.Row row) {
		a = change(operation, a);
		sign(a, row.flags());
	}

	/** The flags as one byte, as the stack and a save hold them; the break and emulation flags are not in it. */
	public int flags() {
		return bit(carry, 0) | bit(zero, 1) | bit(interruptsOff, 2) | bit(decimal, 3) | bit(shortX, 4) | bit(shortA, 5) | bit(overflow, 6)
				| bit(negative, 7);
	}

	private static int bit(boolean flag, int place) {
		return flag ? 1 << place : 0;
	}

	/**
	 * Takes the flags from one byte. Under emulation the two widths are not taken: both become 16 bits, the opposite of
	 * what emulation starts with, and A is not joined with {@link #b}.
	 */
	public void flags(int flags) {
		carry = (flags & 1) != 0;
		zero = (flags & 1 << 1) != 0;
		interruptsOff = (flags & 1 << 2) != 0;
		decimal = (flags & 1 << 3) != 0;
		overflow = (flags & 1 << 6) != 0;
		negative = (flags & 1 << 7) != 0;
		if (emulation) {
			shortX = false;
			shortA = false;
			return;
		}
		shortX = (flags & 1 << 4) != 0;
		if (shortX) {
			x &= 0xFF;
			y &= 0xFF;
		}
		boolean toShort = (flags & 1 << 5) != 0;
		if (toShort && !shortA) {
			splitA();
		} else if (!toShort && shortA) {
			a |= b << 8;
		}
		shortA = toShort;
	}

	/** Leaves the low half in A and the rest in B. */
	private void splitA() {
		b = a >> 8;
		a &= 0xFF;
	}

	/** Swaps the carry and the emulation flag; entering emulation makes every register 8 bits wide. */
	private void exchangeEmulation() {
		if (emulation == carry) {
			return;
		}
		carry = emulation;
		emulation = !emulation;
		if (emulation) {
			if (!shortA) {
				b = a >> 8;
			}
			shortA = true;
			shortX = true;
			a &= 0xFF;
			x &= 0xFF;
			y &= 0xFF;
		}
	}

	/** The instruction of the memory map: below 128 a function sets one thing, from 128 on it reads it back or turns it off. */
	private void map(int function) {
		switch (function) {
			case 0 -> {
				int address = a & 0xFF;
				if (address != deviceAddress) {
					// The device kept stays until the next tick, so this tick is over.
					if (device != null) {
						timedOut = true;
					}
					deviceAddress = address;
				}
			}
			case 1 -> busBase = a;
			case 2 -> busEnabled = true;
			case 3 -> windowBase = a;
			case 4 -> windowEnabled = true;
			case 5 -> breakAddress = a;
			case 6 -> startAddress = a;
			case 128 -> a = deviceAddress;
			case 129 -> readBack(busBase);
			case 130 -> busEnabled = false;
			case 131 -> readBack(windowBase);
			case 132 -> windowEnabled = false;
			case 133 -> readBack(breakAddress);
			case 134 -> readBack(startAddress);
			default -> {
			}
		}
	}

	private void readBack(int address) {
		a = address;
		if (shortA) {
			splitA();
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

	/** Under emulation the stack stays in its page. */
	private int movedStack(int by) {
		return emulation ? sp + by & 0xFF | sp & 0xFF00 : sp + by & 0xFFFF;
	}

	private void push(int value) {
		sp = movedStack(-1);
		write(sp, value);
	}

	private void pushWord(int value) {
		push(value >> 8);
		push(value & 0xFF);
	}

	private void push(int value, Opcodes.Row row) {
		if (wide(row.width())) {
			pushWord(value);
		} else {
			push(value);
		}
	}

	private int pull() {
		int value = read(sp);
		sp = movedStack(1);
		return value;
	}

	private int pullWord() {
		int low = pull();
		return low | pull() << 8;
	}

	private int pull(Opcodes.Row row) {
		return wide(row.width()) ? pullWord() : pull();
	}

	private void returnPush(int value) {
		rp = rp - 1 & 0xFFFF;
		write(rp, value);
	}

	private void returnPushWord(int value) {
		returnPush(value >> 8);
		returnPush(value & 0xFF);
	}

	private void returnPush(int value, Opcodes.Row row) {
		if (wide(row.width())) {
			returnPushWord(value);
		} else {
			returnPush(value);
		}
	}

	private int returnPull() {
		int value = read(rp);
		rp = rp + 1 & 0xFFFF;
		return value;
	}

	private int returnPullWord() {
		int low = returnPull();
		return low | returnPull() << 8;
	}

	private int returnPull(Opcodes.Row row) {
		return wide(row.width()) ? returnPullWord() : returnPull();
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
