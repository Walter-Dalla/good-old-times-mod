package com.goodoldtimes.client.forestry;

import com.goodoldtimes.client.forestry.PlanterGeometry.Box;
import com.goodoldtimes.client.forestry.PlanterGeometry.Turn;
import java.util.List;

/**
 * The mill as the 1.2.5 renderer draws it, the same for every mill and every placement: a pedestal, a
 * column whose skin shows the charge, a fixed extension across its middle, and two blades that slide
 * apart along it and back once per turn. Boxes and skins as in {@link PlanterGeometry}, whose
 * {@link PlanterGeometry#faceUv} serves these boxes too.
 */
public final class MillGeometry {
	/** The charge of a mill about to fire. */
	public static final int MAX_CHARGE = 7;
	/** How far each blade is from its rest at half a turn, in sixteenths of a block. */
	public static final float BLADE_REACH = 3.99F;
	/** The sense of {@link #bladeTravel} along x for each blade: the first goes west, the second east. */
	public static final int BLADE1_SENSE = -1;
	public static final int BLADE2_SENSE = 1;

	private static final int UPDATES_PER_TICK = 2;

	private static final List<Box> BOXES = boxes("column");
	private static final List<Box> REST_BOXES = boxes(column(0));

	private MillGeometry() {
	}

	/**
	 * Pedestal, column, extension and the two blades at rest, in the order they are drawn. The skin of
	 * the column ends in {@link #column} of the charge, not in its part's name.
	 */
	public static List<Box> boxes() {
		return BOXES;
	}

	/** The mill at progress 0 and charge 0, as the item shows it: every part is the end of its skin's name. */
	public static List<Box> restBoxes() {
		return REST_BOXES;
	}

	private static List<Box> boxes(String column) {
		return List.of(
				PlanterGeometry.centred("pedestal", -8, -8, -8, 16, 1, 16, Turn.QUARTER_ABOUT_Y),
				PlanterGeometry.centred(column, -2, -7, -2, 4, 15, 4, Turn.QUARTER_ABOUT_Y),
				PlanterGeometry.centred("extension", -7, 0, -1, 14, 2, 2, Turn.NONE),
				PlanterGeometry.centred("blade1", -4, -5, -3, 8, 12, 1, Turn.QUARTER_ABOUT_Y),
				PlanterGeometry.centred("blade2", -4, -5, 2, 8, 12, 1, Turn.QUARTER_ABOUT_Y));
	}

	/** The end of the column's skin name at this charge, kept within 0 to {@link #MAX_CHARGE}. */
	public static String column(int charge) {
		return "column_" + Math.clamp(charge, 0, MAX_CHARGE);
	}

	/** How far each blade is from its rest, in sixteenths of a block: out in the first half of the turn, back in the other. */
	public static float bladeTravel(float progress) {
		if (progress > 0.5F) {
			return BLADE_REACH - (progress - 0.5F) * 2.0F * BLADE_REACH;
		}
		return progress * 2.0F * BLADE_REACH;
	}

	/**
	 * The progress to draw between two ticks: the mill grows it twice per tick.
	 *
	 * @param speed what one update adds; 0 for a mill that is not turning, or it would tremble at rest
	 */
	public static float drawnProgress(float progress, float speed, float partialTick) {
		return Math.min(1.0F, progress + speed * UPDATES_PER_TICK * partialTick);
	}
}
