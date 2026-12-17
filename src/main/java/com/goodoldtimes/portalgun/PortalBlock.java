package com.goodoldtimes.portalgun;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.PlacementRule;
import com.goodoldtimes.portalgun.rule.PortalPlane;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One cell of an open portal ({@code docs/modpack/portal-gun-portais.md}, section "Bloco do portal"): no
 * collision, nothing to aim at, drawn by its own renderer, light 11. Its data lives in
 * {@link PortalBlockEntity}; portals open and close only through {@link PortalNetwork}.
 *
 * <p>The portal closes when the other cell is no longer its pair, when its support fails
 * ({@link PlacementRule#stays}) and when either cell is removed by anything; sand, red sand or
 * gravel right above a cell falls ({@code docs/modpack/portal-gun-portais.md}, section "Quando fecha").
 *
 * <p>The two cells of a portal spawner are this block too, with {@link #OPEN} false while no portal is
 * open there: a thin plate to aim at, no light, and any block may take its place (section "Criador de
 * portais").
 */
public class PortalBlock extends BaseEntityBlock {
	/** Whether a portal is open on the cell; false only on a spawner's cell with none. */
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
	/** Thickness, in pixels, of the plate a spawner's cell with no portal shows to the aim. */
	private static final double PLATE = 1.6;

	public PortalBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(OPEN, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(OPEN);
	}

	/**
	 * Empty on an open portal: the cell cannot be aimed at nor hit. A spawner's cell with no portal
	 * is a plate against its support, so that a player can break it.
	 */
	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		if (state.getValue(OPEN) || !(level.getBlockEntity(pos) instanceof PortalBlockEntity portal) || portal.spawner() == null) {
			return Shapes.empty();
		}
		return switch (PortalNetwork.faceOf(portal.spawner().plane())) {
			case DOWN -> box(0.0, 16.0 - PLATE, 0.0, 16.0, 16.0, 16.0);
			case UP -> box(0.0, 0.0, 0.0, 16.0, PLATE, 16.0);
			case NORTH -> box(0.0, 0.0, 16.0 - PLATE, 16.0, 16.0, 16.0);
			case SOUTH -> box(0.0, 0.0, 0.0, 16.0, 16.0, PLATE);
			case WEST -> box(16.0 - PLATE, 0.0, 0.0, 16.0, 16.0, 16.0);
			case EAST -> box(0.0, 0.0, 0.0, PLATE, 16.0, 16.0);
		};
	}

	/** A spawner's cell with no portal gives way to a block placed on it. */
	@Override
	protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
		return !state.getValue(OPEN);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		dropSandAbove(level, pos);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, @Nullable Orientation orientation,
			boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighbor, orientation, movedByPiston);
		if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof PortalBlockEntity portal && portal.hasData()
				&& (!isPairOf(server, portal) || !stays(server, pos, portal.plane()))) {
			PortalNetwork.of(server).close(server, pos);
		}
		if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof PortalBlockEntity portal && portal.spawner() != null
				&& (portal.otherSpawnerCell() == null || !stays(server, pos, portal.spawner().plane()))) {
			PortalNetwork.removeSpawner(server, pos);
		}
		dropSandAbove(level, pos);
	}

	/**
	 * A cell removed by anything (an explosion, water flowing in, a piston, a command) closes its
	 * portal. The network removes the cell from its records before it sets the cells to air, so its
	 * own closing finds nothing to close here.
	 */
	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		PortalNetwork.of(level).close(level, pos);
	}

	private static boolean stays(ServerLevel level, BlockPos pos, PortalPlane plane) {
		return PlacementRule.stays(PortalNetwork.cellsOf(level), plane, new PlacementRule.Pos(pos.getX(), pos.getY(), pos.getZ()));
	}

	/** Whether the other cell of {@code portal} still is a cell of the same portal that points back. */
	private static boolean isPairOf(ServerLevel level, PortalBlockEntity portal) {
		BlockPos pair = portal.pair();
		return pair != null && level.getBlockState(pair).is(PortalGun.PORTAL)
				&& level.getBlockEntity(pair) instanceof PortalBlockEntity other && other.hasData()
				&& other.key().equals(portal.key()) && other.colour() == portal.colour() && portal.getBlockPos().equals(other.pair());
	}

	/** Sand, red sand or gravel right above the cell falls: the portal does not hold it up. */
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

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new PortalBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, PortalGun.PORTAL_BLOCK_ENTITY, PortalBlockEntity::serverTick);
	}
}
