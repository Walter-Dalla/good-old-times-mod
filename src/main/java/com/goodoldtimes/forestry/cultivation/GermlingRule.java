package com.goodoldtimes.forestry.cultivation;

import java.util.Set;
import java.util.function.IntUnaryOperator;

/**
 * The farm germlings, with no game class: what a planter plants in place of a sapling or a mushroom.
 * A random tick with the right light above succeeds on one draw in {@link Kind#growChance}; the first
 * success makes the germling mature, the next one grows it.
 */
public final class GermlingRule {
	/** Least light above a tree germling for it to grow. */
	public static final int TREE_MIN_LIGHT = 9;
	/** Most light above a mushroom germling for it to grow. */
	public static final int MUSHROOM_MAX_LIGHT = 7;
	/** Least light at its own block for a germling without the open sky to stay. */
	public static final int SURVIVAL_LIGHT = 8;

	public static final String OAK_SAPLING = "minecraft:oak_sapling";
	public static final String RUBBER_SAPLING = "good-old-times:rubber_sapling";
	public static final String BROWN_MUSHROOM = "minecraft:brown_mushroom";
	public static final String RED_MUSHROOM = "minecraft:red_mushroom";

	private static final Set<String> GROUND = Set.of(
			"good-old-times:humus", "good-old-times:bog_earth", "minecraft:mycelium");

	/** The three germlings. */
	public enum Kind {
		SAPLING(15),
		RUBBER(8),
		MUSHROOM(10);

		private final int growChance;

		Kind(int growChance) {
			this.growChance = growChance;
		}

		/** A random tick with the right light succeeds on one draw in this many. */
		public int growChance() {
			return growChance;
		}

		private boolean growsIn(int lightAbove) {
			return this == MUSHROOM ? lightAbove <= MUSHROOM_MAX_LIGHT : lightAbove >= TREE_MIN_LIGHT;
		}
	}

	/** What a random tick does. */
	public enum Step {
		NOTHING,
		/** The germling becomes mature. */
		MATURE,
		/** The tree or the mushroom grows in its place. */
		GROW
	}

	/** The colour of a grown mushroom. */
	public enum Mushroom {
		BROWN,
		RED
	}

	private GermlingRule() {
	}

	/**
	 * One random tick. It never asks {@link #survives}.
	 *
	 * @param lightAbove the light of the block above the germling
	 * @param chance answers a draw in {@code [0, bound)}; asked only when the light is right
	 */
	public static Step tick(Kind kind, boolean mature, int lightAbove, IntUnaryOperator chance) {
		if (!kind.growsIn(lightAbove) || chance.applyAsInt(kind.growChance) != 0) {
			return Step.NOTHING;
		}
		return mature ? Step.GROW : Step.MATURE;
	}

	/** Whether the germling is mature after a growth without room, from a tick or from bone meal. */
	public static boolean afterFailedGrowth() {
		return false;
	}

	/** Whether a germling, of any kind, stands on the block with this id. */
	public static boolean standsOn(String ground) {
		return GROUND.contains(ground);
	}

	/**
	 * Whether the light lets a germling, of any kind, stay. Asked only when a neighbour changes: a
	 * mushroom germling grows in a dark cave and still falls there at the first change beside it.
	 */
	public static boolean survives(int lightAtBlock, boolean seesSky) {
		return lightAtBlock >= SURVIVAL_LIGHT || seesSky;
	}

	/** The id of the one item a germling gives when it breaks. */
	public static String drop(Kind kind, IntUnaryOperator chance) {
		return switch (kind) {
			case SAPLING -> OAK_SAPLING;
			case RUBBER -> RUBBER_SAPLING;
			case MUSHROOM -> chance.applyAsInt(2) == 0 ? BROWN_MUSHROOM : RED_MUSHROOM;
		};
	}

	/** The mushroom a random tick grows: always the brown one. */
	public static Mushroom grownByTick() {
		return Mushroom.BROWN;
	}

	/** The mushroom a bone meal grows: either one. */
	public static Mushroom grownByBoneMeal(IntUnaryOperator chance) {
		return chance.applyAsInt(2) == 0 ? Mushroom.BROWN : Mushroom.RED;
	}
}
