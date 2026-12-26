/**
 * Wrong drawings of a tube, planted to show that the comparison catches them. Each one is a text of TubeShape.java and the
 * wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"a tube joined to nothing shows its paint", "paint > 0 && joined != 0", "paint > 0"},
			{"the wall is not seen from inside", "(faces & 0b010101) << 1 | (faces & 0b101010) >> 1", "0"},
			{"the walls with no arm change places inside", "(faces & 0b010101) << 1 | (faces & 0b101010) >> 1", "faces"},
			{"the tile of an arm along z is not turned", "0550055", "0"},
			{"the item of the restriction tube has its own ends", "kind == TubeKind.RESTRICTION ? PLAIN_END : end(kind, 0)", "end(kind, 0)"},
			{"the floor is laid as the game does", "float u = face < 2 ? at.v() : at.u();", "float u = at.u();"},
			{"one paint is another orange", "0xFF6480", "0xFF6400"},
			{"the band of the restriction tube is the plain one", "RESTRICTION_PAINT = 78", "RESTRICTION_PAINT = 66"},
			{"an item leaves backwards", "item.scheduled ? half : 0.5F - half", "item.scheduled ? 0.5F - half : half"},
			{"the glow is one step behind", "REDSTONE_SIDE + glow", "REDSTONE_SIDE + Math.max(0, glow - 1)"},
			{"the mark has the size of the tube", "int colour) {\n\t\tBox box = new Box(LOW + INNER, LOW + INNER", "int colour) {\n\t\tBox box = new Box(LOW, LOW"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
