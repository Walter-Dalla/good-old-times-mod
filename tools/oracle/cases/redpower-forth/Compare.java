import com.goodoldtimes.redpower.control.CpuBus;
import com.goodoldtimes.redpower.control.CpuCore;
import com.goodoldtimes.redpower.control.DiskRule;
import com.goodoldtimes.redpower.control.DisplayRule;
import eloraam.control.File;
import eloraam.control.ItemStack;
import eloraam.control.NbtCompound;
import eloraam.control.Original;
import eloraam.control.TileDiskDrive;
import eloraam.control.TileDisplay;
import eloraam.control.World;
import eloraam.core.IRedbusConnectable;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.ToLongFunction;

/**
 * The original computer with the original system disk beside ours with ours: the same lines are typed into both, and
 * after each the screen, the cursor, what was written to the I/O expander and the disk in the drive are compared. What
 * each system says when something is wrong is its own: it is learned from the running systems, by doing it wrong once, and
 * taken as the same. A whole run also asks for every word of words.txt in some line, and plants the wrong disks of
 * Faults.java. Usage: Compare [--sample]; exits 1 when something differs, a word is not used or a wrong disk is not caught.
 */
public final class Compare {
	/** One line typed at the prompt each. "@blank" and "@none" change the disk; after "@prompt " only the prompt is compared. */
	private static final String LINES = """
			2 3 + . 2 3 - . 7 6 * . -7 6 * . 300 300 * . 300 300 U* .
			7 2 / . 7 2 MOD . -7 2 /MOD . . 7 -2 /MOD . . 7 0 /MOD . .
			-1 1 M* . . -1 1 UM* . . -300 300 M* . . 1000 1000 UM* . .
			-7 -1 2 FM/MOD . . -7 -1 2 SM/REM . . 7 0 2 UM/MOD . . 5 1 7 UM/MOD . .
			5 1+ . 5 1- . 5 2* . -5 2/ . 5 NEGATE . 5 INVERT . 40000 U. 40000 .
			12 10 AND . 12 10 OR . 12 10 XOR . 1 3 << . 1 16 << . -1 4 U>> . 9 0 U>> .
			3 9 MIN . 3 9 MAX . -3 9 MIN . -3 9 MAX . CELL . 5 CELLS .
			1 2 = . 2 2 = . 1 2 <> . 1 2 < . 2 1 < . 1 2 > . 2 2 <= . 3 2 <= . 2 2 >= .
			-1 1 < . -1 1 U< . -1 1 U> . 0 0= . 5 0= . 5 0<> . -5 0< . 5 0< .
			30000 -30000 < . 30000 -30000 > . 30000 -30000 MAX .
			TRUE . FALSE . BL . SP0 . RP0 . SCRATCH . TIB . RADIX @ . STATE @ .
			TERMADDR @ . DISKADDR @ . IOXADDR @ .
			1 2 DUP .S 0SP 1 2 SWAP .S 0SP 1 2 OVER .S 0SP 1 2 NIP .S 0SP
			1 2 TUCK .S 0SP 1 2 3 ROT .S 0SP 1 2 3 -ROT .S 0SP 1 2 2DUP .S 0SP
			1 2 3 4 2SWAP .S 0SP 1 2 3 4 2OVER .S 0SP 1 2 3 4 2DROP .S DROP .S 0SP
			0 ?DUP .S 0SP 5 ?DUP .S 0SP 7 8 9 2 PICK . DEPTH . 0SP DEPTH .
			5 SP@ @ . SP@ 6 SWAP SP! . DEPTH .
			: R1 5 >R 6 R> . . RP@ RP! 7 . ; R1
			: SQUARE DUP * ; 7 SQUARE . 12 SQUARE .
			: SIGN DUP 0< IF DROP -1 ELSE 0<> IF 1 ELSE 0 THEN THEN ; -5 SIGN . 5 SIGN . 0 SIGN .
			: UPTO 0 DO I . LOOP ; 5 UPTO 1 UPTO
			: DOWN 0 10 DO I . -3 +LOOP ; DOWN
			: STEP 11 1 DO I . 4 +LOOP ; STEP
			: NONE 3 3 ?DO I . LOOP 9 . ; NONE
			: GRID 2 0 DO 3 0 DO J . I . LOOP LOOP ; GRID
			: FIRST 9 0 DO I DUP 4 = IF . LEAVE ELSE DROP THEN LOOP 77 . ; FIRST
			: EARLY 9 0 DO I 3 = IF I . UNLOOP EXIT THEN LOOP 8 . ; EARLY
			: COUNT BEGIN DUP . 1- DUP 0= UNTIL DROP ; 4 COUNT
			: HALVES BEGIN DUP WHILE DUP . 2/ REPEAT DROP ; 20 HALVES
			: FOREVER BEGIN DUP . 1- DUP 0= IF DROP EXIT THEN AGAIN ; 3 FOREVER
			: FACT DUP 1 > IF DUP 1- RECURSE * THEN ; 7 FACT .
			: STAR 42 EMIT ; 5 TIMES STAR : ROW 3 TIMES STAR ; ROW
			: HI ." HELLO, WORLD" ; HI
			: TEXT " ABC DEF" ; TEXT STRLEN . TEXT TYPE TEXT 6 + RSTRLEN .
			: CUT TEXT WORD TYPE 44 EMIT TYPE ; CUT
			: CUT2 " A;B" 59 SPLIT TYPE 44 EMIT TYPE ; CUT2
			: SAME " AB" " AB" STRCMP . " AB" " AC" STRCMP . " AB" " AC" 1 MEMCMP . ; SAME
			: NUMS " 12X" ATOI . " -12" ATOI . " 12" UATOI . 99 UITOA TYPE ; NUMS
			53 ISNUM . 45 ISNUM . 45 ISUNUM . 65 ISUNUM . 57 ISUNUM .
			255 HEX . FF . -1F . 41 ISUNUM . DECIMAL 5X . -X .
			2 RADIX ! 101 . 111 . DECIMAL 65 .
			VARIABLE V 5 V ! 3 V +! V @ . 2 V -! V @ .
			12 CONSTANT DOZEN DOZEN . DOZEN DOZEN * .
			258 V ! V C@ . 7 V C! V @ .
			CREATE LIST3 1 , 2 , 3 ,C 4 ,C LIST3 @ . LIST3 CELL + @ . LIST3 5 + C@ .
			HERE LIST3 - . HERE 10 ALLOT - . HERE LIST3 - .
			: ARRAY CREATE CELLS ALLOT DROP DOES> SWAP CELLS + ; 5 ARRAY A 7 3 A ! 3 A @ . 3 A 0 A - .
			CREATE BUF 20 ALLOT DROP BUF 19 65 FILL 0 BUF 19 + C! BUF TYPE
			BUF 5 66 FILL BUF BUF 10 + 3 MOVE BUF TYPE
			TOP @ HERE - FREE - . (HERE) @ HERE - . TIBPTR @ TIB - . VOCAB @ ' BUF - . PROBE TOP @ - .
			' DUP >NAME TYPE ' SQUARE >NAME NAME> ' SQUARE - .
			: FINDS " SQUARE" FIND LITERAL SQUARE = . " NONE1" FIND . ; FINDS
			5 ' SQUARE EXECUTE . VOCAB @ >NAME TYPE
			: BAD 1 ; : BAD BAD 1+ ; BAD .
			: OLD 1 ; : NEW 2 ; HIDE OLD . REVEAL NEW .
			: SHOUT 33 EMIT ; IMMEDIATE : CALM SHOUT 5 . ; CALM
			: THENALSO POSTPONE THEN 5 . ; IMMEDIATE : W1 IF 1 . THENALSO ; 1 W1 0 W1
			: XT LITERAL SQUARE ; 6 XT EXECUTE .
			: SUM ] 2 . [ 3 . ; SUM
			: ONE 1 ; : TWO 2 ; : THREE 3 ; FORGET TWO ONE . HERE ' ONE - .
			( A COMMENT ) 5 . \\ 6 .
			: NOTED ( IN ) 5 . ; \\ : NOTED 6 . ;
			NOTED
			HEADER K7 34 ,C ' DOCON , 77 , K7 .
			HEADER V7 34 ,C ' DOVAR , 78 , V7 @ .
			: PLUS1 CREATE , (does) ] 34 ,C ' DODOES , [ @ 1+ ; 5 PLUS1 SIX SIX .
			: L9 (lit) ] 9 , [ . ; L9
			: B1 (branch) ] HERE 0 , [ 5 . ] HERE SWAP ! [ 6 . ; B1
			: B2 (?branch) ] HERE 0 , [ 5 . ] HERE SWAP ! [ 6 . ; 1 B2 0 B2
			: D1 3 0 (do) ] 0 , HERE [ I . (loop) ] , [ UNLOOP 9 . ; D1
			: D2 9 0 (do) ] 0 , HERE [ I . 4 (+loop) ] , [ UNLOOP 9 . ; D2
			: D3 (?do) ] HERE 0 , HERE [ I . (loop) ] , [ UNLOOP ] HERE SWAP ! [ 8 . ; 2 0 D3 4 4 D3
			: D4 5 0 (do) ] HERE 0 , [ I . (leave) ] DUP , [ UNLOOP ] HERE SWAP ! [ 7 . ; D4
			: S1 (") ] TIBWORD INSIDE ,S [ TYPE ; S1
			: S2 (.") ] TIBWORD SHOWN ,S [ 4 . ; S2
			: S3 " A TEXT" ,S ; HERE S3 HERE OVER - . TYPE
			41 TIBSPLIT UP TO HERE) TYPE 5 .
			TIBWORD TAKEN TYPE
			: RUNS " 1 . 2 ." INTERPRET ; RUNS
			SPACE 65 EMIT SPACE SPACE 66 EMIT CR 67 EMIT BS 68 EMIT
			5 3 AT-XY 69 EMIT
			200 EMIT 1 EMIT
			60 40 AT-XY 5 .
			3 45 AT-XY 1 . CR 2 . CR 3 . CR 4 . CR 5 . CR 6 .
			PAGE 5 .
			5 49 AT-XY 1 . SCROLL 2 .
			KEY? . KEY . KEY . KEY? .
			ab
			BUF 6 ACCEPT TYPE BUF STRLEN .
			abcdefgh
			TICK 5 . 3 TICKS 6 .
			4660 IOX! IOX@ .
			3 IOXSET 4096 IOXRST 52 IOXRST
			3 RBP! 771 C@ . 1 RBP! 5 . 2 RBP! 898 C@ . 7 RBP! 768 C@ .
			1 . 2 . ABORT 3 .
			: STOPS 1 . QUIT 2 . ; 9 STOPS
			. DEPTH .
			WORDS
			NOPE
			5 NOPE 6 .
			: HALF 5 NOPE
			5 .
			DROP
			1 . DROP DROP 2 .
			FREE 1+ ALLOT 5 .
			' NOPE 5 .
			: OPEN 1 .
			2 .
			3 . ; OPEN
			@prompt COLD
			7 SQUARE .
			@blank
			DISKNAME" MY DISK" 5 .
			DISKID
			1 BLOCK DROP WIPE (blkno) @ . (blkup) @ . (blkbuf) @ HERE 1024 - - .
			0 PP : TRIPLE 3 * ;
			3 PP 14 TRIPLE .
			15 PP 5 .                                                      THE END, CUT HERE
			1 LIST
			FLUSH (blkup) @ .
			2 BLOCK DROP WIPE 0 PP SECOND
			UPDATE 1 BLOCK 10 + C@ .
			1 LOAD
			2 LIST
			0 PP CHANGED
			REVERT 2 BLOCK 6 TYPE
			CREATE SEC 128 ALLOT 128 90 FILL SEC 21 DISKWS SEC 128 0 FILL SEC C@ .
			SEC 21 DISKRS SEC C@ . SEC 127 + C@ . SEC 9 DISKRS SEC C@ .
			@none
			SEC 21 DISKRS SEC 21 DISKWS 5 .
			""";

	/** Whether a device answers at the address: the monitor, the drive, the expander. */
	private static final int DISPLAY = 1;
	private static final int DRIVE = 2;
	private static final int EXPANDER = 3;
	private static final String SERIAL = "0123456789abcdef";
	private static final int[] INPUTS = {0x34, 0x12};
	private static final byte ENTER = 13;
	/** The system waits for a key when, for as many ticks, it only looks at whether there is one. */
	private static final int WAITING_TICKS = 3;
	private static final int MOST_TICKS = 6_000;

	private Compare() {
	}

	public static void main(String[] args) throws Exception {
		boolean sample = args.length > 0;
		long differences = lines("ours");
		if (differences == 0) {
			differences = startsWithoutModules();
		}
		boolean wrong = differences != 0;
		if (!sample) {
			wrong |= !ourBootStartsTheOriginalDisk();
			wrong |= !everyWordIsUsed();
			wrong |= !(boolean) Class.forName("Faults").getMethod("disksAreCaught", Path.class, ToLongFunction.class)
					.invoke(null, work(), (ToLongFunction<String>) Compare::quietly);
		}
		if (wrong) {
			System.exit(1);
		}
	}

	private static Path work() throws Exception {
		return Path.of(Compare.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getParent();
	}

	/** A computer and what is on its cable; both answer in the same words. */
	private abstract static class Computer {
		/** What the expander was told since it was last cleared. */
		final StringBuilder told = new StringBuilder();
		private final int[] outputs = new int[2];
		private int looked;
		private boolean busy;
		private int waited;
		String unknown;
		String empty;
		String full;
		String defining;

		abstract int display(int register);

		abstract void display(int register, int value);

		abstract int drive(int register);

		abstract void drive(int register, int value);

		abstract void step();

		abstract void key(byte key);

		abstract byte[] screen();

		/** Puts a blank disk in the drive, or takes out the one it has. */
		abstract void disk(boolean present);

		/** The name of the blank disk and its sectors. */
		abstract String diskText();

		final int read(int address, int register) {
			if (address == DISPLAY && (register == DisplayRule.KEY_READ || register == DisplayRule.KEY_WRITE)) {
				looked++;
			} else {
				busy = true;
			}
			return switch (address) {
				case DISPLAY -> display(register);
				case DRIVE -> drive(register);
				default -> register < 2 ? INPUTS[register] : register < 4 ? outputs[register - 2] : 0;
			};
		}

		final void write(int address, int register, int value) {
			busy = true;
			switch (address) {
				case DISPLAY -> display(register, value);
				case DRIVE -> drive(register, value);
				default -> {
					told.append(' ').append(register).append('=').append(value);
					if (register == 2 || register == 3) {
						outputs[register - 2] = value;
					}
				}
			}
		}

		/** Runs until the system waits for a key; false when it never does. */
		final boolean settle() {
			waited = 0;
			for (int tick = 0; tick < MOST_TICKS && waited < WAITING_TICKS; tick++) {
				looked = 0;
				busy = false;
				step();
				waited = looked > 0 && !busy && display(DisplayRule.KEY_READ) == display(DisplayRule.KEY_WRITE) ? waited + 1 : 0;
			}
			return waited == WAITING_TICKS;
		}

		final boolean type(String line) {
			for (byte letter : line.getBytes(StandardCharsets.US_ASCII)) {
				key(letter);
				if (!settle()) {
					return false;
				}
			}
			key(ENTER);
			return settle();
		}

		/** A blank screen with the prompt gone, as the monitor itself does it. */
		final void clear() {
			display(DisplayRule.FROM_COLUMN, ' ');
			display(DisplayRule.TO_COLUMN, 0);
			display(DisplayRule.TO_ROW, 0);
			display(DisplayRule.WIDTH, DisplayRule.COLUMNS);
			display(DisplayRule.HEIGHT, DisplayRule.ROWS);
			display(DisplayRule.BLIT, DisplayRule.FILL);
			display(DisplayRule.CURSOR_ROW, 0);
			settle();
		}

		final String row(int row) {
			byte[] screen = screen();
			return new String(screen, row * DisplayRule.COLUMNS, DisplayRule.COLUMNS, StandardCharsets.ISO_8859_1).stripTrailing();
		}

		private String answer(String line) {
			clear();
			type(line);
			String row = row(0);
			// A wrong processor may show nothing of the line.
			return row.substring(Math.min(row.indexOf(line) + line.length() + 1, row.length()));
		}

		/** Does each thing that has a message of the system's own. */
		final void learn() {
			unknown = answer("QQ").replace("QQ", "");
			empty = answer("DROP");
			full = answer("FREE 1+ ALLOT");
			clear();
			type(": QQ");
			defining = row(1);
			type("; FORGET QQ");
			clear();
		}

		/** What is on the screen, the messages by their meaning. */
		final String shown() {
			StringBuilder text = new StringBuilder();
			for (int row = 0; row < DisplayRule.ROWS; row++) {
				String line = row(row);
				if (line.startsWith(defining)) {
					line = "<defining>" + line.substring(defining.length());
				}
				text.append(line.replace(unknown, "<unknown>").replace(empty, "<empty>").replace(full, "<full>").stripTrailing()).append('\n');
			}
			return text.toString().stripTrailing();
		}

		final String prompt() {
			return row(display(DisplayRule.CURSOR_ROW));
		}

		final String state(boolean promptOnly) {
			return (promptOnly ? prompt() : shown() + "\ncursor " + display(DisplayRule.CURSOR_COLUMN) + " " + display(DisplayRule.CURSOR_ROW))
					+ "\nexpander" + told + "\n" + diskText();
		}
	}

	private static final class Theirs extends Computer {
		private final TileDisplay display = new TileDisplay();
		private final TileDiskDrive drive = new TileDiskDrive();
		private final Original core;
		private ItemStack disk;

		Theirs(int modules) throws Exception {
			File.system = Files.readAllBytes(work().resolve("original/system_disk.img"));
			File.files.clear();
			drive.i = new World(1);
			drive.contents[0] = new ItemStack(1);
			Original.image(Files.readAllBytes(work().resolve("original/boot.bin")));
			core = new Original(new byte[7][CpuCore.MEMORY]);
			core.modules(modules);
			core.i.outside = new net.minecraft.world.World.Outside() {
				public IRedbusConnectable find(int address) {
					return address < DISPLAY || address > EXPANDER ? null : new IRedbusConnectable() {
						public int rbRead(int register) {
							return read(address, register);
						}

						public void rbWrite(int register, int value) {
							write(address, register, value);
						}
					};
				}

				public void fire() {
				}
			};
			core.coldBootCPU();
			core.warmBootCPU();
		}

		int display(int register) {
			return display.rbRead(register);
		}

		void display(int register, int value) {
			display.rbWrite(register, value);
		}

		int drive(int register) {
			return drive.rbRead(register);
		}

		void drive(int register, int value) {
			drive.rbWrite(register, value);
		}

		void step() {
			core.n_();
			display.n_();
			drive.n_();
		}

		void key(byte key) {
			display.pushKey(key);
		}

		byte[] screen() {
			return display.screen;
		}

		void disk(boolean present) {
			if (present) {
				disk = new ItemStack(0);
				disk.nbt = new NbtCompound();
				disk.nbt.putString("serno", SERIAL);
			}
			drive.contents[0] = present ? disk : null;
		}

		String diskText() {
			return disk == null ? "" : text(disk.nbt.getString("label"), File.files.getOrDefault("disk_" + SERIAL + ".img", new byte[0]));
		}
	}

	private static String text(String name, byte[] sectors) {
		return "disk <" + name + "> " + new String(sectors, StandardCharsets.ISO_8859_1).replaceAll("(.)\\1{15,}", "$1*");
	}

	private static final class OurDisk implements DiskRule.DiskMedium {
		private final boolean blank;
		private String name = "";
		private byte[] content;

		OurDisk(byte[] content, boolean blank) {
			this.content = content;
			this.blank = blank;
		}

		public String name() {
			return name;
		}

		public void name(String name) {
			this.name = name;
		}

		public String serial() {
			return SERIAL;
		}

		public boolean writable() {
			return blank;
		}

		public int read(int sector, byte[] buffer) {
			int from = Math.min(sector * DiskRule.SECTOR, content.length);
			int length = Math.min(content.length - from, DiskRule.SECTOR);
			System.arraycopy(content, from, buffer, 0, length);
			return length;
		}

		public boolean write(int sector, byte[] buffer) {
			int from = sector * DiskRule.SECTOR;
			content = Arrays.copyOf(content, Math.max(content.length, from + DiskRule.SECTOR));
			System.arraycopy(buffer, 0, content, from, DiskRule.SECTOR);
			return true;
		}
	}

	private static final class Ours extends Computer implements CpuBus {
		private final DisplayRule display = new DisplayRule();
		private final DiskRule drive = new DiskRule();
		private final CpuCore core = new CpuCore();
		private final byte[][] banks;
		private OurDisk inDrive;
		private OurDisk disk;

		Ours(int modules, String folder) throws Exception {
			banks = new byte[modules][CpuCore.MEMORY];
			inDrive = new OurDisk(Files.readAllBytes(work().resolve(folder).resolve("system_disk.img")), false);
			start();
		}

		void start() throws Exception {
			core.coldBoot(Files.readAllBytes(work().resolve("ours/boot.bin")));
			core.warmBoot();
		}

		public Device find(int address) {
			return address < DISPLAY || address > EXPANDER ? null : new Device() {
				public int read(int register) {
					return Ours.this.read(address, register);
				}

				public void write(int register, int value) {
					Ours.this.write(address, register, value);
				}
			};
		}

		public int readBank(int bank, int offset) {
			return bank < banks.length ? banks[bank][offset] & 0xFF : 255;
		}

		public void writeBank(int bank, int offset, int value) {
			if (bank < banks.length) {
				banks[bank][offset] = (byte) value;
			}
		}

		public void fire() {
		}

		int display(int register) {
			return display.read(register);
		}

		void display(int register, int value) {
			display.write(register, value);
		}

		int drive(int register) {
			return drive.read(register);
		}

		void drive(int register, int value) {
			drive.write(register, value);
		}

		void step() {
			core.tick(this);
			display.tick();
			drive.tick(inDrive);
		}

		void key(byte key) {
			display.key(key);
		}

		byte[] screen() {
			return display.screen();
		}

		void disk(boolean present) {
			if (present) {
				disk = new OurDisk(new byte[0], true);
			}
			inDrive = present ? disk : null;
		}

		String diskText() {
			return disk == null ? "" : text(disk.name, disk.content);
		}
	}

	/** Types every line into both, ours started from a folder of the work folder. Stops where one of them no longer answers. */
	private static long lines(String folder) throws Exception {
		Computer theirs = new Theirs(1);
		Computer ours = new Ours(1, folder);
		long typed = 0;
		long differences = 0;
		if (!theirs.settle() || !ours.settle()) {
			System.out.println(folder + ": a system does not start");
			return report(folder, typed, 1);
		}
		theirs.learn();
		ours.learn();
		for (String entry : LINES.split("\n")) {
			if (entry.startsWith("@blank") || entry.startsWith("@none")) {
				theirs.disk(entry.equals("@blank"));
				ours.disk(entry.equals("@blank"));
				continue;
			}
			boolean promptOnly = entry.startsWith("@prompt ");
			String line = promptOnly ? entry.substring("@prompt ".length()) : entry;
			for (Computer computer : List.of(theirs, ours)) {
				computer.told.setLength(0);
				computer.clear();
			}
			boolean theirsAnswers = theirs.type(line);
			boolean oursAnswers = ours.type(line);
			typed++;
			String expected = theirs.state(promptOnly);
			String got = ours.state(promptOnly);
			if (!expected.equals(got) || !theirsAnswers || !oursAnswers) {
				differences++;
				System.out.println("differs: " + line + "\n--- original, waits=" + theirsAnswers + "\n" + readable(expected)
						+ "\n--- ours, waits=" + oursAnswers + "\n" + readable(got) + "\n---");
			}
			if (!theirsAnswers || !oursAnswers) {
				break;
			}
		}
		return report(folder, typed, differences);
	}

	/** The lines typed at a wrong disk: what differs is counted and not shown. */
	private static long quietly(String folder) {
		PrintStream shown = System.out;
		System.setOut(new PrintStream(new ByteArrayOutputStream()));
		try {
			return lines(folder);
		} catch (Exception failure) {
			throw new IllegalStateException(failure);
		} finally {
			System.setOut(shown);
		}
	}

	private static long report(String folder, long typed, long differences) {
		System.out.println(folder + ": lines=" + typed + " differences=" + differences);
		return differences;
	}

	private static String readable(String text) {
		return text.replaceAll("[^ -~\n]", "#");
	}

	/** With no memory module both start, and a disk written by SAVE" starts the computer that wrote it with its new word. */
	private static long startsWithoutModules() throws Exception {
		long differences = 0;
		Theirs theirs = new Theirs(0);
		Ours ours = new Ours(0, "ours");
		for (Computer computer : List.of(theirs, ours)) {
			computer.settle();
			computer.learn();
			computer.disk(true);
			computer.type(": SAVED 42 . ;");
			computer.type("SAVE\" MINE\" 5 .");
		}
		theirs.core.coldBootCPU();
		theirs.core.warmBootCPU();
		ours.start();
		List<String> answers = new ArrayList<>();
		for (Computer computer : List.of(theirs, ours)) {
			boolean waits = computer.settle();
			computer.clear();
			waits &= computer.type("SAVED 1 2 + .");
			answers.add(waits + " " + computer.shown() + " " + (computer.diskText().startsWith("disk <MINE> ") ? "named" : "not named"));
		}
		if (!answers.get(0).equals(answers.get(1)) || !answers.get(0).contains("42 3")) {
			differences++;
		}
		System.out.println("a disk made by SAVE\" starts: " + readable(answers.toString()) + " differences=" + differences);
		return differences;
	}

	/** Our boot program and processor with the original system disk, as in a game whose data pack brings that disk. */
	private static boolean ourBootStartsTheOriginalDisk() throws Exception {
		Computer computer = new Ours(1, "original");
		boolean starts = computer.settle();
		computer.clear();
		starts &= computer.type("2 3 + .") && computer.row(0).endsWith("2 3 + . 5");
		System.out.println("our boot program starts the original disk: " + starts);
		return starts;
	}

	/** Each word of words.txt is typed in some line, apart from those that the doc says are missing. */
	private static boolean everyWordIsUsed() throws Exception {
		Set<String> unused = new TreeSet<>(Files.readAllLines(work().resolve("build/tools/redpower-forth/words.txt")));
		int words = unused.size();
		unused.removeAll(Arrays.asList((LINES + " SAVE\"").split("\\s+")));
		System.out.println("words=" + words + " not used=" + unused.size() + " " + unused);
		return unused.isEmpty();
	}
}
