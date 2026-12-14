package com.goodoldtimes.buildcraft;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The screen slots of the builder, menu type {@code good-old-times:builder}, at the places of the
 * 3.1.5 panel: slot 0 (the template or blueprint), the 27 materials in three rows, then the 27 slots
 * of the player inventory and the 9 of the hotbar. The screen reads the needed items from the
 * builder at the opening position ({@link #builder()}), which the server keeps in sync.
 */
public class BuilderMenu extends AbstractContainerMenu {
	public static final int BUILDER_FIRST = 0;
	public static final int INVENTORY_FIRST = BUILDER_FIRST + BuilderBlockEntity.SLOTS;
	public static final int HOTBAR_FIRST = INVENTORY_FIRST + 27;
	public static final int SLOT_COUNT = HOTBAR_FIRST + 9;
	/** Slot 0, the template or blueprint. */
	public static final int TEMPLATE_X = 80;
	public static final int TEMPLATE_Y = 27;
	/** The first material slot, top left. */
	public static final int MATERIALS_X = 8;
	public static final int MATERIALS_Y = 72;
	/** Distance between two slots. */
	public static final int SLOT_PITCH = 18;
	public static final int INVENTORY_X = 8;
	public static final int INVENTORY_Y = 140;
	public static final int HOTBAR_Y = 198;

	/** The builder: on the server the one opened, on the client the one at the opening position (null if not loaded). */
	private final @Nullable BuilderBlockEntity builder;
	private final Container container;

	private BuilderMenu(int containerId, Inventory inventory, Container container, @Nullable BuilderBlockEntity builder) {
		super(BuildCraftBlueprints.builderMenu(), containerId);
		checkContainerSize(container, BuilderBlockEntity.SLOTS);
		this.builder = builder;
		this.container = container;
		addSlot(new Slot(container, BuilderBlockEntity.TEMPLATE_SLOT, TEMPLATE_X, TEMPLATE_Y, Slot.Section.INPUT));
		for (int row = 0; row < 3; row++) {
			for (int column = 0; column < 9; column++) {
				addSlot(new Slot(container, BuilderBlockEntity.TEMPLATE_SLOT + 1 + row * 9 + column, MATERIALS_X + column * SLOT_PITCH,
						MATERIALS_Y + row * SLOT_PITCH, Slot.Section.CONTAINER));
			}
		}
		addInventoryExtendedSlots(inventory, INVENTORY_X, INVENTORY_Y);
		addInventoryHotbarSlots(inventory, INVENTORY_X, HOTBAR_Y);
	}

	/** Server side: the menu over a placed builder. */
	public static BuilderMenu server(int containerId, Inventory inventory, BuilderBlockEntity builder) {
		return new BuilderMenu(containerId, inventory, builder, builder);
	}

	/** Client side: built by the menu type with the builder's position. */
	public static BuilderMenu client(int containerId, Inventory inventory, BlockPos pos) {
		BuilderBlockEntity builder = inventory.player.level().getBlockEntity(pos) instanceof BuilderBlockEntity found ? found : null;
		return new BuilderMenu(containerId, inventory, new SimpleContainer(BuilderBlockEntity.SLOTS), builder);
	}

	/** The builder, for the screen to read the needed items; null when not loaded. */
	public @Nullable BuilderBlockEntity builder() {
		return builder;
	}

	/** Shift-click: the builder's slots to the player; a template or blueprint of the player's to slot 0, anything else to the materials. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		boolean moved;
		if (slotIndex < INVENTORY_FIRST) {
			moved = moveItemStackTo(stack, INVENTORY_FIRST, SLOT_COUNT, true);
		} else if (stack.getItem() instanceof BlueprintItem) {
			moved = moveItemStackTo(stack, BUILDER_FIRST, BUILDER_FIRST + 1, false);
		} else {
			moved = moveItemStackTo(stack, BUILDER_FIRST + 1, INVENTORY_FIRST, false);
		}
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
		return container.stillValid(player);
	}
}
