package com.goodoldtimes.ic2;

import java.util.List;
import java.util.function.BiPredicate;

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

/**
 * The screen of a machine outside the common cycle ({@link Kind}): the machine's slots (menu index
 * = the block entity's slot), then the 27 slots of the player inventory and the 9 of the hotbar.
 * Up to {@link #VALUES} numbers of the machine travel to the client, each in two 16-bit halves;
 * what each number means is the kind's.
 * <p>
 * The slot positions below are where the original sheet of the kind, {@code gui/container/<id>.png},
 * draws the slot frames.
 */
public class SpecialMachineMenu extends AbstractContainerMenu {
	/** Numbers of the machine shown on its screen. */
	public static final int VALUES = 3;
	private static final int DATA_COUNT = VALUES * 2;
	private static final int HALF_MASK = 0xFFFF;
	private static final int HALF_BITS = 16;
	/** {@link Kind#lowerSlot()} of a machine with no lower slot. */
	public static final int NO_LOWER_SLOT = -1;

	/** One machine slot on the screen; an output takes nothing from the player. */
	public record Place(int slot, int x, int y, boolean output) {
	}

	/** The block entity behind the menu. */
	public interface Machine extends Container {
		/** The screen's number {@code index}, 0 to {@link #VALUES} − 1. */
		int menuValue(int index);
	}

	/** The machines that use this menu, with their slots in block-entity order. */
	public enum Kind {
		/**
		 * Values: energy, heat, progress. Slots: two inputs, the lower slot, two outputs.
		 */
		INDUCTION_FURNACE("induction_furnace", InductionFurnaceBlockEntity::acceptsInSlot, InductionFurnaceBlockEntity.LOWER_SLOT, List.of(
				new Place(InductionFurnaceBlockEntity.INPUT_SLOT, 47, 17, false),
				new Place(InductionFurnaceBlockEntity.SECOND_INPUT_SLOT, 63, 17, false),
				new Place(InductionFurnaceBlockEntity.LOWER_SLOT, 56, 53, false),
				new Place(InductionFurnaceBlockEntity.OUTPUT_SLOT, 113, 35, true),
				new Place(InductionFurnaceBlockEntity.SECOND_OUTPUT_SLOT, 131, 35, true))),
		/**
		 * Values: energy, progress, ticks of the operation now (the food's, or a whole filling in fuel
		 * mode). Slots: the food or fuel, the lower slot, the output, the cans. Shift-click: redstone
		 * dust to the lower slot first and the rest to the food slot; a fuel can or a fuel jetpack to the can slot.
		 */
		CANNING_MACHINE("canning_machine", CanningMachineBlockEntity::acceptsInSlot, CanningMachineBlockEntity.LOWER_SLOT, List.of(
				new Place(CanningMachineBlockEntity.FOOD_SLOT, 69, 17, false),
				new Place(CanningMachineBlockEntity.LOWER_SLOT, 30, 45, false),
				new Place(CanningMachineBlockEntity.OUTPUT_SLOT, 119, 35, true),
				new Place(CanningMachineBlockEntity.CAN_SLOT, 69, 53, false))),
		/** Value: the EU held inside. Slots: water cells, electrolyzed water cells. */
		ELECTROLYZER("electrolyzer", ElectrolyzerBlockEntity::acceptsInSlot, NO_LOWER_SLOT, List.of(
				new Place(ElectrolyzerBlockEntity.WATER_SLOT, 53, 35, false),
				new Place(ElectrolyzerBlockEntity.ELECTROLYZED_SLOT, 112, 35, false))),
		/** Values: energy, amplifier. Slots: scrap, the output. */
		MASS_FABRICATOR("mass_fabricator", MassFabricatorBlockEntity::acceptsInSlot, NO_LOWER_SLOT, List.of(
				new Place(MassFabricatorBlockEntity.SCRAP_SLOT, 114, 54, false),
				new Place(MassFabricatorBlockEntity.OUTPUT_SLOT, 114, 18, true)));

		private final String id;
		private final BiPredicate<Integer, ItemStack> accepts;
		private final int lowerSlot;
		private final List<Place> places;

		Kind(String id, BiPredicate<Integer, ItemStack> accepts, int lowerSlot, List<Place> places) {
			this.id = id;
			this.accepts = accepts;
			this.lowerSlot = lowerSlot;
			this.places = places;
		}

		/** The slot the machine draws energy items from, {@link #NO_LOWER_SLOT} for none. */
		public int lowerSlot() {
			return lowerSlot;
		}

		/** Registry path of the machine, its menu type and its screen texture. */
		public String id() {
			return id;
		}

		public List<Place> places() {
			return places;
		}

		/** Whether the machine takes {@code stack} in {@code slot}, on either side. */
		public boolean accepts(int slot, ItemStack stack) {
			return accepts.test(slot, stack);
		}

		MenuType<SpecialMachineMenu> type() {
			return switch (this) {
				case INDUCTION_FURNACE -> Ic2Machines.INDUCTION_FURNACE_MENU;
				case CANNING_MACHINE -> Ic2Machines.CANNING_MACHINE_MENU;
				case ELECTROLYZER -> Ic2Machines.ELECTROLYZER_MENU;
				case MASS_FABRICATOR -> Ic2Machines.MASS_FABRICATOR_MENU;
			};
		}
	}

	private final Kind kind;
	private final Container container;
	private final ContainerData data;

	private SpecialMachineMenu(Kind kind, int containerId, Inventory inventory, Container container, ContainerData data) {
		super(kind.type(), containerId);
		checkContainerSize(container, kind.places().size());
		checkContainerDataCount(data, DATA_COUNT);
		this.kind = kind;
		this.container = container;
		this.data = data;
		container.startOpen(inventory.player);
		for (Place place : kind.places()) {
			addSlot(new MachineSlot(kind, container, place));
		}
		addStandardInventorySlots(inventory, ElectricMachineMenu.INVENTORY_X, ElectricMachineMenu.INVENTORY_Y);
		addDataSlots(data);
	}

	/** A machine slot that takes only what the machine takes there; an output takes nothing. */
	private static final class MachineSlot extends Slot {
		private final Kind kind;
		private final boolean output;

		MachineSlot(Kind kind, Container container, Place place) {
			super(container, place.slot(), place.x(), place.y(), place.output() ? Section.RESULT : Section.INPUT);
			this.kind = kind;
			this.output = place.output();
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return !output && kind.accepts(getContainerSlot(), stack);
		}
	}

	/** Server side: the menu over a placed machine. */
	public static SpecialMachineMenu server(Kind kind, int containerId, Inventory inventory, Machine machine) {
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				int value = machine.menuValue(index / 2);
				return index % 2 == 0 ? value & HALF_MASK : value >>> HALF_BITS;
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return DATA_COUNT;
			}
		};
		return new SpecialMachineMenu(kind, containerId, inventory, machine, data);
	}

	/** Client side: built by the menu type, over an empty container and data the server fills. */
	public static SpecialMachineMenu client(Kind kind, int containerId, Inventory inventory) {
		return new SpecialMachineMenu(kind, containerId, inventory, new SimpleContainer(kind.places().size()),
				new SimpleContainerData(DATA_COUNT));
	}

	public Kind kind() {
		return kind;
	}

	/** The machine's number {@code index}, put back together from its two halves. */
	public int value(int index) {
		return (data.get(index * 2) & HALF_MASK) | (data.get(index * 2 + 1) << HALF_BITS);
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	/** Out of the machine: to the inventory. Into it: the first slot that takes the stack, in slot order. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		int machineSlots = kind.places().size();
		if (slotIndex < machineSlots) {
			if (!moveItemStackTo(stack, machineSlots, slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (!moveIntoMachine(stack)) {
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
	 * What the lower slot takes goes there first: the inputs of the induction furnace take anything
	 * and would catch a battery or a redstone dust before it.
	 */
	private boolean moveIntoMachine(ItemStack stack) {
		boolean movedAny = false;
		int lower = kind.lowerSlot();
		if (lower >= 0 && kind.accepts(lower, stack)) {
			movedAny = moveItemStackTo(stack, lower, lower + 1, false);
		}
		for (Place place : kind.places()) {
			if (stack.isEmpty()) {
				break;
			}
			if (!place.output() && kind.accepts(place.slot(), stack)) {
				movedAny |= moveItemStackTo(stack, place.slot(), place.slot() + 1, false);
			}
		}
		return movedAny;
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		container.stopOpen(player);
	}
}
