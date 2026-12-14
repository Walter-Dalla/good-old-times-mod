package com.goodoldtimes.buildcraft.builders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.builders.Blueprint.Kind;
import com.goodoldtimes.buildcraft.builders.BlueprintBuild.Mode;
import com.goodoldtimes.buildcraft.builders.BlueprintBuild.Slot;
import com.goodoldtimes.buildcraft.builders.BlueprintBuild.ItemCount;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The builder's lists in template mode, against a map of blocks and a list of slots. */
class BlueprintBuildTemplateTest {
	/** A small world: every cell not in the map is air; air and water are soft. */
	static final class World implements BlueprintBuild.Site<Boolean> {
		final Map<String, String> blocks = new HashMap<>();

		String at(int x, int y, int z) {
			return blocks.getOrDefault(x + "," + y + "," + z, "air");
		}

		World put(int x, int y, int z, String block) {
			blocks.put(x + "," + y + "," + z, block);
			return this;
		}

		@Override
		public boolean soft(int x, int y, int z) {
			String block = at(x, y, z);
			return block.equals("air") || block.equals("water");
		}

		@Override
		public boolean valid(Boolean cell, int x, int y, int z) {
			return (cell != null && cell) == !at(x, y, z).equals("air");
		}

		@Override
		public boolean creative() {
			return false;
		}
	}

	/** The builder's slots: slot 0 holds the template and gives no material. */
	static final class Slots implements BlueprintBuild.Inventory {
		final ItemCount[] stacks;

		Slots(ItemCount... stacks) {
			this.stacks = stacks;
		}

		@Override
		public int size() {
			return stacks.length;
		}

		@Override
		public boolean isBuildingMaterial(int slot) {
			return slot != 0;
		}

		@Override
		public ItemCount get(int slot) {
			return stacks[slot];
		}

		@Override
		public void set(int slot, ItemCount stack) {
			stacks[slot] = stack;
		}

		@Override
		public ItemCount remove(int slot, int count) {
			ItemCount stack = stacks[slot];
			if (stack == null) {
				return null;
			}
			int taken = Math.min(count, stack.count());
			ItemCount result = stack.copy();
			result.setCount(taken);
			stack.setCount(stack.count() - taken);
			if (stack.count() == 0) {
				stacks[slot] = null;
			}
			return result;
		}
	}

	private static final int STONE = 1;
	private static final int TEMPLATE_ITEM = 500;

	private static String where(Slot<?> slot) {
		return slot.x() + "," + slot.y() + "," + slot.z();
	}

	private static List<String> where(List<? extends Slot<?>> slots) {
		return slots.stream().map(BlueprintBuildTemplateTest::where).toList();
	}

	/** 2 x 2 x 2: "block" on the diagonal of each layer, the rest "no block" or nothing. */
	private static Blueprint<Boolean> diagonal() {
		Blueprint<Boolean> template = new Blueprint<>(Kind.TEMPLATE, 2, 2, 2);
		for (int y = 0; y < 2; y++) {
			template.set(0, y, 0, true);
			template.set(1, y, 1, true);
			template.set(0, y, 1, false);
		}
		return template;
	}

	@Test
	void clearListGoesFromTheTopLayerDownAndBuildListFromTheBottomUp() {
		Blueprint<Boolean> template = diagonal();
		template.setAnchor(1, 0, 0);
		BlueprintBuild<Boolean> build = BlueprintBuild.template(template, 10, 64, 10);
		// Box from (9, 64, 10); in a layer x, then z. A null cell is "no block" too.
		assertEquals(List.of("9,65,11", "10,65,10", "9,64,11", "10,64,10"), where(build.clearList()));
		assertEquals(List.of("9,64,10", "10,64,11", "9,65,10", "10,65,11"), where(build.primaryList()));
		assertTrue(build.secondaryList().isEmpty());
		for (Slot<Boolean> slot : build.clearList()) {
			assertEquals(Mode.CLEAR_IF_INVALID, slot.mode());
			assertNull(slot.cell());
		}
		for (Slot<Boolean> slot : build.primaryList()) {
			assertEquals(Mode.BUILD, slot.mode());
			assertEquals(Boolean.TRUE, slot.cell());
			assertNull(slot.stackToUse());
		}
	}

	@Test
	void aSoftCellToClearIsPassedOverAndASolidOneIsHandedOut() {
		World world = new World().put(0, 1, 1, "water").put(1, 1, 0, "stone");
		BlueprintBuild<Boolean> build = BlueprintBuild.template(diagonal(), 0, 0, 0);
		Slots inventory = new Slots();
		Slot<Boolean> slot = build.next(world, inventory);
		// (0, 1, 1) holds water: soft as the slot, dropped; (1, 1, 0) holds stone: cleared.
		assertEquals("1,1,0", where(slot));
		assertEquals(Mode.CLEAR_IF_INVALID, slot.mode());
		assertNull(slot.stackToUse());
		assertEquals(List.of("0,0,1", "1,0,0"), where(build.clearList()));
		assertFalse(build.done());
	}

	@Test
	void aCellToBuildTakesOneItemFromTheFirstBuildingSlotThatHasOne() {
		World world = new World();
		BlueprintBuild<Boolean> build = BlueprintBuild.template(diagonal(), 0, 0, 0);
		ItemCount template = new ItemCount(TEMPLATE_ITEM, 1);
		Slots inventory = new Slots(template, null, new ItemCount(STONE, 3), new ItemCount(4, 5));
		// The clear list is all air: walked through in this one call, then nothing is handed out.
		assertNull(build.next(world, inventory));
		assertTrue(build.clearList().isEmpty());
		Slot<Boolean> slot = build.next(world, inventory);
		assertEquals("0,0,0", where(slot));
		assertEquals(Mode.BUILD, slot.mode());
		assertEquals(STONE, slot.stackToUse().item());
		assertEquals(1, slot.stackToUse().count());
		assertEquals(2, inventory.get(2).count());
		assertEquals(5, inventory.get(3).count());
		assertEquals(1, inventory.get(0).count());
		assertEquals(3, build.primaryList().size());
	}

	@Test
	void aCellAlreadySolidIsPassedOver() {
		World world = new World().put(0, 0, 0, "dirt");
		BlueprintBuild<Boolean> build = BlueprintBuild.template(diagonal(), 0, 0, 0);
		Slots inventory = new Slots(null, new ItemCount(STONE, 64));
		build.next(world, inventory);
		Slot<Boolean> slot = build.next(world, inventory);
		assertEquals("1,0,1", where(slot));
	}

	@Test
	void withNoItemTheCellStaysAtTheHead() {
		World world = new World();
		BlueprintBuild<Boolean> build = BlueprintBuild.template(diagonal(), 0, 0, 0);
		Slots inventory = new Slots(new ItemCount(TEMPLATE_ITEM, 1), null, null);
		build.next(world, inventory);
		assertNull(build.next(world, inventory));
		assertNull(build.next(world, inventory));
		assertEquals(List.of("0,0,0", "1,0,1", "0,1,0", "1,1,1"), where(build.primaryList()));
		assertEquals(1, inventory.get(0).count(), "the template slot gives no material");
		inventory.set(2, new ItemCount(STONE, 1));
		assertEquals("0,0,0", where(build.next(world, inventory)));
		assertNull(inventory.get(2));
	}

	@Test
	void doneOnceBothListsAreEmpty() {
		World world = new World();
		Blueprint<Boolean> template = new Blueprint<>(Kind.TEMPLATE, 1, 1, 2);
		template.set(0, 0, 0, true);
		BlueprintBuild<Boolean> build = BlueprintBuild.template(template, 0, 0, 0);
		assertFalse(build.done());
		Slots inventory = new Slots(null, new ItemCount(STONE, 1));
		assertNull(build.next(world, inventory));
		assertFalse(build.done());
		assertEquals("0,0,0", where(build.next(world, inventory)));
		assertTrue(build.done());
		assertNull(build.next(world, inventory));
		assertTrue(build.done());
	}
}
