package com.goodoldtimes.portalgun;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.CubeRule.Kind;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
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
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * The cube vent ({@code docs/modpack/portal-gun-dispositivos.md}, section "Dutos"): a full cube that
 * hangs under a full opaque block and goes when that block goes. Its kind, its cycle, its two cubes
 * and its drop live in {@link CubeVentBlockEntity}: it has no loot table, since it leaves its item
 * however it is removed. It has no item of its own either, but one {@link VentItem} per kind.
 */
public class CubeVentBlock extends BaseEntityBlock {
	/** Whether it looks open. */
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

	private static final float HARDNESS = 0.7F;
	private static final int LIGHT = 7;

	public CubeVentBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(OPEN, false));
	}

	/** Not an opaque block, as in the original: redstone does not go through it and nothing hangs from it. */
	static BlockBehaviour.Properties ventProperties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(HARDNESS)
				.sound(BlockSoundSets.METAL)
				.lightLevel(state -> LIGHT)
				.noOcclusion()
				.isRedstoneConductor((state, level, pos) -> false)
				.isSuffocating((state, level, pos) -> false)
				.noLootTable();
	}

	/** Hangs a vent of one kind under a full opaque block. */
	public static class VentItem extends Item {
		private final Kind kind;

		public VentItem(Kind kind, Item.Properties properties) {
			super(properties);
			this.kind = kind;
		}

		/** In the cell next to the clicked face, never a top one. */
		@Override
		public InteractionResult useOn(UseOnContext context) {
			Level level = context.getLevel();
			Direction face = context.getClickedFace();
			BlockPos cell = context.getClickedPos().relative(face);
			Player player = context.getPlayer();
			BlockState vent = PortalGunCubes.CUBE_VENT.defaultBlockState();
			if (face == Direction.UP || !level.getBlockState(cell).canBeReplaced() || !vent.canSurvive(level, cell)
					|| player != null && !player.mayUseItemAt(cell, face, context.getItemInHand())
					|| !level.isUnobstructed(vent, cell, CollisionContext.empty())) {
				return InteractionResult.FAIL;
			}
			if (level.isClientSide()) {
				return InteractionResult.SUCCESS;
			}
			if (!level.setBlock(cell, vent, Block.UPDATE_ALL) || !(level.getBlockEntity(cell) instanceof CubeVentBlockEntity placed)) {
				return InteractionResult.FAIL;
			}
			placed.setKind(kind);
			context.getItemInHand().consume(1, player);
			// Only now: sand that held the vent falls, and the vent goes with it, dropping the item of its kind.
			dropSandAbove(level, cell);
			return InteractionResult.SUCCESS;
		}
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(OPEN);
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return level.getBlockState(pos.above()).isSolidRender();
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
			BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		return direction == Direction.UP && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, @Nullable Orientation orientation,
			boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighbor, orientation, movedByPiston);
		dropSandAbove(level, pos);
	}

	/** Sand, red sand or gravel right above falls: the vent does not hold it up, as {@link PortalBlock} does not. */
	private static void dropSandAbove(Level level, BlockPos pos) {
		if (level.isClientSide()) {
			return;
		}
		BlockPos above = pos.above();
		BlockState state = level.getBlockState(above);
		if (state.is(Blocks.SAND) || state.is(Blocks.RED_SAND) || state.is(Blocks.GRAVEL)) {
			FallingBlockEntity.fall(level, above, state);
		}
	}

	/** It gives no signal, but redstone dust turns toward it, as toward every device of the original's one block. */
	@Override
	protected boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return level.getBlockEntity(pos) instanceof CubeVentBlockEntity vent ? new ItemStack(PortalGunCubes.vent(vent.kind())) : ItemStack.EMPTY;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new CubeVentBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, PortalGunCubes.CUBE_VENT_BLOCK_ENTITY, CubeVentBlockEntity::serverTick);
	}
}
