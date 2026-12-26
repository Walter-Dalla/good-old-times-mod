/**
 * Wrong routes, planted to show that the comparison catches them. Each one is a text of TubeRouter.java and the wrong
 * text put in its place; tools/oracle/run.sh compiles a copy of the rule with it. It plants in that one file only:
 * the wrong rules of TubeFlow are planted by Compare itself, at every full run.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"a tube weighs 1", "STEP = 2;", "STEP = 1;"},
			{"the start direction is not free", "side == startDir ? 0 : 1", "1"},
			{"the first in is the first out", "new PriorityQueue<>(Comparator.comparingInt(Step::weight));", "new java.util.ArrayDeque<>();"},
			{"a tie goes to the first in", "new PriorityQueue<>(Comparator.comparingInt(Step::weight));", """
					new java.util.AbstractQueue<>() {
						private final java.util.List<Step<P>> all = new java.util.ArrayList<>();
						public boolean offer(Step<P> step) { return all.add(step); }
						public Step<P> peek() { return all.stream().reduce((a, b) -> b.weight() < a.weight() ? b : a).orElse(null); }
						public Step<P> poll() { Step<P> first = peek(); all.remove(first); return first; }
						public int size() { return all.size(); }
						public java.util.Iterator<Step<P>> iterator() { return all.iterator(); }
					};"""},
			{"the colour of the item is ignored", "(colour == 0 || paint == 0 || colour == paint)", "true"},
			{"the weight of a machine is left out", "weight + world.weight(cell, entry, mode), true)", "weight, true)"},
			{"the weight of a tube is left out", "weight + world.weight(cell, entry, mode), false)", "weight, false)"},
			{"the port is asked before the inventory", "mode != TubeItem.CALLED && world.hasRoom(",
					"mode != TubeItem.CALLED && !world.canEnter(cell, entry, mode, item) && world.hasRoom("},
			{"a called item stops at an inventory", "mode != TubeItem.CALLED && world.hasRoom(", "world.hasRoom("},
			{"a closed face of the neighbour is ignored", "(open >> facing & 1) != 0 && compatible(", "open != 0 && compatible("},
			{"a closed face of its own is ignored", "if ((open >> side & 1) != 0 && joins(", "if (joins("},
			{"every class joins an inventory", "compatible(own, PLAIN) && world.showsSlot(", "world.showsSlot("},
			{"the way back is searched too", "side != step.entry && ", ""},
			{"the counter counts only branches that lead somewhere", "item.side = ahead;\n\t\t\treturn next(exits, lastDir);", """
					item.side = ahead;
					int live = 0;
					for (int side = 0; side < 6; side++) {
						live |= (exits >> side & 1) != 0 && find(world, cell, 1 << side, item, item.mode, side) >= 0 ? 1 << side : 0;
					}
					return next(live, lastDir);"""},
			{"there is no second search", "int back = find(world, cell, joined, item, TubeItem.RETURNING, 0);", "int back = -1;"},
			{"the second search leaves out the entry", "int back = find(world, cell, joined,", "int back = find(world, cell, exits,"},
			{"the second search starts at the counter", "joined, item, TubeItem.RETURNING, 0);", "joined, item, TubeItem.RETURNING, lastDir);"},
			{"the second search moves the counter", "item.mode = TubeItem.RETURNING;\n\t\t\treturn lastDir;",
					"item.mode = TubeItem.RETURNING;\n\t\t\treturn next(exits, lastDir);"},
			{"mode 2 is kept at a junction", "if (item.mode != TubeItem.CALLED) {", "if (item.mode == TubeItem.PUSHED) {"},
			{"a called item never settles for less", "int stop = find(world, cell, joined, item, TubeItem.SEEKING, 0);", "int stop = -1;"},
			{"a tube with one exit clears mode 2", "item.side = Integer.numberOfTrailingZeros(exits);",
					"item.side = Integer.numberOfTrailingZeros(exits);\n\t\t\titem.mode = item.mode == TubeItem.RETURNING ? TubeItem.SEEKING : item.mode;"},
			{"an item with no destination leaves the counter alone", "item.side = lastDir;\n\t\treturn next(exits, lastDir);",
					"item.side = lastDir;\n\t\treturn lastDir;"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
