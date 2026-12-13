package com.goodoldtimes.advancedmachines;

import java.util.Locale;

/**
 * The three machines of Advanced Machines 4.1, free of any game class. The recipe type each one
 * reads is mapped on the world side.
 */
public enum AdvancedKind {
	ROTARY_MACERATOR("rotary_macerator", 2, "speed", 10, "%5d RPM", 1),
	SINGULARITY_COMPRESSOR("singularity_compressor", 1, "pressure", 6, "%6d PSI", 10),
	CENTRIFUGE_EXTRACTOR("centrifuge_extractor", 3, "speed", 10, "%5d M/S", 1);

	private static final String LABEL_KEY_PREFIX = "container.good-old-times.advanced_machine.";

	private final String id;
	private final int outputs;
	private final String label;
	private final int labelX;
	private final String format;
	private final int scale;

	AdvancedKind(String id, int outputs, String label, int labelX, String format, int scale) {
		this.id = id;
		this.outputs = outputs;
		this.label = label;
		this.labelX = labelX;
		this.format = format;
		this.scale = scale;
	}

	/** Registry path, without the mod namespace. */
	public String id() {
		return id;
	}

	/** Number of output slots. */
	public int outputs() {
		return outputs;
	}

	/** Only the rotary macerator has the supplement slot. */
	public boolean hasSupplement() {
		return this == ROTARY_MACERATOR;
	}

	/** Whether the lower slot gives energy; the rotary macerator never reads it. */
	public boolean readsLowerSlot() {
		return this != ROTARY_MACERATOR;
	}

	/** Lang key of the label above the readout on the screen ("Speed:" or "Pressure:"). */
	public String readoutLabelKey() {
		return LABEL_KEY_PREFIX + label;
	}

	/** Screen x of that label: the wider "Pressure:" starts 4 px further left, as 4.1 drew it. */
	public int readoutLabelX() {
		return labelX;
	}

	/** The value shown for a speed: the speed itself, or × 10 for the compressor's PSI. */
	public int readoutValue(int speed) {
		return speed * scale;
	}

	/** The readout as the screen prints it, e.g. {@code " 7500 RPM"}. */
	public String readout(int speed) {
		return String.format(Locale.ROOT, format, readoutValue(speed));
	}
}
