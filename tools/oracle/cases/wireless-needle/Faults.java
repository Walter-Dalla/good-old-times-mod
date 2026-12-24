/**
 * Wrong needles, planted to show that the comparison catches them. Each one is a text of
 * NeedleRule.java and the wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"the needle rubs less", "FRICTION = 0.8", "FRICTION = 0.9"},
			{"the needle turns the long way round", "while (way >= Math.PI)", "while (way >= Math.PI * 2.0)"},
			{"an emitter pulls by its distance, not by its square", "1.0 / (wayX * wayX + wayZ * wayZ)", "1.0 / Math.sqrt(wayX * wayX + wayZ * wayZ)"},
			{"the needle points with less than its half", "i < 0 ? SIDE", "i < 4 ? SIDE"},
			{"yellow has the light sides", "case 6, 8, 9, 10, 11", "case 6, 8, 9, 11"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
