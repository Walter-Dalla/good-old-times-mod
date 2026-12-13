package com.goodoldtimes.buildcraft.builders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.builders.Blueprint.Kind;
import com.goodoldtimes.buildcraft.builders.BlueprintBuild.Mode;
import com.goodoldtimes.buildcraft.builders.BlueprintBuild.Slot;
import com.goodoldtimes.buildcraft.builders.BlueprintBuild.ItemCount;
import com.goodoldtimes.buildcraft.builders.BlueprintBuildTemplateTest.Slots;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The builder's lists in blueprint mode, its requirements and what it still needs. */
class BlueprintBuildTest {
	private static final int STONE = 1;
	private static final int PLANKS = 5;
	private static final int TORCH = 50;
	private static final int PICKAXE = 257;
	private static final int BUCKET = 325;
	private static final int WATER_BUCKET = 326;

	/** A blueprint cell: a block name and what the game would say about it. */
	private record Block(String name, boolean solid, boolean ignored, List<ItemCount> requirements) {
		static Block solid(String name, ItemCount... requirements) {
			return new Block(name, true, false, List.of(requirements));
		}

		static Block other(String name, ItemCount... requirements) {
			return new Block(name, false, false, List.of(requirements));
		}
	}

	private static final Block AIR = new Block("air", false, false, List.of());

	private static final BlueprintBuild.Cells<Block> CELLS = new BlueprintBuild.Cells<>() {
		@Override
		public boolean air(Block cell) {
			return cell.name().equals("air");
		}

		@Override
		public boolean solid(Block cell) {
			return cell.solid();
		}

		@Override
		public boolean ignored(Block cell) {
			return cell.ignored();
		}

		@Override
		public List<ItemCount> requirements(Block cell) {
			return cell.requirements();
		}
	};

	/** Every cell not in the map is air; air and water are soft; a cell is valid on its own name. */
	private static final class World implements BlueprintBuild.Site<Block> {
		final Map<String, String> blocks = new HashMap<>();
		boolean creative;

		World put(int x, int y, int z, String block) {
			blocks.put(x + "," + y + "," + z, block);
			return this;
		}

		String at(int x, int y, int z) {
			return blocks.getOrDefault(x + "," + y + "," + z, "air");
		}

		@Override
		public boolean soft(int x, int y, int z) {
			String block = at(x, y, z);
			return block.equals("air") || block.equals("water");
		}

		@Override
		public boolean valid(Block cell, int x, int y, int z) {
			return (cell == null ? "air" : cell.name()).equals(at(x, y, z));
		}

		@Override
		public boolean creative() {
			return creative;
		}

		void apply(Slot<Block> slot) {
			if (slot.mode() == Mode.CLEAR_IF_INVALID || slot.cell() == null) {
				blocks.remove(slot.x() + "," + slot.y() + "," + slot.z());
			} else {
				put(slot.x(), slot.y(), slot.z(), slot.cell().name());
			}
		}
	}

	private static String where(Slot<?> slot) {
		return slot.x() + "," + slot.y() + "," + slot.z();
	}

	private static List<String> where(List<? extends Slot<?>> slots) {
		return slots.stream().map(BlueprintBuildTest::where).toList();
	}

	/** A row of cells along x, one layer, anchored at its first cell. */
	private static Blueprint<Block> row(Block... cells) {
		Blueprint<Block> bpt = new Blueprint<>(Kind.BLUEPRINT, cells.length, 1, 1);
		for (int x = 0; x < cells.length; x++) {
			bpt.set(x, 0, 0, cells[x]);
		}
		return bpt;
	}

	/** Builds the row, handing out until the clear list is over (the world is empty, nothing to clear). */
	private static BlueprintBuild<Block> pastClearing(Blueprint<Block> bpt, World world, Slots inventory) {
		BlueprintBuild<Block> build = BlueprintBuild.blueprint(bpt, 0, 0, 0, CELLS);
		assertNull(build.next(world, inventory));
		assertTrue(build.clearList().isEmpty());
		return build;
	}

	@Test
	void theListsOfABlueprint() {
		// 1 x 2 x 2: stone and a torch below, nothing and an air cell above.
		Blueprint<Block> bpt = new Blueprint<>(Kind.BLUEPRINT, 1, 2, 2);
		bpt.set(0, 0, 0, Block.solid("stone"));
		bpt.set(0, 0, 1, Block.other("torch"));
		bpt.set(0, 1, 1, AIR);
		BlueprintBuild<Block> build = BlueprintBuild.blueprint(bpt, 5, 10, 5, CELLS);
		assertEquals(List.of("5,11,5", "5,11,6", "5,10,5", "5,10,6"), where(build.clearList()));
		assertEquals(List.of("5,10,5"), where(build.primaryList()));
		assertEquals(List.of("5,10,6", "5,11,5", "5,11,6"), where(build.secondaryList()));
		assertEquals(List.of("5,10,5", "5,10,6"), where(build.postProcessingList()));
		for (Slot<Block> slot : build.clearList()) {
			assertEquals(Mode.CLEAR_IF_INVALID, slot.mode());
		}
		for (Slot<Block> slot : build.secondaryList()) {
			assertEquals(Mode.BUILD, slot.mode());
		}
		assertFalse(build.done());
	}

	@Test
	void clearingHandsOutOnlyAWrongBlockThatIsNotSoft() {
		// Plan: stone, torch, air, air. World: stone (right), water, dirt, nothing.
		Blueprint<Block> bpt = row(Block.solid("stone"), Block.other("torch"), AIR, null);
		World world = new World().put(0, 0, 0, "stone").put(1, 0, 0, "water").put(2, 0, 0, "dirt");
		BlueprintBuild<Block> build = BlueprintBuild.blueprint(bpt, 0, 0, 0, CELLS);
		Slot<Block> slot = build.next(world, new Slots());
		assertEquals("2,0,0", where(slot));
		assertEquals(Mode.CLEAR_IF_INVALID, slot.mode());
		assertEquals(List.of("3,0,0"), where(build.clearList()));
	}

	@Test
	void anAirCellIsBuiltByEmptyingTheWorldCellAndNeedsNothing() {
		// The dirt is soft for nobody: the clear list hands it out first.
		Blueprint<Block> bpt = row(AIR);
		World world = new World().put(0, 0, 0, "dirt");
		BlueprintBuild<Block> build = BlueprintBuild.blueprint(bpt, 0, 0, 0, CELLS);
		assertEquals(Mode.CLEAR_IF_INVALID, build.next(world, new Slots()).mode());
		// Water is soft, so clearing passes it; the secondary list empties it as a build.
		world.put(0, 0, 0, "water");
		build = BlueprintBuild.blueprint(bpt, 0, 0, 0, CELLS);
		Slots inventory = new Slots();
		assertNull(build.next(world, inventory));
		Slot<Block> slot = build.next(world, inventory);
		assertEquals(Mode.BUILD, slot.mode());
		assertEquals("air", slot.cell().name());
		assertTrue(build.done());
	}

	@Test
	void aBuildPaysItsRequirementsFromTheInventory() {
		Blueprint<Block> bpt = row(Block.solid("stone", new ItemCount(STONE, 1)));
		World world = new World();
		Slots inventory = new Slots(null, new ItemCount(STONE, 2));
		BlueprintBuild<Block> build = pastClearing(bpt, world, inventory);
		Slot<Block> slot = build.next(world, inventory);
		assertEquals("0,0,0", where(slot));
		assertNull(slot.stackToUse());
		assertEquals(1, inventory.get(1).count());
		assertTrue(build.done());
	}

	@Test
	void aCellThatCannotBePaidGoesToTheBackOfItsList() {
		Blueprint<Block> bpt = row(Block.solid("stone", new ItemCount(STONE, 1)),
				Block.solid("planks", new ItemCount(PLANKS, 1)),
				Block.solid("cobblestone", new ItemCount(4, 1)));
		World world = new World();
		Slots inventory = new Slots(null, new ItemCount(PLANKS, 1));
		BlueprintBuild<Block> build = pastClearing(bpt, world, inventory);
		Slot<Block> slot = build.next(world, inventory);
		assertEquals("planks", slot.cell().name());
		assertEquals(List.of("2,0,0", "0,0,0"), where(build.primaryList()));
		assertNull(inventory.get(1));
		// Nothing payable: the whole list is looked at and keeps its order.
		assertNull(build.next(world, inventory));
		assertEquals(List.of("2,0,0", "0,0,0"), where(build.primaryList()));
	}

	@Test
	void theSecondaryListWaitsForThePrimaryOne() {
		Blueprint<Block> bpt = row(Block.other("torch", new ItemCount(TORCH, 1)), Block.solid("stone", new ItemCount(STONE, 1)));
		World world = new World();
		Slots inventory = new Slots(null, new ItemCount(TORCH, 1), null);
		BlueprintBuild<Block> build = pastClearing(bpt, world, inventory);
		assertNull(build.next(world, inventory));
		assertEquals(1, inventory.get(1).count(), "the torch is not built while the stone waits");
		inventory.set(2, new ItemCount(STONE, 1));
		assertEquals("stone", build.next(world, inventory).cell().name());
		assertEquals("torch", build.next(world, inventory).cell().name());
	}

	@Test
	void aCreativeWorldPaysNothing() {
		Blueprint<Block> bpt = row(Block.solid("stone", new ItemCount(STONE, 1)));
		World world = new World();
		world.creative = true;
		Slots inventory = new Slots(null, new ItemCount(STONE, 1));
		BlueprintBuild<Block> build = pastClearing(bpt, world, inventory);
		assertEquals("stone", build.next(world, inventory).cell().name());
		assertEquals(1, inventory.get(1).count());
	}

	@Test
	void validAndIgnoredCellsAreDropped() {
		Block snow = new Block("snow_layer", false, true, List.of(new ItemCount(80, 1)));
		Blueprint<Block> bpt = row(Block.solid("stone", new ItemCount(STONE, 1)), snow);
		World world = new World().put(0, 0, 0, "stone");
		Slots inventory = new Slots();
		BlueprintBuild<Block> build = BlueprintBuild.blueprint(bpt, 0, 0, 0, CELLS);
		// An ignored cell still counts in the needed list while it waits, as in the original.
		assertEquals(List.of("1x80", "1x1"), build.neededItems().stream().map(ItemCount::toString).toList());
		assertNull(build.next(world, inventory));
		assertNull(build.next(world, inventory));
		assertFalse(build.done());
		assertNull(build.next(world, inventory));
		assertTrue(build.done());
		assertTrue(build.neededItems().isEmpty());
	}

	@Test
	void requirementsAreCheckedTogether() {
		// Two requirements of one stone each against one stone: not enough.
		Blueprint<Block> bpt = row(Block.solid("double", new ItemCount(STONE, 1), new ItemCount(STONE, 1)));
		World world = new World();
		Slots inventory = new Slots(null, new ItemCount(STONE, 1), null);
		BlueprintBuild<Block> build = pastClearing(bpt, world, inventory);
		assertNull(build.next(world, inventory));
		assertEquals(1, inventory.get(1).count());
		inventory.set(2, new ItemCount(STONE, 1));
		assertEquals("double", build.next(world, inventory).cell().name());
		assertNull(inventory.get(1));
		assertNull(inventory.get(2));
	}

	@Test
	void paymentLooksAtEverySlotAsTheOriginalDid() {
		// The check counts only building slots; the payment takes from the first slot that matches.
		Blueprint<Block> bpt = row(Block.solid("stone", new ItemCount(STONE, 1)));
		World world = new World();
		Slots inventory = new Slots(new ItemCount(STONE, 5), new ItemCount(STONE, 1));
		BlueprintBuild<Block> build = pastClearing(bpt, world, inventory);
		build.next(world, inventory);
		assertEquals(4, inventory.get(0).count());
		assertEquals(1, inventory.get(1).count());
	}

	@Test
	void aDamageableItemPaysWithDurability() {
		ItemCount pickaxe = new ItemCount(PICKAXE, 1, 10, 100, null);
		ItemCount required = new ItemCount(PICKAXE, 1, 30, 100, null);
		BlueprintBuild.useItem(required, pickaxe);
		assertEquals(40, pickaxe.damage());
		assertEquals(1, pickaxe.count());
		assertEquals(0, required.count());

		ItemCount tooMuch = new ItemCount(PICKAXE, 1, 61, 100, null);
		BlueprintBuild.useItem(tooMuch, pickaxe);
		assertEquals(40, pickaxe.damage());
		assertEquals(1, tooMuch.count());

		ItemCount last = new ItemCount(PICKAXE, 1, 60, 100, null);
		BlueprintBuild.useItem(last, pickaxe);
		assertEquals(0, last.count());
		assertEquals(0, pickaxe.count(), "used up at its maximum damage");
	}

	@Test
	void aPlainItemPaysWithItems() {
		ItemCount stack = new ItemCount(STONE, 3);
		ItemCount required = new ItemCount(STONE, 5);
		BlueprintBuild.useItem(required, stack);
		assertEquals(2, required.count());
		assertEquals(0, stack.count());
		ItemCount more = new ItemCount(STONE, 4);
		BlueprintBuild.useItem(required, more);
		assertEquals(0, required.count());
		assertEquals(2, more.count());
	}

	@Test
	void anEmptiedItemLeavesItsContainer() {
		ItemCount bucket = new ItemCount(BUCKET, 1);
		ItemCount water = new ItemCount(WATER_BUCKET, 1, 0, 0, bucket);
		BlueprintBuild.useItem(new ItemCount(WATER_BUCKET, 1), water);
		assertEquals(BUCKET, water.item());
		assertEquals(1, water.count());
		assertNull(water.container());

		Blueprint<Block> bpt = row(Block.solid("water", new ItemCount(WATER_BUCKET, 1)));
		World world = new World();
		Slots inventory = new Slots(null, new ItemCount(WATER_BUCKET, 1, 0, 0, bucket));
		BlueprintBuild<Block> build = pastClearing(bpt, world, inventory);
		build.next(world, inventory);
		assertEquals(BUCKET, inventory.get(1).item());
		assertEquals(1, inventory.get(1).count());
	}

	@Test
	void aStackMatchesOnItemAndDamageUnlessDamageable() {
		assertTrue(BlueprintBuild.matches(new ItemCount(STONE, 1), new ItemCount(STONE, 3)));
		assertFalse(BlueprintBuild.matches(new ItemCount(STONE, 1), new ItemCount(PLANKS, 3)));
		assertFalse(BlueprintBuild.matches(new ItemCount(STONE, 1), new ItemCount(STONE, 0)));
		assertFalse(BlueprintBuild.matches(new ItemCount(STONE, 1, 2, 0, null), new ItemCount(STONE, 3)));
		assertTrue(BlueprintBuild.matches(new ItemCount(PICKAXE, 1, 2, 100, null), new ItemCount(PICKAXE, 1, 50, 100, null)));
	}

	@Test
	void defaultRequirementsAreTheStoredOnesOrTheBlockItself() {
		ItemCount own = new ItemCount(STONE, 1);
		assertEquals(List.of(own), BlueprintBuild.defaultRequirements(List.of(), own));
		List<ItemCount> stored = List.of(new ItemCount(4, 1));
		assertSame(stored, BlueprintBuild.defaultRequirements(stored, own));
	}

	@Test
	void neededItemsAreSummedAndOrdered() {
		Blueprint<Block> bpt = row(Block.solid("stone", new ItemCount(STONE, 1)),
				Block.solid("stone", new ItemCount(STONE, 1)),
				Block.other("torch", new ItemCount(TORCH, 1)),
				Block.other("rail", new ItemCount(PICKAXE, 1, 5, 100, null)),
				Block.other("rail", new ItemCount(PICKAXE, 1, 7, 100, null)),
				Block.solid("glass"),
				AIR);
		BlueprintBuild<Block> build = BlueprintBuild.blueprint(bpt, 0, 0, 0, CELLS);
		// Most first, then the higher item number; a damageable item once, undamaged.
		assertEquals(List.of("2x1", "1x257", "1x50"), build.neededItems().stream().map(ItemCount::toString).toList());
		World world = new World();
		Slots inventory = new Slots(null, new ItemCount(STONE, 1));
		build.next(world, inventory);
		build.next(world, inventory);
		assertEquals(List.of("1x257", "1x50", "1x1"), build.neededItems().stream().map(ItemCount::toString).toList());
	}

	@Test
	void aWholeBuildEndsWithTheWorldAsPlanned() {
		Blueprint<Block> bpt = new Blueprint<>(Kind.BLUEPRINT, 2, 2, 1);
		bpt.set(0, 0, 0, Block.solid("stone", new ItemCount(STONE, 1)));
		bpt.set(1, 0, 0, Block.other("torch", new ItemCount(TORCH, 1)));
		bpt.set(0, 1, 0, Block.solid("stone", new ItemCount(STONE, 1)));
		bpt.set(1, 1, 0, AIR);
		World world = new World().put(1, 1, 0, "dirt").put(0, 0, 0, "water");
		Slots inventory = new Slots(null, new ItemCount(STONE, 64), new ItemCount(TORCH, 64));
		BlueprintBuild<Block> build = BlueprintBuild.blueprint(bpt, 0, 0, 0, CELLS);
		int calls = 0;
		while (!build.done() && calls < 50) {
			Slot<Block> slot = build.next(world, inventory);
			if (slot != null) {
				world.apply(slot);
			}
			calls++;
		}
		assertTrue(build.done());
		assertEquals("stone", world.at(0, 0, 0));
		assertEquals("torch", world.at(1, 0, 0));
		assertEquals("stone", world.at(0, 1, 0));
		assertEquals("air", world.at(1, 1, 0));
		assertEquals(62, inventory.get(1).count());
		assertEquals(63, inventory.get(2).count());
	}
}
