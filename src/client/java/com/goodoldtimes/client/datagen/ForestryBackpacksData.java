package com.goodoldtimes.client.datagen;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.forestry.BackpackItem;
import com.goodoldtimes.forestry.BackpackItem.Kind;
import com.goodoldtimes.forestry.ForestryBackpacks;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.storage.BackpackRule.Mode;
import com.goodoldtimes.ic2.Ic2Resources;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.SelectItemModel;
import net.minecraft.client.renderer.item.properties.select.ComponentContents;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of Forestry backpacks: what each one stores, the models and the recipes of {@link ForestryBackpacks}. */
final class ForestryBackpacksData {
	private ForestryBackpacksData() {
	}

	private static TagKey<Item> itemTag(String id) {
		return TagKey.create(Registries.ITEM, Identifier.parse(id));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		tags();
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
		pack.addProvider(MachineRecipes::new);
	}

	/**
	 * What each backpack stores: the original's list, each item under the names it has today, and for the miner
	 * and the forester also the families of today. The table is in {@code docs/modpack/forestry-mochilas.md}.
	 */
	private static void tags() {
		CoreData.itemTag(Kind.MINER.accepted(), Items.OBSIDIAN, Items.COAL_ORE, Items.COAL, Items.DIAMOND_ORE, Items.DIAMOND, Items.GOLD_ORE,
				Items.GOLD_INGOT, Items.IRON_ORE, Items.IRON_INGOT, Items.LAPIS_ORE, Items.REDSTONE_ORE, Items.REDSTONE, Items.LAPIS_LAZULI,
				Items.GLOWSTONE_DUST, Items.COPPER_INGOT, CoreItems.TIN_INGOT, CoreItems.BRONZE_INGOT, Ic2Resources.URANIUM_DROP);
		CoreData.itemTagsIn(Kind.MINER.accepted(), List.of(ConventionalItemTags.ORES, ConventionalItemTags.GEMS, ConventionalItemTags.INGOTS,
				ConventionalItemTags.RAW_MATERIALS, itemTag("c:ores/apatite"), itemTag("c:gems/apatite")));
		CoreData.itemTag(Kind.DIGGER.accepted(), Items.DIRT, Items.COBBLESTONE, Items.SAND, Items.SANDSTONE, Items.GRAVEL, Items.FLINT,
				Items.NETHERRACK, Items.CLAY_BALL, Items.SOUL_SAND);
		CoreData.itemTag(Kind.FORESTER.accepted(), Items.RED_MUSHROOM, Items.BROWN_MUSHROOM, Items.WHEAT_SEEDS, Items.CACTUS, Items.DEAD_BUSH,
				Items.SHORT_GRASS, Items.FERN, Items.VINE, Items.APPLE, Items.GOLDEN_APPLE, Ic2Resources.RUBBER_SAPLING, Ic2Resources.RUBBER_LEAVES);
		CoreData.itemTagsIn(Kind.FORESTER.accepted(), List.of(ItemTags.LOGS, ItemTags.SAPLINGS, ItemTags.LEAVES, itemTag("minecraft:small_flowers")));
		CoreData.itemTag(Kind.HUNTER.accepted(), Items.FEATHER, Items.GUNPOWDER, Items.BLAZE_POWDER, Items.BLAZE_ROD, Items.BONE, Items.STRING,
				Items.ROTTEN_FLESH, Items.GHAST_TEAR, Items.GOLD_NUGGET, Items.ARROW, Items.PORKCHOP, Items.BEEF, Items.CHICKEN, Items.LEATHER,
				Items.EGG, Items.BROWN_EGG, Items.BLUE_EGG, Items.ENDER_PEARL, Items.SPIDER_EYE, Items.SLIME_BALL, Items.INK_SAC);
		CoreData.itemTagsIn(Kind.HUNTER.accepted(), List.of(ItemTags.WOOL));
		CoreData.itemTagsIn(Kind.ADVENTURER.accepted(), List.of());
		CoreData.itemTag(Kind.BUILDER.accepted(), Items.TORCH, Items.STONE_BRICKS, Items.MOSSY_STONE_BRICKS, Items.CRACKED_STONE_BRICKS,
				Items.CHISELED_STONE_BRICKS, Items.STONE, Items.BRICKS, Items.OAK_PLANKS, Items.SPRUCE_PLANKS, Items.BIRCH_PLANKS, Items.JUNGLE_PLANKS,
				Items.NETHER_BRICKS, Items.NETHER_BRICK_FENCE, Items.STONE_SLAB, Items.SMOOTH_STONE_SLAB, Items.COBBLESTONE_STAIRS, Items.OAK_STAIRS,
				Items.SPRUCE_STAIRS, Items.BIRCH_STAIRS, Items.JUNGLE_STAIRS, Items.BRICK_STAIRS, Items.NETHER_BRICK_STAIRS, Items.STONE_BRICK_STAIRS,
				Items.GLASS, Items.GLASS_PANE, Items.OAK_FENCE, Items.SPRUCE_FENCE, Items.BIRCH_FENCE, Items.JUNGLE_FENCE, Items.OAK_FENCE_GATE,
				Items.SPRUCE_FENCE_GATE, Items.BIRCH_FENCE_GATE, Items.JUNGLE_FENCE_GATE, Items.IRON_BARS);
		CoreData.itemTagsIn(Kind.APIARIST.accepted(), List.of(ForestryBees.BEES));
	}

	/**
	 * Two layers: the cloth in the colour of the kind, under the straps of the tier. Both change with the
	 * mode, so each tier has one model for each mode and the item picks it by its component.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			Map<String, Map<Mode, Identifier>> tiers = new HashMap<>();
			for (BackpackItem backpack : ForestryBackpacks.ALL) {
				Map<Mode, Identifier> models = tiers.computeIfAbsent(tier(backpack), tier -> models(generators, tier));
				List<SelectItemModel.SwitchCase<Mode>> cases = new ArrayList<>();
				models.forEach((mode, model) -> cases.add(ItemModelUtils.when(mode, tinted(backpack, model))));
				generators.itemModelOutput.accept(backpack, ItemModelUtils.select(new ComponentContents<>(ForestryBackpacks.MODE),
						tinted(backpack, models.get(Mode.NORMAL)), cases));
			}
		}

		private static String tier(BackpackItem backpack) {
			return switch (backpack.slots()) {
				case BackpackItem.TIER_1_SLOTS -> "t1";
				case BackpackItem.TIER_2_SLOTS -> "t2";
				default -> "apiarist";
			};
		}

		private static Map<Mode, Identifier> models(ItemModelGenerators generators, String tier) {
			Map<Mode, Identifier> models = new EnumMap<>(Mode.class);
			for (Mode mode : Mode.values()) {
				String suffix = "_" + ForestryBackpacks.id(mode);
				Identifier straps = GoodOldTimes.id("item/backpack_" + tier + suffix);
				models.put(mode, ModelTemplates.TWO_LAYERED_ITEM.create(straps, TextureMapping.layered(
						new Material(GoodOldTimes.id("item/backpack_base" + suffix)), new Material(straps)), generators.modelOutput));
			}
			return models;
		}

		private static ItemModel.Unbaked tinted(BackpackItem backpack, Identifier model) {
			return ItemModelUtils.tintedModel(model, ItemModelUtils.constantTint(ARGB.opaque(backpack.kind().colour())));
		}

		@Override
		public String getName() {
			return "Forestry backpacks models";
		}
	}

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
					shaped(RecipeCategory.TOOLS, ForestryBackpacks.MINER_BACKPACK, 1).pattern("SWS").pattern("KCK").pattern("SWS")
							.define('S', Items.STRING)
							.define('W', itemTag("minecraft:wool"))
							.define('K', Items.IRON_INGOT)
							.define('C', Items.CHEST)
							.unlockedBy("has_string", has(Items.STRING))
							.save(output, key("miner_backpack"));
					shaped(RecipeCategory.TOOLS, ForestryBackpacks.DIGGER_BACKPACK, 1).pattern("SWS").pattern("KCK").pattern("SWS")
							.define('S', Items.STRING)
							.define('W', itemTag("minecraft:wool"))
							.define('K', Items.STONE)
							.define('C', Items.CHEST)
							.unlockedBy("has_string", has(Items.STRING))
							.save(output, key("digger_backpack"));
					shaped(RecipeCategory.TOOLS, ForestryBackpacks.FORESTER_BACKPACK, 1).pattern("SWS").pattern("KCK").pattern("SWS")
							.define('S', Items.STRING)
							.define('W', itemTag("minecraft:wool"))
							.define('K', itemTag("minecraft:logs"))
							.define('C', Items.CHEST)
							.unlockedBy("has_string", has(Items.STRING))
							.save(output, key("forester_backpack"));
					shaped(RecipeCategory.TOOLS, ForestryBackpacks.HUNTER_BACKPACK, 1).pattern("SWS").pattern("KCK").pattern("SWS")
							.define('S', Items.STRING)
							.define('W', itemTag("minecraft:wool"))
							.define('K', Items.FEATHER)
							.define('C', Items.CHEST)
							.unlockedBy("has_string", has(Items.STRING))
							.save(output, key("hunter_backpack"));
					shaped(RecipeCategory.TOOLS, ForestryBackpacks.ADVENTURER_BACKPACK, 1).pattern("SWS").pattern("KCK").pattern("SWS")
							.define('S', Items.STRING)
							.define('W', itemTag("minecraft:wool"))
							.define('K', Items.BONE)
							.define('C', Items.CHEST)
							.unlockedBy("has_string", has(Items.STRING))
							.save(output, key("adventurer_backpack"));
					shaped(RecipeCategory.TOOLS, ForestryBackpacks.BUILDER_BACKPACK, 1).pattern("SWS").pattern("KCK").pattern("SWS")
							.define('S', Items.STRING)
							.define('W', itemTag("minecraft:wool"))
							.define('K', Items.CLAY_BALL)
							.define('C', Items.CHEST)
							.unlockedBy("has_string", has(Items.STRING))
							.save(output, key("builder_backpack"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Forestry backpacks recipes";
		}
	}

	static final class MachineRecipes extends FabricRecipeProvider {
		MachineRecipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					TableRecipes.accept(output, registries, "forestry_carpenter", "woven_miner_backpack",
							"{\"pattern\": [\"SDS\", \"SBS\", \"SSS\"], \"key\": {\"S\": \"good-old-times:woven_silk\", \"D\": \"minecraft:diamond\", \"B\": \"good-old-times:miner_backpack\"}, \"result\": {\"id\": \"good-old-times:woven_miner_backpack\"}, \"fluid\": \"minecraft:water\", \"amount\": 1000, \"time\": 200}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "woven_digger_backpack",
							"{\"pattern\": [\"SDS\", \"SBS\", \"SSS\"], \"key\": {\"S\": \"good-old-times:woven_silk\", \"D\": \"minecraft:diamond\", \"B\": \"good-old-times:digger_backpack\"}, \"result\": {\"id\": \"good-old-times:woven_digger_backpack\"}, \"fluid\": \"minecraft:water\", \"amount\": 1000, \"time\": 200}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "woven_forester_backpack",
							"{\"pattern\": [\"SDS\", \"SBS\", \"SSS\"], \"key\": {\"S\": \"good-old-times:woven_silk\", \"D\": \"minecraft:diamond\", \"B\": \"good-old-times:forester_backpack\"}, \"result\": {\"id\": \"good-old-times:woven_forester_backpack\"}, \"fluid\": \"minecraft:water\", \"amount\": 1000, \"time\": 200}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "woven_hunter_backpack",
							"{\"pattern\": [\"SDS\", \"SBS\", \"SSS\"], \"key\": {\"S\": \"good-old-times:woven_silk\", \"D\": \"minecraft:diamond\", \"B\": \"good-old-times:hunter_backpack\"}, \"result\": {\"id\": \"good-old-times:woven_hunter_backpack\"}, \"fluid\": \"minecraft:water\", \"amount\": 1000, \"time\": 200}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "woven_adventurer_backpack",
							"{\"pattern\": [\"SDS\", \"SBS\", \"SSS\"], \"key\": {\"S\": \"good-old-times:woven_silk\", \"D\": \"minecraft:diamond\", \"B\": \"good-old-times:adventurer_backpack\"}, \"result\": {\"id\": \"good-old-times:woven_adventurer_backpack\"}, \"fluid\": \"minecraft:water\", \"amount\": 1000, \"time\": 200}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "woven_builder_backpack",
							"{\"pattern\": [\"SDS\", \"SBS\", \"SSS\"], \"key\": {\"S\": \"good-old-times:woven_silk\", \"D\": \"minecraft:diamond\", \"B\": \"good-old-times:builder_backpack\"}, \"result\": {\"id\": \"good-old-times:woven_builder_backpack\"}, \"fluid\": \"minecraft:water\", \"amount\": 1000, \"time\": 200}");
				}
			};
		}

		@Override
		public String getName() {
			return "Forestry backpacks machine recipes";
		}
	}
}
