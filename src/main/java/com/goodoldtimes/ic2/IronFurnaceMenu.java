package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.machine.IronFurnaceRule;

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
 * The iron furnace's screen: the input, the fuel slot and the output (index 0 to 2, the block
 * entity's order) at the electric machines' positions ({@link ElectricMachineMenu}), then the 27
 * slots of the player inventory and the 9 of the hotbar. Five data slots carry the progress and
 * the fuel and its full mark, each of these two in 16-bit halves.
 */
public class IronFurnaceMenu extends AbstractContainerMenu {
	private static final int FURNACE_SLOTS = IronFurnaceBlockEntity.SLOTS;
	private static final int DATA_PROGRESS = 0;
	private static final int DATA_FUEL_LOW = 1;
	private static final int DATA_FUEL_HIGH = 2;
	private static final int DATA_MAX_FUEL_LOW = 3;
	private static final int DATA_MAX_FUEL_HIGH = 4;
	private static final int DATA_COUNT = 5;
	private static final int HALF_MASK = 0xFFFF;
	private static final int HALF_BITS = 16;

	private final Container container;
	private final ContainerData data;

	private IronFurnaceMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
		super(Ic2Machines.IRON_FURNACE_MENU, containerId);
		checkContainerSize(container, FURNACE_SLOTS);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		container.startOpen(inventory.player);

		addSlot(new Slot(container, IronFurnaceBlockEntity.INPUT_SLOT, ElectricMachineMenu.INPUT_X, ElectricMachineMenu.INPUT_Y,
				Slot.Section.INPUT));
		addSlot(new Slot(container, IronFurnaceBlockEntity.FUEL_SLOT, ElectricMachineMenu.LOWER_X, ElectricMachineMenu.LOWER_Y,
				Slot.Section.FUEL));
		addSlot(new Slot(container, IronFurnaceBlockEntity.OUTPUT_SLOT, ElectricMachineMenu.OUTPUT_X, ElectricMachineMenu.OUTPUT_Y,
				Slot.Section.RESULT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return false;
			}
		});
		addStandardInventorySlots(inventory, ElectricMachineMenu.INVENTORY_X, ElectricMachineMenu.INVENTORY_Y);
		addDataSlots(data);
	}

	/** Server side: the menu over a placed iron furnace. */
	public static IronFurnaceMenu server(int containerId, Inventory inventory, IronFurnaceBlockEntity furnace) {
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				IronFurnaceRule rule = furnace.rule();
				return switch (index) {
					case DATA_PROGRESS -> rule.progress();
					case DATA_FUEL_LOW -> rule.fuel() & HALF_MASK;
					case DATA_FUEL_HIGH -> rule.fuel() >>> HALF_BITS;
					case DATA_MAX_FUEL_LOW -> rule.maxFuel() & HALF_MASK;
					case DATA_MAX_FUEL_HIGH -> rule.maxFuel() >>> HALF_BITS;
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
		return new IronFurnaceMenu(containerId, inventory, furnace, data);
	}

	/** Client side: built by the menu type, over an empty container and data the server fills. */
	public static IronFurnaceMenu client(int containerId, Inventory inventory) {
		return new IronFurnaceMenu(containerId, inventory, new SimpleContainer(FURNACE_SLOTS), new SimpleContainerData(DATA_COUNT));
	}

	public int progress() {
		return data.get(DATA_PROGRESS);
	}

	public int fuel() {
		return (data.get(DATA_FUEL_LOW) & HALF_MASK) | (data.get(DATA_FUEL_HIGH) << HALF_BITS);
	}

	/** Burn ticks of the fuel item last taken. */
	public int maxFuel() {
		return (data.get(DATA_MAX_FUEL_LOW) & HALF_MASK) | (data.get(DATA_MAX_FUEL_HIGH) << HALF_BITS);
	}

	/**
	 * The flame, 0 to 1: fuel ÷ the burn ticks of the fuel last taken; with no full mark known (an
	 * old save), the fuel itself, or one operation, stands for it, as in 1.2.5.
	 */
	public float fuelLevel() {
		int fuel = fuel();
		int full = maxFuel();
		if (full <= 0) {
			full = fuel > 0 ? fuel : IronFurnaceRule.TICKS;
		}
		return Math.min(1.0F, (float) fuel / full);
	}

	/** The arrow, 0 to 1: progress ÷ the ticks of an operation. */
	public float progressLevel() {
		return Math.min(1.0F, (float) progress() / IronFurnaceRule.TICKS);
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	/** Out of the furnace: to the inventory. Into it: a fuel to the fuel slot, anything else to the input. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		if (slotIndex < FURNACE_SLOTS) {
			if (!moveItemStackTo(stack, FURNACE_SLOTS, slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else {
			int target = IronFurnaceBlockEntity.isFuel(stack) ? IronFurnaceBlockEntity.FUEL_SLOT : IronFurnaceBlockEntity.INPUT_SLOT;
			if (!moveItemStackTo(stack, target, target + 1, false)) {
				return ItemStack.EMPTY;
			}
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
