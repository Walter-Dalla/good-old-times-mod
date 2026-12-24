package com.goodoldtimes.forestry;

import java.util.List;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.Item;

/** Registration of the plain blocks and items of Forestry crates; each creative tab lists its items in this order. */
public final class ForestryCrates {
	public static final Item CRATE = CoreItems.register("crate", Item::new, new Item.Properties());
	public static final CrateItem CRATED_OAK_LOG = CoreItems.register("crated_oak_log", properties -> new CrateItem(properties, "minecraft:oak_log"), new Item.Properties());
	public static final CrateItem CRATED_COBBLESTONE = CoreItems.register("crated_cobblestone", properties -> new CrateItem(properties, "minecraft:cobblestone"), new Item.Properties());
	public static final CrateItem CRATED_DIRT = CoreItems.register("crated_dirt", properties -> new CrateItem(properties, "minecraft:dirt"), new Item.Properties());
	public static final CrateItem CRATED_STONE = CoreItems.register("crated_stone", properties -> new CrateItem(properties, "minecraft:stone"), new Item.Properties());
	public static final CrateItem CRATED_BRICKS = CoreItems.register("crated_bricks", properties -> new CrateItem(properties, "minecraft:bricks"), new Item.Properties());
	public static final CrateItem CRATED_CACTUS = CoreItems.register("crated_cactus", properties -> new CrateItem(properties, "minecraft:cactus"), new Item.Properties());
	public static final CrateItem CRATED_SAND = CoreItems.register("crated_sand", properties -> new CrateItem(properties, "minecraft:sand"), new Item.Properties());
	public static final CrateItem CRATED_OBSIDIAN = CoreItems.register("crated_obsidian", properties -> new CrateItem(properties, "minecraft:obsidian"), new Item.Properties());
	public static final CrateItem CRATED_NETHERRACK = CoreItems.register("crated_netherrack", properties -> new CrateItem(properties, "minecraft:netherrack"), new Item.Properties());
	public static final CrateItem CRATED_SOUL_SAND = CoreItems.register("crated_soul_sand", properties -> new CrateItem(properties, "minecraft:soul_sand"), new Item.Properties());
	public static final CrateItem CRATED_SANDSTONE = CoreItems.register("crated_sandstone", properties -> new CrateItem(properties, "minecraft:sandstone"), new Item.Properties());
	public static final CrateItem CRATED_BOG_EARTH = CoreItems.register("crated_bog_earth", properties -> new CrateItem(properties, "good-old-times:bog_earth"), new Item.Properties());
	public static final CrateItem CRATED_HUMUS = CoreItems.register("crated_humus", properties -> new CrateItem(properties, "good-old-times:humus"), new Item.Properties());
	public static final CrateItem CRATED_NETHER_BRICKS = CoreItems.register("crated_nether_bricks", properties -> new CrateItem(properties, "minecraft:nether_bricks"), new Item.Properties());
	public static final CrateItem CRATED_PEAT = CoreItems.register("crated_peat", properties -> new CrateItem(properties, "good-old-times:peat"), new Item.Properties());
	public static final CrateItem CRATED_APATITE = CoreItems.register("crated_apatite", properties -> new CrateItem(properties, "good-old-times:apatite"), new Item.Properties());
	public static final CrateItem CRATED_FORESTRY_FERTILIZER = CoreItems.register("crated_forestry_fertilizer", properties -> new CrateItem(properties, "good-old-times:forestry_fertilizer"), new Item.Properties());
	public static final CrateItem CRATED_TIN_INGOT = CoreItems.register("crated_tin_ingot", properties -> new CrateItem(properties, "good-old-times:tin_ingot"), new Item.Properties());
	public static final CrateItem CRATED_COPPER_INGOT = CoreItems.register("crated_copper_ingot", properties -> new CrateItem(properties, "minecraft:copper_ingot"), new Item.Properties());
	public static final CrateItem CRATED_BRONZE_INGOT = CoreItems.register("crated_bronze_ingot", properties -> new CrateItem(properties, "good-old-times:bronze_ingot"), new Item.Properties());
	public static final CrateItem CRATED_WHEAT = CoreItems.register("crated_wheat", properties -> new CrateItem(properties, "minecraft:wheat"), new Item.Properties());
	public static final CrateItem CRATED_MYCELIUM = CoreItems.register("crated_mycelium", properties -> new CrateItem(properties, "minecraft:mycelium"), new Item.Properties());
	public static final CrateItem CRATED_MULCH = CoreItems.register("crated_mulch", properties -> new CrateItem(properties, "good-old-times:mulch"), new Item.Properties());
	public static final CrateItem CRATED_SILVER_INGOT = CoreItems.register("crated_silver_ingot", properties -> new CrateItem(properties, "good-old-times:silver_ingot"), new Item.Properties());
	public static final CrateItem CRATED_BRASS_INGOT = CoreItems.register("crated_brass_ingot", properties -> new CrateItem(properties, "good-old-times:brass_ingot"), new Item.Properties());
	public static final CrateItem CRATED_NIKOLITE = CoreItems.register("crated_nikolite", properties -> new CrateItem(properties, "good-old-times:nikolite"), new Item.Properties());
	public static final CrateItem CRATED_COOKIE = CoreItems.register("crated_cookie", properties -> new CrateItem(properties, "minecraft:cookie"), new Item.Properties());
	public static final CrateItem CRATED_BEESWAX = CoreItems.register("crated_beeswax", properties -> new CrateItem(properties, "good-old-times:beeswax"), new Item.Properties());
	public static final CrateItem CRATED_POLLEN = CoreItems.register("crated_pollen", properties -> new CrateItem(properties, "good-old-times:pollen"), new Item.Properties());
	public static final CrateItem CRATED_PROPOLIS = CoreItems.register("crated_propolis", properties -> new CrateItem(properties, "good-old-times:propolis"), new Item.Properties());
	public static final CrateItem CRATED_HONEYDEW = CoreItems.register("crated_honeydew", properties -> new CrateItem(properties, "good-old-times:honeydew"), new Item.Properties());
	public static final CrateItem CRATED_ROYAL_JELLY = CoreItems.register("crated_royal_jelly", properties -> new CrateItem(properties, "good-old-times:royal_jelly"), new Item.Properties());
	public static final CrateItem CRATED_REDSTONE = CoreItems.register("crated_redstone", properties -> new CrateItem(properties, "minecraft:redstone"), new Item.Properties());
	public static final CrateItem CRATED_LAPIS_LAZULI = CoreItems.register("crated_lapis_lazuli", properties -> new CrateItem(properties, "minecraft:lapis_lazuli"), new Item.Properties());
	public static final CrateItem CRATED_SUGAR_CANE = CoreItems.register("crated_sugar_cane", properties -> new CrateItem(properties, "minecraft:sugar_cane"), new Item.Properties());
	public static final CrateItem CRATED_CLAY_BALL = CoreItems.register("crated_clay_ball", properties -> new CrateItem(properties, "minecraft:clay_ball"), new Item.Properties());
	public static final CrateItem CRATED_GLOWSTONE_DUST = CoreItems.register("crated_glowstone_dust", properties -> new CrateItem(properties, "minecraft:glowstone_dust"), new Item.Properties());
	public static final CrateItem CRATED_APPLE = CoreItems.register("crated_apple", properties -> new CrateItem(properties, "minecraft:apple"), new Item.Properties());
	public static final CrateItem CRATED_NETHER_WART = CoreItems.register("crated_nether_wart", properties -> new CrateItem(properties, "minecraft:nether_wart"), new Item.Properties());
	public static final CrateItem CRATED_STICKY_RESIN = CoreItems.register("crated_sticky_resin", properties -> new CrateItem(properties, "good-old-times:sticky_resin"), new Item.Properties());
	public static final CrateItem CRATED_RUBBER = CoreItems.register("crated_rubber", properties -> new CrateItem(properties, "good-old-times:rubber"), new Item.Properties());
	public static final CrateItem CRATED_SCRAP = CoreItems.register("crated_scrap", properties -> new CrateItem(properties, "good-old-times:scrap"), new Item.Properties());
	public static final CrateItem CRATED_UU_MATTER = CoreItems.register("crated_uu_matter", properties -> new CrateItem(properties, "good-old-times:uu_matter"), new Item.Properties());
	public static final CrateItem CRATED_HONEY_COMB = CoreItems.register("crated_honey_comb", properties -> new CrateItem(properties, "good-old-times:honey_comb"), new Item.Properties());
	public static final CrateItem CRATED_COCOA_COMB = CoreItems.register("crated_cocoa_comb", properties -> new CrateItem(properties, "good-old-times:cocoa_comb"), new Item.Properties());
	public static final CrateItem CRATED_SIMMERING_COMB = CoreItems.register("crated_simmering_comb", properties -> new CrateItem(properties, "good-old-times:simmering_comb"), new Item.Properties());
	public static final CrateItem CRATED_STRINGY_COMB = CoreItems.register("crated_stringy_comb", properties -> new CrateItem(properties, "good-old-times:stringy_comb"), new Item.Properties());
	public static final CrateItem CRATED_FROZEN_COMB = CoreItems.register("crated_frozen_comb", properties -> new CrateItem(properties, "good-old-times:frozen_comb"), new Item.Properties());
	public static final CrateItem CRATED_DRIPPING_COMB = CoreItems.register("crated_dripping_comb", properties -> new CrateItem(properties, "good-old-times:dripping_comb"), new Item.Properties());
	public static final CrateItem CRATED_REFRACTORY_WAX = CoreItems.register("crated_refractory_wax", properties -> new CrateItem(properties, "good-old-times:refractory_wax"), new Item.Properties());
	public static final CrateItem CRATED_PHOSPHOR = CoreItems.register("crated_phosphor", properties -> new CrateItem(properties, "good-old-times:phosphor"), new Item.Properties());
	public static final CrateItem CRATED_ASH = CoreItems.register("crated_ash", properties -> new CrateItem(properties, "good-old-times:ash"), new Item.Properties());
	public static final CrateItem CRATED_CHARCOAL = CoreItems.register("crated_charcoal", properties -> new CrateItem(properties, "minecraft:charcoal"), new Item.Properties());
	public static final CrateItem CRATED_GRAVEL = CoreItems.register("crated_gravel", properties -> new CrateItem(properties, "minecraft:gravel"), new Item.Properties());
	public static final CrateItem CRATED_COAL = CoreItems.register("crated_coal", properties -> new CrateItem(properties, "minecraft:coal"), new Item.Properties());
	public static final CrateItem CRATED_WHEAT_SEEDS = CoreItems.register("crated_wheat_seeds", properties -> new CrateItem(properties, "minecraft:wheat_seeds"), new Item.Properties());
	public static final CrateItem CRATED_OAK_SAPLING = CoreItems.register("crated_oak_sapling", properties -> new CrateItem(properties, "minecraft:oak_sapling"), new Item.Properties());

	public static final List<CrateItem> ALL_CRATED = List.of(CRATED_OAK_LOG, CRATED_COBBLESTONE, CRATED_DIRT, CRATED_STONE, CRATED_BRICKS, CRATED_CACTUS,
			CRATED_SAND, CRATED_OBSIDIAN, CRATED_NETHERRACK, CRATED_SOUL_SAND, CRATED_SANDSTONE,
			CRATED_BOG_EARTH, CRATED_HUMUS, CRATED_NETHER_BRICKS, CRATED_PEAT, CRATED_APATITE,
			CRATED_FORESTRY_FERTILIZER, CRATED_TIN_INGOT, CRATED_COPPER_INGOT, CRATED_BRONZE_INGOT, CRATED_WHEAT,
			CRATED_MYCELIUM, CRATED_MULCH, CRATED_SILVER_INGOT, CRATED_BRASS_INGOT, CRATED_NIKOLITE,
			CRATED_COOKIE, CRATED_BEESWAX, CRATED_POLLEN, CRATED_PROPOLIS, CRATED_HONEYDEW, CRATED_ROYAL_JELLY,
			CRATED_REDSTONE, CRATED_LAPIS_LAZULI, CRATED_SUGAR_CANE, CRATED_CLAY_BALL, CRATED_GLOWSTONE_DUST,
			CRATED_APPLE, CRATED_NETHER_WART, CRATED_STICKY_RESIN, CRATED_RUBBER, CRATED_SCRAP, CRATED_UU_MATTER,
			CRATED_HONEY_COMB, CRATED_COCOA_COMB, CRATED_SIMMERING_COMB, CRATED_STRINGY_COMB, CRATED_FROZEN_COMB,
			CRATED_DRIPPING_COMB, CRATED_REFRACTORY_WAX, CRATED_PHOSPHOR, CRATED_ASH, CRATED_CHARCOAL,
			CRATED_GRAVEL, CRATED_COAL, CRATED_WHEAT_SEEDS, CRATED_OAK_SAPLING);

	private ForestryCrates() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, CRATE, CRATED_OAK_LOG, CRATED_COBBLESTONE, CRATED_DIRT, CRATED_STONE,
				CRATED_BRICKS, CRATED_CACTUS, CRATED_SAND, CRATED_OBSIDIAN, CRATED_NETHERRACK, CRATED_SOUL_SAND,
				CRATED_SANDSTONE, CRATED_BOG_EARTH, CRATED_HUMUS, CRATED_NETHER_BRICKS, CRATED_PEAT, CRATED_APATITE,
				CRATED_FORESTRY_FERTILIZER, CRATED_TIN_INGOT, CRATED_COPPER_INGOT, CRATED_BRONZE_INGOT, CRATED_WHEAT,
				CRATED_MYCELIUM, CRATED_MULCH, CRATED_SILVER_INGOT, CRATED_BRASS_INGOT, CRATED_NIKOLITE,
				CRATED_COOKIE, CRATED_BEESWAX, CRATED_POLLEN, CRATED_PROPOLIS, CRATED_HONEYDEW, CRATED_ROYAL_JELLY,
				CRATED_REDSTONE, CRATED_LAPIS_LAZULI, CRATED_SUGAR_CANE, CRATED_CLAY_BALL, CRATED_GLOWSTONE_DUST,
				CRATED_APPLE, CRATED_NETHER_WART, CRATED_STICKY_RESIN, CRATED_RUBBER, CRATED_SCRAP, CRATED_UU_MATTER,
				CRATED_HONEY_COMB, CRATED_COCOA_COMB, CRATED_SIMMERING_COMB, CRATED_STRINGY_COMB, CRATED_FROZEN_COMB,
				CRATED_DRIPPING_COMB, CRATED_REFRACTORY_WAX, CRATED_PHOSPHOR, CRATED_ASH, CRATED_CHARCOAL,
				CRATED_GRAVEL, CRATED_COAL, CRATED_WHEAT_SEEDS, CRATED_OAK_SAPLING);
	}
}
