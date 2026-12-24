package com.goodoldtimes.forestry;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * The screen slots of an open backpack or apiarist's bag: its own, which take only what its kind stores, then
 * the 27 of the player's inventory and the 9 of the hotbar. The bag shows a page at a time ({@link BeePages}).
 * <p>
 * Every change is written to the backpack's stack at once, so the stack is right however the screen closes.
 * The backpack cannot be moved from here, and the screen closes when its stack is no longer where it was or
 * something else wrote its contents.
 */
public final class BackpackMenu extends AbstractContainerMenu {
	/** Where the slots of one size of backpack go. The hotbar is 58 below the inventory. */
	private record Layout(int columns, int rows, int x, int y, int inventoryX, int inventoryY) {
		private static final Layout TIER_1 = new Layout(5, 3, 44, 19, 8, 84);
		private static final Layout TIER_2 = new Layout(9, 5, 8, 8, 8, 109);
		private static final Layout BEES = new Layout(5, 5, 100, 21, 18, 120);

		static Layout of(BackpackItem type) {
			return switch (type.slots()) {
				case BackpackItem.TIER_1_SLOTS -> TIER_1;
				case BackpackItem.TIER_2_SLOTS -> TIER_2;
				default -> BEES;
			};
		}

		int slots() {
			return columns * rows;
		}
	}

	/** What the client needs to know: the backpack and the slot of the player's inventory it is in. */
	public record Opening(BackpackItem type, int slot) {
		static final StreamCodec<RegistryFriendlyByteBuf, Opening> STREAM_CODEC = StreamCodec.composite(
				ByteBufCodecs.registry(Registries.ITEM).map(item -> (BackpackItem) item, type -> type), Opening::type,
				ByteBufCodecs.VAR_INT, Opening::slot,
				Opening::new);
	}

	private static final int SLOT_SIZE = 18;

	private final Opening opening;
	/** The open backpack; null on the client. */
	private final @Nullable ItemStack backpack;
	/** All it holds; on the client, only the slots shown. */
	private final Container contents;
	/** Null but for the apiarist's bag. */
	private final @Nullable BeePages pages;
	private final int shown;
	/** The contents as this menu last read or wrote them; anything else in the stack is someone else's. */
	private @Nullable ItemContainerContents written;

	/** Client side: built by the menu type over empty slots the server fills. */
	static BackpackMenu client(int containerId, Inventory inventory, Opening opening) {
		return new BackpackMenu(containerId, inventory, opening, null);
	}

	private BackpackMenu(int containerId, Inventory inventory, Opening opening, @Nullable ItemStack backpack) {
		super(ForestryBackpacks.MENU, containerId);
		this.opening = opening;
		this.backpack = backpack;
		Layout layout = Layout.of(opening.type);
		shown = layout.slots();
		boolean paged = layout == Layout.BEES;
		if (backpack == null) {
			pages = paged ? new BeePages() : null;
			contents = paged ? pages.view() : new SimpleContainer(shown);
		} else {
			contents = new StackContents(backpack);
			pages = paged ? new BeePages(contents, (ServerLevel) inventory.player.level()) : null;
		}
		Container view = pages == null ? contents : pages.view();
		for (int slot = 0; slot < shown; slot++) {
			addSlot(new Slot(view, slot, layout.x + slot % layout.columns * SLOT_SIZE, layout.y + slot / layout.columns * SLOT_SIZE,
					Slot.Section.CONTAINER) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return opening.type.kind().accepts(stack);
				}
			});
		}
		addStandardInventorySlots(inventory, layout.inventoryX, layout.inventoryY);
		if (pages != null) {
			addDataSlots(pages.data());
		}
	}

	/** Opens the backpack in the player's hand. */
	static void open(ServerPlayer player, InteractionHand hand) {
		ItemStack backpack = player.getItemInHand(hand);
		Opening opening = new Opening((BackpackItem) backpack.getItem(),
				hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND);
		player.openMenu(new ExtendedMenuProvider<Opening>() {
			@Override
			public Opening getScreenOpeningData(ServerPlayer opener) {
				return opening;
			}

			@Override
			public Component getDisplayName() {
				return backpack.getHoverName();
			}

			@Override
			public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
				return new BackpackMenu(containerId, inventory, opening, backpack);
			}
		});
	}

	/** The contents of the stack, written back at every change. */
	private final class StackContents extends SimpleContainer {
		StackContents(ItemStack backpack) {
			super(BackpackContents.read(backpack).toArray(ItemStack[]::new));
			written = backpack.get(DataComponents.CONTAINER);
		}

		@Override
		public void setChanged() {
			super.setChanged();
			BackpackContents.write(backpack, getItems());
			written = backpack.get(DataComponents.CONTAINER);
		}
	}

	/** The backpack that is open. */
	public BackpackItem type() {
		return opening.type;
	}

	/** The pages of the apiarist's bag; null for any other. */
	public @Nullable BeePages pages() {
		return pages;
	}

	@Override
	public boolean stillValid(Player player) {
		return backpack == null
				|| player.getInventory().getItem(opening.slot) == backpack && backpack.get(DataComponents.CONTAINER) == written;
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		return pages != null && pages.click(button);
	}

	/** No click takes the open backpack from its slot, a number key over another slot included. */
	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		boolean onBackpack = isValidSlotIndex(slotIndex) && slotIndex >= 0 && slots.get(slotIndex).container == player.getInventory()
				&& slots.get(slotIndex).getContainerSlot() == opening.slot;
		if (onBackpack || input == ContainerInput.SWAP && button == opening.slot) {
			return;
		}
		super.clicked(slotIndex, button, input, player);
	}

	/** Out of the backpack: to the inventory from its end. Into it: only what it stores, on the page that is open. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		boolean any = slotIndex < shown ? moveItemStackTo(stack, shown, slots.size(), true)
				: opening.type.kind().accepts(stack) && moveItemStackTo(stack, 0, shown, false);
		if (!any) {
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
	 * What the backpack no longer stores drops, unless the backpack itself is gone or the player is leaving the
	 * server: the player is saved before the screen closes, so what dropped now would also be in the save.
	 */
	@Override
	public void removed(Player player) {
		super.removed(player);
		if (backpack == null || !stillValid(player) || player instanceof ServerPlayer leaving && leaving.hasDisconnected()) {
			return;
		}
		for (int slot = 0; slot < contents.getContainerSize(); slot++) {
			ItemStack stack = contents.getItem(slot);
			if (!stack.isEmpty() && !opening.type.kind().accepts(stack)) {
				contents.setItem(slot, ItemStack.EMPTY);
				player.drop(stack, false, Prediction.SERVER_ONLY);
			}
		}
	}
}
