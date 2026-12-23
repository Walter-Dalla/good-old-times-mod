package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.machine.MachineBuffer;
import com.goodoldtimes.ic2.machine.MachineKind;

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
 * The screen of an electric machine of the common cycle: the seven machine slots (index 0 to 6,
 * the block entity's own order), then the 27 slots of the player inventory and the 9 of the
 * hotbar. Seven data slots carry the energy and the charge gauge's full mark, each in two 16-bit
 * halves (storage upgrades take both past 32767), the progress, the ticks of an operation and
 * which machine it is.
 * <p>
 * The slot positions below are the original's, where its sheets have the frames.
 */
public class ElectricMachineMenu extends AbstractContainerMenu {
	public static final int INPUT_X = 56;
	public static final int INPUT_Y = 17;
	public static final int LOWER_X = 56;
	public static final int LOWER_Y = 53;
	public static final int OUTPUT_X = 116;
	public static final int OUTPUT_Y = 35;
	public static final int UPGRADE_X = 152;
	public static final int UPGRADE_Y = 8;
	public static final int SLOT_PITCH = 18;
	public static final int INVENTORY_X = 8;
	public static final int INVENTORY_Y = 84;

	private static final int MACHINE_SLOTS = ElectricMachineBlockEntity.SLOTS;
	private static final int DATA_ENERGY_LOW = 0;
	private static final int DATA_ENERGY_HIGH = 1;
	private static final int DATA_FULL_LOW = 2;
	private static final int DATA_FULL_HIGH = 3;
	private static final int DATA_PROGRESS = 4;
	private static final int DATA_TICKS = 5;
	/** The machine's {@link MachineKind}, ordinal + 1; 0 until the server's numbers arrive. */
	private static final int DATA_KIND = 6;
	private static final int DATA_COUNT = 7;
	private static final int HALF_MASK = 0xFFFF;
	private static final int HALF_BITS = 16;

	private final Container container;
	private final ContainerData data;

	private ElectricMachineMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
		super(Ic2Machines.ELECTRIC_MACHINE_MENU, containerId);
		checkContainerSize(container, MACHINE_SLOTS);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		container.startOpen(inventory.player);

		addSlot(new FilteredSlot(container, ElectricMachineBlockEntity.INPUT_SLOT, INPUT_X, INPUT_Y, Slot.Section.INPUT));
		addSlot(new FilteredSlot(container, ElectricMachineBlockEntity.LOWER_SLOT, LOWER_X, LOWER_Y, Slot.Section.FUEL));
		addSlot(new FilteredSlot(container, ElectricMachineBlockEntity.OUTPUT_SLOT, OUTPUT_X, OUTPUT_Y, Slot.Section.RESULT));
		for (int i = 0; i < ElectricMachineBlockEntity.UPGRADE_SLOTS; i++) {
			addSlot(new FilteredSlot(container, ElectricMachineBlockEntity.FIRST_UPGRADE_SLOT + i, UPGRADE_X, UPGRADE_Y + SLOT_PITCH * i,
					Slot.Section.CONTAINER));
		}
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
		addDataSlots(data);
	}

	/** A machine slot that takes only what the block entity takes there; the output takes nothing. */
	private static final class FilteredSlot extends Slot {
		FilteredSlot(Container container, int slot, int x, int y, Section section) {
			super(container, slot, x, y, section);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return ElectricMachineBlockEntity.acceptsInSlot(getContainerSlot(), stack);
		}
	}

	/** Server side: the menu over a placed machine. */
	public static ElectricMachineMenu server(int containerId, Inventory inventory, ElectricMachineBlockEntity machine) {
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				MachineBuffer buffer = machine.buffer();
				int full = buffer.ceiling() - buffer.maxInput() + 1;
				return switch (index) {
					case DATA_ENERGY_LOW -> buffer.energy() & HALF_MASK;
					case DATA_ENERGY_HIGH -> buffer.energy() >>> HALF_BITS;
					case DATA_FULL_LOW -> full & HALF_MASK;
					case DATA_FULL_HIGH -> full >>> HALF_BITS;
					case DATA_PROGRESS -> machine.cycle().progress();
					case DATA_TICKS -> machine.cycle().ticksNeeded(buffer.upgrades());
					case DATA_KIND -> machine.kind().ordinal() + 1;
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
		return new ElectricMachineMenu(containerId, inventory, machine, data);
	}

	/** Client side: built by the menu type, over an empty container and data the server fills. */
	public static ElectricMachineMenu client(int containerId, Inventory inventory) {
		return new ElectricMachineMenu(containerId, inventory, new SimpleContainer(MACHINE_SLOTS), new SimpleContainerData(DATA_COUNT));
	}

	/** The stored energy, put back together from its two halves. */
	public int energy() {
		return (data.get(DATA_ENERGY_LOW) & HALF_MASK) | (data.get(DATA_ENERGY_HIGH) << HALF_BITS);
	}

	/** The energy at which the charge gauge is full: ceiling − max input + 1, as in 1.2.5. */
	public int fullCharge() {
		return (data.get(DATA_FULL_LOW) & HALF_MASK) | (data.get(DATA_FULL_HIGH) << HALF_BITS);
	}

	public int progress() {
		return data.get(DATA_PROGRESS);
	}

	/** Ticks of one operation with the machine's upgrades. */
	public int ticksNeeded() {
		return data.get(DATA_TICKS);
	}

	/** Which machine this is; null on a client the server's numbers have not reached yet. */
	public @Nullable MachineKind kind() {
		int index = data.get(DATA_KIND) - 1;
		MachineKind[] kinds = MachineKind.values();
		return index >= 0 && index < kinds.length ? kinds[index] : null;
	}

	/** The charge gauge, 0 to 1: energy ÷ full mark, capped at 1. */
	public float chargeLevel() {
		int full = fullCharge();
		return full <= 0 ? 0.0F : Math.min(1.0F, (float) energy() / full);
	}

	/** The progress arrow, 0 to 1: progress ÷ ticks of an operation, capped at 1. */
	public float progressLevel() {
		int ticks = ticksNeeded();
		return ticks <= 0 ? 0.0F : Math.min(1.0F, (float) progress() / ticks);
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	/**
	 * Out of the machine: to the inventory. Into it: what the lower slot takes to it, an upgrade to
	 * the upgrade slots, anything else to the input.
	 */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		if (slotIndex < MACHINE_SLOTS) {
			if (!moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (ElectricMachineBlockEntity.acceptsInSlot(ElectricMachineBlockEntity.LOWER_SLOT, stack)) {
			if (!moveItemStackTo(stack, ElectricMachineBlockEntity.LOWER_SLOT, ElectricMachineBlockEntity.LOWER_SLOT + 1, false)) {
				return ItemStack.EMPTY;
			}
		} else if (ElectricMachineBlockEntity.isUpgrade(stack)) {
			if (!moveItemStackTo(stack, ElectricMachineBlockEntity.FIRST_UPGRADE_SLOT, MACHINE_SLOTS, false)) {
				return ItemStack.EMPTY;
			}
		} else if (!moveItemStackTo(stack, ElectricMachineBlockEntity.INPUT_SLOT, ElectricMachineBlockEntity.INPUT_SLOT + 1, false)) {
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
