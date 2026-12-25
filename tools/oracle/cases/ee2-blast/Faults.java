/**
 * Wrong explosions, planted to show that the comparison catches them. Each one is a text of BlastRule.java and the
 * wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"a nova spares a weak block its ray ends in", "0.3F, 30, 1.7F, false", "0.3F, 0, 1.7F, false"},
			{"a combustion counts the low resistances", "false, 12, 0, 0, 2, true", "false, -1, 0, 0, 2, true"},
			{"the steps are swapped", "(0.8F, 0.6F, true, -1, 0.3F, 30, 1.7F, false);\n\t/** Of the hyperkinetic lens and the armour. */\n"
					+ "\tpublic static final BlastKind COMBUSTION = new BlastKind(0.6F, 0.3F,",
					"(0.8F, 0.3F, true, -1, 0.3F, 30, 1.7F, false);\n\t/** Of the hyperkinetic lens and the armour. */\n"
							+ "\tpublic static final BlastKind COMBUSTION = new BlastKind(0.6F, 0.6F,"},
			{"a nova hurts", "30, 1.7F, false", "30, 1.7F, true"},
			{"a nova goes by the declared resistance", "0.6F, true, -1", "0.6F, false, -1"},
			{"the blocks are cleared from the other end", "new ArrayList<>(cells).reversed()", "new ArrayList<>(cells)"},
			{"the ball appears at the centre with an owner", "return ownerEyes == null ? centre", "return ownerEyes == null || true ? centre"},
			{"a drop that does not fit a stack whole takes a new one", "Math.min(left, held.maxCount() - held.count()) : 0",
					"(held.maxCount() - held.count() >= left ? left : 0) : 0"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
