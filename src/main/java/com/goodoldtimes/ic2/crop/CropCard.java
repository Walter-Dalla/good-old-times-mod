package com.goodoldtimes.ic2.crop;

import java.util.Arrays;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * One plant species of the crop sticks: its numbers and the hooks where it departs from the common
 * rule ({@link CropRule}). Items are named by id string. Register a new species with
 * {@link CropSpecies#register(CropCard)}.
 */
public abstract class CropCard {
	public static final int CHEMISTRY = 0;
	public static final int FOOD = 1;
	public static final int DEFENCE = 2;
	public static final int COLOUR = 3;
	public static final int WEED = 4;

	public static final String SEED_BAG = "good-old-times:crop_seed";

	/** Stats a seed bag carries. */
	public record Seed(int species, int growth, int gain, int resistance, int scanLevel) {
	}

	/** Items that fall: {@code seed} is set only for a seed bag. */
	public record Drop(String item, int count, Seed seed) {
		public static Drop of(String item, int count) {
			return new Drop(item, count, null);
		}

		public static Drop of(String item) {
			return new Drop(item, 1, null);
		}

		public Drop plusOne() {
			return new Drop(item, count + 1, seed);
		}
	}

	private final String name;
	private final String discoveredBy;
	private final int tier;
	private final int[] stats;
	private final String[] attributes;
	private final int maxSize;

	/**
	 * @param stats      chemistry, food, defence, colour, weed
	 * @param maxSize    the largest size the plant has a stage for
	 */
	protected CropCard(String name, String discoveredBy, int tier, int[] stats, String[] attributes, int maxSize) {
		if (stats.length != 5) {
			throw new IllegalArgumentException("five stats expected, got " + stats.length);
		}
		this.name = name;
		this.discoveredBy = discoveredBy;
		this.tier = tier;
		this.stats = stats.clone();
		this.attributes = attributes.clone();
		this.maxSize = maxSize;
	}

	public final String name() {
		return name;
	}

	public final String discoveredBy() {
		return discoveredBy;
	}

	public final int tier() {
		return tier;
	}

	/** Stat {@code i}: {@link #CHEMISTRY}, {@link #FOOD}, {@link #DEFENCE}, {@link #COLOUR}, {@link #WEED}. */
	public final int stat(int i) {
		return i >= 0 && i < stats.length ? stats[i] : 0;
	}

	public final String[] attributes() {
		return attributes.clone();
	}

	public final int maxSize() {
		return maxSize;
	}

	/** Id in {@link CropSpecies}, -1 when not registered. */
	public final int id() {
		return CropSpecies.idOf(this);
	}

	/** Growth points needed to go from the current size to the next. */
	public int growthDuration(CropState crop) {
		return tier * 200;
	}

	public abstract boolean canGrow(CropState crop, CropSite site);

	/** How the plant weighs the three readings of its surroundings. */
	public int weightInfluences(CropState crop, float humidity, float nutrients, float air) {
		return (int) (humidity + nutrients + air);
	}

	public boolean canCross(CropState crop) {
		return crop.size >= 3;
	}

	public abstract boolean canBeHarvested(CropState crop);

	/** Base chance of the harvest: 0.95 per tier. */
	public float dropGainChance() {
		float base = 1.0F;
		for (int i = 0; i < tier; i++) {
			base = (float) (base * 0.95);
		}
		return base;
	}

	/** One harvested item, or {@code null} for nothing. */
	public abstract Drop gain(CropState crop, CropSite site, RandomGenerator random);

	public int sizeAfterHarvest(CropState crop, RandomGenerator random) {
		return 1;
	}

	/** Base chance of seeds when picked: none at size 1, 0.5 (half at size 2), 0.8 per tier. */
	public float dropSeedChance(CropState crop) {
		if (crop.size == 1) {
			return 0.0F;
		}
		float base = 0.5F;
		if (crop.size == 2) {
			base /= 2.0F;
		}
		for (int i = 0; i < tier; i++) {
			base = (float) (base * 0.8);
		}
		return base;
	}

	/** The seeds of one picked drop: a seed bag with the plant's stats. */
	public Drop seeds(CropState crop, RandomGenerator random) {
		return seedBag(crop);
	}

	protected static Drop seedBag(CropState crop) {
		return new Drop(SEED_BAG, 1, new Seed(crop.species, crop.growth, crop.gain, crop.resistance, crop.scanLevel));
	}

	public boolean emitsRedstone(CropState crop) {
		return false;
	}

	public int lightEmitted(CropState crop) {
		return 0;
	}

	/** Something walks through the plant; true = it may trample it. */
	public boolean collide(CropState crop, CropSite.Walker walker, RandomGenerator random) {
		return walker.living() && (walker.falling() || walker.sprinting());
	}

	/** A right click on the plant with nothing the stick takes: harvests it. */
	public boolean rightClick(CropState crop, CropSite site, CropSite.Walker player, RandomGenerator random,
			List<Drop> out) {
		return CropRule.harvest(crop, site, random, out);
	}

	/** A left click on the plant: picks it by hand. */
	public boolean leftClick(CropState crop, CropSite site, CropSite.Walker player, RandomGenerator random,
			List<Drop> out) {
		return CropRule.pick(crop, site, true, random, out);
	}

	/** Called on every crop tick before growth. */
	public void tick(CropState crop, CropSite site, RandomGenerator random) {
	}

	/** Whether the plant spreads as a weed. */
	public boolean isWeed(CropState crop) {
		return crop.size >= 2 && (crop.species == 0 || crop.growth >= 24);
	}

	@Override
	public String toString() {
		return name + Arrays.toString(stats);
	}
}
