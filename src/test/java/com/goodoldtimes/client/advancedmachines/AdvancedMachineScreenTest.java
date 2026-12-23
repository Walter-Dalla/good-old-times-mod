package com.goodoldtimes.client.advancedmachines;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;

import com.goodoldtimes.advancedmachines.AdvancedKind;
import com.goodoldtimes.client.core.ScreenSheet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The mark and the arrow of the Advanced Machines screens against the numbers and the sheets of 4.1. */
class AdvancedMachineScreenTest {
	/** Progress x 24 / 4000, plus one column (GuiRotaryMacerator, GuiSingularityCompressor, GuiCentrifugeExtractor). */
	@ParameterizedTest
	@CsvSource({"0, 1", "166, 1", "167, 2", "3999, 24", "4000, 25", "8000, 25", "-1, 1"})
	void theArrowIsOneColumnAheadOfTheProgress(int progress, int columns) {
		assertEquals(columns, AdvancedMachineScreen.arrowWidth(progress));
	}

	@ParameterizedTest
	@CsvSource({"0, 10000, 0", "714, 10000, 0", "715, 10000, 1", "9999, 10000, 13", "10000, 10000, 14", "20000, 10000, 14", "-1, 10000, 0",
		"1, 0, 0"})
	void theMarkHasFourteenRows(int energy, int ceiling, int rows) {
		assertEquals(rows, AdvancedMachineScreen.energyHeight(energy, ceiling));
	}

	@Test
	void thePiecesLieWhereTheSheetsHaveThem() throws IOException {
		// The sheet's 17th row is plain grey, so only the number tells (GuiRotaryMacerator draws 16).
		assertEquals(16, AdvancedMachineScreen.ARROW_HEIGHT);
		int size = AdvancedMachineScreen.ENERGY_SIZE;
		for (AdvancedKind kind : AdvancedKind.values()) {
			ScreenSheet sheet = ScreenSheet.load(kind.id());
			sheet.assertWindow(AdvancedMachineScreen.WIDTH, AdvancedMachineScreen.HEIGHT);
			sheet.assertCoversOutline(AdvancedMachineScreen.ENERGY_U, AdvancedMachineScreen.ENERGY_V, size, size, AdvancedMachineScreen.ENERGY_X,
					AdvancedMachineScreen.ENERGY_Y);
			sheet.assertCoversOutline(AdvancedMachineScreen.ARROW_U, AdvancedMachineScreen.ARROW_V, AdvancedMachineScreen.ARROW_WIDTH,
					AdvancedMachineScreen.ARROW_HEIGHT, AdvancedMachineScreen.arrowX(kind), AdvancedMachineScreen.ARROW_Y);
		}
	}
}
