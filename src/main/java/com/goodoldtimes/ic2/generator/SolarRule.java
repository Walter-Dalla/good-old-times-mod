package com.goodoldtimes.ic2.generator;

import java.util.function.BooleanSupplier;

/** The fuel side of the solar panel: one unit per tick while the sun was visible at the last look. */
public final class SolarRule implements GeneratorBuffer.Fuel {
	/** Ticks between two looks at the sun. */
	public static final int LOOK_PERIOD = 128;

	private final BooleanSupplier sunVisible;
	private int ticker;
	private boolean looked;
	private boolean sun;
	private int fuel;

	/**
	 * @param startPhase 0 … 127, random per panel
	 * @param sunVisible day, a dimension with a sky, open sky above the block over the panel, and
	 *                   no rain or thunder unless the biome has none; asked on the first tick and
	 *                   then every 128 ticks
	 */
	public SolarRule(int startPhase, BooleanSupplier sunVisible) {
		this.ticker = startPhase;
		this.sunVisible = sunVisible;
	}

	@Override
	public int fuel() {
		return fuel;
	}

	public void setFuel(int fuel) {
		this.fuel = fuel;
	}

	/** Whether the sun was visible at the last look. */
	public boolean sun() {
		return sun;
	}

	@Override
	public int packet() {
		return GeneratorKind.SOLAR_PANEL.packet();
	}

	@Override
	public boolean needsFuel(int stored, int packet, int capacity) {
		return true;
	}

	/** Looks at the sun when due (losing the fuel when it is gone); one unit while it shines. */
	@Override
	public boolean gain() {
		if (ticker++ % LOOK_PERIOD == 0 || !looked) {
			sun = sunVisible.getAsBoolean();
			if (!sun) {
				fuel = 0;
			}
			looked = true;
		}
		if (!sun) {
			return false;
		}
		fuel++;
		return false;
	}

	@Override
	public void burn() {
		fuel--;
	}
}
