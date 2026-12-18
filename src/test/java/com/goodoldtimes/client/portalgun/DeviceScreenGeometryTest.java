package com.goodoldtimes.client.portalgun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.client.portalgun.DeviceScreenGeometry.Rect;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Option;
import com.goodoldtimes.portalgun.rule.PlateRule;
import com.goodoldtimes.portalgun.rule.PortalPlane;
import com.goodoldtimes.portalgun.rule.SpawnerRule;

/** The layout of the three device screens, at the two narrowest usual sizes. */
class DeviceScreenGeometryTest {
	private static final int[] WIDTHS = {320, 427};
	private static final int HEIGHT = 240;

	private static void checkApart(List<Rect> rects, int width) {
		for (int i = 0; i < rects.size(); i++) {
			Rect a = rects.get(i);
			assertTrue(a.x() >= 0 && a.y() >= 0 && a.x() + a.width() <= width && a.y() + a.height() <= HEIGHT, a + " leaves the screen");
			for (Rect b : rects.subList(i + 1, rects.size())) {
				boolean apart = a.x() + a.width() <= b.x() || b.x() + b.width() <= a.x() || a.y() + a.height() <= b.y()
						|| b.y() + b.height() <= a.y();
				assertTrue(apart, a + " overlaps " + b);
			}
		}
	}

	@Test
	void spawnerButtonsSitInFourColumnsAndTwoRows() {
		for (int width : WIDTHS) {
			List<Rect> rects = new ArrayList<>(IntStream.range(0, SpawnerRule.CHOICES)
					.mapToObj(index -> DeviceScreenGeometry.spawnerButton(index, width, HEIGHT)).toList());
			int[] columns = {width / 2 - 45, width / 2 - 21, width / 2 + 3, width / 2 + 27};
			for (int index = 0; index < SpawnerRule.CHOICES; index++) {
				assertEquals(new Rect(columns[index % 4], index < 4 ? 136 : 160, 20, 20), rects.get(index));
			}
			Rect option = DeviceScreenGeometry.spawnerOption(width, HEIGHT);
			assertEquals(new Rect(width / 2 - 25, 75, 50, 20), option);
			rects.add(option);
			checkApart(rects, width);
		}
		assertEquals(60, DeviceScreenGeometry.spawnerQuestionY(HEIGHT));
		assertEquals(120, DeviceScreenGeometry.spawnerPickY(HEIGHT));
	}

	@Test
	void plateButtonsSitInTwoRowsOfSix() {
		for (int width : WIDTHS) {
			List<Rect> rects = new ArrayList<>();
			for (boolean horizontal : new boolean[] {true, false}) {
				int[] columns = {width / 2 - 69, width / 2 - 45, width / 2 - 21, width / 2 + 3, width / 2 + 27, width / 2 + 51};
				for (int strength = 0; strength <= PlateRule.MAX; strength++) {
					Rect rect = DeviceScreenGeometry.plateButton(horizontal, strength, width, HEIGHT);
					assertEquals(new Rect(columns[strength], horizontal ? 65 : 105, 20, 20), rect);
					rects.add(rect);
				}
			}
			assertEquals(new Rect(width / 2 - 75, 145, 150, 20), DeviceScreenGeometry.plateRedstone(width, HEIGHT));
			assertEquals(new Rect(width / 2 - 100, 190, 200, 20), DeviceScreenGeometry.done(width, HEIGHT));
			rects.add(DeviceScreenGeometry.plateRedstone(width, HEIGHT));
			rects.add(DeviceScreenGeometry.done(width, HEIGHT));
			checkApart(rects, width);
		}
		assertEquals(25, DeviceScreenGeometry.plateTitleY(HEIGHT));
		assertEquals(55, DeviceScreenGeometry.plateAxisY(true, HEIGHT));
		assertEquals(95, DeviceScreenGeometry.plateAxisY(false, HEIGHT));
	}

	/** A wall plate has no horizontal 0 and a floor one no vertical 0; the current strength cannot be clicked either. */
	@Test
	void theUnusedAxisShowsADashForZero() {
		for (int set : new int[] {PortalPlane.WALL, PortalPlane.FLOOR, PortalPlane.CEILING}) {
			boolean unused = set == PortalPlane.WALL;
			assertEquals("-", DeviceScreenGeometry.plateLabel(set, unused, 0));
			assertFalse(DeviceScreenGeometry.plateActive(set, unused, 0, 3));
			assertEquals("0", DeviceScreenGeometry.plateLabel(set, !unused, 0));
			assertTrue(DeviceScreenGeometry.plateActive(set, !unused, 0, 3));
			for (int strength = 1; strength <= PlateRule.MAX; strength++) {
				assertEquals(Integer.toString(strength), DeviceScreenGeometry.plateLabel(set, unused, strength));
				assertEquals(strength != 3, DeviceScreenGeometry.plateActive(set, unused, strength, 3));
			}
		}
	}

	@Test
	void checkpointButtonsDoNotOverlap() {
		for (int width : WIDTHS) {
			List<Rect> rects = new ArrayList<>();
			for (Option option : Option.values()) {
				rects.add(DeviceScreenGeometry.checkpointButton(option, width, HEIGHT));
			}
			assertEquals(List.of(
					new Rect(width / 2 - 80, 28, 160, 20),
					new Rect(width / 2 - 65, 52, 130, 20),
					new Rect(width / 2 - 65, 76, 130, 20),
					new Rect(width / 2 - 65, 100, 130, 20),
					new Rect(width / 2 - 65, 124, 130, 20),
					new Rect(width / 2 - 80, 157, 160, 20)), rects);
			rects.add(DeviceScreenGeometry.done(width, HEIGHT));
			checkApart(rects, width);
		}
		assertEquals(15, DeviceScreenGeometry.checkpointTitleY(HEIGHT));
	}

	/** While the checkpoint is off only its first button and the trigger can be clicked. */
	@Test
	void aCheckpointThatIsOffLocksFourButtons() {
		for (Option option : Option.values()) {
			assertTrue(DeviceScreenGeometry.checkpointActive(option, true));
			assertEquals(option == Option.ENABLED || option == Option.TRIGGER, DeviceScreenGeometry.checkpointActive(option, false));
		}
	}
}
