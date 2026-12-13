package com.goodoldtimes.ic2.crop;

import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Plants of today's game that 1.95b did not know, as crop-stick species: ids 20 to 27, after the 20
 * originals. Their numbers are an invention in the style of the original species; the table and the
 * reasons are in docs/modpack/industrialcraft-2-plantacoes.md, section "Espécies modernas". The cards
 * are registered by the static setup of {@link CropSpecies}, so they are there before anything reads
 * the species list.
 */
public final class ModernCropSpecies {
	/** Light the plants need to grow, as wheat. */
	private static final int DAYLIGHT = 9;
	/** No light needed. */
	private static final int ANY_LIGHT = 0;

	public static final CropCard CARROT = new Simple("Carrot", 2, new int[] {0, 4, 0, 0, 2},
			new String[] {"Orange", "Food", "Carrot"}, 3, DAYLIGHT, "minecraft:carrot", 1);

	/** One harvest in 50 gives a poisonous potato instead. */
	public static final CropCard POTATO = new Simple("Potato", 2, new int[] {0, 4, 0, 0, 2},
			new String[] {"Yellow", "Food", "Potato"}, 4, DAYLIGHT, "minecraft:potato", 1) {
		@Override
		public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
			return random.nextInt(50) == 0 ? CropCard.Drop.of("minecraft:poisonous_potato") : super.gain(crop, site, random);
		}
	};

	public static final CropCard BEETROOT = new Simple("Beetroot", 1, new int[] {0, 4, 0, 1, 2},
			new String[] {"Red", "Food", "Beetroot"}, 4, DAYLIGHT, "minecraft:beetroot", 1);

	/**
	 * Ripe from size 3 (two berries at size 4). From size 2 it pricks a living thing that walks
	 * through it, as the bush does, and nothing tramples it.
	 */
	public static final CropCard SWEET_BERRY = new Simple("Sweet Berry", 3, new int[] {0, 3, 3, 2, 0},
			new String[] {"Red", "Food", "Berry", "Thorn"}, 4, DAYLIGHT, "minecraft:sweet_berries", 2) {
		@Override
		public boolean canBeHarvested(CropState crop) {
			return crop.size >= 3;
		}

		@Override
		public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
			return CropCard.Drop.of("minecraft:sweet_berries", crop.size == 4 ? 2 : 1);
		}

		@Override
		public boolean collide(CropState crop, CropSite.Walker walker, RandomGenerator random) {
			if (pricks(crop) && walker.living()) {
				walker.hurt(PRICK_DAMAGE);
			}
			return false;
		}
	};

	/** Grows in any light and lights up at its full size. */
	public static final CropCard GLOW_BERRY = new Simple("Glow Berry", 4, new int[] {1, 3, 0, 3, 0},
			new String[] {"Yellow", "Food", "Berry", "Light"}, 3, ANY_LIGHT, "minecraft:glow_berries", 2) {
		@Override
		public int lightEmitted(CropState crop) {
			return crop.size == 3 ? GLOW_LIGHT : 0;
		}
	};

	/** The reed pattern: 200 points per size, harvested from size 2 for one bamboo per size above 1. */
	public static final CropCard BAMBOO = new Simple("Bamboo", 2, new int[] {0, 0, 2, 0, 3},
			new String[] {"Green", "Reed", "Stem"}, 3, ANY_LIGHT, "minecraft:bamboo", 1) {
		@Override
		public int growthDuration(CropState crop) {
			return 200;
		}

		@Override
		public boolean canBeHarvested(CropState crop) {
			return crop.size > 1;
		}

		@Override
		public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
			return CropCard.Drop.of("minecraft:bamboo", crop.size - 1);
		}
	};

	public static final CropCard TORCHFLOWER = new Simple("Torchflower", 5, new int[] {0, 0, 0, 5, 1},
			new String[] {"Orange", "Flower", "Light", "Ancient"}, 3, DAYLIGHT, "minecraft:torchflower", 1);

	public static final CropCard PITCHER_PLANT = new Simple("Pitcher Plant", 6, new int[] {1, 0, 1, 4, 0},
			new String[] {"Cyan", "Flower", "Stem", "Ancient"}, 5, DAYLIGHT, "minecraft:pitcher_plant", 2);

	/** The light the ripe glow berry gives off. */
	public static final int GLOW_LIGHT = 14;
	/** The size from which the sweet berry pricks and slows what walks through it. */
	public static final int PRICKS_FROM = 2;
	/** Damage of one prick, as the bush. */
	public static final float PRICK_DAMAGE = 1.0F;

	/** The eight, in id order. */
	private static final List<CropCard> ALL = List.of(CARROT, POTATO, BEETROOT, SWEET_BERRY, GLOW_BERRY, BAMBOO,
			TORCHFLOWER, PITCHER_PLANT);

	private ModernCropSpecies() {
	}

	/** Whether the plant is a sweet berry big enough to prick (and slow) what walks through it. */
	public static boolean pricks(CropState crop) {
		return crop.species == SWEET_BERRY.id() && crop.size >= PRICKS_FROM;
	}

	/** Registers the eight after the originals; called once, by the static setup of {@link CropSpecies}. */
	static void register() {
		for (CropCard card : ALL) {
			CropSpecies.register(card);
		}
	}

	/**
	 * A plant that grows to its largest size where the light is enough, is ripe only there, gives one
	 * item and goes back to a fixed size.
	 */
	private static class Simple extends CropCard {
		private final int light;
		private final String gives;
		private final int sizeAfter;

		Simple(String name, int tier, int[] stats, String[] attributes, int maxSize, int light, String gives,
				int sizeAfter) {
			super(name, "Mojang", tier, stats, attributes, maxSize);
			this.light = light;
			this.gives = gives;
			this.sizeAfter = sizeAfter;
		}

		@Override
		public boolean canGrow(CropState crop, CropSite site) {
			return crop.size < maxSize() && (light == ANY_LIGHT || site.lightLevel() >= light);
		}

		@Override
		public boolean canBeHarvested(CropState crop) {
			return crop.size == maxSize();
		}

		@Override
		public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
			return CropCard.Drop.of(gives);
		}

		@Override
		public int sizeAfterHarvest(CropState crop, RandomGenerator random) {
			return sizeAfter;
		}
	}
}
