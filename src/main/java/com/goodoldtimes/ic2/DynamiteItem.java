package com.goodoldtimes.ic2;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Dynamite and sticky dynamite in the hand ({@code docs/modpack/industrialcraft-2-explosivos.md}
 * § Dinamite). Used on a block, plain dynamite stands a stick next to the face clicked (only in
 * air and next to a solid block) and is never thrown; sticky dynamite is always thrown. Used in
 * the air, both are thrown as a {@link DynamiteEntity}.
 */
public class DynamiteItem extends Item {
	private final boolean sticky;

	public DynamiteItem(boolean sticky, Properties properties) {
		super(properties);
		this.sticky = sticky;
	}

	public boolean sticky() {
		return sticky;
	}

	/**
	 * Plain dynamite on a block: a stick in the air block beside the face clicked, leaning on the
	 * first solid neighbour (below, west, east, north, south), as 1.95b places it; one item used.
	 */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (sticky) {
			return InteractionResult.PASS;
		}
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
		Direction support = DynamiteBlock.firstSupport(level, pos);
		if (!level.isClientSide() && level.getBlockState(pos).isAir() && support != null) {
			level.setBlock(pos, Ic2Explosives.DYNAMITE_BLOCK.defaultBlockState().setValue(DynamiteBlock.SUPPORT, support), Block.UPDATE_ALL);
			context.getItemInHand().consume(1, context.getPlayer());
		}
		return InteractionResult.SUCCESS;
	}

	/** Thrown along the look, with the bow sound; one item used outside creative mode. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.5F,
				0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
		if (!level.isClientSide()) {
			level.addFreshEntity(DynamiteEntity.thrown(level, player, sticky));
		}
		stack.consume(1, player);
		return InteractionResult.SUCCESS;
	}
}
