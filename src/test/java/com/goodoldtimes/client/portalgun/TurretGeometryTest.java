package com.goodoldtimes.client.portalgun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.client.portalgun.TurretGeometry.Box;
import com.goodoldtimes.client.portalgun.TurretGeometry.Part;
import com.goodoldtimes.portalgun.rule.BulletRule;
import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;
import com.goodoldtimes.portalgun.rule.TurretRule;
import com.goodoldtimes.portalgun.rule.TurretRule.Kind;
import org.junit.jupiter.api.Test;

/** The turret model's numbers against the turret's box and the bullet rule. */
class TurretGeometryTest {
	private static final double EPSILON = 1e-5;

	@Test
	void panelsSlideFromClosedToOpen() {
		assertEquals(0.0F, TurretGeometry.panelOffset(0, 0, 0.5F), EPSILON);
		assertEquals(TurretGeometry.PANEL_TRAVEL, TurretGeometry.panelOffset(10, 10, 0.3F), EPSILON);
		assertEquals(TurretGeometry.PANEL_TRAVEL * 0.45F, TurretGeometry.panelOffset(5, 4, 0.5F), EPSILON);
		assertEquals(TurretGeometry.PANEL_TRAVEL * 0.4F, TurretGeometry.panelOffset(4, 5, 1.0F), EPSILON);
		assertEquals(TurretGeometry.PANEL_TRAVEL * 0.5F, TurretGeometry.panelOffset(4, 5, 0.0F), EPSILON);
	}

	@Test
	void barrelsMatchTheBulletRule() {
		for (int index = 1; index <= 4; index++) {
			Point model = TurretGeometry.barrel(index);
			Point rule = BulletRule.barrel(0.0F, index);
			assertEquals(rule.x(), model.x(), EPSILON, "sideways, barrel " + index);
			assertEquals(rule.y(), model.y(), EPSILON, "height, barrel " + index);
			assertTrue(model.z() > 0.0, "barrel " + index + " points ahead");
		}
	}

	@Test
	void theHeadYawIsTheBodysDifferenceNotLimited() {
		assertEquals(50.0F, TurretGeometry.headYaw(90.0F, 140.0F), EPSILON);
		assertEquals(-50.0F, TurretGeometry.headYaw(10.0F, 320.0F), EPSILON);
		assertEquals(0.0F, TurretGeometry.headYaw(-360.0F, 0.0F), EPSILON);
	}

	@Test
	void theLaserShowsOnLivingFreeGuardsAndFlickersOnFaultyOnes() {
		assertTrue(TurretGeometry.showsLaser(Kind.GUARD, true, false, false, 0));
		assertFalse(TurretGeometry.showsLaser(Kind.GUARD, false, false, false, 5), "dead");
		assertFalse(TurretGeometry.showsLaser(Kind.GUARD, true, true, false, 5), "bouncy");
		assertFalse(TurretGeometry.showsLaser(Kind.GUARD, true, false, true, 5), "held");
		assertFalse(TurretGeometry.showsLaser(Kind.SINGING, true, false, false, 5), "singing");
		assertFalse(TurretGeometry.showsLaser(Kind.FAULTY, true, false, false, 0), "faulty, roll 0");
		int shown = 0;
		for (int roll = 0; roll < TurretGeometry.LASER_FLICKER; roll++) {
			shown += TurretGeometry.showsLaser(Kind.FAULTY, true, false, false, roll) ? 1 : 0;
		}
		assertEquals(10, shown, "faulty: off 1 roll in 11");
	}

	@Test
	void closedPartsStayInsideTheTurretsBox() {
		double half = TurretRule.WIDTH / 2.0 + EPSILON;
		for (Part part : TurretGeometry.PARTS) {
			for (Box box : part.boxes()) {
				for (int corner = 0; corner < 8; corner++) {
					double[] at = TurretGeometry.place(part, box.x() + ((corner & 1) == 0 ? 0 : box.width()),
							box.y() + ((corner & 2) == 0 ? 0 : box.height()), box.z() + ((corner & 4) == 0 ? 0 : box.depth()));
					double x = TurretGeometry.blocks((float) at[0]);
					double up = TurretGeometry.blocks((float) (TurretGeometry.FEET - at[1]));
					double z = TurretGeometry.blocks((float) at[2]);
					String where = box.name() + " corner " + corner;
					assertTrue(Math.abs(x) <= half, where + " x " + x);
					assertTrue(Math.abs(z) <= half, where + " z " + z);
					assertTrue(up >= -EPSILON && up <= TurretRule.HEIGHT + EPSILON, where + " height " + up);
				}
			}
		}
	}

	@Test
	void noTwoTextureRectanglesOverlap() {
		List<Box> boxes = new ArrayList<>();
		TurretGeometry.PARTS.forEach(part -> boxes.addAll(part.boxes()));
		for (int i = 0; i < boxes.size(); i++) {
			Box a = boxes.get(i);
			assertTrue(a.u() >= 0 && a.v() >= 0 && a.u() + a.textureWidth() <= TurretGeometry.TEXTURE_SIZE
					&& a.v() + a.textureHeight() <= TurretGeometry.TEXTURE_SIZE, a.name() + " on the skin");
			for (int j = i + 1; j < boxes.size(); j++) {
				Box b = boxes.get(j);
				boolean overlap = a.u() < b.u() + b.textureWidth() && b.u() < a.u() + a.textureWidth()
						&& a.v() < b.v() + b.textureHeight() && b.v() < a.v() + a.textureHeight();
				assertFalse(overlap, a.name() + " and " + b.name());
			}
		}
	}
}
