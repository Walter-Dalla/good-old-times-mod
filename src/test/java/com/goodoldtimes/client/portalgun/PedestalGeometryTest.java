package com.goodoldtimes.client.portalgun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class PedestalGeometryTest {
	private static final double EPSILON = 1.0E-5;

	/**
	 * Only the height binds: the parts keep the original stand's sizes, whose foot is 0.75 wide, past
	 * the 0.4 wide entity box, as a model may be. Across, every part stays within that foot.
	 */
	@Test
	void partsStayInsideTheEntityBox() {
		PedestalGeometry.Box foot = PedestalGeometry.FOOT;
		for (PedestalGeometry.Box box : PedestalGeometry.PARTS) {
			assertTrue(box.y() >= 0 && box.y() + box.h() <= PedestalGeometry.BOX_HEIGHT, box + " sticks out along y");
			assertTrue(box.x() >= foot.x() && box.x() + box.w() <= foot.x() + foot.w(), box + " is wider than the foot along x");
			assertTrue(box.z() >= foot.z() && box.z() + box.d() <= foot.z() + foot.d(), box + " is wider than the foot along z");
		}
	}

	@Test
	void footHasTheOriginalSize() {
		assertEquals(12, PedestalGeometry.FOOT.w());
		assertEquals(12, PedestalGeometry.FOOT.d());
		assertEquals(3, PedestalGeometry.FOOT.h());
	}

	/** The indicator stands on one side of the holder only: turned half a turn, the pedestal looks different. */
	@Test
	void indicatorShowsTheFront() {
		PedestalGeometry.Box indicator = PedestalGeometry.INDICATOR;
		assertTrue(indicator.z() >= PedestalGeometry.CLAMP.z() + PedestalGeometry.CLAMP.d(), "the indicator is not beside the holder");
		assertTrue(indicator.z() > 0, "the indicator is not off the middle");
	}

	@Test
	void skinRectanglesStayOnTheSheetAndNeverOverlap() {
		List<PedestalGeometry.Box> parts = PedestalGeometry.PARTS;
		for (PedestalGeometry.Box box : parts) {
			assertTrue(box.u() >= 0 && box.u() + box.skinWidth() <= PedestalGeometry.SKIN_WIDTH, box + " leaves the sheet across");
			assertTrue(box.v() >= 0 && box.v() + box.skinHeight() <= PedestalGeometry.SKIN_HEIGHT, box + " leaves the sheet down");
		}
		for (int i = 0; i < parts.size(); i++) {
			for (int j = i + 1; j < parts.size(); j++) {
				PedestalGeometry.Box a = parts.get(i);
				PedestalGeometry.Box b = parts.get(j);
				boolean apart = a.u() + a.skinWidth() <= b.u() || b.u() + b.skinWidth() <= a.u()
						|| a.v() + a.skinHeight() <= b.v() || b.v() + b.skinHeight() <= a.v();
				assertTrue(apart, a.name() + " and " + b.name() + " share skin pixels");
			}
		}
	}

	@Test
	void footIsWiderThanTheColumnAndTheProngsFlankTheGun() {
		assertTrue(PedestalGeometry.FOOT.w() > PedestalGeometry.COLUMN.w());
		List<PedestalGeometry.Box> stack = List.of(PedestalGeometry.FOOT, PedestalGeometry.PLATE, PedestalGeometry.COLLAR,
				PedestalGeometry.COLUMN, PedestalGeometry.ROD, PedestalGeometry.CLAMP);
		for (int i = 1; i < stack.size(); i++) {
			assertEquals(stack.get(i - 1).y() + stack.get(i - 1).h(), stack.get(i).y(), stack.get(i).name() + " does not sit on " + stack.get(i - 1).name());
		}
		float gun = PedestalGeometry.GUN_HEIGHT * 16.0F;
		for (PedestalGeometry.Box prong : List.of(PedestalGeometry.NEAR_PRONG, PedestalGeometry.FAR_PRONG)) {
			assertTrue(gun > prong.y() && gun < prong.y() + prong.h(), prong.name() + " is not beside the gun");
		}
		assertTrue(PedestalGeometry.NEAR_PRONG.z() + PedestalGeometry.NEAR_PRONG.d() <= 0, "the near prong is not on the near side");
		assertTrue(PedestalGeometry.FAR_PRONG.z() >= 0, "the far prong is not on the far side");
		assertFalse(PedestalGeometry.GUN_SCALE <= 0.0F);
	}

	/** A turn about the vertical by {@code a} degrees sends +x to (cos a, 0, -sin a); the shot leaves towards yaw + 180. */
	@Test
	void barrelPointsWhereTheShotGoes() {
		for (float yaw : new float[] {0.0F, 37.5F, 90.0F, 180.0F, 270.0F, -45.0F}) {
			double turn = Math.toRadians(PedestalGeometry.barrelTurn(yaw));
			double shot = Math.toRadians(yaw + 180.0F);
			assertEquals(-Math.sin(shot), Math.cos(turn), EPSILON, "x at yaw " + yaw);
			assertEquals(Math.cos(shot), -Math.sin(turn), EPSILON, "z at yaw " + yaw);
		}
	}
}
