package com.goodoldtimes.ic2.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/** The upgrade arithmetic, against the machine table and the spec's formulas. */
class UpgradesTest {
	@ParameterizedTest
	@CsvSource({
		"MACERATOR, macerator, 2, 400, 32, 800",
		"EXTRACTOR, extractor, 2, 400, 32, 800",
		"COMPRESSOR, compressor, 2, 400, 32, 800",
		"ELECTRIC_FURNACE, electric_furnace, 3, 130, 32, 390",
		"RECYCLER, recycler, 1, 45, 32, 45"})
	void machineTable(MachineKind kind, String id, int energyPerTick, int ticks, int maxInput, int storage) {
		assertEquals(id, kind.id());
		assertEquals(energyPerTick, kind.energyPerTick());
		assertEquals(ticks, kind.ticks());
		assertEquals(maxInput, kind.maxInput());
		assertEquals(storage, kind.storage());
	}

	@ParameterizedTest
	@EnumSource(MachineKind.class)
	void noUpgradeKeepsTheTable(MachineKind kind) {
		assertEquals(kind.energyPerTick(), Upgrades.NONE.energyPerTick(kind.energyPerTick()));
		assertEquals(kind.ticks(), Upgrades.NONE.ticks(kind.ticks()));
		assertEquals(kind.maxInput(), Upgrades.NONE.maxInput(kind.maxInput()));
		assertEquals(0, Upgrades.NONE.extraStorage());
		assertEquals(1, Upgrades.NONE.tier());
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4, 32})
	void overclockersFollowTheFormula(int n) {
		Upgrades upgrades = new Upgrades(n, 0, 0);
		for (MachineKind kind : MachineKind.values()) {
			int energy = (int) (kind.energyPerTick() * Math.pow(1.6, n));
			int ticks = Math.max(1, (int) Math.round(kind.ticks() * Math.pow(0.7, n)));
			assertEquals(energy, upgrades.energyPerTick(kind.energyPerTick()), kind + " " + n);
			assertEquals(ticks, upgrades.ticks(kind.ticks()), kind + " " + n);
		}
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4})
	void transformersFollowTheFormula(int n) {
		Upgrades upgrades = new Upgrades(0, n, 0);
		for (MachineKind kind : MachineKind.values()) {
			assertEquals(kind.maxInput() * (int) Math.pow(4.0, n), upgrades.maxInput(kind.maxInput()), kind + " " + n);
		}
		assertEquals(n + 1, upgrades.tier());
	}

	@Test
	void moreOverclockersMeanMoreEuAndFewerTicksNeverBelowOne() {
		for (MachineKind kind : MachineKind.values()) {
			for (int n = 1; n <= Upgrades.MAX_OVERCLOCKERS; n++) {
				Upgrades fewer = new Upgrades(n - 1, 0, 0);
				Upgrades more = new Upgrades(n, 0, 0);
				assertTrue(more.energyPerTick(kind.energyPerTick()) >= fewer.energyPerTick(kind.energyPerTick()), kind + " " + n);
				assertTrue(more.ticks(kind.ticks()) <= fewer.ticks(kind.ticks()), kind + " " + n);
				assertTrue(more.ticks(kind.ticks()) >= 1, kind + " " + n);
			}
			assertEquals(1, new Upgrades(Upgrades.MAX_OVERCLOCKERS, 0, 0).ticks(kind.ticks()), kind.toString());
		}
	}

	@Test
	void countsAreCutToTheLimits() {
		assertEquals(new Upgrades(32, 10, 7), new Upgrades(64, 64, 7));
	}

	@Test
	void storageUpgradesAddTenThousandEach() {
		assertEquals(3 * Upgrades.STORAGE_PER_UPGRADE, new Upgrades(0, 0, 3).extraStorage());
		assertEquals(10000, Upgrades.STORAGE_PER_UPGRADE);
	}
}
