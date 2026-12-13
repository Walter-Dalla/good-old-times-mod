package com.goodoldtimes.ic2.device;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ic2.device.MinerFakes.Site;
import com.goodoldtimes.ic2.device.MinerSite.Drill;
import com.goodoldtimes.ic2.device.MinerSite.Kind;
import com.goodoldtimes.ic2.device.MinerSite.PipeSlot;

/** The miner's rule on a fake world: a miner at (0, 10, 0). */
class MinerRuleTest {
	private static MinerRule full() {
		MinerRule miner = new MinerRule();
		miner.setEnergy(MinerRule.CAPACITY);
		return miner;
	}

	/** Ticks until the target is gone (a block mined), at most {@code limit}. */
	private static int ticksToMine(MinerRule miner, Site site, int limit) {
		for (int t = 1; t <= limit; t++) {
			if (miner.tick(site)) {
				return t;
			}
		}
		return -1;
	}

	@Test
	void numbersOfTheMiner() {
		assertEquals(1000, MinerRule.CAPACITY);
		assertEquals(32, MinerRule.MAX_INPUT);
		assertEquals(1, MinerRule.CHARGE_TIER);
		assertFalse(new MinerRule().hasTarget());
	}

	@Test
	void miningDrillTakesTwoHundredTicksPerBlock() {
		// Stepped in jshell from the original tick: 1 tick to pick the target, 200 of work,
		// 1000 - 1 - 200 x 2 - 2 x 3 (depth) - 10 (pipe) = 583.
		Site site = new Site(0, 10, 0).shaft(8);
		MinerRule miner = full();
		assertEquals(201, ticksToMine(miner, site, 1000));
		assertEquals(583, miner.energy());
		assertEquals(50, site.drillUsed);
		assertEquals(List.of("break 0,7,0"), site.log);
		assertEquals(Kind.PIPE, site.kind(0, 8, 0));
		assertEquals(Kind.TIP, site.kind(0, 7, 0));
		assertEquals(63, site.pipes);
		assertEquals(MinerRule.NO_TARGET, miner.targetY());
		assertTrue(miner.active());
	}

	@Test
	void diamondDrillTakesFiftyTicksPerBlock() {
		// 1 tick to pick the target, 50 of work: 1000 - 1 - 50 x 16 - 6 - 10 = 183.
		Site site = new Site(0, 10, 0).shaft(8);
		site.drill = Drill.DIAMOND;
		MinerRule miner = full();
		assertEquals(51, ticksToMine(miner, site, 1000));
		assertEquals(183, miner.energy());
		assertEquals(80, site.drillUsed);
		assertEquals(Kind.TIP, site.kind(0, 7, 0));
	}

	@Test
	void theShaftGoesDownPastLayerZero() {
		// Stepped in jshell: tip at 0 under a miner at 5, the target at -1, depth 6:
		// 1000 - 1 - 400 - 12 - 10 = 577.
		Site site = new Site(0, 5, 0).shaft(0);
		MinerRule miner = full();
		miner.tick(site);
		assertTrue(miner.hasTarget());
		assertEquals(-1, miner.targetY());
		assertEquals(200, ticksToMine(miner, site, 1000));
		assertEquals(577, miner.energy());
		assertEquals(Kind.TIP, site.kind(0, -1, 0));
		assertEquals(Kind.PIPE, site.kind(0, 0, 0));
		assertFalse(miner.hasTarget());
		miner.tick(site);
		assertEquals(-2, miner.targetY());
	}

	@Test
	void aMinerBelowZeroWorksAsAnyOther() {
		// Stepped in jshell: miner at -40, tip at -60, target -61, depth 21:
		// 1000 - 1 - 400 - 42 - 10 = 547.
		Site site = new Site(0, -40, 0).shaft(-60).ore(1, -60, 1, 4);
		site.scanRange = 2;
		MinerRule miner = full();
		miner.tick(site);
		assertEquals(1, miner.targetX());
		assertEquals(-60, miner.targetY());
		assertEquals(1, miner.targetZ());

		Site plain = new Site(0, -40, 0).shaft(-60);
		MinerRule other = full();
		assertEquals(201, ticksToMine(other, plain, 1000));
		assertEquals(547, other.energy());
		assertEquals(Kind.TIP, plain.kind(0, -61, 0));
		assertEquals(-61, MinerRule.pipeTip(plain));
	}

	@Test
	void noTargetIsTheBlockUnderTheTip() {
		Site site = new Site(0, 10, 0).shaft(6);
		MinerRule miner = full();
		miner.tick(site);
		assertEquals(0, miner.targetX());
		assertEquals(5, miner.targetY());
		assertEquals(0, miner.targetZ());
		assertEquals(6, MinerRule.pipeTip(site));
		assertEquals(10, MinerRule.pipeTip(new Site(0, 10, 0)));
	}

	@Test
	void theFirstBlockUnderTheMinerStartsTheShaft() {
		Site site = new Site(0, 10, 0);
		MinerRule miner = full();
		ticksToMine(miner, site, 1000);
		assertEquals(Kind.TIP, site.kind(0, 9, 0));
		// Depth 1: 1000 - 1 - 400 - 2 - 10.
		assertEquals(587, miner.energy());
	}

	@Test
	void workNeedsMoreThanAHundredEuPipesAndADrill() {
		Site site = new Site(0, 10, 0).shaft(8);
		MinerRule miner = new MinerRule();
		miner.setEnergy(100);
		assertFalse(miner.operating(site));
		miner.setEnergy(101);
		assertTrue(miner.operating(site));
		site.drill = Drill.OTHER;
		assertFalse(miner.operating(site));
		site.drill = Drill.MINING;
		site.pipeSlot = PipeSlot.BLOCK;
		assertFalse(miner.operating(site));
		site.pipeSlot = PipeSlot.PIPE;
		site.pipes = 0;
		assertFalse(miner.operating(site));
	}

	@Test
	void aBlockTheDrillCannotTakeStopsTheMiner() {
		Site site = new Site(0, 10, 0).shaft(8).set(0, 7, 0, Kind.NOT_MINABLE);
		MinerRule miner = full();
		miner.tick(site);
		miner.tick(site);
		assertTrue(miner.stuck());
		assertEquals("block 0,7,0", miner.stuckOn());
		assertFalse(miner.active());
		int energy = miner.energy();
		miner.tick(site);
		assertEquals(energy, miner.energy());
		assertTrue(site.log.isEmpty());
	}

	@Test
	void unbreakablePipeAndTipAreNeverMined() {
		Site site = new Site(0, 10, 0);
		assertFalse(MinerRule.canMine(site, Kind.UNBREAKABLE));
		assertFalse(MinerRule.canMine(site, Kind.PIPE));
		assertFalse(MinerRule.canMine(site, Kind.TIP));
		assertTrue(MinerRule.canMine(site, Kind.AIR));
		assertTrue(MinerRule.canMine(site, Kind.MINABLE));
	}

	@Test
	void fluidWaitsForAPumpBesideInsteadOfStopping() {
		Site site = new Site(0, 10, 0).shaft(8).set(0, 7, 0, Kind.LAVA_FLOWING);
		site.pumpBeside = true;
		MinerRule miner = full();
		miner.tick(site);
		miner.tick(site);
		assertFalse(miner.stuck());
		assertNull(miner.stuckOn());

		site.pumpBeside = false;
		miner.tick(site);
		assertTrue(miner.stuck());
	}

	@Test
	void aReadyPumpTakesTheSourceTheMinerReaches() {
		Site site = new Site(0, 10, 0).shaft(8).set(0, 7, 0, Kind.WATER_SOURCE);
		site.pumpReady = true;
		site.pumpBeside = true;
		MinerRule miner = full();
		assertEquals(201, ticksToMine(miner, site, 1000));
		assertEquals(List.of("pump WATER_SOURCE", "clear 0,7,0"), site.log);
		assertEquals(583, miner.energy());
	}

	@Test
	void flowingFluidIsNotTakenAndCostsNoDepth() {
		Site site = new Site(0, 10, 0).shaft(8).set(0, 7, 0, Kind.WATER_FLOWING);
		site.pumpReady = true;
		MinerRule miner = full();
		ticksToMine(miner, site, 1000);
		assertTrue(site.log.isEmpty());
		assertEquals(Kind.TIP, site.kind(0, 7, 0));
		// 583 + the 6 of depth that a flowing fluid does not cost.
		assertEquals(589, miner.energy());
	}

	@Test
	void aTargetBehindARockStepsTowardTheShaft() {
		// Target 3 east and 1 south of the shaft, in layer 7; the walk goes (2,7,1), (1,7,1), (1,7,0).
		Site site = new Site(0, 10, 0).shaft(7).set(1, 7, 0, Kind.AIR).set(1, 7, 1, Kind.AIR);
		assertFalse(MinerRule.canReachTarget(site, 3, 7, 1));
		site.set(2, 7, 1, Kind.WATER_FLOWING);
		assertTrue(MinerRule.canReachTarget(site, 3, 7, 1));
		site.set(1, 7, 0, Kind.MINABLE);
		assertFalse(MinerRule.canReachTarget(site, 3, 7, 1));

		MinerRule miner = full();
		miner.setTarget(3, 7, 1);
		miner.tick(site);
		assertEquals(2, miner.targetX());
		assertEquals(1, miner.targetZ());
		miner.tick(site);
		assertEquals(1, miner.targetX());
		miner.tick(site);
		// Equal distance on both axes: the step is on z.
		assertEquals(1, miner.targetX());
		assertEquals(0, miner.targetZ());
		assertTrue(site.log.isEmpty());
	}

	@Test
	void withoutADrillThePipeComesUpOnePiecePerTwentyTicks() {
		Site site = new Site(0, 10, 0).shaft(8);
		site.drill = Drill.NONE;
		site.pipeSlot = PipeSlot.BLOCK;
		MinerRule miner = full();
		miner.setTarget(0, 7, 0);
		for (int t = 0; t < 19; t++) {
			assertFalse(miner.tick(site));
		}
		assertEquals(MinerRule.NO_TARGET, miner.targetY());
		assertTrue(miner.tick(site));
		// Stepped in jshell: 20 ticks of 2 EU.
		assertEquals(960, miner.energy());
		assertEquals(List.of("break 0,8,0", "put back 0,8,0"), site.log);
		assertEquals(Kind.MINABLE, site.kind(0, 8, 0));
		assertEquals(Kind.TIP, site.kind(0, 9, 0));
		assertEquals(63, site.pipes);
	}

	@Test
	void theLastPieceLeavesNoTip() {
		Site site = new Site(0, 10, 0).shaft(9);
		site.drill = Drill.NONE;
		site.pipes = 0;
		MinerRule miner = full();
		for (int t = 0; t < 20; t++) {
			miner.tick(site);
		}
		assertEquals(List.of("break 0,9,0"), site.log);
		assertEquals(Kind.AIR, site.kind(0, 9, 0));
		int energy = miner.energy();
		miner.tick(site);
		assertEquals(energy, miner.energy());
	}

	@Test
	void takingTheDrillOutUnsticksAMinerWithNoPipe() {
		Site site = new Site(0, 10, 0);
		site.drill = Drill.NONE;
		MinerRule miner = full();
		miner.setTicker(-1);
		miner.tick(site);
		assertEquals(0, miner.ticker());
	}

	@Test
	void scannerPicksTheFirstOreOfTheLayer() {
		// Layer 7 is the tip's; x then z ascending: (-2,7,0) is worth 5 but the drill cannot
		// take it, (-1,7,2) comes before (1,7,-1).
		Site site = new Site(0, 10, 0).shaft(7)
				.ore(1, 7, -1, 4)
				.ore(-1, 7, 2, 2)
				.ore(-2, 7, 0, 5).set(-2, 7, 0, Kind.NOT_MINABLE)
				.ore(0, 7, 3, 5);
		site.scanRange = 2;
		MinerRule miner = full();
		miner.tick(site);
		assertEquals(1, site.scans);
		assertEquals(-1, miner.targetX());
		assertEquals(7, miner.targetY());
		assertEquals(2, miner.targetZ());
	}

	@Test
	void aLavaSourceIsATargetOnlyWithAPumpBeside() {
		Site site = new Site(0, 10, 0).shaft(7)
				.set(-2, 7, -2, Kind.LAVA_FLOWING)
				.set(-2, 7, -1, Kind.LAVA_SOURCE)
				.ore(2, 7, 2, 1);
		site.scanRange = 2;
		MinerRule miner = full();
		miner.tick(site);
		assertEquals(2, miner.targetX());
		assertEquals(2, miner.targetZ());

		site.pumpBeside = true;
		miner.setTarget(0, MinerRule.NO_TARGET, 0);
		miner.tick(site);
		assertEquals(-2, miner.targetX());
		assertEquals(7, miner.targetY());
		assertEquals(-1, miner.targetZ());
	}

	@Test
	void withNoOreOrNoPaidScanTheTargetIsUnderTheTip() {
		Site site = new Site(0, 10, 0).shaft(7);
		site.scanRange = 2;
		MinerRule miner = full();
		miner.tick(site);
		assertEquals(1, site.scans);
		assertEquals(0, miner.targetX());
		assertEquals(6, miner.targetY());

		site.ore(1, 7, 1, 3);
		site.scanRange = 0;
		miner.setTarget(0, MinerRule.NO_TARGET, 0);
		miner.tick(site);
		assertEquals(0, miner.targetX());
		assertEquals(6, miner.targetY());
	}

	@Test
	void theScannerIsNotUsedBeforeThePipeGoesDown() {
		Site site = new Site(0, 10, 0).ore(1, 10, 1, 4).ore(1, 9, 1, 4);
		site.scanRange = 2;
		MinerRule miner = full();
		miner.tick(site);
		assertEquals(0, site.scans);
		assertEquals(9, miner.targetY());
		assertEquals(0, miner.targetX());
	}

	@Test
	void theWorkingMinerChargesTheScannerAndTheDrill() {
		// Stepped in jshell: 1000 - 1, then the scanner takes 50, then the drill 30.
		Site site = new Site(0, 10, 0).shaft(8);
		site.scannerRoom = 50;
		site.drillRoom = 30;
		MinerRule miner = full();
		miner.tick(site);
		assertEquals(919, miner.energy());
		assertEquals(0, site.scannerRoom);
		assertEquals(0, site.drillRoom);

		Site idle = new Site(0, 10, 0).shaft(8);
		idle.scannerRoom = 50;
		idle.drill = Drill.OTHER;
		full().tick(idle);
		assertEquals(50, idle.scannerRoom);
	}

	@Test
	void fluidsAreMinableOnlyWithAReadyPump() {
		Site site = new Site(0, 10, 0);
		site.pumpBeside = true;
		for (Kind fluid : List.of(Kind.WATER_SOURCE, Kind.WATER_FLOWING, Kind.LAVA_SOURCE, Kind.LAVA_FLOWING)) {
			assertFalse(MinerRule.canMine(site, fluid), fluid.name());
		}
		site.pumpReady = true;
		for (Kind fluid : List.of(Kind.WATER_SOURCE, Kind.WATER_FLOWING, Kind.LAVA_SOURCE, Kind.LAVA_FLOWING)) {
			assertTrue(MinerRule.canMine(site, fluid), fluid.name());
		}
	}

	@Test
	void aPacketFillsUpToTheCapacity() {
		MinerRule miner = new MinerRule();
		miner.setEnergy(968);
		assertTrue(miner.demandsEnergy());
		assertEquals(0, miner.inject(32));
		assertFalse(miner.demandsEnergy());
		miner.setEnergy(990);
		assertEquals(22, miner.inject(32));
		assertEquals(1000, miner.energy());
	}

	@Test
	void theChargeSlotFillsTheMiner() {
		Site site = new Site(0, 10, 0);
		site.drill = Drill.NONE;
		site.chargeSlot = 5000;
		MinerRule miner = new MinerRule();
		miner.tick(site);
		assertEquals(1000, miner.energy());
		assertEquals(4000, site.chargeSlot);
	}
}
