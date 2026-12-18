package com.goodoldtimes.client.portalgun;

import java.util.List;

/**
 * What the gun pedestal's renderer draws, free of any game class so plain tests can check it: a short
 * column on a wider foot with a two-pronged clamp on top, and where the gun rests in the clamp.
 *
 * <p>Boxes are in pixels (1/16 of a block) around the entity's feet: x and z from its middle, y up
 * from its feet. The barrel of the gun in the clamp points along +x; the renderer turns that axis to
 * the pedestal's yaw + 180, where its shot goes. The prongs stand on either side of the gun, along z.
 */
final class PedestalGeometry {
	/** The entity's box, in pixels: as wide as {@code PedestalRule.WIDTH}, as high as {@code PedestalRule.HEIGHT}. */
	static final float BOX_WIDTH = 0.4F * 16.0F;
	static final float BOX_HEIGHT = 1.4F * 16.0F;
	/** The skin's size, in pixels. */
	static final int SKIN_WIDTH = 64;
	static final int SKIN_HEIGHT = 32;

	/**
	 * One box of the model and where its skin starts on the sheet.
	 *
	 * @param x the low corner, in pixels
	 * @param w the size along x, in pixels
	 * @param u the skin's corner, laid out as the game lays out a box: {@code 2 * (w + d)} wide, {@code d + h} high
	 */
	record Box(String name, int x, int y, int z, int w, int h, int d, int u, int v) {
		/** Width of the box's skin on the sheet. */
		int skinWidth() {
			return 2 * (w + d);
		}

		/** Height of the box's skin on the sheet. */
		int skinHeight() {
			return d + h;
		}
	}

	static final Box FOOT = new Box("foot", -3, 0, -3, 6, 2, 6, 0, 0);
	static final Box COLUMN = new Box("column", -1, 2, -1, 2, 14, 2, 0, 8);
	static final Box CLAMP = new Box("clamp", -1, 16, -3, 2, 1, 6, 24, 0);
	static final Box NEAR_PRONG = new Box("near_prong", -1, 17, -3, 2, 3, 1, 24, 8);
	static final Box FAR_PRONG = new Box("far_prong", -1, 17, 2, 2, 3, 1, 32, 8);
	static final List<Box> PARTS = List.of(FOOT, COLUMN, CLAMP, NEAR_PRONG, FAR_PRONG);

	/** Height of the middle of the resting gun above the feet, in blocks: between the prongs, over the clamp. */
	static final float GUN_HEIGHT = 18.5F / 16.0F;
	/** The gun's drawn size against its item model, which is one block across. */
	static final float GUN_SCALE = 0.6F;
	/** The gun's flat icon points up and right: it is turned by this much about its own depth to lie level. */
	static final float GUN_ROLL = -45.0F;

	private PedestalGeometry() {
	}

	/** The yaw of the renderer's turn about the vertical that brings +x to the pedestal's yaw + 180. */
	static float barrelTurn(float yaw) {
		return 90.0F - yaw;
	}
}
