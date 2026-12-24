package com.goodoldtimes.ic2.item;

import com.goodoldtimes.ic2.energy.EuSide;

/**
 * What a right-click of a wrench on a block does: turn it, take it out (whole or as its normal
 * drops), refuse for lack of energy, or nothing. The spec is the "Chave inglesa" section of
 * {@code docs/modpack/industrialcraft-2-ferramentas.md}.
 */
public final class WrenchRule {
	/** Uses of the plain wrench: 1.2.5 declared 160 and broke it only past them. */
	public static final int PLAIN_USES = 161;
	/** EU the electric wrench pays per use. */
	public static final int EU_PER_USE = 50;
	/** Charge, transfer limit and tier of the electric wrench. */
	public static final int ELECTRIC_CAPACITY = 12000;
	public static final int ELECTRIC_LIMIT = 250;
	public static final int ELECTRIC_TIER = 1;

	private WrenchRule() {
	}

	/** The two wrenches. */
	public enum Wrench {
		/** Pays in durability and always pays: it breaks when a use takes it past its uses. */
		PLAIN,
		/** Pays {@link #EU_PER_USE} EU per use, only with the whole amount in its own charge. */
		ELECTRIC
	}

	/** The acts of a wrench and the uses each one costs. */
	public enum Act {
		TURN(1),
		REMOVE(10),
		LOSSLESS_REMOVE(200);

		private final int uses;

		Act(int uses) {
			this.uses = uses;
		}

		/** Uses of a wrench: durability points of the plain one, multiples of 50 EU of the electric. */
		public int uses() {
			return uses;
		}
	}

	/** The blocks of the mod that answer to the wrench. */
	public enum Target {
		BATBOX(true, true, 1.0f),
		MFE(true, true, 1.0f),
		MFSU(true, true, 1.0f),
		LV_TRANSFORMER(true, true, 1.0f),
		MV_TRANSFORMER(true, true, 1.0f),
		HV_TRANSFORMER(true, true, 1.0f),
		GENERATOR(false, true, 0.9f),
		GEOTHERMAL_GENERATOR(false, true, 0.9f),
		WATER_MILL(false, true, 0.9f),
		SOLAR_PANEL(false, true, 0.9f),
		WIND_MILL(false, true, 0.9f),
		MACERATOR(false, true, 0.85f),
		EXTRACTOR(false, true, 0.85f),
		COMPRESSOR(false, true, 0.85f),
		RECYCLER(false, true, 0.85f),
		CANNING_MACHINE(false, true, 0.85f),
		INDUCTION_FURNACE(false, true, 0.8f),
		MASS_FABRICATOR(false, true, 0.7f),
		IRON_FURNACE(false, true, 1.0f),
		ELECTRIC_FURNACE(false, true, 1.0f),
		ELECTROLYZER(false, true, 1.0f),
		PUMP(false, true, 1.0f),
		MINER(false, true, 1.0f),
		TELEPORTER(false, true, 1.0f),
		TESLA_COIL(false, true, 1.0f),
		MAGNETIZER(false, true, 1.0f),
		TERRAFORMER(false, true, 1.0f),
		CROPMATRON(false, true, 1.0f),
		PERSONAL_SAFE(false, true, 1.0f),
		TRADE_O_MAT(false, true, 1.0f),
		NUCLEAR_REACTOR(false, true, 0.8f),
		REACTOR_CHAMBER(false, true, 0.8f),
		ROTARY_MACERATOR(Turn.HORIZONTAL, true, 1.0f),
		SINGULARITY_COMPRESSOR(Turn.HORIZONTAL, true, 1.0f),
		CENTRIFUGE_EXTRACTOR(Turn.HORIZONTAL, true, 1.0f),
		LV_SOLAR_ARRAY(Turn.NONE, true, 1.0f),
		MV_SOLAR_ARRAY(Turn.NONE, true, 1.0f),
		HV_SOLAR_ARRAY(Turn.NONE, true, 1.0f),
		CABLE(false, false, 0.0f);

		private final Turn turn;
		private final boolean removable;
		private final float dropChance;

		/** @param turns whether the block turns to any face ({@link Turn#ANY_FACE}) or never ({@link Turn#NONE}) */
		Target(boolean turns, boolean removable, float dropChance) {
			this(turns ? Turn.ANY_FACE : Turn.NONE, removable, dropChance);
		}

		Target(Turn turn, boolean removable, float dropChance) {
			this.turn = turn;
			this.removable = removable;
			this.dropChance = dropChance;
		}

		/** Which faces the wrench can turn the block to. */
		public Turn turn() {
			return turn;
		}

		/** Whether the wrench can turn the block at all (to some face but the current one). */
		public boolean turns() {
			return turn != Turn.NONE;
		}

		/** Whether the wrench can take the block out. */
		public boolean removable() {
			return removable;
		}

		/** Chance that a removal gives the block itself instead of its normal drops. */
		public float dropChance() {
			return dropChance;
		}

		/** Whether the block, now facing {@code facing}, may be turned to {@code wanted}. */
		public boolean canTurn(EuSide facing, EuSide wanted) {
			if (facing == wanted) {
				return false;
			}
			return switch (turn) {
				case NONE -> false;
				case ANY_FACE -> true;
				case HORIZONTAL -> wanted != EuSide.UP && wanted != EuSide.DOWN;
			};
		}
	}

	/** The faces a target can be turned to: never, any of the six, or only the four horizontal ones. */
	public enum Turn {
		NONE,
		ANY_FACE,
		HORIZONTAL
	}

	/** What the click does. */
	public enum Kind {
		/** The block turns to {@link Click#face()}. */
		TURN,
		/** The block comes out; whole when {@link Click#wholeBlock()}, else as its normal drops. */
		REMOVE,
		/** Lossless removal the electric wrench cannot pay: a message, no cost, nothing else. */
		NOT_ENOUGH_ENERGY,
		/** Nothing happens and nothing is paid. */
		NONE
	}

	/**
	 * The outcome of a click.
	 *
	 * @param kind       what happens
	 * @param face       the face asked for (meaningful for {@link Kind#TURN})
	 * @param wholeBlock whether a removal gives the block itself
	 * @param cost       durability points (plain) or EU (electric) to take from the wrench
	 */
	public record Click(Kind kind, EuSide face, boolean wholeBlock, int cost) {
	}

	/**
	 * The face a click asks for.
	 *
	 * @param clicked  the face of the block that was clicked
	 * @param facing   the face the block points to now
	 * @param sneaking whether the player sneaks
	 * @param alt      whether the IC2 Alt key is held
	 */
	public static EuSide face(EuSide clicked, EuSide facing, boolean sneaking, boolean alt) {
		EuSide[] sides = EuSide.values();
		if (alt) {
			return sides[(facing.ordinal() + (sneaking ? 5 : 1)) % sides.length];
		}
		return sneaking ? clicked.opposite() : clicked;
	}

	/** What an act costs the wrench: durability points for the plain one, EU for the electric. */
	public static int cost(Wrench wrench, Act act) {
		return wrench == Wrench.PLAIN ? act.uses() : act.uses() * EU_PER_USE;
	}

	/**
	 * Whether the wrench can pay an act.
	 *
	 * @param charge the electric wrench's own charge; ignored for the plain one, which always pays
	 */
	public static boolean canPay(Wrench wrench, Act act, int charge) {
		return wrench == Wrench.PLAIN || charge >= cost(wrench, act);
	}

	/**
	 * The whole click of a wrench on a block.
	 *
	 * @param wrench   which wrench
	 * @param charge   the electric wrench's own charge (ignored for the plain one)
	 * @param lossless whether the electric wrench is in lossless mode (ignored for the plain one)
	 * @param target   the block clicked
	 * @param clicked  the face clicked
	 * @param facing   the face the block points to now
	 * @param sneaking whether the player sneaks
	 * @param alt      whether the IC2 Alt key is held
	 * @param roll     a random number from 0 (inclusive) to 1 (exclusive), read only for a removal
	 *                 that is not lossless
	 */
	public static Click click(Wrench wrench, int charge, boolean lossless, Target target, EuSide clicked,
			EuSide facing, boolean sneaking, boolean alt, float roll) {
		EuSide face = face(clicked, facing, sneaking, alt);
		if (!canPay(wrench, Act.TURN, charge)) {
			return new Click(Kind.NONE, face, false, 0);
		}
		if (target.canTurn(facing, face)) {
			return new Click(Kind.TURN, face, false, cost(wrench, Act.TURN));
		}
		if (!target.removable() || !canPay(wrench, Act.REMOVE, charge)) {
			return new Click(Kind.NONE, face, false, 0);
		}
		if (wrench == Wrench.ELECTRIC && lossless && target.dropChance() < 1.0f) {
			if (!canPay(wrench, Act.LOSSLESS_REMOVE, charge)) {
				return new Click(Kind.NOT_ENOUGH_ENERGY, face, false, 0);
			}
			return new Click(Kind.REMOVE, face, true, cost(wrench, Act.LOSSLESS_REMOVE));
		}
		return new Click(Kind.REMOVE, face, roll <= target.dropChance(), cost(wrench, Act.REMOVE));
	}
}
