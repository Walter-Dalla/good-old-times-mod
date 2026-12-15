package com.goodoldtimes.logisticspipes;

import com.goodoldtimes.logisticspipes.logic.GhostSlots;
import com.goodoldtimes.logisticspipes.logic.GhostSlots.Ghost;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Base of the menus with ghost slots over a {@link GhostContainer}. A click on a ghost slot is
 * decided on the server by {@link GhostSlots} and never moves an item; shift-click moves nothing
 * anywhere, and on a ghost slot it only changes the count in bigger steps.
 * <p>
 * The client builds the menu over a {@code GhostContainer} of its own, of the same size and limit.
 * The stack of a ghost slot is always one item; a screen draws the number of
 * {@link #ghostCount(Slot)}, which a stack could not hold above its maximum.
 */
public abstract class GhostMenu extends AbstractContainerMenu {
	/** Distance between two slots. */
	public static final int SLOT_PITCH = 18;

	private final BlockPos pos;
	/** What stood at the position when the menu opened; null on a client that has not loaded it. */
	private final @Nullable BlockEntity blockEntity;

	protected GhostMenu(MenuType<?> type, int containerId, Inventory inventory, BlockPos pos) {
		super(type, containerId);
		this.pos = pos.immutable();
		this.blockEntity = inventory.player.level().getBlockEntity(pos);
	}

	/** The position of the block the menu belongs to. */
	public BlockPos pos() {
		return pos;
	}

	/** Adds the first {@code columns * rows} slots of the container, row by row, from the top left corner given. */
	protected void addGhostSlots(GhostContainer ghosts, int x, int y, int columns, int rows) {
		addGhostSlots(ghosts, 0, x, y, columns, rows);
	}

	/** As {@link #addGhostSlots(GhostContainer, int, int, int, int)}, starting at a later slot of the container. */
	protected void addGhostSlots(GhostContainer ghosts, int first, int x, int y, int columns, int rows) {
		for (int row = 0; row < rows; row++) {
			for (int column = 0; column < columns; column++) {
				GhostSlot slot = new GhostSlot(ghosts, first + row * columns + column, x + column * SLOT_PITCH, y + row * SLOT_PITCH);
				addSlot(slot);
				addDataSlot(slot.countData());
			}
		}
	}

	/** Adds the 27 slots of the player's inventory from the top left corner given, and the hotbar 58 pixels below it. */
	protected void addPlayerInventory(Inventory inventory, int x, int y) {
		addStandardInventorySlots(inventory, x, y);
	}

	/** The count a ghost slot shows; 0 for an empty one and for any other slot. */
	public static int ghostCount(Slot slot) {
		return slot instanceof GhostSlot ghost ? ghost.count() : 0;
	}

	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		if (slotIndex < 0 || slotIndex >= slots.size() || !(slots.get(slotIndex) instanceof GhostSlot slot)) {
			super.clicked(slotIndex, button, input, player);
			return;
		}
		boolean shift = input == ContainerInput.QUICK_MOVE;
		boolean right = button == CONTAINER_CLICK_SECONDARY;
		if (player.level().isClientSide() || !shift && input != ContainerInput.PICKUP || !right && button != CONTAINER_CLICK_PRIMARY) {
			return;
		}
		ItemStack carried = getCarried();
		slot.show(GhostSlots.click(slot.ghost(), ItemKey.of(carried), carried.getCount(), right, shift, slot.ghosts.limit()));
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		return ItemStack.EMPTY;
	}

	/**
	 * False for a ghost slot. The container screen asks this when a fast second click is released:
	 * on true it sends a gathering of that item in place of the click, and the click would be lost.
	 */
	@Override
	public boolean canTakeItemForPickAll(ItemStack carried, Slot slot) {
		return !(slot instanceof GhostSlot) && super.canTakeItemForPickAll(carried, slot);
	}

	/** Until the block entity is gone or the player too far from it. */
	@Override
	public boolean stillValid(Player player) {
		return blockEntity != null && Container.stillValidBlockEntity(blockEntity, player);
	}

	/** A slot over a {@link GhostContainer}; the usual moves neither fill nor empty it. */
	private static final class GhostSlot extends Slot {
		private final GhostContainer ghosts;

		GhostSlot(GhostContainer ghosts, int slot, int x, int y) {
			super(new SimpleContainer(0), slot, x, y, Slot.Section.CONTAINER);
			this.ghosts = ghosts;
		}

		@Nullable Ghost<ItemKey> ghost() {
			return ghosts.get(getContainerSlot());
		}

		int count() {
			Ghost<ItemKey> ghost = ghost();
			return ghost == null ? 0 : ghost.count();
		}

		void show(@Nullable Ghost<ItemKey> ghost) {
			ghosts.set(getContainerSlot(), ghost == null ? null : ghost.item(), ghost == null ? 0 : ghost.count());
		}

		/** The count for the client, which receives it after the item. */
		DataSlot countData() {
			return new DataSlot() {
				@Override
				public int get() {
					return count();
				}

				@Override
				public void set(int count) {
					Ghost<ItemKey> ghost = ghost();
					if (ghost != null) {
						ghosts.set(getContainerSlot(), ghost.item(), count);
					}
				}
			};
		}

		@Override
		public ItemStack getItem() {
			Ghost<ItemKey> ghost = ghost();
			return ghost == null ? ItemStack.EMPTY : ghost.item().stack(1);
		}

		/** What the server shows arrives here; the count stays until its own value comes, if it changed. */
		@Override
		public void set(ItemStack stack) {
			ghosts.set(getContainerSlot(), ItemKey.of(stack), Math.max(1, count()));
		}

		@Override
		public ItemStack remove(int amount) {
			return ItemStack.EMPTY;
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
