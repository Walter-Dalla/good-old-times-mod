package com.goodoldtimes.forestry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/**
 * The screen slots of a Forestry machine: the machine's, where its {@link Layout} puts them, then
 * the 27 slots of the player inventory and the 9 of the hotbar. The data slots carry, for each
 * tank (the resource tank first), its units and its fluid (the raw registry id + 1, 0 for none),
 * then the machine's own values and last the order of its {@link ForestryError}. A data slot
 * travels as 16 signed bits: an own value stays below 32768.
 */
public abstract class FactoryMenu extends AbstractContainerMenu {
	private static final int INVENTORY_X = 8;
	private static final int INVENTORY_Y = 84;
	/** Data slots of one tank: units, fluid. */
	private static final int TANK_VALUES = 2;

	/**
	 * What the screen of one machine type holds: its slots, added in the order of the machine's
	 * container (those it does not show are {@link #skip}ped), how many tanks and how many own
	 * values. Built once by the subclass.
	 */
	protected static final class Layout {
		/** @param slot the slot of the container; a place's order among the places is its slot in the menu */
		private record Place(int slot, int x, int y, Slot.Section section, boolean takes, boolean gives) {
		}

		private final int tanks;
		private final int ownValues;
		private final List<Place> places = new ArrayList<>();
		/** The container slot of the next place. */
		private int nextSlot;

		protected Layout(int tanks, int ownValues) {
			this.tanks = tanks;
			this.ownValues = ownValues;
		}

		/** The next slot: the player puts anything in and takes it out. */
		protected Layout input(int x, int y) {
			places.add(new Place(nextSlot++, x, y, Slot.Section.INPUT, true, true));
			return this;
		}

		/** The next slot: the player only takes out. */
		protected Layout output(int x, int y) {
			places.add(new Place(nextSlot++, x, y, Slot.Section.RESULT, false, true));
			return this;
		}

		/** The next slot: the player only sees what it holds. */
		protected Layout locked(int x, int y) {
			places.add(new Place(nextSlot++, x, y, Slot.Section.CONTAINER, false, false));
			return this;
		}

		/** The next {@code slots} slots of the container are not shown. */
		protected Layout skip(int slots) {
			nextSlot += slots;
			return this;
		}

		/** The slots a container needs for every place: up to the last one shown. */
		private int containerSize() {
			return places.isEmpty() ? 0 : places.getLast().slot() + 1;
		}

		private int dataCount() {
			return TANK_VALUES * tanks + ownValues + 1;
		}
	}

	private final Container container;
	private final ContainerData data;
	private final Layout layout;

	private FactoryMenu(MenuType<?> type, int containerId, Inventory inventory, Layout layout, Container container, ContainerData data) {
		super(type, containerId);
		checkContainerSize(container, layout.containerSize());
		checkContainerDataCount(data, layout.dataCount());
		this.container = container;
		this.data = data;
		this.layout = layout;
		container.startOpen(inventory.player);
		for (Layout.Place place : layout.places) {
			addSlot(new MachineSlot(container, place));
		}
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
		addDataSlots(data);
	}

	/**
	 * Server side: the menu over a placed machine.
	 *
	 * @param ownValues the machine's own values, as many as the layout says
	 */
	protected FactoryMenu(MenuType<?> type, int containerId, Inventory inventory, Layout layout, FactoryMachineBlockEntity machine,
			IntSupplier... ownValues) {
		this(type, containerId, inventory, layout, machine, machineData(machine, ownValues));
	}

	/** Client side: the menu over empty slots and data the server fills. */
	protected FactoryMenu(MenuType<?> type, int containerId, Inventory inventory, Layout layout) {
		this(type, containerId, inventory, layout, new SimpleContainer(layout.containerSize()), new SimpleContainerData(layout.dataCount()));
	}

	private static ContainerData machineData(FactoryMachineBlockEntity machine, IntSupplier... ownValues) {
		List<IntSupplier> values = new ArrayList<>();
		addTank(values, machine.resourceTank());
		addTank(values, machine.productTank());
		values.addAll(List.of(ownValues));
		values.add(() -> machine.error().ordinal());
		return new ContainerData() {
			@Override
			public int get(int index) {
				return values.get(index).getAsInt();
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return values.size();
			}
		};
	}

	private static void addTank(List<IntSupplier> values, @Nullable Tank tank) {
		if (tank != null) {
			values.add(tank::amount);
			values.add(() -> rawFluid(tank.fluid()));
		}
	}

	/** The raw registry id + 1 of the fluid {@code id}, 0 for none. */
	private static int rawFluid(@Nullable String id) {
		return id == null ? 0 : BuiltInRegistries.FLUID.getId(BuiltInRegistries.FLUID.getValue(Identifier.parse(id))) + 1;
	}

	/** One slot of the machine, taking and giving by hand what its place says. */
	private static final class MachineSlot extends Slot {
		private final Layout.Place place;

		MachineSlot(Container container, Layout.Place place) {
			super(container, place.slot(), place.x(), place.y(), place.section());
			this.place = place;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return place.takes();
		}

		@Override
		public boolean mayPickup(Player player) {
			return place.gives();
		}
	}

	/** Units in a tank, by its order in the layout. */
	public int tankAmount(int tank) {
		return data.get(TANK_VALUES * tank);
	}

	/** The fluid of a tank, by its order in the layout, or null while it never held one. */
	public @Nullable Fluid tankFluid(int tank) {
		int raw = data.get(TANK_VALUES * tank + 1);
		return raw == 0 ? null : BuiltInRegistries.FLUID.byId(raw - 1);
	}

	/** One of the machine's own values, in the order the subclass gave them. */
	protected int ownValue(int index) {
		return data.get(TANK_VALUES * layout.tanks + index);
	}

	/** Why the machine does nothing. */
	public ForestryError error() {
		return ForestryError.values()[data.get(layout.dataCount() - 1)];
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	/** Shift-click: a machine slot to the inventory, the inventory to the machine ({@link #moveToMachine}). */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem() || !slot.mayPickup(player)) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		int machineSlots = layout.places.size();
		if (slotIndex < machineSlots) {
			if (!moveItemStackTo(stack, machineSlots, slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (!moveToMachine(stack)) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return moved;
	}

	/**
	 * Moves a shift-clicked stack into the machine, with {@link #moveItemStackTo} over ranges of
	 * its slots; by default, as in the original, first onto the same item in any slot the player may
	 * fill, then into each run of neighbouring ones, in order. A range never covers an output: the game merges into a slot without asking whether it takes items.
	 *
	 * @return whether anything moved
	 */
	protected boolean moveToMachine(ItemStack stack) {
		boolean moved = false;
		for (int slot = 0; slot < layout.places.size(); slot++) {
			moved |= layout.places.get(slot).takes() && topUp(stack, slot);
		}
		int from = 0;
		while (from < layout.places.size()) {
			int to = from;
			while (to < layout.places.size() && layout.places.get(to).takes()) {
				to++;
			}
			if (to > from && !stack.isEmpty()) {
				moved |= moveItemStackTo(stack, from, to, false);
			}
			from = to + 1;
		}
		return moved;
	}

	/** Moves what fits of the stack onto the same item in one slot; an empty slot stays empty. */
	protected final boolean topUp(ItemStack stack, int slot) {
		return !stack.isEmpty() && getSlot(slot).hasItem() && moveItemStackTo(stack, slot, slot + 1, false);
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		container.stopOpen(player);
	}
}
