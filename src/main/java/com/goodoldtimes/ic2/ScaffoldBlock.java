package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.construction.ScaffoldRule;
import com.goodoldtimes.ic2.construction.ScaffoldRule.Kind;
import com.goodoldtimes.ic2.construction.ScaffoldRule.Update;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * IndustrialCraft 2's wooden and iron scaffolds: the support rule of {@link ScaffoldRule} in the
 * world, climbing, reinforcing with sticks or an iron fence, and stacking by hitting a scaffold
 * with one in hand. Spec: {@code docs/modpack/industrialcraft-2-construcao.md}.
 */
public class ScaffoldBlock extends Block {
	/** Support strength, 0 up to the kind's reinforced strength (12 for iron, 5 for wood). */
	public static final IntegerProperty STRENGTH = IntegerProperty.create("strength", 0, Kind.IRON.reinforced());

	/** Ticks between a neighbour change and the support check. */
	static final int CHECK_DELAY = 1;
	/** Collision: the cell less one pixel on each side, so a player against it is inside it. */
	private static final VoxelShape COLLISION = Shapes.box(0.0625, 0.0, 0.0625, 0.9375, 1.0, 0.9375);
	/** Solid top and bottom faces (a torch or a block stands on it), open sides. */
	private static final VoxelShape SUPPORT = Shapes.or(Shapes.box(0.0, 0.0, 0.0, 1.0, 0.0625, 1.0),
			Shapes.box(0.0, 0.9375, 0.0, 1.0, 1.0, 1.0));
	/** A climbing player falls no faster than this per tick. */
	static final double MAX_FALL = -0.15;
	/** A player pressing forward inside a scaffold climbs at least this fast. */
	static final double CLIMB = 0.2;

	private final Kind kind;

	public ScaffoldBlock(Kind kind, BlockBehaviour.Properties properties) {
		super(properties);
		this.kind = kind;
		registerDefaultState(stateDefinition.any().setValue(STRENGTH, 0));
	}

	public Kind kind() {
		return kind;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(STRENGTH);
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return COLLISION;
	}

	@Override
	protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
		return SUPPORT;
	}

	/** True when the column of this kind's scaffolds at and below {@code pos} stands on a solid block (or {@code pos} is one). */
	public boolean isPillar(BlockGetter level, BlockPos pos) {
		BlockPos below = pos;
		while (level.getBlockState(below).is(this)) {
			below = below.below();
		}
		return level.getBlockState(below).isRedstoneConductor(level, below);
	}

	private int strengthOf(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.is(this) ? state.getValue(STRENGTH) : 0;
	}

	/** Strength a scaffold at {@code pos} would get from what is around it; below 0 it cannot stand. */
	public int strengthFrom(BlockGetter level, BlockPos pos) {
		return ScaffoldRule.strengthFrom(kind, isPillar(level, pos.below()),
				strengthOf(level, pos.below()), strengthOf(level, pos.east()), strengthOf(level, pos.west()),
				strengthOf(level, pos.south()), strengthOf(level, pos.north()));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		int strength = strengthFrom(context.getLevel(), context.getClickedPos());
		return strength <= ScaffoldRule.FALLS ? null : defaultBlockState().setValue(STRENGTH, strength);
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return strengthFrom(level, pos) > ScaffoldRule.FALLS;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!oldState.is(this)) {
			level.scheduleTick(pos, this, CHECK_DELAY);
		}
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
			BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
		ticks.scheduleTick(pos, this, CHECK_DELAY);
		return state;
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		int own = state.getValue(STRENGTH);
		Update update = ScaffoldRule.check(kind, own, isPillar(level, pos), strengthFrom(level, pos));
		if (update.losesReinforcement()) {
			popResource(level, pos, reinforcement(kind.reinforcingCost()));
		}
		if (update.falls()) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			popResource(level, pos, new ItemStack(this));
		} else if (update.strength() != own) {
			level.setBlock(pos, state.setValue(STRENGTH, update.strength()), Block.UPDATE_ALL);
		}
	}

	/** The sticks (wood) or iron fences (iron) a reinforcement takes and gives back. */
	private ItemStack reinforcement(int count) {
		return kind == Kind.WOOD ? new ItemStack(Items.STICK, count) : new ItemStack(Ic2Construction.IRON_FENCE_ITEM, count);
	}

	private boolean reinforces(ItemStack stack) {
		return kind == Kind.WOOD ? stack.is(Items.STICK) && stack.getCount() >= kind.reinforcingCost()
				: stack.is(Ic2Construction.IRON_FENCE_ITEM);
	}

	/** Two sticks (wood) or an iron fence (iron) in hand reinforce a scaffold that is a pillar. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit) {
		if (player.isShiftKeyDown() || !reinforces(stack)
				|| !ScaffoldRule.canReinforce(kind, state.getValue(STRENGTH), isPillar(level, pos))) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (!level.isClientSide()) {
			if (!player.hasInfiniteMaterials()) {
				stack.shrink(kind.reinforcingCost());
			}
			level.setBlock(pos, state.setValue(STRENGTH, kind.reinforced()), Block.UPDATE_ALL);
		}
		return InteractionResult.SUCCESS;
	}

	/** Hitting a scaffold with the same scaffold in hand puts one on top of its column, if it can stand there. */
	@Override
	protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
		ItemStack held = player.getMainHandItem();
		if (level.isClientSide() || !held.is(asItem())) {
			return;
		}
		BlockPos top = pos;
		while (level.getBlockState(top).is(this)) {
			top = top.above();
		}
		int strength = strengthFrom(level, top);
		if (strength > ScaffoldRule.FALLS && level.getBlockState(top).canBeReplaced()) {
			level.setBlock(top, defaultBlockState().setValue(STRENGTH, strength), Block.UPDATE_ALL);
			if (!player.hasInfiniteMaterials()) {
				held.shrink(1);
			}
		}
	}

	/** A player inside a scaffold does not take fall damage, sinks slowly and climbs by pressing forward. */
	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean intersects) {
		if (!(entity instanceof Player player)) {
			return;
		}
		player.resetFallDistance();
		Vec3 motion = player.getDeltaMovement();
		double up = Math.max(motion.y, MAX_FALL);
		if (Ic2Keys.isDown(player, Ic2Keys.Key.FORWARD) && up < CLIMB) {
			up = CLIMB;
		}
		if (up != motion.y) {
			player.setDeltaMovement(motion.x, up, motion.z);
		}
	}
}
