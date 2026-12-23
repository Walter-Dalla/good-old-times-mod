package com.goodoldtimes.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.forestry.energy.BioGeneratorRule;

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
 * The screen slots of the bio generator, at the original's places: the container slot (index 0),
 * then the 27 slots of the player inventory and the 9 of the hotbar. The data slots carry the tank's
 * units, its fluid (the raw registry id + 1, 0 for none), the store in two 16-bit halves (a data
 * slot travels as 16 bits) and the store's capacity.
 */
public class BioGeneratorMenu extends AbstractContainerMenu {
	/** Units in the tank. */
	public static final int DATA_FUEL_QTY = 0;
	/** The tank's fluid: its raw registry id + 1, 0 for none. */
	public static final int DATA_FUEL_FLUID = 1;
	/** The store's low 16 bits. */
	public static final int DATA_STORED_LOW = 2;
	/** The store's high bits. */
	public static final int DATA_STORED_HIGH = 3;
	/** The store's capacity. */
	public static final int DATA_CAPACITY = 4;
	private static final int DATA_COUNT = 5;
	private static final int HALF_BITS = 16;
	private static final int HALF_MASK = 0xFFFF;
	private static final int GENERATOR_SLOTS = 1;
	private static final int SLOT_X = 22;
	private static final int SLOT_Y = 38;
	private static final int INVENTORY_X = 8;
	private static final int INVENTORY_Y = 84;

	private final Container container;
	private final ContainerData data;

	private BioGeneratorMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
		super(ForestryGenerator.MENU, containerId);
		checkContainerSize(container, GENERATOR_SLOTS);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		container.startOpen(inventory.player);
		addSlot(new ContainerSlot(container, BioGeneratorBlockEntity.CONTAINER_SLOT, SLOT_X, SLOT_Y, Slot.Section.INPUT));
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
		addDataSlots(data);
	}

	/** Takes only a full container of biomass or biofuel. */
	private static final class ContainerSlot extends Slot {
		ContainerSlot(Container container, int slot, int x, int y, Section section) {
			super(container, slot, x, y, section);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return BioGeneratorBlockEntity.accepts(getContainerSlot(), stack);
		}
	}

	/** Server side: the menu over a placed bio generator. */
	public static BioGeneratorMenu server(int containerId, Inventory inventory, BioGeneratorBlockEntity generator) {
		BioGeneratorRule rule = generator.rule();
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case DATA_FUEL_QTY -> rule.tank().amount();
					case DATA_FUEL_FLUID -> rawFluid(rule.tank().fluid());
					case DATA_STORED_LOW -> rule.stored() & HALF_MASK;
					case DATA_STORED_HIGH -> rule.stored() >>> HALF_BITS;
					case DATA_CAPACITY -> BioGeneratorRule.MAX_STORED;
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
		return new BioGeneratorMenu(containerId, inventory, generator, data);
	}

	/** Client side: built by the menu type, over an empty slot and data the server fills. */
	public static BioGeneratorMenu client(int containerId, Inventory inventory) {
		return new BioGeneratorMenu(containerId, inventory, new SimpleContainer(GENERATOR_SLOTS), new SimpleContainerData(DATA_COUNT));
	}

	/** The raw registry id + 1 of the fluid {@code id}, 0 for none. */
	private static int rawFluid(@Nullable String id) {
		return id == null ? 0 : BuiltInRegistries.FLUID.getId(BuiltInRegistries.FLUID.getValue(Identifier.parse(id))) + 1;
	}

	/** Units in the tank. */
	public int fuelQty() {
		return data.get(DATA_FUEL_QTY);
	}

	/** The tank's fluid, or null while it never held one. */
	public @Nullable Fluid fuelFluid() {
		int raw = data.get(DATA_FUEL_FLUID);
		return raw == 0 ? null : BuiltInRegistries.FLUID.byId(raw - 1);
	}

	/** EU in the store, put back together from its two halves. */
	public int stored() {
		return (data.get(DATA_STORED_LOW) & HALF_MASK) | (data.get(DATA_STORED_HIGH) << HALF_BITS);
	}

	/** The store's capacity. */
	public int capacity() {
		return data.get(DATA_CAPACITY);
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
		if (slotIndex < GENERATOR_SLOTS) {
			if (!moveItemStackTo(stack, GENERATOR_SLOTS, slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (!slots.get(0).mayPlace(stack) || !moveItemStackTo(stack, 0, GENERATOR_SLOTS, false)) {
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
