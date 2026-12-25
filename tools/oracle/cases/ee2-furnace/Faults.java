/**
 * Wrong furnaces, planted to show that the comparison catches them. Each one is a text of FurnaceRule.java and the
 * wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"the fire is kept when the input ends", "cookTime = 0;\n\t\t\tburnTime = 0;", "cookTime = 0;"},
			{"the bonus comes for every item in the dark matter furnace", "furnace.coin()) && furnace.isOre(input)",
					"furnace.coin()) && (level == FurnaceLevel.DARK_MATTER || furnace.isOre(input))"},
			{"the red matter furnace takes nine ticks", "while (cookTime >= level.ticks()", "while (cookTime >= 9"},
			{"the red matter furnace loses what is left over", "? cookTime - level.ticks() : 0", "? 0 : 0"},
			{"energy is taken with nothing to smelt", "if (!canSmelt()) {\n\t\t\treturn false;", "if (!canSmelt() && simulate) {\n\t\t\treturn false;"},
			{"the fire does not go faster with the time", "burnTime = (int) (burnTime - step)", "burnTime = (int) (burnTime - 1)"},
			{"a Klein star lights the fire for nothing", "furnace.payKlein(KLEIN_COST)", "furnace.payKlein(0)"},
			{"a full first output is not sent away", "if (count == full && clearOutput())", "if (count < 0 && clearOutput())"},
			{"an input is spent on another product", "return furnace.same(output, product) && furnace.count(output)", "return furnace.count(output)"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
