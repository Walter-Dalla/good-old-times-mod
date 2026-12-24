/**
 * Wrong drawings of a block, planted to show that the comparison catches them. Each one is a text of
 * MicroGeometry.java and the wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"the strips shrink before the corners", "corners();\n\t\t\tstrips();", "strips();\n\t\t\tcorners();"},
			{"the glass covers come first", "covers(false);\n\t\t\tcovers(true);", "covers(true);\n\t\t\tcovers(false);"},
			{"crossed columns meet in a cube of the thinnest", "parts[place].eighths() > parts[thickest]", "parts[place].eighths() < parts[thickest]"},
			{"every face of a cover is drawn", "1 << (face ^ 1) | ALL_FACES & ~opaque", "ALL_FACES"},
			{"the strips are ordered by thickness", "{7, 6, 5, 3, 4, 2, 1}", "{7, 6, 5, 4, 3, 2, 1}"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
