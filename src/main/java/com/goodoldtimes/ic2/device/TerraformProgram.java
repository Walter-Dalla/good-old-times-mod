package com.goodoldtimes.ic2.device;

import java.util.List;
import java.util.Random;

import com.goodoldtimes.ic2.device.TerraformRule.Kind;
import com.goodoldtimes.ic2.device.TerraformRule.World;

/**
 * The six terraforming programs ({@code docs/modpack/industrialcraft-2-terraformador.md}
 * § Programas): range, price per hit and what each one does to the column it is aimed at.
 */
public enum TerraformProgram implements TerraformRule.Program {
	CULTIVATION(40, 4000),
	IRRIGATION(60, 3000),
	CHILLING(50, 2000),
	DESERTIFICATION(40, 2500),
	FLATIFICATION(40, 4000),
	MUSHROOM(25, 8000);

	/** The plants of the cultivation, in the order it draws them; the desertification removes them. */
	public static final List<Kind> PLANTS = List.of(Kind.TALL_GRASS, Kind.POPPY, Kind.DANDELION, Kind.SAPLING, Kind.WHEAT,
			Kind.RED_MUSHROOM, Kind.BROWN_MUSHROOM, Kind.PUMPKIN, Kind.RUBBER_SAPLING);
	/** One chance in this many that the irrigation starts the rain. */
	public static final int RAIN_CHANCE = 48_000;
	/** One chance in this many that the desertification sets wood on fire. */
	public static final int FIRE_CHANCE = 15;

	/** How far above the terraformer the search of the first block starts, by program. */
	private static final int NEAR = 10;

	private final int range;
	private final int cost;

	TerraformProgram(int range, int cost) {
		this.range = range;
		this.cost = cost;
	}

	@Override
	public int range() {
		return range;
	}

	@Override
	public int cost() {
		return cost;
	}

	@Override
	public boolean terraform(World world, int x, int z, int y, Random random) {
		return switch (this) {
			case CHILLING -> chill(world, x, z, y);
			case DESERTIFICATION -> desertify(world, x, z, y, random);
			case IRRIGATION -> irrigate(world, x, z, y, random);
			case CULTIVATION, FLATIFICATION, MUSHROOM -> false;
		};
	}

	/**
	 * Swaps the ground of a column from {@code from} to {@code to} (spec § Procuras de coluna).
	 * Downwards: passes the {@code to} blocks from {@code y} down, and the first other block turns
	 * into {@code to} when it is {@code from}. Upwards: the lowest of the {@code from} blocks that
	 * reach up to {@code y} turns into {@code to}.
	 *
	 * @return whether a block turned
	 */
	static boolean switchGround(World world, Kind from, Kind to, int x, int y, int z, boolean upwards) {
		if (upwards) {
			int start = y + 1;
			int at = start;
			while (world.kind(x, at - 1, z) == from) {
				at--;
			}
			if (at == start) {
				return false;
			}
			world.set(x, at, z, to);
			return true;
		}
		while (world.kind(x, y, z) == to) {
			y--;
		}
		if (world.kind(x, y, z) != from) {
			return false;
		}
		world.set(x, y, z, to);
		return true;
	}

	private static boolean chill(World world, int x, int z, int height) {
		int y = world.firstBlockFrom(x, z, height + NEAR);
		if (y == TerraformRule.NO_BLOCK) {
			return false;
		}
		Kind kind = world.kind(x, y, z);
		if (kind == Kind.WATER) {
			world.set(x, y, z, Kind.ICE);
			return true;
		}
		if (kind == Kind.ICE && world.kind(x, y - 1, z) == Kind.WATER) {
			world.set(x, y - 1, z, Kind.ICE);
			return true;
		}
		if (kind == Kind.SNOW_LAYER && surroundedBySnow(world, x, y, z)) {
			world.set(x, y, z, Kind.SNOW_BLOCK);
			return true;
		}
		snowOver(world, x, y, z, kind);
		return false;
	}

	/** A snow layer on top of the block at {@code y} when one fits there, or when the block is ice. */
	private static void snowOver(World world, int x, int y, int z, Kind kind) {
		if (world.canHoldSnowLayer(x, y + 1, z) || kind == Kind.ICE) {
			world.set(x, y + 1, z, Kind.SNOW_LAYER);
		}
	}

	private static boolean surroundedBySnow(World world, int x, int y, int z) {
		return snowHere(world, x + 1, y, z) && snowHere(world, x - 1, y, z) && snowHere(world, x, y, z + 1)
				&& snowHere(world, x, y, z - 1);
	}

	/** Whether the neighbour column has snow at height {@code y} or above; one at the height without snow gets a layer. */
	private static boolean snowHere(World world, int x, int y, int z) {
		int top = world.firstBlockFrom(x, z, y + 16);
		if (top < y) {
			return false;
		}
		Kind kind = world.kind(x, top, z);
		if (kind == Kind.SNOW_LAYER || kind == Kind.SNOW_BLOCK) {
			return true;
		}
		snowOver(world, x, top, z, kind);
		return false;
	}

	private static boolean desertify(World world, int x, int z, int height, Random random) {
		int y = world.firstBlockFrom(x, z, height + NEAR);
		if (y == TerraformRule.NO_BLOCK) {
			return false;
		}
		if (switchGround(world, Kind.DIRT, Kind.SAND, x, y, z, false) || switchGround(world, Kind.GRASS_BLOCK, Kind.SAND, x, y, z, false)
				|| switchGround(world, Kind.FARMLAND, Kind.SAND, x, y, z, false)) {
			switchGround(world, Kind.DIRT, Kind.SAND, x, y, z, false);
			return true;
		}
		Kind kind = world.kind(x, y, z);
		if (kind == Kind.WATER || kind == Kind.SNOW_LAYER || kind == Kind.LEAVES || kind == Kind.RUBBER_LEAVES || PLANTS.contains(kind)) {
			world.set(x, y, z, Kind.AIR);
			return true;
		}
		if (kind == Kind.ICE || kind == Kind.SNOW_BLOCK) {
			world.set(x, y, z, Kind.WATER);
			return true;
		}
		if ((kind == Kind.PLANKS || kind == Kind.LOG || kind == Kind.RUBBER_WOOD) && random.nextInt(FIRE_CHANCE) == 0) {
			world.set(x, y, z, Kind.FIRE);
			return true;
		}
		return false;
	}

	private static boolean irrigate(World world, int x, int z, int height, Random random) {
		if (random.nextInt(RAIN_CHANCE) == 0) {
			world.startRain();
			return true;
		}
		int y = world.firstBlockFrom(x, z, height + NEAR);
		if (y == TerraformRule.NO_BLOCK) {
			return false;
		}
		if (switchGround(world, Kind.SAND, Kind.DIRT, x, y, z, true)) {
			switchGround(world, Kind.SAND, Kind.DIRT, x, y, z, true);
			return true;
		}
		switch (world.kind(x, y, z)) {
			case TALL_GRASS -> {
				return spreadGrass(world, x + 1, y, z, random) || spreadGrass(world, x - 1, y, z, random)
						|| spreadGrass(world, x, y, z + 1, random) || spreadGrass(world, x, y, z - 1, random);
			}
			case SAPLING, RUBBER_SAPLING -> {
				world.growSapling(x, y, z);
				return true;
			}
			case LOG -> {
				world.setLike(x, y + 1, z, Kind.LOG, x, y, z);
				leavesIfEmpty(world, x, y + 2, z, x, y, z);
				leavesIfEmpty(world, x + 1, y + 1, z, x, y, z);
				leavesIfEmpty(world, x - 1, y + 1, z, x, y, z);
				leavesIfEmpty(world, x, y + 1, z + 1, x, y, z);
				leavesIfEmpty(world, x, y + 1, z - 1, x, y, z);
				return true;
			}
			case WHEAT -> {
				world.ripen(x, y, z);
				return true;
			}
			case FIRE -> {
				world.set(x, y, z, Kind.AIR);
				return true;
			}
			default -> {
				return false;
			}
		}
	}

	private static void leavesIfEmpty(World world, int x, int y, int z, int logX, int logY, int logZ) {
		if (world.kind(x, y, z) == Kind.AIR) {
			world.setLike(x, y, z, Kind.LEAVES, logX, logY, logZ);
		}
	}

	/** Half the time nothing; otherwise the top of the neighbour column from {@code y} down: dirt turns to grass, grass grows tall grass. */
	private static boolean spreadGrass(World world, int x, int y, int z, Random random) {
		if (random.nextBoolean()) {
			return false;
		}
		int top = world.firstBlockFrom(x, z, y);
		if (top == TerraformRule.NO_BLOCK) {
			return false;
		}
		Kind kind = world.kind(x, top, z);
		if (kind == Kind.DIRT) {
			world.set(x, top, z, Kind.GRASS_BLOCK);
			return true;
		}
		if (kind == Kind.GRASS_BLOCK) {
			world.set(x, top + 1, z, Kind.TALL_GRASS);
			return true;
		}
		return false;
	}
}
