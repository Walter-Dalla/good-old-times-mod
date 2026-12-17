package com.goodoldtimes.forestry.cultivation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.cultivation.FarmOutputRule.Face;
import com.goodoldtimes.forestry.cultivation.HarvesterKind.Cell;
import com.goodoldtimes.forestry.cultivation.HarvesterKind.Cut;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/** A harvester at work, with no game: the walk, the trunk, the slots, the faces and what is saved. */
class HarvesterRuleTest {
	private static final String OAK = "minecraft:oak_log";
	private static final String SAPLING = "minecraft:oak_sapling";
	private static final String APPLE = "minecraft:apple";
	private static final int LIMIT = 64;
	/** Cells of a tall area. */
	private static final int TALL_CELLS = 21 * 13 * 21;

	private record Stack(String item, int count) {
	}

	private static final class FakeHost implements HarvesterRule.Host<Stack> {
		final Map<Cell, String> blocks = new HashMap<>();
		final Stack[] slots = new Stack[HarvesterRule.SLOTS];
		final List<Stack> lying = new ArrayList<>();
		/** What a block drops, when it is not one of itself. */
		final Map<String, List<Stack>> drops = new HashMap<>();
		final List<Cell> cuts = new ArrayList<>();
		final Set<Cell> looked = new HashSet<>();
		int collects;
		int pushes;

		FakeHost trunk(int dx, int dy, int dz, int height) {
			for (int y = 0; y < height; y++) {
				blocks.put(new Cell(dx, dy + y, dz), OAK);
			}
			return this;
		}

		@Override
		public String idAt(int dx, int dy, int dz) {
			looked.add(new Cell(dx, dy, dz));
			return blocks.getOrDefault(new Cell(dx, dy, dz), "minecraft:air");
		}

		@Override
		public boolean isNaturalLog(int dx, int dy, int dz) {
			return idAt(dx, dy, dz).equals(OAK);
		}

		@Override
		public boolean isSapling(int dx, int dy, int dz) {
			return idAt(dx, dy, dz).equals(SAPLING);
		}

		@Override
		public int ageAt(int dx, int dy, int dz) {
			return 7;
		}

		@Override
		public String itemAt(int slot) {
			return slots[slot] == null ? null : slots[slot].item();
		}

		@Override
		public String itemOf(Stack stack) {
			return stack.item();
		}

		@Override
		public boolean hasRoom(int slot, Stack stack) {
			return slots[slot] == null || slots[slot].item().equals(stack.item()) && slots[slot].count() < LIMIT;
		}

		@Override
		public boolean putWhole(int slot, Stack stack) {
			int held = slots[slot] == null ? 0 : slots[slot].count();
			if (!hasRoom(slot, stack) || held + stack.count() > LIMIT) {
				return false;
			}
			slots[slot] = new Stack(stack.item(), held + stack.count());
			return true;
		}

		@Override
		public List<Stack> cut(int dx, int dy, int dz, Cut cut) {
			Cell cell = new Cell(dx, dy, dz);
			cuts.add(cell);
			String block = blocks.put(cell, cut.leaves());
			return cut.givesOwnDrops() ? drops.getOrDefault(block, List.of(new Stack(block, 1)))
					: List.of(new Stack(cut.item(), 1));
		}

		@Override
		public void collectWindfall(Predicate<Stack> keep) {
			collects++;
			lying.removeIf(keep);
		}

		@Override
		public void push() {
			pushes++;
		}
	}

	private final FakeHost host = new FakeHost();

	private HarvesterRule<Stack> harvester(HarvesterKind kind) {
		return new HarvesterRule<>(kind, host);
	}

	@Test
	void pendingCellWithNoCropUsesNoEnergy() {
		HarvesterRule<Stack> logger = harvester(HarvesterKind.LOGGER);
		host.trunk(-10, -2, -9, 2);
		assertTrue(logger.work());
		Cell next = new Cell(-10, -1, -9);
		assertEquals(next, logger.save().pending());
		host.blocks.remove(next);
		host.looked.clear();
		assertFalse(logger.work());
		assertEquals(Set.of(next), host.looked, "only the pending cell");
		assertNull(logger.save().pending(), "forgotten");
		assertTrue(logger.work(), "back to the walk");
	}

	@Test
	void pendingCellWithAnUnripeCropUsesEnergyAndIsForgotten() {
		HarvesterRule<Stack> logger = harvester(HarvesterKind.LOGGER);
		logger.load(new HarvesterRule.Saved(new AreaCursor.Saved(0, 0, 0, false), new Cell(1, 0, 1)));
		host.blocks.put(new Cell(1, 0, 1), SAPLING);
		assertTrue(logger.work());
		assertEquals(List.of(), host.cuts);
		assertNull(logger.save().pending());
	}

	@Test
	void pendingCellNeitherCollectsNorPushes() {
		HarvesterRule<Stack> logger = harvester(HarvesterKind.LOGGER);
		host.trunk(-10, -2, -9, 2);
		logger.work();
		assertEquals(List.of(1, 1), List.of(host.collects, host.pushes));
		host.lying.add(new Stack(APPLE, 1));
		logger.work();
		assertEquals(2, host.cuts.size(), "the pending log is cut");
		assertEquals(List.of(1, 1), List.of(host.collects, host.pushes));
		assertEquals(1, host.lying.size());
	}

	@Test
	void looksAtTwoHundredCellsPerStep() {
		HarvesterRule<Stack> combine = harvester(HarvesterKind.COMBINE);
		assertTrue(combine.work());
		assertEquals(200, host.looked.size());
		assertFalse(host.looked.contains(new Cell(-10, -2, -10)), "the start corner is never looked at");
		assertTrue(host.looked.contains(new Cell(-10, -2, -9)), "the walk starts along z");
	}

	@Test
	void walkStartsAgainWhenTheAreaEnds() {
		HarvesterRule<Stack> combine = harvester(HarvesterKind.COMBINE);
		int steps = Math.ceilDiv(TALL_CELLS, 200);
		for (int i = 0; i < steps; i++) {
			assertFalse(combine.save().cursor().finished());
			assertTrue(combine.work());
		}
		assertEquals(new AreaCursor.Saved(0, 0, 0, false), combine.save().cursor());
		assertEquals(TALL_CELLS - 1, host.looked.size(), "every cell but the start corner");
		assertTrue(host.looked.contains(new Cell(10, 10, 10)), "the last corner");
	}

	@Test
	void stopsAtTheFirstRipeCrop() {
		HarvesterRule<Stack> combine = harvester(HarvesterKind.COMBINE);
		host.blocks.put(new Cell(-10, -2, -7), "minecraft:wheat");
		host.blocks.put(new Cell(-10, -2, -5), "minecraft:wheat");
		assertTrue(combine.work());
		assertEquals(List.of(new Cell(-10, -2, -7)), host.cuts);
		assertEquals(3, host.looked.size());
		combine.work();
		assertEquals(List.of(new Cell(-10, -2, -7), new Cell(-10, -2, -5)), host.cuts);
	}

	@Test
	void loggerTakesTheTopLogNext() {
		HarvesterRule<Stack> logger = harvester(HarvesterKind.LOGGER);
		host.trunk(-10, -2, -9, 4);
		for (int i = 0; i < 4; i++) {
			assertTrue(logger.work());
		}
		assertEquals(List.of(-2, 1, -1, 0), host.cuts.stream().map(Cell::dy).toList());
		assertNull(logger.save().pending());
		assertEquals(new Stack(OAK, 4), host.slots[0]);
	}

	@Test
	void productsFillTheFirstFourSlotsInOrder() {
		host.slots[0] = new Stack("minecraft:wheat", LIMIT);
		host.slots[1] = new Stack("minecraft:wheat_seeds", 5);
		host.drops.put("minecraft:wheat", List.of(new Stack("minecraft:wheat", 1), new Stack("minecraft:wheat_seeds", 2)));
		host.blocks.put(new Cell(-10, -2, -9), "minecraft:wheat");
		harvester(HarvesterKind.COMBINE).work();
		assertEquals(new Stack("minecraft:wheat_seeds", 7), host.slots[1]);
		assertEquals(new Stack("minecraft:wheat", 1), host.slots[2]);
		assertNull(host.slots[3]);
	}

	@Test
	void productThatDoesNotFitIsLost() {
		host.slots[0] = new Stack("minecraft:melon_slice", 62);
		host.drops.put("minecraft:melon", List.of(new Stack("minecraft:melon_slice", 5)));
		host.blocks.put(new Cell(-10, -2, -9), "minecraft:melon");
		harvester(HarvesterKind.PUMPKIN_HARVESTER).work();
		assertEquals(1, host.cuts.size());
		assertEquals(new Stack("minecraft:melon_slice", 62), host.slots[0], "the slot with room does not take it whole");
		assertNull(host.slots[1], "and the next slot is not tried");
	}

	@Test
	void stackWithNoSlotLosesTheOnesAfterIt() {
		for (int slot = 0; slot < 3; slot++) {
			host.slots[slot] = new Stack("minecraft:stone", LIMIT);
		}
		host.slots[3] = new Stack("minecraft:wheat_seeds", 5);
		host.drops.put("minecraft:wheat", List.of(new Stack("minecraft:wheat", 1), new Stack("minecraft:wheat_seeds", 2)));
		host.blocks.put(new Cell(-10, -2, -9), "minecraft:wheat");
		harvester(HarvesterKind.COMBINE).work();
		assertEquals(new Stack("minecraft:wheat_seeds", 5), host.slots[3]);
		assertNull(host.slots[4], "what is cut never enters the last four");
	}

	@Test
	void windfallGoesToTheLastFourSlots() {
		host.slots[4] = new Stack(APPLE, 60);
		host.lying.addAll(List.of(new Stack(APPLE, 10), new Stack(SAPLING, 3), new Stack(APPLE, 4),
				new Stack("minecraft:birch_sapling", 1)));
		harvester(HarvesterKind.LOGGER).work();
		assertNull(host.slots[0]);
		assertEquals(new Stack(APPLE, 64), host.slots[4], "the stack of 4 fits here");
		assertEquals(new Stack(APPLE, 10), host.slots[5], "the stack of 10 only fits whole in the next");
		assertEquals(new Stack(SAPLING, 3), host.slots[6]);
		assertEquals(List.of(new Stack("minecraft:birch_sapling", 1)), host.lying);
	}

	@Test
	void windfallWithoutRoomStaysOnTheGround() {
		for (int slot = 4; slot < 8; slot++) {
			host.slots[slot] = new Stack(APPLE, 63);
		}
		host.lying.add(new Stack(APPLE, 2));
		harvester(HarvesterKind.LOGGER).work();
		assertEquals(List.of(new Stack(APPLE, 2)), host.lying);
		assertEquals(new Stack(APPLE, 63), host.slots[4]);
	}

	@Test
	void sidedPullSplitsWindfallAndProducts() {
		Set<Face> ends = Set.of(Face.UP, Face.DOWN);
		host.slots[0] = new Stack(OAK, 1);
		host.slots[4] = new Stack(SAPLING, 1);
		HarvesterRule<Stack> logger = harvester(HarvesterKind.LOGGER);
		HarvesterRule<Stack> combine = harvester(HarvesterKind.COMBINE);
		for (Face face : Face.values()) {
			assertEquals(!ends.contains(face), logger.canExtract(0, face), "log by " + face);
			assertEquals(ends.contains(face), logger.canExtract(4, face), "sapling by " + face);
			assertFalse(logger.canExtract(1, face), "empty slot by " + face);
			assertTrue(combine.canExtract(0, face) && combine.canExtract(4, face), "combine by " + face);
		}
	}

	@Test
	void nothingEnters() {
		for (HarvesterKind kind : HarvesterKind.values()) {
			for (int slot = 0; slot < HarvesterRule.SLOTS; slot++) {
				for (Face face : Face.values()) {
					assertFalse(harvester(kind).canInsert(slot, face), kind + " slot " + slot + " by " + face);
				}
			}
		}
	}

	@Test
	void loadGoesOnWhereItStopped() {
		HarvesterRule<Stack> before = harvester(HarvesterKind.LOGGER);
		before.work();
		host.trunk(0, -2, 0, 3);
		before.work();
		Cell top = new Cell(0, 0, 0);
		assertEquals(List.of(new Cell(0, -2, 0)), host.cuts);
		HarvesterRule.Saved saved = before.save();
		assertEquals(new HarvesterRule.Saved(new AreaCursor.Saved(10, 0, 10, false), top), saved);

		HarvesterRule<Stack> after = harvester(HarvesterKind.LOGGER);
		after.load(saved);
		assertEquals(saved, after.save());
		after.work();
		assertEquals(top, host.cuts.getLast(), "the trunk goes on");
		after.work();
		host.looked.clear();
		after.work();
		assertTrue(host.looked.contains(new Cell(0, -2, 1)), "and so does the walk");
		assertFalse(host.looked.contains(new Cell(-10, -2, -9)));
	}
}
