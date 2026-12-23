package com.goodoldtimes.ic2.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ic2.generator.TankFakes.FakeTankSlot;
import com.goodoldtimes.ic2.generator.TankFakes.Taker;

/** The geothermal generator's lava tank, with a fake slot and no game. */
class GeothermalTankTest {
	private final FakeTankSlot slot = new FakeTankSlot();
	private final GeothermalTank tank = new GeothermalTank(slot);
	private final GeneratorBuffer buffer = new GeneratorBuffer(GeneratorKind.GEOTHERMAL);

	@Test
	void oneBucketGivesOneProducingTickPerLavaUnitAt20EuEach() {
		slot.fill = TankSlot.Fill.BUCKET;
		Taker taker = new Taker();

		for (int i = 0; i < 3000; i++) {
			taker.tick(buffer, tank);
		}

		assertEquals(GeothermalTank.PORTION, taker.producing);
		assertEquals(taker.producing * GeneratorKind.GEOTHERMAL.packet(), taker.eu);
		assertEquals(1, slot.emptyBuckets);
		assertEquals(0, tank.fuel());
	}

	@Test
	void aLavaCellIsConsumedAndAddsAPortion() {
		slot.fill = TankSlot.Fill.CELL;

		assertTrue(tank.gain());

		assertEquals(GeothermalTank.PORTION, tank.fuel());
		assertEquals(1, slot.cellsUsed);
		assertEquals(0, slot.emptyBuckets);
	}

	@Test
	void aPortionIsTakenOnlyWhileAWholeOneFits() {
		tank.setFuel(GeothermalTank.TANK - GeothermalTank.PORTION + 1);
		slot.fill = TankSlot.Fill.BUCKET;
		assertFalse(tank.gain());
		assertEquals(TankSlot.Fill.BUCKET, slot.fill);

		tank.setFuel(GeothermalTank.TANK - GeothermalTank.PORTION);
		assertTrue(tank.gain());
		assertEquals(GeothermalTank.TANK, tank.fuel());
	}

	@Test
	void itAsksForFuelWhileTheTankIsNotAboveItsMaximum() {
		tank.setFuel(GeothermalTank.TANK);
		assertTrue(tank.needsFuel(GeneratorKind.GEOTHERMAL.buffer(), 20, GeneratorKind.GEOTHERMAL.buffer()));
		tank.setFuel(GeothermalTank.TANK + 1);
		assertFalse(tank.needsFuel(0, 20, GeneratorKind.GEOTHERMAL.buffer()));
	}

	@Test
	void pouredLavaIsTakenUpToTheRoomAndCountsHalf() {
		assertEquals(0, tank.fill(3000));
		assertEquals(1500, tank.fuel());

		tank.setFuel(GeothermalTank.TANK - 1000);
		assertEquals(2000, tank.fill(3000));
		assertEquals(23500, tank.fuel());

		tank.setFuel(GeothermalTank.TANK - 10);
		assertEquals(2990, tank.fill(3000));
		assertEquals(23995, tank.fuel());

		tank.setFuel(GeothermalTank.TANK);
		assertEquals(3000, tank.fill(3000));
		assertEquals(GeothermalTank.TANK, tank.fuel());
	}

	@Test
	void pipedLavaIsTakenUpToTheRoomAndCountsWhole() {
		assertEquals(3000, tank.add(3000));
		assertEquals(3000, tank.fuel());

		tank.setFuel(GeothermalTank.TANK - 10);
		assertEquals(10, tank.add(3000));
		assertEquals(GeothermalTank.TANK, tank.fuel());

		assertEquals(0, tank.add(1));
		assertEquals(GeothermalTank.TANK, tank.fuel());

		tank.setFuel(GeothermalTank.TANK + 5);
		assertEquals(0, tank.add(1));
		assertEquals(GeothermalTank.TANK + 5, tank.fuel());
	}

	@Test
	void aFullBufferBurnsNoLava() {
		tank.setFuel(GeothermalTank.PORTION);
		buffer.setStored(GeneratorKind.GEOTHERMAL.buffer());

		for (int i = 0; i < 100; i++) {
			buffer.tick(tank, TankFakes.NO_CHARGE, TankFakes.TAKES_NOTHING);
		}

		assertEquals(GeothermalTank.PORTION, tank.fuel());
	}
}
