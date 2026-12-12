package com.goodoldtimes.ic2.machine;

/**
 * The electrolyzer: not on the EU network. It works against one neighbouring storage block,
 * storing its surplus in water cells above 70 % and giving it back below 30 %.
 */
public final class ElectrolyzerRule {
	/** EU stored per electrolyzed water cell. */
	public static final int CELL_ENERGY = 20000;
	/** The storage gives energy at this fill or above. */
	public static final double DRAIN_AT = 0.7;
	/** The storage takes energy back at this fill or below. */
	public static final double POWER_AT = 0.3;

	/** The neighbouring storage block. */
	public interface Storage {
		int energy();

		int capacity();

		/** 1 BatBox, 2 MFE, 3 MFSU. */
		int tier();

		void setEnergy(int energy);
	}

	/** The electrolyzer's two slots. */
	public interface Cells {
		/** A water cell in the input and room for one more electrolyzed cell in the output. */
		boolean canElectrolyze();

		/** An electrolyzed cell in the output and room for one more water cell in the input. */
		boolean canRecover();

		/** One water cell becomes one electrolyzed water cell. */
		void electrolyze();

		/** One electrolyzed water cell becomes one water cell. */
		void recover();
	}

	private int energy;

	/** EU held inside, toward the next cell or back to the storage. */
	public int energy() {
		return energy;
	}

	public void setEnergy(int energy) {
		this.energy = Math.max(0, energy);
	}

	/** EU moved per tick by the storage's tier: 2, 8, 32. */
	public static int rate(int tier) {
		return switch (tier) {
			case 2 -> 8;
			case 3 -> 32;
			default -> 2;
		};
	}

	/** EU gained from undoing one electrolyzed cell next to a storage of this tier. */
	public static int recovered(int tier) {
		return 12000 + 2000 * tier;
	}

	/**
	 * One game tick against a neighbouring storage.
	 *
	 * @return whether it moved energy or a cell this tick (lit)
	 */
	public boolean tick(Storage storage, Cells cells) {
		boolean active = false;
		int rate = rate(storage.tier());
		if (fill(storage) >= DRAIN_AT && cells.canElectrolyze()) {
			storage.setEnergy(storage.energy() - rate);
			energy += rate;
			if (energy >= CELL_ENERGY) {
				energy -= CELL_ENERGY;
				cells.electrolyze();
			}
			active = true;
		}
		if (fill(storage) <= POWER_AT && (energy > 0 || cells.canRecover())) {
			if (energy > 0) {
				int out = Math.min(rate, energy);
				energy -= out;
				storage.setEnergy(storage.energy() + out);
			} else {
				energy += recovered(storage.tier());
				cells.recover();
			}
			active = true;
		}
		return active;
	}

	private static double fill(Storage storage) {
		return (double) storage.energy() / storage.capacity();
	}
}
