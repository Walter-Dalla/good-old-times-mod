package com.goodoldtimes.portalgun;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.redstone.Orientation;

/**
 * The checkpoint ({@code docs/modpack/portal-gun-dispositivos.md}, section "Ponto de controle"): a full
 * cube that stands on a full opaque block and goes when that block goes. Its options and its drop
 * are in {@link CheckpointBlockEntity}: the loot table is empty, since it leaves its item however it
 * is removed.
 */
public class CheckpointBlock extends BaseEntityBlock {
	private static final float HARDNESS = 0.7F;
	private static final int LIGHT = 7;
	private static final int SIGNAL = 15;

	public CheckpointBlock(Properties properties) {
		super(properties);
	}

	/** Not an opaque block, as in the original: redstone does not go through it and it does not hold another checkpoint. */
	static BlockBehaviour.Properties checkpointProperties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(HARDNESS)
				.sound(BlockSoundSets.METAL)
				.lightLevel(state -> LIGHT)
				.noOcclusion()
				.isRedstoneConductor((state, level, pos) -> false)
				.isSuffocating((state, level, pos) -> false);
	}

	/** Never placed by a click on a bottom face. */
	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		return context.getClickedFace() == Direction.DOWN ? null : defaultBlockState();
	}

	/** A checkpoint is no opaque block, so it fails this test as a support by itself. */
	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return level.getBlockState(pos.below()).isSolidRender();
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
			BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
	}

	/** Takes the options of a checkpoint beside it, then shows them to the player who placed it. */
	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CheckpointBlockEntity checkpoint) {
			checkpoint.copyNeighbour(level);
			if (placer instanceof ServerPlayer player) {
				checkpoint.openOptions(player);
			}
		}
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		FallingAbove.drop(level, pos);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, @Nullable Orientation orientation,
			boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighbor, orientation, movedByPiston);
		FallingAbove.drop(level, pos);
	}

	/** The block under it may have passed its strong signal on: that one's neighbours look again. */
	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		level.updateNeighborsAt(pos.below(), this, null);
	}

	/** Redstone dust turns toward it, as toward every device of the original's one block. */
	@Override
	protected boolean isSignalSource(BlockState state) {
		return true;
	}

	/** Only the block under it is powered; {@code direction} goes from the block that asks to this one. */
	@Override
	protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return direction == Direction.UP && level.getBlockEntity(pos) instanceof CheckpointBlockEntity checkpoint && checkpoint.isPowering()
				? SIGNAL : 0;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new CheckpointBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null
				: createTickerHelper(type, PortalGunFixtures.TEST_CHECKPOINT_BLOCK_ENTITY, CheckpointBlockEntity::serverTick);
	}
}
