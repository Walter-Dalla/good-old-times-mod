package com.goodoldtimes.ic2.device;

import java.util.Random;

/**
 * The IndustrialCraft 2 terraformer ({@code docs/modpack/industrialcraft-2-terraformador.md}
 * § Terraformador): its energy, where it aims and what one tick costs. The program that changes
 * the column is a {@link Program} ({@link TerraformProgram}); the world is a {@link World}.
 */
public final class TerraformRule {
	public static final int CAPACITY = 100_000;
	/** The largest packet it takes; a larger one blows it up. */
	public static final int MAX_INPUT = 512;
	/** Idle ticks the active look outlasts: it goes out on the idle tick after the count passed this. */
	public static final int IDLE_TICKS = 30;
	/** The cap of failed attempts in the spread of a fresh aim. */
	public static final int MAX_FAILED = 4;
	/** What {@link World#firstBlockFrom} and {@link World#firstSolidBlockFrom} return for a column with nothing found. */
	public static final int NO_BLOCK = Integer.MIN_VALUE;

	/** What one tick did. */
	public enum Outcome {
		/** No program, or not enough energy for one try. */
		IDLE,
		/** The program changed the column: full price paid. */
		HIT,
		/** The program found nothing to do: a tenth of the price paid. */
		MISS
	}

	/**
	 * The blocks a program reads and writes, by what they were in 1.2.5. Today's blocks of each are
	 * listed in the spec (§ Os blocos da 1.2.5 hoje); anything else is {@link #OTHER}.
	 */
	public enum Kind {
		AIR, WATER, ICE, SNOW_LAYER, SNOW_BLOCK, GRASS_BLOCK, DIRT, FARMLAND, SAND, GRAVEL, STONE,
		LOG, PLANKS, LEAVES, SAPLING, TALL_GRASS, POPPY, DANDELION, WHEAT, BROWN_MUSHROOM, RED_MUSHROOM,
		PUMPKIN, MYCELIUM, MUSHROOM_BLOCK, FIRE, RUBBER_WOOD, RUBBER_LEAVES, RUBBER_SAPLING, OTHER
	}

	/** A terraforming program: its range, its price per hit and what it does to a column. */
	public interface Program {
		int range();

		/** EU paid for a hit; a miss pays a tenth. */
		int cost();

		/**
		 * Works on column {@code x}, {@code z}.
		 *
		 * @param y the height of the terraformer
		 * @return whether the column changed (a hit)
		 */
		boolean terraform(World world, int x, int z, int y, Random random);
	}

	/** The world around a terraformer, as a program sees it. */
	public interface World {
		/** The lowest height of the world; the column searches stop above it. */
		int minY();

		Kind kind(int x, int y, int z);

		/** Whether the block is a full opaque cube (stone, dirt, sand; not water, leaves or plants). */
		boolean solid(int x, int y, int z);

		/** Puts the plain form of {@code kind} (the first block of its row in the spec); {@link Kind#AIR} clears it. */
		void set(int x, int y, int z, Kind kind);

		/** Puts a {@link Kind#LOG} or {@link Kind#LEAVES} of the same wood as the log at {@code fromX}, {@code fromY}, {@code fromZ}. */
		void setLike(int x, int y, int z, Kind kind, int fromX, int fromY, int fromZ);

		/** Whether a snow layer could go there: the block can be replaced and a snow layer stands on the one below. */
		boolean canHoldSnowLayer(int x, int y, int z);

		/** Grows the sapling there into its tree at once; nothing when the tree has no room. */
		void growSapling(int x, int y, int z);

		/** Grows the small mushroom there into a giant one of its colour; whether it grew. */
		boolean growMushroom(int x, int y, int z);

		/** Makes the wheat there fully grown. */
		void ripen(int x, int y, int z);

		/** Starts the rain of the world. */
		void startRain();

		/** The id of the biome of column {@code x}, {@code z}, such as {@code minecraft:plains}. */
		String biomeAt(int x, int z);

		/** Sets the biome of the column holding {@code x}, {@code z}, from the bottom of the world to the top. */
		void setBiome(int x, int z, String biome);

		/** The first block that is not air going down from {@code y} to just above {@link #minY}; {@link #NO_BLOCK} when none. */
		default int firstBlockFrom(int x, int z, int y) {
			for (; y > minY(); y--) {
				if (kind(x, y, z) != Kind.AIR) {
					return y;
				}
			}
			return NO_BLOCK;
		}

		/** The first {@link #solid} block going down from {@code y} to just above {@link #minY}; {@link #NO_BLOCK} when none. */
		default int firstSolidBlockFrom(int x, int z, int y) {
			for (; y > minY(); y--) {
				if (solid(x, y, z)) {
					return y;
				}
			}
			return NO_BLOCK;
		}
	}

	private int energy;
	private int failed;
	private boolean hasLastHit;
	private int lastX;
	private int lastZ;
	private boolean active;
	private int idleTicks;

	public int energy() {
		return energy;
	}

	public void setEnergy(int energy) {
		this.energy = Math.max(0, Math.min(CAPACITY, energy));
	}

	public int failedAttempts() {
		return failed;
	}

	public boolean hasLastHit() {
		return hasLastHit;
	}

	public int lastX() {
		return lastX;
	}

	public int lastZ() {
		return lastZ;
	}

	public boolean active() {
		return active;
	}

	/** Whether the network should send energy: at most {@link #CAPACITY} − {@link #MAX_INPUT} stored. */
	public boolean demandsEnergy() {
		return energy <= CAPACITY - MAX_INPUT;
	}

	/** Whether a packet of {@code amount} EU blows the terraformer up. */
	public static boolean overloads(int amount) {
		return amount > MAX_INPUT;
	}

	/** Takes {@code amount} EU (not an overload); returns what did not fit. */
	public int inject(int amount) {
		int room = CAPACITY - energy;
		if (amount > room) {
			energy = CAPACITY;
			return amount - room;
		}
		energy += amount;
		return 0;
	}

	/**
	 * One tick of the terraformer at {@code x}, {@code y}, {@code z}.
	 *
	 * @param program the program in its slot, or {@code null} for none
	 */
	public Outcome tick(World world, Program program, int x, int y, int z, Random random) {
		Outcome outcome = Outcome.IDLE;
		if (program != null && energy >= program.cost()) {
			int aimX;
			int aimZ;
			if (hasLastHit) {
				int r = program.range() / 10;
				aimX = lastX - random.nextInt(r + 1) + random.nextInt(r + 1);
				aimZ = lastZ - random.nextInt(r + 1) + random.nextInt(r + 1);
			} else {
				failed = Math.min(failed, MAX_FAILED);
				int r = program.range() * (failed + 1) / 5;
				aimX = x - random.nextInt(r + 1) + random.nextInt(r + 1);
				aimZ = z - random.nextInt(r + 1) + random.nextInt(r + 1);
			}
			if (program.terraform(world, aimX, aimZ, y, random)) {
				energy -= program.cost();
				failed = 0;
				hasLastHit = true;
				lastX = aimX;
				lastZ = aimZ;
				outcome = Outcome.HIT;
			} else {
				energy -= program.cost() / 10;
				failed++;
				hasLastHit = false;
				outcome = Outcome.MISS;
			}
		}
		if (outcome != Outcome.IDLE) {
			idleTicks = 0;
			active = true;
		} else if (active && idleTicks++ > IDLE_TICKS) {
			active = false;
		}
		return outcome;
	}
}
