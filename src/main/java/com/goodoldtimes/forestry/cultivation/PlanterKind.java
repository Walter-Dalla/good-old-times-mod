package com.goodoldtimes.forestry.cultivation;

import com.goodoldtimes.forestry.cultivation.Blueprint.Cell;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The seven planters, with no game class: what each one lays, digs up and plants, and where. Items and
 * blocks go by their full ids.
 */
public enum PlanterKind {
	ARBORETUM("arboretum", Ids.HUMUS, Ids.HUMUS, Ids.SAND, Ids.SAND,
			Plans.TREE_SITE, Plans.RING_SOIL, Plans.RING_PLANTS, Layout.ALL) {
		@Override
		public String germlingFor(String itemId, Predicate<String> isSapling) {
			// the rubber sapling is a sapling too, so it is asked first
			String rubber = RUBBER_PLANTATION.germlingFor(itemId, isSapling);
			return rubber == null && isSapling.test(itemId) ? Ids.SAPLING_GERMLING : rubber;
		}
	},
	FORESTRY_FARM("forestry_farm", Ids.DIRT, Ids.FARMLAND, Ids.DIRT, Ids.SAND,
			Plans.FIELD_SITE, Plans.WATERED_SOIL, Plans.FIELD_PLANTS, Layout.SOIL_GERMLINGS) {
		@Override
		public String germlingFor(String itemId, Predicate<String> isSapling) {
			return itemId.equals("minecraft:wheat_seeds") ? "minecraft:wheat" : null;
		}
	},
	PUMPKIN_FARM("pumpkin_farm", Ids.DIRT, Ids.FARMLAND, Ids.DIRT, Ids.SAND,
			Plans.PUMPKIN_SITE, Plans.PUMPKIN_SOIL, Plans.PUMPKIN_PLANTS, Layout.ALL) {
		@Override
		public String germlingFor(String itemId, Predicate<String> isSapling) {
			return switch (itemId) {
				case "minecraft:pumpkin_seeds" -> "minecraft:pumpkin_stem";
				case "minecraft:melon_seeds" -> "minecraft:melon_stem";
				default -> null;
			};
		}
	},
	PEAT_BOG("peat_bog", Ids.BOG_EARTH, Ids.BOG_EARTH, Ids.DIRT, Ids.DIRT,
			Plans.FIELD_SITE, Plans.WATERED_SOIL, null, Layout.SOIL_WASTE) {
		@Override
		public String germlingFor(String itemId, Predicate<String> isSapling) {
			return null;
		}
	},
	MUSHROOM_FARM("mushroom_farm", Ids.MYCELIUM, Ids.MYCELIUM, Ids.DIRT, Ids.DIRT,
			Plans.MUSHROOM_SITE, Plans.RING_SOIL, Plans.RING_PLANTS, Layout.ALL) {
		@Override
		public String germlingFor(String itemId, Predicate<String> isSapling) {
			return switch (itemId) {
				case GermlingRule.BROWN_MUSHROOM, GermlingRule.RED_MUSHROOM -> "good-old-times:mushroom_germling";
				default -> null;
			};
		}
	},
	NETHERWART_FARM("netherwart_farm", Ids.SOUL_SAND, Ids.SOUL_SAND, Ids.DIRT, Ids.SAND,
			Plans.FIELD_SITE, Plans.DRY_SOIL, Plans.FIELD_PLANTS, Layout.SOIL_GERMLINGS) {
		@Override
		public String germlingFor(String itemId, Predicate<String> isSapling) {
			return itemId.equals("minecraft:nether_wart") ? "minecraft:nether_wart" : null;
		}
	},
	RUBBER_PLANTATION("rubber_plantation", Ids.HUMUS, Ids.HUMUS, Ids.SAND, Ids.SAND,
			Plans.TREE_SITE, Plans.RING_SOIL, Plans.RING_PLANTS, Layout.ALL) {
		@Override
		public String germlingFor(String itemId, Predicate<String> isSapling) {
			return itemId.equals(GermlingRule.RUBBER_SAPLING) ? "good-old-times:rubber_germling" : null;
		}
	};

	/** The slot groups the screen shows; the machine has all twelve slots anyway. */
	public enum Layout {
		/** Soil, germlings and waste. */
		ALL,
		SOIL_GERMLINGS,
		SOIL_WASTE
	}

	private final String id;
	private final String soilItem;
	private final String ground;
	private final String wasteBlock;
	private final String wasteItem;
	private final Blueprint site;
	private final Blueprint soil;
	private final Blueprint plantation;
	private final Layout layout;

	PlanterKind(String id, String soilItem, String ground, String wasteBlock, String wasteItem,
			Blueprint site, Blueprint soil, Blueprint plantation, Layout layout) {
		this.id = id;
		this.soilItem = soilItem;
		this.ground = ground;
		this.wasteBlock = wasteBlock;
		this.wasteItem = wasteItem;
		this.site = site;
		this.soil = soil;
		this.plantation = plantation;
		this.layout = layout;
	}

	/** The registry path of the block. */
	public String id() {
		return id;
	}

	/** The item used up for each ground block laid. */
	public String soilItem() {
		return soilItem;
	}

	/** The block laid, and the only one the planter plants over. */
	public String ground() {
		return ground;
	}

	/**
	 * Whether the planter leaves the block as its ground. Humus and bog earth pass for each other: in
	 * the original they are one block, told apart only when planting.
	 */
	public boolean isGround(String blockId) {
		return blockId.equals(ground) || Ids.FOREST_SOILS.contains(ground) && Ids.FOREST_SOILS.contains(blockId);
	}

	/** The block dug up from where the ground goes. */
	public String wasteBlock() {
		return wasteBlock;
	}

	/** The item kept for each waste block dug up. */
	public String wasteItem() {
		return wasteItem;
	}

	/** What is cleared before the first soil. */
	public Blueprint site() {
		return site;
	}

	/** Where the ground and the water go. */
	public Blueprint soil() {
		return soil;
	}

	/** Where the germlings go, or null for the peat bog, which plants nothing. */
	public Blueprint plantation() {
		return plantation;
	}

	public Layout layout() {
		return layout;
	}

	/**
	 * The block planted for the item, or null when the item is no germling of this planter.
	 *
	 * @param isSapling whether the item with this id places one of the game's own saplings (no azalea)
	 */
	public abstract String germlingFor(String itemId, Predicate<String> isSapling);

	private static final class Ids {
		static final String HUMUS = "good-old-times:humus";
		static final String BOG_EARTH = "good-old-times:bog_earth";
		static final String SAPLING_GERMLING = "good-old-times:sapling_germling";
		static final String SAND = "minecraft:sand";
		static final String DIRT = "minecraft:dirt";
		static final String FARMLAND = "minecraft:farmland";
		static final String MYCELIUM = "minecraft:mycelium";
		static final String SOUL_SAND = "minecraft:soul_sand";
		static final Set<String> FOREST_SOILS = Set.of(HUMUS, BOG_EARTH);
	}

	/** The blueprints. The middle of each one, where the planter stands, is left alone. */
	private static final class Plans {
		/** The site of the tree planters: the outer border is left alone too. */
		static final Blueprint TREE_SITE = new Blueprint(15, 10, -7, 0,
				(x, z) -> within(x, z, 4, 10) || !within(x, z, 1, 13) ? Cell.IGNORE : Cell.CLEAR);
		static final Blueprint FIELD_SITE = new Blueprint(15, 6, -7, 0,
				(x, z) -> within(x, z, 4, 10) ? Cell.IGNORE : Cell.CLEAR);
		static final Blueprint MUSHROOM_SITE = new Blueprint(17, 10, -8, 0,
				(x, z) -> within(x, z, 5, 11) ? Cell.IGNORE : Cell.CLEAR);
		/** Starts one layer below the planter, where its ground goes. */
		static final Blueprint PUMPKIN_SITE = new Blueprint(13, 7, -6, -1,
				(x, z) -> pumpkinPath(x) ? Cell.IGNORE : Cell.CLEAR);

		/** Two cells wide, around a square of 9. */
		static final Blueprint RING_SOIL = new Blueprint(13, 1, -6, 0,
				(x, z) -> within(x, z, 2, 10) ? Cell.IGNORE : Cell.GROUND);
		/** Every second cell of the ring. */
		static final Blueprint RING_PLANTS = new Blueprint(13, 1, -6, 1,
				(x, z) -> within(x, z, 2, 10) || (x + z) % 2 != 0 ? Cell.IGNORE : Cell.PLANT);

		/** Three cells wide, around a square of 9. */
		static final Blueprint WATERED_SOIL = new Blueprint(15, 1, -7, 0,
				(x, z) -> within(x, z, 3, 11) ? Cell.IGNORE : fieldHole(x, z) ? Cell.WATER : Cell.GROUND);
		static final Blueprint DRY_SOIL = new Blueprint(15, 1, -7, 0,
				(x, z) -> within(x, z, 3, 11) || fieldHole(x, z) ? Cell.IGNORE : Cell.GROUND);
		static final Blueprint FIELD_PLANTS = new Blueprint(15, 1, -7, 1,
				(x, z) -> within(x, z, 3, 11) || fieldHole(x, z) ? Cell.IGNORE : Cell.PLANT);

		static final Blueprint PUMPKIN_SOIL = new Blueprint(13, 1, -6, -1,
				(x, z) -> pumpkinPath(x) ? Cell.IGNORE
						: x == 2 && (z == 4 || z == 9) || x == 10 && (z == 3 || z == 8) ? Cell.WATER : Cell.GROUND);
		/** Four whole rows, and between each two of them a few plants that leave room for the fruit. */
		static final Blueprint PUMPKIN_PLANTS = new Blueprint(13, 1, -6, 0, (x, z) -> {
			boolean plant = switch (x) {
				case 0, 4, 8, 12 -> true;
				case 2 -> z == 1 || z == 2 || z == 6 || z == 7 || z == 11;
				case 10 -> z == 1 || z == 5 || z == 6 || z == 10 || z == 11;
				default -> false;
			};
			return plant ? Cell.PLANT : Cell.IGNORE;
		});

		private static boolean within(int x, int z, int from, int to) {
			return x >= from && x <= to && z >= from && z <= to;
		}

		/** The single cells the field leaves without ground: water, or nothing where the plant needs none. */
		private static boolean fieldHole(int x, int z) {
			return x % 3 == 1 && z % 3 == 1;
		}

		/** The three rows across the middle of the pumpkin farm, where the planter stands. */
		private static boolean pumpkinPath(int x) {
			return x >= 5 && x <= 7;
		}
	}
}
