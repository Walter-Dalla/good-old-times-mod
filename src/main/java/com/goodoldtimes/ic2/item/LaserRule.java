package com.goodoldtimes.ic2.item;

import java.util.ArrayList;
import java.util.List;

/**
 * The mining laser: its seven modes and the step of a beam. The spec is the "Laser de mineração"
 * section of {@code docs/modpack/industrialcraft-2-ferramentas.md}.
 */
public final class LaserRule {
	/** Charge, transfer limit and tier of the laser. */
	public static final int CAPACITY = 200000;
	public static final int LIMIT = 120;
	public static final int TIER = 2;
	/** A beam starts this far below the eyes. */
	public static final double EYE_DROP = 0.1;
	/** Horizontal mode fires only while the eyes (less the drop) are closer than this to the block's centre. */
	public static final double HORIZONTAL_MAX_GAP = 1.5;
	/** Blocks a beam moves per tick. */
	public static final double SPEED = 1.0;
	/** Ticks during which a beam passes through its owner. */
	public static final int OWNER_GRACE_TICKS = 5;
	/** How much an entity's box grows on each side for a beam. */
	public static final double ENTITY_MARGIN = 0.3;
	/** Power lost by a step that hits nothing. */
	public static final float MISS_LOSS = 0.5f;
	/** Chance of each drop of a block the beam breaks. */
	public static final float DROP_CHANCE = 0.9f;
	/** One flammable block in this many leaves fire. */
	public static final int FIRE_ONE_IN = 10;
	/** Power of the explosion of the explosive mode. */
	public static final float EXPLOSION_POWER = 5.0f;
	/** Chance that a block that explosion destroys drops its items. */
	public static final float EXPLOSION_DROP_RATE = 0.85f;

	private LaserRule() {
	}

	/**
	 * Whether the horizontal mode may fire at a clicked block: the eyes, less {@link #EYE_DROP},
	 * must be closer than {@link #HORIZONTAL_MAX_GAP} to the height of the block's centre.
	 *
	 * @param eyeY   the height of the player's eyes
	 * @param blockY the y of the clicked block
	 */
	public static boolean horizontalAimOk(double eyeY, int blockY) {
		return Math.abs(eyeY - EYE_DROP - (blockY + 0.5)) < HORIZONTAL_MAX_GAP;
	}

	/** A direction offset of one beam, in degrees, added to the player's yaw and pitch. */
	public record Offset(int yaw, int pitch) {
	}

	private static final List<Offset> STRAIGHT = List.of(new Offset(0, 0));
	private static final List<Offset> SCATTER_OFFSETS;

	static {
		List<Offset> offsets = new ArrayList<>();
		for (int x = -2; x <= 2; x++) {
			for (int y = -2; y <= 2; y++) {
				offsets.add(new Offset(20 * x, 20 * y));
			}
		}
		SCATTER_OFFSETS = List.copyOf(offsets);
	}

	/** The seven modes, in the order the mode switch walks them. */
	public enum Mode {
		MINING(1250, Float.POSITIVE_INFINITY, 5.0f, Integer.MAX_VALUE, false, false),
		LOW_FOCUS(100, 4.0f, 5.0f, 1, false, false),
		LONG_RANGE(5000, Float.POSITIVE_INFINITY, 20.0f, Integer.MAX_VALUE, false, false),
		HORIZONTAL(3000, Float.POSITIVE_INFINITY, 5.0f, Integer.MAX_VALUE, false, false),
		SUPER_HEAT(2500, Float.POSITIVE_INFINITY, 8.0f, Integer.MAX_VALUE, true, false),
		SCATTER(10000, Float.POSITIVE_INFINITY, 12.0f, Integer.MAX_VALUE, false, false),
		EXPLOSIVE(5000, Float.POSITIVE_INFINITY, 12.0f, Integer.MAX_VALUE, false, true);

		private final int cost;
		private final float range;
		private final float power;
		private final int blockBreaks;
		private final boolean smelts;
		private final boolean explosive;

		Mode(int cost, float range, float power, int blockBreaks, boolean smelts, boolean explosive) {
			this.cost = cost;
			this.range = range;
			this.power = power;
			this.blockBreaks = blockBreaks;
			this.smelts = smelts;
			this.explosive = explosive;
		}

		/** EU per shot (horizontal: per shot fired from a click on a block). */
		public int cost() {
			return cost;
		}

		/** Range of each beam, in blocks; infinite for most modes. */
		public float range() {
			return range;
		}

		/** Starting power of each beam. */
		public float power() {
			return power;
		}

		/** Blocks each beam may break; {@link Integer#MAX_VALUE} for no limit. */
		public int blockBreaks() {
			return blockBreaks;
		}

		/** Whether the beam smelts what it breaks. */
		public boolean smelts() {
			return smelts;
		}

		/** Whether the beam explodes at its first hit or at its end. */
		public boolean explosive() {
			return explosive;
		}

		/** The direction offsets of the beams of one shot: 25 for scatter, one straight beam otherwise. */
		public List<Offset> offsets() {
			return this == SCATTER ? SCATTER_OFFSETS : STRAIGHT;
		}

		/** A fresh beam of this mode. */
		public Beam beam() {
			return new Beam(range, power, blockBreaks);
		}

		/** The mode after this one; after the last comes the first. */
		public Mode next() {
			Mode[] modes = values();
			return modes[(ordinal() + 1) % modes.length];
		}
	}

	/** Power a block takes from a beam. */
	public static float blockCost(float blastResistance) {
		return (blastResistance + 0.3f) / 10.0f;
	}

	/**
	 * The state of a beam between ticks.
	 *
	 * @param range       blocks it may still travel
	 * @param power       power left
	 * @param blockBreaks blocks it may still break
	 */
	public record Beam(float range, float power, int blockBreaks) {
		/** Whether the beam goes on this tick; a beam that does not is removed (explosive ones explode). */
		public boolean alive() {
			return range >= 1.0f && power > 0.0f && blockBreaks > 0;
		}

		/** The beam after a step that hit nothing. */
		public Beam miss() {
			return new Beam(range, power - MISS_LOSS, blockBreaks);
		}

		/** The beam hitting a block it may break: it pays the block's cost and breaks it if power stays at or above 0. */
		public BlockHit hit(float blastResistance) {
			float left = power - blockCost(blastResistance);
			boolean breaks = left >= 0.0f;
			return new BlockHit(new Beam(range, left, breaks ? blockBreaks - 1 : blockBreaks), breaks);
		}

		/** The beam after super-heat found a smelting result: its power drops to 0. */
		public Beam spent() {
			return new Beam(range, 0.0f, blockBreaks);
		}

		/** The beam after moving {@code distance} blocks. */
		public Beam moved(double distance) {
			return new Beam((float) (range - distance), power, blockBreaks);
		}

		/** Damage, and seconds of fire, dealt to an entity hit: the whole part of the power, nothing at 0 or less. */
		public int entityDamage() {
			int damage = (int) power;
			return Math.max(damage, 0);
		}
	}

	/**
	 * A block hit.
	 *
	 * @param beam   the beam afterwards
	 * @param breaks whether the block breaks
	 */
	public record BlockHit(Beam beam, boolean breaks) {
	}
}
