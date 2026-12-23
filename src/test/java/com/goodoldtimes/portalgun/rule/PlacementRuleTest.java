package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.portalgun.rule.PlacementRule.Attempt;
import com.goodoldtimes.portalgun.rule.PlacementRule.Cell;
import com.goodoldtimes.portalgun.rule.PlacementRule.Cells;
import com.goodoldtimes.portalgun.rule.PlacementRule.Occupant;
import com.goodoldtimes.portalgun.rule.PlacementRule.Placed;
import com.goodoldtimes.portalgun.rule.PlacementRule.Pos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Where a portal opens: the flight direction and the two attempts. */
class PlacementRuleTest {
	private static final int DOWN = 0;
	private static final int UP = 1;
	private static final int NORTH = 2;
	private static final int SOUTH = 3;
	private static final int WEST = 4;
	private static final int EAST = 5;

	private static Cell cell(int x, int y, int z, int set, int type, boolean top) {
		return new Cell(new Pos(x, y, z), new PortalPlane(set, type, top));
	}

	@Test
	void yawDirFollowsTheFlight() {
		assertEquals(1, PlacementRule.yawDir(ProjectileRule.yaw(0, 1)));
		assertEquals(2, PlacementRule.yawDir(ProjectileRule.yaw(1, 0)));
		assertEquals(3, PlacementRule.yawDir(ProjectileRule.yaw(0, -1)));
		assertEquals(0, PlacementRule.yawDir(ProjectileRule.yaw(-1, 0)));
	}

	@Test
	void yawDirSplitsOnTheDiagonals() {
		// Values stepped in jshell from the original statement.
		assertEquals(2, PlacementRule.yawDir(45.0F));
		assertEquals(1, PlacementRule.yawDir(44.9F));
		assertEquals(1, PlacementRule.yawDir(-45.0F));
		assertEquals(0, PlacementRule.yawDir(-45.1F));
		assertEquals(3, PlacementRule.yawDir(135.0F));
		assertEquals(2, PlacementRule.yawDir(134.99F));
		assertEquals(0, PlacementRule.yawDir(-135.0F));
		assertEquals(3, PlacementRule.yawDir(-180.0F));
		assertEquals(3, PlacementRule.yawDir(180.0F));
		assertEquals(1, PlacementRule.yawDir(359.0F));
		assertEquals(2, PlacementRule.yawDir(-270.0F));
		assertEquals(0, PlacementRule.yawDir(225.0F));
	}

	@Test
	void nothingBelowTheBottom() {
		for (int bottom : new int[] {0, -64}) {
			assertFalse(PlacementRule.inWorld(bottom, bottom - 1, UP));
			assertFalse(PlacementRule.inWorld(bottom, bottom, DOWN));
			assertTrue(PlacementRule.inWorld(bottom, bottom, UP));
			assertTrue(PlacementRule.inWorld(bottom, bottom, NORTH));
			assertTrue(PlacementRule.inWorld(bottom, bottom + 1, DOWN));
		}
	}

	@Test
	void aFloorTowardPlusZ() {
		int dir = PlacementRule.yawDir(ProjectileRule.yaw(0, 1));
		assertEquals(List.of(
				new Attempt(cell(10, 65, 10, PortalPlane.FLOOR, 3, false), cell(10, 65, 11, PortalPlane.FLOOR, 3, true)),
				new Attempt(cell(10, 65, 10, PortalPlane.FLOOR, 3, true), cell(10, 65, 9, PortalPlane.FLOOR, 3, false))),
				PlacementRule.attempts(10, 64, 10, UP, dir));
	}

	@Test
	void aCeilingInEachDirection() {
		assertEquals(List.of(
				new Attempt(cell(5, 9, 5, PortalPlane.CEILING, 4, false), cell(4, 9, 5, PortalPlane.CEILING, 4, true)),
				new Attempt(cell(5, 9, 5, PortalPlane.CEILING, 4, true), cell(6, 9, 5, PortalPlane.CEILING, 4, false))),
				PlacementRule.attempts(5, 10, 5, DOWN, 0));
		assertEquals(List.of(
				new Attempt(cell(5, 9, 5, PortalPlane.CEILING, 2, false), cell(6, 9, 5, PortalPlane.CEILING, 2, true)),
				new Attempt(cell(5, 9, 5, PortalPlane.CEILING, 2, true), cell(4, 9, 5, PortalPlane.CEILING, 2, false))),
				PlacementRule.attempts(5, 10, 5, DOWN, 2));
		assertEquals(List.of(
				new Attempt(cell(5, 9, 5, PortalPlane.CEILING, 1, false), cell(5, 9, 4, PortalPlane.CEILING, 1, true)),
				new Attempt(cell(5, 9, 5, PortalPlane.CEILING, 1, true), cell(5, 9, 6, PortalPlane.CEILING, 1, false))),
				PlacementRule.attempts(5, 10, 5, DOWN, 3));
	}

	@Test
	void theNorthFaceOfABlock() {
		assertEquals(List.of(
				new Attempt(cell(10, 64, 9, PortalPlane.WALL, 3, true), cell(10, 63, 9, PortalPlane.WALL, 3, false)),
				new Attempt(cell(10, 64, 9, PortalPlane.WALL, 3, false), cell(10, 65, 9, PortalPlane.WALL, 3, true))),
				PlacementRule.attempts(10, 64, 10, NORTH, 1));
	}

	@Test
	void wallTypesFollowTheHitFace() {
		assertEquals(new Pos(0, 0, 1), PlacementRule.attempts(0, 0, 0, SOUTH, 0).get(0).first().pos());
		assertEquals(1, PlacementRule.attempts(0, 0, 0, SOUTH, 0).get(0).first().plane().type());
		assertEquals(new Pos(-1, 0, 0), PlacementRule.attempts(0, 0, 0, WEST, 0).get(0).first().pos());
		assertEquals(2, PlacementRule.attempts(0, 0, 0, WEST, 0).get(0).first().plane().type());
		assertEquals(3, PlacementRule.attempts(0, 0, 0, NORTH, 0).get(0).first().plane().type());
		assertEquals(new Pos(1, 0, 0), PlacementRule.attempts(0, 0, 0, EAST, 0).get(0).first().pos());
		assertEquals(4, PlacementRule.attempts(0, 0, 0, EAST, 0).get(0).first().plane().type());
	}

	@Test
	void aWallIgnoresTheFlight() {
		assertEquals(PlacementRule.attempts(3, 4, 5, EAST, 0), PlacementRule.attempts(3, 4, 5, EAST, 3));
	}

	private static final ChannelKey DEF = ChannelKey.of(PortalChannel.DEF, "Steve");
	private static final ChannelKey COOP_A = ChannelKey.of(PortalChannel.COOP_A, "Steve");
	private static final Occupant DEF_BLUE = new Occupant(DEF, PortalColour.BLUE);
	private static final Occupant DEF_ORANGE = new Occupant(DEF, PortalColour.ORANGE);
	private static final Occupant COOP_A_ORANGE = new Occupant(COOP_A, PortalColour.ORANGE);

	/** A small world: air everywhere but the blocks put in it. */
	private static final class Grid implements Cells {
		final Set<Pos> stone = new HashSet<>();
		final Set<Pos> glass = new HashSet<>();
		final Set<Pos> glowstone = new HashSet<>();
		final Set<Pos> leaves = new HashSet<>();
		final Set<Pos> water = new HashSet<>();
		final Set<Pos> torch = new HashSet<>();
		final Set<Pos> pedestals = new HashSet<>();
		final Set<Pos> supportBelow = new HashSet<>();
		final Map<Pos, Set<Integer>> solidSides = new HashMap<>();
		final Map<Pos, Occupant> portals = new HashMap<>();

		Grid floor(int y, int x0, int x1, int z0, int z1) {
			for (int x = x0; x <= x1; x++) {
				for (int z = z0; z <= z1; z++) {
					stone.add(new Pos(x, y, z));
				}
			}
			return this;
		}

		@Override
		public boolean free(int x, int y, int z) {
			Pos p = new Pos(x, y, z);
			return !stone.contains(p) && !glass.contains(p) && !glowstone.contains(p) && !leaves.contains(p)
					&& !torch.contains(p) && !supportBelow.contains(p) && !solidSides.containsKey(p) && !portals.containsKey(p);
		}

		@Override
		public boolean liquid(int x, int y, int z) {
			return water.contains(new Pos(x, y, z));
		}

		@Override
		public boolean solidOnSide(int x, int y, int z, int face) {
			Pos p = new Pos(x, y, z);
			return stone.contains(p) || leaves.contains(p) || solidSides.getOrDefault(p, Set.of()).contains(face);
		}

		@Override
		public boolean glowstone(int x, int y, int z) {
			return glowstone.contains(new Pos(x, y, z));
		}

		@Override
		public boolean leaves(int x, int y, int z) {
			return leaves.contains(new Pos(x, y, z));
		}

		@Override
		public boolean solidCube(int x, int y, int z) {
			Pos p = new Pos(x, y, z);
			return stone.contains(p) || glass.contains(p);
		}

		@Override
		public boolean opaqueCube(int x, int y, int z) {
			return stone.contains(new Pos(x, y, z));
		}

		@Override
		public boolean pedestalNear(int x, int y, int z) {
			return pedestals.contains(new Pos(x, y, z));
		}

		@Override
		public int bottom() {
			return 0;
		}

		@Override
		public boolean readsSupportBelow(int x, int y, int z) {
			return supportBelow.contains(new Pos(x, y, z));
		}

		@Override
		public Occupant portalAt(int x, int y, int z) {
			return portals.get(new Pos(x, y, z));
		}
	}

	private static Placed shootFloor(Grid grid, ChannelKey key, PortalColour colour) {
		return PlacementRule.place(grid, key, colour, 10, 64, 10, UP, 1);
	}

	private static Attempt floorA() {
		return PlacementRule.attempts(10, 64, 10, UP, 1).get(0);
	}

	private static Attempt floorB() {
		return PlacementRule.attempts(10, 64, 10, UP, 1).get(1);
	}

	@Test
	void aCellOnStoneIsValid() {
		Grid grid = new Grid();
		grid.stone.add(new Pos(0, 0, 0));
		assertTrue(PlacementRule.valid(grid, new Pos(0, 1, 0), UP));
		assertTrue(PlacementRule.valid(grid, new Pos(0, -1, 0), DOWN));
		assertTrue(PlacementRule.valid(grid, new Pos(0, 0, -1), NORTH));
		assertTrue(PlacementRule.valid(grid, new Pos(1, 0, 0), EAST));
		assertFalse(PlacementRule.valid(grid, new Pos(0, 2, 0), UP), "nothing behind");
		assertFalse(PlacementRule.valid(grid, new Pos(0, 1, 0), DOWN), "the block behind a ceiling cell is above it");
	}

	@Test
	void aCellMustBeFreeAndDry() {
		Grid grid = new Grid();
		grid.stone.add(new Pos(0, 0, 0));
		grid.torch.add(new Pos(0, 1, 0));
		assertFalse(PlacementRule.valid(grid, new Pos(0, 1, 0), UP));
		grid.torch.clear();
		grid.water.add(new Pos(0, 1, 0));
		assertFalse(PlacementRule.valid(grid, new Pos(0, 1, 0), UP));
	}

	@Test
	void glowstoneHoldsAndLeavesNever() {
		Grid grid = new Grid();
		grid.glowstone.add(new Pos(0, 0, 0));
		grid.leaves.add(new Pos(5, 0, 0));
		assertTrue(PlacementRule.valid(grid, new Pos(0, 1, 0), UP));
		assertTrue(PlacementRule.valid(grid, new Pos(0, 0, 1), SOUTH));
		assertFalse(PlacementRule.valid(grid, new Pos(5, 1, 0), UP), "leaves even when solid on the side");
	}

	@Test
	void onlyTheSolidSideCounts() {
		Grid grid = new Grid();
		grid.solidSides.put(new Pos(0, 0, 0), Set.of(UP));
		assertTrue(PlacementRule.valid(grid, new Pos(0, 1, 0), UP));
		assertFalse(PlacementRule.valid(grid, new Pos(0, -1, 0), DOWN));
		assertFalse(PlacementRule.valid(grid, new Pos(0, 0, -1), NORTH));
	}

	@Test
	void aFloorTakesTheFirstAttempt() {
		Grid grid = new Grid().floor(64, 9, 11, 9, 11);
		assertEquals(new Placed(List.of(), Optional.of(floorA())), shootFloor(grid, DEF, PortalColour.BLUE));
	}

	@Test
	void aFloorFallsBackToTheCellBehind() {
		Grid grid = new Grid().floor(64, 9, 11, 9, 10);
		assertEquals(new Placed(List.of(), Optional.of(floorB())), shootFloor(grid, DEF, PortalColour.BLUE));
	}

	@Test
	void aFloorWithNoRoomOpensNothing() {
		Grid grid = new Grid().floor(64, 10, 10, 10, 10);
		assertEquals(new Placed(List.of(), Optional.empty()), shootFloor(grid, DEF, PortalColour.BLUE));
	}

	@Test
	void aWallFallsBackToTheCellAbove() {
		Grid grid = new Grid();
		grid.stone.add(new Pos(10, 64, 10));
		grid.stone.add(new Pos(10, 65, 10));
		Placed placed = PlacementRule.place(grid, DEF, PortalColour.ORANGE, 10, 64, 10, NORTH, 1);
		assertEquals(Optional.of(PlacementRule.attempts(10, 64, 10, NORTH, 1).get(1)), placed.portal());
	}

	@Test
	void onAWallTheOtherColourOfTheSameKeyStays() {
		Grid grid = new Grid();
		grid.stone.add(new Pos(10, 63, 10));
		grid.stone.add(new Pos(10, 64, 10));
		grid.stone.add(new Pos(10, 65, 10));
		List<Attempt> wall = PlacementRule.attempts(10, 64, 10, NORTH, 1);
		grid.portals.put(new Pos(10, 63, 9), DEF_ORANGE);
		assertEquals(new Placed(List.of(), Optional.of(wall.get(1))),
				PlacementRule.place(grid, DEF, PortalColour.BLUE, 10, 64, 10, NORTH, 1));
		grid.portals.put(new Pos(10, 65, 9), DEF_ORANGE);
		assertEquals(new Placed(List.of(), Optional.empty()),
				PlacementRule.place(grid, DEF, PortalColour.BLUE, 10, 64, 10, NORTH, 1));
	}

	@Test
	void anInvalidFirstCellChecksNothingElse() {
		Grid grid = new Grid().floor(64, 9, 11, 9, 11);
		grid.water.add(new Pos(10, 65, 10));
		grid.portals.put(new Pos(10, 65, 11), COOP_A_ORANGE);
		assertEquals(new Placed(List.of(), Optional.empty()), shootFloor(grid, DEF, PortalColour.BLUE));
	}

	@Test
	void aPortalOfTheSameColourIsReplacedInPlace() {
		Grid grid = new Grid().floor(64, 9, 11, 9, 11);
		grid.portals.put(new Pos(10, 65, 10), DEF_BLUE);
		grid.portals.put(new Pos(10, 65, 11), DEF_BLUE);
		assertEquals(new Placed(List.of(DEF_BLUE), Optional.of(floorA())), shootFloor(grid, DEF, PortalColour.BLUE));
	}

	@Test
	void aPortalOfAnotherKeyIsClosed() {
		Grid grid = new Grid().floor(64, 9, 11, 9, 11);
		grid.portals.put(new Pos(10, 65, 10), COOP_A_ORANGE);
		assertEquals(new Placed(List.of(COOP_A_ORANGE), Optional.of(floorA())), shootFloor(grid, DEF, PortalColour.BLUE));
		ChannelKey alex = ChannelKey.of(PortalChannel.SELF, "Alex");
		grid.portals.put(new Pos(10, 65, 10), new Occupant(alex, PortalColour.ORANGE));
		Placed bySteve = shootFloor(grid, ChannelKey.of(PortalChannel.SELF, "Steve"), PortalColour.BLUE);
		assertEquals(List.of(new Occupant(alex, PortalColour.ORANGE)), bySteve.close());
	}

	@Test
	void theOtherColourOfTheSameKeyStays() {
		Grid grid = new Grid().floor(64, 9, 11, 9, 11);
		grid.portals.put(new Pos(10, 65, 10), DEF_ORANGE);
		assertEquals(new Placed(List.of(), Optional.empty()), shootFloor(grid, DEF, PortalColour.BLUE));
		grid.portals.clear();
		grid.portals.put(new Pos(10, 65, 11), DEF_ORANGE);
		assertEquals(new Placed(List.of(), Optional.of(floorB())), shootFloor(grid, DEF, PortalColour.BLUE));
	}

	@Test
	void aClosedPortalStaysClosedWhenNothingOpens() {
		Grid grid = new Grid().floor(64, 10, 10, 10, 10);
		grid.portals.put(new Pos(10, 65, 11), COOP_A_ORANGE);
		grid.portals.put(new Pos(10, 65, 9), DEF_BLUE);
		assertEquals(new Placed(List.of(COOP_A_ORANGE, DEF_BLUE), Optional.empty()),
				shootFloor(grid, DEF, PortalColour.BLUE));
	}

	@Test
	void aPortalMetTwiceIsClosedOnce() {
		Grid grid = new Grid().floor(64, 9, 11, 9, 11);
		grid.portals.put(new Pos(10, 65, 10), DEF_BLUE);
		grid.portals.put(new Pos(10, 65, 11), DEF_BLUE);
		grid.water.add(new Pos(10, 65, 11));
		assertEquals(new Placed(List.of(DEF_BLUE), Optional.of(floorB())), shootFloor(grid, DEF, PortalColour.BLUE));
	}

	@Test
	void nothingBelowTheBottomClosesNothing() {
		Grid grid = new Grid();
		grid.portals.put(new Pos(0, -1, 0), COOP_A_ORANGE);
		assertEquals(new Placed(List.of(), Optional.empty()), PlacementRule.place(grid, DEF, PortalColour.BLUE, 0, 0, 0, DOWN, 1));
	}

	@Test
	void floorNearAPedestalRefusesAPortal() {
		Grid grid = new Grid().floor(64, 9, 11, 9, 11);
		grid.pedestals.add(new Pos(10, 65, 10));
		assertFalse(PlacementRule.valid(grid, new Pos(10, 65, 10), UP));
		assertEquals(new Placed(List.of(), Optional.empty()), shootFloor(grid, DEF, PortalColour.BLUE));
		grid.pedestals.clear();
		grid.pedestals.add(new Pos(10, 65, 11));
		assertEquals(Optional.of(floorB()), shootFloor(grid, DEF, PortalColour.BLUE).portal(), "only the cell ahead is refused");
		grid.stone.add(new Pos(10, 66, 11));
		assertTrue(PlacementRule.valid(grid, new Pos(10, 65, 11), DOWN), "a ceiling cell takes no notice");
		grid.stone.add(new Pos(10, 65, 12));
		assertTrue(PlacementRule.valid(grid, new Pos(10, 65, 11), NORTH), "a wall cell takes no notice");
	}

	@Test
	void supportIsReadBelowAMarkedBlock() {
		Grid grid = new Grid();
		grid.supportBelow.add(new Pos(0, 1, 0));
		Pos onTop = new Pos(0, 2, 0);
		Pos beside = new Pos(0, 1, -1);
		assertFalse(PlacementRule.valid(grid, onTop, UP), "nothing under the marked block");
		grid.stone.add(new Pos(0, 0, 0));
		assertTrue(PlacementRule.valid(grid, onTop, UP));
		assertTrue(PlacementRule.valid(grid, beside, NORTH), "a wall reads the block under the marked one too");
		assertTrue(PlacementRule.stays(grid, new PortalPlane(PortalPlane.WALL, 3, true), beside), "and stays by it");
		assertFalse(PlacementRule.valid(grid, new Pos(0, 0, 0), DOWN), "under a marked block the cell would hold itself");
		grid.stone.clear();
		grid.leaves.add(new Pos(0, 0, 0));
		assertFalse(PlacementRule.valid(grid, onTop, UP), "leaves under the marked block");
		grid.supportBelow.add(new Pos(0, 0, 0));
		grid.leaves.clear();
		grid.stone.add(new Pos(0, -1, 0));
		assertFalse(PlacementRule.valid(grid, onTop, UP), "only one step down");
	}

	@Test
	void floorPortalOverAMarkedBlockClosesAtTheNextNeighbourChange() {
		Grid grid = new Grid();
		grid.stone.add(new Pos(0, 0, 0));
		grid.supportBelow.add(new Pos(0, 1, 0));
		Pos onTop = new Pos(0, 2, 0);
		assertTrue(PlacementRule.valid(grid, onTop, UP));
		assertFalse(PlacementRule.stays(grid, new PortalPlane(PortalPlane.FLOOR, 1, false), onTop));
	}

	@Test
	void aCeilingStaysUnderASolidCube() {
		PortalPlane ceiling = new PortalPlane(PortalPlane.CEILING, 1, false);
		Grid grid = new Grid();
		grid.glass.add(new Pos(0, 1, 0));
		assertTrue(PlacementRule.stays(grid, ceiling, new Pos(0, 0, 0)));
		grid.glass.clear();
		assertFalse(PlacementRule.stays(grid, ceiling, new Pos(0, 0, 0)));
	}

	@Test
	void aFloorStaysOnAnOpaqueCube() {
		PortalPlane floor = new PortalPlane(PortalPlane.FLOOR, 1, false);
		Grid grid = new Grid();
		grid.glass.add(new Pos(0, -1, 0));
		assertFalse(PlacementRule.stays(grid, floor, new Pos(0, 0, 0)));
		grid.stone.add(new Pos(0, -1, 0));
		assertTrue(PlacementRule.stays(grid, floor, new Pos(0, 0, 0)));
	}

	/** The plane alone tells the hit face and where the other cell is, for every portal a shot or a spawner lays. */
	@Test
	void thePlaneTellsTheFaceAndTheOtherCell() {
		for (int face = 0; face < 6; face++) {
			for (int turn = 0; turn < 4; turn++) {
				List<Attempt> laid = new ArrayList<>(PlacementRule.attempts(10, 64, 10, face, turn));
				Pos clicked = new Pos(10, 64, 10).relative(face);
				float yaw = turn * 90.0F - 90.0F;
				laid.add(SpawnerRule.cells(face, clicked, yaw, pos -> true).orElseThrow());
				// With the first choice of second cell taken, the spawner lays the other one.
				Pos taken = laid.get(2).second().pos();
				laid.add(SpawnerRule.cells(face, clicked, yaw, pos -> !pos.equals(taken)).orElseThrow());
				for (Attempt attempt : laid) {
					Cell top = attempt.first().plane().top() ? attempt.first() : attempt.second();
					Cell other = attempt.first().plane().top() ? attempt.second() : attempt.first();
					assertEquals(face, PlacementRule.faceOf(top.plane()));
					assertEquals(face, PlacementRule.faceOf(other.plane()));
					assertEquals(top.pos(), other.pos().relative(PlacementRule.towardTop(other.plane())), "face " + face + ", turn " + turn);
					assertEquals(PlacementRule.towardTop(other.plane()), PlacementRule.towardTop(top.plane()));
				}
			}
		}
	}

	@Test
	void aWallStaysWhileItsSupportHolds() {
		Grid grid = new Grid();
		Pos cell = new Pos(0, 0, -1);
		grid.portals.put(cell, DEF_BLUE);
		PortalPlane north = new PortalPlane(PortalPlane.WALL, 3, true);
		assertFalse(PlacementRule.stays(grid, north, cell));
		grid.glowstone.add(new Pos(0, 0, 0));
		assertTrue(PlacementRule.stays(grid, north, cell), "the portal itself does not make the cell taken");
		grid.water.add(cell);
		assertFalse(PlacementRule.stays(grid, north, cell));
		PortalPlane east = new PortalPlane(PortalPlane.WALL, 4, true);
		grid.stone.add(new Pos(4, 0, 0));
		assertTrue(PlacementRule.stays(grid, east, new Pos(5, 0, 0)));
		assertFalse(PlacementRule.stays(grid, east, new Pos(3, 0, 0)));
		PortalPlane south = new PortalPlane(PortalPlane.WALL, 1, false);
		assertTrue(PlacementRule.stays(grid, south, new Pos(0, 0, 1)));
		assertFalse(PlacementRule.stays(grid, south, new Pos(0, 0, 2)));
		PortalPlane west = new PortalPlane(PortalPlane.WALL, 2, false);
		assertTrue(PlacementRule.stays(grid, west, new Pos(3, 0, 0)));
		assertFalse(PlacementRule.stays(grid, west, new Pos(5, 0, 0)));
	}
}
