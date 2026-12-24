/**
 * Wrong rules of the project table, planted to show that the comparison catches them. Each one is a text of
 * BenchRefillRule.java and the wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"the stock is searched from its last slot", "for (int slot = 0; slot < STOCK; slot++)", "for (int slot = STOCK - 1; slot >= 0; slot--)"},
			{"an ingredient that does not stack counts for the last use", "held == null || !held.stackable() || held.count() > 1", "held == null || held.count() > 1"},
			{"the grid is refilled on the last use too", "if (lastUse(gridBefore, stock)) {", "if (false) {"},
			{"a shift-craft goes on through the last use", "crafted < limit && !lastUseNow && resultNow", "crafted < limit && resultNow"},
			{"a shift-craft of what does not stack stops at one", "maxStackSize == 1 ? 16 : maxStackSize", "maxStackSize"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
