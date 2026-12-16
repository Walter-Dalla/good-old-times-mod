package com.goodoldtimes.buildcraft;

import java.util.Map;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.gate.GateKind;
import com.goodoldtimes.buildcraft.gate.WireColor;
import com.goodoldtimes.buildcraft.transport.PipeConnections;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.PipeMaterial;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A pipe of one {@link PipeKind}. Its {@link #CONNECTED} arms are the drawn connections, worked out
 * from the neighbours on placement and whenever a neighbour changes; its outline and collision are
 * the core, from 4 to 12 sixteenths on the three axes, plus one arm per connected face. The wooden
 * and the iron kinds also have {@link #TARGET}, the face the pipe pulls from or sends to, set by the
 * block entity; none by default.
 * <p>
 * Every kind has a {@link GenericPipeBlockEntity} of its transport, the structure pipe included
 * ({@link StructurePipeBlockEntity}, for its wires and gate); the block hands it the ticks, the
 * neighbour changes, the clicks and the removal.
 * <p>
 * Another mod's pipes are a subclass: it gives its block entity ({@link #createPipe},
 * {@link #pipeType}), says whether it has {@link #TARGET} and may answer a click first
 * ({@link #usedFirst}).
 */
public class GenericPipeBlock extends BaseEntityBlock {
	public static final Map<Direction, BooleanProperty> CONNECTED = PipeBlock.PROPERTY_BY_DIRECTION;
	public static final EnumProperty<Target> TARGET = EnumProperty.create("target", Target.class);

	/** Low edge of the core, in sixteenths. */
	private static final double CORE_LOW = 4;
	/** High edge of the core, in sixteenths. */
	private static final double CORE_HIGH = 12;

	/** The face a wooden pipe pulls from or an iron pipe sends to, or none. */
	public enum Target implements StringRepresentable {
		NONE("none", null),
		DOWN("down", Direction.DOWN),
		UP("up", Direction.UP),
		NORTH("north", Direction.NORTH),
		SOUTH("south", Direction.SOUTH),
		WEST("west", Direction.WEST),
		EAST("east", Direction.EAST);

		private final String name;
		private final @Nullable Direction direction;

		Target(String name, @Nullable Direction direction) {
			this.name = name;
			this.direction = direction;
		}

		@Override
		public String getSerializedName() {
			return name;
		}

		/** The face, or null for {@link #NONE}. */
		public @Nullable Direction direction() {
			return direction;
		}

		/** The value that points to {@code direction}. */
		public static Target of(Direction direction) {
			return switch (direction) {
				case DOWN -> DOWN;
				case UP -> UP;
				case NORTH -> NORTH;
				case SOUTH -> SOUTH;
				case WEST -> WEST;
				case EAST -> EAST;
			};
		}
	}

	private final PipeKind kind;
	private final boolean target;
	private final Function<BlockState, VoxelShape> shapes;

	public GenericPipeBlock(PipeKind kind, Properties properties) {
		this(kind, properties, hasTarget(kind));
	}

	/** A pipe that has {@link #TARGET} only when {@code target} says so, whatever its kind. */
	protected GenericPipeBlock(PipeKind kind, Properties properties, boolean target) {
		// Set before the parent constructor, which builds the states and so asks whether there is a TARGET.
		this.kind = kind;
		this.target = target;
		super(properties);
		BlockState initial = stateDefinition.any();
		for (BooleanProperty property : CONNECTED.values()) {
			initial = initial.setValue(property, false);
		}
		if (hasTarget()) {
			initial = initial.setValue(TARGET, Target.NONE);
		}
		registerDefaultState(initial);
		this.shapes = getShapeForEachState(GenericPipeBlock::shapeOf);
	}

	public PipeKind kind() {
		return kind;
	}

	/** Whether this pipe has {@link #TARGET}, as told to the constructor. */
	public boolean hasTarget() {
		return target;
	}

	/** Whether BuildCraft's pipes of {@code kind} have {@link #TARGET}: the wooden and the iron kinds. */
	public static boolean hasTarget(PipeKind kind) {
		return kind.material() == PipeMaterial.WOOD || kind.material() == PipeMaterial.IRON;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return connections(defaultBlockState(), context.getLevel(), context.getClickedPos());
	}

	/**
	 * Placed by other means than a player (a command, a structure, a test) the block comes with no
	 * arms: they are worked out on the next tick, once the chunk has handed the state over.
	 */
	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (!oldState.is(this)) {
			level.scheduleTick(pos, this, 1);
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		BlockState connected = connections(state, level, pos);
		if (connected != state) {
			level.setBlock(pos, connected, Block.UPDATE_ALL);
		}
	}

	/** A neighbour changed: the arm on that side follows it. A reader that is not a level keeps the old arm. */
	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
			BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		if (level instanceof Level world) {
			return state.setValue(CONNECTED.get(direction), drawn(world, pos, kind, direction));
		}
		return state;
	}

	private BlockState connections(BlockState state, Level level, BlockPos pos) {
		BlockState result = state;
		for (Direction direction : Direction.values()) {
			result = result.setValue(CONNECTED.get(direction), drawn(level, pos, kind, direction));
		}
		return result;
	}

	/**
	 * The drawn connection: the working one, unless the neighbour refuses a pipe on that face
	 * ({@link PipeConnectable}). Computed when asked, never read from {@link #CONNECTED}; the
	 * pipes that count their connections (obsidian, stripes) or pick a source (wood) use it, so an
	 * engine never counts.
	 */
	public static boolean drawn(Level level, BlockPos pos, PipeKind kind, Direction side) {
		if (!connects(level, pos, kind, side)) {
			return false;
		}
		BlockState neighbour = level.getBlockState(pos.relative(side));
		return !(neighbour.getBlock() instanceof PipeConnectable connectable) || connectable.acceptsPipe(neighbour, side.getOpposite());
	}

	/**
	 * The working connection of a pipe of {@code kind} at {@code pos} towards {@code side}: the
	 * neighbour is a pipe that joins this kind ({@link PipeConnections#joins}), or a block that offers,
	 * on the face that looks at the pipe, what the pipe carries: items, fluids, an MJ receiver, or for
	 * the structure pipe any block entity.
	 */
	public static boolean connects(Level level, BlockPos pos, PipeKind kind, Direction side) {
		BlockPos neighbourPos = pos.relative(side);
		if (!level.isLoaded(neighbourPos)) {
			return false;
		}
		if (level.getBlockState(neighbourPos).getBlock() instanceof GenericPipeBlock other) {
			return PipeConnections.joins(kind, other.kind());
		}
		Direction face = side.getOpposite();
		return switch (kind.transport()) {
			case ITEMS -> ItemStorage.SIDED.find(level, neighbourPos, face) != null;
			case FLUIDS -> FluidStorage.SIDED.find(level, neighbourPos, face) != null;
			case POWER -> BuildCraftEnergy.MJ.find(level, neighbourPos, null) != null;
			case STRUCTURE -> level.getBlockEntity(neighbourPos) != null;
		};
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shapes.apply(state);
	}

	/** The core, plus the core's cross-section out to each connected face. */
	private static VoxelShape shapeOf(BlockState state) {
		VoxelShape shape = Block.box(CORE_LOW, CORE_LOW, CORE_LOW, CORE_HIGH, CORE_HIGH, CORE_HIGH);
		for (Direction direction : Direction.values()) {
			if (!state.getValue(CONNECTED.get(direction))) {
				continue;
			}
			VoxelShape arm = switch (direction) {
				case DOWN -> Block.box(CORE_LOW, 0, CORE_LOW, CORE_HIGH, CORE_LOW, CORE_HIGH);
				case UP -> Block.box(CORE_LOW, CORE_HIGH, CORE_LOW, CORE_HIGH, 16, CORE_HIGH);
				case NORTH -> Block.box(CORE_LOW, CORE_LOW, 0, CORE_HIGH, CORE_HIGH, CORE_LOW);
				case SOUTH -> Block.box(CORE_LOW, CORE_LOW, CORE_HIGH, CORE_HIGH, CORE_HIGH, 16);
				case WEST -> Block.box(0, CORE_LOW, CORE_LOW, CORE_LOW, CORE_HIGH, CORE_HIGH);
				case EAST -> Block.box(CORE_HIGH, CORE_LOW, CORE_LOW, 16, CORE_HIGH, CORE_HIGH);
			};
			shape = Shapes.or(shape, arm);
		}
		return shape;
	}

	/** A neighbour block or the redstone signal changed: the block entity hears it. */
	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbourBlock, @Nullable Orientation orientation,
			boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighbourBlock, orientation, movedByPiston);
		if (level.getBlockEntity(pos) instanceof GenericPipeBlockEntity pipe) {
			pipe.neighbourChanged();
			pipe.gate().neighbourChanged();
		}
	}

	/** Every pipe is a redstone component, as in the original: dust turns to it. */
	@Override
	protected boolean isSignalSource(BlockState state) {
		return true;
	}

	/**
	 * 15 while the gate's redstone output is on, towards every side but a pipe connected to this one;
	 * {@code direction} points from the block asking to this pipe.
	 */
	@Override
	protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		if (!(level.getBlockEntity(pos) instanceof GenericPipeBlockEntity pipe) || !pipe.gate().redstoneOutput()) {
			return 0;
		}
		BlockState asking = level.getBlockState(pos.relative(direction.getOpposite()));
		if (asking.getBlock() instanceof GenericPipeBlock other && PipeConnections.joins(kind, other.kind())) {
			return 0;
		}
		return 15;
	}

	/** The same signal goes through the block beside, as the original's pipe powered it directly. */
	@Override
	protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return getSignal(state, level, pos, direction);
	}

	/** An entity touching the pipe: the block entity hears it, on the server. */
	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean isPrecise) {
		super.entityInside(state, level, pos, entity, effects, isPrecise);
		if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof GenericPipeBlockEntity pipe) {
			pipe.entityInside(entity);
		}
	}

	/**
	 * A click with an item, in the original's order: a pipe in hand is placed against this one; the
	 * wrench goes to the block entity, and when it does nothing there to the pipe's own click (the
	 * diamond pipe's filter); a wire the pipe lacks, or a gate on a pipe without one, is used up and
	 * set; otherwise a pipe with a gate opens it, and a pipe without one goes on to the click without
	 * item. Right after the pipe in hand, before the wrench, {@link #usedFirst} may answer the click;
	 * BuildCraft's own pipes never do.
	 */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hitResult) {
		if (!(level.getBlockEntity(pos) instanceof GenericPipeBlockEntity pipe)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof GenericPipeBlock) {
			return InteractionResult.PASS;
		}
		InteractionResult first = usedFirst(stack, state, level, pos, player, hand);
		if (first != null) {
			return first;
		}
		boolean server = level instanceof ServerLevel;
		if (stack.is(BuildCraftItems.WRENCH)) {
			if (!server || pipe.wrenched()) {
				return InteractionResult.SUCCESS;
			}
			return pipe.opened(player);
		}
		PipeGate gate = pipe.gate();
		WireColor color = BuildCraftGates.wireColor(stack.getItem());
		if (color != null && !gate.wired(color)) {
			if (server) {
				gate.addWire(color);
				stack.consume(1, player);
			}
			return InteractionResult.SUCCESS;
		}
		GateKind kind = BuildCraftGates.gateKind(stack.getItem());
		if (kind != null && !gate.hasGate()) {
			if (server) {
				gate.setKind(kind);
				stack.consume(1, player);
			}
			return InteractionResult.SUCCESS;
		}
		if (gate.hasGate()) {
			return gate.open(player);
		}
		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	/**
	 * A click with the empty hand, or with an item nothing above used: {@link #usedFirst} may answer;
	 * otherwise a pipe with a gate opens it, and any other goes to the pipe's own click.
	 */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level.getBlockEntity(pos) instanceof GenericPipeBlockEntity pipe) {
			InteractionResult first = usedFirst(player.getMainHandItem(), state, level, pos, player, InteractionHand.MAIN_HAND);
			if (first != null) {
				return first;
			}
			return pipe.gate().hasGate() ? pipe.gate().open(player) : pipe.opened(player);
		}
		return InteractionResult.PASS;
	}

	/**
	 * Answers a click on the pipe before the wrench, the wires, the gate and the pipe's own click;
	 * called on both sides, only when the pipe has its block entity, and never for a pipe in hand.
	 * One click may call it twice: from {@link #useItemOn} and, when that call returned null and
	 * nothing else used the click, again from {@link #useWithoutItem}. So an override must not act
	 * before returning null.
	 *
	 * @param held what the hand holds, in both calls; empty only for an empty hand
	 * @return the result of the click, or null to go on with the usual order, as BuildCraft's own pipes do
	 */
	protected @Nullable InteractionResult usedFirst(ItemStack held, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand) {
		return null;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return createPipe(pos, state);
	}

	/** A new block entity for this pipe, of the type {@link #pipeType} gives: by default the one of the kind's transport. */
	protected GenericPipeBlockEntity createPipe(BlockPos pos, BlockState state) {
		return switch (kind.transport()) {
			case ITEMS -> new ItemPipeBlockEntity(pos, state);
			case FLUIDS -> new FluidPipeBlockEntity(pos, state);
			case POWER -> new PowerPipeBlockEntity(pos, state);
			case STRUCTURE -> new StructurePipeBlockEntity(pos, state);
		};
	}

	/** The type of this pipe's block entity, the only one it ticks: by default the one of the kind's transport. */
	protected BlockEntityType<? extends GenericPipeBlockEntity> pipeType() {
		return BuildCraftTransport.blockEntityType(kind.transport());
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (type != pipeType()) {
			return null;
		}
		if (level.isClientSide()) {
			return (tickLevel, tickPos, tickState, pipe) -> ((GenericPipeBlockEntity) pipe).clientTick();
		}
		return (tickLevel, tickPos, tickState, entity) -> {
			GenericPipeBlockEntity pipe = (GenericPipeBlockEntity) entity;
			pipe.serverTick();
			pipe.gateTick();
		};
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(CONNECTED.values().toArray(BooleanProperty[]::new));
		if (hasTarget()) {
			builder.add(TARGET);
		}
	}
}
