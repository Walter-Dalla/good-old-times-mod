package com.goodoldtimes.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.forestry.factory.MoistenerRule;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

/**
 * The screen slots of the moistener, at the original's places: the stash; the reservoir; the
 * working slot, only to look at; the product, which also takes the water containers the machine
 * empties; and the resource. Its one tank holds the water; its own values are the time left of the item in the working slot and the
 * time it started with, then the same two of the product.
 */
public final class MoistenerMenu extends FactoryMenu {
	private static final int BURN_TIME = 0;
	private static final int TOTAL_TIME = 1;
	private static final int PRODUCTION_TIME = 2;
	private static final int TIME_PER_ITEM = 3;
	private static final int SLOT_SIZE = 18;
	private static final int COLUMNS = 3;
	private static final int STASH_X = 39;
	private static final int STASH_Y = 16;
	private static final int RESERVOIR_Y = 58;
	private static final Layout LAYOUT = layout();

	/** Null on the client. */
	private final @Nullable MoistenerBlockEntity moistener;

	private MoistenerMenu(int containerId, Inventory inventory, MoistenerBlockEntity moistener) {
		super(ForestryWorkshop.MOISTENER_MENU, containerId, inventory, LAYOUT, moistener, moistener.rule()::burnTime,
				moistener.rule()::totalTime, moistener.rule()::productionTime, moistener.rule()::timePerItem);
		this.moistener = moistener;
	}

	private MoistenerMenu(int containerId, Inventory inventory) {
		super(ForestryWorkshop.MOISTENER_MENU, containerId, inventory, LAYOUT);
		this.moistener = null;
	}

	private static Layout layout() {
		Layout layout = new Layout(1, 4);
		for (int slot = 0; slot < MoistenerRule.RESERVOIR_SLOT; slot++) {
			layout.input(STASH_X + slot % COLUMNS * SLOT_SIZE, STASH_Y + slot / COLUMNS * SLOT_SIZE);
		}
		for (int column = 0; column < COLUMNS; column++) {
			layout.input(STASH_X + column * SLOT_SIZE, RESERVOIR_Y);
		}
		return layout.locked(105, 37).input(143, 55).input(143, 19);
	}

	/** Server side: the menu over a placed moistener. */
	public static MoistenerMenu server(int containerId, Inventory inventory, MoistenerBlockEntity moistener) {
		return new MoistenerMenu(containerId, inventory, moistener);
	}

	/** Client side: built by the menu type. */
	public static MoistenerMenu client(int containerId, Inventory inventory) {
		return new MoistenerMenu(containerId, inventory);
	}

	/** Units in the tank, out of {@link MoistenerRule#TANK_CAPACITY}; its fluid is {@code tankFluid(0)}. */
	public int liquid() {
		return tankAmount(0);
	}

	/** Time left of the item in the working slot. */
	public int burnTime() {
		return ownValue(BURN_TIME);
	}

	/** Time the item in the working slot started with. */
	public int totalTime() {
		return ownValue(TOTAL_TIME);
	}

	/** Time left of the product being made. */
	public int productionTime() {
		return ownValue(PRODUCTION_TIME);
	}

	/** Time the product being made started with. */
	public int timePerItem() {
		return ownValue(TIME_PER_ITEM);
	}

	/** A resource changed by hand has its recipe looked up at once, as in the original. */
	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		ItemStack before = getSlot(MoistenerRule.RESOURCE_SLOT).getItem().copy();
		super.clicked(slotIndex, button, input, player);
		if (moistener != null && !ItemStack.matches(before, getSlot(MoistenerRule.RESOURCE_SLOT).getItem())) {
			moistener.rule().lookUpRecipe();
		}
	}
}
