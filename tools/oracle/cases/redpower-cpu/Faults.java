import java.util.List;

/**
 * Wrong rules of the processor, each one a change of a text that is once in CpuCore.java, planted to show that the
 * comparison catches them. Usage: java Faults.java count | (what | old | new) number.
 */
final class Faults {
	private record Fault(String what, String old, String planted) {
	}

	private static final List<Fault> FAULTS = List.of(
			new Fault("the bit test sets the zero flag as a manual says", "zero = (value & a) > 0;", "zero = (value & a) == 0;"),
			new Fault("the decimal carry comes from a hundred of digits", "carry = sum > 100;", "carry = sum > 0x99;"),
			new Fault("fifty and fifty wrap to 00", "if (sum > 0xA0) {", "if (sum >= 0xA0) {"),
			new Fault("the load of X takes its negative flag from the width of X", """
							x = operand(row);
							sign(x, row.flags());""".indent(-4).stripTrailing(), """
							x = operand(row);
							sign(x, Width.X);""".indent(-4).stripTrailing()),
			new Fault("a bus answer is a byte", "return found == null ? 0 : found.read(address - busBase);",
					"return found == null ? 0 : found.read(address - busBase) & 0xFF;"),
			new Fault("the bus window is looked for at the wrapped address", "if (!onBus(address)) {\n\t\t\treturn", "if (!onBus(address & 0xFFFF)) {\n\t\t\treturn"),
			new Fault("the device is searched again at every access", "if (device == null) {\n\t\t\tdevice = bus", "if (true) {\n\t\t\tdevice = bus"),
			new Fault("the test-and-set stores what it made", "testBits(value);\n\t\t\t\ta |= value;", "testBits(value);\n\t\t\t\tplainWrite(bus, sp, a |= value);"));

	private Faults() {
	}

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.size());
			return;
		}
		Fault fault = FAULTS.get(Integer.parseInt(args[1]) - 1);
		System.out.println(switch (args[0]) {
			case "what" -> fault.what;
			case "old" -> fault.old;
			default -> fault.planted;
		});
	}
}
