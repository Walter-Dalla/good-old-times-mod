package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.goodoldtimes.portalgun.rule.PlacementRule.Attempt;
import com.goodoldtimes.portalgun.rule.PlacementRule.Cell;
import com.goodoldtimes.portalgun.rule.PlacementRule.Pos;
import com.goodoldtimes.portalgun.rule.SpawnerRule.Choice;
import com.goodoldtimes.portalgun.rule.SpawnerRule.Edge;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The portal spawner: its cells, its planes, its redstone and its screen. */
class SpawnerRuleTest {
	private static final int DOWN = 0;
	private static final int UP = 1;
	private static final int NORTH = 2;
	private static final int SOUTH = 3;
	private static final int WEST = 4;
	private static final int EAST = 5;
	private static final Pos CELL = new Pos(10, 65, 10);

	private static Cell cell(int x, int y, int z, int set, int type, boolean top) {
		return new Cell(new Pos(x, y, z), new PortalPlane(set, type, top));
	}

	private static Optional<Attempt> open(int face, float yaw) {
		return SpawnerRule.cells(face, CELL, yaw, pos -> true);
	}

	/** The cells taken when only those of {@code free} are free. */
	private static Optional<Attempt> only(int face, float yaw, Pos... free) {
		return SpawnerRule.cells(face, CELL, yaw, Set.of(free)::contains);
	}

	@Test
	void floorSpawnerPicksTheCellByYaw() {
		assertEquals(new Attempt(cell(10, 65, 10, PortalPlane.FLOOR, 2, false), cell(11, 65, 10, PortalPlane.FLOOR, 2, true)),
				open(UP, -90.0F).orElseThrow(), "toward +x");
		assertEquals(new Attempt(cell(10, 65, 10, PortalPlane.FLOOR, 3, false), cell(10, 65, 11, PortalPlane.FLOOR, 3, true)),
				open(UP, 0.0F).orElseThrow(), "toward +z");
		assertEquals(new Attempt(cell(10, 65, 10, PortalPlane.FLOOR, 4, false), cell(9, 65, 10, PortalPlane.FLOOR, 4, true)),
				open(UP, 90.0F).orElseThrow(), "toward -x");
		assertEquals(new Attempt(cell(10, 65, 10, PortalPlane.FLOOR, 1, false), cell(10, 65, 9, PortalPlane.FLOOR, 1, true)),
				open(UP, 180.0F).orElseThrow(), "toward -z");
	}

	@Test
	void theFallbackIsTheOppositeSide() {
		assertEquals(new Attempt(cell(10, 65, 10, PortalPlane.FLOOR, 2, true), cell(9, 65, 10, PortalPlane.FLOOR, 2, false)),
				only(UP, -90.0F, CELL, new Pos(9, 65, 10)).orElseThrow());
		assertEquals(new Attempt(cell(10, 65, 10, PortalPlane.CEILING, 3, true), cell(10, 65, 9, PortalPlane.CEILING, 3, false)),
				only(DOWN, 0.0F, CELL, new Pos(10, 65, 9)).orElseThrow());
		assertEquals(Optional.empty(), only(UP, -90.0F, CELL, new Pos(10, 65, 11)), "a cell across is no fallback");
	}

	@Test
	void aWallTakesTheCellBelowThenTheOneAbove() {
		assertEquals(new Attempt(cell(10, 65, 10, PortalPlane.WALL, 3, true), cell(10, 64, 10, PortalPlane.WALL, 3, false)),
				open(NORTH, 90.0F).orElseThrow());
		assertEquals(new Attempt(cell(10, 65, 10, PortalPlane.WALL, 3, false), cell(10, 66, 10, PortalPlane.WALL, 3, true)),
				only(NORTH, 90.0F, CELL, new Pos(10, 66, 10)).orElseThrow());
		assertEquals(Optional.empty(), only(NORTH, 90.0F, CELL));
	}

	@Test
	void aTakenFirstCellTakesNothing() {
		assertEquals(Optional.empty(), SpawnerRule.cells(UP, CELL, 0.0F, pos -> !pos.equals(CELL)));
		assertEquals(Optional.empty(), SpawnerRule.cells(EAST, CELL, 0.0F, pos -> !pos.equals(CELL)));
	}

	@Test
	void floorsAndCeilingsTakeTheTypeFromTheLook() {
		int[] types = {2, 3, 4, 1};
		for (int direction = 0; direction < 4; direction++) {
			assertEquals(new PortalPlane(PortalPlane.FLOOR, types[direction], false), SpawnerRule.plane(UP, direction));
			assertEquals(new PortalPlane(PortalPlane.CEILING, types[direction], false), SpawnerRule.plane(DOWN, direction));
		}
	}

	@Test
	void wallsTakeTheTypeFromTheFace() {
		assertEquals(new PortalPlane(PortalPlane.WALL, 3, false), SpawnerRule.plane(NORTH, 0));
		assertEquals(new PortalPlane(PortalPlane.WALL, 1, false), SpawnerRule.plane(SOUTH, 0));
		assertEquals(new PortalPlane(PortalPlane.WALL, 2, false), SpawnerRule.plane(WEST, 0));
		assertEquals(new PortalPlane(PortalPlane.WALL, 4, false), SpawnerRule.plane(EAST, 0));
	}

	@Test
	void onlyAChangeOfTheSignalActs() {
		assertEquals(Edge.OPEN, SpawnerRule.onSignal(false, true, true));
		assertEquals(Edge.OPEN, SpawnerRule.onSignal(false, true, false));
		assertEquals(Edge.CLOSE, SpawnerRule.onSignal(true, false, true));
		assertEquals(Edge.NONE, SpawnerRule.onSignal(true, false, false));
		assertEquals(Edge.NONE, SpawnerRule.onSignal(true, true, true));
		assertEquals(Edge.NONE, SpawnerRule.onSignal(false, false, true));
	}

	@Test
	void theButtonsAreColoursByChannels() {
		assertEquals(new Choice(PortalColour.BLUE, PortalChannel.DEF), SpawnerRule.choice(0));
		assertEquals(new Choice(PortalColour.BLUE, PortalChannel.COOP_A), SpawnerRule.choice(1));
		assertEquals(new Choice(PortalColour.BLUE, PortalChannel.COOP_B), SpawnerRule.choice(2));
		assertEquals(new Choice(PortalColour.BLUE, PortalChannel.SELF), SpawnerRule.choice(3));
		assertEquals(new Choice(PortalColour.ORANGE, PortalChannel.DEF), SpawnerRule.choice(4));
		assertEquals(new Choice(PortalColour.ORANGE, PortalChannel.COOP_A), SpawnerRule.choice(5));
		assertEquals(new Choice(PortalColour.ORANGE, PortalChannel.COOP_B), SpawnerRule.choice(6));
		assertEquals(new Choice(PortalColour.ORANGE, PortalChannel.SELF), SpawnerRule.choice(7));
		assertEquals(SpawnerRule.choice(0), SpawnerRule.DEFAULT_CHOICE);
		assertThrows(IllegalArgumentException.class, () -> SpawnerRule.choice(8));
		assertThrows(IllegalArgumentException.class, () -> SpawnerRule.choice(-1));
	}
}
