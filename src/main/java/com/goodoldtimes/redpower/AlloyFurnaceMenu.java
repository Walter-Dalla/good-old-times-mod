package com.goodoldtimes.redpower;

import com.goodoldtimes.redpower.base.AlloyFurnaceRule;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The alloy furnace's screen: the nine inputs in a 3 x 3 grid, the fuel and the output (index 0 to
 * 10, the block entity's order), then the 27 slots of the player inventory and the 9 of the hotbar.
 * Three data slots carry the rule's counters; each fits the 16 bits the game sends, since the
 * longest furnace fuel burns 20000 ticks.
 */
public class AlloyFurnaceMenu extends AbstractContainerMenu {
	private static final int FURNACE_SLOTS = AlloyFurnaceBlockEntity.SLOTS;
	private static final int GRID = 3;
	private static final int SLOT_SIZE = 18;
	private static final int INPUT_X = 48;
	private static final int INPUT_Y = 17;
	private static final int FUEL_X = 17;
	private static final int FUEL_Y = 42;
	private static final int OUTPUT_X = 141;
	private static final int OUTPUT_Y = 35;
	private static final int INVENTORY_X = 8;
	private static final int INVENTORY_Y = 84;
	private static final int DATA_TOTAL_BURN = 0;
	private static final int DATA_BURN_TIME = 1;
	private static final int DATA_COOK_TIME = 2;
	private static final int DATA_COUNT = 3;

	private final Container container;
	private final ContainerData data;

	private AlloyFurnaceMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
		super(RedPowerAlloy.ALLOY_FURNACE_MENU, containerId);
		checkContainerSize(container, FURNACE_SLOTS);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		container.startOpen(inventory.player);

		for (int row = 0; row < GRID; row++) {
			for (int column = 0; column < GRID; column++) {
				addSlot(new Slot(container, column + row * GRID, INPUT_X + SLOT_SIZE * column, INPUT_Y + SLOT_SIZE * row, Slot.Section.INPUT));
			}
		}
		addSlot(new Slot(container, AlloyFurnaceBlockEntity.FUEL_SLOT, FUEL_X, FUEL_Y, Slot.Section.FUEL));
		addSlot(new Slot(container, AlloyFurnaceBlockEntity.OUTPUT_SLOT, OUTPUT_X, OUTPUT_Y, Slot.Section.RESULT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return false;
			}
		});
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
		addDataSlots(data);
	}

	/** Server side: the menu over a placed alloy furnace. */
	public static AlloyFurnaceMenu server(int containerId, Inventory inventory, AlloyFurnaceBlockEntity furnace) {
		AlloyFurnaceRule rule = furnace.rule();
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case DATA_TOTAL_BURN -> rule.totalBurn();
					case DATA_BURN_TIME -> rule.burnTime();
					case DATA_COOK_TIME -> rule.cookTime();
					default -> 0;
				};
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return DATA_COUNT;
			}
		};
		return new AlloyFurnaceMenu(containerId, inventory, furnace, data);
	}

	/** Client side: built by the menu type, over an empty container and data the server fills. */
	public static AlloyFurnaceMenu client(int containerId, Inventory inventory) {
		return new AlloyFurnaceMenu(containerId, inventory, new SimpleContainer(FURNACE_SLOTS), new SimpleContainerData(DATA_COUNT));
	}

	/** Burn ticks of the fuel taken last. */
	public int totalBurn() {
		return data.get(DATA_TOTAL_BURN);
	}

	/** Burn ticks left of that fuel. */
	public int burnTime() {
		return data.get(DATA_BURN_TIME);
	}

	/** Ticks done of the current operation, of {@link AlloyFurnaceRule#COOK_TICKS}. */
	public int cookTime() {
		return data.get(DATA_COOK_TIME);
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	/** Out of the furnace: to the inventory. Into it: to the inputs only, even an item that burns. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		boolean done = slotIndex < FURNACE_SLOTS
				? moveItemStackTo(stack, FURNACE_SLOTS, slots.size(), true)
				: moveItemStackTo(stack, 0, AlloyFurnaceBlockEntity.INPUT_SLOTS, false);
		if (!done) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return moved;
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		container.stopOpen(player);
	}
}
