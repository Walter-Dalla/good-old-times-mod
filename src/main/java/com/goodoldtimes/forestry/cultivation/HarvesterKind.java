package com.goodoldtimes.forestry.cultivation;

import java.util.List;
import java.util.Set;

/**
 * The nine harvesters, with no game class: what each one cuts, when it is ripe, what it gives, and
 * what it picks up from the ground. Cells are offsets from the harvester's own block.
 */
public enum HarvesterKind {
	LOGGER("logger", Area.TALL, true, List.of(Crop.LOG, Crop.RUBBER), Set.of(
			"minecraft:oak_sapling", "minecraft:apple", "minecraft:golden_apple",
			"good-old-times:rubber_sapling", "good-old-times:sticky_resin")),
	COMBINE("combine", Area.TALL, false, List.of(Crop.WHEAT), Set.of()),
	PUMPKIN_HARVESTER("pumpkin_harvester", Area.TALL, false, List.of(Crop.GOURD), Set.of()),
	TURBARY("turbary", Area.LOW, false, List.of(Crop.PEAT), Set.of()),
	CACTI_HARVESTER("cacti_harvester", Area.LOW, false, List.of(Crop.CACTUS), Set.of()),
	MUSHROOM_PICKER("mushroom_picker", Area.TALL, false, List.of(Crop.MUSHROOM), Set.of()),
	SUGAR_CANE_HARVESTER("sugar_cane_harvester", Area.LOW, false, List.of(Crop.SUGAR_CANE), Set.of()),
	INFERNAL_COMBINE("infernal_combine", Area.TALL, false, List.of(Crop.NETHER_WART), Set.of()),
	RUBBER_HARVESTER("rubber_harvester", Area.TALL, true, List.of(Crop.RUBBER), Set.of(
			"good-old-times:rubber_sapling", "good-old-times:sticky_resin"));

	/** Blocks of the area along x and z, for every kind. */
	public static final int SIZE_XZ = 21;
	/** The start corner of the area along x and z, from the harvester. */
	public static final int OFFSET_XZ = -10;
	/** The lowest layer of the area, from the harvester. */
	public static final int OFFSET_Y = -2;

	/** The two heights of an area. */
	private static final class Area {
		static final int TALL = 13;
		static final int LOW = 6;
	}

	/** The blocks around the harvester. */
	public interface Blocks {
		/** The id of the block. */
		String idAt(int dx, int dy, int dz);

		/** Whether the block is a natural log of the overworld; rubber wood is none. */
		boolean isNaturalLog(int dx, int dy, int dz);

		/** Whether the block is one of the game's own saplings; the azaleas, in the same tag, are not. */
		boolean isSapling(int dx, int dy, int dz);

		/** The age of wheat or nether wart, the maturity of bog earth; asked of no other block. */
		int ageAt(int dx, int dy, int dz);
	}

	/** A cell, at an offset from the harvester. */
	public record Cell(int dx, int dy, int dz) {
	}

	/**
	 * What a cut gives and leaves.
	 *
	 * @param item the one item given, whatever the block's loot says, or null for the block's own drops
	 * @param leaves the id of the block left in the cell
	 */
	public record Cut(String item, String leaves) {
		private static final String AIR = "minecraft:air";
		private static final Cut OWN_DROPS = new Cut(null, AIR);

		/** Whether the cut gives what the block drops without a tool. */
		public boolean givesOwnDrops() {
			return item == null;
		}
	}

	/** What a harvester cuts. */
	public enum Crop {
		/** A tree: its natural logs, and the saplings it grows from, which are never ripe. */
		LOG(Cut.OWN_DROPS) {
			@Override
			public boolean isCrop(Blocks blocks, int dx, int dy, int dz) {
				return isRipe(blocks, dx, dy, dz) || isGameSapling(blocks, dx, dy, dz)
						|| blocks.idAt(dx, dy, dz).equals(SAPLING_GERMLING);
			}

			@Override
			public boolean isRipe(Blocks blocks, int dx, int dy, int dz) {
				return blocks.isNaturalLog(dx, dy, dz);
			}

			@Override
			public Cell next(Blocks blocks, int dx, int dy, int dz) {
				return endOfRun(blocks, dx, dy, dz);
			}
		},
		/** A rubber tree. A cut gives the wood alone, never resin. */
		RUBBER(new Cut(RUBBER_WOOD, Cut.AIR)) {
			@Override
			public boolean isCrop(Blocks blocks, int dx, int dy, int dz) {
				return isRipe(blocks, dx, dy, dz) || blocks.idAt(dx, dy, dz).equals(RUBBER_GERMLING);
			}

			@Override
			public boolean isRipe(Blocks blocks, int dx, int dy, int dz) {
				return blocks.idAt(dx, dy, dz).equals(RUBBER_WOOD);
			}

			@Override
			public Cell next(Blocks blocks, int dx, int dy, int dz) {
				return endOfRun(blocks, dx, dy, dz);
			}
		},
		WHEAT(Cut.OWN_DROPS) {
			@Override
			public boolean isCrop(Blocks blocks, int dx, int dy, int dz) {
				return blocks.idAt(dx, dy, dz).equals(WHEAT_BLOCK);
			}

			@Override
			public boolean isRipe(Blocks blocks, int dx, int dy, int dz) {
				return isCrop(blocks, dx, dy, dz) && blocks.ageAt(dx, dy, dz) >= WHEAT_RIPE_AGE;
			}
		},
		/** Pumpkins and melons: ripe as soon as they are there. */
		GOURD(Cut.OWN_DROPS) {
			@Override
			public boolean isCrop(Blocks blocks, int dx, int dy, int dz) {
				return GOURDS.contains(blocks.idAt(dx, dy, dz));
			}

			@Override
			public boolean isRipe(Blocks blocks, int dx, int dy, int dz) {
				return isCrop(blocks, dx, dy, dz);
			}
		},
		/** Bog earth, a crop only once it is peat. */
		PEAT(new Cut("good-old-times:peat", "minecraft:dirt")) {
			@Override
			public boolean isCrop(Blocks blocks, int dx, int dy, int dz) {
				return blocks.idAt(dx, dy, dz).equals("good-old-times:bog_earth")
						&& blocks.ageAt(dx, dy, dz) >= BOG_RIPE_MATURITY;
			}

			@Override
			public boolean isRipe(Blocks blocks, int dx, int dy, int dz) {
				return isCrop(blocks, dx, dy, dz);
			}
		},
		CACTUS(Cut.OWN_DROPS) {
			@Override
			public boolean isCrop(Blocks blocks, int dx, int dy, int dz) {
				return blocks.idAt(dx, dy, dz).equals("minecraft:cactus");
			}

			@Override
			public boolean isRipe(Blocks blocks, int dx, int dy, int dz) {
				return isThirdOfItsColumn(blocks, dx, dy, dz);
			}
		},
		SUGAR_CANE(Cut.OWN_DROPS) {
			@Override
			public boolean isCrop(Blocks blocks, int dx, int dy, int dz) {
				return blocks.idAt(dx, dy, dz).equals("minecraft:sugar_cane");
			}

			@Override
			public boolean isRipe(Blocks blocks, int dx, int dy, int dz) {
				return isThirdOfItsColumn(blocks, dx, dy, dz);
			}
		},
		/** A huge mushroom, cap and stem, and the farm mushroom it grows from, which is never ripe. */
		MUSHROOM(Cut.OWN_DROPS) {
			@Override
			public boolean isCrop(Blocks blocks, int dx, int dy, int dz) {
				return isRipe(blocks, dx, dy, dz)
						|| blocks.idAt(dx, dy, dz).equals("good-old-times:mushroom_germling");
			}

			@Override
			public boolean isRipe(Blocks blocks, int dx, int dy, int dz) {
				return HUGE_MUSHROOM.contains(blocks.idAt(dx, dy, dz));
			}

			@Override
			public Cell next(Blocks blocks, int dx, int dy, int dz) {
				return endOfRun(blocks, dx, dy, dz);
			}
		},
		NETHER_WART(Cut.OWN_DROPS) {
			@Override
			public boolean isCrop(Blocks blocks, int dx, int dy, int dz) {
				return blocks.idAt(dx, dy, dz).equals("minecraft:nether_wart");
			}

			@Override
			public boolean isRipe(Blocks blocks, int dx, int dy, int dz) {
				return isCrop(blocks, dx, dy, dz) && blocks.ageAt(dx, dy, dz) >= WART_RIPE_AGE;
			}
		};

		private final Cut cut;

		Crop(Cut cut) {
			this.cut = cut;
		}

		/** Whether the block belongs to this crop, ripe or not. */
		public abstract boolean isCrop(Blocks blocks, int dx, int dy, int dz);

		/** Whether the block is cut now. */
		public abstract boolean isRipe(Blocks blocks, int dx, int dy, int dz);

		/** What cutting a ripe block gives and leaves. */
		public Cut cut() {
			return cut;
		}

		/** The cell to look at after cutting this one, or null when the harvester goes on with its walk. */
		public Cell next(Blocks blocks, int dx, int dy, int dz) {
			return null;
		}

		/**
		 * The highest ripe block of the unbroken run above the cell; with none above, the lowest of
		 * the run below; with neither, null.
		 */
		Cell endOfRun(Blocks blocks, int dx, int dy, int dz) {
			int y = dy;
			while (isRipe(blocks, dx, y + 1, dz)) {
				y++;
			}
			if (y == dy) {
				while (isRipe(blocks, dx, y - 1, dz)) {
					y--;
				}
			}
			return y == dy ? null : new Cell(dx, y, dz);
		}

		/** Whether the cell and the two below hold this crop, so that two blocks stay standing. */
		boolean isThirdOfItsColumn(Blocks blocks, int dx, int dy, int dz) {
			return isCrop(blocks, dx, dy, dz) && isCrop(blocks, dx, dy - 1, dz) && isCrop(blocks, dx, dy - 2, dz);
		}
	}

	static final String SAPLING_GERMLING = "good-old-times:sapling_germling";
	static final String RUBBER_GERMLING = "good-old-times:rubber_germling";
	static final String RUBBER_WOOD = "good-old-times:rubber_wood";
	static final String WHEAT_BLOCK = "minecraft:wheat";
	/** The age at which wheat is fully grown. */
	static final int WHEAT_RIPE_AGE = 7;
	private static final int WART_RIPE_AGE = 3;
	private static final int BOG_RIPE_MATURITY = 3;
	private static final Set<String> GOURDS = Set.of("minecraft:pumpkin", "minecraft:melon");
	private static final Set<String> HUGE_MUSHROOM = Set.of("minecraft:brown_mushroom_block",
			"minecraft:red_mushroom_block", "minecraft:mushroom_stem");

	private final String id;
	private final int sizeY;
	private final boolean sideSensitive;
	private final List<Crop> crops;
	private final Set<String> windfall;

	HarvesterKind(String id, int sizeY, boolean sideSensitive, List<Crop> crops, Set<String> windfall) {
		this.id = id;
		this.sizeY = sizeY;
		this.sideSensitive = sideSensitive;
		this.crops = crops;
		this.windfall = windfall;
	}

	/** The path of the block and its item. */
	public String id() {
		return id;
	}

	/** What it cuts, in the order the crops are asked. */
	public List<Crop> crops() {
		return crops;
	}

	/** Layers of the area, from {@link #OFFSET_Y} up. */
	public int sizeY() {
		return sizeY;
	}

	/** Whether what it picks up and what it cuts leave by different faces. */
	public boolean sideSensitive() {
		return sideSensitive;
	}

	/** Whether it picks the item up from the ground. */
	public boolean isWindfall(String itemId) {
		return windfall.contains(itemId);
	}

	/** The first crop of the kind the block belongs to, or null. */
	public Crop cropAt(Blocks blocks, int dx, int dy, int dz) {
		for (Crop crop : crops) {
			if (crop.isCrop(blocks, dx, dy, dz)) {
				return crop;
			}
		}
		return null;
	}

	/** Whether the block is a sapling of the game. IC2's rubber sapling wears the same tag and is not one. */
	static boolean isGameSapling(Blocks blocks, int dx, int dy, int dz) {
		return blocks.isSapling(dx, dy, dz) && !blocks.idAt(dx, dy, dz).equals(GermlingRule.RUBBER_SAPLING);
	}
}
