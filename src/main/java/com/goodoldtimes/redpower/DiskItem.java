package com.goodoldtimes.redpower;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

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
}
