package com.goodoldtimes.advancedmachines;

import java.util.Locale;

/**
 * The three machines of Advanced Machines 4.1, free of any game class. The recipe type each one
 * reads is mapped on the world side.
 */
public enum AdvancedKind {
	ROTARY_MACERATOR("rotary_macerator", 2, "Speed:", "%5d RPM", 1),
	SINGULARITY_COMPRESSOR("singularity_compressor", 1, "Pressure:", "%6d PSI", 10),
	CENTRIFUGE_EXTRACTOR("centrifuge_extractor", 3, "Speed:", "%5d M/S", 1);

	private final String id;
	private final int outputs;
	private final String label;
	private final String format;
	private final int scale;

	AdvancedKind(String id, int outputs, String label, String format, int scale) {
		this.id = id;
		this.outputs = outputs;
		this.label = label;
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

	/** The English word above the readout on the screen ("Speed:" or "Pressure:"). */
	public String readoutLabel() {
		return label;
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
