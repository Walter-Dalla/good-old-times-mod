package com.goodoldtimes.client.portalgun;

import java.util.Arrays;

/**
 * The shapes of the view through a linked portal, free of any game class so plain tests can check
 * them. The original draws the view's image into the lower left of a square-celled texture sheet,
 * masks it with an ellipse and shows part of the sheet on the portal's two cells; here the same
 * ellipse is geometry, cut in two at the line between the cells.
 *
 * <p>Places are in a cell's quad space, x and y from -0.5 to 0.5 with y toward the portal's upper
 * cell. The image is a render target of {@link #IMAGE_WIDTH} x {@link #IMAGE_HEIGHT}, whose rows go
 * from the bottom up: <b>v 1 is the image's top</b>, so whoever draws these u, v does not flip them.
 *
 * <p>{@code topCell} is the cell that is upper in quad space.
 */
final class PortalViewGeometry {
	/** The image the original draws and masks, in pixels. */
	static final int IMAGE_WIDTH = 683;
	static final int IMAGE_HEIGHT = 1355;
	/** The sheet the image lies in, in pixels; the original draws 2048 rows and keeps the lower ones. */
	static final int SHEET_WIDTH = 1024;
	static final int SHEET_HEIGHT = 2048;
	/** The part of the sheet, along u and along v, shown on the portal's one by two cells. */
	static final double SHOWN = 0.66;
	/** The mask's half-axes over the image's half sides. */
	static final double MASK = 0.9;
	/** Slices of each ellipse. */
	static final int SLICES = 50;
	/** Half-axes of the fog-coloured disc behind the image, in blocks. */
	static final double DISC_HALF_WIDTH = 0.47;
	static final double DISC_HALF_HEIGHT = 0.9;

	/** Pixels of the image on one block, across and up the portal. */
	private static final double PIXELS_ACROSS = SHOWN * SHEET_WIDTH;
	private static final double PIXELS_UP = SHOWN * SHEET_HEIGHT / 2.0;
	/** Below this area, in square blocks, a cut slice is dropped. */
	private static final double NO_AREA = 1e-9;

	private PortalViewGeometry() {
	}

	/** The image's ellipse in one cell: quads (a slice repeats a corner), x, y, u, v per vertex. */
	static float[] ellipse(boolean topCell) {
		return fan(topCell, IMAGE_WIDTH / 2.0 / PIXELS_ACROSS - 0.5, IMAGE_HEIGHT / 2.0 / PIXELS_UP - 1.0,
				MASK * IMAGE_WIDTH / 2.0 / PIXELS_ACROSS, MASK * IMAGE_HEIGHT / 2.0 / PIXELS_UP, true);
	}

	/** The fog-coloured disc in one cell: quads (a slice repeats a corner), x, y per vertex. */
	static float[] disc(boolean topCell) {
		return fan(topCell, 0.0, 0.0, DISC_HALF_WIDTH, DISC_HALF_HEIGHT, false);
	}

	/** The unmasked image on a cell: u, v of its corners, upper left, lower left, lower right, upper right. */
	static float[] wholeCell(boolean topCell) {
		double low = topCell ? 0.0 : -1.0;
		float u0 = u(-0.5);
		float u1 = u(0.5);
		float v0 = v(low);
		float v1 = v(low + 1.0);
		return new float[] {u0, v1, u0, v0, u1, v0, u1, v1};
	}

	private static float u(double x) {
		return (float) ((x + 0.5) * PIXELS_ACROSS / IMAGE_WIDTH);
	}

	/** The v of a height above the line between the cells. */
	private static float v(double height) {
		return (float) ((height + 1.0) * PIXELS_UP / IMAGE_HEIGHT);
	}

	/**
	 * An ellipse's fan of {@link #SLICES} triangles, counterclockwise, each cut at the line between the
	 * cells (height 0) to the three or four corners inside the cell.
	 */
	private static float[] fan(boolean topCell, double centreX, double centreHeight, double halfWidth, double halfHeight, boolean image) {
		int stride = image ? 4 : 2;
		float[] out = new float[SLICES * 4 * stride];
		int size = 0;
		for (int slice = 0; slice < SLICES; slice++) {
			double[][] cut = cut(topCell, new double[][] {
					{centreX, centreHeight},
					rim(slice, centreX, centreHeight, halfWidth, halfHeight),
					rim(slice + 1, centreX, centreHeight, halfWidth, halfHeight)});
			if (area(cut) < NO_AREA) {
				continue;
			}
			for (int corner = 0; corner < 4; corner++) {
				double[] at = cut[Math.min(corner, cut.length - 1)];
				out[size++] = (float) at[0];
				out[size++] = (float) (at[1] + (topCell ? -0.5 : 0.5));
				if (image) {
					out[size++] = u(at[0]);
					out[size++] = v(at[1]);
				}
			}
		}
		return Arrays.copyOf(out, size);
	}

	private static double[] rim(int slice, double centreX, double centreHeight, double halfWidth, double halfHeight) {
		double angle = 2.0 * Math.PI * slice / SLICES;
		return new double[] {centreX + halfWidth * Math.cos(angle), centreHeight + halfHeight * Math.sin(angle)};
	}

	/** The part of a triangle on the cell's side of height 0: none, three or four corners. */
	private static double[][] cut(boolean topCell, double[][] triangle) {
		double[][] out = new double[4][];
		int size = 0;
		for (int i = 0; i < 3; i++) {
			double[] from = triangle[i];
			double[] to = triangle[(i + 1) % 3];
			boolean fromInside = topCell ? from[1] >= 0.0 : from[1] <= 0.0;
			boolean toInside = topCell ? to[1] >= 0.0 : to[1] <= 0.0;
			if (fromInside) {
				out[size++] = from;
			}
			if (fromInside != toInside) {
				double part = from[1] / (from[1] - to[1]);
				out[size++] = new double[] {from[0] + (to[0] - from[0]) * part, 0.0};
			}
		}
		return Arrays.copyOf(out, size);
	}

	private static double area(double[][] corners) {
		double twice = 0.0;
		for (int i = 0; i < corners.length; i++) {
			double[] a = corners[i];
			double[] b = corners[(i + 1) % corners.length];
			twice += a[0] * b[1] - b[0] * a[1];
		}
		return Math.abs(twice) / 2.0;
	}
}
