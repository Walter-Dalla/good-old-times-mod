package com.goodoldtimes.ic2.crop;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * The registered species, ids in registration order: the 20 of IndustrialCraft 2 1.95b come first
 * (0 to 19), then the plants of today's game ({@link ModernCropSpecies}, 20 to 27); later species are
 * added with {@link #register(CropCard)}. The table is in
 * docs/modpack/industrialcraft-2-plantacoes.md.
 */
public final class CropSpecies {
	private static final List<CropCard> CARDS = new ArrayList<>();

	public static final CropCard WEED = register(new CropCard("Weed", "Alblaka", 0, new int[] {0, 0, 1, 0, 5},
			new String[] {"Weed", "Bad"}, 3) {
		@Override
		public boolean canGrow(CropState crop, CropSite site) {
			return crop.size < 3;
		}

		@Override
		public int growthDuration(CropState crop) {
			return 300;
		}

		@Override
		public boolean canBeHarvested(CropState crop) {
			return false;
		}

		@Override
		public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
			return null;
		}

		@Override
		public boolean collide(CropState crop, CropSite.Walker walker, RandomGenerator random) {
			return false;
		}

		@Override
		public boolean leftClick(CropState crop, CropSite site, CropSite.Walker player, RandomGenerator random,
				List<CropCard.Drop> out) {
			crop.reset();
			return true;
		}
	});

	public static final CropCard WHEAT = register(new CropCard("Wheat", "Notch", 1, new int[] {0, 4, 0, 0, 2},
			new String[] {"Yellow", "Food", "Wheat"}, 7) {
		@Override
		public boolean canGrow(CropState crop, CropSite site) {
			return crop.size < 7 && site.lightLevel() >= 9;
		}

		@Override
		public boolean canBeHarvested(CropState crop) {
			return crop.size == 7;
		}

		@Override
		public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
			return CropCard.Drop.of("minecraft:wheat");
		}

		@Override
		public CropCard.Drop seeds(CropState crop, RandomGenerator random) {
			return baseStats(crop) ? CropCard.Drop.of("minecraft:wheat_seeds") : seedBag(crop);
		}

		@Override
		public int sizeAfterHarvest(CropState crop, RandomGenerator random) {
			return 2;
		}
	});

	public static final CropCard PUMPKIN = register(new CropCard("Pumpkin", "Notch", 1, new int[] {0, 1, 0, 3, 1},
			new String[] {"Orange", "Decoration", "Stem"}, 4) {
		@Override
		public boolean canGrow(CropState crop, CropSite site) {
			return crop.size <= 3;
		}

		@Override
		public int weightInfluences(CropState crop, float humidity, float nutrients, float air) {
			return (int) (humidity * 1.1 + nutrients * 0.9 + air);
		}

		@Override
		public boolean canBeHarvested(CropState crop) {
			return crop.size == 4;
		}

		@Override
		public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
			return CropCard.Drop.of("minecraft:pumpkin");
		}

		@Override
		public CropCard.Drop seeds(CropState crop, RandomGenerator random) {
			return baseStats(crop) ? CropCard.Drop.of("minecraft:pumpkin_seeds", random.nextInt(3) + 1) : seedBag(crop);
		}

		@Override
		public int growthDuration(CropState crop) {
			return crop.size == 3 ? 600 : 200;
		}

		@Override
		public int sizeAfterHarvest(CropState crop, RandomGenerator random) {
			return 3;
		}
	});

	public static final CropCard MELON = register(new CropCard("Melon", "Chao", 2, new int[] {0, 4, 0, 2, 0},
			new String[] {"Green", "Food", "Stem"}, 4) {
		@Override
		public boolean canGrow(CropState crop, CropSite site) {
			return crop.size <= 3;
		}

		@Override
		public int weightInfluences(CropState crop, float humidity, float nutrients, float air) {
			return (int) (humidity * 1.1 + nutrients * 0.9 + air);
		}

		@Override
		public boolean canBeHarvested(CropState crop) {
			return crop.size == 4;
		}

		@Override
		public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
			return random.nextInt(3) == 0
					? CropCard.Drop.of("minecraft:melon")
					: CropCard.Drop.of("minecraft:melon_slice", random.nextInt(4) + 2);
		}

		@Override
		public CropCard.Drop seeds(CropState crop, RandomGenerator random) {
			return baseStats(crop) ? CropCard.Drop.of("minecraft:melon_seeds", random.nextInt(2) + 1) : seedBag(crop);
		}

		@Override
		public int growthDuration(CropState crop) {
			return crop.size == 3 ? 700 : 250;
		}

		@Override
		public int sizeAfterHarvest(CropState crop, RandomGenerator random) {
			return 3;
		}
	});

	public static final CropCard DANDELION = register(flower("Dandelion", "Notch",
			new String[] {"Yellow", "Flower"}, "minecraft:yellow_dye"));
	public static final CropCard ROSE = register(flower("Rose", "Notch",
			new String[] {"Red", "Flower", "Rose"}, "minecraft:red_dye"));
	public static final CropCard BLACKTHORN = register(flower("Blackthorn", "Alblaka",
			new String[] {"Black", "Flower", "Rose"}, "minecraft:ink_sac"));
	public static final CropCard TULIP = register(flower("Tulip", "Alblaka",
			new String[] {"Purple", "Flower", "Tulip"}, "minecraft:purple_dye"));
	public static final CropCard CYAZINT = register(flower("Cyazint", "Alblaka",
			new String[] {"Blue", "Flower"}, "minecraft:cyan_dye"));

	/**
	 * Grows to size 4 in strong light. The size-5 stage (grin powder, poison, weed) exists but growth
	 * never reaches it: from size 4 the plant does not grow, as in 1.95b.
	 */
	public static final CropCard VENOMILIA = register(new CropCard("Venomilia", "raGan", 3, new int[] {3, 1, 3, 3, 3},
			new String[] {"Purple", "Flower", "Tulip", "Poison"}, 5) {
		@Override
		public boolean canGrow(CropState crop, CropSite site) {
			return crop.size < 4 && site.lightLevel() >= 12 || crop.size == 5;
		}

		@Override
		public boolean canBeHarvested(CropState crop) {
			return crop.size >= 4;
		}

		@Override
		public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
			if (crop.size == 5) {
				return CropCard.Drop.of("good-old-times:grin_powder");
			}
			return crop.size >= 4 ? CropCard.Drop.of("minecraft:purple_dye") : null;
		}

		@Override
		public int sizeAfterHarvest(CropState crop, RandomGenerator random) {
			return 3;
		}

		@Override
		public int growthDuration(CropState crop) {
			return crop.size >= 3 ? 600 : 400;
		}

		@Override
		public boolean collide(CropState crop, CropSite.Walker walker, RandomGenerator random) {
			if (crop.size == 5 && walker.living()) {
				if (walker.player() && walker.sneaking() && random.nextInt(50) != 0) {
					return super.collide(crop, walker, random);
				}
				walker.poison((random.nextInt(10) + 5) * 20);
				crop.size = 4;
				crop.dirty = true;
			}
			return super.collide(crop, walker, random);
		}

		@Override
		public boolean rightClick(CropState crop, CropSite site, CropSite.Walker player, RandomGenerator random,
				List<CropCard.Drop> out) {
			if (!player.sneaking()) {
				collide(crop, player, random);
			}
			return CropRule.harvest(crop, site, random, out);
		}

		@Override
		public boolean leftClick(CropState crop, CropSite site, CropSite.Walker player, RandomGenerator random,
				List<CropCard.Drop> out) {
			if (!player.sneaking()) {
				collide(crop, player, random);
			}
			return CropRule.pick(crop, site, true, random, out);
		}

		@Override
		public boolean isWeed(CropState crop) {
			return crop.size == 5 && crop.growth >= 8;
		}
	});

	public static final CropCard REED = register(new CropCard("Reed", "Notch", 2, new int[] {0, 0, 1, 0, 2},
			new String[] {"Reed"}, 3) {
		@Override
		public boolean canGrow(CropState crop, CropSite site) {
			return crop.size < 3;
		}

		@Override
		public int weightInfluences(CropState crop, float humidity, float nutrients, float air) {
			return (int) (humidity * 1.2 + nutrients + air * 0.8);
		}

		@Override
		public boolean canBeHarvested(CropState crop) {
			return crop.size > 1;
		}

		@Override
		public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
			return CropCard.Drop.of("minecraft:sugar_cane", crop.size - 1);
		}

		@Override
		public boolean collide(CropState crop, CropSite.Walker walker, RandomGenerator random) {
			return false;
		}

		@Override
		public int growthDuration(CropState crop) {
			return 200;
		}
	});

	public static final CropCard STICKREED = register(new CropCard("Stickreed", "raa1337", 4, new int[] {2, 0, 1, 0, 1},
			new String[] {"Reed", "Resin"}, 4) {
		@Override
		public boolean canGrow(CropState crop, CropSite site) {
			return crop.size < 4;
		}

		@Override
		public int weightInfluences(CropState crop, float humidity, float nutrients, float air) {
			return (int) (humidity * 1.2 + nutrients + air * 0.8);
		}

		@Override
		public boolean canBeHarvested(CropState crop) {
			return crop.size > 1;
		}

		@Override
		public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
			return crop.size <= 3
					? CropCard.Drop.of("minecraft:sugar_cane", crop.size - 1)
					: CropCard.Drop.of("good-old-times:sticky_resin");
		}

		@Override
		public int sizeAfterHarvest(CropState crop, RandomGenerator random) {
			return crop.size == 4 ? 3 - random.nextInt(3) : 1;
		}

		@Override
		public boolean collide(CropState crop, CropSite.Walker walker, RandomGenerator random) {
			return false;
		}

		@Override
		public int growthDuration(CropState crop) {
			return crop.size == 4 ? 400 : 100;
		}
	});

	public static final CropCard COCOA = register(new CropCard("Cocoa", "Notch", 3, new int[] {1, 3, 0, 4, 0},
			new String[] {"Brown", "Food", "Stem"}, 4) {
		@Override
		public boolean canGrow(CropState crop, CropSite site) {
			return crop.size <= 3 && CropRule.nutrients(crop, site) >= 3;
		}

		@Override
		public int weightInfluences(CropState crop, float humidity, float nutrients, float air) {
			return (int) (humidity * 0.8 + nutrients * 1.3 + air * 0.9);
		}

		@Override
		public boolean canBeHarvested(CropState crop) {
			return crop.size == 4;
		}

		@Override
		public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
			return CropCard.Drop.of("minecraft:cocoa_beans");
		}

		@Override
		public int growthDuration(CropState crop) {
			return crop.size == 3 ? 900 : 400;
		}

		@Override
		public int sizeAfterHarvest(CropState crop, RandomGenerator random) {
			return 3;
		}
	});

	public static final CropCard FERRU = register(new CropCard("Ferru", "Alblaka", 6, new int[] {2, 0, 0, 1, 0},
			new String[] {"Gray", "Leaves", "Metal"}, 4) {
		@Override
		public boolean canGrow(CropState crop, CropSite site) {
			return crop.size < 3 || crop.size == 3 && CropRule.isBlockBelow(site, "minecraft:iron_ore");
		}

		@Override
		public boolean canBeHarvested(CropState crop) {
			return crop.size == 4;
		}

		@Override
		public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
			return CropCard.Drop.of("good-old-times:small_iron_dust");
		}

		@Override
		public float dropGainChance() {
			return super.dropGainChance() / 2.0F;
		}

		@Override
		public int growthDuration(CropState crop) {
			return crop.size == 3 ? 2000 : 800;
		}

		@Override
		public int sizeAfterHarvest(CropState crop, RandomGenerator random) {
			return 2;
		}
	});

	public static final CropCard AURELIA = register(new CropCard("Aurelia", "Alblaka", 8, new int[] {2, 0, 0, 2, 0},
			new String[] {"Gold", "Leaves", "Metal"}, 4) {
		@Override
		public boolean canGrow(CropState crop, CropSite site) {
			return crop.size < 3 || crop.size == 3 && CropRule.isBlockBelow(site, "minecraft:gold_ore");
		}

		@Override
		public boolean canBeHarvested(CropState crop) {
			return crop.size == 4;
		}

		@Override
		public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
			return CropCard.Drop.of("minecraft:gold_nugget");
		}

		@Override
		public int growthDuration(CropState crop) {
			return crop.size == 3 ? 2200 : 1000;
		}

		@Override
		public int sizeAfterHarvest(CropState crop, RandomGenerator random) {
			return 2;
		}
	});

	public static final CropCard REDWHEAT = register(new CropCard("Redwheat", "raa1337", 6, new int[] {3, 0, 0, 2, 0},
			new String[] {"Red", "Redstone", "Wheat"}, 7) {
		@Override
		public boolean canGrow(CropState crop, CropSite site) {
			int light = site.lightLevel();
			return crop.size < 7 && light <= 10 && light >= 5;
		}

		@Override
		public boolean canBeHarvested(CropState crop) {
			return crop.size == 7;
		}

		@Override
		public float dropGainChance() {
			return 0.5F;
		}

		@Override
		public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
			return !site.powered() && !random.nextBoolean()
					? CropCard.Drop.of("minecraft:wheat")
					: CropCard.Drop.of("minecraft:redstone");
		}

		@Override
		public boolean emitsRedstone(CropState crop) {
			return crop.size == 7;
		}

		@Override
		public int lightEmitted(CropState crop) {
			return crop.size == 7 ? 7 : 0;
		}

		@Override
		public int growthDuration(CropState crop) {
			return 600;
		}

		@Override
		public int sizeAfterHarvest(CropState crop, RandomGenerator random) {
			return 2;
		}
	});

	public static final CropCard NETHER_WART = register(new Wart("Nether Wart", "Notch", new int[] {4, 2, 0, 2, 1},
			new String[] {"Red", "Nether", "Ingredient", "Soulsand"}, 2.0F, "minecraft:nether_wart",
			"minecraft:soul_sand", "minecraft:snow_block", 17));

	public static final CropCard TERRA_WART = register(new Wart("Terra Wart", "Alblaka", new int[] {2, 4, 0, 3, 0},
			new String[] {"Blue", "Aether", "Consumable", "Snow"}, 0.8F, "good-old-times:terra_wart",
			"minecraft:snow_block", "minecraft:soul_sand", 16));

	public static final CropCard COFFEE = register(new CropCard("Coffee", "Snoochy", 7, new int[] {1, 4, 1, 2, 0},
			new String[] {"Leaves", "Ingrident", "Beans"}, 5) {
		@Override
		public boolean canGrow(CropState crop, CropSite site) {
			return crop.size < 5 && site.lightLevel() >= 9;
		}

		@Override
		public int weightInfluences(CropState crop, float humidity, float nutrients, float air) {
			return (int) (0.4 * humidity + 1.4 * nutrients + 1.2 * air);
		}

		@Override
		public int growthDuration(CropState crop) {
			if (crop.size == 3) {
				return (int) (super.growthDuration(crop) * 0.5);
			}
			return crop.size == 4 ? (int) (super.growthDuration(crop) * 1.5) : super.growthDuration(crop);
		}

		@Override
		public boolean canBeHarvested(CropState crop) {
			return crop.size >= 4;
		}

		@Override
		public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
			return crop.size == 4 ? null : CropCard.Drop.of("good-old-times:coffee_beans");
		}

		@Override
		public int sizeAfterHarvest(CropState crop, RandomGenerator random) {
			return 3;
		}
	});

	public static final CropCard HOPS = register(new CropCard("Hops", "Alblaka", 5, new int[] {2, 2, 0, 1, 1},
			new String[] {"Green", "Ingredient", "Wheat"}, 7) {
		@Override
		public int growthDuration(CropState crop) {
			return 600;
		}

		@Override
		public boolean canGrow(CropState crop, CropSite site) {
			return crop.size < 7 && site.lightLevel() >= 9;
		}

		@Override
		public boolean canBeHarvested(CropState crop) {
			return crop.size == 7;
		}

		@Override
		public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
			return CropCard.Drop.of("good-old-times:hops");
		}

		@Override
		public int sizeAfterHarvest(CropState crop, RandomGenerator random) {
			return 3;
		}
	});

	static {
		// The plants of today's game, ids 20 to 27: here, so that they are in the list before the
		// crop block sizes its species property from it.
		ModernCropSpecies.register();
	}

	private CropSpecies() {
	}

	/**
	 * Adds a species with the next free id ({@link CropCard#id()} answers it).
	 *
	 * @return the card itself
	 */
	public static synchronized <T extends CropCard> T register(T card) {
		if (CARDS.contains(card)) {
			throw new IllegalArgumentException("species already registered: " + card.name());
		}
		CARDS.add(card);
		return card;
	}

	/** The species of that id; an unknown id answers the weed. */
	public static synchronized CropCard byId(int id) {
		return id >= 0 && id < CARDS.size() ? CARDS.get(id) : CARDS.get(0);
	}

	public static synchronized boolean exists(int id) {
		return id >= 0 && id < CARDS.size();
	}

	/** Every species, in id order. */
	public static synchronized List<CropCard> all() {
		return List.copyOf(CARDS);
	}

	static synchronized int idOf(CropCard card) {
		return CARDS.indexOf(card);
	}

	/** Growth, gain and resistance all 1 or less: the stats of a plain base seed. */
	private static boolean baseStats(CropState crop) {
		return crop.gain <= 1 && crop.growth <= 1 && crop.resistance <= 1;
	}

	private static CropCard flower(String name, String discoveredBy, String[] attributes, String dye) {
		return new CropCard(name, discoveredBy, 2, new int[] {1, 1, 0, 5, 1}, attributes, 4) {
			@Override
			public boolean canGrow(CropState crop, CropSite site) {
				return crop.size <= 3 && site.lightLevel() >= 12;
			}

			@Override
			public boolean canBeHarvested(CropState crop) {
				return crop.size == 4;
			}

			@Override
			public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
				return CropCard.Drop.of(dye);
			}

			@Override
			public int sizeAfterHarvest(CropState crop, RandomGenerator random) {
				return 3;
			}

			@Override
			public int growthDuration(CropState crop) {
				return crop.size == 3 ? 600 : 400;
			}
		};
	}

	/**
	 * Nether wart and terra wart: on their own block below they grow half as fast again; on the other's
	 * block, one crop tick in 300 turns them into the other.
	 */
	private static final class Wart extends CropCard {
		private final float gainChance;
		private final String product;
		private final String home;
		private final String other;
		private final int otherId;

		Wart(String name, String discoveredBy, int[] stats, String[] attributes, float gainChance, String product,
				String home, String other, int otherId) {
			super(name, discoveredBy, 5, stats, attributes, 3);
			this.gainChance = gainChance;
			this.product = product;
			this.home = home;
			this.other = other;
			this.otherId = otherId;
		}

		@Override
		public boolean canGrow(CropState crop, CropSite site) {
			return crop.size < 3;
		}

		@Override
		public boolean canBeHarvested(CropState crop) {
			return crop.size == 3;
		}

		@Override
		public float dropGainChance() {
			return gainChance;
		}

		@Override
		public CropCard.Drop gain(CropState crop, CropSite site, RandomGenerator random) {
			return CropCard.Drop.of(product);
		}

		@Override
		public void tick(CropState crop, CropSite site, RandomGenerator random) {
			if (CropRule.isBlockBelow(site, home)) {
				if (canGrow(crop, site)) {
					crop.growthPoints = (int) (crop.growthPoints + CropRule.growthRate(crop, site, random) * 0.5);
				}
			} else if (CropRule.isBlockBelow(site, other) && random.nextInt(300) == 0) {
				crop.species = otherId;
			}
		}
	}
}
