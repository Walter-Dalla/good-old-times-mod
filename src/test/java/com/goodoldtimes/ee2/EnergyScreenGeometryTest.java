package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import com.goodoldtimes.client.ee2.CollectorGeometry;
import com.goodoldtimes.client.ee2.CollectorGeometry.Piece;
import com.goodoldtimes.client.ee2.RelayGeometry;
import com.goodoldtimes.ee2.energy.CollectorLevel;
import com.goodoldtimes.ee2.energy.RelayLevel;

/** Numbers of GuiCollector.java, GuiCollector2.java, GuiCollector3.java, GuiRelay.java, GuiRelay2.java and GuiRelay3.java. */
class EnergyScreenGeometryTest {
	@ParameterizedTest
	@CsvSource({"MK1, 176, 166, 60, 126, 177, 138, 176, 64", "MK2, 200, 165, 75, 142, 202, 154, 201, 80", "MK3, 218, 165, 91, 160, 220, 172, 219, 98"})
	void aCollectorDrawsWhereTheOriginalDoes(CollectorLevel level, int width, int height, int textX, int sunX, int sunU, int progressX,
			int progressU, int gaugeX) {
		assertEquals(width, CollectorGeometry.screenWidth(level));
		assertEquals(height, CollectorGeometry.screenHeight(level));
		assertEquals(textX, CollectorGeometry.textX(level));
		assertEquals(new Piece(sunX, 42, sunU, 6, 12, 7), CollectorGeometry.sun(level, 7));
		assertEquals(new Piece(progressX, 55, progressU, 38, 10, 1), CollectorGeometry.progress(level, 0));
		assertEquals(new Piece(progressX, 31, progressU, 14, 10, 25), CollectorGeometry.progress(level, 24));
		assertEquals(new Piece(gaugeX, 18, 0, 166, 48, 10), CollectorGeometry.storeGauge(level, 48));
		assertEquals(new Piece(gaugeX, 58, 0, 166, 5, 10), CollectorGeometry.kleinGauge(level, 5));
	}

	/** The rows above the sun are empty in the original's picture, so 13 rows look like its 16. */
	@ParameterizedTest
	@EnumSource
	void theBrightestSunIsTheWholeSun(CollectorLevel level) {
		Piece whole = CollectorGeometry.sun(level, 13);
		assertEquals(0, whole.v());
		assertEquals(13, whole.height());
		for (int light = 14; light <= 16; light++) {
			assertEquals(whole, CollectorGeometry.sun(level, light));
		}
	}

	@Test
	void aGaugeOfNothingOrLessIsNotDrawn() {
		assertTrue(CollectorGeometry.kleinGauge(CollectorLevel.MK1, -41).isEmpty());
		assertTrue(RelayGeometry.stockGauge(RelayLevel.MK1, 0).isEmpty());
	}

	@ParameterizedTest
	@CsvSource({"MK1, 175, 176, 30, 64, 116, 80, 90, 67, 36, 176, 1, 91, 42, 67, 177, 64",
			"MK2, 193, 182, 28, 81, 133, 81, 107, 84, 36, 194, 2, 108, 43, 68, 183, 86",
			"MK3, 212, 194, 38, 101, 153, 95, 127, 104, 51, 213, 2, 128, 57, 82, 195, 105"})
	void aRelayDrawsWhereTheOriginalDoes(RelayLevel level, int width, int height, int titleX, int drainX, int chargeX, int pointsY,
			int stockTextX, int flameX, int flameY, int pieceU, int foot, int arrowX, int arrowY, int gaugeY, int gaugeV, int stockX) {
		assertEquals(width, RelayGeometry.screenWidth(level));
		assertEquals(height, RelayGeometry.screenHeight(level));
		assertEquals(titleX, RelayGeometry.titleX(level));
		assertEquals(drainX, RelayGeometry.drainTextX(level));
		assertEquals(chargeX, RelayGeometry.chargeTextX(level));
		assertEquals(pointsY, RelayGeometry.pointsTextY(level));
		assertEquals(stockTextX, RelayGeometry.stockTextX(level));
		assertEquals(new Piece(flameX, flameY, pieceU, 13, 14, foot), RelayGeometry.flame(level, 0));
		assertEquals(new Piece(flameX, flameY - 12, pieceU, 1, 14, 12 + foot), RelayGeometry.flame(level, 12));
		assertEquals(new Piece(arrowX, arrowY, pieceU, 14, 1, 16), RelayGeometry.arrow(level, 0));
		assertEquals(new Piece(arrowX, arrowY, pieceU, 14, 25, 16), RelayGeometry.arrow(level, 24));
		assertEquals(new Piece(drainX, gaugeY, 0, gaugeV, 30, 10), RelayGeometry.drainGauge(level, 30));
		assertEquals(new Piece(chargeX, gaugeY, 0, gaugeV, 7, 10), RelayGeometry.chargeGauge(level, 7));
		assertEquals(new Piece(stockX, 6, 30, gaugeV, 102, 10), RelayGeometry.stockGauge(level, 102));
	}

	/** Every piece at its largest lies inside its file, and there is something to see in it. */
	@Test
	void everyPieceIsInThePicture() throws IOException {
		String[] suffixes = {"", "_mk2", "_mk3"};
		for (int i = 0; i < suffixes.length; i++) {
			CollectorLevel collector = CollectorLevel.values()[i];
			drawn("collector" + suffixes[i], CollectorGeometry.sun(collector, 16), CollectorGeometry.progress(collector, 24),
					CollectorGeometry.storeGauge(collector, 48));
			RelayLevel relay = RelayLevel.values()[i];
			drawn("relay" + suffixes[i], RelayGeometry.flame(relay, 12), RelayGeometry.arrow(relay, 24), RelayGeometry.drainGauge(relay, 30),
					RelayGeometry.stockGauge(relay, 102));
		}
	}

	private static void drawn(String name, Piece... pieces) throws IOException {
		BufferedImage image = ImageIO.read(new File("src/main/resources/assets/good-old-times/textures/gui/ee2/" + name + ".png"));
		assertEquals(CollectorGeometry.PICTURE_SIZE, image.getWidth(), name);
		assertEquals(CollectorGeometry.PICTURE_SIZE, image.getHeight(), name);
		for (Piece piece : pieces) {
			int seen = 0;
			for (int x = 0; x < piece.width(); x++) {
				for (int y = 0; y < piece.height(); y++) {
					seen += image.getRGB(piece.u() + x, piece.v() + y) >>> 24 == 0 ? 0 : 1;
				}
			}
			assertTrue(seen > 0, name + " " + piece + " is empty");
		}
	}
}
