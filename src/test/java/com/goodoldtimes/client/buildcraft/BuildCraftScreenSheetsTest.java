package com.goodoldtimes.client.buildcraft;

import java.io.IOException;

import com.goodoldtimes.buildcraft.AutoWorkbenchMenu;
import com.goodoldtimes.buildcraft.DiamondPipeMenu;
import com.goodoldtimes.buildcraft.RefineryMenu;
import com.goodoldtimes.client.core.ScreenSheet;
import org.junit.jupiter.api.Test;

/**
 * The window, gauge and slot places of BuildCraft's screens, against their original sheets. Only
 * compile-time constants are read, so no game class is loaded; that leaves out the window size of
 * {@code EngineScreen} and the slots of {@code EngineMenu}, which are private.
 */
class BuildCraftScreenSheetsTest {
	/** The first column right of the panel, where the sheets keep the pieces, and the end of theirs: stray pixels lie farther right. */
	private static final int BESIDE = 176;
	private static final int BESIDE_END = 200;
	private static final int SHEET = 256;

	private static void assertInventory(ScreenSheet sheet, int x, int y, int hotbarY) {
		sheet.assertSlots(x, y, 9, 3);
		sheet.assertSlots(x, hotbarY, 9, 1);
	}

	@Test
	void autoWorkbench() throws IOException {
		ScreenSheet sheet = ScreenSheet.resource("/assets/" + AutoWorkbenchScreen.PANEL.replace(':', '/'));
		sheet.assertWindow(AutoWorkbenchScreen.WIDTH, AutoWorkbenchScreen.HEIGHT);
		sheet.assertSlots(AutoWorkbenchMenu.GRID_X, AutoWorkbenchMenu.GRID_Y, 3, 3);
		// The result lies in the middle of a frame 4 pixels wider on each side.
		sheet.assertRecess(AutoWorkbenchMenu.RESULT_X - 4, AutoWorkbenchMenu.RESULT_Y - 4, 24, 24);
		assertInventory(sheet, AutoWorkbenchMenu.INVENTORY_X, AutoWorkbenchMenu.INVENTORY_Y, AutoWorkbenchMenu.HOTBAR_Y);
	}

	@Test
	void refinery() throws IOException {
		ScreenSheet sheet = ScreenSheet.load("refinery");
		// The original window leaves out the panel's last column.
		sheet.assertWindow(RefineryScreen.WIDTH + 1, RefineryScreen.HEIGHT);
		sheet.assertSlot(RefineryMenu.FILTER1_X, RefineryMenu.GHOST_Y);
		sheet.assertSlot(RefineryMenu.FILTER2_X, RefineryMenu.GHOST_Y);
		sheet.assertSlot(RefineryMenu.RESULT_X, RefineryMenu.GHOST_Y);
		assertInventory(sheet, RefineryMenu.INVENTORY_X, RefineryMenu.INVENTORY_Y, RefineryMenu.HOTBAR_Y);
	}

	@Test
	void diamondPipe() throws IOException {
		ScreenSheet sheet = ScreenSheet.load("diamond_transport_pipe");
		// The original window leaves out the panel's last column and takes 3 empty rows under it.
		sheet.assertWindow(DiamondPipeScreen.WIDTH + 1, DiamondPipeScreen.HEIGHT - 3);
		sheet.assertSlots(DiamondPipeMenu.FILTER_X, DiamondPipeMenu.FILTER_Y, 9, 6);
		assertInventory(sheet, DiamondPipeMenu.INVENTORY_X, DiamondPipeMenu.INVENTORY_Y, DiamondPipeMenu.HOTBAR_Y);
	}

	@Test
	void steamEngine() throws IOException {
		ScreenSheet sheet = ScreenSheet.load("steam_engine");
		int height = EngineScreen.FLAME_ROWS + 2;
		sheet.assertPiece(BESIDE, 0, BESIDE_END, SHEET, EngineScreen.FLAME_U, EngineScreen.FLAME_V, EngineScreen.FLAME_WIDTH, height);
		sheet.assertCovers(EngineScreen.FLAME_U, EngineScreen.FLAME_V, EngineScreen.FLAME_WIDTH, height, EngineScreen.FLAME_X, EngineScreen.FLAME_Y);
	}

	@Test
	void combustionEngine() throws IOException {
		ScreenSheet sheet = ScreenSheet.load("combustion_engine");
		for (int x : new int[] {EngineScreen.FUEL_GAUGE_X, EngineScreen.COOLANT_GAUGE_X}) {
			sheet.assertRecess(x, EngineScreen.GAUGE_Y, EngineScreen.GAUGE_WIDTH, EngineScreen.GAUGE_HEIGHT);
			// The scale's corner on the sheet, (176, 0), is pinned by LiquidGaugeGeometryTest.
			sheet.assertCovers(BESIDE, 0, EngineScreen.GAUGE_WIDTH, EngineScreen.GAUGE_HEIGHT, x, EngineScreen.GAUGE_Y);
		}
	}
}
