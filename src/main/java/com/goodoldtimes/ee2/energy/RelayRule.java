package com.goodoldtimes.ee2.energy;

import java.util.function.ToIntFunction;

/**
 * One antimatter relay: it passes the packets of the collectors on, stores what nobody takes, burns items and drains
 * a Klein star for more, and gives its stock to its neighbours and to a second star. Spec, with the quirks kept from
 * the original: {@code docs/modpack/equivalent-exchange-2-energia.md}. Pure: no game class.
 *
 * <p>Slots: 0 is burnt or drained, the last holds the star to charge, those between refill slot 0.
 */
public final class RelayRule implements EmcNode {
	private final RelayLevel level;
	private final MachineSlots slots;
	private final Neighbours neighbours;
	private final ToIntFunction<MachineStack> emc;
	private final int last;
	private int stock;
	private int accumulated;
	private int counter;

	/** @param emc value of one item of a stack as it is, wear and charge counted; 0 = none */
	public RelayRule(RelayLevel level, MachineSlots slots, Neighbours neighbours, ToIntFunction<MachineStack> emc) {
		this.level = level;
		this.slots = slots;
		this.neighbours = neighbours;
		this.emc = emc;
		this.last = level.slots() - 1;
	}

	/** Puts back what was saved. What was received since the last tick is not saved: the original loses it. */
	public void load(int stock, int counter) {
		this.stock = stock;
		this.counter = counter;
	}

	/** Scaled EMC stored. */
	public int stock() {
		return stock;
	}

	/** Changes the stock from outside the tick. */
	public void setStock(int stock) {
		this.stock = stock;
	}

	/** Ticks until the next item may burn; saved with the stock. */
	public int counter() {
		return counter;
	}

	/** Scaled EMC received since the last tick. */
	public int accumulated() {
		return accumulated;
	}

	@Override
	public int relayBonus() {
		return level.bonus();
	}

	@Override
	public boolean isRelay() {
		return true;
	}

	@Override
	public boolean receive(int scaled, boolean commit) {
		if (passAll(scaled, commit)) {
			return true;
		}
		// The packets received since the last tick are not counted.
		if (stock > level.maximum() * SCALE - scaled) {
			return false;
		}
		if (commit) {
			accumulated += scaled;
		}
		return true;
	}

	/**
	 * One tick.
	 *
	 * @param reciprocal {@link TimeFactorRule#reciprocal}
	 */
	public void tick(float reciprocal) {
		int output = (int) (level.output() * reciprocal);
		stock += accumulated;
		accumulated = 0;
		drainStar(output);
		if (counter <= 0 && canBurn()) {
			counter = level.burnInterval();
			burn();
		}
		if (stock >= output) {
			sendAll(output);
			chargeStar(output);
		}
		if (counter > 0) {
			counter--;
		}
	}

	private boolean passAll(int scaled, boolean commit) {
		int takers = takers(scaled);
		if (takers == 0) {
			return false;
		}
		if (!commit) {
			return true;
		}
		int part = scaled / takers;
		if (part < 1) {
			return false;
		}
		// Every side again: one that refused the whole may take the part.
		for (int side = 0; side < Neighbours.SIDES; side++) {
			give(part, side, true);
		}
		return true;
	}

	private void sendAll(int output) {
		int takers = takers(output);
		int part = takers == 0 ? 0 : output / takers;
		if (part < 1) {
			return;
		}
		for (int side = 0; side < Neighbours.SIDES; side++) {
			// The stock never reaches 0, and the round ends for every side left, taker or not.
			if (stock - part <= 0) {
				return;
			}
			if (give(part, side, true)) {
				stock -= part;
			}
		}
	}

	private int takers(int scaled) {
		int takers = 0;
		for (int side = 0; side < Neighbours.SIDES; side++) {
			if (give(scaled, side, false)) {
				takers++;
			}
		}
		return takers;
	}

	private boolean give(int scaled, int side, boolean commit) {
		EmcNode node = neighbours.at(side);
		return node != null && !node.isRelay() && node.receive(scaled, commit);
	}

	private void drainStar(int output) {
		MachineStack star = slots.get(0);
		if (star == null || !star.isStar()) {
			return;
		}
		long points = Math.min(Math.min((long) output * star.starLevel(), star.points()), level.maximum() - stock / SCALE);
		if (points > 0) {
			stock += (int) points * SCALE;
			slots.set(0, star.withPoints(star.points() - points));
		}
	}

	private void chargeStar(int output) {
		MachineStack star = slots.get(last);
		if (star == null || !star.isStar() || stock <= SCALE) {
			return;
		}
		long points = Math.min(Math.min((long) output * star.starLevel(), stock / SCALE), star.room());
		if (points > 0) {
			stock -= (int) points * SCALE;
			slots.set(last, star.withPoints(star.points() + points));
		}
	}

	/** Refills slot 0 and says whether it burns; a Klein star counts, and is drained instead. */
	private boolean canBurn() {
		for (int slot = last - 1; slot >= 1 && slots.get(0) == null; slot--) {
			MachineStack stack = slots.get(slot);
			if (stack != null && emc.applyAsInt(stack) > 0) {
				slots.set(0, stack);
				slots.set(slot, null);
			}
		}
		MachineStack fuel = slots.get(0);
		if (fuel == null) {
			return false;
		}
		if (fuel.isStar()) {
			return true;
		}
		int value = emc.applyAsInt(fuel);
		return value > 0 && stock / SCALE + value <= level.maximum();
	}

	private void burn() {
		MachineStack fuel = slots.get(0);
		if (!fuel.isStar()) {
			stock += emc.applyAsInt(fuel) * SCALE;
			slots.set(0, fuel.less());
		}
	}
}
