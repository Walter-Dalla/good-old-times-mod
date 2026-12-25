/**
 * Wrong armours, planted to show that the comparison catches them. Each one is a text of MatterArmorRule.java and the
 * wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"what passes common armour passes this too", "return isOuter(slot) ? new", "return cause == Cause.PAST_ARMOR ? new ArmorRule.Piece(0, 0, 0) : isOuter(slot) ? new"},
			{"limits are rounded to whole points", "this.fallLimit = fallLimit;", "this.fallLimit = fallLimit / ArmorRule.SCALE * ArmorRule.SCALE;"},
			{"the boots stay in the sum on a fall", "FALL_PRIORITY = 1;", "FALL_PRIORITY = 0;"},
			{"the boots hold a fall as any other hit", "slot == Slot.BOOTS && cause == Cause.FALL", "false"},
			{"the leggings hold as little as the boots", "slot == Slot.HELMET || slot == Slot.BOOTS", "slot != Slot.CHESTPLATE"},
			{"a red limit is that of the red plus", "RED(150, 225, 10)", "RED(250, 375, 10)"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
