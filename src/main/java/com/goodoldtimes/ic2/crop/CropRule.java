package com.goodoldtimes.ic2.crop;

import com.goodoldtimes.ic2.crop.CropSite.Biome;
import java.util.Set;

/** The common rule of a crop stick: its surroundings, growth, harvest, care and weeds. */
public final class CropRule {
	private CropRule() {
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
