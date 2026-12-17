package com.goodoldtimes.forestry;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.forestry.cultivation.FarmTrees;
import com.goodoldtimes.forestry.cultivation.GermlingRule;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.RubberWoodBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Grows a farm germling into the tree or the mushroom that {@link FarmTrees} plans for it. */
public final class FarmGrowth {
	/** Tells the clients and no neighbour, so no germling around is asked whether it may stay. */
	private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	private FarmGrowth() {
	}

	/**
	 * Grows the germling at {@code pos}, as its own tick does: mature or not, in any light.
	 *
	 * @return false when there is no room or the ground is wrong, the germling then being immature,
	 *     and when {@code pos} holds no germling
	 */
	public static boolean grow(ServerLevel level, BlockPos pos, RandomSource random) {
		return grow(level, pos, random, GermlingRule.grownByTick());
	}

	/** As {@link #grow}, with the mushroom a bone meal gives. */
	static boolean growWithBoneMeal(ServerLevel level, BlockPos pos, RandomSource random) {
		return grow(level, pos, random, GermlingRule.grownByBoneMeal(random::nextInt));
	}

	private static boolean grow(ServerLevel level, BlockPos pos, RandomSource random, GermlingRule.Mushroom colour) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof GermlingBlock germling)) {
			return false;
		}
		FarmTrees.Space space = new LevelSpace(level, pos);
		List<FarmTrees.Cell> cells = switch (germling.kind()) {
			case SAPLING -> FarmTrees.tree(space, random::nextInt);
			case RUBBER -> FarmTrees.rubberTree(space, random::nextInt);
			case MUSHROOM -> FarmTrees.mushroom(space, colour);
		};
		if (cells.isEmpty()) {
			level.setBlock(pos, state.setValue(GermlingBlock.MATURE, GermlingRule.afterFailedGrowth()), QUIET);
			return false;
		}
		// Gone before its ground changes, or it would break and drop its sapling.
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
		int top = cells.stream().filter(cell -> isTrunk(cell.what())).mapToInt(FarmTrees.Cell::dy).max().orElse(0);
		for (FarmTrees.Cell cell : cells) {
			level.setBlock(pos.offset(cell.dx(), cell.dy(), cell.dz()), state(cell, top), Block.UPDATE_ALL);
		}
		return true;
	}

	private static boolean isTrunk(FarmTrees.What what) {
		return switch (what) {
			case OAK_LOG, RUBBER_WOOD, HOLE_NORTH, HOLE_SOUTH, HOLE_WEST, HOLE_EAST -> true;
			default -> false;
		};
	}

	private static BlockState state(FarmTrees.Cell cell, int top) {
		return switch (cell.what()) {
			case SAND -> Blocks.SAND.defaultBlockState();
			case DIRT -> Blocks.DIRT.defaultBlockState();
			case OAK_LOG -> Blocks.OAK_LOG.defaultBlockState();
			case OAK_LEAVES -> leaves(Blocks.OAK_LEAVES, cell, top);
			case RUBBER_WOOD -> Ic2Resources.RUBBER_WOOD.defaultBlockState().setValue(RubberWoodBlock.RESIN, RubberWoodBlock.Resin.NONE);
			case HOLE_NORTH -> hole(Direction.NORTH);
			case HOLE_SOUTH -> hole(Direction.SOUTH);
			case HOLE_WEST -> hole(Direction.WEST);
			case HOLE_EAST -> hole(Direction.EAST);
			case RUBBER_LEAVES -> leaves(Ic2Resources.RUBBER_LEAVES, cell, top);
			case MUSHROOM_STEM -> Blocks.MUSHROOM_STEM.defaultBlockState().setValue(HugeMushroomBlock.UP, false)
					.setValue(HugeMushroomBlock.DOWN, false);
			case BROWN_CAP -> cap(Blocks.BROWN_MUSHROOM_BLOCK, cell);
			case RED_CAP -> cap(Blocks.RED_MUSHROOM_BLOCK, cell);
		};
	}

	/** With its distance to the trunk already set, so that it does not decay before its first update. */
	private static BlockState leaves(Block block, FarmTrees.Cell cell, int top) {
		int distance = Math.abs(cell.dx()) + Math.abs(cell.dz()) + Math.max(0, cell.dy() - top);
		return block.defaultBlockState().setValue(LeavesBlock.DISTANCE, distance);
	}

	private static BlockState hole(Direction side) {
		return Ic2Resources.RUBBER_WOOD.defaultBlockState().setValue(RubberWoodBlock.RESIN, RubberWoodBlock.Resin.WET)
				.setValue(RubberWoodBlock.FACING, side);
	}

	/** Skin on top and on the sides that face away from the stem. */
	private static BlockState cap(Block block, FarmTrees.Cell cell) {
		return block.defaultBlockState()
				.setValue(HugeMushroomBlock.UP, true)
				.setValue(HugeMushroomBlock.DOWN, false)
				.setValue(HugeMushroomBlock.WEST, cell.dx() < 0)
				.setValue(HugeMushroomBlock.EAST, cell.dx() > 0)
				.setValue(HugeMushroomBlock.NORTH, cell.dz() < 0)
				.setValue(HugeMushroomBlock.SOUTH, cell.dz() > 0);
	}

	/** The blocks around the germling, by offset from it. */
	private record LevelSpace(ServerLevel level, BlockPos origin) implements FarmTrees.Space {
		@Override
		public @Nullable String blockAt(int dx, int dy, int dz) {
			BlockPos pos = origin.offset(dx, dy, dz);
			return level.isOutsideBuildHeight(pos) ? null : BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString();
		}

		/** Leaves of any wood count: in 1.2.5 they were solid for what grows, so those in the way stay. */
		@Override
		public boolean isSolid(int dx, int dy, int dz) {
			BlockState state = level.getBlockState(origin.offset(dx, dy, dz));
			return state.isSolidRender() || state.is(BlockTags.LEAVES);
		}
	}
}
