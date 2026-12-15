package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.redpower.RedPowerOres;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** Data of RedPower 2's ores, added from {@link RedPowerData}. */
final class RedPowerOresData {
	private static final TagKey<Item> RUBY_GEMS = itemTag("gems/ruby");
	private static final TagKey<Item> SAPPHIRE_GEMS = itemTag("gems/sapphire");

	private RedPowerOresData() {
	}

	/** Queues into {@link CoreData}; called only from its static initializer, through {@link RedPowerData#worldgen}. */
	static void worldgen() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		ore("ruby", RedPowerOres.RUBY_ORE);
		ore("sapphire", RedPowerOres.SAPPHIRE_ORE);
		ore("silver", RedPowerOres.SILVER_ORE);
		ore("tungsten", RedPowerOres.TUNGSTEN_ORE);
		ore("nikolite", RedPowerOres.NIKOLITE_ORE);
		gem(RUBY_GEMS, RedPowerOres.RUBY);
		gem(SAPPHIRE_GEMS, RedPowerOres.SAPPHIRE);
		storageBlock("ruby", RedPowerOres.RUBY_BLOCK);
		storageBlock("sapphire", RedPowerOres.SAPPHIRE_BLOCK);
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/** {@code c:ores} and {@code c:ores/<material>} on both sides, and the ores lying in stone. */
	private static void ore(String material, Block block) {
		CoreData.itemTag(itemTag("ores/" + material), block);
		CoreData.itemTag(ConventionalItemTags.ORES, block);
		CoreData.blockTag(blockTag("ores/" + material), block);
		CoreData.blockTag(ConventionalBlockTags.ORES, block);
		CoreData.blockTag(ConventionalBlockTags.ORES_IN_GROUND_STONE, block);
	}

	private static void gem(TagKey<Item> tag, Item gem) {
		CoreData.itemTag(tag, gem);
		CoreData.itemTag(ConventionalItemTags.GEMS, gem);
	}

	/** {@code c:storage_blocks} and {@code c:storage_blocks/<material>} on both sides. */
	private static void storageBlock(String material, Block block) {
		CoreData.itemTag(itemTag("storage_blocks/" + material), block);
		CoreData.itemTag(ConventionalItemTags.STORAGE_BLOCKS, block);
		CoreData.blockTag(blockTag("storage_blocks/" + material), block);
		CoreData.blockTag(ConventionalBlockTags.STORAGE_BLOCKS, block);
	}

	private static TagKey<Item> itemTag(String path) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
	}

	private static TagKey<Block> blockTag(String path) {
		return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", path));
	}

	/** The silver ore to the core's ingot (furnace and blast furnace); nine gems to a block and back. */
	static final class Recipes extends FabricRecipeProvider {
		Recipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					Ingredient ore = Ingredient.of(RedPowerOres.SILVER_ORE_ITEM);
					SimpleCookingRecipeBuilder.smelting(ore, RecipeCategory.MISC, CookingBookCategory.MISC, CoreItems.SILVER_INGOT, 0.7F, 200)
							.unlockedBy("has_silver_ore", has(RedPowerOres.SILVER_ORE_ITEM))
							.save(output, key("silver_ingot_from_smelting_silver_ore"));
					SimpleCookingRecipeBuilder.blasting(ore, RecipeCategory.MISC, CookingBookCategory.MISC, CoreItems.SILVER_INGOT, 0.7F, 100)
							.unlockedBy("has_silver_ore", has(RedPowerOres.SILVER_ORE_ITEM))
							.save(output, key("silver_ingot_from_blasting_silver_ore"));
					gemBlock("ruby", RUBY_GEMS, RedPowerOres.RUBY, RedPowerOres.RUBY_BLOCK_ITEM);
					gemBlock("sapphire", SAPPHIRE_GEMS, RedPowerOres.SAPPHIRE, RedPowerOres.SAPPHIRE_BLOCK_ITEM);
				}

				private void gemBlock(String id, TagKey<Item> gems, ItemLike gem, ItemLike block) {
					shaped(RecipeCategory.BUILDING_BLOCKS, block)
							.pattern("###").pattern("###").pattern("###")
							.define('#', gems)
							.unlockedBy("has_" + id, has(gems))
							.save(output, key(id + "_block"));
					shapeless(RecipeCategory.MISC, gem, 9)
							.requires(block)
							.unlockedBy("has_" + id + "_block", has(block))
							.save(output, key(id + "_from_" + id + "_block"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "RedPower ores recipes";
		}
	}

	/** The gem ores drop one gem with the game's ore bonus, the nikolite ore 4 or 5 and up to the Fortune level more. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			add(RedPowerOres.RUBY_ORE, createOreDrop(RedPowerOres.RUBY_ORE, RedPowerOres.RUBY));
			add(RedPowerOres.SAPPHIRE_ORE, createOreDrop(RedPowerOres.SAPPHIRE_ORE, RedPowerOres.SAPPHIRE));
			dropSelf(RedPowerOres.SILVER_ORE);
			dropSelf(RedPowerOres.TUNGSTEN_ORE);
			add(RedPowerOres.NIKOLITE_ORE, createSilkTouchDispatchTable(RedPowerOres.NIKOLITE_ORE,
					applyExplosionDecay(RedPowerOres.NIKOLITE_ORE, LootItem.lootTableItem(RedPowerOres.NIKOLITE)
							.apply(SetItemCountFunction.setCount(ContextIntProviders.between(4, 5)))
							.apply(ApplyBonusCount.addUniformBonusCount(enchantments.getOrThrow(Enchantments.FORTUNE))))));
			dropSelf(RedPowerOres.RUBY_BLOCK);
			dropSelf(RedPowerOres.SAPPHIRE_BLOCK);
		}

		@Override
		public String getName() {
			return "RedPower ores loot";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialCube(RedPowerOres.RUBY_ORE);
			generators.createTrivialCube(RedPowerOres.SAPPHIRE_ORE);
			generators.createTrivialCube(RedPowerOres.SILVER_ORE);
			generators.createTrivialCube(RedPowerOres.TUNGSTEN_ORE);
			generators.createTrivialCube(RedPowerOres.NIKOLITE_ORE);
			generators.createTrivialCube(RedPowerOres.RUBY_BLOCK);
			generators.createTrivialCube(RedPowerOres.SAPPHIRE_BLOCK);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(RedPowerOres.RUBY, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerOres.SAPPHIRE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerOres.NIKOLITE, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "RedPower ores models";
		}
	}
}
