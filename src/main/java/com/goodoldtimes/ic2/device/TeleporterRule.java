package com.goodoldtimes.ic2.device;

/**
 * The teleporter's weight, cost and energy drain. The spec is the "Teletransportador" section of
 * {@code docs/modpack/industrialcraft-2-aparelhos.md}.
 */
public final class TeleporterRule {
	/** Weight of an animal. */
	public static final int ANIMAL_WEIGHT = 100;
	/** Weight of a player before inventory and armour. */
	public static final int PLAYER_WEIGHT = 1000;
	/** Weight of any other living entity. */
	public static final int OTHER_WEIGHT = 500;
	/** Weight a full stack, or a worn armour piece, adds to a player. */
	public static final int STACK_WEIGHT = 100;
	/** Distance at or above which a player's jump earns the far-away advancement. */
	public static final double FAR_AWAY = 1000.0;
	/** Height of a player's feet above the target teleporter's bottom on arrival. */
	public static final double PLAYER_ARRIVAL = 1.0;
	/** Height of any other entity's feet above the target teleporter's bottom on arrival. */
	public static final double OTHER_ARRIVAL = 1.5;

	private static final double DISTANCE_OFFSET = 10.0;
	private static final double DISTANCE_EXPONENT = 0.7;
	private static final double COST_FACTOR = 5.0;

	/** The weight category of a living entity. */
	public enum Kind {
		ANIMAL,
		PLAYER,
		OTHER
	}

	private TeleporterRule() {
	}

	/**
	 * The weight of an entity of {@code kind}. For a player, {@code slotCount[i]} and
	 * {@code slotMax[i]} are the count and the max stack size of each non-empty inventory stack,
	 * and {@code armourPieces} the armour pieces worn; the arrays are ignored for the other kinds.
	 */
	public static int weight(Kind kind, int[] slotCount, int[] slotMax, int armourPieces) {
		return switch (kind) {
			case ANIMAL -> ANIMAL_WEIGHT;
			case OTHER -> OTHER_WEIGHT;
			case PLAYER -> {
				int weight = PLAYER_WEIGHT;
				for (int i = 0; i < slotCount.length; i++) {
					weight += STACK_WEIGHT * slotCount[i] / slotMax[i];
				}
				yield weight + STACK_WEIGHT * armourPieces;
			}
		};
	}

	/** EU a jump of {@code weight} over {@code distance} blocks (between the two teleporters) costs. */
	public static int cost(int weight, double distance) {
		return (int) (weight * Math.pow(distance + DISTANCE_OFFSET, DISTANCE_EXPONENT) * COST_FACTOR);
	}

	/** Whether a jump of {@code distance} blocks earns the far-away advancement: players only, {@link #FAR_AWAY} or more. */
	public static boolean awardsFarAway(Kind kind, double distance) {
		return kind == Kind.PLAYER && distance >= FAR_AWAY;
	}

	/** Height of the entity's feet above the target teleporter's bottom on arrival. */
	public static double arrival(Kind kind) {
		return kind == Kind.PLAYER ? PLAYER_ARRIVAL : OTHER_ARRIVAL;
	}

	/**
	 * What each source gives of {@code cost}: equal shares in rounds, a share being what is left
	 * divided by the sources still in, rounded up; the sources give in their order and one that
	 * holds the share or less gives all it has and leaves. A source with nothing takes no part.
	 * The caller checks first that the sum of {@code stored} is at least {@code cost}.
	 *
	 * @return the EU taken from each source, in the order of {@code stored}
	 */
	public static int[] drain(int cost, int[] stored) {
		int[] left = stored.clone();
		int[] taken = new int[stored.length];
		int in = 0;
		for (int energy : left) {
			if (energy > 0) {
				in++;
			}
		}
		int energy = cost;
		while (energy > 0 && in > 0) {
			int share = (energy + in - 1) / in;
			for (int i = 0; i < left.length; i++) {
				if (left[i] <= 0 || energy <= 0) {
					continue;
				}
				share = Math.min(share, energy);
				int give = Math.min(left[i], share);
				left[i] -= give;
				taken[i] += give;
				energy -= give;
				if (left[i] == 0) {
					in--;
				}
			}
		}
		return taken;
	}
}
