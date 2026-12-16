package com.goodoldtimes.redpower;

import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.InvertedLootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.LootPredicates;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** Registration of the RedPower 2 plants: the indigo flower and its dye, flax and its seeds,
 * which short grass and fern drop. Called from {@link RedPower#register()}. */
public final class RedPowerPlants {
	/** How long the stew of the indigo flower lets one jump higher, in seconds: the cornflower's. */
	private static final float STEW_SECONDS = 5.0F;
	/** Short grass and fern drop flax seeds on one chance in this many. */
	private static final int GRASS_SEEDS_CHANCE = 24;

	/** A flower of the game, with the stew effect of the cornflower; centred in its block, as every flower of 1.2.5. */
	public static final FlowerBlock INDIGO_FLOWER = CoreBlocks.register("indigo_flower",
			properties -> new FlowerBlock(MobEffects.JUMP_BOOST, STEW_SECONDS, properties), plant(), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final BlockItem INDIGO_FLOWER_ITEM = CoreItems.register("indigo_flower",
			properties -> new BlockItem(INDIGO_FLOWER, properties), new Item.Properties().useBlockDescriptionPrefix());
	/** A blue dye; the sheep it dyes also asks for the item tag of the wool dyes. */
	public static final Item INDIGO_DYE = CoreItems.register("indigo_dye", Item::new,
			new Item.Properties().component(DataComponents.DYE, DyeColor.BLUE));

	/** Flax has no item of its own: {@link #FLAX_SEEDS} plants it, and its drops are computed by the block. */
	public static final FlaxBlock FLAX = CoreBlocks.register("flax", FlaxBlock::new, plant().randomTicks().noLootTable(),
			CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final FlaxSeedsItem FLAX_SEEDS = CoreItems.register("flax_seeds", FlaxSeedsItem::new, new Item.Properties());

	private RedPowerPlants() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_WORLD, INDIGO_FLOWER_ITEM, FLAX_SEEDS);
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_CORE, INDIGO_DYE);
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (source.isBuiltin() && (isLootOf(Blocks.SHORT_GRASS, key) || isLootOf(Blocks.FERN, key))) {
				table.withPool(grassSeeds(registries));
			}
		});
	}

	private static boolean isLootOf(Block block, ResourceKey<LootTable> key) {
		return block.getLootTable().filter(key::equals).isPresent();
	}

	/** A pool apart from the game's, with the condition of its wheat seeds: nothing when the plant is cut with shears. */
	private static LootPool.Builder grassSeeds(HolderLookup.Provider registries) {
		return LootPool.lootPool()
				.setRolls(ContextIntProviders.exactly(1))
				.when(InvertedLootItemCondition.invert(registries.lookupOrThrow(Registries.PREDICATE).getOrThrow(LootPredicates.TOOL_CAN_SHEAR)))
				.when(LootItemRandomChanceCondition.randomChance(1.0F / GRASS_SEEDS_CHANCE))
				.add(LootItem.lootTableItem(FLAX_SEEDS));
	}

	/** Broken at once, nothing collides with it, grass sound; a piston breaks it. */
	private static BlockBehaviour.Properties plant() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.PLANT)
				.noCollision()
				.instabreak()
				.sound(BlockSoundSets.GRASS)
				.pushReaction(PushReaction.POPPED);
	}
}
