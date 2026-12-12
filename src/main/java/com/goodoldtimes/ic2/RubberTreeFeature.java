package com.goodoldtimes.ic2;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import com.goodoldtimes.ic2.RubberWoodBlock.Resin;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * The rubber tree of IndustrialCraft 2, grown by the sapling and by the world generation. It needs
 * dirt or grass below and air (or the sapling) where the trunk starts; the free height above, up to
 * {@link #MAX_ROOM}, is the room. Below a room of 2 nothing grows. The trunk takes half the room
 * plus a random part of the other half; each trunk block grew with the tree, and some carry a wet
 * resin hole on a random side, on a chance that starts at {@link #FIRST_HOLE_CHANCE} in 100 and
 * falls by {@link #HOLE_CHANCE_STEP} with each hole. Leaves fill the 5 x 5 around the trunk from
 * the third trunk block up (lower on short trees): the inner 3 x 3 always, the edges by a chance
 * that thins toward the top, never the corners; a spike of leaves tops the trunk. Only air is
 * replaced.
 */
public record RubberTreeFeature() implements Feature {
	public static final MapCodec<RubberTreeFeature> CODEC = MapCodec.unit(RubberTreeFeature::new);

	/** Most free blocks counted above the base. */
	public static final int MAX_ROOM = 8;
	/** Chance in 100 of a hole on the first trunk block (a roll of 0 to 99 at or below it). */
	public static final int FIRST_HOLE_CHANCE = 25;
	/** The hole chance falls by this much with each hole. */
	public static final int HOLE_CHANCE_STEP = 10;

	@Override
	public MapCodec<RubberTreeFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		int room = room(level, origin);
		if (room < 2) {
			return false;
		}
		int height = room / 2 + random.nextInt(room - room / 2 + 1);
		Set<BlockPos> trunk = new LinkedHashSet<>();
		Set<BlockPos> leaves = new LinkedHashSet<>();
		int holeChance = FIRST_HOLE_CHANCE;
		for (int i = 0; i < height; i++) {
			BlockPos pos = origin.above(i);
			BlockState wood = Ic2Resources.RUBBER_WOOD.defaultBlockState().setValue(RubberWoodBlock.RESIN, Resin.NATURAL);
			if (random.nextInt(100) <= holeChance) {
				holeChance -= HOLE_CHANCE_STEP;
				wood = wood.setValue(RubberWoodBlock.RESIN, Resin.WET)
						.setValue(RubberWoodBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random));
			}
			setBlock(level, pos, wood);
			trunk.add(pos);
			if (height < 4 || height < 7 && i > 1 || i > 2) {
				layer(level, random, pos, i, height, leaves);
			}
		}
		int spike = height / 4 + random.nextInt(2);
		for (int i = 0; i <= spike; i++) {
			BlockPos pos = origin.above(height + i);
			if (level.isEmptyBlock(pos)) {
				leaves.add(pos);
			}
		}
		placeLeaves(level, trunk, leaves);
		return true;
	}

	/**
	 * The room above {@code base}: 0 without dirt or grass below ({@code #minecraft:dirt} or
	 * {@code #minecraft:grass_blocks}) or with something other than air
	 * or the sapling at the base; else 1 plus the air blocks right above, up to {@link #MAX_ROOM}.
	 */
	public static int room(WorldGenLevel level, BlockPos base) {
		BlockState here = level.getBlockState(base);
		BlockState ground = level.getBlockState(base.below());
		if (!(ground.is(BlockTags.DIRT) || ground.is(BlockTags.GRASS_BLOCKS)) || !(here.isAir() || here.is(Ic2Resources.RUBBER_SAPLING))) {
			return 0;
		}
		int room = 1;
		while (room < MAX_ROOM && level.isEmptyBlock(base.above(room))) {
			room++;
		}
		return room;
	}

	/**
	 * The leaves of trunk block {@code i}: the 5 x 5 around it without the corners, the inner 3 x 3
	 * always, each edge block on one chance in {@code i + 4 - height} (at least 1).
	 */
	private static void layer(WorldGenLevel level, RandomSource random, BlockPos pos, int i, int height, Set<BlockPos> leaves) {
		int chance = Math.max(1, i + 4 - height);
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				boolean innerX = Math.abs(dx) < 2;
				boolean innerZ = Math.abs(dz) < 2;
				boolean grows = innerX && innerZ
						|| innerX && random.nextInt(chance) == 0
						|| innerZ && random.nextInt(chance) == 0;
				BlockPos leaf = pos.offset(dx, 0, dz);
				if (grows && !leaves.contains(leaf) && level.isEmptyBlock(leaf)) {
					leaves.add(leaf);
				}
			}
		}
	}

	/**
	 * Places the leaves with the game's distance to the trunk already set (a walk through the
	 * leaves themselves), so that none decays before its first update.
	 */
	private void placeLeaves(WorldGenLevel level, Set<BlockPos> trunk, Set<BlockPos> leaves) {
		Map<BlockPos, Integer> distance = new HashMap<>();
		Deque<BlockPos> queue = new ArrayDeque<>();
		for (BlockPos pos : trunk) {
			distance.put(pos, 0);
			queue.add(pos);
		}
		while (!queue.isEmpty()) {
			BlockPos pos = queue.poll();
			int next = distance.get(pos) + 1;
			if (next >= LeavesBlock.DECAY_DISTANCE) {
				continue;
			}
			for (Direction side : Direction.values()) {
				BlockPos neighbour = pos.relative(side);
				if (leaves.contains(neighbour) && !distance.containsKey(neighbour)) {
					distance.put(neighbour, next);
					queue.add(neighbour);
				}
			}
		}
		for (BlockPos pos : leaves) {
			setBlock(level, pos, Ic2Resources.RUBBER_LEAVES.defaultBlockState()
					.setValue(LeavesBlock.DISTANCE, distance.getOrDefault(pos, LeavesBlock.DECAY_DISTANCE)));
		}
	}
}
