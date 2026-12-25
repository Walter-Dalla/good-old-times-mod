/**
 * Wrong collectors, planted to show that the comparison catches them. Each one is a text of CollectorRule.java and
 * the wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"the division is rounded up", "production / takers", "(production + takers - 1) / takers"},
			{"the stored energy is sent too", "sendAll(production);", "sendAll(production + store);"},
			{"the bonus goes to the first side only", "scaled + node.relayBonus()", "scaled + (side == 0 ? node.relayBonus() : 0)"},
			{"the remainder is kept", "if (part >= 1) {", "store += production - part * takers;\n\t\tif (part >= 1) {"},
			{"the sides are walked backwards", "neighbours.at(side)", "neighbours.at(5 - side)"},
			{"only the sides that said yes are served", "send(part, side, true);", "if (send(production, side, false)) { send(part, side, true); }"},
			{"a packet is answered from the last tick", "if (!isUsingPower()) {", "if (!working) {"},
			{"an upgrade with no place costs nothing", "price > 0 && store >= price", "price > 0 && store >= price && hasPlace()"},
			{"the product is not pulled back into slot 0", "made == null || !isUpgradable(made)", "made == null || made.matches(slots.get(lock)) || !isUpgradable(made)"},
			{"the limit is never reached", "store <= level.limit() - production", "store < level.limit() - production"},
			{"a star fills at the speed of the first level", "(long) production * star.starLevel()", "(long) production"},
			{"the fuels of the other mods are no fuel", "return items.isFuel(stack)", "return LADDER.contains(stack.id())"},
			{"a lock from another mod is thrown out", "if (!items.isFuel(goal))", "if (!LADDER.contains(goal.id()))"},
			{"the empty bucket is lost", "remainder != null ? remainder : used.less()", "used.less()"},
			{"every item stacks to 64", "Math.min(EnergyStack.MAX, items.maxCount(stack))", "EnergyStack.MAX"},
			{"the progress is measured without touching the slots", "progress = measureProgress();", "progress = slots.get(0) == null ? 0 : measureProgress();"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
