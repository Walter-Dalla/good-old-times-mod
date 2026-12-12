package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.energy.RedstoneMode;
import com.goodoldtimes.ic2.energy.StorageTier;

import net.minecraft.network.chat.Component;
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
 * The storage screen's slots: the upper slot (index 0), the lower slot (1), then the 27 slots
 * of the player inventory and the 9 of the hotbar. Four data slots carry the energy in two
 * 16-bit halves (a 16-bit channel could not hold 10000000), the redstone mode and the tier.
 * Button 0 moves to the next redstone mode.
 */
public class EuStorageMenu extends AbstractContainerMenu {
	/** Clicked through {@code clickMenuButton}: the next redstone mode. */
	public static final int BUTTON_NEXT_MODE = 0;
	private static final int STORAGE_SLOTS = 2;
	private static final int DATA_ENERGY_LOW = 0;
	private static final int DATA_ENERGY_HIGH = 1;
	private static final int DATA_MODE = 2;
	private static final int DATA_TIER = 3;
	private static final int DATA_COUNT = 4;
	private static final int HALF_MASK = 0xFFFF;
	private static final int HALF_BITS = 16;

	private final Container container;
	private final ContainerData data;
	/** The block entity behind the menu; null on the client. */
	private final @Nullable EuStorageBlockEntity storage;

	private EuStorageMenu(int containerId, Inventory inventory, Container container, ContainerData data,
			@Nullable EuStorageBlockEntity storage) {
		super(Ic2.EU_STORAGE_MENU, containerId);
		checkContainerSize(container, STORAGE_SLOTS);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		this.storage = storage;
		container.startOpen(inventory.player);

		addSlot(new Slot(container, EuStorageBlockEntity.CHARGE_SLOT, 56, 17, Slot.Section.FUEL) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return EuStorageBlockEntity.acceptsInSlot(tier(), EuStorageBlockEntity.CHARGE_SLOT, stack);
			}
		});
		addSlot(new Slot(container, EuStorageBlockEntity.DISCHARGE_SLOT, 56, 53, Slot.Section.FUEL) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return EuStorageBlockEntity.acceptsInSlot(tier(), EuStorageBlockEntity.DISCHARGE_SLOT, stack);
			}
		});
		addStandardInventorySlots(inventory, 8, 84);
		addDataSlots(data);
	}

	/** Server side: the menu over a placed storage block. */
	public static EuStorageMenu server(int containerId, Inventory inventory, EuStorageBlockEntity storage) {
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case DATA_ENERGY_LOW -> storage.buffer().energy() & HALF_MASK;
					case DATA_ENERGY_HIGH -> storage.buffer().energy() >>> HALF_BITS;
					case DATA_MODE -> storage.buffer().mode().ordinal();
					case DATA_TIER -> storage.buffer().tier().ordinal();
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
		return new EuStorageMenu(containerId, inventory, storage, data, storage);
	}

	/** Client side: built by the menu type, over an empty container and data the server fills. */
	public static EuStorageMenu client(int containerId, Inventory inventory) {
		return new EuStorageMenu(containerId, inventory, new SimpleContainer(STORAGE_SLOTS), new SimpleContainerData(DATA_COUNT), null);
	}

	/** The stored energy, put back together from its two halves. */
	public int energy() {
		return (data.get(DATA_ENERGY_LOW) & HALF_MASK) | (data.get(DATA_ENERGY_HIGH) << HALF_BITS);
	}

	public RedstoneMode mode() {
		RedstoneMode[] modes = RedstoneMode.values();
		int index = data.get(DATA_MODE);
		return index >= 0 && index < modes.length ? modes[index] : RedstoneMode.NOTHING;
	}

	public StorageTier tier() {
		StorageTier[] tiers = StorageTier.values();
		int index = data.get(DATA_TIER);
		return index >= 0 && index < tiers.length ? tiers[index] : StorageTier.BATBOX;
	}

	@Override
	public boolean clickMenuButton(Player player, int buttonId) {
		if (buttonId != BUTTON_NEXT_MODE) {
			return false;
		}
		if (storage != null) {
			RedstoneMode next = storage.buffer().mode().next();
			storage.buffer().setMode(next);
			storage.setChanged();
			player.sendSystemMessage(Component.translatable(modeMessageKey(next)));
		}
		return true;
	}

	/** {@code message.good-old-times.eu_storage.mode.<0…5>}. */
	public static String modeMessageKey(RedstoneMode mode) {
		return "message.good-old-times.eu_storage.mode." + mode.ordinal();
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		if (slotIndex < STORAGE_SLOTS) {
			if (!moveItemStackTo(stack, STORAGE_SLOTS, slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (!moveIntoStorage(stack)) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return moved;
	}

	/** An electric item goes to the upper slot first when it fits there, then to the lower slot. */
	private boolean moveIntoStorage(ItemStack stack) {
		StorageTier tier = tier();
		if (EuStorageBlockEntity.acceptsInSlot(tier, EuStorageBlockEntity.CHARGE_SLOT, stack)
				&& moveItemStackTo(stack, EuStorageBlockEntity.CHARGE_SLOT, EuStorageBlockEntity.CHARGE_SLOT + 1, false)) {
			return true;
		}
		return EuStorageBlockEntity.acceptsInSlot(tier, EuStorageBlockEntity.DISCHARGE_SLOT, stack)
				&& moveItemStackTo(stack, EuStorageBlockEntity.DISCHARGE_SLOT, EuStorageBlockEntity.DISCHARGE_SLOT + 1, false);
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		container.stopOpen(player);
	}
}
