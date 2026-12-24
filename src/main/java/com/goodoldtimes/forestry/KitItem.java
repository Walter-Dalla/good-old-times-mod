package com.goodoldtimes.forestry;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A tool in its box, 24 to a stack. Used in the hand, one kit of the stack opens and its tool drops at the player. */
public final class KitItem extends Item {
	private static final int STACK = 24;
	/** From the feet of an item on the ground to its middle, which the original put at the player's eyes. */
	private static final double HALF_ITEM = 0.125;

	private final Item tool;

	public KitItem(Properties properties, Item tool) {
		super(properties.stacksTo(STACK));
		this.tool = tool;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level instanceof ServerLevel server) {
			dropAt(server, player, new ItemStack(tool));
		}
		player.getItemInHand(hand).consume(1, player);
		return InteractionResult.SUCCESS;
	}

	/** Lets {@code stack} fall from the eyes of {@code holder}, who may pick it up at once. */
	static void dropAt(ServerLevel level, LivingEntity holder, ItemStack stack) {
		level.addFreshEntity(new ItemEntity(level, holder.getX(), holder.getEyeY() - HALF_ITEM, holder.getZ(), stack));
	}
}
