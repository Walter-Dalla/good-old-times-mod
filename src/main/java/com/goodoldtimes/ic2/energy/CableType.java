package com.goodoldtimes.ic2.energy;

import org.jspecify.annotations.Nullable;

/**
 * The thirteen cables, in the original's order. Ids keep the 1.2.5 names: {@code copper_cable}
 * is the insulated copper cable, {@code gold_cable} bare gold, {@code hv_cable} bare iron and
 * {@code ultra_low_current_cable} tin.
 */
public enum CableType {
	COPPER_CABLE("copper_cable", 0.2, 32, 33, 6),
	UNINSULATED_COPPER_CABLE("uninsulated_copper_cable", 0.3, 8, 33, 4),
	GOLD_CABLE("gold_cable", 0.5, 8, 129, 3),
	INSULATED_GOLD_CABLE("insulated_gold_cable", 0.45, 32, 129, 5),
	DOUBLE_INSULATED_GOLD_CABLE("double_insulated_gold_cable", 0.4, 128, 129, 6),
	HV_CABLE("hv_cable", 1.0, 0, 2049, 6),
	INSULATED_HV_CABLE("insulated_hv_cable", 0.95, 128, 2049, 8),
	DOUBLE_INSULATED_HV_CABLE("double_insulated_hv_cable", 0.9, 512, 2049, 10),
	QUAD_INSULATED_HV_CABLE("quad_insulated_hv_cable", 0.8, 9001, 2049, 12),
	GLASS_FIBRE_CABLE("glass_fibre_cable", 0.025, 9001, 513, 4),
	ULTRA_LOW_CURRENT_CABLE("ultra_low_current_cable", 0.025, 3, 6, 5),
	EU_DETECTOR_CABLE("eu_detector_cable", 0.5, 9001, 2049, 8),
	EU_SPLITTER_CABLE("eu_splitter_cable", 0.5, 9001, 2049, 8);

	/** The insulation of every cable breaks at this energy. */
	public static final int INSULATION_BREAKDOWN = 9001;

	private final String id;
	private final double loss;
	private final int insulationAbsorption;
	private final int conductorBreakdown;
	private final int thickness;

	CableType(String id, double loss, int insulationAbsorption, int conductorBreakdown, int thickness) {
		this.id = id;
		this.loss = loss;
		this.insulationAbsorption = insulationAbsorption;
		this.conductorBreakdown = conductorBreakdown;
		this.thickness = thickness;
	}

	/** Registry path, without the namespace. */
	public String id() {
		return id;
	}

	/** EU lost per block. */
	public double loss() {
		return loss;
	}

	public int insulationAbsorption() {
		return insulationAbsorption;
	}

	public int conductorBreakdown() {
		return conductorBreakdown;
	}

	/** Width of the cable, in sixteenths of a block. */
	public int thickness() {
		return thickness;
	}

	/** The cable with one more layer of insulation; {@code null} when it takes none. */
	public @Nullable CableType moreInsulation() {
		return switch (this) {
			case UNINSULATED_COPPER_CABLE -> COPPER_CABLE;
			case GOLD_CABLE -> INSULATED_GOLD_CABLE;
			case INSULATED_GOLD_CABLE -> DOUBLE_INSULATED_GOLD_CABLE;
			case HV_CABLE -> INSULATED_HV_CABLE;
			case INSULATED_HV_CABLE -> DOUBLE_INSULATED_HV_CABLE;
			case DOUBLE_INSULATED_HV_CABLE -> QUAD_INSULATED_HV_CABLE;
			default -> null;
		};
	}

	/** The cable with one layer of insulation less; {@code null} when it has none to give. */
	public @Nullable CableType lessInsulation() {
		return switch (this) {
			case COPPER_CABLE -> UNINSULATED_COPPER_CABLE;
			case INSULATED_GOLD_CABLE -> GOLD_CABLE;
			case DOUBLE_INSULATED_GOLD_CABLE -> INSULATED_GOLD_CABLE;
			case INSULATED_HV_CABLE -> HV_CABLE;
			case DOUBLE_INSULATED_HV_CABLE -> INSULATED_HV_CABLE;
			case QUAD_INSULATED_HV_CABLE -> DOUBLE_INSULATED_HV_CABLE;
			default -> null;
		};
	}
}
