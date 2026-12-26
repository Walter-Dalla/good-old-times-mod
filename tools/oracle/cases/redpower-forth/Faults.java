import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.ToLongFunction;

/**
 * Wrong rules, each one a text that is there once and the wrong text put in its place, to show that the comparison catches
 * them. tools/oracle/run.sh --faults plants those of CpuCore.java; the wrong system disks, made from changed sources of
 * ours, are typed at by every whole run of Compare. Usage: java Faults.java count | (what | old | new) number.
 */
public final class Faults {
	private record Fault(String what, String file, String old, String planted) {
	}

	private static final List<Fault> PROCESSOR = List.of(
			new Fault("a division leaves the remainder of numbers with no sign", "CpuCore.java", "d = dividend % divisor & maskA();",
					"d = Integer.remainderUnsigned(dividend, divisor) & maskA();"),
			new Fault("a product has no sign", "CpuCore.java", "carry ? signed(value) * signed(a) : value * a;", "value * a;"),
			new Fault("a number compared with an equal one is taken as smaller", "CpuCore.java", "carry = difference >= 0;", "carry = difference > 0;"));

	private static final List<Fault> DISKS = List.of(
			new Fault("a shift takes its two numbers swapped", "kernel.fs", "CODE <<\n    plx\n    pla\n", "CODE <<\n    pla\n    plx\n"),
			new Fault("a sector is read from the next one", "words.fs", ": DISKRS drive sector !", ": DISKRS drive 1+ sector !"),
			new Fault("a loop runs once more", "kernel.fs", "    inc\n    rha\n    beq @out\n", "    inc\n    rha\n    cmp #1\n    beq @out\n"));

	private Faults() {
	}

	/**
	 * Called by Compare: whether each wrong system disk makes a line differ.
	 *
	 * @param differences types the lines at the disk in that folder of the work folder and counts what differs
	 */
	public static boolean disksAreCaught(Path work, ToLongFunction<String> differences) throws Exception {
		Path sources = work.resolve("build/tools/redpower-forth");
		boolean all = true;
		for (int i = 0; i < DISKS.size(); i++) {
			Fault fault = DISKS.get(i);
			Path file = sources.resolve(fault.file);
			String text = Files.readString(file);
			int at = text.indexOf(fault.old);
			if (at < 0 || text.indexOf(fault.old, at + 1) >= 0) {
				throw new IllegalStateException("not once in " + fault.file + ": " + fault.old);
			}
			String folder = "disk-" + (i + 1);
			Path image = Files.createDirectories(work.resolve(folder)).resolve("system_disk.img");
			Files.writeString(file, text.replace(fault.old, fault.planted));
			Process assembler = new ProcessBuilder("python3", "-I", work.resolve("build/tools/redpower-asm.py").toString(),
					sources.resolve("system.s").toString(), sources.resolve("kernel.fs").toString(), sources.resolve("words.fs").toString(),
					sources.resolve("end.s").toString(), "-o", image.toString()).inheritIO().redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
			if (assembler.waitFor() != 0) {
				throw new IllegalStateException("does not assemble: " + fault.what);
			}
			Files.writeString(file, text);
			long caught = differences.applyAsLong(folder);
			System.out.println("a wrong disk, " + fault.what + ": caught " + caught + " times");
			all &= caught > 0;
		}
		return all;
	}

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(PROCESSOR.size());
			return;
		}
		Fault fault = PROCESSOR.get(Integer.parseInt(args[1]) - 1);
		System.out.println(switch (args[0]) {
			case "what" -> fault.what;
			case "old" -> fault.old;
			default -> fault.planted;
		});
	}
}
