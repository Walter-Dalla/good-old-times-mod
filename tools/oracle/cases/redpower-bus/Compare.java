import com.goodoldtimes.redpower.control.BusWorld;
import com.goodoldtimes.redpower.control.DiskRule;
import com.goodoldtimes.redpower.control.DisplayRule;
import com.goodoldtimes.redpower.control.RedbusSearch;
import eloraam.control.File;
import eloraam.control.ItemStack;
import eloraam.control.NbtCompound;
import eloraam.control.TileDiskDrive;
import eloraam.control.TileDisplay;
import eloraam.control.World;
import eloraam.core.IRedbusConnectable;
import eloraam.core.IWiring;
import eloraam.core.RedbusLib;
import eloraam.core.WorldCoord;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import net.minecraft.world.WorldView;

/**
 * The search of the computer's bus, the monitor and the disk drive beside the original's: the search in random worlds
 * of wires and devices, the other two by random writes, keys, disks and ticks, with every register compared after each.
 * A whole run also plants the wrong monitors and drives of Faults.java. Usage: Compare [--sample]; exits 1 when
 * something differs or a planted one is not caught.
 */
public final class Compare {
	private static final long SEED = 20261226;
	private static final int REGISTERS = 256;
	/** Values at which a rectangle, a row or a sector meets an edge. */
	private static final int[] EDGES = {0, 1, 2, 3, 48, 49, 50, 51, 78, 79, 80, 81, 127, 128, 254, 255};

	private Compare() {
	}

	public static void main(String[] args) throws Exception {
		boolean sample = args.length > 0;
		long differences = search(sample ? 20_000 : 400_000) + monitor(sample ? 40 : 600) + drive(sample ? 200 : 3_000);
		boolean missed = !sample && !(boolean) Class.forName("Faults").getMethod("othersAreCaught").invoke(null);
		System.out.println("two devices beside the processor, the lower face wins: " + lowerFaceWins() + " of 15 pairs");
		if (differences != 0 || missed) {
			System.exit(1);
		}
	}

	// The search.

	private record Cell(int x, int y, int z) {
		Cell at(int face) {
			int step = face % 2 * 2 - 1;
			return switch (face / 2) {
				case 0 -> new Cell(x, y + step, z);
				case 1 -> new Cell(x, y, z + step);
				default -> new Cell(x + step, y, z);
			};
		}
	}

	private static class Device implements IRedbusConnectable {
		final int address;

		Device(int address) {
			this.address = address;
		}

		public int rbGetAddr() {
			return address;
		}

		public void rbSetAddr(int address) {
		}

		public int rbRead(int register) {
			return 0;
		}

		public void rbWrite(int register, int value) {
		}

		public int getConnectableMask() {
			return 0;
		}

		public int getConnectClass(int side) {
			return 0;
		}

		public int getCornerPowerMode() {
			return 0;
		}
	}

	private record Wire(int getConnectionMask, int getExtConnectionMask) implements IWiring {
		public int getConnectableMask() {
			return 0;
		}

		public int getConnectClass(int side) {
			return 0;
		}

		public int getCornerPowerMode() {
			return 0;
		}
	}

	/** Cells for both searches, which note each cell they look at. */
	private static final class Bench implements WorldView, BusWorld<Cell> {
		final Map<Cell, Object> cells = new HashMap<>();
		final List<Cell> original = new ArrayList<>();
		final List<Cell> ours = new ArrayList<>();

		public Object at(int x, int y, int z) {
			Cell cell = new Cell(x, y, z);
			if (original.isEmpty() || !original.getLast().equals(cell)) {
				original.add(cell);
			}
			return cells.get(cell);
		}

		public Cell beside(Cell cell, int face) {
			return cell.at(face);
		}

		public int address(Cell cell) {
			ours.add(cell);
			return cells.get(cell) instanceof Device device ? device.address : NO_DEVICE;
		}

		public int joined(Cell cell) {
			return cells.get(cell) instanceof Wire wire ? wire.getConnectionMask : 0;
		}

		public int joinedAround(Cell cell) {
			return cells.get(cell) instanceof Wire wire ? wire.getExtConnectionMask : 0;
		}
	}

	private static Object originalFinds(Bench bench, Cell origin, int address) {
		return RedbusLib.getAddr(bench, new WorldCoord(origin.x, origin.y, origin.z), address);
	}

	/** A few of the places of a mask, or many. */
	private static int places(Random random, int count) {
		int mask = random.nextInt() & (1 << count) - 1;
		return random.nextInt(4) == 0 ? mask : mask & random.nextInt() & random.nextInt();
	}

	public static long search(int worlds) {
		Random random = new Random(SEED);
		long differences = 0;
		long found = 0;
		Cell origin = new Cell(2, 2, 2);
		for (int world = 0; world < worlds; world++) {
			Bench bench = new Bench();
			int size = 5;
			int filled = random.nextInt(100);
			for (int i = 0; i < size * size * size; i++) {
				if (random.nextInt(100) < filled) {
					bench.cells.put(new Cell(i % size, i / size % size, i / size / size), random.nextInt(8) == 0
							? new Device(random.nextInt(6)) : new Wire(places(random, 30), places(random, 24)));
				}
			}
			bench.cells.put(origin, new Device(0));
			int address = random.nextInt(7);
			Object theirs = originalFinds(bench, origin, address);
			Optional<Cell> ours = RedbusSearch.find(bench, origin, address);
			if (theirs != null) {
				found++;
			}
			if (theirs != ours.map(bench.cells::get).orElse(null) || !bench.original.equals(bench.ours)) {
				differences++;
			}
		}
		System.out.println("search: worlds=" + worlds + " found=" + found + " differences=" + differences);
		return differences;
	}

	/** In how many pairs of faces the original answers with the device on the lower one. */
	private static int lowerFaceWins() {
		int pairs = 0;
		Cell origin = new Cell(0, 0, 0);
		for (int low = 0; low < 6; low++) {
			for (int high = low + 1; high < 6; high++) {
				Bench bench = new Bench();
				bench.cells.put(origin.at(high), new Device(2));
				bench.cells.put(origin.at(low), new Device(2));
				if (originalFinds(bench, origin, 2) == bench.cells.get(origin.at(low))) {
					pairs++;
				}
			}
		}
		return pairs;
	}

	// The monitor.

	private static int value(Random random) {
		return switch (random.nextInt(3)) {
			case 0 -> EDGES[random.nextInt(EDGES.length)];
			case 1 -> random.nextInt(20);
			default -> random.nextInt(256);
		};
	}

	private static long rowsThatDiffer(byte[] before, byte[] after) {
		long rows = 0;
		for (int cell = 0; cell < before.length; cell++) {
			if (before[cell] != after[cell]) {
				rows |= 1L << cell / DisplayRule.COLUMNS;
			}
		}
		return rows;
	}

	public static long monitor(int runs) {
		Random random = new Random(SEED);
		long differences = 0;
		long steps = 0;
		long blits = 0;
		long negative = 0;
		for (int run = 0; run < runs; run++) {
			TileDisplay original = new TileDisplay();
			DisplayRule ours = new DisplayRule();
			byte[] before = original.screen.clone();
			for (int step = 0; step < 1_000; step++, steps++) {
				long seen = ours.version();
				boolean same = true;
				int what = random.nextInt(20);
				if (what < 4) {
					byte key = (byte) random.nextInt(256);
					original.pushKey(key);
					ours.key(key);
				} else if (what < 9) {
					// An operation that never ends is left behind now and then, or no other would be seen.
					if (original.blitMode > 3 && random.nextInt(4) == 0) {
						original.rbWrite(7, 0);
						ours.write(7, 0);
					}
					original.dirty = false;
					original.n_();
					blits += original.dirty ? 1 : 0;
					same = ours.tick() == original.dirty;
				} else {
					int register = what < 12 ? 16 + random.nextInt(80) : what < 19 ? random.nextInt(14) : random.nextInt(REGISTERS);
					int value = register == 7 ? random.nextInt(random.nextInt(10) == 0 ? 256 : 5) : value(random);
					original.rbWrite(register, value);
					ours.write(register, value);
				}
				for (int register = 0; register < REGISTERS; register++) {
					int read = original.rbRead(register);
					negative += read < 0 ? 1 : 0;
					same &= read == ours.read(register);
				}
				byte[] screen = ours.screen();
				same &= Arrays.equals(original.screen, screen) && Arrays.equals(original.kbbuf, ours.keys());
				same &= ours.changedSince(seen) == rowsThatDiffer(before, original.screen);
				before = original.screen.clone();
				if (!same) {
					differences++;
					break;
				}
			}
		}
		System.out.println("monitor: steps=" + steps + " blits=" + blits + " negative reads=" + negative + " differences=" + differences);
		return differences;
	}

	// The disk drive.

	/** Our side of a disk: the serial is drawn as the original draws it, and the files are ours. */
	private static final class OurDisk implements DiskRule.DiskMedium {
		final Map<String, byte[]> files;
		final Random serials;
		final boolean system;
		String name = "";
		String serial = "";

		OurDisk(Map<String, byte[]> files, Random serials, boolean system) {
			this.files = files;
			this.serials = serials;
			this.system = system;
			if (system) {
				name = "System Disk";
				serial = "0000000000000001";
			}
		}

		public String name() {
			return name;
		}

		public void name(String name) {
			this.name = name;
		}

		public String serial() {
			if (serial.isEmpty()) {
				StringBuilder digits = new StringBuilder();
				for (int i = 0; i < 16; i++) {
					digits.append(Integer.toHexString(serials.nextInt(16)));
				}
				if (!File.broken) {
					serial = digits.toString();
					files.put(DiskRule.fileName(serial).orElseThrow(), new byte[0]);
				}
			}
			return serial;
		}

		public boolean writable() {
			return !system;
		}

		private byte[] content() {
			String own = serial();
			return own.isEmpty() || File.broken ? new byte[0] : files.get(DiskRule.fileName(own).orElseThrow());
		}

		public int read(int sector, byte[] buffer) {
			byte[] content = system ? File.system : content();
			int from = Math.min(sector * DiskRule.SECTOR, content.length);
			int length = Math.min(content.length - from, DiskRule.SECTOR);
			System.arraycopy(content, from, buffer, 0, length);
			return length;
		}

		public boolean write(int sector, byte[] buffer) {
			byte[] content = content();
			if (File.broken) {
				return false;
			}
			int from = sector * DiskRule.SECTOR;
			content = Arrays.copyOf(content, Math.max(content.length, from + DiskRule.SECTOR));
			System.arraycopy(buffer, 0, content, from, DiskRule.SECTOR);
			files.put(DiskRule.fileName(serial).orElseThrow(), content);
			return true;
		}
	}

	private static boolean sameFiles(Map<String, byte[]> theirs, Map<String, byte[]> ours) {
		return theirs.keySet().equals(ours.keySet())
				&& theirs.entrySet().stream().allMatch(file -> Arrays.equals(file.getValue(), ours.get(file.getKey())));
	}

	private static String text(NbtCompound tags, String key) {
		return tags == null ? "" : tags.getString(key);
	}

	public static long drive(int runs) {
		Random random = new Random(SEED);
		long differences = 0;
		long steps = 0;
		int[] commands = new int[6];
		int[] done = new int[6];
		for (int run = 0; run < runs; run++) {
			TileDiskDrive original = new TileDiskDrive();
			original.i = new World(run);
			DiskRule ours = new DiskRule();
			File.files = new HashMap<>();
			File.broken = false;
			File.system = new byte[random.nextInt(6 * DiskRule.SECTOR)];
			random.nextBytes(File.system);
			Map<String, byte[]> files = new HashMap<>();
			Random serials = new Random(run);
			ItemStack[] theirDisks = {null, new ItemStack(0), new ItemStack(0), new ItemStack(1)};
			OurDisk[] ourDisks = {null, new OurDisk(files, serials, false), new OurDisk(files, serials, false), new OurDisk(files, serials, true)};
			if (random.nextBoolean()) {
				String label = random.nextBoolean() ? "caf\u00e9" : "x".repeat(random.nextInt(200));
				theirDisks[1].nbt = new NbtCompound();
				theirDisks[1].nbt.putString("label", label);
				ourDisks[1].name = label;
			}
			int disk = random.nextInt(4);
			original.contents[0] = theirDisks[disk];
			for (int step = 0; step < 300; step++, steps++) {
				boolean same = true;
				int what = random.nextInt(24);
				if (what == 0) {
					disk = random.nextInt(4);
					original.contents[0] = theirDisks[disk];
				} else if (what == 1) {
					File.broken = random.nextInt(4) == 0;
				} else if (what < 12) {
					int command = original.rbRead(130);
					original.dirty = false;
					original.n_();
					same = ours.tick(ourDisks[disk]) || !original.dirty;
					if (disk != 0 && command > 0 && command < 6) {
						commands[command]++;
						done[command] += original.rbRead(130) == 0 ? 1 : 0;
					}
				} else if (what < 14) {
					// A sector near the start or near the last one.
					int sector = random.nextInt(8) == 0 ? 2046 + random.nextInt(5) : random.nextInt(8);
					for (int half = 0; half < 2; half++) {
						original.rbWrite(128 + half, sector >> 8 * half & 0xFF);
						ours.write(128 + half, sector >> 8 * half & 0xFF);
					}
				} else {
					int register = what < 19 ? 130 : what < 21 ? 128 + random.nextInt(2) : random.nextInt(REGISTERS);
					int value = register == 130 && random.nextInt(8) != 0 ? 1 + random.nextInt(5) : random.nextInt(256);
					if (register < 128 && random.nextBoolean()) {
						value = 0;
					}
					original.rbWrite(register, value);
					ours.write(register, value);
				}
				for (int register = 0; register < REGISTERS; register++) {
					same &= original.rbRead(register) == ours.read(register);
				}
				same &= original.Active == ours.active() && sameFiles(File.files, files) && ourDisks[3].name.equals("System Disk");
				for (int blank = 1; blank < 3; blank++) {
					same &= text(theirDisks[blank].nbt, "label").equals(ourDisks[blank].name);
					same &= text(theirDisks[blank].nbt, "serno").equals(ourDisks[blank].serial);
				}
				if (!same) {
					differences++;
					break;
				}
			}
		}
		System.out.println("drive: steps=" + steps + " commands 1-5=" + Arrays.toString(Arrays.copyOfRange(commands, 1, 6))
				+ " done=" + Arrays.toString(Arrays.copyOfRange(done, 1, 6)) + " differences=" + differences);
		return differences;
	}
}
