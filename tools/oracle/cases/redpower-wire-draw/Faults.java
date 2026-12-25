/**
 * Wrong drawings of a wire, planted to show that the comparison catches them. Each one is a text of
 * WireGeometry.java and the wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"the two ways of the frame of a wall change places", "{4, 5, 3, 2, 0, 1}", "{4, 5, 2, 3, 0, 1}"},
			{"a wire joined to nothing ends at a quarter", "SHORT = 0.26F", "SHORT = 0.25F + 1 / 32F"},
			{"the ceiling is not mirrored", "MIRRORED = 1 << 1 | 1 << 2 | 1 << 4", "MIRRORED = 1 << 2 | 1 << 4"},
			{"a side that a line runs past keeps the tile of the centre", "alongX & 007700", "CENTRE & 007700"},
			{"the tip is lit as the wire is", "light[end] = 1;", "light[end] = TIP_LIGHT;"},
			{"the wire does not show opposite the only way out", "Integer.bitCount(open) == 1 ?", "Integer.bitCount(open) == 7 ?"},
			{"an arm runs into the wire of the wall", "has(inside, arm) ? height :", "has(inside, arm) ? 0 :"},
			{"the wire at the end of a jacket is tinted", "look != Look.JACKET && look != Look.JACKET_END", "look != Look.JACKET"},
			{"the item of red alloy is dark", "&& !jacket ? FULL_STRENGTH : 0", "&& !jacket ? 0 : 0"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
