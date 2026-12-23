package com.goodoldtimes.ic2;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.crop.CropCard;
import com.goodoldtimes.ic2.crop.ScanRule;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * The cropnalyzer's screen: a seed bag slot in, a seed bag slot out and an energy slot, then the
 * player's hotbar only, as in 1.2.5. The three slots live in the cropnalyzer stack (its
 * {@link DataComponents#CONTAINER}), read when the screen opens and written back when it closes.
 * <p>
 * Each server tick, a seed bag in the input with the output free is scanned one level up for
 * {@link ScanRule#cost} drawn from the electric item of the energy slot, then moved out; a bag
 * already at the highest level moves out for free. The EU are drawn before the check, so an item
 * holding less than the cost is drained and the bag stays, as in 1.95b.
 * <p>
 * The slot positions below are where the original sheet, {@code gui/container/cropnalyzer.png}, draws
 * the slot frames.
 */
public class CropnalyzerMenu extends AbstractContainerMenu {
	public static final int INPUT = 0;
	public static final int OUTPUT = 1;
	public static final int ENERGY = 2;
	public static final int SLOTS = 3;

	public static final int INPUT_X = 8;
	public static final int OUTPUT_X = 41;
	public static final int ENERGY_X = 152;
	public static final int SLOT_Y = 7;
	public static final int HOTBAR_X = 8;
	public static final int HOTBAR_Y = 142;

	private final Container container;
	/** The cropnalyzer the screen was opened with; null on the client. */
	private final @Nullable ItemStack cropnalyzer;

	private CropnalyzerMenu(int containerId, Inventory inventory, Container container, @Nullable ItemStack cropnalyzer) {
		super(Ic2Crops.CROPNALYZER_MENU, containerId);
		checkContainerSize(container, SLOTS);
		this.container = container;
		this.cropnalyzer = cropnalyzer;
		addSlot(new Slot(container, INPUT, INPUT_X, SLOT_Y, Slot.Section.INPUT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return stack.is(Ic2Crops.CROP_SEED);
			}
		});
		addSlot(new Slot(container, OUTPUT, OUTPUT_X, SLOT_Y, Slot.Section.RESULT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return false;
			}
		});
		addSlot(new Slot(container, ENERGY, ENERGY_X, SLOT_Y, Slot.Section.FUEL) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return acceptsEnergy(stack);
			}
		});
		for (int column = 0; column < Inventory.SELECTION_SIZE; column++) {
			addSlot(new Slot(inventory, column, HOTBAR_X + column * 18, HOTBAR_Y, Slot.Section.HOTBAR) {
				@Override
				public boolean mayPickup(Player player) {
					return !getItem().is(Ic2Crops.CROPNALYZER);
				}
			});
		}
	}

	/**
	 * What the energy slot takes, as 1.95b: an electric item that gives energy, redstone or a
	 * single-use battery (the last two sit there without being drawn from).
	 */
	public static boolean acceptsEnergy(ItemStack stack) {
		return Ic2Electric.provides(stack) || stack.is(Items.REDSTONE) || stack.is(Ic2ElectricItems.SINGLE_USE_BATTERY);
	}

	/** Server side: the screen over {@code cropnalyzer}, a stack the player holds. */
	public static CropnalyzerMenu server(int containerId, Inventory inventory, ItemStack cropnalyzer) {
		SimpleContainer container = new SimpleContainer(SLOTS);
		ItemContainerContents contents = cropnalyzer.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
		contents.copyInto(container.getItems());
		return new CropnalyzerMenu(containerId, inventory, container, cropnalyzer);
	}

	/** Client side: built by the menu type over an empty container the server fills. */
	public static CropnalyzerMenu client(int containerId, Inventory inventory) {
		return new CropnalyzerMenu(containerId, inventory, new SimpleContainer(SLOTS), null);
	}

	/** The bag shown on the screen, the one in the output; null when that slot holds none. */
	public CropCard.@Nullable Seed shown() {
		ItemStack out = container.getItem(OUTPUT);
		return out.is(Ic2Crops.CROP_SEED) ? out.get(Ic2Crops.CROP_SEED_DATA) : null;
	}

	/** One step of the scan: what the cropnalyzer does each tick while open. */
	public void scan() {
		ItemStack in = container.getItem(INPUT);
		if (!container.getItem(OUTPUT).isEmpty() || !in.is(Ic2Crops.CROP_SEED)) {
			return;
		}
		CropCard.Seed seed = in.get(Ic2Crops.CROP_SEED_DATA);
		int level = seed != null ? seed.scanLevel() : 0;
		if (level >= ScanRule.MAX_LEVEL) {
			moveOut(in);
			return;
		}
		ItemStack source = container.getItem(ENERGY);
		if (!Ic2Electric.isElectric(source)) {
			return;
		}
		int cost = ScanRule.cost(level);
		int drawn = Ic2Electric.discharge(source, cost, ScanRule.SOURCE_TIER, true, false);
		if (!ScanRule.canScan(level, drawn)) {
			container.setChanged();
			return;
		}
		if (seed != null) {
			in.set(Ic2Crops.CROP_SEED_DATA,
					new CropCard.Seed(seed.species(), seed.growth(), seed.gain(), seed.resistance(), level + 1));
		}
		moveOut(in);
	}

	private void moveOut(ItemStack stack) {
		container.setItem(OUTPUT, stack);
		container.setItem(INPUT, ItemStack.EMPTY);
	}

	@Override
	public void broadcastChanges() {
		if (cropnalyzer != null) {
			scan();
		}
		super.broadcastChanges();
	}

	/** Open while the player still carries the very stack it was opened with; otherwise the screen closes. */
	@Override
	public boolean stillValid(Player player) {
		if (cropnalyzer == null) {
			return true;
		}
		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (inventory.getItem(slot) == cropnalyzer) {
				return true;
			}
		}
		return false;
	}

	/** The cropnalyzer itself stays in the hand: no click picks it up or swaps it out. */
	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		if (input == ContainerInput.SWAP && (button >= 0 && button < Inventory.SELECTION_SIZE
				&& player.getInventory().getItem(button).is(Ic2Crops.CROPNALYZER)
				|| button == Inventory.SLOT_OFFHAND && player.getOffhandItem().is(Ic2Crops.CROPNALYZER))) {
			return;
		}
		super.clicked(slotIndex, button, input, player);
	}

	/** Out of the cropnalyzer: to the hotbar. Into it: a seed bag to the input, energy to its slot. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem() || !slot.mayPickup(player)) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		if (slotIndex < SLOTS) {
			if (!moveItemStackTo(stack, SLOTS, slots.size(), false)) {
				return ItemStack.EMPTY;
			}
		} else if (stack.is(Ic2Crops.CROP_SEED)) {
			if (!moveItemStackTo(stack, INPUT, INPUT + 1, false)) {
				return ItemStack.EMPTY;
			}
		} else if (acceptsEnergy(stack)) {
			if (!moveItemStackTo(stack, ENERGY, ENERGY + 1, false)) {
				return ItemStack.EMPTY;
			}
		} else {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return moved;
	}

	/** Writes the three slots back into the cropnalyzer. */
	@Override
	public void removed(Player player) {
		super.removed(player);
		if (cropnalyzer != null) {
			if (container.isEmpty()) {
				cropnalyzer.remove(DataComponents.CONTAINER);
				return;
			}
			List<ItemStack> items = new ArrayList<>(SLOTS);
			for (int i = 0; i < SLOTS; i++) {
				items.add(container.getItem(i).copy());
			}
			cropnalyzer.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
		}
	}
}
