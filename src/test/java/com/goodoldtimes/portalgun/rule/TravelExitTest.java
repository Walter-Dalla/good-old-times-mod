package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.portalgun.rule.TravelRule.Body;
import com.goodoldtimes.portalgun.rule.TravelRule.Cell;
import com.goodoldtimes.portalgun.rule.TravelRule.Entry;
import com.goodoldtimes.portalgun.rule.TravelRule.Exit;
import org.junit.jupiter.api.Test;

/**
 * Where a body leaves the linked portal. Every expected value was stepped in jshell from the
 * original statements, with the original's float height offset ({@code 1.62F} for a player, 0 for
 * an item). The linked portal's cell that owns the link is at (30, 64, 40); its top cell is at
 * (31, 64, 40) on a floor or ceiling and at (30, 65, 40) on a wall. The player is 1.8 tall, the
 * item 0.25.
 */
class TravelExitTest {
	private static final float PLAYER = 1.62F;
	private static final float ITEM = 0F;
	private static final double PLAYER_HEIGHT = 1.8;
	private static final double ITEM_HEIGHT = 0.25;
	private static final Cell LINK = new Cell(30, 64, 40);
	private static final Cell FLAT_TOP = new Cell(31, 64, 40);
	private static final Cell WALL_TOP = new Cell(30, 65, 40);

	private static PortalPlane plane(int set, int type, boolean top) {
		return new PortalPlane(set, type, top);
	}

	private static Exit travel(PortalPlane in, Cell cell, PortalPlane out, double feet, float offset, double height,
			double vx, double vy, double vz, float yaw, boolean living, boolean onGround) {
		Body body = new Body(cell.x() + 0.2, feet, cell.z() + 0.2, cell.x() + 0.8, feet + height, cell.z() + 0.8,
				vx, vy, vz);
		Cell top = out.set() == PortalPlane.WALL ? WALL_TOP : FLAT_TOP;
		return TravelRule.exit(new Entry(in, cell, out, LINK, top, body, feet, yaw, offset, living, onGround, false));
	}

	private static void assertExit(Exit expected, Exit actual) {
		assertEquals(expected.x(), actual.x(), "x");
		assertEquals(expected.feetY(), actual.feetY(), "feetY");
		assertEquals(expected.z(), actual.z(), "z");
		assertEquals(expected.vx(), actual.vx(), "vx");
		assertEquals(expected.vy(), actual.vy(), "vy");
		assertEquals(expected.vz(), actual.vz(), "vz");
		assertEquals(expected.yaw(), actual.yaw(), "yaw");
		assertEquals(expected, actual);
	}

	@Test
	void ceilingToCeiling() {
		PortalPlane out = plane(PortalPlane.CEILING, 2, false);
		assertExit(new Exit(30.5, 62.3, 40.5, -0.2, -0.5, 0.1, 120.0F, false, false, false),
				travel(plane(PortalPlane.CEILING, 1, false), new Cell(10, 70, 20), out,
						68.5, PLAYER, PLAYER_HEIGHT, 0.1, 0.5, 0.2, 30F, true, false));
		assertExit(new Exit(31.5, 63.39999999999999, 40.5, -0.2, -0.5, 0.1, 120.0F, false, false, false),
				travel(plane(PortalPlane.CEILING, 1, true), new Cell(11, 70, 20), out,
						69.6, ITEM, ITEM_HEIGHT, 0.1, 0.5, 0.2, 30F, false, false));
	}

	@Test
	void ceilingToFloor() {
		PortalPlane in = plane(PortalPlane.CEILING, 1, false);
		PortalPlane out = plane(PortalPlane.FLOOR, 3, false);
		Cell cell = new Cell(10, 70, 20);
		assertExit(new Exit(30.5, 62.599999999999994, 40.5, -0.1, 0.08, -0.2, 80.0F, true, false, true),
				travel(in, cell, out, 68.5, PLAYER, PLAYER_HEIGHT, 0.1, 0.08, 0.2, -100F, true, false));
		assertExit(new Exit(30.5, 63.699999999999996, 40.5, -0.1, 0.19, -0.2, 80.0F, false, false, true),
				travel(in, cell, out, 69.6, ITEM, ITEM_HEIGHT, 0.1, 0.08, 0.2, -100F, false, false));
		assertExit(new Exit(30.5, 62.599999999999994, 40.5, -0.1, 0.5, -0.2, 80.0F, false, false, true),
				travel(in, cell, out, 68.5, PLAYER, PLAYER_HEIGHT, 0.1, 0.5, 0.2, -100F, true, false));
	}

	@Test
	void ceilingToWall() {
		PortalPlane out = plane(PortalPlane.WALL, 2, false);
		assertExit(new Exit(30.5, 64.1, 40.5, -0.17, 0.0, 0.0, 90.0F, false, true, true),
				travel(plane(PortalPlane.CEILING, 1, true), new Cell(11, 70, 20), out,
						68.5, PLAYER, PLAYER_HEIGHT, 0.1, 0.1, 0.2, 45F, true, false));
		assertExit(new Exit(30.5, 64.1, 40.5, -0.4, 0.0, 0.0, 90.0F, false, true, true),
				travel(plane(PortalPlane.CEILING, 1, false), new Cell(10, 70, 20), out,
						69.6, ITEM, ITEM_HEIGHT, 0.1, 0.4, 0.2, 45F, false, false));
	}

	@Test
	void floorToCeiling() {
		PortalPlane out = plane(PortalPlane.CEILING, 4, false);
		assertExit(new Exit(30.5, 63.10000000000001, 40.5, 0.2, -0.8, -0.1, 260.0F, false, false, false),
				travel(plane(PortalPlane.FLOOR, 1, false), new Cell(10, 60, 20), out,
						60.3, PLAYER, PLAYER_HEIGHT, 0.1, -0.8, 0.2, 350F, true, false));
		assertExit(new Exit(31.5, 64.65, 40.5, 0.2, -0.8, -0.1, 260.0F, false, false, false),
				travel(plane(PortalPlane.FLOOR, 1, true), new Cell(11, 60, 20), out,
						60.3, ITEM, ITEM_HEIGHT, 0.1, -0.8, 0.2, 350F, false, false));
	}

	@Test
	void floorToFloor() {
		PortalPlane in = plane(PortalPlane.FLOOR, 1, false);
		PortalPlane out = plane(PortalPlane.FLOOR, 1, false);
		Cell cell = new Cell(10, 60, 20);
		assertExit(new Exit(30.5, 64.39999999999999, 40.5, 0.1, 0.975, 0.2, 10.0F, false, false, true),
				travel(in, cell, out, 60.3, PLAYER, PLAYER_HEIGHT, 0.1, -0.9, 0.2, 10F, true, false));
		assertExit(new Exit(30.5, 64.39999999999999, 40.5, 0.1, 1.2, 0.2, 10.0F, false, false, true),
				travel(in, cell, out, 60.3, ITEM, ITEM_HEIGHT, 0.1, -0.9, 0.2, 10F, false, false));
		assertExit(new Exit(30.5, 64.39999999999999, 40.5, 0.0, 0.475, 0.0, 10.0F, false, false, true),
				travel(in, cell, out, 60.3, PLAYER, PLAYER_HEIGHT, 0.0, -0.5, 0.0, 10F, true, false));
		assertExit(new Exit(30.5, 64.1, 40.5, 0.0, 0.076, 0.0, 10.0F, true, false, true),
				travel(in, cell, out, 60.0, PLAYER, PLAYER_HEIGHT, 0.0, -0.08, 0.0, 10F, true, true));
		assertExit(new Exit(30.5, 64.1, 40.5, 0.0, 0.3066666666666667, 0.0, 10.0F, false, false, true),
				travel(in, cell, out, 60.0, ITEM, ITEM_HEIGHT, 0.0, -0.08, 0.0, 10F, false, true));
	}

	@Test
	void negativeTypeDifferencesBetweenFloorsAndCeilings() {
		assertExit(new Exit(30.5, 64.39999999999999, 40.5, -0.2, 0.975, 0.1, -260.0F, false, false, true),
				travel(plane(PortalPlane.FLOOR, 4, false), new Cell(10, 60, 20), plane(PortalPlane.FLOOR, 1, false),
						60.3, PLAYER, PLAYER_HEIGHT, 0.1, -0.9, 0.2, 10F, true, false));
		assertExit(new Exit(30.5, 63.39999999999999, 40.5, -0.1, -0.5, -0.2, -150.0F, false, false, false),
				travel(plane(PortalPlane.CEILING, 3, false), new Cell(10, 70, 20), plane(PortalPlane.CEILING, 1, false),
						69.6, ITEM, ITEM_HEIGHT, 0.1, 0.5, 0.2, 30F, false, false));
		assertExit(new Exit(30.5, 63.10000000000001, 40.5, 0.2, -0.8, -0.1, 260.0F, false, false, false),
				travel(plane(PortalPlane.FLOOR, 2, false), new Cell(10, 60, 20), plane(PortalPlane.CEILING, 1, false),
						60.3, PLAYER, PLAYER_HEIGHT, 0.1, -0.8, 0.2, 350F, true, false));
	}

	@Test
	void floorToWall() {
		PortalPlane out = plane(PortalPlane.WALL, 4, false);
		assertExit(new Exit(30.5, 64.05, 40.5, 0.6, 0.0, 0.0, 270.0F, false, true, true),
				travel(plane(PortalPlane.FLOOR, 1, true), new Cell(11, 60, 20), out,
						60.3, PLAYER, PLAYER_HEIGHT, 0.1, -0.5, 0.2, 10F, true, false));
		assertExit(new Exit(30.5, 64.05, 40.5, 0.20400000000000001, 0.0, 0.0, 270.0F, false, true, true),
				travel(plane(PortalPlane.FLOOR, 1, false), new Cell(10, 60, 20), out,
						60.3, ITEM, ITEM_HEIGHT, 0.1, -0.1, 0.2, 10F, false, false));
	}

	@Test
	void wallToCeiling() {
		PortalPlane out = plane(PortalPlane.CEILING, 3, false);
		assertExit(new Exit(30.5, 62.37999999523163, 40.5, 0.0, -0.587167162, 0.0, 0.0F, false, false, false),
				travel(plane(PortalPlane.WALL, 1, false), new Cell(10, 60, 20), out,
						60.0, PLAYER, PLAYER_HEIGHT, 0.05, 0.0, -0.25, 180F, true, false));
		assertExit(new Exit(31.5, 63.0, 40.5, 0.0, -1.0, 0.0, 0.0F, false, false, false),
				travel(plane(PortalPlane.WALL, 1, true), new Cell(10, 61, 20), out,
						60.0, PLAYER, PLAYER_HEIGHT, 0.05, 0.0, -0.25, 180F, true, true));
		assertExit(new Exit(30.5, 64.2, 40.5, 0.0, -0.25, 0.0, 0.0F, false, false, false),
				travel(plane(PortalPlane.WALL, 1, false), new Cell(10, 60, 20), out,
						60.2, ITEM, ITEM_HEIGHT, 0.05, 0.0, -0.25, 180F, false, false));
	}

	@Test
	void wallToFloor() {
		PortalPlane in = plane(PortalPlane.WALL, 2, false);
		PortalPlane out = plane(PortalPlane.FLOOR, 1, false);
		Cell cell = new Cell(10, 60, 20);
		assertExit(new Exit(30.5, 64.1, 40.5, 0.0, 0.8, 0.0, 180.0F, false, false, true),
				travel(in, cell, out, 60.0, PLAYER, PLAYER_HEIGHT, 0.2, 0.0, 0.03, 270F, true, true));
		assertExit(new Exit(30.5, 64.1, 40.5, 0.0, 0.30000000000000004, 0.0, 180.0F, false, false, true),
				travel(in, cell, out, 60.2, ITEM, ITEM_HEIGHT, 0.2, 0.0, 0.03, 270F, false, false));
		assertExit(new Exit(30.5, 64.1, 40.5, 0.0, 0.16, 0.0, 180.0F, true, false, true),
				travel(in, cell, out, 60.0, PLAYER, PLAYER_HEIGHT, 0.04, 0.0, 0.0, 270F, true, true));
	}

	@Test
	void wallToWall() {
		PortalPlane low = plane(PortalPlane.WALL, 1, false);
		Cell cell = new Cell(10, 60, 20);
		assertExit(new Exit(30.5, 64.01, 40.5, -0.25, -0.08, -0.05, 90.0F, false, false, false),
				travel(low, cell, plane(PortalPlane.WALL, 2, false),
						60.0, PLAYER, PLAYER_HEIGHT, 0.05, -0.08, -0.25, 180F, true, true));
		assertExit(new Exit(30.5, 65.21000000000001, 40.5, -0.25, -0.08, -0.05, 90.0F, false, false, false),
				travel(plane(PortalPlane.WALL, 1, true), new Cell(10, 61, 20), plane(PortalPlane.WALL, 2, false),
						61.2, ITEM, ITEM_HEIGHT, 0.05, -0.08, -0.25, 180F, false, false));
		assertExit(new Exit(30.5, 64.01, 40.5, 0.05, 0.0, -0.25, 180.0F, false, false, true),
				travel(low, cell, plane(PortalPlane.WALL, 3, false),
						60.0, PLAYER, PLAYER_HEIGHT, 0.05, 0.0, -0.25, 180F, true, true));
		assertExit(new Exit(30.5, 64.01, 40.5, -0.05, 0.0, 0.25, 0.0F, false, false, true),
				travel(low, cell, plane(PortalPlane.WALL, 1, false),
						60.0, ITEM, ITEM_HEIGHT, 0.05, 0.0, -0.25, 180F, false, true));
		assertExit(new Exit(30.5, 64.01, 40.5, 0.05, 0.0, 0.3, -0.0F, false, false, true),
				travel(plane(PortalPlane.WALL, 4, false), cell, plane(PortalPlane.WALL, 1, false),
						60.0, PLAYER, PLAYER_HEIGHT, -0.3, 0.0, 0.05, 90F, true, true));
	}

	@Test
	void wallToWallTurningTheOtherWay() {
		Cell cell = new Cell(10, 60, 20);
		assertExit(new Exit(30.5, 64.01, 40.5, -0.25, 0.0, 0.05, -270.0F, false, false, true),
				travel(plane(PortalPlane.WALL, 3, false), cell, plane(PortalPlane.WALL, 2, false),
						60.0, PLAYER, PLAYER_HEIGHT, 0.05, 0.0, 0.25, 0F, true, true));
		assertExit(new Exit(30.5, 64.01, 40.5, 0.25, 0.0, 0.05, 270.0F, false, false, true),
				travel(plane(PortalPlane.WALL, 1, false), cell, plane(PortalPlane.WALL, 4, false),
						60.0, ITEM, ITEM_HEIGHT, 0.05, 0.0, -0.25, 180F, false, true));
	}

	/** An energy pellet, flat at the height of its path, entering at {@code height} over the cell's base. */
	private static Exit pellet(PortalPlane in, Cell cell, PortalPlane out, double height, double vx, double vy, double vz) {
		double y = cell.y() + height;
		Body body = new Body(cell.x() + 0.3, y, cell.z() + 0.3, cell.x() + 0.7, y, cell.z() + 0.7, vx, vy, vz);
		Cell top = out.set() == PortalPlane.WALL ? WALL_TOP : FLAT_TOP;
		return TravelRule.exit(new Entry(in, cell, out, LINK, top, body, y, 0F, 0F, false, false, true));
	}

	/** The place, the speed, and that neither a jump nor the fall is touched. */
	private static void assertPellet(double x, double y, double vx, double vy, double vz, Exit actual) {
		assertEquals(new Exit(x, y, 40.5, vx, vy, vz, actual.yaw(), false, false, false), actual);
	}

	/** At whatever height it entered, 0.5 over the base of the exit cell, its speed only turned. */
	@Test
	void pelletLeavesAtTheFixedHeight() {
		Cell cell = new Cell(10, 60, 20);
		PortalPlane wall = plane(PortalPlane.WALL, 1, false);
		PortalPlane floor = plane(PortalPlane.FLOOR, 1, false);
		PortalPlane ceiling = plane(PortalPlane.CEILING, 1, false);
		assertPellet(30.5, 64.5, -0.2751, 0.0, -0.0, pellet(wall, cell, plane(PortalPlane.WALL, 2, false), 0.2, 0.0, 0.0, -0.2751));
		assertPellet(30.5, 65.5, 0.0, 0.0, -0.2751,
				pellet(plane(PortalPlane.WALL, 1, true), cell, plane(PortalPlane.WALL, 3, false), 0.9, 0.0, 0.0, -0.2751));
		assertPellet(30.5, 64.5, 0.0, 0.1, 0.0, pellet(plane(PortalPlane.WALL, 2, false), cell, floor, 0.2, 0.1, 0.0, 0.03));
		assertPellet(30.5, 64.5, 0.0, -0.2751, 0.0, pellet(wall, cell, plane(PortalPlane.CEILING, 3, false), 0.2, 0.0, 0.0, -0.2751));
		assertPellet(30.5, 64.5, -0.05, -0.25, 0.1, pellet(ceiling, cell, plane(PortalPlane.CEILING, 2, false), 0.9, 0.1, 0.25, 0.05));
		assertPellet(30.5, 64.5, -0.1, 0.08, -0.05, pellet(ceiling, cell, plane(PortalPlane.FLOOR, 3, false), 0.9, 0.1, 0.08, 0.05));
		assertPellet(30.5, 64.5, 0.1, 0.08, 0.05, pellet(floor, cell, floor, 0.1, 0.1, -0.08, 0.05));
		assertPellet(31.5, 64.5, 0.05, -0.25, -0.1,
				pellet(plane(PortalPlane.FLOOR, 1, true), cell, plane(PortalPlane.CEILING, 4, false), 0.1, 0.1, -0.25, 0.05));
		assertPellet(30.5, 64.5, -0.1, 0.0, 0.0, pellet(ceiling, cell, plane(PortalPlane.WALL, 2, false), 0.9, 0.1, 0.1, 0.2));
		assertPellet(30.5, 64.5, 0.2751, 0.0, 0.0, pellet(floor, cell, plane(PortalPlane.WALL, 4, false), 0.1, 0.0, -0.2751, 0.0));
	}

	/** Out of a wall a fall slower than 0.17 leaves at 0.17, the one speed that is not kept. */
	@Test
	void slowPelletFromAFloorPortalLeavesAWallFaster() {
		assertPellet(30.5, 64.5, 0.17, 0.0, 0.0,
				pellet(plane(PortalPlane.FLOOR, 1, false), new Cell(10, 60, 20), plane(PortalPlane.WALL, 4, false), 0.1, 0.2, -0.1, 0.1));
	}

	/** From the top cell of a floor, and of a ceiling, it leaves by the upper half of the wall portal. */
	@Test
	void pelletFromTheTopCellOfAFloorPortalLeavesAWallOneCellHigher() {
		Cell cell = new Cell(11, 60, 20);
		assertPellet(30.5, 65.5, 0.2751, 0.0, 0.0,
				pellet(plane(PortalPlane.FLOOR, 1, true), cell, plane(PortalPlane.WALL, 4, false), 0.1, 0.0, -0.2751, 0.0));
		assertPellet(30.5, 65.5, -0.2751, 0.0, 0.0,
				pellet(plane(PortalPlane.CEILING, 1, true), cell, plane(PortalPlane.WALL, 2, false), 0.9, 0.0, 0.2751, 0.0));
	}

	/** The cell a body leaves from, and that {@link TravelRule#exit} leaves at its centre. */
	@Test
	void exitCellIsTheCellOfTheSameKindExceptIntoAWallFromAFloorOrCeiling() {
		assertExitCell(LINK, plane(PortalPlane.FLOOR, 1, false), plane(PortalPlane.FLOOR, 2, false));
		assertExitCell(FLAT_TOP, plane(PortalPlane.FLOOR, 1, true), plane(PortalPlane.FLOOR, 2, false));
		assertExitCell(FLAT_TOP, plane(PortalPlane.CEILING, 1, true), plane(PortalPlane.CEILING, 2, false));
		assertExitCell(LINK, plane(PortalPlane.FLOOR, 1, true), plane(PortalPlane.WALL, 3, false));
		assertExitCell(LINK, plane(PortalPlane.CEILING, 1, true), plane(PortalPlane.WALL, 3, false));
		assertExitCell(WALL_TOP, plane(PortalPlane.WALL, 1, true), plane(PortalPlane.WALL, 3, false));
		assertExitCell(LINK, plane(PortalPlane.WALL, 1, false), plane(PortalPlane.WALL, 3, false));
		assertExitCell(FLAT_TOP, plane(PortalPlane.WALL, 1, true), plane(PortalPlane.FLOOR, 2, false));
	}

	private static void assertExitCell(Cell expected, PortalPlane in, PortalPlane out) {
		Cell cell = new Cell(10, 70, 20);
		Body body = new Body(10.2, 70.0, 20.2, 10.8, 70.25, 20.8, 0.0, -0.3, 0.0);
		Cell top = out.set() == PortalPlane.WALL ? WALL_TOP : FLAT_TOP;
		Entry entry = new Entry(in, cell, out, LINK, top, body, 70.0, 0F, ITEM, false, false, false);
		assertEquals(expected, TravelRule.exitCell(entry), in + " into " + out);
		Exit exit = TravelRule.exit(entry);
		assertEquals(expected.x() + 0.5, exit.x(), "exit x");
		assertEquals(expected.z() + 0.5, exit.z(), "exit z");
	}
}
