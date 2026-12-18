package com.goodoldtimes.client.portalgun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class PedestalGeometryTest {
	private static final double EPSILON = 1.0E-5;

	@Test
	void partsStayInsideTheEntityBox() {
		float half = PedestalGeometry.BOX_WIDTH / 2.0F;
		for (PedestalGeometry.Box box : PedestalGeometry.PARTS) {
			assertTrue(box.x() >= -half && box.x() + box.w() <= half, box + " sticks out along x");
			assertTrue(box.z() >= -half && box.z() + box.d() <= half, box + " sticks out along z");
			assertTrue(box.y() >= 0 && box.y() + box.h() <= PedestalGeometry.BOX_HEIGHT, box + " sticks out along y");
		}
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
		assertEquals(PedestalGeometry.FOOT.y() + PedestalGeometry.FOOT.h(), PedestalGeometry.COLUMN.y());
		assertEquals(PedestalGeometry.COLUMN.y() + PedestalGeometry.COLUMN.h(), PedestalGeometry.CLAMP.y());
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
