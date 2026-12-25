/**
 * Wrong ways of buying fuel, planted to show that the comparison catches them. Each one is a text of
 * FuelMeter.java and the wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"the meter is not kept in 16 bits", "return (short) balance;", "return balance;"},
			{"a cell buys twice", "refill(balance, 1, 1, purchase)", "refill(balance, 1, 2, purchase)"},
			{"the rod buys once", "ROD_PURCHASES = 2", "ROD_PURCHASES = 1"},
			{"a sword level buys three times at the most", "SWORD_LEVEL, Integer.MAX_VALUE", "SWORD_LEVEL, 3"},
			{"the shears do not buy after a level", "refill(spend(now, SHEAR_LEVEL), SHEAR_LEVEL, SHEAR_PURCHASES, purchase)", "spend(now, SHEAR_LEVEL)"},
			{"the shears buy without charge", "if (charge <= 0) {", "if (charge < 0) {"},
			{"an exact price is not enough", "return balance >= cost ?", "return balance > cost ?"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
