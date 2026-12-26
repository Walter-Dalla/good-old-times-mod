package com.goodoldtimes.redpower;

import com.goodoldtimes.redpower.MachineKind.Trait;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The block of all the item machines; its {@link MachineKind} says which one it is. */
public class MachineBlock extends BaseEntityBlock {
	/** The output face; the work face is the opposite one. */
	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
	/** What the client draws of {@link MachineBlockEntity.Flag#ACTIVE}, which is the truth. */
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
	/** The same of {@link MachineBlockEntity.Flag#POWERED}, for the kinds that give redstone. */
	public static final BooleanProperty EMITTING = BooleanProperty.create("emitting");

	/** How far, on both axes of the level, a player is near enough to aim the output up or down. */
	private static final double NEAR = 2.0;
	/** Where the original measures the player's height, from the feet. */
	private static final double HEAD = 1.82;
	private static final double HIGH = 2.0;
	/** How deep the work face yields. */
	private static final double YIELD = 0.05;

	private final MachineKind kind;

	public MachineBlock(Properties properties, MachineKind kind) {
		super(properties);
		this.kind = kind;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ACTIVE, false).setValue(EMITTING, false));
	}

	public MachineKind kind() {
		return kind;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, ACTIVE, EMITTING);
	}

	/** The output looks away from the player; from close by, down when the player's head is high above it and up when below. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, output(context.getPlayer(), context.getClickedPos(), context.getHorizontalDirection()));
	}

	private static Direction output(@Nullable Player player, BlockPos pos, Direction looking) {
		if (player != null && Math.abs(player.getX() - pos.getX()) < NEAR && Math.abs(player.getZ() - pos.getZ()) < NEAR) {
			double head = player.getY() + HEAD - pos.getY();
			if (head > HIGH) {
				return Direction.DOWN;
			}
			if (head < 0) {
				return Direction.UP;
			}
		}
		return looking;
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new MachineBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level instanceof ServerLevel && kind.has(Trait.MACHINE)
				? createTickerHelper(type, RedPowerMachines.MACHINE_ENTITY, (tickLevel, pos, tickState, machine) -> machine.serverTick())
				: null;
	}

	/** A click without sneaking opens the screen of a machine that has one. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		MachineBlockEntity machine = machine(level, pos);
		if (player.isSecondaryUseActive() || machine == null || machine.work().layout() == null) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel) {
			player.openMenu(machine);
		}
		return InteractionResult.SUCCESS;
	}

	private static @Nullable MachineBlockEntity machine(BlockGetter level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof MachineBlockEntity machine ? machine : null;
	}

	// ---- redstone ----

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!oldState.is(this)) {
			tellWires(level, pos);
		}
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		tellWires(level, pos);
	}

	/** Only the kinds whose work face stands apart are, or may become, a node of the wire network. */
	private void tellWires(Level level, BlockPos pos) {
		if (kind.has(Trait.WORK_FACE_APART) && level instanceof ServerLevel server) {
			WireWorld.plainNodeChanged(server, pos);
		}
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, @Nullable Orientation orientation, boolean movedByPiston) {
		if (kind.has(Trait.MACHINE) && level instanceof ServerLevel) {
			MachineBlockEntity machine = machine(level, pos);
			if (machine != null) {
				machine.neighbourChanged();
			}
		}
	}

	@Override
	protected boolean isSignalSource(BlockState state) {
		return kind.has(Trait.MACHINE);
	}

	/** Dust turns to every machine, on the work face too, though only two give anything. */
	@Override
	protected boolean shouldRedstoneWireConnectTo(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
		return direction != null && kind.has(Trait.MACHINE);
	}

	/** The game's direction goes from who asks to this block, so the face asked is the opposite. */
	@Override
	protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		MachineBlockEntity machine = kind.has(Trait.EMITS) ? machine(level, pos) : null;
		return machine == null ? 0 : machine.work().signal(machine, direction.getOpposite().get3DDataValue());
	}

	// ---- what touches it ----

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return kind.has(Trait.TOUCHED) ? yielding(state.getValue(FACING)) : super.getCollisionShape(state, level, pos, context);
	}

	private static VoxelShape yielding(Direction output) {
		double x = output.getStepX() * YIELD;
		double y = output.getStepY() * YIELD;
		double z = output.getStepZ() * YIELD;
		return Shapes.box(Math.max(x, 0), Math.max(y, 0), Math.max(z, 0), 1 + Math.min(x, 0), 1 + Math.min(y, 0), 1 + Math.min(z, 0));
	}

	/** The face that yields is as solid as the others. */
	@Override
	protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
		return Shapes.block();
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean isPrecise) {
		if (kind.has(Trait.TOUCHED) && level instanceof ServerLevel) {
			MachineBlockEntity machine = machine(level, pos);
			if (machine != null) {
				machine.work().touched(machine);
			}
		}
	}
}
