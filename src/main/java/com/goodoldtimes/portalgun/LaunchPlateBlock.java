package com.goodoldtimes.portalgun;

import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.PlateRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One of the two cells of a launch plate ({@code docs/modpack/portal-gun-dispositivos.md}, section
 * "Plataforma de salto"). {@link LaunchPlateItem} places both; a cell that loses its support or its
 * other cell goes away, so the two always leave together. Its data is in {@link LaunchPlateBlockEntity}.
 */
public class LaunchPlateBlock extends BaseEntityBlock {
	/** The side the plate's support is on. */
	public static final EnumProperty<Direction> FACE = EnumProperty.create("face", Direction.class);
	/** Whether the plate shows a launch. */
	public static final BooleanProperty LAUNCHING = BooleanProperty.create("launching");

	/** A plate on the floor and a pedestal are at least this many blocks apart. */
	private static final double PEDESTAL_SPACE = 0.4;

	/** A slab a tenth of a block thick on the support's side. */
	private static final Map<Direction, VoxelShape> SHAPES = Map.of(
			Direction.DOWN, box(0.0, 0.0, 0.0, 16.0, 1.6, 16.0),
			Direction.UP, box(0.0, 14.4, 0.0, 16.0, 16.0, 16.0),
			Direction.NORTH, box(0.0, 0.0, 0.0, 16.0, 16.0, 1.6),
			Direction.SOUTH, box(0.0, 0.0, 14.4, 16.0, 16.0, 16.0),
			Direction.WEST, box(0.0, 0.0, 0.0, 1.6, 16.0, 16.0),
			Direction.EAST, box(14.4, 0.0, 0.0, 16.0, 16.0, 16.0));

	public LaunchPlateBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACE, Direction.DOWN).setValue(LAUNCHING, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACE, LAUNCHING);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACE));
	}

	/** Whether a plate whose support is on {@code side} may be in the cell at {@code pos}, whatever the cell holds now. */
	static boolean canStay(Level level, BlockPos pos, Direction side) {
		return PlateRule.canStay(level.getBlockState(pos.relative(side)).isSolidRender(), !level.getFluidState(pos).isEmpty(),
				side == Direction.DOWN, side == Direction.DOWN && pedestalNear(level, pos));
	}

	/** Whether a gun pedestal stands nearer than {@link #PEDESTAL_SPACE} to the middle of the cell's floor. */
	private static boolean pedestalNear(Level level, BlockPos pos) {
		Vec3 middle = Vec3.atBottomCenterOf(pos);
		return !level.getEntitiesOfClass(GunPedestalEntity.class, AABB.ofSize(middle, 1.0, 1.0, 1.0),
				pedestal -> pedestal.distanceToSqr(middle) < PEDESTAL_SPACE * PEDESTAL_SPACE).isEmpty();
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (!oldState.is(this)) {
			FallingAbove.drop(level, pos);
		}
	}

	/** A cell the item has not set up yet is left alone: the change is the other cell being placed. */
	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, @Nullable Orientation orientation,
			boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighbor, orientation, movedByPiston);
		if (level.isClientSide()) {
			return;
		}
		FallingAbove.drop(level, pos);
		if (level.getBlockEntity(pos) instanceof LaunchPlateBlockEntity plate && plate.pair() != null
				&& (plate.other() == null || !canStay(level, pos, state.getValue(FACE)))) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), UPDATE_ALL);
		}
	}

	/** A player who is not sneaking gets the plate's options to edit. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof LaunchPlateBlockEntity plate) {
			FixturePayloads.openPlate(serverPlayer, plate);
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * Anything that touches the cell may be launched, but for the gun's shot, the gun pedestal, what a
	 * player holds, arrows, paintings and other hanging entities.
	 */
	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects,
			boolean intersects) {
		if (level instanceof ServerLevel server && !(entity instanceof PortalProjectileEntity) && !(entity instanceof AbstractArrow)
				&& !(entity instanceof HangingEntity) && !(entity instanceof GunPedestalEntity) && !GrabHolding.isHeld(entity)
				&& level.getBlockEntity(pos) instanceof LaunchPlateBlockEntity plate) {
			plate.touch(server, entity);
		}
	}

	/** The block has no item of its own: the plate's item is another class. */
	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return new ItemStack(PortalGunFixtures.LAUNCH_PLATE_ITEM);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new LaunchPlateBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null
				: createTickerHelper(type, PortalGunFixtures.LAUNCH_PLATE_BLOCK_ENTITY, LaunchPlateBlockEntity::serverTick);
	}
}
