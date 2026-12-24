package com.goodoldtimes.forestry;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * The menu of a hand tool that reads bees for honey: a honey slot, the slot of the bee to read and the slots of the
 * bees already read. The honey stays in the tool (its {@link DataComponents#CONTAINER}, written at every change);
 * the bees are thrown on the ground when the screen closes, as in 1.2.5.
 */
abstract class HoneyToolMenu extends AbstractContainerMenu {
	public static final int HONEY = 0;
	/** The bee to read. */
	public static final int SPECIMEN = 1;
	/** The first slot of the bees already read. */
	public static final int READ = 2;
	private static final int HONEY_Y = 8;
	private static final int SPECIMEN_Y = 32;
	private static final int READ_Y = 75;
	private static final int SLOT_SIDE = 18;

	private final Inventory inventory;
	private final Container container;
	/** The tool the screen was opened with; null on the client. */
	private final @Nullable ItemStack tool;
	/** The inventory slot of the tool. */
	private final int toolSlot;

	/**
	 * Server side: the menu over the tool in {@code hand}.
	 *
	 * @param read how many slots there are for bees already read
	 * @param slotsX the column of the tool's slots
	 */
	protected HoneyToolMenu(MenuType<?> type, int containerId, Inventory inventory, InteractionHand hand, int read, int slotsX,
			int inventoryX, int inventoryY) {
		super(type, containerId);
		this.inventory = inventory;
		ItemStack held = inventory.player.getItemInHand(hand);
		tool = held;
		toolSlot = inventorySlot(inventory, hand);
		SimpleContainer slots = new SimpleContainer(READ + read) {
			@Override
			public void setChanged() {
				super.setChanged();
				saveHoney(held, getItem(HONEY));
			}
		};
		slots.setItem(HONEY, held.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyOne());
		container = slots;
		addSlots(read, slotsX, inventoryX, inventoryY);
	}

	/** Client side: the menu over empty slots the server fills. The tool is in the main hand unless something else is. */
	protected HoneyToolMenu(MenuType<?> type, int containerId, Inventory inventory, Item kind, int read, int slotsX, int inventoryX,
			int inventoryY) {
		super(type, containerId);
		this.inventory = inventory;
		tool = null;
		toolSlot = inventorySlot(inventory, inventory.player.getMainHandItem().is(kind) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
		container = new SimpleContainer(READ + read);
		addSlots(read, slotsX, inventoryX, inventoryY);
	}

	private static int inventorySlot(Inventory inventory, InteractionHand hand) {
		return hand == InteractionHand.MAIN_HAND ? inventory.getSelectedSlot() : Inventory.SLOT_OFFHAND;
	}

	private void addSlots(int read, int slotsX, int inventoryX, int inventoryY) {
		addSlot(new Slot(container, HONEY, slotsX, HONEY_Y, Slot.Section.FUEL) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return isHoney(stack);
			}
		});
		addSlot(new BeeSlot(container, SPECIMEN, slotsX, SPECIMEN_Y, Slot.Section.INPUT));
		for (int slot = 0; slot < read; slot++) {
			addSlot(new BeeSlot(container, READ + slot, slotsX, READ_Y + slot * SLOT_SIDE, Slot.Section.RESULT));
		}
		addStandardInventorySlots(inventory, inventoryX, inventoryY);
	}

	/** Takes bees only. */
	private static final class BeeSlot extends Slot {
		private BeeSlot(Container container, int slot, int x, int y, Section section) {
			super(container, slot, x, y, section);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return stack.is(ForestryBees.BEES);
		}
	}

	/** What pays for a bee: any of the three drops, which were one item in 1.2.5, or the honeydew. */
	public static boolean isHoney(ItemStack stack) {
		return stack.is(ForestryBeeProducts.HONEY_DROP) || stack.is(ForestryBeeProducts.CHARGED_DROP)
				|| stack.is(ForestryBeeProducts.OMEGA_DROP) || stack.is(ForestryBeeProducts.HONEYDEW);
	}

	private static void saveHoney(ItemStack tool, ItemStack honey) {
		if (honey.isEmpty()) {
			tool.remove(DataComponents.CONTAINER);
		} else {
			tool.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(honey.copy())));
		}
	}

	/** The tool the screen was opened with; null on the client. */
	protected final @Nullable ItemStack tool() {
		return tool;
	}

	/** The bee in a slot of the tool, or null when it holds none. */
	protected final @Nullable BeeData bee(int slot) {
		return container.getItem(slot).get(ForestryBees.BEE);
	}

	/** Uses one honey up; false if there is none. */
	protected final boolean spendHoney() {
		if (!isHoney(container.getItem(HONEY))) {
			return false;
		}
		container.removeItem(HONEY, 1);
		return true;
	}

	/** Moves the bee to read to the first slot of the bees read. */
	protected final void moveSpecimen() {
		container.setItem(READ, container.removeItemNoUpdate(SPECIMEN));
	}

	/** Server side: reads the bee of {@link #SPECIMEN} if it can. Called after every click and every tick. */
	protected abstract void read();

	@Override
	public void broadcastChanges() {
		if (tool != null) {
			read();
		}
		super.broadcastChanges();
	}

	/** Open while the tool stays where it was when the screen opened. */
	@Override
	public boolean stillValid(Player player) {
		return tool == null || inventory.getItem(toolSlot) == tool;
	}

	/** The tool itself stays in its slot: no click picks it up, drops it or swaps it out. */
	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		boolean onTool = slotIndex >= 0 && slotIndex < slots.size() && slots.get(slotIndex).container == inventory
				&& slots.get(slotIndex).getContainerSlot() == toolSlot;
		if (onTool || input == ContainerInput.SWAP && button == toolSlot) {
			return;
		}
		super.clicked(slotIndex, button, input, player);
	}

	/** Out of the tool: to the inventory, from its end. Into it: to the first slot that takes the item. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		int toolSlots = container.getContainerSize();
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		if (slotIndex < toolSlots ? !moveItemStackTo(stack, toolSlots, slots.size(), true) : !moveItemStackTo(stack, 0, toolSlots, false)) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return moved;
	}

	/** Each bee leaves its slot before it is thrown, so closing twice throws it once. */
	@Override
	public void removed(Player player) {
		super.removed(player);
		if (tool == null) {
			return;
		}
		for (int slot = SPECIMEN; slot < container.getContainerSize(); slot++) {
			ItemStack bee = container.removeItemNoUpdate(slot);
			if (!bee.isEmpty()) {
				player.drop(bee, false, Prediction.SERVER_ONLY);
			}
		}
	}
}
