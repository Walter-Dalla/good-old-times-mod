package com.goodoldtimes.redpower;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

/** The one item of every microblock: {@link RedPowerMicro#PART} says its shape and its material. */
public final class MicroItem extends Item {
	MicroItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext click) {
		return MicroPlacement.use(click);
	}

	/** The name of the shape around the one of the material's block; an unknown material shows its id. */
	@Override
	public Component getName(ItemStack stack) {
		MicroPart part = stack.get(RedPowerMicro.PART);
		if (part == null) {
			return super.getName(stack);
		}
		Block block = part.block();
		return Component.translatable("item.good-old-times.microblock." + part.shape().name(),
				block == null ? Component.literal(part.material()) : block.getName());
	}
}
