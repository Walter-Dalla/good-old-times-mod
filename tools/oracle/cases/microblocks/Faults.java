/**
 * Wrong microblock rules, planted to show that the comparison catches them. Each one is a text of Micro.java and the
 * wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"the ring of eight covers is accepted in every thickness",
					"if (ring && family == Family.COVER && eighths == 1) return new Result(new Shape(Family.HOLLOW, 1), 8);",
					"if (ring && family == Family.COVER) return new Result(new Shape(Family.HOLLOW, eighths), 8);"},
			{"the opposite strips are the symmetric four, with place 21", "{18, 19, 20, 22}", "{18, 19, 20, 21}"},
			{"hollow covers of 1/8 see each other", "if (how == Pass.THIN_HOLLOW) {", "if (false) {"},
			{"a click as near to one edge of the face as to the next goes to the other one",
					"return a > b ? a > -b ? axisA", "return a >= b ? a > -b ? axisA"},
			{"a strip of 3/8 is cut in thickness", "return (f == Family.COVER || f == Family.HOLLOW) && q % 2 == 0 ?",
					"return (f == Family.COVER || f == Family.HOLLOW) && q % 2 == 0 || f == Family.STRIP && q == 3 ?"},
			{"a cover of an odd thickness is cut in two of the smaller half", "f == Family.HOLLOW) && q % 2 == 0 ?", "f == Family.HOLLOW) && q > 1 ?"},
			// No effect, the check is symmetric, so it is not a fault: hollow covers of 4/8 looked at before those of 3/8.
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
