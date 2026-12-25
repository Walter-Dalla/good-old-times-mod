/**
 * Wrong condensers, planted to show that the comparison catches them. Each one is a text of CondenserRule.java and the
 * wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"two items are eaten in a tick", "return eat(target) || changed;", "return eat(target) | eat(target) || changed;"},
			{"a damaged target is still made", "target == null || condenser.isWorn(target) ? 0", "target == null ? 0"},
			{"energy is taken without a target", "if (!canCondense() || (long) energy", "if (condenser.get(TARGET) != null && !canCondense() || (long) energy"},
			{"one item is made in a tick", "while (energy >= cost && store(condenser.product(target))) {\n\t\t\tenergy -= (int) cost;\n\t\t\tchanged = true;",
					"while (energy >= cost && store(condenser.product(target))) {\n\t\t\tenergy -= (int) cost;\n\t\t\tchanged = true;\n\t\t\tbreak;"},
			{"the item is eaten before the target is made", "boolean changed = false;", "boolean changed = eat(condenser.get(TARGET));"},
			{"Klein stars are eaten", " || condenser.isKleinStar(stack)", ""},
			{"the store has no limit when eating", "gain != 0 && energy + gain <= CAPACITY", "gain != 0"},
			{"a pipe takes anything", "target == null || condenser.isTarget(stack, target)", "target == null || true"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
