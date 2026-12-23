package com.goodoldtimes.client.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import com.goodoldtimes.client.core.LiquidGaugeGeometry.Piece;
import org.junit.jupiter.api.Test;

/** The gauge of a tank against the 1.2.5 screens: expected places stepped from their draw loop. */
class LiquidGaugeGeometryTest {
	/** Every gauge of the engines, the generator and the processing machines. */
	private static final int HEIGHT = 58;
	private static final int TILE = 16;
	/** The most a menu value carries. */
	private static final int EDGE = 32767;

	private static void assertPieces(int filled, Piece... expected) {
		assertEquals(List.of(expected), LiquidGaugeGeometry.pieces(HEIGHT, filled, TILE), filled + " rows");
	}

	@Test
	void wholeTilesFromTheBottomAndTheTopOfTheSpriteInTheShortOne() {
		assertPieces(0);
		assertPieces(1, new Piece(57, 1, 0));
		assertPieces(15, new Piece(43, 15, 0));
		assertPieces(16, new Piece(42, 16, 0));
		assertPieces(17, new Piece(42, 16, 0), new Piece(41, 1, 0));
		assertPieces(24, new Piece(42, 16, 0), new Piece(34, 8, 0));
		assertPieces(32, new Piece(42, 16, 0), new Piece(26, 16, 0));
		assertPieces(58, new Piece(42, 16, 0), new Piece(26, 16, 0), new Piece(10, 16, 0), new Piece(0, 10, 0));
	}

	/** From the units in the tank to the pieces. */
	@Test
	void piecesOfATank() {
		assertPieces(LiquidGaugeGeometry.filled(0, 10000, HEIGHT));
		assertPieces(LiquidGaugeGeometry.filled(173, 10000, HEIGHT), new Piece(57, 1, 0));
		assertPieces(LiquidGaugeGeometry.filled(2759, 10000, HEIGHT), new Piece(42, 16, 0));
		assertPieces(LiquidGaugeGeometry.filled(2932, 10000, HEIGHT), new Piece(42, 16, 0), new Piece(41, 1, 0));
		assertPieces(LiquidGaugeGeometry.filled(5000, 10000, HEIGHT), new Piece(42, 16, 0), new Piece(29, 13, 0));
		assertPieces(LiquidGaugeGeometry.filled(EDGE, EDGE, HEIGHT),
				new Piece(42, 16, 0), new Piece(26, 16, 0), new Piece(10, 16, 0), new Piece(0, 10, 0));
	}

	@Test
	void scaleIsDrawnWholeAndOnlyWithLiquid() {
		assertEquals(176, LiquidGaugeGeometry.SCALE_U);
		assertEquals(0, LiquidGaugeGeometry.SCALE_V);
		assertEquals(0, LiquidGaugeGeometry.scaleRows(LiquidGaugeGeometry.filled(0, 10000, HEIGHT)));
		assertEquals(0, LiquidGaugeGeometry.scaleRows(LiquidGaugeGeometry.filled(172, 10000, HEIGHT)));
		assertEquals(60, LiquidGaugeGeometry.scaleRows(LiquidGaugeGeometry.filled(173, 10000, HEIGHT)));
		assertEquals(60, LiquidGaugeGeometry.scaleRows(LiquidGaugeGeometry.filled(EDGE, EDGE, HEIGHT)));
	}

	@Test
	void anotherHeightAndTile() {
		assertEquals(List.of(new Piece(12, 8, 0), new Piece(9, 3, 0)), LiquidGaugeGeometry.pieces(20, 11, 8));
	}

	@Test
	void rowsAreTheTankScaledAndRoundedDown() {
		assertEquals(0, LiquidGaugeGeometry.filled(0, 10000, HEIGHT));
		assertEquals(0, LiquidGaugeGeometry.filled(172, 10000, HEIGHT));
		assertEquals(1, LiquidGaugeGeometry.filled(173, 10000, HEIGHT));
		assertEquals(5, LiquidGaugeGeometry.filled(1000, 10000, HEIGHT));
		assertEquals(29, LiquidGaugeGeometry.filled(5000, 10000, HEIGHT));
		assertEquals(57, LiquidGaugeGeometry.filled(9999, 10000, HEIGHT));
		assertEquals(58, LiquidGaugeGeometry.filled(10000, 10000, HEIGHT));
		assertEquals(0, LiquidGaugeGeometry.filled(517, 30000, HEIGHT));
		assertEquals(1, LiquidGaugeGeometry.filled(518, 30000, HEIGHT));
		assertEquals(29, LiquidGaugeGeometry.filled(15000, 30000, HEIGHT));
		assertEquals(58, LiquidGaugeGeometry.filled(30000, 30000, HEIGHT));
		assertEquals(57, LiquidGaugeGeometry.filled(EDGE - 1, EDGE, HEIGHT));
		assertEquals(58, LiquidGaugeGeometry.filled(EDGE, EDGE, HEIGHT));
	}

	/** BuildCraft scales in floating point, Forestry in whole numbers: one answer for every amount of the tank. */
	@Test
	void bothOriginalRoundingsAgree() {
		int capacity = 10000;
		for (int amount = 0; amount <= capacity; amount++) {
			assertEquals((int) ((float) amount / capacity * HEIGHT), LiquidGaugeGeometry.filled(amount, capacity, HEIGHT), amount + " units");
		}
	}

	@Test
	void valuesOutOfStepStayWithinTheGauge() {
		assertEquals(58, LiquidGaugeGeometry.filled(EDGE, 10000, HEIGHT));
		assertEquals(0, LiquidGaugeGeometry.filled(-1, 10000, HEIGHT));
		assertEquals(0, LiquidGaugeGeometry.filled(100, 0, HEIGHT));
	}
}
