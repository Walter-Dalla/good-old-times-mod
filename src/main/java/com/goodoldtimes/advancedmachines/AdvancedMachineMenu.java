package com.goodoldtimes.advancedmachines;

import com.goodoldtimes.ic2.ElectricMachineBlockEntity;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The screen of an Advanced Machines machine: the machine slots (the block entity's own order, at
 * the positions of {@code docs/modpack/advanced-machines.md} § Telas), then the 27 slots of the
 * player inventory and the 9 of the hotbar. Six data slots carry the energy and the ceiling, each in
 * two 16-bit halves (storage upgrades and lower-slot items take both past 32767), the progress and
 * the speed (16-bit, as the rule keeps them).
 */
public class AdvancedMachineMenu extends AbstractContainerMenu {
	public static final int INPUT_X = 56;
	public static final int INPUT_Y = 17;
	public static final int LOWER_X = 56;
	public static final int LOWER_Y = 53;
	public static final int OUTPUT_X = 115;
	public static final int UPGRADE_X = 152;
	public static final int UPGRADE_Y = 6;
	public static final int SLOT_PITCH = 18;
	public static final int SUPPLEMENT_X = 75;
	public static final int SUPPLEMENT_Y = 17;
	public static final int INVENTORY_X = 8;
	public static final int INVENTORY_Y = 84;

	private static final int DATA_ENERGY_LOW = 0;
	private static final int DATA_ENERGY_HIGH = 1;
	private static final int DATA_CEILING_LOW = 2;
	private static final int DATA_CEILING_HIGH = 3;
	private static final int DATA_PROGRESS = 4;
	private static final int DATA_SPEED = 5;
	private static final int DATA_COUNT = 6;
	private static final int HALF_MASK = 0xFFFF;
	private static final int HALF_BITS = 16;

	private final AdvancedKind kind;
	private final Container container;
	private final ContainerData data;
	private final int machineSlots;

	private AdvancedMachineMenu(AdvancedKind kind, int containerId, Inventory inventory, Container container, ContainerData data) {
		super(AdvancedMachines.menuType(kind), containerId);
		this.kind = kind;
		this.machineSlots = AdvancedMachineBlockEntity.slots(kind);
		checkContainerSize(container, machineSlots);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		container.startOpen(inventory.player);

		addSlot(new FilteredSlot(kind, container, AdvancedMachineBlockEntity.INPUT_SLOT, INPUT_X, INPUT_Y, Slot.Section.INPUT));
		addSlot(new FilteredSlot(kind, container, AdvancedMachineBlockEntity.LOWER_SLOT, LOWER_X, LOWER_Y, Slot.Section.FUEL));
		int[] outputYs = outputYs(kind);
		for (int i = 0; i < outputYs.length; i++) {
			addSlot(new FilteredSlot(kind, container, AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT + i, OUTPUT_X, outputYs[i], Slot.Section.RESULT));
		}
		int firstUpgrade = AdvancedMachineBlockEntity.firstUpgradeSlot(kind);
		for (int i = 0; i < AdvancedMachineBlockEntity.UPGRADE_SLOTS; i++) {
			addSlot(new FilteredSlot(kind, container, firstUpgrade + i, UPGRADE_X, UPGRADE_Y + SLOT_PITCH * i, Slot.Section.CONTAINER));
		}
		if (kind.hasSupplement()) {
			addSlot(new FilteredSlot(kind, container, AdvancedMachineBlockEntity.supplementSlot(kind), SUPPLEMENT_X, SUPPLEMENT_Y,
					Slot.Section.SECOND_INPUT));
		}
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
		addDataSlots(data);
	}

	/** The y of each output slot, all at x {@link #OUTPUT_X}. */
	public static int[] outputYs(AdvancedKind kind) {
		return switch (kind) {
			case ROTARY_MACERATOR -> new int[] {25, 46};
			case SINGULARITY_COMPRESSOR -> new int[] {35};
			case CENTRIFUGE_EXTRACTOR -> new int[] {17, 35, 53};
		};
	}

	/** A machine slot that takes only what the block entity takes there; the outputs take nothing. */
	private static final class FilteredSlot extends Slot {
		private final AdvancedKind kind;

		FilteredSlot(AdvancedKind kind, Container container, int slot, int x, int y, Section section) {
			super(container, slot, x, y, section);
			this.kind = kind;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return AdvancedMachineBlockEntity.acceptsInSlot(kind, getContainerSlot(), stack);
		}
	}

	/** Server side: the menu over a placed machine. */
	public static AdvancedMachineMenu server(int containerId, Inventory inventory, AdvancedMachineBlockEntity machine) {
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				AdvancedBuffer buffer = machine.buffer();
				int ceiling = buffer.ceiling();
				return switch (index) {
					case DATA_ENERGY_LOW -> buffer.energy() & HALF_MASK;
					case DATA_ENERGY_HIGH -> buffer.energy() >>> HALF_BITS;
					case DATA_CEILING_LOW -> ceiling & HALF_MASK;
					case DATA_CEILING_HIGH -> ceiling >>> HALF_BITS;
					case DATA_PROGRESS -> machine.spin().progress();
					case DATA_SPEED -> machine.spin().speed();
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
		return new AdvancedMachineMenu(machine.kind(), containerId, inventory, machine, data);
	}

	/** Client side: built by the menu type of {@code kind}, over an empty container and data the server fills. */
	public static AdvancedMachineMenu client(AdvancedKind kind, int containerId, Inventory inventory) {
		return new AdvancedMachineMenu(kind, containerId, inventory, new SimpleContainer(AdvancedMachineBlockEntity.slots(kind)),
				new SimpleContainerData(DATA_COUNT));
	}

	public AdvancedKind kind() {
		return kind;
	}

	/** The stored energy, put back together from its two halves. */
	public int energy() {
		return (data.get(DATA_ENERGY_LOW) & HALF_MASK) | (data.get(DATA_ENERGY_HIGH) << HALF_BITS);
	}

	/** The ceiling, put back together from its two halves. */
	public int ceiling() {
		return (data.get(DATA_CEILING_LOW) & HALF_MASK) | (data.get(DATA_CEILING_HIGH) << HALF_BITS);
	}

	/** Progress of the operation, 0 to 4000 ({@link SpinRule#MAX_PROGRESS}). */
	public int progress() {
		return (short) data.get(DATA_PROGRESS);
	}

	/** The spin speed, as the rule keeps it (16-bit with sign). */
	public int speed() {
		return (short) data.get(DATA_SPEED);
	}

	/**
	 * Any click on the rotary macerator's supplement slot, while a batch goes on, costs one
	 * supplement item and ends the batch (as 4.1's container did); then the click acts as usual.
	 * The client's menu, over an empty container, leaves it to the server.
	 */
	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		if (kind.hasSupplement() && slotIndex == AdvancedMachineBlockEntity.supplementSlot(kind)
				&& container instanceof AdvancedMachineBlockEntity machine) {
			machine.supplementClicked();
		}
		super.clicked(slotIndex, button, input, player);
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	/**
	 * As the 4.1 containers: out of the machine, to the player's inventory; into it, an upgrade to the
	 * upgrade slots and anything else to the input.
	 */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		int firstUpgrade = AdvancedMachineBlockEntity.firstUpgradeSlot(kind);
		if (slotIndex < machineSlots) {
			if (!moveItemStackTo(stack, machineSlots, slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (ElectricMachineBlockEntity.isUpgrade(stack)) {
			if (!moveItemStackTo(stack, firstUpgrade, firstUpgrade + AdvancedMachineBlockEntity.UPGRADE_SLOTS, false)) {
				return ItemStack.EMPTY;
			}
		} else if (!moveItemStackTo(stack, AdvancedMachineBlockEntity.INPUT_SLOT, AdvancedMachineBlockEntity.INPUT_SLOT + 1, false)) {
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
