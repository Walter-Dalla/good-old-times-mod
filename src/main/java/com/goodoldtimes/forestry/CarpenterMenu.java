package com.goodoldtimes.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.forestry.factory.CarpenterRule;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.NonInteractiveResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The screen slots of the carpenter, at the original's places: the grid, the box and, taking nothing
 * by hand, the product; after the player's slots, the display of what the grid makes, which takes
 * and gives nothing. The button {@link #ARM_BUTTON} is a click on that display. Its one tank holds
 * the liquid of the crafts; its own values are the work steps left of the craft and those it
 * started with.
 */
public final class CarpenterMenu extends FactoryMenu {
	/** The button that lets the next craft use the last items of the grid. */
	public static final int ARM_BUTTON = 0;

	private static final int CRAFT_TIME = 0;
	private static final int TOTAL_TIME = 1;
	private static final int SLOT_SIZE = 18;
	private static final int GRID_SIDE = 3;
	private static final int GRID_X = 39;
	private static final int GRID_Y = 17;
	private static final int DISPLAY_X = 105;
	private static final int DISPLAY_Y = 35;
	private static final Layout LAYOUT = layout();

	/** Null on the client. */
	private final @Nullable CarpenterBlockEntity carpenter;
	private final Slot display;

	private CarpenterMenu(int containerId, Inventory inventory, CarpenterBlockEntity carpenter) {
		super(ForestryWorkshop.CARPENTER_MENU, containerId, inventory, LAYOUT, carpenter, carpenter.rule()::craftTime,
				carpenter.rule()::totalTime);
		this.carpenter = carpenter;
		this.display = addDisplay();
		updateDisplay();
	}

	private CarpenterMenu(int containerId, Inventory inventory) {
		super(ForestryWorkshop.CARPENTER_MENU, containerId, inventory, LAYOUT);
		this.carpenter = null;
		this.display = addDisplay();
	}

	private static Layout layout() {
		Layout layout = new Layout(1, 2);
		for (int slot = 0; slot < CarpenterRule.GRID_SLOTS; slot++) {
			layout.input(GRID_X + slot % GRID_SIDE * SLOT_SIZE, GRID_Y + slot / GRID_SIDE * SLOT_SIZE);
		}
		return layout.input(143, 17).output(143, 53);
	}

	private Slot addDisplay() {
		return addSlot(new NonInteractiveResultSlot(new SimpleContainer(1), 0, DISPLAY_X, DISPLAY_Y));
	}

	private void updateDisplay() {
		if (carpenter != null) {
			display.set(carpenter.displayedProduct());
		}
	}

	/** Server side: the menu over a placed carpenter. */
	public static CarpenterMenu server(int containerId, Inventory inventory, CarpenterBlockEntity carpenter) {
		return new CarpenterMenu(containerId, inventory, carpenter);
	}

	/** Client side: built by the menu type. */
	public static CarpenterMenu client(int containerId, Inventory inventory) {
		return new CarpenterMenu(containerId, inventory);
	}

	/** The slot that shows what the grid makes, with its count; empty without a recipe. */
	public Slot display() {
		return display;
	}

	/** Units in the tank, out of {@link CarpenterRule#TANK_CAPACITY}; its fluid is {@code tankFluid(0)}. */
	public int liquid() {
		return tankAmount(0);
	}

	/** Work steps left of the craft. */
	public int craftTime() {
		return ownValue(CRAFT_TIME);
	}

	/** Work steps of the craft when it started. */
	public int totalTime() {
		return ownValue(TOTAL_TIME);
	}

	@Override
	public void broadcastChanges() {
		updateDisplay();
		super.broadcastChanges();
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (id != ARM_BUTTON) {
			return false;
		}
		if (carpenter != null) {
			carpenter.rule().armOneCraft();
		}
		return true;
	}

	/**
	 * As in the original: stacks of the same item are topped up first, the box's before the grid's,
	 * and what is left goes to the box slot or, when that is taken, to the first empty grid slot.
	 */
	@Override
	protected boolean moveToMachine(ItemStack stack) {
		boolean moved = topUp(stack, CarpenterRule.BOX_SLOT);
		for (int slot = 0; slot < CarpenterRule.GRID_SLOTS; slot++) {
			moved |= topUp(stack, slot);
		}
		if (!stack.isEmpty()) {
			moved |= moveItemStackTo(stack, CarpenterRule.BOX_SLOT, CarpenterRule.BOX_SLOT + 1, false);
		}
		if (!stack.isEmpty()) {
			moved |= moveItemStackTo(stack, 0, CarpenterRule.GRID_SLOTS, false);
		}
		return moved;
	}

	private boolean topUp(ItemStack stack, int slot) {
		return !stack.isEmpty() && getSlot(slot).hasItem() && moveItemStackTo(stack, slot, slot + 1, false);
	}

	/** Never reaches the display, the last slot: the game merges into a slot without asking whether it takes items. */
	@Override
	protected boolean moveItemStackTo(ItemStack stack, int from, int to, boolean backwards) {
		return super.moveItemStackTo(stack, from, Math.min(to, display.index), backwards);
	}
}
