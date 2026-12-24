package com.goodoldtimes.client.forestry;

import com.goodoldtimes.client.forestry.BioGeneratorGeometry.Facing;
import com.goodoldtimes.client.forestry.PlanterGeometry.Face;
import com.goodoldtimes.client.forestry.PlanterGeometry.FaceUv;
import com.goodoldtimes.forestry.ApiaristChestMenu;
import com.goodoldtimes.forestry.BeePages;

/**
 * The apiarist's chest as the 1.2.5 renderer draws it: one box the size of the block, unwrapped from the
 * corner of its sheet. Like the other machines ({@link BioGeneratorGeometry}) the box is laid on its side
 * and turned to the facing: the top of the unwrap, with the latch, is the front, and its east side, with
 * the comb, is the top. Then the places of its screen, which the apiarist's bag shares, in pixels of the
 * panel and of its sheet.
 */
public final class ApiaristChestGeometry {
	/** The upright box, {x0, y0, z0, x1, y1, z1}, in sixteenths of a block. */
	static final float[] BOX = {0, 0, 0, 16, 16, 16};
	public static final int SHEET_WIDTH = 64;
	public static final int SHEET_HEIGHT = 32;
	private static final int SIDE = 16;

	/** A rectangle of the panel. */
	record Rect(int x, int y, int width, int height) {
	}

	/** Where one of the 125 slots is: its page, its row and column there, and its pixel on the panel. */
	record Place(int page, int row, int column, int x, int y) {
	}

	/** A corner on the panel or on the sheet. */
	record Point(int x, int y) {
	}

	/** The buttons that turn the pages. */
	static final Rect PREVIOUS = new Rect(99, 7, 10, 12);
	static final Rect NEXT = new Rect(179, 7, 10, 12);

	/** The top of what the panel says of each of the two species of a bee. */
	static final int ACTIVE_Y = 8;
	static final int INACTIVE_Y = 58;
	/** From that top: the name and the picture of the species. */
	static final Point NAME = new Point(10, 4);
	static final Point PICTURE = new Point(77, 1);
	private static final int PAIRINGS_X = 8;
	private static final int PAIRINGS_Y = 18;
	private static final int PAIRINGS_IN_A_ROW = 5;
	private static final int ICON_STEP = 18;
	/** The marks of the chances on the sheet: two rows of three for the mutations not found, and as many below for the others. */
	private static final int MARKS_U = 196;
	private static final int MARKS_FOUND_V = 48;
	private static final int[] CHANCES = {5, 10, 12, 15, 20};

	private ApiaristChestGeometry() {
	}

	/** How far the box is laid on its side, about z, before {@link #turnDegrees}. */
	static float laidDegrees() {
		return BioGeneratorGeometry.QUARTER;
	}

	/** The clockwise turn of the laid box about the vertical axis, seen from above. */
	static float turnDegrees(Facing facing) {
		return facing.turnDegrees();
	}

	/** The place of a slot of the chest, from 0 to 124. */
	static Place place(int slot) {
		int onPage = slot % BeePages.PAGE_SLOTS;
		int row = onPage / ApiaristChestMenu.COLUMNS;
		int column = onPage % ApiaristChestMenu.COLUMNS;
		return new Place(slot / BeePages.PAGE_SLOTS, row, column, ApiaristChestMenu.SLOTS_X + column * ApiaristChestMenu.SLOT_SIDE,
				ApiaristChestMenu.SLOTS_Y + row * ApiaristChestMenu.SLOT_SIDE);
	}

	/** Where the mutation of that index goes, from the top of its species: five in the first row, the others in the second. */
	static Point pairing(int index) {
		boolean second = index >= PAIRINGS_IN_A_ROW;
		return new Point(PAIRINGS_X + (second ? index - PAIRINGS_IN_A_ROW : index) * ICON_STEP, PAIRINGS_Y + (second ? ICON_STEP : 0));
	}

	/** The mark of a mutation on the sheet, 16 x 16: its colour tells the chance, in six steps, and its sign whether it was found. */
	static Point mark(int chance, boolean found) {
		int step = 0;
		while (step < CHANCES.length && chance >= CHANCES[step]) {
			step++;
		}
		return new Point(MARKS_U + step % 3 * SIDE, step / 3 * SIDE + (found ? MARKS_FOUND_V : 0));
	}

	/** The part of the sheet on a face of the item, which the original shows as a chest that faces east. */
	public static FaceUv itemFace(Face face) {
		int[][] corners = corners(face);
		int[][] uv = new int[4][];
		for (int i = 0; i < 4; i++) {
			// the turns of the east facing take the upright point (x, y, z) to (y, x, -z)
			uv[i] = unwrap(corners[i][1] > 0, corners[i][0] > 0, corners[i][2] < 0, face);
		}
		// a block model's face turned 90 degrees starts its sheet at the top right corner
		return uv[0][0] == uv[1][0] ? new FaceUv(uv[0][0], uv[0][1], uv[2][0], uv[2][1], 0)
				: new FaceUv(uv[3][0], uv[3][1], uv[1][0], uv[1][1], 90);
	}

	/** The corners of a face from the centre: top left, bottom left, bottom right, top right, seen from outside. */
	private static int[][] corners(Face face) {
		return switch (face) {
			case DOWN -> new int[][] {{-1, -1, 1}, {-1, -1, -1}, {1, -1, -1}, {1, -1, 1}};
			case UP -> new int[][] {{-1, 1, -1}, {-1, 1, 1}, {1, 1, 1}, {1, 1, -1}};
			case NORTH -> new int[][] {{1, 1, -1}, {1, -1, -1}, {-1, -1, -1}, {-1, 1, -1}};
			case SOUTH -> new int[][] {{-1, 1, 1}, {-1, -1, 1}, {1, -1, 1}, {1, 1, 1}};
			case WEST -> new int[][] {{-1, 1, -1}, {-1, -1, -1}, {-1, -1, 1}, {-1, 1, 1}};
			case EAST -> new int[][] {{1, 1, 1}, {1, -1, 1}, {1, -1, -1}, {1, 1, -1}};
		};
	}

	/** The pixel of a corner of the upright box, on the side of it that is {@code face} of the item. */
	private static int[] unwrap(boolean highX, boolean highY, boolean highZ, Face face) {
		return switch (face) {
			case UP, DOWN -> new int[] {highX ? (highZ ? 3 : 2) * SIDE : highZ ? 0 : SIDE, (highY ? 2 : 1) * SIDE};
			case EAST, WEST -> new int[] {SIDE + (highY ? SIDE : 0) + (highX ? SIDE : 0), highZ ? 0 : SIDE};
			case NORTH, SOUTH -> new int[] {highZ ? (highX ? 3 : 4) * SIDE : SIDE + (highX ? SIDE : 0), (highY ? 2 : 1) * SIDE};
		};
	}
}
