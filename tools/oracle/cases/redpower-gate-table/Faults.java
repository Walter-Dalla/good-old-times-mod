/**
 * Wrong gates, planted to show that the comparison catches them. Each one is a text of GateTable.java and the wrong
 * text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"NAND answers as AND", "case NAND -> read != sides;", "case NAND -> read == sides;"},
			{"a configuration of NOT turns off the wrong side", "NOT_OFF = {0, RIGHT, FRONT,", "NOT_OFF = {0, RIGHT, LEFT,"},
			{"the multiplexer chooses by its right side", "(read & ((read & BACK) == 0", "(read & ((read & RIGHT) == 0"},
			{"the multiplexer's second configuration changes nothing", "? first(config) : second(config)", "? RIGHT : LEFT"},
			{"the transparent latch forgets while its back is dark", "? outputs != 0 :", "? false :"},
			{"the light sensor is lit at its threshold", "inputs > config * LIGHT_STEP", "inputs >= config * LIGHT_STEP"},
			{"two inputs of NOR are turned off in the wrong order", "BACK | LEFT, RIGHT | LEFT, RIGHT | BACK}", "RIGHT | BACK, RIGHT | LEFT, BACK | LEFT}"},
			{"XNOR and XOR join a wire behind", "return kind == GateKind.LIGHT_SENSOR ? ALL",
					"return kind == GateKind.LIGHT_SENSOR ? ALL : kind == GateKind.XNOR || kind == GateKind.XOR ? ALL"},
			{"the light sensor joins only its output", "return kind == GateKind.LIGHT_SENSOR ? ALL", "return kind == GateKind.LIGHT_SENSOR ? FRONT"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
