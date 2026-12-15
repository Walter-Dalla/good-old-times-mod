package com.goodoldtimes.redpower;

import com.goodoldtimes.redpower.world.PaintRule;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A can of paint of one colour: used in the hand or in the crafting grid, it paints one dry brush and
 * loses a use, and after its last it is the empty can.
 */
public class PaintCanItem extends CraftToolItem {
	private final DyeColor colour;

	public PaintCanItem(Item.Properties properties, DyeColor colour) {
		super(properties, PaintRule.CAN_USES);
		this.colour = colour;
	}

	@Override
	protected ItemStack spent() {
		return new ItemStack(RedPowerPaint.PAINT_CAN);
	}

	/** Paints the first single dry brush of the hotbar; without one nothing happens. The arm does not swing. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		Inventory inventory = player.getInventory();
		int slot = PaintRule.hotbarSlotOfDryBrush(inventory.getNonEquipmentItems().stream()
				.map(stack -> new PaintRule.Slot(stack.is(RedPowerPaint.PAINT_BRUSH), stack.getCount())).toList());
		if (slot == PaintRule.NO_SLOT) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.CONSUME;
		}
		inventory.setItem(slot, new ItemStack(RedPowerPaint.paintBrushes().get(colour)));
		ItemStack can = player.getItemInHand(hand);
		return InteractionResult.CONSUME.heldItemTransformedTo(player.hasInfiniteMaterials() ? can : afterUse(can));
	}
}
