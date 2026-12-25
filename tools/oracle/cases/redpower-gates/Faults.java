/**
 * Wrong latches, planted to show that the comparison catches them. Each one is a text of LatchRule.java and the wrong
 * text put in its place; tools/oracle/run.sh compiles a copy of the rule with it. It plants in that one file only: the
 * wrong rules of the other gates are planted by Compare itself, at every run.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"the double input is not cancelled", "with(DISABLED, inputs == BOTH)", "with(DISABLED, state.is(DISABLED) || inputs == BOTH)"},
			{"a change of mode clears DISABLED", ".with(POWERED, false).with(ACTIVE, false));", ".withFlags(0));"},
			{"a dark latch looks again too soon", "DARK_WAIT = 4", "DARK_WAIT = 3"},
			{"the draw is turned around", "inputs == 0 ? random.applyAsInt(2) == 0", "inputs == 0 ? random.applyAsInt(2) == 1"},
			{"a change in the tick that is due is lost", "if (state.isDue(now)) {\n\t\t\treturn next;", "if (state.isDue(now)) {\n\t\t\treturn state;"},
			{"modes 2 and 3 do not draw", "inputs == 0 || chosen", "chosen"},
			{"mode 3 lights the sides of mode 2", "back = state.config() == 2 ? !left : !right", "back = !left"},
			{"both inputs wait for the swap", "if (both || inputs ==", "if (inputs =="},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
