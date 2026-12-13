package com.goodoldtimes.ic2;

import java.util.Map;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.item.WrenchRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A cable of one {@link CableType}. It grows an arm towards every neighbour that is an EU node,
 * whatever that neighbour's facing, and towards every other cable; its outline and collision are
 * a centred cube as wide as the cable plus one arm per connected side. The detector and the
 * splitter cables also have {@link #ACTIVE}: the detector while energy flows through it, the
 * splitter while it is part of the network.
 * <p>
 * Every cable has a {@link #COLOR}, {@link Colour#NONE} unless a painter coloured it. Two cables
 * link, in the model and in the EU network, only when one of them is uncoloured or both have the
 * same colour. Spec: {@code docs/modpack/industrialcraft-2-espuma.md} § Cor do cabo.
 */
public class CableBlock extends BaseEntityBlock implements Wrenchable {
	public static final Map<Direction, BooleanProperty> CONNECTED = PipeBlock.PROPERTY_BY_DIRECTION;
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
	/** The cable's paint; a cable saved before the property existed loads with the default, none. */
	public static final EnumProperty<Colour> COLOR = EnumProperty.create("color", Colour.class);

	/** A cable's paint: none, or one of the 16 dye colours. */
	public enum Colour implements StringRepresentable {
		NONE(null),
		WHITE(DyeColor.WHITE),
		ORANGE(DyeColor.ORANGE),
		MAGENTA(DyeColor.MAGENTA),
		LIGHT_BLUE(DyeColor.LIGHT_BLUE),
		YELLOW(DyeColor.YELLOW),
		LIME(DyeColor.LIME),
		PINK(DyeColor.PINK),
		GRAY(DyeColor.GRAY),
		LIGHT_GRAY(DyeColor.LIGHT_GRAY),
		CYAN(DyeColor.CYAN),
		PURPLE(DyeColor.PURPLE),
		BLUE(DyeColor.BLUE),
		BROWN(DyeColor.BROWN),
		GREEN(DyeColor.GREEN),
		RED(DyeColor.RED),
		BLACK(DyeColor.BLACK);

		private final @Nullable DyeColor dye;

		Colour(@Nullable DyeColor dye) {
			this.dye = dye;
		}

		/** The dye colour; {@code null} for {@link #NONE}. */
		public @Nullable DyeColor dye() {
			return dye;
		}

		public static Colour of(DyeColor dye) {
			for (Colour colour : values()) {
				if (colour.dye == dye) {
					return colour;
				}
			}
			throw new IllegalArgumentException("no cable colour for " + dye);
		}

		@Override
		public String getSerializedName() {
			return dye == null ? "none" : dye.getName();
		}
	}

	private final CableType type;
	private final Function<BlockState, VoxelShape> shapes;

	public CableBlock(CableType type, Properties properties) {
		// Set before the parent constructor, which builds the states and so asks for ACTIVE.
		this.type = type;
		super(properties);
		BlockState initial = stateDefinition.any();
		for (BooleanProperty property : CONNECTED.values()) {
			initial = initial.setValue(property, false);
		}
		if (hasActive()) {
			initial = initial.setValue(ACTIVE, false);
		}
		initial = initial.setValue(COLOR, Colour.NONE);
		registerDefaultState(initial);
		this.shapes = getShapeForEachState(this::shapeOf);
	}

	public CableType type() {
		return type;
	}

	/** Cables neither turn nor come out under the wrench. */
	@Override
	public WrenchRule.Target wrenchTarget() {
		return WrenchRule.Target.CABLE;
	}

	/** A player starts digging it with the cutter in the main hand: one layer of insulation comes off. */
	@Override
	protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
		ItemStack held = player.getMainHandItem();
		if (held.getItem() instanceof CutterItem) {
			CutterItem.strip(level, pos, state, player, held);
		}
	}

	/** Whether this cable has the {@link #ACTIVE} property: the detector and the splitter. */
	public boolean hasActive() {
		return type == CableType.EU_DETECTOR_CABLE || type == CableType.EU_SPLITTER_CABLE;
	}

	/**
	 * Whether a painter colours this cable: not the bare ones (copper, gold, HV, tin), nor the
	 * detector and the splitter, whose look shows their state.
	 */
	public boolean paintable() {
		return switch (type) {
			case UNINSULATED_COPPER_CABLE, GOLD_CABLE, HV_CABLE, ULTRA_LOW_CURRENT_CABLE, EU_DETECTOR_CABLE, EU_SPLITTER_CABLE -> false;
			default -> true;
		};
	}

	/**
	 * A painter of {@code dye} used on this cable at {@code pos}: whether the cable takes the colour.
	 * A black painter takes the paint off (in 1.2.5 the black dye's number, 0, was "no colour"). It
	 * refuses a cable that is not {@link #paintable()} or already has that colour. Only the server
	 * changes the block; the client gives the same answer.
	 */
	public boolean paint(Level level, BlockPos pos, DyeColor dye) {
		BlockState state = level.getBlockState(pos);
		if (!state.is(this)) {
			return false;
		}
		Colour target = dye == DyeColor.BLACK ? Colour.NONE : Colour.of(dye);
		if (!paintable() || state.getValue(COLOR) == target) {
			return false;
		}
		if (level instanceof ServerLevel serverLevel) {
			level.setBlock(pos, connections(state.setValue(COLOR, target), level, pos), Block.UPDATE_ALL);
			// The links through this cable changed: the paths across it are found again.
			Ic2Energy.nodeRemoved(serverLevel, pos);
			Ic2Energy.nodeAdded(serverLevel, pos);
		}
		return true;
	}

	/** The colour that decides the links of the cable at {@code pos} in {@code state}. */
	public static Colour cableColour(BlockGetter level, BlockPos pos, BlockState state) {
		return state.getValue(COLOR);
	}

	/** Whether two cables of these colours link: one of them is uncoloured, or both have the same colour. */
	public static boolean linked(Colour a, Colour b) {
		return a == Colour.NONE || b == Colour.NONE || a == b;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return connections(defaultBlockState(), context.getLevel(), context.getClickedPos());
	}

	/**
	 * Placed by other means than a player (a command, a structure, a test) the block comes with no
	 * arms: they are worked out on the next tick. Not at once, because the chunk gives the block
	 * entity the state it is placing after this call returns.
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
			return state.setValue(CONNECTED.get(direction), connectsTo(world, pos, state, neighbourPos));
		}
		return state;
	}

	private static BlockState connections(BlockState state, Level level, BlockPos pos) {
		BlockState result = state;
		for (Direction direction : Direction.values()) {
			result = result.setValue(CONNECTED.get(direction), connectsTo(level, pos, state, pos.relative(direction)));
		}
		return result;
	}

	/**
	 * Whether the cable at {@code pos}, in {@code state}, reaches out to {@code neighbourPos}: the
	 * neighbour is an EU node, or another cable whose colour links with this one's (a splitter cut
	 * from the network is still a cable).
	 */
	public static boolean connectsTo(Level level, BlockPos pos, BlockState state, BlockPos neighbourPos) {
		if (!level.isLoaded(neighbourPos)) {
			return false;
		}
		BlockState neighbour = level.getBlockState(neighbourPos);
		if (neighbour.getBlock() instanceof CableBlock) {
			return linked(cableColour(level, pos, state), cableColour(level, neighbourPos, neighbour));
		}
		return Ic2Energy.EU.find(level, neighbourPos, null) != null;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shapes.apply(state);
	}

	/** The centre cube of {@code thickness} sixteenths, plus the same cross-section out to each connected face. */
	private VoxelShape shapeOf(BlockState state) {
		double low = (16 - type.thickness()) / 2.0;
		double high = 16 - low;
		VoxelShape shape = Block.box(low, low, low, high, high, high);
		for (Direction direction : Direction.values()) {
			if (!state.getValue(CONNECTED.get(direction))) {
				continue;
			}
			VoxelShape arm = switch (direction) {
				case DOWN -> Block.box(low, 0, low, high, low, high);
				case UP -> Block.box(low, high, low, high, 16, high);
				case NORTH -> Block.box(low, low, 0, high, high, low);
				case SOUTH -> Block.box(low, low, high, high, high, 16);
				case WEST -> Block.box(0, low, low, low, high, high);
				case EAST -> Block.box(high, low, low, 16, high, high);
			};
			shape = Shapes.or(shape, arm);
		}
		return shape;
	}

	/** The detector and the splitter are redstone components: dust turns to them. */
	@Override
	protected boolean isSignalSource(BlockState state) {
		return hasActive();
	}

	/** The detector gives 15 on every side while active; no other cable gives a signal. */
	@Override
	protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return type == CableType.EU_DETECTOR_CABLE && state.getValue(ACTIVE) ? 15 : 0;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return switch (type) {
			case EU_DETECTOR_CABLE -> new DetectorCableBlockEntity(pos, state);
			case EU_SPLITTER_CABLE -> new SplitterCableBlockEntity(pos, state);
			default -> new CableBlockEntity(pos, state);
		};
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (level.isClientSide()) {
			return null;
		}
		return switch (this.type) {
			case EU_DETECTOR_CABLE -> createTickerHelper(type, Ic2.EU_DETECTOR_CABLE, DetectorCableBlockEntity::serverTick);
			case EU_SPLITTER_CABLE -> createTickerHelper(type, Ic2.EU_SPLITTER_CABLE, SplitterCableBlockEntity::serverTick);
			default -> null;
		};
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(CONNECTED.values().toArray(BooleanProperty[]::new));
		if (hasActive()) {
			builder.add(ACTIVE);
		}
		builder.add(COLOR);
	}
}
