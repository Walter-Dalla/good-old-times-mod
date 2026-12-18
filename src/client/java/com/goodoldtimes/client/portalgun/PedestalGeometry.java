package com.goodoldtimes.client.portalgun;

import java.util.List;

/**
 * What the gun pedestal's renderer draws, free of any game class so plain tests can check it: a thin
 * column on a wide foot with a two-pronged clamp on top, and where the gun rests in the clamp. The
 * parts have the original stand's sizes, so the foot reaches past the entity's 0.4 wide box.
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
	record Box(String name, float x, float y, float z, int w, int h, int d, int u, int v) {
		/** Width of the box's skin on the sheet. */
		int skinWidth() {
			return 2 * (w + d);
		}

		/** Height of the box's skin on the sheet. */
		int skinHeight() {
			return d + h;
		}
	}

	/* The original stand's sizes: a wide foot under a plate, a collar, a post narrowing to a rod, the holder on top and the indicator beside it. */
	static final Box FOOT = new Box("foot", -6, 0, -6, 12, 3, 12, 0, 0);
	static final Box PLATE = new Box("plate", -4, 3, -4, 8, 1, 8, 0, 15);
	static final Box COLLAR = new Box("collar", -2, 4, -2, 4, 2, 4, 32, 15);
	static final Box COLUMN = new Box("column", -1, 6, -1, 2, 6, 2, 48, 0);
	static final Box ROD = new Box("rod", -0.5F, 12, -0.5F, 1, 6, 1, 56, 0);
	static final Box CLAMP = new Box("clamp", -2, 18, -1, 4, 1, 2, 48, 8);
	static final Box NEAR_PRONG = new Box("near_prong", -1, 19, -2, 2, 3, 1, 48, 12);
	static final Box FAR_PRONG = new Box("far_prong", -1, 19, 1, 2, 3, 1, 54, 12);
	/** On one side of the holder only, so an empty pedestal still shows which way it faces. */
	static final Box INDICATOR = new Box("indicator", -2, 17, 1, 4, 2, 1, 32, 21);
	static final List<Box> PARTS = List.of(FOOT, PLATE, COLLAR, COLUMN, ROD, CLAMP, NEAR_PRONG, FAR_PRONG, INDICATOR);

	/** Height of the middle of the resting gun above the feet, in blocks: between the prongs, over the clamp. */
	static final float GUN_HEIGHT = 20.5F / 16.0F;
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
