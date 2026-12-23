package com.goodoldtimes.client.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;

import com.goodoldtimes.client.core.ScreenSheet;
import com.goodoldtimes.ic2.generator.GeneratorKind;
import com.goodoldtimes.ic2.machine.MachineKind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The screens of the processing machines, the generators and the reactor: how far their gauges fill,
 * against the numbers of the 1.2.5 screens, and where they read the full pieces, against the sheets.
 */
class Ic2MachineScreensTest {
	private static final int CHARGE = ElectricMachineScreen.CHARGE_SIZE;

	// ---------------------------------------------------------------- fills

	/** 12 steps of fuel, two rows more than the step while any burns (GuiIronFurnace:32-34, GuiGenerator:32-34). */
	@ParameterizedTest
	@CsvSource({"0, 1600, 0", "1, 1600, 2", "133, 1600, 2", "134, 1600, 3", "1466, 1600, 12", "1467, 1600, 13", "1599, 1600, 13",
		"1600, 1600, 14", "3200, 1600, 14", "-1, 1600, 0"})
	void theFlameHasTwelveStepsAndTwoRowsMore(int fuel, int full, int rows) {
		assertEquals(rows, GeneratorScreen.flame(fuel, GeneratorScreen.filled(fuel, full, GeneratorScreen.FLAME_STEPS)), "generator");
		assertEquals(rows, GeneratorScreen.flame(fuel, ElectricMachineScreen.scaled((float) fuel / full, GeneratorScreen.FLAME_STEPS)), "iron furnace");
	}

	@Test
	void theFlameStaysInItsFourteenRows() {
		assertEquals(14, GeneratorScreen.flame(1, 13));
		assertEquals(2, GeneratorScreen.flame(1, -1));
	}

	/** One column more than the step, from 1 to 25 (GuiInduction:41-42, GuiElectrolyzer:33-34, GuiIronFurnace:37-38). */
	@ParameterizedTest
	@CsvSource({"0, 1", "0.04, 1", "0.05, 2", "0.5, 13", "0.99, 24", "1, 25", "2, 25", "-1, 1"})
	void theArrowIsOneColumnAheadOfTheProgress(float level, int columns) {
		assertEquals(columns, ElectricMachineScreen.arrow(ElectricMachineScreen.scaled(level, ElectricMachineScreen.ARROW_WIDTH)));
	}

	/** The five electric machines draw no arrow before the first of the 24 steps (GuiMacerator:33-39). */
	@ParameterizedTest
	@CsvSource({"0, 0", "0.04, 0", "0.05, 2", "0.99, 24", "1, 25", "2, 25", "-1, 0"})
	void theArrowOfTheElectricMachinesWaitsForTheFirstStep(float level, int columns) {
		assertEquals(columns, ElectricMachineScreen.startedArrow(ElectricMachineScreen.scaled(level, ElectricMachineScreen.ARROW_WIDTH)));
	}

	@Test
	void theArrowStaysInItsColumns() {
		assertEquals(25, ElectricMachineScreen.arrow(25));
		assertEquals(1, ElectricMachineScreen.arrow(-1));
	}

	/** Plain bars, no row or column added: storage of the fuel generator (24 of 4000), of the geothermal one (22 of 100), the canner's (34). */
	@ParameterizedTest
	@CsvSource({"0, 4000, 24, 0", "166, 4000, 24, 0", "167, 4000, 24, 1", "3999, 4000, 24, 23", "4000, 4000, 24, 24", "4001, 4000, 24, 24",
		"-1, 4000, 24, 0", "4, 100, 22, 0", "5, 100, 22, 1", "99, 100, 22, 21", "100, 100, 22, 22", "1, 0, 22, 0"})
	void theStorageBars(int stored, int buffer, int width, int columns) {
		assertEquals(columns, GeneratorScreen.filled(stored, buffer, width));
	}

	@ParameterizedTest
	@CsvSource({"0, 0", "0.02, 0", "0.03, 1", "0.99, 33", "1, 34", "2, 34", "-1, 0"})
	void theCannersBar(float level, int columns) {
		assertEquals(columns, ElectricMachineScreen.scaled(level, SpecialMachineScreen.CANNER_BAR_WIDTH));
	}

	/** Nothing up to 5 EU per tick, full from 10 on (TileEntityWindGenerator:38-45); the menu sends hundredths. */
	@ParameterizedTest
	@CsvSource({"0, 0", "500, 0", "535, 0", "536, 1", "999, 13", "1000, 14", "2000, 14", "-1, 0"})
	void theHeatOfTheWindMill(int hundredths, int rows) {
		assertEquals(rows, GeneratorScreen.heat(hundredths));
	}

	// ---------------------------------------------------------------- sheets

	private static void assertCharge(ScreenSheet sheet) {
		sheet.assertCoversOutline(ElectricMachineScreen.CHARGE_U, ElectricMachineScreen.CHARGE_V, CHARGE, CHARGE, ElectricMachineScreen.CHARGE_X,
				ElectricMachineScreen.CHARGE_Y);
	}

	@Test
	void electricMachines() throws IOException {
		for (MachineKind kind : MachineKind.values()) {
			ScreenSheet sheet = ScreenSheet.load(kind.id());
			sheet.assertWindow(ElectricMachineScreen.WIDTH, ElectricMachineScreen.HEIGHT);
			assertCharge(sheet);
			// The electric furnace's full arrow is drawn a row off its empty one, in the original too; its numbers are the others'.
			if (kind != MachineKind.ELECTRIC_FURNACE) {
				sheet.assertCoversOutline(ElectricMachineScreen.ARROW_U, ElectricMachineScreen.ARROW_V, ElectricMachineScreen.ARROW_WIDTH,
						ElectricMachineScreen.ARROW_HEIGHT, ElectricMachineScreen.ARROW_X, ElectricMachineScreen.ARROW_Y);
			}
		}
	}

	@Test
	void specialMachines() throws IOException {
		ScreenSheet induction = ScreenSheet.load("induction_furnace");
		induction.assertWindow(SpecialMachineScreen.WIDTH, SpecialMachineScreen.HEIGHT);
		assertCharge(induction);

		ScreenSheet electrolyzer = ScreenSheet.load("electrolyzer");
		electrolyzer.assertWindow(SpecialMachineScreen.WIDTH, SpecialMachineScreen.HEIGHT);
		electrolyzer.assertCovers(ElectricMachineScreen.ARROW_U, ElectricMachineScreen.ARROW_V, ElectricMachineScreen.ARROW_WIDTH,
				ElectricMachineScreen.ARROW_HEIGHT, ElectricMachineScreen.ARROW_X, ElectricMachineScreen.ARROW_Y);

		ScreenSheet canner = ScreenSheet.load("canning_machine");
		canner.assertWindow(SpecialMachineScreen.WIDTH, SpecialMachineScreen.HEIGHT);
		canner.assertCoversOutline(ElectricMachineScreen.CHARGE_U, ElectricMachineScreen.CHARGE_V, CHARGE, CHARGE, SpecialMachineScreen.CANNER_CHARGE_X,
				SpecialMachineScreen.CANNER_CHARGE_Y);
		canner.assertCoversOutline(SpecialMachineScreen.CANNER_BAR_U, SpecialMachineScreen.CANNER_BAR_V, SpecialMachineScreen.CANNER_BAR_WIDTH,
				SpecialMachineScreen.CANNER_BAR_HEIGHT, SpecialMachineScreen.CANNER_BAR_X, SpecialMachineScreen.CANNER_BAR_Y);

		ScreenSheet.load("mass_fabricator").assertWindow(SpecialMachineScreen.WIDTH, SpecialMachineScreen.HEIGHT);
	}

	@Test
	void generators() throws IOException {
		int size = GeneratorScreen.GAUGE_SIZE;
		for (GeneratorKind kind : GeneratorKind.values()) {
			ScreenSheet sheet = ScreenSheet.load(kind.id());
			sheet.assertWindow(GeneratorScreen.WIDTH, GeneratorScreen.HEIGHT);
			GeneratorScreen.Layout layout = GeneratorScreen.layout(kind);
			if (kind == GeneratorKind.GENERATOR) {
				// The full flames do not lie on the empty ones, in the original too: the place is GuiGenerator:34's.
				assertEquals(66, layout.gaugeX());
				assertEquals(36, layout.gaugeY());
			} else {
				sheet.assertCovers(GeneratorScreen.GAUGE_U, GeneratorScreen.GAUGE_V, size, size, layout.gaugeX(), layout.gaugeY());
			}
			GeneratorScreen.Bar bar = layout.bar();
			if (bar != null) {
				sheet.assertCovers(bar.u(), bar.v(), bar.width(), bar.height(), bar.x(), bar.y());
			}
			if (kind == GeneratorKind.WIND_MILL) {
				sheet.assertCovers(GeneratorScreen.HEAT_U, GeneratorScreen.HEAT_V, size, size, layout.gaugeX(), layout.gaugeY());
			}
		}
	}

	@Test
	void reactor() throws IOException {
		for (int size = 3; size <= 9; size++) {
			ScreenSheet.load("nuclear_reactor_" + size).assertWindow(ReactorScreen.WIDTH, ReactorScreen.HEIGHT);
		}
	}
}
