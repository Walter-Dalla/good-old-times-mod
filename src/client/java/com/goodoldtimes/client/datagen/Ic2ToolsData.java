package com.goodoldtimes.client.datagen;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.Ic2Tools;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/**
 * Data of the IndustrialCraft 2 tools: models, recipes and the game's tool tags of the bronze
 * tools; called from {@link Ic2Data#addProviders}.
 */
final class Ic2ToolsData {
	private Ic2ToolsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.itemTag(ItemTags.PICKAXES, Ic2Tools.BRONZE_PICKAXE);
		CoreData.itemTag(ItemTags.AXES, Ic2Tools.BRONZE_AXE);
		CoreData.itemTag(ItemTags.SHOVELS, Ic2Tools.BRONZE_SHOVEL);
		CoreData.itemTag(ItemTags.SWORDS, Ic2Tools.BRONZE_SWORD);
		CoreData.itemTag(ItemTags.HOES, Ic2Tools.BRONZE_HOE);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/** Each tool is held like the game's tools, textured by {@code item/<id>}, whatever its charge. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (Item item : Ic2Tools.items()) {
				generators.generateFlatItem(item, ModelTemplates.FLAT_HANDHELD_ITEM);
			}
			for (Item item : Ic2Tools.bronzeTools()) {
				generators.generateFlatItem(item, ModelTemplates.FLAT_HANDHELD_ITEM);
			}
		}

		@Override
		public String getName() {
			return "IC2 tool models";
		}
	}

	/** The tool recipes of {@code docs/modpack/industrialcraft-2-ferramentas.md} § Receitas. */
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
					Ingredient iron = tag(Ic2MaterialsData.REFINED_IRON_INGOTS);
					Ingredient circuit = Ingredient.of(Ic2Materials.ELECTRONIC_CIRCUIT);
					Ingredient battery = Ingredient.of(Ic2ElectricItems.RE_BATTERY);
					electric(Ic2Tools.MINING_DRILL, " I /ICI/IBI", Map.of('I', iron, 'C', circuit, 'B', battery));
					electric(Ic2Tools.DIAMOND_DRILL, " D /DdD",
							Map.of('D', tag(ConventionalItemTags.DIAMOND_GEMS), 'd', Ingredient.of(Ic2Tools.MINING_DRILL)));
					electric(Ic2Tools.CHAINSAW, " II/ICI/BI ", Map.of('I', iron, 'C', circuit, 'B', battery));
					electric(Ic2Tools.ELECTRIC_HOE, "II / C / B ", Map.of('I', iron, 'C', circuit, 'B', battery));
					electric(Ic2Tools.ELECTRIC_TREETAP, "  W/ C /B  ", Map.of('W', Ingredient.of(Ic2Resources.TREETAP), 'C', circuit, 'B', battery));

					bronze(Ic2Tools.BRONZE_PICKAXE, RecipeCategory.TOOLS, "BBB", " S ", " S ");
					bronze(Ic2Tools.BRONZE_AXE, RecipeCategory.TOOLS, "BB", "SB", "S ");
					bronze(Ic2Tools.BRONZE_SHOVEL, RecipeCategory.TOOLS, "B", "S", "S");
					bronze(Ic2Tools.BRONZE_SWORD, RecipeCategory.COMBAT, "B", "B", "S");
					bronze(Ic2Tools.BRONZE_HOE, RecipeCategory.TOOLS, "BB", "S ", "S ");
				}

				/** An electric tool, born with the summed charge of the electric ingredients; unlocked by the electronic circuit. */
				private void electric(Item result, String rows, Map<Character, Ingredient> key) {
					ElectricRecipes.shaped(output, key(result), result, 1, rows, key, "has_electronic_circuit", has(Ic2Materials.ELECTRONIC_CIRCUIT));
				}

				/** Bronze ingots ({@code B}) and sticks ({@code S}) in {@code rows}. */
				private void bronze(Item result, RecipeCategory category, String... rows) {
					ShapedRecipeBuilder builder = shaped(category, result);
					for (String row : rows) {
						builder.pattern(row);
					}
					builder.define('B', CoreTags.BRONZE_INGOTS).define('S', Items.STICK)
							.unlockedBy("has_bronze_ingot", has(CoreTags.BRONZE_INGOTS)).save(output, key(result));
				}
			};
		}

		/** The recipe saved under its result's id. */
		private static ResourceKey<Recipe<?>> key(Item result) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(BuiltInRegistries.ITEM.getKey(result).getPath()));
		}

		@Override
		public String getName() {
			return "IC2 tool recipes";
		}
	}
}
