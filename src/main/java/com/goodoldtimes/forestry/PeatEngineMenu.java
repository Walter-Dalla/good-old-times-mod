package com.goodoldtimes.forestry;

import com.goodoldtimes.forestry.energy.PeatEngineRule;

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
 * The screen slots of the peat-fired engine, at the original's places: the fuel slot (index 0),
 * the four waste slots (1 to 4), then the 27 slots of the player inventory and the 9 of the
 * hotbar. The data slots carry the burn time left and the burn time of the item burning (for the
 * flame).
 */
public class PeatEngineMenu extends AbstractContainerMenu {
	/** Burn time left. */
	public static final int DATA_BURN_TIME = 0;
	/** Burn time of the item burning when it started. */
	public static final int DATA_TOTAL_BURN_TIME = 1;
	private static final int DATA_COUNT = 2;
	private static final int ENGINE_SLOTS = 5;
	private static final int FUEL_X = 44;
	private static final int FUEL_Y = 46;
	/** The waste slots: two columns of two. */
	private static final int[][] WASTE_POSITIONS = {{98, 35}, {98, 53}, {116, 35}, {116, 53}};
	private static final int INVENTORY_X = 8;
	private static final int INVENTORY_Y = 84;

	private final Container container;
	private final ContainerData data;

	private PeatEngineMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
		super(ForestryEnergy.PEAT_ENGINE_MENU, containerId);
		checkContainerSize(container, ENGINE_SLOTS);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		container.startOpen(inventory.player);
		addSlot(new EngineSlot(container, ForestryEngineBlockEntity.FUEL_SLOT, FUEL_X, FUEL_Y, Slot.Section.FUEL));
		for (int i = 0; i < WASTE_POSITIONS.length; i++) {
			addSlot(new EngineSlot(container, ForestryEngineBlockEntity.FIRST_WASTE_SLOT + i, WASTE_POSITIONS[i][0], WASTE_POSITIONS[i][1],
					Slot.Section.RESULT));
		}
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
		addDataSlots(data);
	}

	/** An engine slot that takes only what the engine uses there: a fuel, and nothing in a waste slot. */
	private static final class EngineSlot extends Slot {
		EngineSlot(Container container, int slot, int x, int y, Section section) {
			super(container, slot, x, y, section);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return ForestryEngineBlockEntity.accepts(ForestryEngineKind.PEAT_FIRED, getContainerSlot(), stack);
		}
	}

	/** Server side: the menu over a placed peat-fired engine. */
	public static PeatEngineMenu server(int containerId, Inventory inventory, ForestryEngineBlockEntity engine) {
		PeatEngineRule rule = (PeatEngineRule) engine.rule();
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case DATA_BURN_TIME -> rule.burnTime();
					case DATA_TOTAL_BURN_TIME -> rule.totalBurnTime();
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
		return new PeatEngineMenu(containerId, inventory, engine, data);
	}

	/** Client side: built by the menu type, over empty slots and data the server fills. */
	public static PeatEngineMenu client(int containerId, Inventory inventory) {
		return new PeatEngineMenu(containerId, inventory, new SimpleContainer(ENGINE_SLOTS), new SimpleContainerData(DATA_COUNT));
	}

	/** Burn ticks left of the item burning. */
	public int burnTime() {
		return data.get(DATA_BURN_TIME);
	}

	/** Burn ticks of the item burning when it started. */
	public int totalBurnTime() {
		return data.get(DATA_TOTAL_BURN_TIME);
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	/** Shift-click: an engine slot to the inventory; a fuel of the engine from the inventory to the fuel slot. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		if (slotIndex < ENGINE_SLOTS) {
			if (!moveItemStackTo(stack, ENGINE_SLOTS, slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (!slots.get(ForestryEngineBlockEntity.FUEL_SLOT).mayPlace(stack)
				|| !moveItemStackTo(stack, ForestryEngineBlockEntity.FUEL_SLOT, ForestryEngineBlockEntity.FUEL_SLOT + 1, false)) {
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
