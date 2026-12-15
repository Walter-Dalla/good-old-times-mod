package com.goodoldtimes.client.enderstorage;

import com.goodoldtimes.enderstorage.EnderButtons;

/**
 * The numbers the ender chest renderer draws, free of any game class so plain tests can check
 * them: the spinning pearl, the three dye buttons and the portal surface inside the chest, with
 * the values of the 1.2.5 EnderStorage renderer.
 * <p>
 * Unless a member says otherwise, coordinates are block-local world units (0 to 1, +Y up) of a
 * chest facing south with its lid closed; the renderer turns them by the lid and the facing.
 */
final class EnderChestGeometry {
	/** The original's value of pi for the pearl's bob. */
	private static final double PI = 3.141593;
	/** The golden ratio of the icosahedron's three rectangles. */
	private static final float PHI = 1.618034F;

	/** Scale of the pearl's icosahedron (its rectangles are 2 × 2φ before scaling). */
	static final float PEARL_SCALE = 0.05F;
	/** Fixed tilt of the pearl about the z axis, in radians, applied before its spin. */
	static final float PEARL_TILT = (float) Math.atan(0.618033984452737);

	/**
	 * The 12 vertices of the pearl around its centre, already scaled, in the original's flipped
	 * model space (the renderer draws the pearl under {@code scale(1, -1, -1)}, as the original).
	 */
	static final float[][] PEARL_VERTICES = scaled(new float[][] {
		{-1.0F, PHI, 0.0F}, {1.0F, PHI, 0.0F}, {1.0F, -PHI, 0.0F}, {-1.0F, -PHI, 0.0F},
		{0.0F, -1.0F, PHI}, {0.0F, 1.0F, PHI}, {0.0F, 1.0F, -PHI}, {0.0F, -1.0F, -PHI},
		{PHI, 0.0F, -1.0F}, {PHI, 0.0F, 1.0F}, {-PHI, 0.0F, 1.0F}, {-PHI, 0.0F, -1.0F},
	});

	/**
	 * The 20 triangles of the pearl as indices into {@link #PEARL_VERTICES}, each counter-clockwise
	 * seen from outside: five around the top vertex, ten of the belt, five around the bottom vertex.
	 */
	static final int[][] PEARL_TRIANGLES = {
		{1, 0, 5}, {1, 5, 9}, {1, 9, 8}, {1, 8, 6}, {1, 6, 0},
		{0, 11, 10}, {5, 10, 4}, {9, 4, 2}, {8, 2, 7}, {6, 7, 11},
		{2, 8, 9}, {7, 6, 8}, {11, 0, 6}, {10, 5, 0}, {4, 9, 5},
		{3, 2, 4}, {3, 7, 2}, {3, 11, 7}, {3, 10, 11}, {3, 4, 10},
	};

	/** Texture corners {u0, v0, u1, v1, u2, v2} of each pearl triangle on the 16 × 32 pearl map. */
	static final float[][] PEARL_UV = new float[PEARL_TRIANGLES.length][];

	static {
		float[] top = {0.5F, 0.0F, 0.0F, 0.25F, 1.0F, 0.25F};
		float[] beltDown = {0.5F, 0.25F, 0.0F, 0.75F, 1.0F, 0.75F};
		float[] beltUp = {0.5F, 0.75F, 0.0F, 0.25F, 1.0F, 0.25F};
		float[] bottom = {0.5F, 1.0F, 0.0F, 0.75F, 1.0F, 0.75F};
		for (int i = 0; i < 5; i++) {
			PEARL_UV[i] = top;
			PEARL_UV[5 + i] = beltDown;
			PEARL_UV[10 + i] = beltUp;
			PEARL_UV[15 + i] = bottom;
		}
	}

	/** Height of the lid's hinge (the top of the base) and its depth (the back edge), block units. */
	static final float HINGE_Y = 0.5625F;
	static final float HINGE_Z = 0.0625F;

	/**
	 * The five drawn faces of a button as indices into {@link #buttonVertices}: top, back, front,
	 * east and west, each counter-clockwise seen from outside. The bottom lies on the lid and is
	 * not drawn, as in the original.
	 */
	static final int[][] BUTTON_FACES = {
		{7, 3, 2, 6}, {4, 7, 6, 5}, {0, 1, 2, 3}, {6, 2, 1, 5}, {7, 4, 0, 3},
	};

	/**
	 * Texture offsets {u, v} of each corner of each face of {@link #BUTTON_FACES} inside a colour's
	 * cell of {@code buttons.png}: the top takes the middle of the cell, the sides the thin strips
	 * around it.
	 */
	private static final float[][][] BUTTON_UV = {
		{{0.0938F, 0.0625F}, {0.0938F, 0.1875F}, {0.1562F, 0.1875F}, {0.1562F, 0.0625F}},
		{{0.0938F, 0.0313F}, {0.0938F, 0.0313F}, {0.1562F, 0.0624F}, {0.1562F, 0.0624F}},
		{{0.0938F, 0.2186F}, {0.1562F, 0.2186F}, {0.1562F, 0.1876F}, {0.0938F, 0.1876F}},
		{{0.1563F, 0.0626F}, {0.1563F, 0.1874F}, {0.1874F, 0.1874F}, {0.1874F, 0.0626F}},
		{{0.0937F, 0.0626F}, {0.0626F, 0.0626F}, {0.0626F, 0.1874F}, {0.0937F, 0.1874F}},
	};

	/** The portal surface: a square from {@code PORTAL_MIN} to {@code PORTAL_MAX} in x and z at {@code PORTAL_Y}. */
	static final float PORTAL_MIN = 0.188F;
	static final float PORTAL_MAX = 0.812F;
	static final float PORTAL_Y = 0.626F;

	private EnderChestGeometry() {
	}

	private static float[][] scaled(float[][] vertices) {
		for (float[] v : vertices) {
			for (int i = 0; i < 3; i++) {
				v[i] *= PEARL_SCALE;
			}
		}
		return vertices;
	}

	/** Spin of the pearl about the vertical axis, in radians, at {@code time} ticks (game time plus partial tick). */
	static float pearlSpin(float time) {
		return time / 3.0F;
	}

	static float pearlSpin(long gameTime, float partial) {
		return pearlSpin(gameTime + partial);
	}

	/** Bob of the pearl, −0.1 to 0.1, one period every 50 ticks, in the original's flipped model space. */
	static float pearlBob(float time) {
		float phase = time % 50.0F / 25.0F;
		return (float) (Math.sin(phase * PI) * 0.1);
	}

	static float pearlBob(long gameTime, float partial) {
		return pearlBob(gameTime + partial);
	}

	/**
	 * Height of the pearl's centre in block-local world coordinates (+Y up, 0 at the bottom of the
	 * block). The original places it at {@code bob − lid × −0.637 × 0.75 + 0.75} in its model space,
	 * which is flipped upside down ({@code y' = 1 − y}); with the lid's radians going from 0 (closed)
	 * to about −π/2 (open), this is 0.25 − bob closed and about 1.0 − bob open: the pearl rises as
	 * the lid opens. Its x and z are the block's centre.
	 */
	static float pearlCentreY(float time, double lidRadians) {
		double flipped = pearlBob(time) - lidRadians * -0.637 * 0.75 + 0.75;
		return (float) (1.0 - flipped);
	}

	/**
	 * The 8 vertices {x, y, z} of a button on the closed lid of a chest facing south, in the
	 * original's order: 0–3 at the front ({@code z} max), 4–7 at the back; 0, 1, 4, 5 at the bottom;
	 * 0, 3, 4, 7 on the west side. Taken from the corners of {@link EnderButtons#box} with the lid
	 * closed and no turn, where the box is axis-aligned.
	 */
	static float[][] buttonVertices(int button) {
		double[] box = EnderButtons.box(button, 0, 0.0F);
		float x0 = (float) Math.min(box[0], box[3]);
		float y0 = (float) Math.min(box[1], box[4]);
		float z0 = (float) Math.min(box[2], box[5]);
		float x1 = (float) Math.max(box[0], box[3]);
		float y1 = (float) Math.max(box[1], box[4]);
		float z1 = (float) Math.max(box[2], box[5]);
		return new float[][] {
			{x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1},
			{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0},
		};
	}

	/** Top-left corner {u, v} of a colour's cell in {@code buttons.png}: a 4 × 4 grid, colour index row by row. */
	static float[] buttonCell(int colour) {
		return new float[] {0.25F * (colour % 4), 0.25F * (colour / 4)};
	}

	/** Texture coordinates {u, v} of each corner of each face of {@link #BUTTON_FACES} for a colour. */
	static float[][][] buttonUv(int colour) {
		float[] cell = buttonCell(colour);
		float[][][] uv = new float[BUTTON_UV.length][4][];
		for (int face = 0; face < BUTTON_UV.length; face++) {
			for (int corner = 0; corner < 4; corner++) {
				uv[face][corner] = new float[] {cell[0] + BUTTON_UV[face][corner][0], cell[1] + BUTTON_UV[face][corner][1]};
			}
		}
		return uv;
	}

	/** The portal surface's four corners {x, y, z}, counter-clockwise seen from above. */
	static float[][] portalSquare() {
		return new float[][] {
			{PORTAL_MIN, PORTAL_Y, PORTAL_MIN}, {PORTAL_MIN, PORTAL_Y, PORTAL_MAX},
			{PORTAL_MAX, PORTAL_Y, PORTAL_MAX}, {PORTAL_MAX, PORTAL_Y, PORTAL_MIN},
		};
	}

	/** Unit normal of the plane through a, b, c, by the right-hand rule ((b − a) × (c − b)). */
	static float[] normal(float[] a, float[] b, float[] c) {
		float ux = b[0] - a[0];
		float uy = b[1] - a[1];
		float uz = b[2] - a[2];
		float vx = c[0] - b[0];
		float vy = c[1] - b[1];
		float vz = c[2] - b[2];
		float nx = uy * vz - uz * vy;
		float ny = uz * vx - ux * vz;
		float nz = ux * vy - uy * vx;
		float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
		return length == 0.0F ? new float[] {0.0F, 1.0F, 0.0F} : new float[] {nx / length, ny / length, nz / length};
	}
}
