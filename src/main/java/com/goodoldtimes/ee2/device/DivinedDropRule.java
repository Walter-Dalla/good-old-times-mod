package com.goodoldtimes.ee2.device;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

/**
 * What the drop of a block without a value of its own is worth to a divining rod, where the original's numbers are not
 * those of the real drop ({@code docs/modpack/equivalent-exchange-2-dispositivos.md}, Varas de adivinhação). The
 * original asks for the drop with the block's number in the place of its metadata, and for the value of that drop with
 * the metadata of the block. Pure: blocks go by id, and a state is asked by the name of its property.
 */
public final class DivinedDropRule {
	/** The rule does not know the block: its own value and the drops of the game count. */
	public static final int ASK_THE_GAME = -1;
	/** A brewing stand had a value as a block, and not as an item: a blaze rod and three cobblestones. */
	public static final int BREWING_STAND = 1539;

	private static final int LAPIS_LEAST = 4;
	private static final int LAPIS_SPREAD = 5;
	private static final int MUSHROOM_ROLL = 10;
	private static final int MUSHROOM_MISSES = 7;

	/** Asked with the wrong metadata, they answer that they drop nothing, or themselves, who are worth nothing. */
	private static final Set<String> NOTHING = ids("wheat", "melon_stem", "attached_melon_stem", "pumpkin_stem", "attached_pumpkin_stem",
			"nether_wart", "cake", "red_bed", "good-old-times:flax", "good-old-times:ruby_ore", "good-old-times:sapphire_ore",
			"good-old-times:nikolite_ore", "oak_wall_sign");
	private static final Set<String> LAPIS_ORES = ids("lapis_ore", "deepslate_lapis_ore");
	private static final Set<String> MUSHROOM_BLOCKS = ids("brown_mushroom_block", "red_mushroom_block");
	private static final Set<String> SLABS = ids("smooth_stone_slab", "sandstone_slab", "oak_slab", "cobblestone_slab", "brick_slab",
			"stone_brick_slab");
	/** The state that was metadata 0, the only one the drop has a value for. */
	private static final Map<String, Map<String, String>> PLAIN = new HashMap<>();

	static {
		plain("moisture=0", "farmland");
		plain("power=0", "redstone_wire");
		plain("facing=south,delay=1", "repeater");
		plain("half=lower,facing=east,open=false", "oak_door", "iron_door");
		plain("rotation=0", "oak_sign");
		plain("age=0", "sugar_cane");
		plain("east=false,north=false,south=false,west=false,up=false,down=false", "brown_mushroom_block", "red_mushroom_block");
	}

	private DivinedDropRule() {
	}

	/**
	 * What the block counts for, {@link #ASK_THE_GAME} for one the rule does not name.
	 *
	 * @param state the value of a property of the block, by its name
	 * @param item the value of the block's own item
	 * @param inkSac the value of an ink sac: lapis ore drops dye, and metadata 0 is that one
	 * @param mushroom the value of the mushroom of a mushroom block
	 * @param random draws from 0 to below its argument
	 */
	public static int value(String block, UnaryOperator<String> state, int item, int inkSac, int mushroom, IntUnaryOperator random) {
		if (NOTHING.contains(block) || !isPlain(block, state)) {
			return 0;
		}
		if (LAPIS_ORES.contains(block)) {
			return inkSac * (LAPIS_LEAST + random.applyAsInt(LAPIS_SPREAD));
		}
		if (MUSHROOM_BLOCKS.contains(block)) {
			return mushroom * Math.max(0, random.applyAsInt(MUSHROOM_ROLL) - MUSHROOM_MISSES);
		}
		if (SLABS.contains(block) && "double".equals(state.apply("type"))) {
			return 2 * item;
		}
		return block.equals("minecraft:brewing_stand") ? BREWING_STAND : ASK_THE_GAME;
	}

	private static boolean isPlain(String block, UnaryOperator<String> state) {
		return PLAIN.getOrDefault(block, Map.of()).entrySet().stream().allMatch(entry -> entry.getValue().equals(state.apply(entry.getKey())));
	}

	private static void plain(String state, String... blocks) {
		Map<String, String> properties = Arrays.stream(state.split(",")).map(property -> property.split("="))
				.collect(Collectors.toMap(parts -> parts[0], parts -> parts[1]));
		ids(blocks).forEach(block -> PLAIN.put(block, properties));
	}

	private static Set<String> ids(String... names) {
		return Arrays.stream(names).map(name -> name.contains(":") ? name : "minecraft:" + name).collect(Collectors.toUnmodifiableSet());
	}

	/** Every block the rule names and the state it asks for, to test against the game. */
	public static Map<String, Map<String, String>> named() {
		Map<String, Map<String, String>> named = new HashMap<>(PLAIN);
		NOTHING.forEach(id -> named.put(id, Map.of()));
		LAPIS_ORES.forEach(id -> named.put(id, Map.of()));
		SLABS.forEach(id -> named.put(id, Map.of("type", "double")));
		return named;
	}
}
