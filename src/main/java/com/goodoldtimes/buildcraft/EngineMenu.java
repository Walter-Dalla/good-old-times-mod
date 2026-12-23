package com.goodoldtimes.buildcraft;

import com.goodoldtimes.buildcraft.energy.CombustionEngineRule;
import com.goodoldtimes.buildcraft.energy.SteamEngineRule;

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
 * The screen slots of an engine with a screen, laid out by its {@link EngineKind} (one menu type
 * per kind): the engine's slot (index 0), then the 27 slots of the player inventory and the 9 of
 * the hotbar. The data slots carry, for the steam engine, the burn time left and the item's total;
 * for the combustion engine, the fuel units, the fuel kind and the coolant units (each at most
 * 10000, within the 16-bit channel).
 */
public class EngineMenu extends AbstractContainerMenu {
	/** Steam engine: the fuel slot in the middle. */
	private static final int STEAM_SLOT_X = 80;
	/** Combustion engine: the bucket slot left of the two tanks. */
	private static final int COMBUSTION_SLOT_X = 52;
	private static final int SLOT_Y = 41;
	private static final int INVENTORY_X = 8;
	private static final int INVENTORY_Y = 84;
	/** Steam engine: burn time left. */
	public static final int DATA_BURN_TIME = 0;
	/** Steam engine: burn time of the item burning. */
	public static final int DATA_TOTAL_BURN_TIME = 1;
	/** Combustion engine: fuel units in the tank. */
	public static final int DATA_FUEL_QTY = 0;
	/** Combustion engine: the fuel kind, its {@code EngineFuel} ordinal + 1, 0 for none. */
	public static final int DATA_FUEL_KIND = 1;
	/** Combustion engine: coolant units in the tank. */
	public static final int DATA_COOLANT_QTY = 2;
	private static final int ENGINE_SLOTS = 1;

	private final EngineKind kind;
	private final Container container;
	private final ContainerData data;

	private EngineMenu(EngineKind kind, int containerId, Inventory inventory, Container container, ContainerData data) {
		super(BuildCraftEnergy.menuType(kind), containerId);
		this.kind = kind;
		checkContainerSize(container, ENGINE_SLOTS);
		checkContainerDataCount(data, dataCount(kind));
		this.container = container;
		this.data = data;
		container.startOpen(inventory.player);
		addSlot(new EngineSlot(kind, container, EngineBlockEntity.SLOT, slotX(kind), SLOT_Y, Slot.Section.FUEL));
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
		addDataSlots(data);
	}

	/** The engine's slot: only what the engine uses there. The client, with no engine at hand, guesses and the server decides. */
	private static final class EngineSlot extends Slot {
		private final EngineKind kind;

		EngineSlot(EngineKind kind, Container container, int slot, int x, int y, Section section) {
			super(container, slot, x, y, section);
			this.kind = kind;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return container instanceof EngineBlockEntity engine ? engine.accepts(getContainerSlot(), stack)
					: EngineBlockEntity.looksAccepted(kind, stack);
		}
	}

	/** The x of the engine's slot. */
	public static int slotX(EngineKind kind) {
		return kind == EngineKind.COMBUSTION ? COMBUSTION_SLOT_X : STEAM_SLOT_X;
	}

	/** How many data slots the kind's screen reads. */
	public static int dataCount(EngineKind kind) {
		return kind == EngineKind.COMBUSTION ? 3 : 2;
	}

	/** Server side: the menu over a placed engine. */
	public static EngineMenu server(int containerId, Inventory inventory, EngineBlockEntity engine) {
		EngineKind kind = engine.kind();
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				if (engine.rule() instanceof SteamEngineRule steam) {
					return switch (index) {
						case DATA_BURN_TIME -> steam.burnTime();
						case DATA_TOTAL_BURN_TIME -> steam.totalBurnTime();
						default -> 0;
					};
				}
				if (engine.rule() instanceof CombustionEngineRule combustion) {
					return switch (index) {
						case DATA_FUEL_QTY -> combustion.fuelQty();
						case DATA_FUEL_KIND -> combustion.fuel() == null ? 0 : combustion.fuel().ordinal() + 1;
						case DATA_COOLANT_QTY -> combustion.coolantQty();
						default -> 0;
					};
				}
				return 0;
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return dataCount(kind);
			}
		};
		return new EngineMenu(kind, containerId, inventory, engine, data);
	}

	/** Client side: built by the kind's menu type, over an empty slot and data the server fills. */
	public static EngineMenu client(EngineKind kind, int containerId, Inventory inventory) {
		return new EngineMenu(kind, containerId, inventory, new SimpleContainer(ENGINE_SLOTS), new SimpleContainerData(dataCount(kind)));
	}

	public EngineKind kind() {
		return kind;
	}

	/** The value of data slot {@code index} (the {@code DATA_*} constants). */
	public int data(int index) {
		return data.get(index);
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	/** Shift-click: the engine's slot to the inventory, an item the slot takes to the engine's slot. */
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
		} else if (!slots.get(0).mayPlace(stack) || !moveItemStackTo(stack, 0, ENGINE_SLOTS, false)) {
			// asked here too: a move onto a like stack never asks the slot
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
