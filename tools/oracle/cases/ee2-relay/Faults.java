/**
 * Wrong relays, planted to show that the comparison catches them. Each one is a text of RelayRule.java and the wrong
 * text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"the bonus is added again to what leaves the stock", "sendAll(output);", "sendAll(output + level.bonus());"},
			{"a packet passed on is stored too", "if (passAll(scaled, commit)) {", "if (passAll(scaled, commit)) {\n\t\t\taccumulated += commit ? scaled : 0;"},
			{"a relay feeds a relay", "if (give(part, side, true)) {", "if (give(part, side, true) || neighbours.at(side) instanceof RelayRule relay && (relay.accumulated += part) > 0) {"},
			{"the stock may reach 0", "stock - part <= 0", "stock - part < 0"},
			{"a side is given more than the stock has", "stock - part <= 0", "stock <= 0"},
			{"a packet is cut in one part too many", "int part = scaled / takers;", "int part = scaled / (takers + 1);"},
			{"the limit counts what came since the last tick", "if (stock > level.maximum()", "if (stock + accumulated > level.maximum()"},
			{"a star is charged outside the output test", "chargeStar(output);\n\t\t}", "}\n\t\tchargeStar(output);"},
			{"a star is charged at a stock of 80", "stock <= SCALE", "stock < SCALE"},
			{"a packet is passed only to the sides that said yes", "\t\t\tgive(part, side, true);", "\t\t\tif (give(scaled, side, false)) { give(part, side, true); }"},
			{"an item burns past the maximum", "stock / SCALE + value <= level.maximum()", "stock / SCALE < level.maximum()"},
			{"a star in slot 0 stops the counter", "if (fuel.isStar()) {\n\t\t\treturn true;", "if (fuel.isStar()) {\n\t\t\treturn false;"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
