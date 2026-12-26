package com.goodoldtimes.redpower;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

/** A floppy disk of the computer, blank or with the system: what a program called it is its name. */
public class DiskItem extends Item {
	public DiskItem(Properties properties) {
		super(properties);
	}

	/** An empty label counts, as in the original: the disk shows no name. */
	@Override
	public Component getName(ItemStack stack) {
		String label = stack.get(RedPowerDisks.LABEL);
		return label == null ? super.getName(stack) : Component.literal(label);
	}

	/** Goes into a drive for a sneaking player too, whose click the game does not show to the block. */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		return DiskDriveBlock.insert(context.getLevel(), context.getClickedPos(), context.getPlayer(), context.getHand(), context.getItemInHand())
				? InteractionResult.SUCCESS : InteractionResult.PASS;
	}
}
