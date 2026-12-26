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
			new Fault("an index load takes its negative flag from the index width", "x = operand(row);\n\t\t\t\tsign(x, row.flags());",
					"x = operand(row);\n\t\t\t\tsign(x, Width.X);"),
			new Fault("a step of an index takes its negative flag from the index width", "sign(next, row.flags());",
					"sign(next, row.width());"),
			new Fault("a bus answer is a byte", "found.read(address - busBase);", "found.read(address - busBase) & 0xFF;"),
			new Fault("the bus window is looked for at the wrapped address", "private boolean onBus(int address) {",
					"private boolean onBus(int address) {\n\t\taddress &= 0xFFFF;"),
			new Fault("the device is searched again at every access", "if (device == null) {\n\t\t\tdevice = bus", "if (true) {\n\t\t\tdevice = bus"),
			new Fault("the thread pointer is masked", "i += 2;", "i = i + 2 & 0xFFFF;"),
			new Fault("a return is masked", "pc = pullWord() + 1;", "pc = pullWord() + 1 & 0xFFFF;"),
			new Fault("the flags of Y to A come from A", "sign(y, row.flags());\n\t\t\t}\n\t\t\tcase A_TO_X", "sign(a, Width.A);\n\t\t\t}\n\t\t\tcase A_TO_X"),
			new Fault("under emulation the flags leave the widths alone", "\t\t\tshortX = false;\n\t\t\tshortA = false;\n", ""),
			new Fault("a new device address ends the tick with no device kept", "if (device != null) {", "if (true) {"),
			new Fault("a negative opcode is taken as a byte", "int opcode = fetch();", "int opcode = fetch() & 0xFF;"),
			new Fault("an absent device does not end the tick", "&& !waiting && !timedOut", "&& !waiting"),
			new Fault("a wait forgives what is owed", "return ran;", "debt = waiting ? 0 : debt;\n\t\treturn ran;"),
			new Fault("the debt has no limit", "debt = Math.min(debt + PER_TICK, MOST_OWED);", "debt += PER_TICK;"));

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
