package com.goodoldtimes.forestry;

import java.util.List;

import com.goodoldtimes.forestry.storage.InfuserRule;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The slots of an open infuser, those of {@link InfuserRule}, then the player's. They belong to the screen and not
 * to the infuser: whatever is in them drops when it closes.
 */
public final class InfuserMenu extends AbstractContainerMenu {
	private static final int DRINK_X = 152;
	private static final int DRINK_Y = 12;
	private static final int RESULT_Y = 72;
	private static final int INGREDIENT_X = 12;
	/** The first ingredient slot; the others are below it. */
	public static final int INGREDIENT_Y = 12;
	/** From one ingredient slot to the next. */
	public static final int INGREDIENT_STEP = 20;
	private static final int INVENTORY_X = 8;
	private static final int INVENTORY_Y = 103;

	private final Container contents;

	private InfuserMenu(int containerId, Inventory inventory, Container contents) {
		super(ForestryGear.INFUSER_MENU, containerId);
		this.contents = contents;
		addSlot(new Slot(contents, InfuserRule.DRINK_SLOT, DRINK_X, DRINK_Y, Slot.Section.CONTAINER) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return stack.is(ForestryGear.SHORT_MEAD);
			}
		});
		// As in the original, any mead may be put here by hand, and then nothing is infused.
		addSlot(new Slot(contents, InfuserRule.RESULT_SLOT, DRINK_X, RESULT_Y, Slot.Section.CONTAINER) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return stack.is(ForestryGear.SHORT_MEAD) || stack.is(ForestryGear.CURATIVE_MEAD);
			}
		});
		for (int slot = InfuserRule.FIRST_INGREDIENT; slot < InfuserRule.SLOTS; slot++) {
			addSlot(new Slot(contents, slot, INGREDIENT_X, INGREDIENT_Y + (slot - InfuserRule.FIRST_INGREDIENT) * INGREDIENT_STEP,
					Slot.Section.CONTAINER));
		}
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
	}

	/** Client side: empty slots the server fills. */
	static InfuserMenu client(int containerId, Inventory inventory) {
		return new InfuserMenu(containerId, inventory, new SimpleContainer(InfuserRule.SLOTS));
	}

	static InfuserMenu server(int containerId, Inventory inventory) {
		return new InfuserMenu(containerId, inventory, new Contents());
	}

	/** The id of what a slot of the infuser holds, as {@link InfuserRule} reads it. */
	public String item(int slot) {
		return id(contents.getItem(slot));
	}

	private static String id(ItemStack stack) {
		return stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	/** Infuses at every change. */
	private static final class Contents extends SimpleContainer {
		Contents() {
			super(InfuserRule.SLOTS);
		}

		@Override
		public void setChanged() {
			super.setChanged();
			List<String> slots = getItems().stream().map(InfuserMenu::id).toList();
			InfuserRule.Infusion infusion = InfuserRule.infuse(slots);
			if (infusion == null) {
				return;
			}
			ItemStack drink = getItem(InfuserRule.DRINK_SLOT);
			ItemStack result = drink.transmuteCopy(ForestryGear.CURATIVE_MEAD, 1);
			result.set(ForestryGear.ANTIDOTE, infusion.antidote());
			infusion.used().forEach(slot -> getItem(slot).shrink(1));
			drink.shrink(1);
			setItem(InfuserRule.RESULT_SLOT, result);
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}

	/** Out of the infuser: to the inventory from its end. Into it: the first slot that takes the stack. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		boolean any = slotIndex < InfuserRule.SLOTS ? moveItemStackTo(stack, InfuserRule.SLOTS, slots.size(), true)
				: moveItemStackTo(stack, 0, InfuserRule.SLOTS, false);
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

	@Override
	public void removed(Player player) {
		super.removed(player);
		if (player.level().isClientSide()) {
			return;
		}
		for (int slot = 0; slot < contents.getContainerSize(); slot++) {
			ItemStack stack = contents.removeItemNoUpdate(slot);
			if (!stack.isEmpty()) {
				player.drop(stack, false, Prediction.SERVER_ONLY);
			}
		}
	}
}
