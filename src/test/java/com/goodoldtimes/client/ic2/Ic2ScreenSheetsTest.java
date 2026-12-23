package com.goodoldtimes.client.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;

import com.goodoldtimes.client.core.ScreenSheet;
import com.goodoldtimes.ic2.CropmatronMenu;
import com.goodoldtimes.ic2.CropnalyzerMenu;
import com.goodoldtimes.ic2.MinerMenu;
import com.goodoldtimes.ic2.PumpMenu;
import com.goodoldtimes.ic2.TradeOMatMenu;
import org.junit.jupiter.api.Test;

/**
 * The window, gauge and slot places of the storage, crop, mining and trade screens, against their
 * original sheets. Only compile-time constants are read, so no game class is loaded; that leaves out
 * the machine slots of {@code EuStorageMenu} (plain numbers in its constructor) and of
 * {@code TradeOMatMenu} (arrays).
 */
class Ic2ScreenSheetsTest {
	/** The first column right of the panel, where the sheets keep the pieces. */
	private static final int BESIDE = 176;
	private static final int SHEET = 256;
	/** From an inventory's first row to its hotbar. */
	private static final int TO_HOTBAR = 58;

	private static void assertInventory(ScreenSheet sheet, int x, int y) {
		sheet.assertSlots(x, y, 9, 3);
		sheet.assertSlots(x, y + TO_HOTBAR, 9, 1);
	}

	@Test
	void euStorage() throws IOException {
		ScreenSheet sheet = ScreenSheet.load("eu_storage");
		sheet.assertWindow(EuStorageScreen.WIDTH, EuStorageScreen.HEIGHT);
		int u = EuStorageScreen.BAR_U;
		int v = EuStorageScreen.BAR_V;
		int width = EuStorageScreen.BAR_MAX_WIDTH;
		int height = EuStorageScreen.BAR_HEIGHT;
		// The sheet has one row more, which the panel already shows. A plain grey square lies above the bar's first 14 columns.
		sheet.assertPiece(BESIDE + 14, 0, SHEET, SHEET, BESIDE + 14, v, u + width - (BESIDE + 14), height + 1);
		sheet.assertSameRow(u, v + height, width, EuStorageScreen.BAR_X, EuStorageScreen.BAR_Y + height);
		sheet.assertCovers(u, v, width, height, EuStorageScreen.BAR_X, EuStorageScreen.BAR_Y);
	}

	@Test
	void cropmatron() throws IOException {
		ScreenSheet sheet = ScreenSheet.load("cropmatron");
		sheet.assertWindow(CropmatronScreen.WIDTH, CropmatronScreen.HEIGHT);
		int size = CropmatronScreen.ENERGY_SIZE;
		sheet.assertPiece(BESIDE, 0, SHEET, SHEET, CropmatronScreen.ENERGY_U, CropmatronScreen.ENERGY_V, size, size);
		sheet.assertCovers(CropmatronScreen.ENERGY_U, CropmatronScreen.ENERGY_V, size, size, CropmatronScreen.ENERGY_X, CropmatronScreen.ENERGY_Y);
		for (int column = 0; column < 3; column++) {
			for (int row = 0; row < 3; row++) {
				sheet.assertSlot(CropmatronMenu.FIRST_COLUMN_X + column * CropmatronMenu.COLUMN_STEP,
						CropmatronMenu.FIRST_ROW_Y + row * CropmatronMenu.ROW_STEP);
			}
		}
		assertInventory(sheet, CropmatronMenu.INVENTORY_X, CropmatronMenu.INVENTORY_Y);
	}

	@Test
	void cropnalyzer() throws IOException {
		ScreenSheet sheet = ScreenSheet.load("cropnalyzer");
		sheet.assertWindow(CropnalyzerScreen.WIDTH, CropnalyzerScreen.HEIGHT);
		sheet.assertSlot(CropnalyzerMenu.INPUT_X, CropnalyzerMenu.SLOT_Y);
		sheet.assertSlot(CropnalyzerMenu.OUTPUT_X, CropnalyzerMenu.SLOT_Y);
		sheet.assertSlot(CropnalyzerMenu.ENERGY_X, CropnalyzerMenu.SLOT_Y);
		sheet.assertSlots(CropnalyzerMenu.HOTBAR_X, CropnalyzerMenu.HOTBAR_Y, 9, 1);
	}

	@Test
	void miner() throws IOException {
		ScreenSheet sheet = ScreenSheet.load("miner");
		sheet.assertWindow(MinerScreen.WIDTH, MinerScreen.HEIGHT);
		int size = MinerScreen.ENERGY_SIZE;
		sheet.assertPiece(BESIDE, 0, SHEET, SHEET, MinerScreen.ENERGY_U, MinerScreen.ENERGY_V, size, size);
		sheet.assertCovers(MinerScreen.ENERGY_U, MinerScreen.ENERGY_V, size, size, MinerScreen.ENERGY_X, MinerScreen.ENERGY_Y);
		sheet.assertSlot(MinerMenu.CHARGE_X, MinerMenu.CHARGE_Y);
		sheet.assertSlot(MinerMenu.SCANNER_X, MinerMenu.SCANNER_Y);
		sheet.assertSlot(MinerMenu.PIPE_X, MinerMenu.PIPE_Y);
		sheet.assertSlot(MinerMenu.DRILL_X, MinerMenu.DRILL_Y);
		assertInventory(sheet, MinerMenu.INVENTORY_X, MinerMenu.INVENTORY_Y);
	}

	@Test
	void pump() throws IOException {
		ScreenSheet sheet = ScreenSheet.load("ic2_pump");
		sheet.assertWindow(PumpScreen.WIDTH, PumpScreen.HEIGHT);
		int size = PumpScreen.ENERGY_SIZE;
		// The sheet stacks the energy, the water and the level mark, the glass right of the last two.
		sheet.assertWater(PumpScreen.BAR_U, PumpScreen.BAR_V, PumpScreen.BAR_WIDTH, PumpScreen.BAR_HEIGHT);
		sheet.assertPiece(BESIDE, 0, SHEET, PumpScreen.BAR_V, PumpScreen.ENERGY_U, PumpScreen.ENERGY_V, size, size);
		sheet.assertPiece(BESIDE, PumpScreen.BAR_V + PumpScreen.BAR_HEIGHT, PumpScreen.GLASS_U, SHEET, PumpScreen.MARK_U, PumpScreen.MARK_V,
				PumpScreen.BAR_WIDTH, PumpScreen.MARK_HEIGHT);
		sheet.assertPiece(PumpScreen.BAR_U + PumpScreen.BAR_WIDTH, PumpScreen.BAR_V, SHEET, SHEET, PumpScreen.GLASS_U, PumpScreen.GLASS_V,
				PumpScreen.GLASS_WIDTH, PumpScreen.GLASS_HEIGHT);
		sheet.assertCovers(PumpScreen.ENERGY_U, PumpScreen.ENERGY_V, size, size, PumpScreen.ENERGY_X, PumpScreen.ENERGY_Y);
		// The glass covers the tank with its dark top and left edge; the full bar and the mark on it fill the tank.
		sheet.assertRecess(PumpScreen.GLASS_X + 1, PumpScreen.GLASS_Y + 1, PumpScreen.GLASS_WIDTH - 1, PumpScreen.GLASS_HEIGHT - 1);
		sheet.assertRecess(PumpScreen.BAR_X, PumpScreen.BAR_Y - PumpScreen.MARK_LIFT, PumpScreen.BAR_WIDTH,
				PumpScreen.BAR_HEIGHT + PumpScreen.MARK_LIFT);
		assertEquals(PumpScreen.MARK_HEIGHT, PumpScreen.MARK_LIFT, "the mark sits on the water");
		sheet.assertSlot(PumpMenu.CONTAINER_X, PumpMenu.CONTAINER_Y);
		sheet.assertSlot(PumpMenu.CHARGE_X, PumpMenu.CHARGE_Y);
		assertInventory(sheet, PumpMenu.INVENTORY_X, PumpMenu.INVENTORY_Y);
	}

	@Test
	void tradeOMat() throws IOException {
		for (String shape : new String[] {"trade_o_mat_owner", "trade_o_mat_customer"}) {
			ScreenSheet sheet = ScreenSheet.load(shape);
			sheet.assertWindow(TradeOMatScreen.WIDTH, TradeOMatScreen.HEIGHT);
			assertInventory(sheet, TradeOMatMenu.INVENTORY_X, TradeOMatMenu.INVENTORY_Y);
		}
	}
}
