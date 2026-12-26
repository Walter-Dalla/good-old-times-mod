package com.goodoldtimes.redpower;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A backplane: a plate in the row behind the processor that holds one memory module or none. It looks where the
 * processor of its row looks, so the row goes on out of its back ({@code ItemBackplane.java}, {@code TileBackplane.java},
 * {@code TileRAM.java}).
 */
public class BackplaneBlock extends BaseEntityBlock {
	/** The side of the processor. */
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	/** Whether it holds a memory module. */
	public static final BooleanProperty MODULE = BooleanProperty.create("module");
	/** The most backplanes a row may have. */
	public static final int LONGEST_ROW = 7;

	/** The same for every tool and for the hand: ten ticks. */
	private static final float DESTROY_PROGRESS = 0.1F;
	private static final VoxelShape PLATE = Block.box(0, 0, 0, 16, 2, 16);
	/** The backs that a new backplane tries, in the order of the original. */
	private static final Direction[] BACKS = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};

	/** The memory module: goes into an empty backplane, and nowhere else. */
	public static final class ModuleItem extends Item {
		public ModuleItem(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult useOn(UseOnContext context) {
			Level level = context.getLevel();
			BlockPos pos = context.getClickedPos();
			BlockState state = level.getBlockState(pos);
			Player player = context.getPlayer();
			if (!(state.getBlock() instanceof BackplaneBlock) || state.getValue(MODULE)
					|| player != null && !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) {
				return InteractionResult.PASS;
			}
			if (!level.isClientSide()) {
				level.setBlockAndUpdate(pos, state.setValue(MODULE, true));
				level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
				BlockSoundSet sounds = state.getSounds(level);
				sounds.placeSound().ifPresent(sound -> level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound,
						SoundSource.BLOCKS, (sounds.volume() + 1.0F) / 2.0F, sounds.pitch() * 0.8F));
				context.getItemInHand().consume(1, player);
			}
			return InteractionResult.SUCCESS;
		}
	}

	public BackplaneBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MODULE, false));
	}

	static void register() {
		PlayerBlockBreakEvents.BEFORE.register(BackplaneBlock::beforeBreak);
	}

	/** A player who breaks a backplane with a module takes the module alone, wherever the blow lands. */
	private static boolean beforeBreak(Level level, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity entity) {
		if (!(state.getBlock() instanceof BackplaneBlock) || !state.getValue(MODULE)) {
			return true;
		}
		level.setBlockAndUpdate(pos, state.setValue(MODULE, false));
		// The player's own client has already shown it.
		level.levelEvent(player, LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK, pos, Block.getId(state));
		if (!player.hasInfiniteMaterials()) {
			popResource(level, pos, new ItemStack(RedPowerControl.RAM_MODULE));
			player.getMainHandItem().mineBlock(level, state, pos, player);
		}
		return false;
	}

	/** Only behind a processor or at the end of its row, and on a floor that holds it up; null anywhere else. */
	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		LoadedLevel view = new LoadedLevel(context.getLevel());
		BlockPos pos = context.getClickedPos();
		if (!isHeldUp(view, pos)) {
			return null;
		}
		for (Direction back : BACKS) {
			if (continuesRow(view, pos, back.getOpposite())) {
				return defaultBlockState().setValue(FACING, back.getOpposite());
			}
		}
		return null;
	}

	/**
	 * Whether a backplane here follows a processor, or a backplane of a row not yet full, that looks the same way. The
	 * original looks for the processor at the other end by position only: neither where it looks nor a gap counts.
	 */
	private static boolean continuesRow(LoadedLevel view, BlockPos pos, Direction facing) {
		BlockPos before = pos.relative(facing);
		BlockState state = view.getBlockState(before);
		if (state.getBlock() instanceof CpuBlock) {
			return state.getValue(CpuBlock.FACING) == facing;
		}
		if (!(state.getBlock() instanceof BackplaneBlock) || state.getValue(FACING) != facing) {
			return false;
		}
		for (int steps = 1; steps < LONGEST_ROW; steps++) {
			if (view.getBlockState(before.relative(facing, steps)).getBlock() instanceof CpuBlock) {
				return true;
			}
		}
		return false;
	}

	/**
	 * On a full block, or on a microblock host whose upper cover holds things up. Once placed, the original asks the lower
	 * cover of the host instead, and a backplane it let be placed falls at the next change beside it: a slip, not kept.
	 */
	private static boolean isHeldUp(LoadedLevel view, BlockPos pos) {
		BlockPos below = pos.below();
		return view.getBlockEntity(below) instanceof MicroHostBlockEntity host ? host.supports(Direction.UP)
				: view.getBlockState(below).isRedstoneConductor(view, below);
	}

	/** It falls with all it holds once nothing under it holds it up, or neither a processor nor a backplane is before it. */
	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, @Nullable Orientation orientation, boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighbor, orientation, movedByPiston);
		if (level.isClientSide()) {
			return;
		}
		LoadedLevel view = new LoadedLevel(level);
		Block before = view.getBlockState(pos.relative(state.getValue(FACING))).getBlock();
		boolean stays = isHeldUp(view, pos) && (before instanceof BackplaneBlock || before instanceof CpuBlock);
		// What is in a chunk that is not there may hold it.
		if (!stays && !view.missed()) {
			dropResources(state, level, pos, level.getBlockEntity(pos));
			level.removeBlock(pos, false);
		}
	}

	@Override
	protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
		return DESTROY_PROGRESS;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(MODULE) ? Shapes.block() : PLATE;
	}

	/** Nothing hangs from it or stands on it, not even with a module. */
	@Override
	protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
		return Shapes.empty();
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return new ItemStack(state.getValue(MODULE) ? RedPowerControl.RAM_MODULE : RedPowerControl.BACKPLANE_ITEM);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new BackplaneBlockEntity(pos, state);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, MODULE);
	}
}
