package com.goodoldtimes.ic2;

import java.util.EnumMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The luminator ({@code docs/modpack/industrialcraft-2-aparelhos.md} § Luminador): a flat lamp
 * held by the block behind it, facing out of the face it was placed on ({@link #FACING}). One block
 * for the dark and the {@link #LIT} lamp of 1.2.5. Its shape is a whole thin plate on a special
 * support ({@link #FULL_COVER}) and a small lamp on any other, the same shape for the outline, the
 * collision and the model. Drops nothing; gone without its support. Lit, it sets monsters touching
 * it on fire.
 */
public class LuminatorBlock extends BaseEntityBlock {
	/** The direction the lamp faces: away from the block that holds it. */
	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	/** Whether it is held by a special support and covers the whole face. */
	public static final BooleanProperty FULL_COVER = BooleanProperty.create("full_cover");
	/** Light of the lit lamp. */
	public static final int LIGHT = 15;
	/** Seconds a lit lamp sets an undead monster on fire for; other monsters, half that. */
	private static final float UNDEAD_FIRE_SECONDS = 20.0F;
	private static final float MONSTER_FIRE_SECONDS = 10.0F;
	/** The voltage level an electric item may be discharged into the lamp from. */
	private static final int ITEM_TIER = 2;

	private static final Map<Direction, VoxelShape> FULL_SHAPES = shapes(true);
	private static final Map<Direction, VoxelShape> SMALL_SHAPES = shapes(false);

	public LuminatorBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(LIT, false).setValue(FULL_COVER, true));
	}

	/**
	 * The box of the lamp in sixteenths of a block, {@code {x0, y0, z0, x1, y1, z1}}: on the floor
	 * always a whole plate one high; on the ceiling or a wall a whole plate one thick against the
	 * support when {@code fullCover}, else a small lamp centred on that face.
	 */
	public static int[] box(Direction facing, boolean fullCover) {
		return switch (facing) {
			case UP -> new int[] {0, 0, 0, 16, 1, 16};
			case DOWN -> fullCover ? new int[] {0, 15, 0, 16, 16, 16} : new int[] {4, 13, 4, 12, 16, 12};
			case NORTH -> fullCover ? new int[] {0, 0, 15, 16, 16, 16} : new int[] {6, 3, 14, 10, 13, 16};
			case SOUTH -> fullCover ? new int[] {0, 0, 0, 16, 16, 1} : new int[] {6, 3, 0, 10, 13, 2};
			case WEST -> fullCover ? new int[] {15, 0, 0, 16, 16, 16} : new int[] {14, 3, 6, 16, 13, 10};
			case EAST -> fullCover ? new int[] {0, 0, 0, 1, 16, 16} : new int[] {0, 3, 6, 2, 13, 10};
		};
	}

	private static Map<Direction, VoxelShape> shapes(boolean fullCover) {
		Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
		for (Direction facing : Direction.values()) {
			int[] box = box(facing, fullCover);
			shapes.put(facing, Block.box(box[0], box[1], box[2], box[3], box[4], box[5]));
		}
		return shapes;
	}

	/** Fences, iron fences, cables, reinforced glass and plain glass: the lamp covers their whole face. */
	public static boolean isSpecialSupport(BlockState state) {
		Block block = state.getBlock();
		return block instanceof FenceBlock || block instanceof IronFenceBlock || block instanceof CableBlock
				|| block == Ic2Construction.REINFORCED_GLASS || block == Blocks.GLASS;
	}

	/** Whether the block at {@code pos} can hold a lamp: a solid, opaque block or a special support. */
	public static boolean canHold(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return !state.isAir() && (state.isSolidRender() || isSpecialSupport(state));
	}

	/** The position of the block that holds the lamp. */
	public static BlockPos supportPos(BlockState state, BlockPos pos) {
		return pos.relative(state.getValue(FACING).getOpposite());
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, LIT, FULL_COVER);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction facing = context.getClickedFace();
		BlockPos support = context.getClickedPos().relative(facing.getOpposite());
		if (!canHold(context.getLevel(), support)) {
			return null;
		}
		return defaultBlockState().setValue(FACING, facing)
				.setValue(FULL_COVER, isSpecialSupport(context.getLevel().getBlockState(support)));
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return canHold(level, supportPos(state, pos));
	}

	/** The support changed: the lamp follows its kind, or goes away without dropping anything. */
	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
			BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		if (direction != state.getValue(FACING).getOpposite()) {
			return state;
		}
		if (!canSurvive(state, level, pos)) {
			return Blocks.AIR.defaultBlockState();
		}
		return state.setValue(FULL_COVER, isSpecialSupport(neighbourState));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return (state.getValue(FULL_COVER) ? FULL_SHAPES : SMALL_SHAPES).get(state.getValue(FACING));
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return getShape(state, level, pos, context);
	}

	@Override
	protected boolean propagatesSkylightDown(BlockState state) {
		return true;
	}

	/** A lit lamp sets a monster touching it on fire: undead (skeletons, zombies) for longer. */
	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean intersects) {
		if (level instanceof ServerLevel && state.getValue(LIT) && entity instanceof Monster) {
			boolean undead = entity instanceof AbstractSkeleton || entity instanceof Zombie;
			entity.igniteForSeconds(undead ? UNDEAD_FIRE_SECONDS : MONSTER_FIRE_SECONDS);
		}
	}

	/** An electric item in the hand fills the lamp with what it lacks up to its maximum, and lights it. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hitResult) {
		if (!Ic2Electric.isElectric(stack) || !(level.getBlockEntity(pos) instanceof LuminatorBlockEntity lamp) || lamp.rule().room() <= 0) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (level instanceof ServerLevel) {
			lamp.charge(Ic2Electric.discharge(stack, lamp.rule().room(), ITEM_TIER, true, false));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new LuminatorBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (level.isClientSide()) {
			return null;
		}
		return (tickLevel, pos, tickState, blockEntity) -> {
			if (blockEntity instanceof LuminatorBlockEntity lamp && tickLevel instanceof ServerLevel serverLevel) {
				lamp.serverTick(serverLevel);
			}
		};
	}
}
