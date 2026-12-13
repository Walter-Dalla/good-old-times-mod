package com.goodoldtimes.advancedmachines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.ic2.machine.Upgrades;
import org.junit.jupiter.api.Test;

/** Energy of the Advanced Machines, numbers stepped from TileEntityBaseMachine and setOverclockRates. */
class AdvancedBufferTest {
	private int explosions;
	private final AdvancedBuffer buffer = new AdvancedBuffer(() -> explosions++);

	@Test
	void withoutUpgradesTheCeilingIs5031AndTheMaxInput32() {
		assertEquals(32, buffer.maxInput());
		assertEquals(5031, buffer.ceiling());
		assertEquals(0, buffer.itemTier());
	}

	@Test
	void upgradesMoveMaxInputCeilingAndTier() {
		buffer.upgrades(new Upgrades(0, 1, 0));
		assertEquals(128, buffer.maxInput());
		assertEquals(5127, buffer.ceiling());
		assertEquals(1, buffer.itemTier());

		buffer.upgrades(new Upgrades(0, 2, 2));
		assertEquals(512, buffer.maxInput());
		assertEquals(15511, buffer.ceiling());
		assertEquals(2, buffer.itemTier());

		buffer.upgrades(new Upgrades(5, 0, 1));
		assertEquals(10031, buffer.ceiling());
	}

	@Test
	void demandsWhileAWholePacketFits() {
		buffer.setEnergy(4999);
		assertTrue(buffer.demands());
		buffer.setEnergy(5000);
		assertFalse(buffer.demands());
	}

	@Test
	void aPacketAddsAndGivesBackWhatPassesTheCeiling() {
		buffer.setEnergy(5000);
		assertEquals(0, buffer.inject(31));
		assertEquals(5031, buffer.energy());
		assertEquals(32, buffer.inject(32));
		assertEquals(5031, buffer.energy());
		assertEquals(0, explosions);
	}

	@Test
	void aPacketAboveTheMaxInputExplodesAndKeepsNothing() {
		buffer.setEnergy(100);
		assertEquals(0, buffer.inject(33));
		assertEquals(1, explosions);
		assertEquals(100, buffer.energy());

		buffer.upgrades(new Upgrades(0, 1, 0));
		assertEquals(0, buffer.inject(128));
		assertEquals(1, explosions);
		assertEquals(228, buffer.energy());
	}

	@Test
	void aRedstoneDustLeftAboveTheCeilingGoesBackWithTheNextPacket() {
		buffer.addRedstone();
		buffer.addRedstone();
		assertEquals(10062, buffer.energy());
		assertEquals(10062 + 1 - 5031, buffer.inject(1));
		assertEquals(5031, buffer.energy());
	}

	@Test
	void theLowerSlotIsReadAtOrUnderTheCeiling() {
		buffer.setEnergy(5031);
		assertTrue(buffer.canFeed());
		assertEquals(0, buffer.room());
		buffer.setEnergy(5032);
		assertFalse(buffer.canFeed());
		buffer.setEnergy(31);
		assertEquals(5000, buffer.room());
	}

	@Test
	void redstoneAddsAWholeCeilingAndTheBatteryA1000EvenPastIt() {
		buffer.setEnergy(5031);
		buffer.addRedstone();
		assertEquals(10062, buffer.energy());

		buffer.upgrades(new Upgrades(0, 0, 1));
		buffer.setEnergy(10031);
		buffer.addRedstone();
		assertEquals(20062, buffer.energy());

		buffer.setEnergy(5000);
		buffer.addSingleUseBattery();
		assertEquals(6000, buffer.energy());

		buffer.setEnergy(10);
		buffer.addDischarged(250);
		assertEquals(260, buffer.energy());
	}

	@Test
	void spendingHasNoFloorAndLoadKeepsTheValue() {
		buffer.setEnergy(1);
		buffer.spend(3);
		assertEquals(-2, buffer.energy());
		buffer.setEnergy(-2);
		assertEquals(-2, buffer.energy());
		assertTrue(buffer.canFeed());
	}

	@Test
	void kindsHaveTheirOutputsSlotsAndReadouts() {
		assertEquals("rotary_macerator", AdvancedKind.ROTARY_MACERATOR.id());
		assertEquals(2, AdvancedKind.ROTARY_MACERATOR.outputs());
		assertTrue(AdvancedKind.ROTARY_MACERATOR.hasSupplement());
		assertFalse(AdvancedKind.ROTARY_MACERATOR.readsLowerSlot());
		assertEquals(" 7500 RPM", AdvancedKind.ROTARY_MACERATOR.readout(7500));

		assertEquals("singularity_compressor", AdvancedKind.SINGULARITY_COMPRESSOR.id());
		assertEquals(1, AdvancedKind.SINGULARITY_COMPRESSOR.outputs());
		assertFalse(AdvancedKind.SINGULARITY_COMPRESSOR.hasSupplement());
		assertTrue(AdvancedKind.SINGULARITY_COMPRESSOR.readsLowerSlot());
		assertEquals(75000, AdvancedKind.SINGULARITY_COMPRESSOR.readoutValue(7500));
		assertEquals(" 75000 PSI", AdvancedKind.SINGULARITY_COMPRESSOR.readout(7500));
		assertEquals("container.good-old-times.advanced_machine.pressure", AdvancedKind.SINGULARITY_COMPRESSOR.readoutLabelKey());
		assertEquals(6, AdvancedKind.SINGULARITY_COMPRESSOR.readoutLabelX());

		assertEquals("centrifuge_extractor", AdvancedKind.CENTRIFUGE_EXTRACTOR.id());
		assertEquals(3, AdvancedKind.CENTRIFUGE_EXTRACTOR.outputs());
		assertTrue(AdvancedKind.CENTRIFUGE_EXTRACTOR.readsLowerSlot());
		assertEquals("   12 M/S", AdvancedKind.CENTRIFUGE_EXTRACTOR.readout(12));
		assertEquals("container.good-old-times.advanced_machine.speed", AdvancedKind.CENTRIFUGE_EXTRACTOR.readoutLabelKey());
		assertEquals(10, AdvancedKind.CENTRIFUGE_EXTRACTOR.readoutLabelX());
		assertEquals("container.good-old-times.advanced_machine.speed", AdvancedKind.ROTARY_MACERATOR.readoutLabelKey());
		assertEquals(10, AdvancedKind.ROTARY_MACERATOR.readoutLabelX());
	}
}
