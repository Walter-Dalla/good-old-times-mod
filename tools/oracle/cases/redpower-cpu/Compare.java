import java.util.Arrays;
import java.util.Random;

import com.goodoldtimes.redpower.control.CpuBus;
import com.goodoldtimes.redpower.control.CpuCore;
import com.goodoldtimes.redpower.control.Opcodes;
import eloraam.control.Original;
import eloraam.core.IRedbusConnectable;
import net.minecraft.world.World;

/**
 * One instruction of the original processor and one of CpuCore from the same random state, for each opcode and for a
 * fetch that is no opcode; then every field, every byte of memory and everything asked of the bus must be the same.
 * Half the states are aimed: a first run of the original says which addresses the instruction asks for, and the bus
 * window is then laid over one of them. Arguments: --only regular (the rows the table does not mark irregular),
 * --sample (fewer states).
 */
public final class Compare {
	static final String[] FIELDS = {"a", "b", "x", "y", "sp", "rp", "i", "d", "pc", "carry", "zero", "interruptsOff", "decimal", "broke",
			"overflow", "negative", "emulation", "shortA", "shortX", "breakAddress", "startAddress", "busBase", "busEnabled", "deviceAddress",
			"windowBase", "windowEnabled", "debt", "timedOut", "waiting", "kept"};
	static final int A = 0, B = 1, X = 2, Y = 3, SP = 4, RP = 5, I = 6, D = 7, PC = 8, CARRY = 9, NEGATIVE = 15, EMULATION = 16, SHORT_A = 17,
			SHORT_X = 18, BREAK = 19, START = 20, BASE = 21, ENABLED = 22, DEVICE = 23, WINDOW = 24, WINDOW_ENABLED = 25, DEBT = 26,
			TIMED_OUT = 27, WAITING = 28, KEPT = 29;
	/** A row of its own: the fetch answers a number that is no opcode. */
	static final int NO_OPCODE = 256;
	static final int[] MAP_FUNCTIONS = {0, 1, 2, 3, 4, 5, 6, 128, 129, 130, 131, 132, 133, 134};
	static final int[] SPECIAL = {0, 1, 0x7F, 0x80, 0xFF, 0x7FFF, 0x8000, 0xFFFF};
	private static final int FIND = 1, READ = 2, WRITE = 3, FIRE = 4;

	/** One side's outside: the modules, a device that gives the answers of the state, and a record of all that is asked. */
	static final class Side implements CpuBus, CpuBus.Device, IRedbusConnectable, World.Outside {
		final byte[][] banks = new byte[7][8192];
		int modules;
		int[] answers;
		/** Bit n: search number n finds a device. */
		int present;
		int reads, searches, count;
		final int[] events = new int[8192];

		void start(State state) {
			modules = state.modules;
			answers = state.answers;
			present = state.present;
			reads = searches = count = 0;
		}

		private void note(int event) {
			if (count < events.length) {
				events[count++] = event;
			}
		}

		@Override
		public Side find(int address) {
			note(FIND << 24 | address & 0xFFFFFF);
			return (present >> (searches++ & 31) & 1) != 0 ? this : null;
		}

		@Override
		public int read(int register) {
			note(READ << 24 | register & 0xFFFFFF);
			return answers[reads++ % answers.length];
		}

		@Override
		public void write(int register, int value) {
			note(WRITE << 24 | register & 0xFFFFFF);
			note(value);
		}

		@Override
		public int rbRead(int register) {
			return read(register);
		}

		@Override
		public void rbWrite(int register, int value) {
			write(register, value);
		}

		@Override
		public int readBank(int bank, int offset) {
			return (modules >> bank & 1) == 0 ? 255 : banks[bank][offset] & 0xFF;
		}

		@Override
		public void writeBank(int bank, int offset, int value) {
			if ((modules >> bank & 1) != 0) {
				banks[bank][offset] = (byte) value;
			}
		}

		@Override
		public void fire() {
			note(FIRE << 24);
		}
	}

	/** All that is drawn but the memory. */
	static final class State {
		final int[] fields = new int[FIELDS.length];
		final int[] answers = new int[64];
		int modules;
		int present;
	}

	final Side theirs = new Side();
	final Side ours = new Side();
	final Original original = new Original(theirs.banks);
	final CpuCore core = new CpuCore();
	final Random random;

	Compare(long seed) {
		random = new Random(seed);
		original.i.outside = theirs;
	}

	private static int n(boolean value) {
		return value ? 1 : 0;
	}

	int[] coreFields() {
		return new int[] {core.a, core.b, core.x, core.y, core.sp, core.rp, core.i, core.d, core.pc, n(core.carry), n(core.zero),
				n(core.interruptsOff), n(core.decimal), n(core.broke), n(core.overflow), n(core.negative), n(core.emulation), n(core.shortA),
				n(core.shortX), core.breakAddress, core.startAddress, core.busBase, n(core.busEnabled), core.deviceAddress, core.windowBase,
				n(core.windowEnabled), core.debt, n(core.timedOut), n(core.waiting), n(core.device != null)};
	}

	void coreFields(int[] f) {
		core.a = f[0];
		core.b = f[1];
		core.x = f[2];
		core.y = f[3];
		core.sp = f[4];
		core.rp = f[5];
		core.i = f[6];
		core.d = f[7];
		core.pc = f[8];
		core.carry = f[9] > 0;
		core.zero = f[10] > 0;
		core.interruptsOff = f[11] > 0;
		core.decimal = f[12] > 0;
		core.broke = f[13] > 0;
		core.overflow = f[14] > 0;
		core.negative = f[15] > 0;
		core.emulation = f[16] > 0;
		core.shortA = f[17] > 0;
		core.shortX = f[18] > 0;
		core.breakAddress = f[19];
		core.startAddress = f[20];
		core.busBase = f[21];
		core.busEnabled = f[22] > 0;
		core.deviceAddress = f[23];
		core.windowBase = f[24];
		core.windowEnabled = f[25] > 0;
		core.debt = f[26];
		core.timedOut = f[27] > 0;
		core.waiting = f[28] > 0;
		core.device = f[29] > 0 ? ours : null;
	}

	// --- drawing ---

	private boolean chance(int percent) {
		return random.nextInt(100) < percent;
	}

	private int special() {
		return SPECIAL[random.nextInt(SPECIAL.length)];
	}

	/** What a register of data holds: mostly a number of its width, at times one that a mask missed or a negative one. */
	private int data(boolean isShort) {
		int kind = random.nextInt(100);
		if (kind < 25) {
			return isShort ? special() & 0xFF : special();
		}
		if (kind < 90) {
			return random.nextInt(isShort ? 0x100 : 0x10000);
		}
		return kind < 95 ? random.nextInt(0x10000) : -1 - random.nextInt(0x100);
	}

	/** An address, one time in four beside the end or the start of the memory; {@code past} = how far beyond 0xFFFF it may be. */
	private int place(int past) {
		if (chance(75)) {
			return random.nextInt(0x10000);
		}
		return random.nextBoolean() ? 0xFFFB + random.nextInt(5 + past) : random.nextInt(5);
	}

	State draw(int opcode) {
		State state = new State();
		int[] f = state.fields;
		for (int flag = CARRY; flag <= SHORT_X; flag++) {
			f[flag] = random.nextInt(2);
		}
		f[A] = data(f[SHORT_A] > 0);
		f[B] = chance(90) ? random.nextInt(0x100) : random.nextInt(0x10000) - 0x100;
		f[X] = data(f[SHORT_X] > 0);
		f[Y] = data(f[SHORT_X] > 0);
		f[SP] = place(0);
		f[RP] = place(0);
		f[I] = chance(15) ? 0x10000 + random.nextInt(0x20000) : place(5);
		f[D] = chance(30) ? random.nextInt(4) : data(f[SHORT_A] > 0);
		f[PC] = place(1);
		f[BREAK] = random.nextInt(0x10000);
		f[START] = random.nextInt(0x10000);
		f[BASE] = random.nextInt(0x10000);
		f[ENABLED] = random.nextInt(2);
		f[DEVICE] = chance(25) ? f[A] & 0xFF : random.nextInt(0x100);
		f[WINDOW] = random.nextInt(0x10000);
		f[WINDOW_ENABLED] = random.nextInt(2);
		f[DEBT] = random.nextInt(100_001);
		f[TIMED_OUT] = random.nextInt(2);
		f[WAITING] = random.nextInt(2);
		f[KEPT] = random.nextInt(2);
		state.modules = random.nextInt(128);
		if (f[PC] >= 8192 && f[PC] < 0x10000) {
			// Without its module the fetch would always give 255.
			state.modules |= 1 << (f[PC] >> 13) - 1;
		}
		state.present = chance(50) ? -1 : random.nextInt();
		for (int k = 0; k < state.answers.length; k++) {
			state.answers[k] = opcode == 239 && chance(50) ? MAP_FUNCTIONS[random.nextInt(MAP_FUNCTIONS.length)] : random.nextInt(384) - 128;
		}
		return state;
	}

	private static byte[] page(byte[] memory, Side side, int address) {
		int bank = ((address & 0xFFFF) >> 13) - 1;
		return bank < 0 ? memory : side.banks[bank];
	}

	/** Puts a byte in both memories, in a module that is not there too. */
	private void poke(int address, int value) {
		page(original.memory, theirs, address)[address & 8191] = (byte) value;
		page(core.memory, ours, address)[address & 8191] = (byte) value;
	}

	void fill() {
		random.nextBytes(original.memory);
		System.arraycopy(original.memory, 0, core.memory, 0, 8192);
		for (int bank = 0; bank < 7; bank++) {
			random.nextBytes(theirs.banks[bank]);
			System.arraycopy(theirs.banks[bank], 0, ours.banks[bank], 0, 8192);
		}
	}

	private void setOriginal(State state) {
		theirs.start(state);
		original.modules(state.modules);
		original.fields(state.fields, theirs);
		original.askedCount = 0;
	}

	/** The addresses the instruction asks for in this state; the state and the memory are left as they were. */
	private int[] rehearse(State state) {
		setOriginal(state);
		original.executeInsn();
		int[] asked = Arrays.copyOf(original.asked, original.askedCount);
		for (int address : asked) {
			page(original.memory, theirs, address)[address & 8191] = page(core.memory, ours, address)[address & 8191];
		}
		return asked;
	}

	/** Lays the bus window over an address. */
	private void window(State state, int address) {
		state.fields[ENABLED] = 1;
		state.fields[BASE] = Math.clamp(address - random.nextInt(256), 0, 0xFFFF);
	}

	/** A state for an opcode, with its bytes in both memories; an odd one is aimed at the bus. */
	State prepare(int opcode, int number) {
		State state = draw(opcode);
		int pc = state.fields[PC];
		if (opcode == NO_OPCODE) {
			window(state, pc);
			state.answers[0] = chance(80) ? -1 - random.nextInt(128) : 256 + random.nextInt(256);
			state.fields[KEPT] |= state.present & 1 ^ 1;
			return state;
		}
		poke(pc, opcode);
		if (opcode == 239 && chance(50)) {
			poke(pc + 1, MAP_FUNCTIONS[random.nextInt(MAP_FUNCTIONS.length)]);
		}
		boolean aimed = (number & 1) != 0;
		boolean valued = chance(40);
		if (aimed || valued) {
			aim(state, aimed, valued);
		}
		if (state.fields[ENABLED] > 0 && state.fields[BASE] <= pc && pc < state.fields[BASE] + 256) {
			// The opcode itself comes from the device.
			state.answers[0] = opcode;
			state.fields[KEPT] |= state.present & 1 ^ 1;
		}
		return state;
	}

	private void aim(State state, boolean aimed, boolean valued) {
		int pc = state.fields[PC];
		int enabled = state.fields[ENABLED];
		state.fields[ENABLED] = 0;
		int[] asked = rehearse(state);
		state.fields[ENABLED] = enabled;
		if (valued && asked.length > 1) {
			// The last place read or written: a value that meets a register or the end of a range.
			int address = asked[asked.length - 1];
			int value = random.nextInt(3) == 0 ? state.fields[random.nextInt(4)] : special();
			if ((address & 0xFFFF) != (pc & 0xFFFF) && (address - 1 & 0xFFFF) != (pc & 0xFFFF)) {
				poke(address - 1, value);
				poke(address, state.fields[SHORT_A] > 0 ? value : value >> 8);
			}
		}
		if (aimed) {
			window(state, asked[random.nextInt(asked.length)]);
		}
	}

	// --- comparing ---

	/** What differs after the same thing was done on both sides, or null. */
	String difference() {
		int[] expected = original.fields();
		int[] actual = coreFields();
		for (int k = 0; k < expected.length; k++) {
			if (expected[k] != actual[k]) {
				return FIELDS[k] + ": original " + expected[k] + ", ours " + actual[k];
			}
		}
		if (theirs.count != ours.count || !Arrays.equals(theirs.events, 0, theirs.count, ours.events, 0, ours.count)) {
			return "bus: original " + events(theirs) + ", ours " + events(ours);
		}
		for (int bank = -1; bank < 7; bank++) {
			byte[] from = bank < 0 ? original.memory : theirs.banks[bank];
			byte[] to = bank < 0 ? core.memory : ours.banks[bank];
			int at = Arrays.mismatch(from, to);
			if (at >= 0) {
				return "memory " + ((bank + 1) * 8192 + at) + ": original " + from[at] + ", ours " + to[at];
			}
		}
		return null;
	}

	private static String events(Side side) {
		StringBuilder text = new StringBuilder("[");
		for (int k = 0; k < Math.min(side.count, 12); k++) {
			text.append(Integer.toHexString(side.events[k])).append(' ');
		}
		return text.append("] of ").append(side.count).toString();
	}

	static String text(State state) {
		StringBuilder text = new StringBuilder();
		for (int k = 0; k < FIELDS.length; k++) {
			text.append(FIELDS[k]).append('=').append(state.fields[k]).append(' ');
		}
		return text + "modules=" + state.modules + " present=" + state.present + " answers=" + Arrays.toString(Arrays.copyOf(state.answers, 6));
	}

	/** Puts the memory of ours back to the original's, after a difference. */
	void level() {
		System.arraycopy(original.memory, 0, core.memory, 0, 8192);
		for (int bank = 0; bank < 7; bank++) {
			System.arraycopy(theirs.banks[bank], 0, ours.banks[bank], 0, 8192);
		}
	}

	private static int states;
	private static int onBus;
	private static int differences;

	private static void opcode(int opcode, int count) {
		Compare both = new Compare(opcode * 7919L + 1);
		both.fill();
		int wrong = 0;
		for (int number = 0; number < count; number++) {
			State state = both.prepare(opcode, number);
			both.setOriginal(state);
			both.ours.start(state);
			both.coreFields(state.fields);
			both.original.executeInsn();
			String difference;
			try {
				both.core.step(both.ours);
				difference = both.difference();
			} catch (RuntimeException e) {
				difference = e.toString();
			}
			states++;
			onBus += both.theirs.count > 0 ? 1 : 0;
			if (difference != null) {
				if (wrong++ == 0) {
					System.out.println("opcode " + opcode + ", state " + number + ": " + difference + "; from " + text(state));
				}
				both.level();
			}
		}
		if (wrong > 0) {
			System.out.println("opcode " + opcode + ": " + wrong + " of " + count + " states differ");
		}
		differences += wrong;
	}

	public static void main(String[] args) {
		boolean regular = args.length == 2 && args[0].equals("--only") && args[1].equals("regular");
		boolean sample = args.length == 1 && args[0].equals("--sample");
		if (args.length > 0 && !regular && !sample) {
			System.err.println("Compare [--only regular | --sample]");
			System.exit(2);
		}
		int rows = 0;
		for (int opcode = 0; opcode <= NO_OPCODE; opcode++) {
			if (!regular || opcode == NO_OPCODE || Opcodes.of(opcode).regular()) {
				// The memory map is fourteen instructions in one.
				opcode(opcode, (sample ? 200 : 2000) * (opcode == 239 ? 14 : 1));
				rows++;
			}
		}
		System.out.println("one instruction: rows=" + rows + " states=" + states + " on the bus=" + onBus + " differences=" + differences);
		System.exit(differences == 0 ? 0 : 1);
	}
}
