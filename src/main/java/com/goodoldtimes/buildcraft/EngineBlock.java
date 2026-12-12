package com.goodoldtimes.buildcraft;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * One of the three engines, by its {@link EngineKind}. Its {@link #FACING}, any of the six
 * directions, is where it delivers MJ; placed, or clicked with the wrench, it turns to the next
 * face whose neighbour takes MJ. A click without the wrench opens the screen of the kinds that have
 * one. While it burns, red dust rises on its four sides.
 */
public class EngineBlock extends BaseEntityBlock implements PipeConnectable {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

	/** The order the engine tries the faces in, from the one after its current facing. */
	private static final Direction[] TURN_ORDER = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST,
			Direction.EAST};
	/** How far from the block's centre the dust sits on each side. */
	private static final double DUST_OFFSET = 0.52;
	/** The dust rises up to 6 pixels above the bottom. */
	private static final double DUST_HEIGHT = 6.0 / 16.0;
	/** Half the width of the strip of each side the dust wanders over. */
	private static final double DUST_SPREAD = 0.3;

	private final EngineKind kind;

	public EngineBlock(EngineKind kind, Properties properties) {
		super(properties);
		this.kind = kind;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
	}

	public EngineKind kind() {
		return kind;
	}

	/**
	 * The facing the engine turns to from {@code from}: the first direction after it, in the order
	 * down, up, north, south, west, east and around, whose neighbour has an MJ receiver; {@code from}
	 * itself comes last, so with no receiver anywhere it stays.
	 */
	public static Direction nextFacing(Level level, BlockPos pos, Direction from) {
		int start = List.of(TURN_ORDER).indexOf(from);
		for (int step = 1; step <= TURN_ORDER.length; step++) {
			Direction direction = TURN_ORDER[(start + step) % TURN_ORDER.length];
			if (BuildCraftEnergy.MJ.find(level, pos.relative(direction), null) != null) {
				return direction;
			}
		}
		return from;
	}

	/** Turns the engine at {@code pos} to its next facing (server side). */
	private static void turn(Level level, BlockPos pos, BlockState state) {
		Direction next = nextFacing(level, pos, state.getValue(FACING));
		if (next != state.getValue(FACING)) {
			level.setBlock(pos, state.setValue(FACING, next), Block.UPDATE_ALL);
		}
	}

	/** Placed (not a change of its own state), the engine looks for a receiver from up onward. */
	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (!oldState.is(this) && level instanceof ServerLevel) {
			turn(level, pos, state.setValue(FACING, Direction.UP));
		}
	}

	/** The wrench turns the engine; any other item goes on to the click without item. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hitResult) {
		if (!stack.is(BuildCraftItems.WRENCH)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (level instanceof ServerLevel) {
			turn(level, pos, state);
		}
		return InteractionResult.SUCCESS;
	}

	/** A click without the wrench opens the screen of the kinds that have one; the redstone engine does nothing. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!kind.hasMenu()) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel) {
			MenuProvider provider = getMenuProvider(state, level, pos);
			if (provider != null) {
				player.openMenu(provider);
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** Client side: while the engine burns, red dust on its four sides, low on each face. */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!(level.getBlockEntity(pos) instanceof EngineBlockEntity engine) || !engine.burning()) {
			return;
		}
		double x = pos.getX() + 0.5;
		double y = pos.getY() + random.nextDouble() * DUST_HEIGHT;
		double z = pos.getZ() + 0.5;
		double along = random.nextDouble() * 2.0 * DUST_SPREAD - DUST_SPREAD;
		level.addParticle(DustParticleOptions.REDSTONE, x - DUST_OFFSET, y, z + along, 0.0, 0.0, 0.0);
		level.addParticle(DustParticleOptions.REDSTONE, x + DUST_OFFSET, y, z + along, 0.0, 0.0, 0.0);
		level.addParticle(DustParticleOptions.REDSTONE, x + along, y, z - DUST_OFFSET, 0.0, 0.0, 0.0);
		level.addParticle(DustParticleOptions.REDSTONE, x + along, y, z + DUST_OFFSET, 0.0, 0.0, 0.0);
	}

	/** No pipe draws an arm to the redstone engine; the other two refuse it only on their front. */
	@Override
	public boolean acceptsPipe(BlockState state, Direction face) {
		return kind != EngineKind.REDSTONE && face != state.getValue(FACING);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new EngineBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return createTickerHelper(type, BuildCraftEnergy.BLOCK_ENTITY,
				level.isClientSide() ? EngineBlockEntity::clientTick : EngineBlockEntity::serverTick);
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
		builder.add(FACING);
	}
}
