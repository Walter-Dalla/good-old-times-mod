package com.goodoldtimes.ic2.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The energy of a machine, on the macerator's numbers. */
class MachineBufferTest {
	private int explosions;

	private MachineBuffer macerator() {
		return MachineKind.MACERATOR.buffer(() -> explosions++);
	}

	@Test
	void ceilingIsStoragePlusMaxInputMinusOne() {
		assertEquals(831, macerator().ceiling());
	}

	@Test
	void demandsWhileAWholePacketFits() {
		MachineBuffer buffer = macerator();
		buffer.setEnergy(799);
		assertTrue(buffer.demands());
		buffer.setEnergy(800);
		assertFalse(buffer.demands());
	}

	@Test
	void aPacketAboveTheMaxInputExplodes() {
		MachineBuffer buffer = macerator();
		assertEquals(0, buffer.inject(32));
		assertEquals(0, explosions);
		assertEquals(32, buffer.energy());

		assertEquals(0, buffer.inject(33));
		assertEquals(1, explosions);
		assertEquals(32, buffer.energy());
	}

	@Test
	void aTransformerUpgradeTakesMediumVoltage() {
		MachineBuffer buffer = macerator();
		buffer.upgrades(new Upgrades(0, 1, 0));
		assertEquals(128, buffer.maxInput());

		assertEquals(0, buffer.inject(128));
		assertEquals(0, explosions);
		assertEquals(128, buffer.energy());

		buffer.inject(129);
		assertEquals(1, explosions);
	}

	@Test
	void aStorageUpgradeLiftsTheCeilingByTenThousand() {
		MachineBuffer buffer = macerator();
		int before = buffer.ceiling();
		buffer.upgrades(new Upgrades(0, 0, 1));
		assertEquals(before + 10000, buffer.ceiling());
	}

	@Test
	void theRestAboveTheCeilingGoesBack() {
		MachineBuffer buffer = macerator();
		buffer.setEnergy(820);
		assertEquals(820 + 32 - 831, buffer.inject(32));
		assertEquals(831, buffer.energy());
		assertEquals(32, buffer.inject(32));
		assertEquals(831, buffer.energy());
	}

	@Test
	void aSavedValueAboveTheCeilingLoadsWhole() {
		MachineBuffer buffer = macerator();
		int saved = 799 + MachineKind.MACERATOR.storage();
		buffer.setEnergy(saved);
		assertEquals(saved, buffer.energy());
		assertFalse(buffer.demands());
	}

	@Test
	void storageUpgradesAppliedBeforeLoadKeepTheirEnergyUsable() {
		MachineBuffer buffer = macerator();
		buffer.upgrades(new Upgrades(0, 0, 1));
		buffer.setEnergy(5000);
		assertEquals(5000, buffer.energy());
		assertTrue(buffer.demands());
	}

	@Test
	void redstoneIsAddedWholePastTheCeiling() {
		MachineBuffer buffer = macerator();
		buffer.setEnergy(799);
		buffer.add(MachineKind.MACERATOR.storage());
		assertEquals(799 + 800, buffer.energy());
		assertFalse(buffer.demands());
	}

	@Test
	void aPacketAfterRedstoneSnapsTheEnergyBackToTheCeiling() {
		MachineBuffer buffer = macerator();
		buffer.setEnergy(799);
		buffer.add(MachineKind.MACERATOR.storage());
		int above = buffer.energy();

		assertEquals(above + 32 - 831, buffer.inject(32));
		assertEquals(831, buffer.energy());
	}

	@Test
	void takeNeedsTheWholeAmount() {
		MachineBuffer buffer = macerator();
		buffer.setEnergy(3);
		assertFalse(buffer.take(4));
		assertEquals(3, buffer.energy());
		assertTrue(buffer.take(3));
		assertEquals(0, buffer.energy());
	}

	@Test
	void aPlainBufferHasTheStorageAsCeiling() {
		MachineBuffer buffer = MachineBuffer.plain(10000, 128, () -> explosions++);
		assertEquals(10000, buffer.ceiling());
		buffer.setEnergy(10000 - 128);
		assertTrue(buffer.demands());
		buffer.setEnergy(10000 - 127);
		assertFalse(buffer.demands());
		buffer.inject(129);
		assertEquals(1, explosions);
	}
}
