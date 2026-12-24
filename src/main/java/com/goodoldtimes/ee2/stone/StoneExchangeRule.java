package com.goodoldtimes.ee2.stone;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;

/**
 * What the Philosopher's Stone makes of each block ({@code docs/modpack/equivalent-exchange-2-pedra.md} § Trocas).
 * Blocks are ids; the ones later than 1.2.5 are not in the table. Pure: no game class.
 */
public final class StoneExchangeRule {
	private static final String AIR = "minecraft:air";
	private static final String DIRT = "minecraft:dirt";
	private static final String GRASS_BLOCK = "minecraft:grass_block";
	private static final String SAND = "minecraft:sand";
	private static final String GLASS = "minecraft:glass";
	private static final String STONE = "minecraft:stone";
	private static final String COBBLESTONE = "minecraft:cobblestone";
	private static final String NETHERRACK = "minecraft:netherrack";
	private static final String GRAVEL = "minecraft:gravel";
	private static final String SANDSTONE = "minecraft:sandstone";
	private static final String DEAD_BUSH = "minecraft:dead_bush";
	private static final String SHORT_GRASS = "minecraft:short_grass";

	/** Blocks that become another whatever is around them and however the player stands. */
	private static final Map<String, String> ALWAYS = Map.ofEntries(
			Map.entry(NETHERRACK, COBBLESTONE),
			Map.entry(SANDSTONE, GRAVEL),
			Map.entry("minecraft:chiseled_sandstone", GRAVEL),
			Map.entry("minecraft:cut_sandstone", GRAVEL),
			Map.entry(GRAVEL, SANDSTONE),
			Map.entry("minecraft:oak_sapling", "minecraft:spruce_sapling"),
			Map.entry("minecraft:spruce_sapling", "minecraft:spruce_sapling"),
			Map.entry("minecraft:birch_sapling", "minecraft:oak_sapling"),
			Map.entry("minecraft:jungle_sapling", "minecraft:spruce_sapling"),
			Map.entry("minecraft:pumpkin", "minecraft:melon"),
			Map.entry("minecraft:melon", "minecraft:pumpkin"),
			Map.entry("minecraft:poppy", "minecraft:dandelion"),
			Map.entry("minecraft:dandelion", "minecraft:poppy"),
			Map.entry("minecraft:red_mushroom", "minecraft:brown_mushroom"),
			Map.entry("minecraft:brown_mushroom", "minecraft:red_mushroom"));

	/** Logs and leaves, which change alone. */
	private static final Map<String, String> TREE = Map.of(
			"minecraft:oak_log", "minecraft:spruce_log",
			"minecraft:spruce_log", "minecraft:birch_log",
			"minecraft:birch_log", "minecraft:oak_log",
			"minecraft:jungle_log", "minecraft:oak_log",
			"minecraft:oak_leaves", "minecraft:spruce_leaves",
			"minecraft:spruce_leaves", "minecraft:birch_leaves",
			"minecraft:birch_leaves", "minecraft:oak_leaves",
			"minecraft:jungle_leaves", "minecraft:oak_leaves");

	/** Blocks that count as one for the walk: dirt and grass by rule, the others because they shared an id in 1.2.5. */
	private static final List<Set<String>> SAME = List.of(
			Set.of(DIRT, GRASS_BLOCK),
			Set.of(SANDSTONE, "minecraft:chiseled_sandstone", "minecraft:cut_sandstone"),
			Set.of("minecraft:oak_sapling", "minecraft:spruce_sapling", "minecraft:birch_sapling", "minecraft:jungle_sapling"),
			Set.of(SHORT_GRASS, "minecraft:fern"));

	/** Blocks whose change depends on the player, the dimension or the block above. */
	private static final Set<String> DEPENDS = Set.of(DIRT, GRASS_BLOCK, SAND, GLASS, STONE, COBBLESTONE, DEAD_BUSH, SHORT_GRASS);

	private StoneExchangeRule() {
	}

	/** Another block that changes with the one visited: {@code y} is 1 for the block above, -1 for the one below. */
	public record Beside(int y, String block) {
	}

	/** What a visited block becomes, and the block above or below that changes with it, if any. */
	public record Change(String block, @Nullable Beside beside) {
		private Change(String block) {
			this(block, null);
		}
	}

	/** Whether a use on {@code block} changes that block alone, whatever the mode and the charge. */
	public static boolean changesAlone(String block) {
		return TREE.containsKey(block);
	}

	/** Whether a use that began on {@code clicked} also visits {@code block}. */
	public static boolean sameOrigin(String clicked, String block) {
		return clicked.equals(block) || SAME.stream().anyMatch(group -> group.contains(clicked) && group.contains(block));
	}

	/** Whether visiting {@code block} may smoke: every block of the table but the trees, glass left as it is included. */
	public static boolean smokes(String block) {
		return ALWAYS.containsKey(block) || DEPENDS.contains(block);
	}

	/**
	 * What {@code block} becomes; null leaves it alone.
	 *
	 * @param nether whether water evaporates in the dimension
	 * @param above  the block above, {@code minecraft:air} for any kind of air
	 */
	public static @Nullable Change exchange(String block, boolean sneaking, boolean nether, String above) {
		return switch (block) {
			case DIRT, GRASS_BLOCK -> {
				if (sneaking) {
					yield new Change(COBBLESTONE);
				}
				yield new Change(SAND, above.equals(SHORT_GRASS) ? new Beside(1, DEAD_BUSH) : null);
			}
			case GLASS -> sneaking ? new Change(SAND) : null;
			case COBBLESTONE -> {
				if (nether) {
					yield new Change(NETHERRACK);
				}
				yield new Change(sneaking ? soil(above) : STONE);
			}
			case STONE -> new Change(sneaking ? soil(above) : COBBLESTONE);
			case SAND -> {
				if (sneaking) {
					yield new Change(COBBLESTONE);
				}
				yield above.equals(DEAD_BUSH) ? new Change(GRASS_BLOCK, new Beside(1, SHORT_GRASS)) : new Change(soil(above));
			}
			case DEAD_BUSH -> new Change(SHORT_GRASS, new Beside(-1, GRASS_BLOCK));
			case SHORT_GRASS -> new Change(DEAD_BUSH, new Beside(-1, SAND));
			default -> {
				String next = ALWAYS.getOrDefault(block, TREE.get(block));
				yield next == null ? null : new Change(next);
			}
		};
	}

	/** Grass where it has air above, else dirt. */
	private static String soil(String above) {
		return above.equals(AIR) ? GRASS_BLOCK : DIRT;
	}
}
