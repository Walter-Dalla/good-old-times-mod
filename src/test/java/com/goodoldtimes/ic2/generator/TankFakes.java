package com.goodoldtimes.ic2.generator;

import java.util.function.IntUnaryOperator;

/** Shared fakes of the tank generators' tests. */
final class TankFakes {
	static final IntUnaryOperator NO_CHARGE = stored -> 0;
	static final IntUnaryOperator TAKES_NOTHING = amount -> amount;

	private TankFakes() {
	}

	/** One slot holding one container at a time; a drained bucket becomes an empty bucket. */
	static final class FakeTankSlot implements TankSlot {
		Fill fill = Fill.NONE;
		int emptyBuckets;
		int cellsUsed;

		@Override
		public Fill fill() {
			return fill;
		}

		@Override
		public void drain() {
			if (fill == Fill.BUCKET) {
				emptyBuckets++;
			} else if (fill == Fill.CELL) {
				cellsUsed++;
			}
			fill = Fill.NONE;
		}
	}

	/** Counts the producing ticks and the EU a network that takes everything receives. */
	static final class Taker implements IntUnaryOperator {
		int eu;
		int producing;

		@Override
		public int applyAsInt(int amount) {
			eu += amount;
			return 0;
		}

		void tick(GeneratorBuffer buffer, GeneratorBuffer.Fuel fuel) {
			if (buffer.tick(fuel, NO_CHARGE, this)) {
				producing++;
			}
		}
	}
}
