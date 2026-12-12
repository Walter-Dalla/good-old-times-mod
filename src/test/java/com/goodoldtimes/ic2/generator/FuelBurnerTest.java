package com.goodoldtimes.ic2.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.IntUnaryOperator;

import org.junit.jupiter.api.Test;

/** The fuel generator's rule, with a fake slot and no game. */
class FuelBurnerTest {
	private static final IntUnaryOperator NO_CHARGE = stored -> 0;
	private static final IntUnaryOperator TAKES_NOTHING = amount -> amount;

	/** A stack of one kind of item; a consumed item with a remainder becomes one remainder. */
	private static final class FakeSlot implements FuelSlot {
		boolean lava;
		int burnTime;
		int count;
		boolean remainder;
		int remainders;

		FakeSlot(int burnTime, int count) {
			this.burnTime = burnTime;
			this.count = count;
		}

		@Override
		public boolean lavaBucket() {
			return lava && count > 0;
		}

		@Override
		public int burnTime() {
			return count > 0 ? burnTime : 0;
		}

		@Override
		public void consume() {
			count--;
			if (remainder) {
				remainders++;
			}
		}
	}

	private final GeneratorBuffer buffer = new GeneratorBuffer(GeneratorKind.GENERATOR);

	@Test
	void oneItemOf1600BurnTicksGives400FuelTicks() {
		FakeSlot slot = new FakeSlot(1600, 2);
		FuelBurner burner = new FuelBurner(slot);

		assertTrue(burner.gain());

		assertEquals(1600 / 4, burner.fuel());
		assertEquals(1600 / 4, burner.fuelOfItem());
		assertEquals(1, slot.count);
	}

	@Test
	void withATakerForEveryPacketOneItemDeliversItsFuelTicksTimesTen() {
		FakeSlot slot = new FakeSlot(1600, 1);
		FuelBurner burner = new FuelBurner(slot);
		int[] delivered = {0};
		int producing = 0;

		for (int i = 0; i < 1000; i++) {
			if (buffer.tick(burner, NO_CHARGE, amount -> {
				delivered[0] += amount;
				return 0;
			})) {
				producing++;
			}
		}

		assertEquals(1600 / 4, producing);
		assertEquals(producing * GeneratorKind.GENERATOR.packet(), delivered[0]);
		assertEquals(0, buffer.stored());
		assertEquals(0, slot.count);
	}

	@Test
	void withNoTakerTheBufferEndsAtTheCapacityAndTheFuelStillRunsOut() {
		FakeSlot slot = new FakeSlot(1600, 1);
		FuelBurner burner = new FuelBurner(slot);
		buffer.setStored(3000);

		for (int i = 0; i < 1000; i++) {
			buffer.tick(burner, NO_CHARGE, TAKES_NOTHING);
		}

		assertEquals(GeneratorKind.GENERATOR.buffer(), buffer.stored());
		assertEquals(0, burner.fuel());
	}

	@Test
	void aFullBufferTakesNoNewItem() {
		FakeSlot slot = new FakeSlot(1600, 1);
		FuelBurner burner = new FuelBurner(slot);
		buffer.setStored(GeneratorKind.GENERATOR.buffer() - GeneratorKind.GENERATOR.packet() + 1);

		buffer.tick(burner, NO_CHARGE, TAKES_NOTHING);

		assertEquals(1, slot.count);
		assertEquals(0, burner.fuel());
	}

	@Test
	void anItemWithARemainderLeavesIt() {
		FakeSlot slot = new FakeSlot(1600, 1);
		slot.remainder = true;
		FuelBurner burner = new FuelBurner(slot);

		assertTrue(burner.gain());

		assertEquals(1, slot.remainders);
	}

	@Test
	void burnTimeZeroIsRefused() {
		FakeSlot slot = new FakeSlot(0, 1);
		FuelBurner burner = new FuelBurner(slot);

		assertFalse(burner.gain());

		assertEquals(0, burner.fuel());
		assertEquals(1, slot.count);
	}

	@Test
	void aBurnTimeBelowFourGivesNothingAndIsRefused() {
		FakeSlot slot = new FakeSlot(3, 1);
		FuelBurner burner = new FuelBurner(slot);

		assertFalse(burner.gain());

		assertEquals(1, slot.count);
	}

	@Test
	void theLavaBucketIsRefused() {
		FakeSlot slot = new FakeSlot(20000, 1);
		slot.lava = true;
		FuelBurner burner = new FuelBurner(slot);

		assertFalse(burner.gain());

		assertEquals(0, burner.fuel());
		assertEquals(1, slot.count);
	}
}
