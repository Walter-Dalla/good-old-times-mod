package com.goodoldtimes.ic2.device;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ic2.device.PumpRule.Container;
import com.goodoldtimes.ic2.device.PumpRule.Fluid;

/** The pump's rule on a fake world. */
class PumpRuleTest {
	/** A pump with a source below, a container slot, a chest and a geothermal generator beside. */
	private static final class Site implements PumpRule.Site {
		final List<String> log = new ArrayList<>();
		Fluid below;
		boolean otherBelow;
		Container container = Container.NONE;
		boolean chestBucket;
		/** Lava the generator beside takes; -1 for no generator. */
		int geoTakes = -1;
		int chargeSlot;

		@Override
		public int drawFromChargeSlot(int room) {
			int drawn = Math.min(room, chargeSlot);
			chargeSlot -= drawn;
			return drawn;
		}

		@Override
		public Fluid sourceBelow() {
			return below;
		}

		@Override
		public void clearBelow() {
			log.add("clear " + below);
			below = null;
		}

		@Override
		public boolean pickUpOtherBelow() {
			if (!otherBelow) {
				return false;
			}
			log.add("bucket picks up");
			otherBelow = false;
			container = Container.NONE;
			return true;
		}

		@Override
		public Container container() {
			return container;
		}

		@Override
		public boolean bucketInChestBeside() {
			return chestBucket;
		}

		@Override
		public boolean fillBucketInChestBeside(Fluid fluid) {
			if (!chestBucket) {
				return false;
			}
			log.add("chest " + fluid);
			chestBucket = false;
			return true;
		}

		@Override
		public void fillContainer(Fluid fluid) {
			log.add(container + " " + fluid);
		}

		@Override
		public int offerLava(int amount) {
			if (geoTakes < 0) {
				return amount;
			}
			log.add("geothermal " + geoTakes);
			return amount - geoTakes;
		}
	}

	private static PumpRule ready() {
		PumpRule pump = new PumpRule();
		pump.setEnergy(PumpRule.CAPACITY);
		pump.setCharge(PumpRule.READY);
		return pump;
	}

	@Test
	void numbersOfThePump() {
		assertEquals(200, PumpRule.CAPACITY);
		assertEquals(32, PumpRule.MAX_INPUT);
		assertEquals(200, PumpRule.READY);
		assertEquals(3000, PumpRule.LAVA_OFFER);
		assertEquals(2980, PumpRule.LAVA_DELIVERED_BELOW);
	}

	@Test
	void theFirstPumpTakesTwoHundredTicksAndTwoHundredEu() {
		// Stepped in jshell from the original tick: the 200th tick charges the pump to 200 and pumps.
		Site site = new Site();
		site.below = Fluid.WATER;
		site.container = Container.BUCKET;
		PumpRule pump = new PumpRule();
		pump.setEnergy(200);
		for (int t = 1; t < 200; t++) {
			assertFalse(pump.tick(site));
		}
		assertEquals(1, pump.energy());
		assertEquals(199, pump.charge());
		assertTrue(pump.tick(site));
		assertEquals(0, pump.energy());
		assertEquals(0, pump.charge());
		assertEquals(List.of("clear WATER", "BUCKET WATER"), site.log);
	}

	@Test
	void noEnergyNoCharge() {
		PumpRule pump = new PumpRule();
		pump.tick(new Site());
		assertEquals(0, pump.charge());
	}

	@Test
	void theBlockShowsActiveWhileChargingWithEnergy() {
		Site site = new Site();
		PumpRule pump = new PumpRule();
		pump.setEnergy(10);
		pump.tick(site);
		assertTrue(pump.active());
		pump.setCharge(PumpRule.READY);
		pump.tick(site);
		assertFalse(pump.active());
		pump.setCharge(0);
		pump.setEnergy(0);
		pump.tick(site);
		assertFalse(pump.active());
	}

	@Test
	void canHarvestNeedsReadyAndAContainer() {
		Site site = new Site();
		PumpRule pump = ready();
		assertFalse(pump.canHarvest(site));
		site.chestBucket = true;
		assertTrue(pump.canHarvest(site));
		site.chestBucket = false;
		site.container = Container.CELL;
		assertTrue(pump.canHarvest(site));
		pump.setCharge(199);
		assertFalse(pump.canHarvest(site));
	}

	@Test
	void noContainerLeavesTheSourceInPlace() {
		Site site = new Site();
		site.below = Fluid.LAVA;
		site.geoTakes = 3000;
		PumpRule pump = ready();
		assertFalse(pump.tick(site));
		assertTrue(site.log.isEmpty());
		assertEquals(PumpRule.READY, pump.charge());
	}

	@Test
	void theContainersInOrder() {
		// The slot's bucket before a chest bucket.
		Site site = new Site();
		site.below = Fluid.LAVA;
		site.container = Container.BUCKET;
		site.chestBucket = true;
		ready().tick(site);
		assertEquals(List.of("clear LAVA", "BUCKET LAVA"), site.log);

		// Cells when the slot holds them.
		site = new Site();
		site.below = Fluid.WATER;
		site.container = Container.CELL;
		site.chestBucket = true;
		ready().tick(site);
		assertEquals(List.of("clear WATER", "CELL WATER"), site.log);

		// A bucket in a chest beside when the slot is empty.
		site = new Site();
		site.below = Fluid.WATER;
		site.chestBucket = true;
		PumpRule pump = ready();
		assertTrue(pump.tick(site));
		assertEquals(List.of("clear WATER", "chest WATER"), site.log);
		assertEquals(0, pump.charge());
	}

	@Test
	void lavaGoesFirstToAGeothermalGeneratorThatTakesMoreThanTwenty() {
		// Stepped in jshell: 21 taken of 3000 leaves 2979 (delivered), 20 leaves 2980 (not).
		Site site = new Site();
		site.below = Fluid.LAVA;
		site.container = Container.BUCKET;
		site.geoTakes = 21;
		ready().tick(site);
		assertEquals(List.of("clear LAVA", "geothermal 21"), site.log);

		site = new Site();
		site.below = Fluid.LAVA;
		site.container = Container.BUCKET;
		site.geoTakes = 20;
		ready().tick(site);
		assertEquals(List.of("clear LAVA", "geothermal 20", "BUCKET LAVA"), site.log);

		// Water never goes to the generator.
		site = new Site();
		site.below = Fluid.WATER;
		site.container = Container.BUCKET;
		site.geoTakes = 1000;
		ready().tick(site);
		assertEquals(List.of("clear WATER", "BUCKET WATER"), site.log);
	}

	@Test
	void anotherFluidNeedsTheBucketOfTheSlot() {
		Site site = new Site();
		site.otherBelow = true;
		site.container = Container.CELL;
		PumpRule pump = ready();
		assertFalse(pump.tick(site));
		assertEquals(PumpRule.READY, pump.charge());

		site.container = Container.BUCKET;
		assertTrue(pump.tick(site));
		assertEquals(List.of("bucket picks up"), site.log);
		assertEquals(0, pump.charge());
	}

	@Test
	void theMinerHandsItsFluidToTheSameRule() {
		Site site = new Site();
		site.container = Container.CELL;
		PumpRule pump = ready();
		assertTrue(pump.canHarvest(site));
		assertTrue(pump.pumpThis(site, Fluid.LAVA));
		assertEquals(List.of("CELL LAVA"), site.log);
		assertEquals(0, pump.charge());
	}

	@Test
	void aPacketFillsUpToTheCapacity() {
		PumpRule pump = new PumpRule();
		pump.setEnergy(168);
		assertTrue(pump.demandsEnergy());
		assertEquals(0, pump.inject(32));
		assertFalse(pump.demandsEnergy());
		pump.setEnergy(190);
		assertEquals(22, pump.inject(32));
		assertEquals(200, pump.energy());
	}
}
