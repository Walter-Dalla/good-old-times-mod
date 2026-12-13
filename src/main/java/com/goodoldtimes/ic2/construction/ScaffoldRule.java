package com.goodoldtimes.ic2.construction;

/**
 * The support rule of IndustrialCraft 2's scaffolds, with no game class: each scaffold keeps a
 * strength, the number of blocks it may still reach sideways from its support. A scaffold
 * standing on a pillar (a column of scaffolds of its kind down to a solid block, or the solid
 * block itself) gets the kind's standard strength; otherwise one less than the strongest
 * scaffold of its kind below it or on its four sides. Below 0 it falls. A scaffold on a pillar
 * can be reinforced to a higher strength that it keeps while the pillar stands. Spec:
 * {@code docs/modpack/industrialcraft-2-construcao.md}.
 */
public final class ScaffoldRule {
	/** Strength a scaffold falls at. */
	public static final int FALLS = -1;

	/** The two scaffolds: standard and reinforced strength, and how many reinforcing items one reinforcement takes. */
	public enum Kind {
		/** Wooden: standard 2, reinforced 5 with two sticks. */
		WOOD(2, 5, 2),
		/** Iron: standard 5, reinforced 12 with one iron fence. */
		IRON(5, 12, 1);

		private final int standard;
		private final int reinforced;
		private final int reinforcingCost;

		Kind(int standard, int reinforced, int reinforcingCost) {
			this.standard = standard;
			this.reinforced = reinforced;
			this.reinforcingCost = reinforcingCost;
		}

		/** Strength of a scaffold standing on a pillar. */
		public int standard() {
			return standard;
		}

		/** Strength of a reinforced scaffold, also the highest any scaffold of the kind reaches. */
		public int reinforced() {
			return reinforced;
		}

		/** Sticks (wood) or iron fences (iron) one reinforcement takes from the hand. */
		public int reinforcingCost() {
			return reinforcingCost;
		}
	}

	/** What a support check does to a scaffold: its new strength ({@link #FALLS} or less = it falls) and whether it loses its reinforcement. */
	public record Update(int strength, boolean losesReinforcement) {
		public boolean falls() {
			return strength <= FALLS;
		}
	}

	private ScaffoldRule() {
	}

	/**
	 * Strength a scaffold gets from what is around it. {@code onPillar}: the block below is a
	 * pillar. {@code neighbours}: the strengths of the scaffolds of the same kind below and on the
	 * four sides (0 where there is none); each counts at most at the reinforced strength.
	 */
	public static int strengthFrom(Kind kind, boolean onPillar, int... neighbours) {
		int strength = onPillar ? kind.standard() + 1 : 0;
		for (int neighbour : neighbours) {
			strength = Math.max(strength, Math.min(neighbour, kind.reinforced()));
		}
		return strength - 1;
	}

	/**
	 * The support check of a scaffold of strength {@code own}: a reinforced one keeps its strength
	 * while it is a pillar ({@code pillar}: it and the scaffolds below it stand on a solid block);
	 * when it is not, it loses the reinforcement and takes {@code fromNeighbours}, as any other
	 * scaffold does.
	 */
	public static Update check(Kind kind, int own, boolean pillar, int fromNeighbours) {
		if (own >= kind.reinforced()) {
			return pillar ? new Update(own, false) : new Update(fromNeighbours, true);
		}
		return new Update(fromNeighbours, false);
	}

	/** A scaffold can be reinforced when it is not already and it is a pillar. */
	public static boolean canReinforce(Kind kind, int own, boolean pillar) {
		return own != kind.reinforced() && pillar;
	}
}
