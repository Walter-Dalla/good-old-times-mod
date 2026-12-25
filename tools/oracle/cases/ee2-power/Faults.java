/**
 * Wrong ways of piling up drops, planted to show that the comparison catches them. Each one is a text of
 * DropListRule.java and the wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"the piles already there are not joined first", "places = join(piles);", "places = new ArrayList<>(piles);"},
			{"the rest past the last pile is lost, as in the original", "places.add(left);\n		}\n		List<Pile> after", "}\n		List<Pile> after"},
			{"a drop of another kind goes on looking instead of to the end", "				places.add(left);\n				left = null;", "				continue;"},
			{"a pile takes only from the ones after it", "if (i == j ||", "if (i >= j ||"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
