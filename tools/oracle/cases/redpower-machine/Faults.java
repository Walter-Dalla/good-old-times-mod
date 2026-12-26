/**
 * Wrong outputs, planted to show that the comparison catches them. Each one is a text of MachineOutput.java and the
 * wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it. It plants in that one file
 * only: the wrong comparison of stacks (the bands of wear moved by one) and the wrong buffers are planted by Compare
 * itself, at every run, and a run that does not catch one of them stops without a count.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String TUBE = "left = world.enterTube(cell, side, left, colour);";
	private static final String INSERT = "left = world.insert(cell, side, left);";
	private static final String[][] FAULTS = {
			{"the inventory is tried before the tube", TUBE, INSERT + " if (world.isEmpty(left)) { return left; } " + TUBE},
			{"a partial insertion counts as a refusal of the whole stack", INSERT,
					"if (world.isEmpty(world.insert(cell, side, left))) { return world.nothing(); }"},
			{"what does not fit is thrown out", " || world.holdsItems(cell, side)", ""},
			{"a stack is thrown into a solid block", " || world.isSolid(cell, side)", ""},
			{"the colour is lost", TUBE, "left = world.enterTube(cell, side, left, 0);"},
			{"thrown too slowly", "THROW_SPEED = 0.3", "THROW_SPEED = 0.2"},
			{"picked up too soon", "PICKUP_DELAY = 10", "PICKUP_DELAY = 5"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
