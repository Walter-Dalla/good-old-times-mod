package com.goodoldtimes.forestry.apiculture;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/** How the habitat locator searches for a biome, and the icon that stands for each biome on its screen. */
public final class HabitatRule {
	/** The search walks this many steps outward, each of {@link #STEP} blocks. */
	public static final int STEPS = 100;
	public static final int STEP = 10;
	/** From this step on, only places in loaded chunks count. */
	public static final int LOADED_ONLY_FROM = 25;
	/** The eight directions, x then z, in the order they are asked at every step. */
	private static final int[][] DIRECTIONS = {{1, 0}, {1, 1}, {1, -1}, {-1, 0}, {-1, 1}, {-1, -1}, {0, 1}, {0, -1}};

	private static final String GAME = "minecraft:";
	/** The habitats of the screen in the order of their icons, with the biomes of the game each stands for. */
	private static final List<Set<String>> BIOMES = List.of(
			Set.of("ocean", "deep_ocean", "cold_ocean", "deep_cold_ocean", "lukewarm_ocean", "deep_lukewarm_ocean", "warm_ocean", "beach",
					"snowy_beach"),
			Set.of("plains", "sunflower_plains"),
			Set.of("desert", "badlands", "eroded_badlands", "wooded_badlands", "savanna", "savanna_plateau", "windswept_savanna"),
			Set.of("forest", "flower_forest", "birch_forest", "old_growth_birch_forest", "dappled_forest", "dark_forest", "pale_garden", "river"),
			Set.of("jungle", "sparse_jungle", "bamboo_jungle"),
			Set.of("taiga", "snowy_taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga", "grove"),
			Set.of("windswept_hills", "windswept_gravelly_hills", "windswept_forest", "stony_shore", "stony_peaks", "meadow", "cherry_grove"),
			Set.of("swamp", "mangrove_swamp"),
			Set.of("frozen_ocean", "deep_frozen_ocean", "frozen_river", "snowy_plains", "ice_spikes", "snowy_slopes", "frozen_peaks",
					"jagged_peaks", "ice_caves"),
			Set.of("mushroom_fields"),
			Set.of("nether_wastes", "soul_sand_valley", "crimson_forest", "warped_forest", "basalt_deltas"),
			Set.of("the_end", "end_highlands", "end_midlands", "small_end_islands", "end_barrens"));
	/** The biomes that light no icon: those under the ground and the empty one. */
	public static final Set<String> WITHOUT_ICON = Set.of("dripstone_caves", "lush_caves", "sulfur_caves", "deep_dark", "the_void");
	/** How many icons the screen has. */
	public static final int ICONS = BIOMES.size();
	private static final Map<String, Integer> ICON_OF = iconOf();

	private static final int ICON_SIDE = 16;
	private static final int ICONS_IN_A_ROW = 6;
	private static final int ICONS_X = 18;
	private static final int ICONS_Y = 32;
	private static final int ICON_DX = 20;
	private static final int ICON_DY = 18;

	/** A column of the world. */
	public record Place(int x, int z) {
	}

	/** Where an icon is on the panel, and on the sheet of the icons. */
	public record Icon(int x, int y, int u, int v) {
	}

	private HabitatRule() {
	}

	private static Map<String, Integer> iconOf() {
		Map<String, Integer> icons = new HashMap<>();
		for (int icon = 0; icon < BIOMES.size(); icon++) {
			for (String biome : BIOMES.get(icon)) {
				icons.put(biome, icon);
			}
		}
		return Map.copyOf(icons);
	}

	/** The icon of a biome by its whole id; -1 when it has none, as any biome that is not the game's own. */
	public static int icon(String id) {
		return id.startsWith(GAME) ? ICON_OF.getOrDefault(id.substring(GAME.length()), -1) : -1;
	}

	/** The place of an icon: two rows of six on the panel, rows of sixteen on the sheet. */
	public static Icon iconAt(int icon) {
		return new Icon(ICONS_X + icon % ICONS_IN_A_ROW * ICON_DX, ICONS_Y + icon / ICONS_IN_A_ROW * ICON_DY,
				icon % ICON_SIDE * ICON_SIDE, icon / ICON_SIDE * ICON_SIDE);
	}

	/**
	 * The first place, step by step from the origin itself, whose biome is accepted and not skipped.
	 *
	 * @param skipped the biomes the locator never points at, though the bee may live there
	 * @param loaded whether the chunk of a place is loaded, asked from {@link #LOADED_ONLY_FROM} on
	 */
	public static Optional<Place> search(Place origin, Predicate<Place> accepts, Predicate<Place> skipped, Predicate<Place> loaded) {
		for (int step = 0; step < STEPS; step++) {
			for (int[] direction : DIRECTIONS) {
				Place place = new Place(origin.x() + direction[0] * step * STEP, origin.z() + direction[1] * step * STEP);
				if ((step < LOADED_ONLY_FROM || loaded.test(place)) && accepts.test(place) && !skipped.test(place)) {
					return Optional.of(place);
				}
			}
		}
		return Optional.empty();
	}
}
