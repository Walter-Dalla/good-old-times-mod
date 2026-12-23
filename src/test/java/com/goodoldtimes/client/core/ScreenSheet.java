package com.goodoldtimes.client.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import javax.imageio.ImageIO;

/**
 * A committed 256 x 256 screen sheet, asked where its panel ends and where it draws its slot frames,
 * recesses and pieces, so that a test compares a screen's numbers with the picture. No game class.
 */
public final class ScreenSheet {
	/** The top and left edge of every slot frame and recess is a dark grey, one or two shades off on some; never black. */
	private static final int DARK_FROM = 0x30;
	private static final int DARK_TO = 0x3A;
	/** The bottom and right edge is white, or a very light grey on some frames. */
	private static final int LIGHT_FROM = 0xE0;
	/** The plain grey of the panels, and of the ground some pieces have around them. */
	private static final int PANEL_GREY = 0xC6;
	/** A column that crosses every panel of the sheets, and a row below every piece beside a panel. */
	private static final int PANEL_COLUMN = 88;
	private static final int PANEL_ROW = 100;

	private final String name;
	private final BufferedImage image;

	private ScreenSheet(String name, BufferedImage image) {
		this.name = name;
		this.image = image;
	}

	/** The sheet {@code gui/container/<name>.png} of the mod. */
	public static ScreenSheet load(String name) throws IOException {
		return resource("/assets/good-old-times/textures/gui/container/" + name + ".png");
	}

	public static ScreenSheet resource(String path) throws IOException {
		try (InputStream stream = ScreenSheet.class.getResourceAsStream(path)) {
			assertNotNull(stream, "missing " + path);
			BufferedImage image = ImageIO.read(stream);
			assertEquals(256, image.getWidth(), path);
			assertEquals(256, image.getHeight(), path);
			return new ScreenSheet(path, image);
		}
	}

	private int argb(int x, int y) {
		return image.getRGB(x, y);
	}

	private boolean opaque(int x, int y) {
		return argb(x, y) >>> 24 != 0;
	}

	private boolean dark(int x, int y) {
		return grey(x, y) >= DARK_FROM && grey(x, y) <= DARK_TO;
	}

	/** The shade of an opaque grey pixel, -1 for any other. */
	private int grey(int x, int y) {
		int argb = argb(x, y);
		int shade = argb & 0xFF;
		return opaque(x, y) && (argb >> 16 & 0xFF) == shade && (argb >> 8 & 0xFF) == shade ? shade : -1;
	}

	private boolean light(int x, int y) {
		return grey(x, y) >= LIGHT_FROM;
	}

	public int panelWidth() {
		int x = 0;
		while (opaque(x, PANEL_ROW)) {
			x++;
		}
		return x;
	}

	public int panelHeight() {
		int y = 255;
		while (!opaque(PANEL_COLUMN, y)) {
			y--;
		}
		return y + 1;
	}

	/** The window shows the whole panel and nothing beyond it. */
	public void assertWindow(int width, int height) {
		assertEquals(panelWidth(), width, name + ": window width");
		assertEquals(panelHeight(), height, name + ": window height");
	}

	/** A slot whose item corner is (x, y) sits in an 18 x 18 frame. */
	public void assertSlot(int x, int y) {
		assertRecess(x, y, 16, 16);
	}

	/** {@code rows} by {@code columns} slots, 18 apart. */
	public void assertSlots(int x, int y, int columns, int rows) {
		for (int row = 0; row < rows; row++) {
			for (int column = 0; column < columns; column++) {
				assertSlot(x + column * 18, y + row * 18);
			}
		}
	}

	/** The inside of a recess: dark edge just above and left of it, light edge just below and right, neither inside. */
	public void assertRecess(int x, int y, int width, int height) {
		String where = name + ": recess at (" + x + ", " + y + "), " + width + " x " + height;
		int right = x + width - 1;
		int bottom = y + height - 1;
		assertTrue(dark(x - 1, y) && dark(x - 1, bottom), where + ", left edge");
		assertTrue(dark(x, y - 1) && dark(right, y - 1), where + ", top edge");
		assertTrue(light(right + 1, y) && light(right + 1, bottom), where + ", right edge");
		assertTrue(light(x, bottom + 1) && light(right, bottom + 1), where + ", bottom edge");
		assertFalse(dark(x, y) || light(right, bottom), where + ", an edge lies inside");
	}

	/** The opaque pixels of the region (from {@code left}, {@code top}, up to the ends, exclusive) fill exactly this box. */
	public void assertPiece(int left, int top, int rightEnd, int bottomEnd, int u, int v, int width, int height) {
		int minX = 256;
		int minY = 256;
		int maxX = -1;
		int maxY = -1;
		for (int y = top; y < bottomEnd; y++) {
			for (int x = left; x < rightEnd; x++) {
				if (opaque(x, y)) {
					minX = Math.min(minX, x);
					minY = Math.min(minY, y);
					maxX = Math.max(maxX, x);
					maxY = Math.max(maxY, y);
				}
			}
		}
		String box = name + ": the piece drawn from (" + u + ", " + v + ")";
		assertEquals(minX, u, box + ", left");
		assertEquals(minY, v, box + ", top");
		assertEquals(maxX - minX + 1, width, box + ", width");
		assertEquals(maxY - minY + 1, height, box + ", height");
	}

	/** Pixels of the piece at (u, v) equal to the panel's under it when it is drawn at (x, y). */
	private int matches(int u, int v, int width, int height, int x, int y) {
		int count = 0;
		for (int dy = 0; dy < height; dy++) {
			for (int dx = 0; dx < width; dx++) {
				if (opaque(u + dx, v + dy) && argb(u + dx, v + dy) == argb(x + dx, y + dy)) {
					count++;
				}
			}
		}
		return count;
	}

	/** The piece covers its empty drawing on the panel: one pixel off in any direction fits worse. */
	public void assertCovers(int u, int v, int width, int height, int x, int y) {
		int here = matches(u, v, width, height, x, y);
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				if (dx != 0 || dy != 0) {
					assertTrue(here > matches(u, v, width, height, x + dx, y + dy),
							name + ": the piece at (" + u + ", " + v + ") fits the panel better at (" + (x + dx) + ", " + (y + dy) + ") than at ("
									+ x + ", " + y + ")");
				}
			}
		}
	}

	private boolean drawn(int x, int y) {
		return opaque(x, y) && grey(x, y) != PANEL_GREY;
	}

	/** Pixels where the piece and the panel under it both show something, or both the plain grey. */
	private int outlineMatches(int u, int v, int width, int height, int x, int y) {
		int count = 0;
		for (int dy = 0; dy < height; dy++) {
			for (int dx = 0; dx < width; dx++) {
				if (drawn(u + dx, v + dy) == drawn(x + dx, y + dy)) {
					count++;
				}
			}
		}
		return count;
	}

	/** As {@link #assertCovers}, by outline: for a full piece that has other colours than its empty drawing. */
	public void assertCoversOutline(int u, int v, int width, int height, int x, int y) {
		int here = outlineMatches(u, v, width, height, x, y);
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				if (dx != 0 || dy != 0) {
					assertTrue(here > outlineMatches(u, v, width, height, x + dx, y + dy),
							name + ": the outline at (" + u + ", " + v + ") fits the panel as well at (" + (x + dx) + ", " + (y + dy) + ") as at ("
									+ x + ", " + y + ")");
				}
			}
		}
	}

	/** Every pixel of the box is, and none on its four outer sides is, one of the blues of the water. */
	public void assertWater(int u, int v, int width, int height) {
		for (int y = v - 1; y <= v + height; y++) {
			for (int x = u - 1; x <= u + width; x++) {
				boolean inside = x >= u && x < u + width && y >= v && y < v + height;
				boolean water = opaque(x, y) && (argb(x, y) & 0xFF) == 0xFF && (argb(x, y) >> 16 & 0xFF) < 0x80;
				assertEquals(inside, water, name + ": water at (" + x + ", " + y + ")");
			}
		}
	}

	/** The sheet's row under a piece is the panel's row under its place, so leaving it out changes nothing. */
	public void assertSameRow(int u, int v, int width, int x, int y) {
		for (int dx = 0; dx < width; dx++) {
			assertEquals(argb(x + dx, y), argb(u + dx, v), name + ": row " + v + ", column " + (u + dx));
		}
	}
}
