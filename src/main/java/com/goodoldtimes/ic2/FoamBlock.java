package com.goodoldtimes.ic2;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * IndustrialCraft 2's construction foam: soft, walk-through, it hardens into a
 * {@link FoamWallBlock} at random in proportion to the light, or at once with sand. Spec:
 * {@code docs/modpack/industrialcraft-2-espuma.md}.
 */
public class FoamBlock extends Block {
	/** Ticks between two hardening tries once a random tick failed. */
	static final int RETRY_DELAY = 500;
	/** Each light level gives this many chances in {@link #HARDEN_ODDS} per try. */
	static final int LIGHT_WEIGHT = 6;
	static final int HARDEN_ODDS = 1000;

	public FoamBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	/** Whether foam may be put where {@code state} is: air, fire or a fluid. */
	public static boolean canReplace(BlockState state) {
		return state.isAir() || state.is(BlockTags.FIRE) || state.liquid();
	}

	/** A normal cube for what rests on it (a torch, a lever), as in 1.95b, though nothing collides with it. */
	@Override
	protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
		return Shapes.block();
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		tryToHarden(level, pos, random);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		tryToHarden(level, pos, random);
	}

	/** Hardens when light x 6 reaches a draw from 0 to 999; otherwise tries again in {@link #RETRY_DELAY} ticks. */
	private void tryToHarden(ServerLevel level, BlockPos pos, RandomSource random) {
		if (level.getMaxLocalRawBrightness(pos) * LIGHT_WEIGHT >= random.nextInt(HARDEN_ODDS)) {
			harden(level, pos);
		} else {
			level.scheduleTick(pos, this, RETRY_DELAY);
		}
	}

	private static void harden(Level level, BlockPos pos) {
		level.setBlock(pos, Ic2Foam.CONSTRUCTION_FOAM_WALL.defaultBlockState(), Block.UPDATE_ALL);
	}

	/** Sand in hand hardens the foam at once and takes one sand. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit) {
		if (!stack.is(Items.SAND)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (!level.isClientSide()) {
			harden(level, pos);
			if (!player.hasInfiniteMaterials()) {
				stack.shrink(1);
			}
		}
		return InteractionResult.SUCCESS;
	}
}
