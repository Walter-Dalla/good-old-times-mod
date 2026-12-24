/**
 * Wrong clocks of the jammers, planted to show that the comparison catches them. Each one is a text of
 * JamRule.java and the wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"a waiting block is fired at every 200 ticks", "BLOCK(200, 400,", "BLOCK(200, 200,"},
			{"a jam ends without a last bolt when a jammer is still near", "new Step(now == 0 ? TIMEOUT : now,", "new Step(now,"},
			{"the term is only ever longer than its middle", "applyAsInt(TERM_SPREAD * 2) - TERM_SPREAD", "applyAsInt(TERM_SPREAD * 2)"},
			{"a jammed player is not hit again", "PLAYER(100, 100, 200,", "PLAYER(100, 100, 0,"},
			{"a creature keeps its term as a player does", "MOB(100, 100, 200, 10, false)", "MOB(100, 100, 200, 10, true)"},
			{"the range includes its own edge", "distanceSquared < RANGE", "distanceSquared <= RANGE"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
