package com.goodoldtimes.ic2.crop;

import com.goodoldtimes.ic2.crop.CropSite.Biome;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

/** The common rule of a crop stick: its surroundings, growth, harvest, care and weeds. */
public final class CropRule {
	/** Game ticks between two crop ticks. */
	public static final int TICK_RATE = 256;

	private CropRule() {
	}

	/**
	 * One crop tick. {@code ticker} is the stick's own counter of game ticks (a multiple of
	 * {@link #TICK_RATE}); it picks which reading of the surroundings is refreshed: humidity, nothing,
	 * air quality, nutrients, in turn.
	 */
	public static void tick(CropState crop, CropSite site, int ticker, RandomGenerator random) {
		int cycle = TICK_RATE * 4;
		if (ticker % cycle == 0) {
			crop.humidity = readHumidity(crop, site);
		}
		if ((ticker + TICK_RATE) % cycle == 0) {
			crop.nutrients = readNutrients(crop, site);
		}
		if ((ticker + TICK_RATE * 2) % cycle == 0) {
			crop.airQuality = readAirQuality(site);
		}
		if (crop.species < 0 && (!crop.upgraded || !CrossingRule.attempt(crop, site, random))) {
			if (random.nextInt(100) != 0 || spendWeedEx(crop)) {
				if (crop.weedExStorage > 0 && random.nextInt(10) == 0) {
					crop.weedExStorage--;
				}
				return;
			}
			crop.reset();
			crop.species = CropSpecies.WEED.id();
			crop.size = 1;
		}
		crop.card().tick(crop, site, random);
		if (crop.card().canGrow(crop, site)) {
			crop.growthPoints += growthRate(crop, site, random);
			if (crop.species > CropState.EMPTY && crop.growthPoints >= crop.card().growthDuration(crop)) {
				crop.growthPoints = 0;
				crop.size++;
				crop.dirty = true;
			}
		}
		if (crop.nutrientStorage > 0) {
			crop.nutrientStorage--;
		}
		if (crop.waterStorage > 0) {
			crop.waterStorage--;
		}
		if (crop.card().isWeed(crop) && random.nextInt(50) - crop.growth <= 2) {
			spreadWeed(crop, site, random);
		}
	}

	/**
	 * Weed-ex check: with any stored, spends 5 (the storage may go below 0) and keeps weeds away.
	 *
	 * @return whether weed-ex was stored
	 */
	public static boolean spendWeedEx(CropState crop) {
		if (crop.weedExStorage > 0) {
			crop.weedExStorage -= 5;
			return true;
		}
		return false;
	}

	/**
	 * A weed tries to spread. The side is a draw of 0 to 3 whose cases fall into each other, as in
	 * 1.95b: 1 is west, 3 is north, and 0 and 2 land on the weed itself, where nothing happens. A crop
	 * stick there that is empty, or holds a plant that is not a weed, loses against the draw of 0 to 31
	 * below its resistance and has no weed-ex, becomes a weed of size 1 with the larger of the two growth
	 * stats, +1 half the time while below 31. An air block there over dirt, grass or farmland grows tall
	 * grass on grass.
	 */
	public static void spreadWeed(CropState crop, CropSite site, RandomGenerator random) {
		CropSite.Side side = switch (random.nextInt(4)) {
			case 1 -> CropSite.Side.WEST;
			case 3 -> CropSite.Side.NORTH;
			default -> null;
		};
		if (side == null) {
			return;
		}
		CropState target = site.neighbour(side);
		if (target != null) {
			if (target.species == CropState.EMPTY || !target.card().isWeed(target)
					&& random.nextInt(32) >= target.resistance && !spendWeedEx(target)) {
				int growth = Math.max(crop.growth, target.growth);
				if (growth < 31 && random.nextBoolean()) {
					growth++;
				}
				target.reset();
				target.species = CropSpecies.WEED.id();
				target.size = 1;
				target.growth = growth;
			}
		} else if (CropSite.AIR.equals(site.blockAt(side))) {
			String under = site.blockUnder(side);
			if ("minecraft:dirt".equals(under) || "minecraft:grass_block".equals(under)
					|| "minecraft:farmland".equals(under)) {
				site.overgrow(side);
			}
		}
	}

	/**
	 * Growth points of one crop tick: {@code 3 + random(7) + growth stat}, scaled by how the
	 * surroundings ({@code have}) meet the plant's needs ({@code need}). Far below its needs the plant
	 * may die (the stick is reset and the tick gives 0).
	 */
	public static int growthRate(CropState crop, CropSite site, RandomGenerator random) {
		CropCard card = crop.card();
		int base = 3 + random.nextInt(7) + crop.growth;
		int need = Math.max(0, (card.tier() - 1) * 4 + crop.growth + crop.gain + crop.resistance);
		int have = card.weightInfluences(crop, humidity(crop, site), nutrients(crop, site), airQuality(crop, site)) * 5;
		if (have >= need) {
			return base * (100 + (have - need)) / 100;
		}
		int neg = (need - have) * 4;
		if (neg > 100 && random.nextInt(32) > crop.resistance) {
			crop.reset();
			return 0;
		}
		return Math.max(0, base * (100 - neg) / 100);
	}

	/** Answer of {@link #applyHydration} when the stick takes no water. */
	public static final int REFUSED = -1;

	/**
	 * Harvests a ripe plant (right click): the drops go to {@code out} and the plant returns to its
	 * size after harvest.
	 *
	 * @return whether the plant could be harvested (even with nothing dropped)
	 */
	public static boolean harvest(CropState crop, CropSite site, RandomGenerator random, List<CropCard.Drop> out) {
		if (crop.species < 0 || !crop.card().canBeHarvested(crop)) {
			return false;
		}
		CropCard card = crop.card();
		float chance = card.dropGainChance();
		for (int i = 0; i < crop.gain; i++) {
			chance *= 1.03F;
		}
		chance -= random.nextFloat();
		int drops = 0;
		while (chance > 0.0F) {
			drops++;
			chance -= random.nextFloat();
		}
		for (int i = 0; i < drops; i++) {
			CropCard.Drop drop = card.gain(crop, site, random);
			if (drop != null) {
				if (random.nextInt(100) <= crop.gain) {
					drop = drop.plusOne();
				}
				out.add(drop);
			}
		}
		crop.size = card.sizeAfterHarvest(crop, random);
		crop.dirty = true;
		return true;
	}

	/**
	 * Picks the plant (left click): harvests it if ripe, then maybe gives seeds, then empties the stick.
	 *
	 * @param byHand false when a machine picks; it lowers the second seed chance
	 * @return false only for a stick with no plant
	 */
	public static boolean pick(CropState crop, CropSite site, boolean byHand, RandomGenerator random,
			List<CropCard.Drop> out) {
		if (crop.species < 0) {
			return false;
		}
		boolean harvested = harvest(crop, site, random, out);
		CropCard card = crop.card();
		float first = card.dropSeedChance(crop);
		for (int i = 0; i < crop.resistance; i++) {
			first *= 1.1F;
		}
		int seeds = 0;
		if (harvested) {
			if (random.nextFloat() <= (first + 1.0F) * 0.8F) {
				seeds++;
			}
			float chance = card.dropSeedChance(crop) + crop.growth / 100.0F;
			if (!byHand) {
				chance *= 0.8F;
			}
			for (int i = 23; i < crop.gain; i++) {
				chance *= 0.95F;
			}
			if (random.nextFloat() <= chance) {
				seeds++;
			}
		} else if (random.nextFloat() <= first * 1.5F) {
			seeds++;
		}
		for (int i = 0; i < seeds; i++) {
			out.add(card.seeds(crop, random));
		}
		crop.reset();
		return true;
	}

	/**
	 * Something walks through the stick. When the species lets it trample, 1 time in 100 and against
	 * the resistance the plant is lost.
	 *
	 * @return whether the plant was trampled: the stick is empty and the farmland below must turn to dirt
	 */
	public static boolean walkThrough(CropState crop, CropSite.Walker walker, RandomGenerator random) {
		if (crop.species < 0 || !crop.card().collide(crop, walker, random)) {
			return false;
		}
		if (random.nextInt(100) == 0 && random.nextInt(40) > crop.resistance) {
			crop.reset();
			return true;
		}
		return false;
	}

	/** Fertilizer (or bone meal): +100 by hand, +90 by machine, only below 100 stored. */
	public static boolean applyFertilizer(CropState crop, boolean byHand) {
		if (crop.nutrientStorage >= 100) {
			return false;
		}
		crop.nutrientStorage += byHand ? 100 : 90;
		return true;
	}

	/**
	 * Hydration cell: fills the water to 200 by hand or 180 by machine (a machine only below 180),
	 * no more than the cell has left.
	 *
	 * @param cellLeft water the cell still holds
	 * @return the water applied (the cell wears by it), or {@link #REFUSED}
	 */
	public static int applyHydration(CropState crop, boolean byHand, int cellLeft) {
		if (!(byHand || crop.waterStorage < 180) || crop.waterStorage >= 200) {
			return REFUSED;
		}
		int apply = Math.min(byHand ? 200 - crop.waterStorage : 180 - crop.waterStorage, cellLeft);
		crop.waterStorage += apply;
		return apply;
	}

	/**
	 * Weed-ex: +50 stored, below 100 by hand or below 150 by machine. With a plant (not the weed) and 75
	 * or more stored, 1 time in 5 by hand or 1 in 3 by machine it hurts the plant: a draw of 0 to 4
	 * lowers growth, gain and resistance (0), gain and resistance (1) or only resistance (2 to 4),
	 * each never below 0.
	 */
	public static boolean applyWeedEx(CropState crop, boolean byHand, RandomGenerator random) {
		if (!(crop.weedExStorage < 100 || !byHand) || crop.weedExStorage >= 150) {
			return false;
		}
		crop.weedExStorage += 50;
		boolean trigger = random.nextInt(3) == 0;
		if (byHand) {
			trigger = random.nextInt(5) == 0;
		}
		if (crop.species > 0 && crop.weedExStorage >= 75 && trigger) {
			int roll = random.nextInt(5);
			if (roll == 0 && crop.growth > 0) {
				crop.growth--;
			}
			if (roll <= 1 && crop.gain > 0) {
				crop.gain--;
			}
			if (crop.resistance > 0) {
				crop.resistance--;
			}
		}
		return true;
	}

	/** Water bucket or water cell: the water storage goes up to 10. */
	public static boolean applyWater(CropState crop) {
		if (crop.waterStorage < 10) {
			crop.waterStorage = 10;
			return true;
		}
		return false;
	}

	/** Wheat seeds as food: +25 nutrients while 50 or less are stored. */
	public static boolean feedSeeds(CropState crop) {
		if (crop.nutrientStorage <= 50) {
			crop.nutrientStorage += 25;
			return true;
		}
		return false;
	}

	/** Humidity, read again only when the cached value is unknown. */
	public static int humidity(CropState crop, CropSite site) {
		if (crop.humidity == CropState.UNKNOWN) {
			crop.humidity = readHumidity(crop, site);
		}
		return crop.humidity;
	}

	public static int nutrients(CropState crop, CropSite site) {
		if (crop.nutrients == CropState.UNKNOWN) {
			crop.nutrients = readNutrients(crop, site);
		}
		return crop.nutrients;
	}

	public static int airQuality(CropState crop, CropSite site) {
		if (crop.airQuality == CropState.UNKNOWN) {
			crop.airQuality = readAirQuality(site);
		}
		return crop.airQuality;
	}

	/** River or swamp +2, forest or jungle +1, desert -1, wet farmland +2, water stored. */
	public static int readHumidity(CropState crop, CropSite site) {
		Set<Biome> biome = site.biome();
		int value = 0;
		if (biome.contains(Biome.RIVER) || biome.contains(Biome.SWAMP)) {
			value += 2;
		}
		if (biome.contains(Biome.FOREST) || biome.contains(Biome.JUNGLE)) {
			value++;
		}
		if (biome.contains(Biome.DESERT)) {
			value--;
		}
		if (site.farmlandMoisture() >= 7) {
			value += 2;
		}
		if (crop.waterStorage >= 5) {
			value += 2;
		}
		value += (crop.waterStorage + 24) / 25;
		return value;
	}

	/** Swamp, mushroom or jungle +2, forest +1, dirt 2 to 4 blocks under, nutrients stored. */
	public static int readNutrients(CropState crop, CropSite site) {
		Set<Biome> biome = site.biome();
		int value = 0;
		if (biome.contains(Biome.SWAMP) || biome.contains(Biome.MUSHROOM) || biome.contains(Biome.JUNGLE)) {
			value += 2;
		}
		if (biome.contains(Biome.FOREST)) {
			value++;
		}
		for (int depth = 2; depth < 5 && "minecraft:dirt".equals(site.blockBelow(depth)); depth++) {
			value++;
		}
		value += (crop.nutrientStorage + 19) / 20;
		return value;
	}

	/**
	 * Height above 64 (one point per 15 blocks, at most 4), open space and sky. The open-space count
	 * starts at 9 and looks at four spots only (the stick, west, north and north-west), so it ends
	 * between 5 and 8.
	 */
	public static int readAirQuality(CropSite site) {
		int value = Math.clamp((site.y() - 64) / 15, 0, 4);
		int fresh = 9;
		for (int dx = -1; dx < 1 && fresh > 0; dx++) {
			for (int dz = -1; dz < 1 && fresh > 0; dz++) {
				if (site.closedAt(dx, dz)) {
					fresh--;
				}
			}
		}
		value += fresh / 2;
		if (site.skyAbove()) {
			value += 2;
		}
		return value;
	}

	/** Whether {@code block} is 1 to 3 blocks under the stick, with no air before it. */
	public static boolean isBlockBelow(CropSite site, String block) {
		for (int depth = 1; depth < 4; depth++) {
			String id = site.blockBelow(depth);
			if (CropSite.AIR.equals(id)) {
				return false;
			}
			if (block.equals(id)) {
				return true;
			}
		}
		return false;
	}
}
