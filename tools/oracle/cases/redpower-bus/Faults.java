import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.tools.ToolProvider;

/**
 * Wrong rules, each one a text that is once in the rule and the wrong text put in its place, to show that the comparison
 * catches them. tools/oracle/run.sh --faults plants only in the first file of "rules", so it takes those of
 * RedbusSearch.java; those of DisplayRule.java and DiskRule.java are planted by every whole run of Compare.
 * Usage: java Faults.java count | (what | old | new) number.
 */
public final class Faults {
	private record Fault(String what, String old, String planted) {
	}

	private static final List<Fault> SEARCH = List.of(
			new Fault("the neighbours of the processor are not searched first", "search.reach(origin, EVERY_FACE, 0);",
					"search.reach(origin, world.joined(origin), world.joinedAround(origin));"),
			new Fault("the last cell met is looked at first", "waiting.removeFirst()", "waiting.removeLast()"),
			new Fault("the faces are taken from the last", "for (int face = 0; face < FACES; face++) {",
					"for (int face = FACES - 1; face >= 0; face--) {"),
			new Fault("the processor never finds itself", "search.reach(origin, EVERY_FACE, 0);",
					"search.met.add(origin); search.reach(origin, EVERY_FACE, 0);"),
			new Fault("a wire does not turn around a corner", "world.joinedAround(cell)", "0"),
			new Fault("a wire turns the wrong way around a corner", "edge / 4)", "edge / 4 ^ 1)"));

	private static final List<Fault> MONITOR = List.of(
			new Fault("a rectangle is cut one cell short", "COLUMNS - registers[TO_COLUMN])", "COLUMNS - 1 - registers[TO_COLUMN])"),
			new Fault("a cell of the screen is read as 0-255", "return cells[registers[ROW] * COLUMNS + register - WINDOW];",
					"return cells[registers[ROW] * COLUMNS + register - WINDOW] & 0xFF;"),
			new Fault("a fill is cut by where a copy would start", "if (blit != FILL && blit != INVERT) {", "if (true) {"),
			new Fault("a copy goes from the last row up", "int cell = row * COLUMNS + column;", "int cell = (height - 1 - row) * COLUMNS + column;"),
			new Fault("an unknown operation ends", "if (!onScreen || blit <= COPY) {", "if (true) {"),
			new Fault("a key goes into a full ring", "if (next != registers[KEY_READ]) {", "if (true) {"),
			new Fault("the last row is not reached", "Math.min(value, ROWS - 1)", "Math.min(value, ROWS - 2)"),
			new Fault("a row written with what it had is told as changed", "if (cells[cell] != character) {", "if (true) {"));

	private static final List<Fault> DRIVE = List.of(
			new Fault("the bytes of the sector's number are swapped", """
					case SECTOR_LOW -> sector = sector & 0xFF00 | value;
								case SECTOR_HIGH -> sector = sector & 0xFF | value << 8;""", """
					case SECTOR_HIGH -> sector = sector & 0xFF00 | value;
								case SECTOR_LOW -> sector = sector & 0xFF | value << 8;"""),
			new Fault("the last sector is refused", "LAST_SECTOR = 2048", "LAST_SECTOR = 2047"),
			new Fault("a name has one letter more", "NAME_LENGTH = 64", "NAME_LENGTH = 65"),
			new Fault("the light goes out a tick early", "LIT_TICKS = 5", "LIT_TICKS = 4"),
			new Fault("a name leaves what was in the buffer after it", "Arrays.fill(buffer, (byte) 0);", ""),
			new Fault("the system disk takes a name", "medium.writable() && rename(medium)", "rename(medium)"));

	private Faults() {
	}

	/** Called by Compare: whether each wrong monitor and each wrong drive makes a sample differ. */
	public static boolean othersAreCaught() throws Exception {
		return caught("DisplayRule", MONITOR, "monitor", 40) & caught("DiskRule", DRIVE, "drive", 200);
	}

	private static boolean caught(String rule, List<Fault> faults, String comparison, int runs) throws Exception {
		Path classes = Path.of(Faults.class.getProtectionDomain().getCodeSource().getLocation().toURI());
		Path rules = classes.resolveSibling("rules");
		String text = Files.readString(rules.resolve(rule + ".java"));
		boolean all = true;
		for (int i = 0; i < faults.size(); i++) {
			Fault fault = faults.get(i);
			int at = text.indexOf(fault.old);
			if (at < 0 || text.indexOf(fault.old, at + 1) >= 0) {
				throw new IllegalStateException("not once in " + rule + ": " + fault.old);
			}
			Path folder = Files.createDirectories(rules.resolve(rule + "-" + (i + 1)));
			Path wrong = Files.writeString(folder.resolve(rule + ".java"), text.replace(fault.old, fault.planted));
			if (ToolProvider.getSystemJavaCompiler().run(null, null, null, "-nowarn", "-cp", classes.toString(), "-d", folder.toString(),
					wrong.toString()) != 0) {
				throw new IllegalStateException("does not compile: " + fault.what);
			}
			long differences = differences(folder, classes, comparison, runs);
			System.out.println(rule + " with a fault, " + fault.what + ": caught " + differences + " times");
			all &= differences > 0;
		}
		return all;
	}

	/** The comparison again, in a loader that meets the wrong rule before ours; what it prints is thrown away. */
	private static long differences(Path wrong, Path classes, String comparison, int runs) throws Exception {
		PrintStream shown = System.out;
		try (URLClassLoader loader = new URLClassLoader(new URL[] {wrong.toUri().toURL(), classes.toUri().toURL()},
				ClassLoader.getPlatformClassLoader())) {
			System.setOut(new PrintStream(new ByteArrayOutputStream()));
			return (long) loader.loadClass("Compare").getMethod(comparison, int.class).invoke(null, runs);
		} catch (InvocationTargetException crash) {
			throw new IllegalStateException("a planted rule broke instead of differing", crash);
		} finally {
			System.setOut(shown);
		}
	}

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(SEARCH.size());
			return;
		}
		Fault fault = SEARCH.get(Integer.parseInt(args[1]) - 1);
		System.out.println(switch (args[0]) {
			case "what" -> fault.what;
			case "old" -> fault.old;
			default -> fault.planted;
		});
	}
}
