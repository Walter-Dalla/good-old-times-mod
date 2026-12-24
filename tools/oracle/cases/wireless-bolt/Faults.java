/**
 * Wrong bolts, planted to show that the comparison catches them. Each one is a text of
 * BoltRule.java and the wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"a block costs only its resistance", "obstacle.resistance + TOLL", "obstacle.resistance"},
			{"a branch has the budget of the trunk", "spent < BUDGET * piece.light", "spent < BUDGET"},
			{"a face is met however little the line moves across it", "way * way >= FLAT && ", ""},
			{"the end of a segment is as wide as its start would be", "halfTurnSine(endDirection, other)", "halfTurnSine(way, other)"},
			{"no number is drawn for a branch that cannot be", "if (random.nextFloat() < halving.chance)", "if (halving.chance > 0.0 && random.nextFloat() < halving.chance)"},
			{"the bolt grows until its last tick", "(float) tick / travelTicks()", "(float) tick / (travelTicks() + life)"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
