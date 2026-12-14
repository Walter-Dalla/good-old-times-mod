package com.goodoldtimes.buildcraft.builders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.builders.FillerPattern.Bounds;
import com.goodoldtimes.buildcraft.builders.FillerRecipes.Ingredient;
import com.goodoldtimes.buildcraft.builders.FillerRule.Mode;
import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The pattern grid and the work of the filler. The stored MJ and placed cells after a tick were
 * stepped in jshell from the reference statements (a column 1 x 10 x 1 at the origin, fill pattern).
 */
class FillerRuleTest {
	private static final Bounds COLUMN = new Bounds(0, 0, 0, 0, 9, 0);

	/** A store holding exactly what the test gives it. */
	private static final class FakeStore implements FillerRule.Store {
		float stored;

		FakeStore(float stored) {
			this.stored = stored;
		}

		@Override
		public float stored() {
			return stored;
		}

		@Override
		public float use(float min, float max) {
			float taken = 0;
			if (stored >= min) {
				taken = Math.min(stored, max);
				stored -= taken;
			}
			return taken;
		}
	}

	private static final class FakeMaterials implements FillerRule.Materials {
		final Set<Integer> full = new HashSet<>();
		final List<Integer> held = new ArrayList<>();

		@Override
		public boolean hasItems(int slot) {
			return full.contains(slot);
		}

		@Override
		public void hold(int slot) {
			held.add(slot);
		}
	}

	private static FakeMaterials stocked() {
		FakeMaterials materials = new FakeMaterials();
		materials.full.add(FillerRule.FIRST_MATERIAL_SLOT);
		return materials;
	}

	private static FillerRule working(Mode mode) {
		FillerRule rule = new FillerRule();
		rule.setMode(mode);
		rule.recompute(FillerPattern.FILL);
		return rule;
	}

	private static List<Ingredient> grid(String rows) {
		List<Ingredient> grid = new ArrayList<>();
		for (char c : rows.toCharArray()) {
			grid.add(switch (c) {
				case 'b' -> Ingredient.BRICKS;
				case 'g' -> Ingredient.GLASS;
				case 'x' -> Ingredient.OTHER;
				default -> Ingredient.EMPTY;
			});
		}
		return grid;
	}

	@Test
	void theSixGridsSelectTheirPatterns() {
		assertEquals(Optional.of(FillerPattern.FILL), FillerRecipes.match(grid("bbbbbbbbb")));
		assertEquals(Optional.of(FillerPattern.FLATTEN), FillerRecipes.match(grid("   gggbbb")));
		assertEquals(Optional.of(FillerPattern.REMOVE), FillerRecipes.match(grid("ggggggggg")));
		assertEquals(Optional.of(FillerPattern.WALLS), FillerRecipes.match(grid("bbbb bbbb")));
		assertEquals(Optional.of(FillerPattern.PYRAMID), FillerRecipes.match(grid("    b bbb")));
		assertEquals(Optional.of(FillerPattern.STAIRS), FillerRecipes.match(grid("  b bbbbb")));
	}

	@Test
	void aMirroredGridMatchesButAShiftedOneDoesNot() {
		assertEquals(Optional.of(FillerPattern.STAIRS), FillerRecipes.match(grid("b  bb bbb")));
		assertEquals(Optional.empty(), FillerRecipes.match(grid(" b bbb   ")), "pyramid one row up");
		assertEquals(Optional.empty(), FillerRecipes.match(grid("   bbb   ")));
	}

	@Test
	void anyOtherItemOrAnEmptyGridSelectsNothing() {
		assertEquals(Optional.empty(), FillerRecipes.match(grid("bbbbxbbbb")));
		assertEquals(Optional.empty(), FillerRecipes.match(grid("         ")));
	}

	@Test
	void aNewFillerIsDoneAndAsksForNothing() {
		FillerRule rule = new FillerRule();
		assertTrue(rule.done());
		assertEquals(Mode.UNKNOWN, rule.mode());
		assertFalse(rule.isActive());
		assertEquals(0, rule.powerRequest());
		assertEquals(0, rule.patternId());
	}

	@Test
	void aTickWithAFullStorePlacesThreeBlocksAndKeeps25() {
		FillerRule rule = working(Mode.UNKNOWN);
		FakeStore store = new FakeStore(100);
		FillerPatternTest.FakeWorld world = new FillerPatternTest.FakeWorld();
		rule.tick(store, COLUMN, world, stocked());
		assertEquals(25f, store.stored);
		assertEquals(List.of("P0,0,0", "P0,1,0", "P0,2,0"), world.log);
		assertTrue(rule.isActive());
		assertEquals(FillerRule.MAX_RECEIVED, rule.powerRequest());
	}

	@Test
	void sixtyStoredGiveTwoBlocksAndLeaveTen() {
		FillerRule rule = working(Mode.ON);
		FakeStore store = new FakeStore(60);
		FillerPatternTest.FakeWorld world = new FillerPatternTest.FakeWorld();
		rule.tick(store, COLUMN, world, stocked());
		assertEquals(10f, store.stored);
		assertEquals(List.of("P0,0,0", "P0,1,0"), world.log);
	}

	@Test
	void theTickNeedsMoreThan25Stored() {
		FillerRule rule = working(Mode.UNKNOWN);
		FakeStore store = new FakeStore(25);
		FillerPatternTest.FakeWorld world = new FillerPatternTest.FakeWorld();
		rule.tick(store, COLUMN, world, stocked());
		assertEquals(25f, store.stored);
		assertEquals(List.of(), world.log);
	}

	@Test
	void offDoesNothingAndAsksForNothing() {
		FillerRule rule = working(Mode.OFF);
		FakeStore store = new FakeStore(100);
		FillerPatternTest.FakeWorld world = new FillerPatternTest.FakeWorld();
		rule.tick(store, COLUMN, world, stocked());
		rule.work(store, COLUMN, world, stocked());
		assertEquals(100f, store.stored);
		assertEquals(List.of(), world.log);
		assertFalse(rule.isActive());
		assertEquals(0, rule.powerRequest());
	}

	@Test
	void workTakesTheMjEvenWhenDone() {
		FillerRule rule = new FillerRule();
		FakeStore store = new FakeStore(40);
		rule.work(store, COLUMN, new FillerPatternTest.FakeWorld(), stocked());
		assertEquals(15f, store.stored);
		assertTrue(rule.done());
	}

	@Test
	void withoutABoxTheTickBurnsTheStoreDownTo25() {
		FillerRule rule = working(Mode.ON);
		FakeStore store = new FakeStore(100);
		FillerPatternTest.FakeWorld world = new FillerPatternTest.FakeWorld();
		rule.tick(store, null, world, stocked());
		assertEquals(25f, store.stored);
		assertEquals(List.of(), world.log);
		assertFalse(rule.done());
	}

	@Test
	void loopStartsADoneFillerOverAndBurnsWhatIsLeft() {
		FillerRule rule = working(Mode.LOOP);
		FakeStore store = new FakeStore(100);
		FillerPatternTest.FakeWorld world = new FillerPatternTest.FakeWorld();
		for (int y = 0; y < 10; y++) {
			world.set(0, y, 0, FillerPatternTest.Block.STONE);
		}
		rule.tick(store, COLUMN, world, stocked());
		assertTrue(rule.done());
		assertEquals(25f, store.stored);
		assertEquals(List.of(), world.log);
		store.stored = 100;
		world.breakBlock(0, 4, 0);
		rule.tick(store, COLUMN, world, stocked());
		assertEquals(List.of("B0,4,0", "P0,4,0"), world.log, "a hole left behind is filled again");
	}

	@Test
	void aDoneFillerOutsideLoopDoesNotTick() {
		FillerRule rule = working(Mode.ON);
		FakeStore store = new FakeStore(100);
		FillerPatternTest.FakeWorld world = new FillerPatternTest.FakeWorld();
		rule.load(true, Mode.ON);
		rule.tick(store, COLUMN, world, stocked());
		assertEquals(100f, store.stored);
	}

	@Test
	void theFirstMaterialSlotWithItemsIsHeldAndNoneMeansNothingPlaced() {
		FillerRule rule = working(Mode.ON);
		FakeMaterials materials = new FakeMaterials();
		materials.full.add(8);
		materials.full.add(12);
		materials.full.add(30);
		FillerPatternTest.FakeWorld world = new FillerPatternTest.FakeWorld();
		rule.work(new FakeStore(25), COLUMN, world, materials);
		assertEquals(List.of(12), materials.held);
		FakeMaterials empty = new FakeMaterials();
		empty.full.add(8);
		rule.work(new FakeStore(25), COLUMN, world, empty);
		assertEquals(List.of(-1), empty.held);
		assertEquals(List.of("P0,0,0"), world.log);
		assertFalse(rule.done());
	}

	@Test
	void anotherPatternStartsWorkAndLosingItStopsExceptInLoop() {
		FillerRule rule = new FillerRule();
		rule.recompute(FillerPattern.WALLS);
		assertFalse(rule.done());
		assertEquals(4, rule.patternId());
		rule.recompute(null);
		assertTrue(rule.done());
		assertNull(rule.pattern());
		rule.setMode(Mode.LOOP);
		rule.recompute(FillerPattern.FILL);
		rule.recompute(null);
		assertFalse(rule.done());
	}

	@Test
	void aFillerSavedDoneStaysDoneWhenItFindsItsPatternAgain() {
		FillerRule rule = new FillerRule();
		rule.load(true, Mode.ON);
		rule.recompute(FillerPattern.FILL);
		assertTrue(rule.done());
		rule.recompute(FillerPattern.REMOVE);
		assertFalse(rule.done(), "only the first recompute after the load is forced");

		FillerRule looping = new FillerRule();
		looping.load(true, Mode.LOOP);
		looping.recompute(FillerPattern.FILL);
		assertFalse(looping.done());

		FillerRule unfinished = new FillerRule();
		unfinished.load(false, Mode.UNKNOWN);
		unfinished.recompute(FillerPattern.FILL);
		assertFalse(unfinished.done());
	}

	@Test
	void theStoreHasTheFillerValuesAndLoses25Every40Ticks() {
		MjBuffer buffer = FillerRule.newBuffer();
		assertEquals(25, buffer.minReceived());
		assertEquals(100, buffer.maxReceived());
		assertEquals(25, buffer.minActivation());
		assertEquals(100, buffer.capacity());
		assertEquals(25, buffer.loss());
		assertEquals(40, buffer.lossPeriod());
		buffer.receive(250, MjSide.UP);
		assertEquals(100f, buffer.stored());
		FillerRule.Store store = FillerRule.store(buffer);
		assertEquals(25f, store.use(25, 25));
		assertEquals(75f, store.stored());
	}

	@Test
	void theModeOrderIsTheSavedOrder() {
		assertEquals(List.of(Mode.UNKNOWN, Mode.ON, Mode.OFF, Mode.LOOP), List.of(Mode.values()));
	}
}
