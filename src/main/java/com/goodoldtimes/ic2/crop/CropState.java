package com.goodoldtimes.ic2.crop;

/**
 * Everything one crop stick holds. The block entity saves every field except the three cached
 * readings ({@link #humidity}, {@link #nutrients}, {@link #airQuality}) and {@link #dirty}.
 */
public final class CropState {
	/** Species id of {@link CropSpecies}; {@link #EMPTY} = a stick with no plant. */
	public int species = EMPTY;
	public int size;
	/** The three stats, each 0 to 31. */
	public int growth;
	public int gain;
	public int resistance;
	public int scanLevel;
	public int growthPoints;
	public int nutrientStorage;
	public int waterStorage;
	public int weedExStorage;
	/** A double stick, the one where crossing happens. */
	public boolean upgraded;
	/** Free values a species may keep. */
	public short[] data = new short[16];
	/** Cached readings of the surroundings; {@link #UNKNOWN} = read again on the next use. */
	public int humidity = UNKNOWN;
	public int nutrients = UNKNOWN;
	public int airQuality = UNKNOWN;
	/** Set when what the player sees may have changed; the block clears it after updating. */
	public boolean dirty = true;

	public static final int EMPTY = -1;
	public static final int UNKNOWN = -1;

	/** Whether a plant (weed included) is on the stick. */
	public boolean hasPlant() {
		return species >= 0;
	}

	/** The card of the plant; the weed's for an empty stick, as the original answers. */
	public CropCard card() {
		return CropSpecies.byId(species);
	}

	/**
	 * Empties the stick: plant, size, stats, scan level, species data, cached readings and the double
	 * stick go; growth points and the three storages stay.
	 */
	public void reset() {
		species = EMPTY;
		size = 0;
		data = new short[16];
		dirty = true;
		gain = 0;
		resistance = 0;
		growth = 0;
		nutrients = UNKNOWN;
		airQuality = UNKNOWN;
		humidity = UNKNOWN;
		upgraded = false;
		scanLevel = 0;
	}
}
