package com.goodoldtimes.buildcraft;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.factory.RefineryRecipe;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The screen slots of the refinery, menu type {@code good-old-times:refinery}, on a panel 176 x
 * 208: the two filter slots ({@link #FILTER1_SLOT}, {@link #FILTER2_SLOT}), the slot showing what
 * the two filters would make ({@link #RESULT_SLOT}), then the 27 slots of the player inventory and
 * the 9 of the hotbar.
 * <p>
 * The three first slots are ghosts, decided here on the server: a click on a filter slot with a
 * container holding a fluid on the cursor sets that filter to the fluid and leaves the cursor as it
 * is; any other click on it clears the filter. A filter shows as its fluid's bucket, the result slot
 * as the bucket of the recipe's result, or nothing when no recipe matches the filters.
 */
public class RefineryMenu extends AbstractContainerMenu {
	public static final int FILTER1_SLOT = 0;
	public static final int FILTER2_SLOT = 1;
	public static final int RESULT_SLOT = 2;
	public static final int INVENTORY_FIRST = 3;
	public static final int HOTBAR_FIRST = INVENTORY_FIRST + 27;
	public static final int SLOT_COUNT = HOTBAR_FIRST + 9;
	public static final int FILTER1_X = 38;
	public static final int FILTER2_X = 126;
	public static final int RESULT_X = 82;
	/** The row of the three ghost slots. */
	public static final int GHOST_Y = 54;
	public static final int INVENTORY_X = 8;
	public static final int INVENTORY_Y = 123;
	public static final int HOTBAR_Y = 181;
	/** Units of each filter's fluid the result slot's recipe is looked up with, as the original's screen. */
	private static final int LOOKUP_AMOUNT = 1000;

	/** The refinery on the server; null on the client, where the server sends the ghost slots. */
	private final @Nullable RefineryBlockEntity refinery;
	private final Container ghosts = new SimpleContainer(INVENTORY_FIRST);

	private RefineryMenu(int containerId, Inventory inventory, @Nullable RefineryBlockEntity refinery) {
		super(BuildCraftFactoryMachines.refineryMenu(), containerId);
		this.refinery = refinery;
		addSlot(new GhostSlot(ghosts, FILTER1_SLOT, FILTER1_X, GHOST_Y));
		addSlot(new GhostSlot(ghosts, FILTER2_SLOT, FILTER2_X, GHOST_Y));
		addSlot(new GhostSlot(ghosts, RESULT_SLOT, RESULT_X, GHOST_Y));
		addInventoryExtendedSlots(inventory, INVENTORY_X, INVENTORY_Y);
		addInventoryHotbarSlots(inventory, INVENTORY_X, HOTBAR_Y);
		refreshGhosts();
	}

	/** Server side: the menu over a placed refinery. */
	public static RefineryMenu server(int containerId, Inventory inventory, RefineryBlockEntity refinery) {
		return new RefineryMenu(containerId, inventory, refinery);
	}

	/** Client side: built by the menu type, over empty ghost slots the server fills. */
	public static RefineryMenu client(int containerId, Inventory inventory) {
		return new RefineryMenu(containerId, inventory, null);
	}

	/** Shows the refinery's filters and what they would make (server side). */
	private void refreshGhosts() {
		if (refinery == null) {
			return;
		}
		FluidVariant first = refinery.rule().filter(0);
		FluidVariant second = refinery.rule().filter(1);
		ghosts.setItem(FILTER1_SLOT, bucket(first));
		ghosts.setItem(FILTER2_SLOT, bucket(second));
		RefineryRecipe<FluidVariant> recipe = RefineryRecipe.find(RefineryBlockEntity.RECIPES, first, LOOKUP_AMOUNT, second, LOOKUP_AMOUNT);
		ghosts.setItem(RESULT_SLOT, recipe == null ? ItemStack.EMPTY : bucket(recipe.result()));
	}

	/** The bucket of {@code fluid}; nothing for no fluid or a fluid with no bucket. */
	private static ItemStack bucket(@Nullable FluidVariant fluid) {
		if (fluid == null || fluid.isBlank()) {
			return ItemStack.EMPTY;
		}
		return new ItemStack(BuiltInRegistries.ITEM.getValue(fluid.getFluid().getBucket()));
	}

	/** The fluid the stack holds, or null when it holds none. */
	private static @Nullable FluidVariant heldFluid(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		Storage<FluidVariant> storage = FluidStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
		return storage == null ? null : StorageUtil.findStoredResource(storage);
	}

	/** A click on a filter slot sets or clears that filter; the result slot takes no click; any other slot works as usual. */
	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		if (slotIndex >= 0 && slotIndex < INVENTORY_FIRST) {
			if (slotIndex != RESULT_SLOT && input == ContainerInput.PICKUP && refinery != null) {
				refinery.setFilter(slotIndex, heldFluid(getCarried()));
				refreshGhosts();
				broadcastChanges();
			}
			return;
		}
		super.clicked(slotIndex, button, input, player);
	}

	@Override
	public void broadcastChanges() {
		refreshGhosts();
		super.broadcastChanges();
	}

	/** Shift-click: the inventory rows to the hotbar and the hotbar to the rows; the ghost slots move nothing. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		if (slotIndex < INVENTORY_FIRST) {
			return ItemStack.EMPTY;
		}
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		boolean moved = slotIndex < HOTBAR_FIRST
				? moveItemStackTo(stack, HOTBAR_FIRST, SLOT_COUNT, false)
				: moveItemStackTo(stack, INVENTORY_FIRST, HOTBAR_FIRST, false);
		if (!moved) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		if (stack.getCount() == before.getCount()) {
			return ItemStack.EMPTY;
		}
		slot.onTake(player, stack);
		return before;
	}

	@Override
	public boolean stillValid(Player player) {
		return refinery == null || Container.stillValidBlockEntity(refinery, player);
	}

	/** A ghost slot: nothing is placed in it or taken from it by the usual moves. */
	private static final class GhostSlot extends Slot {
		GhostSlot(Container container, int index, int x, int y) {
			super(container, index, x, y, Slot.Section.CONTAINER);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}

		@Override
		public boolean mayPickup(Player player) {
			return false;
		}
	}
}
