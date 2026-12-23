package com.goodoldtimes.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.forestry.energy.BiogasEngineRule;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/**
 * The screen slots of the biogas engine, at the original's places: the container slot (index 0),
 * then the 27 slots of the player inventory and the 9 of the hotbar. The data slots carry the
 * burn time left and its total, the units of the fuel and of the heating tank (at most 10000, within
 * the 16-bit channel) and the fluid of each (its raw registry id + 1, 0 for none).
 */
public class BiogasEngineMenu extends AbstractContainerMenu {
	/** Burn time left of the cycle running. */
	public static final int DATA_BURN_TIME = 0;
	/** Burn time of the cycle running when it started. */
	public static final int DATA_TOTAL_BURN_TIME = 1;
	/** Units in the fuel tank. */
	public static final int DATA_FUEL_QTY = 2;
	/** The fuel tank's fluid: its raw registry id + 1, 0 for none. */
	public static final int DATA_FUEL_FLUID = 3;
	/** Units in the heating tank. */
	public static final int DATA_HEATING_QTY = 4;
	/** The heating tank's fluid: its raw registry id + 1, 0 for none. */
	public static final int DATA_HEATING_FLUID = 5;
	private static final int DATA_COUNT = 6;
	private static final int ENGINE_SLOTS = 1;
	private static final int SLOT_X = 130;
	private static final int SLOT_Y = 40;
	private static final int INVENTORY_X = 8;
	private static final int INVENTORY_Y = 84;

	private final Container container;
	private final ContainerData data;

	private BiogasEngineMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
		super(ForestryEnergy.BIOGAS_ENGINE_MENU, containerId);
		checkContainerSize(container, ENGINE_SLOTS);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		container.startOpen(inventory.player);
		addSlot(new EngineSlot(container, ForestryEngineBlockEntity.FUEL_SLOT, SLOT_X, SLOT_Y, Slot.Section.INPUT));
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
		addDataSlots(data);
	}

	/** An engine slot that takes only a full container of a liquid the engine uses. */
	private static final class EngineSlot extends Slot {
		EngineSlot(Container container, int slot, int x, int y, Section section) {
			super(container, slot, x, y, section);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return ForestryEngineBlockEntity.accepts(ForestryEngineKind.BIOGAS, getContainerSlot(), stack);
		}
	}

	/** Server side: the menu over a placed biogas engine. */
	public static BiogasEngineMenu server(int containerId, Inventory inventory, ForestryEngineBlockEntity engine) {
		BiogasEngineRule rule = (BiogasEngineRule) engine.rule();
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case DATA_BURN_TIME -> rule.burnTime();
					case DATA_TOTAL_BURN_TIME -> rule.totalBurnTime();
					case DATA_FUEL_QTY -> rule.fuelTank().amount();
					case DATA_FUEL_FLUID -> rawFluid(rule.fuelTank().fluid());
					case DATA_HEATING_QTY -> rule.heatingTank().amount();
					case DATA_HEATING_FLUID -> rawFluid(rule.heatingTank().fluid());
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
		return new BiogasEngineMenu(containerId, inventory, engine, data);
	}

	/** Client side: built by the menu type, over an empty slot and data the server fills. */
	public static BiogasEngineMenu client(int containerId, Inventory inventory) {
		return new BiogasEngineMenu(containerId, inventory, new SimpleContainer(ENGINE_SLOTS), new SimpleContainerData(DATA_COUNT));
	}

	/** The raw registry id + 1 of the fluid {@code id}, 0 for none. */
	private static int rawFluid(@Nullable String id) {
		return id == null ? 0 : BuiltInRegistries.FLUID.getId(BuiltInRegistries.FLUID.getValue(Identifier.parse(id))) + 1;
	}

	/** The fluid {@link #rawFluid} wrote as {@code raw}. */
	private static @Nullable Fluid fluid(int raw) {
		return raw == 0 ? null : BuiltInRegistries.FLUID.byId(raw - 1);
	}

	/** Burn ticks left of the cycle running. */
	public int burnTime() {
		return data.get(DATA_BURN_TIME);
	}

	/** Burn ticks of the cycle running when it started. */
	public int totalBurnTime() {
		return data.get(DATA_TOTAL_BURN_TIME);
	}

	/** Units in the fuel tank. */
	public int fuelQty() {
		return data.get(DATA_FUEL_QTY);
	}

	/** The fuel tank's fluid, or null while it never held one. */
	public @Nullable Fluid fuelFluid() {
		return fluid(data.get(DATA_FUEL_FLUID));
	}

	/** Units in the heating tank. */
	public int heatingQty() {
		return data.get(DATA_HEATING_QTY);
	}

	/** The heating tank's fluid, or null while it never held one. */
	public @Nullable Fluid heatingFluid() {
		return fluid(data.get(DATA_HEATING_FLUID));
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	/** Shift-click: the container slot to the inventory, a container the slot takes to the container slot. */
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
