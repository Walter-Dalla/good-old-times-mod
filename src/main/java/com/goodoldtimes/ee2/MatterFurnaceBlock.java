package com.goodoldtimes.ee2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.machine.FurnaceLevel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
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
import net.minecraft.world.phys.BlockHitResult;

/** A matter furnace. Its front faces the player who placed it; burning changes its light and its particles, not its look. */
public class MatterFurnaceBlock extends BaseEntityBlock {
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	private static final int PORTAL_PARTICLES = 4;

	private final FurnaceLevel furnaceLevel;

	public MatterFurnaceBlock(Properties properties, FurnaceLevel furnaceLevel) {
		super(properties);
		this.furnaceLevel = furnaceLevel;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
	}

	public FurnaceLevel furnaceLevel() {
		return furnaceLevel;
	}

	/** Opens the furnace; a sneaking player never opens it. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MatterFurnaceBlockEntity furnace) {
			player.openMenu(furnace);
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * Smoke and a flame at the front, and four portal particles that fly off along x, or along z when a dark matter
	 * furnace stands beside it on x; the red matter furnace looks for the dark one too.
	 */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(LIT)) {
			return;
		}
		Direction front = state.getValue(FACING);
		double height = pos.getY() + random.nextFloat() * 6.0 / 16.0;
		double aside = random.nextFloat() * 0.6 - 0.3;
		double x = pos.getX() + 0.5 + (front.getAxis() == Direction.Axis.X ? front.getStepX() * 0.52 : aside);
		double z = pos.getZ() + 0.5 + (front.getAxis() == Direction.Axis.Z ? front.getStepZ() * 0.52 : aside);
		level.addParticle(ParticleTypes.SMOKE, x, height, z, 0.0, 0.0, 0.0);
		level.addParticle(ParticleTypes.FLAME, x, height, z, 0.0, 0.0, 0.0);

		boolean alongZ = level.getBlockState(pos.west()).is(Ee2Machines.DARK_MATTER_FURNACE)
				|| level.getBlockState(pos.east()).is(Ee2Machines.DARK_MATTER_FURNACE);
		for (int i = 0; i < PORTAL_PARTICLES; i++) {
			int side = random.nextBoolean() ? 1 : -1;
			double middle = 0.5 + 0.25 * side;
			double away = random.nextFloat() * 2.0 * side;
			double px = pos.getX() + (alongZ ? random.nextFloat() : middle);
			double py = pos.getY() + random.nextFloat();
			double pz = pos.getZ() + (alongZ ? middle : random.nextFloat());
			level.addParticle(ParticleTypes.PORTAL, px, py, pz, alongZ ? drift(random) : away, drift(random), alongZ ? away : drift(random));
		}
	}

	private static double drift(RandomSource random) {
		return (random.nextFloat() - 0.5) * 0.5;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		// The block entity has already dropped the content.
		Containers.updateNeighboursAfterDestroy(state, level, pos);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new MatterFurnaceBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null
				: createTickerHelper(type, Ee2Machines.MATTER_FURNACE_BLOCK_ENTITY, MatterFurnaceBlockEntity::serverTick);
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
		builder.add(FACING, LIT);
	}
}
