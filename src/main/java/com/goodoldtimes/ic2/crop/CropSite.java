package com.goodoldtimes.ic2.crop;

import java.util.Set;

/**
 * The world around one crop stick, as the crop rules read it. The crop stick block entity implements
 * it; tests use fakes. Block ids are full id strings ({@code "minecraft:dirt"}); every kind of air
 * answers {@link #AIR}.
 */
public interface CropSite {
	String AIR = "minecraft:air";

	/** Biome kinds that change humidity and nutrients. A biome may have more than one. */
	enum Biome {
		RIVER, SWAMP, FOREST, JUNGLE, DESERT, MUSHROOM
	}

	/** The four horizontal neighbours, in the order the crossing rule asks them. */
	enum Side {
		WEST(-1, 0), EAST(1, 0), NORTH(0, -1), SOUTH(0, 1);

		public final int dx;
		public final int dz;

		Side(int dx, int dz) {
			this.dx = dx;
			this.dz = dz;
		}
	}

	/** Light level at the stick, the larger of sky and block light. */
	int lightLevel();

	/** Whether the block above the stick sees the sky. */
	boolean skyAbove();

	/** The kinds of the biome the stick stands in. */
	Set<Biome> biome();

	/** Moisture of the farmland below (0 to 7); 0 for any other block. */
	int farmlandMoisture();

	/** Height of the stick. */
	int y();

	/**
	 * Whether the block at the stick's height, offset by {@code dx} and {@code dz}, is a solid full
	 * block or another crop stick; {@code (0, 0)} is the stick itself.
	 */
	boolean closedAt(int dx, int dz);

	/** Id of the block {@code depth} blocks under the stick (1 = right below). */
	String blockBelow(int depth);

	/** Whether the stick's position receives a redstone signal from a neighbour. */
	boolean powered();

	/** The state of the crop stick on that side, or {@code null} when there is no crop stick there. */
	CropState neighbour(Side side);

	/** Id of the block on that side, at the stick's height. */
	String blockAt(Side side);

	/** Id of the block on that side, one block lower. */
	String blockUnder(Side side);

	/** Turns the block on that side, one lower, into grass and puts tall grass on it. */
	void overgrow(Side side);

	/** Something touching the plant: walking through it or clicking it. */
	interface Walker {
		/** A living thing (a mob or a player). */
		boolean living();

		boolean falling();

		boolean sprinting();

		boolean player();

		boolean sneaking();

		/** Gives it poison (level I) for that many ticks. */
		void poison(int ticks);

		/** Hurts it by that amount. */
		void hurt(float amount);
	}
}
