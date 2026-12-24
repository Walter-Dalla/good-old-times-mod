package com.goodoldtimes.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import com.mojang.serialization.MapCodec;

import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;
import net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/**
 * Registration of the IndustrialCraft 2 world resources: the rubber tree (wood, leaves, sapling),
 * the treetap, the sticky resin and its sheet, rubber, the rubber tree's feature type, and the
 * uranium ore and what it drops.
 * The ids are the 1.2.5 names; the creative tab lists the items in field order. Called from
 * {@link Ic2#register()}.
 */
public final class Ic2Resources {
	/** The rubber tree, {@code good-old-times:rubber_tree} in {@code worldgen/feature}: what the sapling grows. */
	public static final ResourceKey<Feature> RUBBER_TREE = ResourceKey.create(Registries.FEATURE, GoodOldTimes.id("rubber_tree"));
	/** The feature type of {@link RubberTreeFeature}, {@code good-old-times:rubber_tree}. */
	public static final MapCodec<RubberTreeFeature> RUBBER_TREE_TYPE = Registry.register(BuiltInRegistries.FEATURE_TYPE,
			GoodOldTimes.id("rubber_tree"), RubberTreeFeature.CODEC);

	/** Burn time of the rubber sapling in a furnace, in ticks (1.2.5's fuel handler). */
	public static final int SAPLING_BURN_TICKS = 80;

	/**
	 * Hardness 1 alone (the blast resistance follows it, as in 1.2.5), wood sound, an axe, any tier;
	 * catches fire from lava as the game's logs and stays put when a piston pushes it.
	 */
	public static final RubberWoodBlock RUBBER_WOOD = CoreBlocks.register("rubber_wood", RubberWoodBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.DIRT)
					.strength(1.0F)
					.sound(BlockSoundSets.WOOD)
					.ignitedByLava()
					.pushReaction(PushReaction.IMMOVEABLE),
			CoreBlocks.Tool.AXE, CoreBlocks.Tier.ANY);

	/** The game's leaves values (hardness 0.2, grass sound); a hoe mines them fast, shears too. */
	public static final RubberLeavesBlock RUBBER_LEAVES = CoreBlocks.register("rubber_leaves", RubberLeavesBlock::new,
			Blocks.leavesProperties(BlockSoundSets.GRASS), CoreBlocks.Tool.HOE, CoreBlocks.Tier.ANY);

	/** The sapling that grows {@link #RUBBER_TREE}, at the rhythm of 1.95b. */
	public static final RubberSaplingBlock RUBBER_SAPLING = CoreBlocks.register("rubber_sapling",
			properties -> new RubberSaplingBlock(new TreeGrower(WeightedList.of(RUBBER_TREE), WeightedList.of(), WeightedList.of(), RUBBER_TREE),
					properties),
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.PLANT)
					.noCollision()
					.randomTicks()
					.instabreak()
					.sound(BlockSoundSets.GRASS)
					.pushReaction(PushReaction.POPPED),
			CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);

	/** Burns in a furnace as long as the game's wooden blocks, as every wood block did in 1.2.5. */
	public static final BlockItem RUBBER_WOOD_ITEM = CoreItems.register("rubber_wood", properties -> new BlockItem(RUBBER_WOOD, properties),
			new Item.Properties().useBlockDescriptionPrefix().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final BlockItem RUBBER_LEAVES_ITEM = CoreItems.register("rubber_leaves", properties -> new BlockItem(RUBBER_LEAVES, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem RUBBER_SAPLING_ITEM = CoreItems.register("rubber_sapling",
			properties -> new BlockItem(RUBBER_SAPLING, properties),
			new Item.Properties().useBlockDescriptionPrefix().component(DataComponents.COOKING_FUEL, new CookingFuel(
					new ResolvableInt.Constant(SAPLING_BURN_TICKS),
					ResolvableFloat.fromKey(ContextFloatProviders.COOKING_DEFAULT_SPEED_MULTIPLIER))));

	/**
	 * The sheet the sticky resin lays: hardness 1.6, resistance 0.3 (1.2.5 set 0.5 after the
	 * hardness, stored x 3 and read / 5), sand sound, no tool; a piston breaks it. No item of its own.
	 */
	public static final ResinSheetBlock RESIN_SHEET = CoreBlocks.register("resin_sheet", ResinSheetBlock::new,
			BlockBehaviour.Properties.of()
					.strength(1.6F, 0.3F)
					.sound(BlockSoundSets.SAND)
					.noCollision()
					.noOcclusion()
					.pushReaction(PushReaction.POPPED),
			CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);

	/** The treetap: {@link TreetapItem#USES} uses, so a stack of one. */
	public static final TreetapItem TREETAP = CoreItems.register("treetap", TreetapItem::new, new Item.Properties().durability(TreetapItem.USES));
	/** Sticky resin, from the rubber tree's holes; lays a {@link #RESIN_SHEET}. */
	public static final ResinItem STICKY_RESIN = CoreItems.register("sticky_resin", ResinItem::new, new Item.Properties());
	/** Rubber, smelted from sticky resin. */
	public static final Item RUBBER = CoreItems.register("rubber", Item::new, new Item.Properties());

	/**
	 * Uranium ore: stone map colour, hardness 4, resistance 3.6 (1.2.5 set 6, stored x 3 and read /
	 * 5, as the tin ore's 5 became 3), an iron pickaxe or better, the bass drum under a note block.
	 * It drops {@link #URANIUM_DROP}, or itself with Silk Touch.
	 */
	public static final Block URANIUM_ORE = CoreBlocks.register("uranium_ore", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(4.0F, 3.6F), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.IRON);
	public static final BlockItem URANIUM_ORE_ITEM = CoreItems.register("uranium_ore", properties -> new BlockItem(URANIUM_ORE, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** What the uranium ore drops: an item named like the block, as in 1.2.5. */
	public static final Item URANIUM_DROP = CoreItems.register("uranium_drop", Item::new, new Item.Properties());

	/** Odds of the rubber wood, in the fire's terms: to catch fire and to burn away (1.95b). */
	private static final int WOOD_IGNITE_ODDS = 4;
	private static final int WOOD_BURN_ODDS = 20;
	/** The same for the rubber leaves. */
	private static final int LEAVES_IGNITE_ODDS = 30;
	private static final int LEAVES_BURN_ODDS = 20;

	private Ic2Resources() {
	}

	static void register() {
		FlammableBlockRegistry.getDefaultInstance().add(RUBBER_WOOD, WOOD_IGNITE_ODDS, WOOD_BURN_ODDS);
		FlammableBlockRegistry.getDefaultInstance().add(RUBBER_LEAVES, LEAVES_IGNITE_ODDS, LEAVES_BURN_ODDS);
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, RUBBER_WOOD_ITEM, RUBBER_LEAVES_ITEM, RUBBER_SAPLING_ITEM, TREETAP, STICKY_RESIN, RUBBER,
				URANIUM_ORE_ITEM, URANIUM_DROP);
	}
}
