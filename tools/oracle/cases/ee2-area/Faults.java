import java.util.List;

/**
 * Wrong rules of the areas, each one a change of a text that is once in AreaRule.java, planted to show that the
 * comparison catches them. Usage: java Faults.java count | (what | old | new) number.
 */
final class Faults {
	private record Fault(String what, String old, String planted) {
	}

	private static final List<Fault> FAULTS = List.of(
			new Fault("a vein goes breadth first", "new AreaAction(Shape.vein(clicked), vein(start -> start.block().equals(GRAVEL))", """
					new AreaAction(visitor -> {
						java.util.Deque<Cell> next = new java.util.ArrayDeque<>();
						next.add(clicked);
						while (!next.isEmpty()) {
							Cell cell = next.poll();
							if (visitor.visit(cell, clicked)) {
								Shape.cube(cell, 1).walk((near, same) -> next.add(near));
							}
						}
					}, vein(start -> start.block().equals(GRAVEL))"""),
			new Fault("the axe goes from the bottom up", "new AreaAction(Shape.axe(origin, charge),",
					"new AreaAction(Shape.box(origin, 1 - 2 * charge, -2, 1 - 2 * charge, 2 * charge - 1, 2 * charge + 1, 2 * charge - 1),"),
			new Fault("leaves cost the axe a unit", "target.is(Kind.LEAVES) ? 0 : 1", "1"),
			new Fault("the hammer goes from near to far", "new AreaAction(Shape.hammer(clicked, face, charge),", """
					new AreaAction(visitor -> {
						List<Cell> cells = new ArrayList<>();
						Shape.hammer(clicked, face, charge).walk((cell, start) -> cells.add(cell));
						cells.sort(java.util.Comparator.comparingInt(cell -> Math.abs((cell.x() - clicked.x()) * face.x
								+ (cell.y() - clicked.y()) * face.y + (cell.z() - clicked.z()) * face.z)));
						Shape.cells(cells).walk(visitor);
					},"""),
			new Fault("a catalyst buys after it looks at the block", "Gate.FUEL, target -> 1, true)", "Gate.FUEL, target -> 1, false)"),
			new Fault("an empty cell costs a catalyst a unit", "!action.filter().test(target, start) || target.locked()) {",
					"!action.filter().test(target, start) || target.locked()) {\nif (action.buysBeforeFilter() && target.air()) balance--;"),
			new Fault("the walk ends at the first block without fuel", "action.visits().walk(walk);", """
					boolean[] over = new boolean[1];
					action.visits().walk((cell, from) -> {
						if (over[0]) {
							return false;
						}
						boolean on = walk.visit(cell, from);
						Target left = site.read(cell);
						over[0] = !on && action.gate() == Gate.FUEL && walk.balance < 1 && action.filter().test(left, left);
						return on;
					});"""),
			new Fault("it buys until there is fuel", "if (balance < 1) {\n\t\t\t\tbuy();", """
					for (int had = -1; balance < 1 && had < purchases.size();) {
						had = purchases.size();
						buy();"""),
			new Fault("a vein links every ore", "target.block().equals(start.block())", "(target.is(Kind.ORE) || target.block().equals(start.block()))"),
			new Fault("the shears buy on a click", "Gate.NO_FUEL, target -> 1", "Gate.FUEL, target -> 1"),
			new Fault("there is no debt", "(short) (balance - action.charge().applyAsInt(target))",
					"(short) Math.max(Math.min(balance, 0), balance - action.charge().applyAsInt(target))"),
			new Fault("the debt stops at the lowest number", "balance = (short) (balance - action.charge().applyAsInt(target))",
					"balance = (short) Math.max(Short.MIN_VALUE, balance - action.charge().applyAsInt(target))"),
			new Fault("a second purchase is not worth trying", "if (units > 0) {", "if (units > 4) {"),
			new Fault("the shovel's square costs", "Gate.FUEL, target -> 0, false)", "Gate.FUEL, target -> 1, false)"),
			new Fault("a hammer breaks what holds a block entity", "return !target.blockEntity() && ", "return "),
			new Fault("the pickaxe looks three cells around", "Shape.cube(head, 2)", "Shape.cube(head, 3)"));

	private Faults() {
	}

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.size());
			return;
		}
		Fault fault = FAULTS.get(Integer.parseInt(args[1]) - 1);
		System.out.println(switch (args[0]) {
			case "what" -> fault.what;
			case "old" -> fault.old;
			default -> fault.planted;
		});
	}
}
