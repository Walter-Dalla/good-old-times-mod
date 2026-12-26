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
 * Wrong rules, planted to show that the comparison catches them: each one is a text that is once in the rule and the
 * wrong text put in its place. tools/oracle/run.sh --faults plants in the first file of "rules" only, so it takes those
 * of MachineOutput.java; those of RegulatorRule.java and DetectorRule.java are planted by every whole run of Compare.
 * The wrong comparison of stacks (the bands of wear moved by one) and the wrong buffers are in Compare itself.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String TUBE = "left = world.enterTube(cell, side, left, colour);";
	private static final String INSERT = "left = world.insert(cell, side, left);";
	private static final String[][] FAULTS = {
			{"the inventory is tried before the tube", TUBE, INSERT + " if (world.isEmpty(left)) { return left; } " + TUBE},
			{"a partial insertion counts as a refusal of the whole stack", INSERT,
					"if (world.isEmpty(world.insert(cell, side, left))) { return world.nothing(); }"},
			{"what does not fit is thrown out", " || world.holdsItems(cell, side)", ""},
			{"a stack is thrown into a solid block", " || world.isSolid(cell, side)", ""},
			{"the colour is lost", TUBE, "left = world.enterTube(cell, side, left, 0);"},
			{"thrown too slowly", "THROW_SPEED = 0.3", "THROW_SPEED = 0.2"},
			{"picked up too soon", "PICKUP_DELAY = 10", "PICKUP_DELAY = 5"},
	};
	private static final String[][] REGULATOR = {
			{"it lets in what does not fit the pattern's number", "int missing = wanted;", "wanted = view.count(stack); int missing = wanted;"},
			{"what has no room is lost, as in the original", "view.count(stack) - wanted + missing", "view.count(stack) - wanted"},
			{"it goes on lit with nothing to compare", "lit ? compares && ready", "lit ? ready"},
			{"it sends what is missing only from a complete stock", "ready || compares && mode == Mode.MISSING", "ready"},
			{"it sends the whole stock in both modes", "compares && mode == Mode.MISSING ? sendLacking", "false ? sendLacking"},
			{"it goes dark when there is nothing to send", "new Check<>(lit, stock, List.of())", "new Check<>(false, stock, List.of())"},
	};
	private static final String[][] DETECTOR = {
			{"a pulse is one tick long", "new State(true, true, state.pending - 1)", "new State(true, false, state.pending - 1)"},
			{"nothing is dark between two pulses", "new State(false, state.pending > 0, state.pending)", "new State(false, false, state.pending)"},
			{"blocked, it still counts the pulses", "new State(true, false, 0)", "new State(true, false, state.pending)"},
	};

	/** Called by Compare: whether each wrong regulator and each wrong detector makes a sample differ. */
	public static boolean othersAreCaught() throws Exception {
		return caught("RegulatorRule", REGULATOR, "compareRegulator") & caught("DetectorRule", DETECTOR, "compareDetector");
	}

	private static boolean caught(String rule, String[][] faults, String comparison) throws Exception {
		Path classes = Path.of(Faults.class.getProtectionDomain().getCodeSource().getLocation().toURI());
		Path rules = classes.resolveSibling("rules");
		String text = Files.readString(rules.resolve(rule + ".java"));
		boolean all = true;
		for (int number = 0; number < faults.length; number++) {
			String old = faults[number][1];
			int at = text.indexOf(old);
			if (at < 0 || text.indexOf(old, at + 1) >= 0) {
				throw new IllegalStateException("not once in " + rule + ": " + old);
			}
			Path folder = Files.createDirectories(rules.resolve(rule + "-" + (number + 1)));
			Path wrong = Files.writeString(folder.resolve(rule + ".java"), text.replace(old, faults[number][2]));
			if (ToolProvider.getSystemJavaCompiler().run(null, null, null, "-nowarn", "-cp", classes.toString(), "-d", folder.toString(),
					wrong.toString()) != 0) {
				throw new IllegalStateException("does not compile: " + faults[number][0]);
			}
			long differences = differences(folder, classes, comparison);
			System.out.println("planted in " + rule + ", " + faults[number][0] + ": " + (differences > 0 ? "caught" : "NOT CAUGHT"));
			all &= differences > 0;
		}
		return all;
	}

	/** The comparison again, in a loader that meets the wrong rule before ours; what it prints is thrown away. */
	private static long differences(Path wrong, Path classes, String comparison) throws Exception {
		PrintStream shown = System.out;
		try (URLClassLoader loader = new URLClassLoader(new URL[] {wrong.toUri().toURL(), classes.toUri().toURL()},
				ClassLoader.getPlatformClassLoader())) {
			System.setOut(new PrintStream(new ByteArrayOutputStream()));
			return (long) loader.loadClass("Compare").getMethod(comparison, int.class).invoke(null, 20_000);
		} catch (InvocationTargetException crash) {
			throw new IllegalStateException("a planted rule broke instead of differing", crash);
		} finally {
			System.setOut(shown);
		}
	}

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
