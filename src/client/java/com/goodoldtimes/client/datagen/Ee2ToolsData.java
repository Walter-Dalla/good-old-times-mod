package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Tools;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of the tools of Equivalent Exchange 2: tags, recipes and models of {@link Ee2Tools}. */
final class Ee2ToolsData {
	private Ee2ToolsData() {
	}

	/** An item of the mod that another class registers. */
	private static Item modItem(String id) {
		return BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.itemTag(ItemTags.PICKAXES, Ee2Tools.DARK_MATTER_PICKAXE, Ee2Tools.RED_MATTER_PICKAXE);
		CoreData.itemTag(ItemTags.AXES, Ee2Tools.DARK_MATTER_AXE, Ee2Tools.RED_MATTER_AXE);
		CoreData.itemTag(ItemTags.SHOVELS, Ee2Tools.DARK_MATTER_SHOVEL, Ee2Tools.RED_MATTER_SHOVEL);
		CoreData.itemTag(ItemTags.HOES, Ee2Tools.DARK_MATTER_HOE, Ee2Tools.RED_MATTER_HOE);
		CoreData.itemTag(ItemTags.SWORDS, Ee2Tools.DARK_MATTER_SWORD, Ee2Tools.RED_MATTER_SWORD);
		pack.addProvider(Recipes::new);
		pack.addProvider(Models::new);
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
					shaped(RecipeCategory.TOOLS, Ee2Tools.DARK_MATTER_PICKAXE, 1).pattern("MMM").pattern(" D ").pattern(" D ")
							.define('M', modItem("dark_matter"))
							.define('D', Items.DIAMOND)
							.unlockedBy("has_dark_matter", has(modItem("dark_matter")))
							.save(output, key("dark_matter_pickaxe"));
					shaped(RecipeCategory.TOOLS, Ee2Tools.DARK_MATTER_AXE, 1).pattern("MM ").pattern("MD ").pattern(" D ")
							.define('M', modItem("dark_matter"))
							.define('D', Items.DIAMOND)
							.unlockedBy("has_dark_matter", has(modItem("dark_matter")))
							.save(output, key("dark_matter_axe"));
					shaped(RecipeCategory.TOOLS, Ee2Tools.DARK_MATTER_SHOVEL, 1).pattern(" M ").pattern(" D ").pattern(" D ")
							.define('M', modItem("dark_matter"))
							.define('D', Items.DIAMOND)
							.unlockedBy("has_dark_matter", has(modItem("dark_matter")))
							.save(output, key("dark_matter_shovel"));
					shaped(RecipeCategory.TOOLS, Ee2Tools.DARK_MATTER_HOE, 1).pattern("MM ").pattern(" D ").pattern(" D ")
							.define('M', modItem("dark_matter"))
							.define('D', Items.DIAMOND)
							.unlockedBy("has_dark_matter", has(modItem("dark_matter")))
							.save(output, key("dark_matter_hoe"));
					shaped(RecipeCategory.TOOLS, Ee2Tools.DARK_MATTER_SWORD, 1).pattern(" M ").pattern(" M ").pattern(" D ")
							.define('M', modItem("dark_matter"))
							.define('D', Items.DIAMOND)
							.unlockedBy("has_dark_matter", has(modItem("dark_matter")))
							.save(output, key("dark_matter_sword"));
					shaped(RecipeCategory.TOOLS, Ee2Tools.DARK_MATTER_SHEARS, 1).pattern(" M").pattern("D ")
							.define('M', modItem("dark_matter"))
							.define('D', Items.DIAMOND)
							.unlockedBy("has_dark_matter", has(modItem("dark_matter")))
							.save(output, key("dark_matter_shears"));
					shaped(RecipeCategory.TOOLS, Ee2Tools.DARK_MATTER_HAMMER, 1).pattern("MDM").pattern(" D ").pattern(" D ")
							.define('M', modItem("dark_matter"))
							.define('D', Items.DIAMOND)
							.unlockedBy("has_dark_matter", has(modItem("dark_matter")))
							.save(output, key("dark_matter_hammer"));
					shaped(RecipeCategory.TOOLS, Ee2Tools.RED_MATTER_PICKAXE, 1).pattern("MMM").pattern(" T ").pattern(" D ")
							.define('M', modItem("red_matter"))
							.define('T', Ee2Tools.DARK_MATTER_PICKAXE)
							.define('D', modItem("dark_matter"))
							.unlockedBy("has_red_matter", has(modItem("red_matter")))
							.save(output, key("red_matter_pickaxe"));
					shaped(RecipeCategory.TOOLS, Ee2Tools.RED_MATTER_AXE, 1).pattern("MM ").pattern("MT ").pattern(" D ")
							.define('M', modItem("red_matter"))
							.define('T', Ee2Tools.DARK_MATTER_AXE)
							.define('D', modItem("dark_matter"))
							.unlockedBy("has_red_matter", has(modItem("red_matter")))
							.save(output, key("red_matter_axe"));
					shaped(RecipeCategory.TOOLS, Ee2Tools.RED_MATTER_SHOVEL, 1).pattern(" M ").pattern(" T ").pattern(" D ")
							.define('M', modItem("red_matter"))
							.define('T', Ee2Tools.DARK_MATTER_SHOVEL)
							.define('D', modItem("dark_matter"))
							.unlockedBy("has_red_matter", has(modItem("red_matter")))
							.save(output, key("red_matter_shovel"));
					shaped(RecipeCategory.TOOLS, Ee2Tools.RED_MATTER_HOE, 1).pattern("MM ").pattern(" T ").pattern(" D ")
							.define('M', modItem("red_matter"))
							.define('T', Ee2Tools.DARK_MATTER_HOE)
							.define('D', modItem("dark_matter"))
							.unlockedBy("has_red_matter", has(modItem("red_matter")))
							.save(output, key("red_matter_hoe"));
					shaped(RecipeCategory.TOOLS, Ee2Tools.RED_MATTER_SWORD, 1).pattern(" M ").pattern(" M ").pattern(" T ")
							.define('M', modItem("red_matter"))
							.define('T', Ee2Tools.DARK_MATTER_SWORD)
							.unlockedBy("has_red_matter", has(modItem("red_matter")))
							.save(output, key("red_matter_sword"));
					shaped(RecipeCategory.TOOLS, Ee2Tools.RED_MATTER_SHEARS, 1).pattern(" M").pattern("T ")
							.define('M', modItem("red_matter"))
							.define('T', Ee2Tools.DARK_MATTER_SHEARS)
							.unlockedBy("has_red_matter", has(modItem("red_matter")))
							.save(output, key("red_matter_shears"));
					shaped(RecipeCategory.TOOLS, Ee2Tools.RED_MATTER_HAMMER, 1).pattern("MDM").pattern(" T ").pattern(" D ")
							.define('M', modItem("red_matter"))
							.define('T', Ee2Tools.DARK_MATTER_HAMMER)
							.define('D', modItem("dark_matter"))
							.unlockedBy("has_red_matter", has(modItem("red_matter")))
							.save(output, key("red_matter_hammer"));
					shapeless(RecipeCategory.TOOLS, Ee2Tools.RED_KATAR, 1)
							.requires(Ee2Tools.RED_MATTER_SHEARS)
							.requires(Ee2Tools.RED_MATTER_AXE)
							.requires(Ee2Tools.RED_MATTER_SWORD)
							.requires(Ee2Tools.RED_MATTER_HOE)
							.requires(modItem("red_matter"))
							.requires(modItem("red_matter"))
							.requires(modItem("red_matter"))
							.requires(modItem("red_matter"))
							.requires(modItem("red_matter"))
							.unlockedBy("has_red_matter_shears", has(Ee2Tools.RED_MATTER_SHEARS))
							.save(output, key("red_katar"));
					shapeless(RecipeCategory.TOOLS, Ee2Tools.RED_MORNING_STAR, 1)
							.requires(Ee2Tools.RED_MATTER_HAMMER)
							.requires(Ee2Tools.RED_MATTER_PICKAXE)
							.requires(Ee2Tools.RED_MATTER_SHOVEL)
							.requires(modItem("red_matter"))
							.requires(modItem("red_matter"))
							.requires(modItem("red_matter"))
							.requires(modItem("red_matter"))
							.requires(modItem("red_matter"))
							.requires(modItem("red_matter"))
							.unlockedBy("has_red_matter_hammer", has(Ee2Tools.RED_MATTER_HAMMER))
							.save(output, key("red_morning_star"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "the tools of Equivalent Exchange 2 recipes";
		}
	}

	/** The dark axe alone is held flat, like an ordinary item: the original does not count it among its tools. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(Ee2Tools.DARK_MATTER_AXE, ModelTemplates.FLAT_ITEM);
			for (Item item : List.of(Ee2Tools.DARK_MATTER_PICKAXE, Ee2Tools.DARK_MATTER_SHOVEL, Ee2Tools.DARK_MATTER_HOE, Ee2Tools.DARK_MATTER_SWORD,
					Ee2Tools.DARK_MATTER_SHEARS, Ee2Tools.DARK_MATTER_HAMMER, Ee2Tools.RED_MATTER_PICKAXE, Ee2Tools.RED_MATTER_AXE,
					Ee2Tools.RED_MATTER_SHOVEL, Ee2Tools.RED_MATTER_HOE, Ee2Tools.RED_MATTER_SWORD, Ee2Tools.RED_MATTER_SHEARS,
					Ee2Tools.RED_MATTER_HAMMER, Ee2Tools.RED_KATAR, Ee2Tools.RED_MORNING_STAR)) {
				generators.generateFlatItem(item, ModelTemplates.FLAT_HANDHELD_ITEM);
			}
		}

		@Override
		public String getName() {
			return "the tools of Equivalent Exchange 2 models";
		}
	}
}
