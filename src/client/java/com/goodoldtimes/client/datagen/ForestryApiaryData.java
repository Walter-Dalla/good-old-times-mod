package com.goodoldtimes.client.datagen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.forestry.HabitatLocatorScreen;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.forestry.CarpenterRecipe;
import com.goodoldtimes.forestry.ForestryApiary;
import com.goodoldtimes.forestry.ForestryItems;
import com.goodoldtimes.forestry.ForestryRecipes;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.renderer.item.RangeSelectItemModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.material.Fluids;

/** Data of Forestry's apiary. Called from {@link ForestryData#addProviders}. */
final class ForestryApiaryData {
	private ForestryApiaryData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/** The apiary drops itself. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(ForestryApiary.APIARY);
		}

		@Override
		public String getName() {
			return "Forestry apiary loot";
		}
	}

	/** The apiary's models, by {@link ForestryBottlingData#machineModels}, and those of the tools. */
	static final class Models extends FabricModelProvider {
		/** The directions tools/textures/forestry.py draws the locator's needle in. */
		private static final int NEEDLES = 32;

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			ForestryBottlingData.machineModels(generators, ForestryApiary.APIARY, ForestryApiary.APIARY_ID);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(ForestryApiary.BEEALYZER, ModelTemplates.FLAT_ITEM);
			habitatLocator(generators);
		}

		/** The dish with one of the drawn needles over it, each for the directions nearest to its own. */
		private static void habitatLocator(ItemModelGenerators generators) {
			List<RangeSelectItemModel.Entry> needles = new ArrayList<>();
			for (int frame = 0; frame < NEEDLES; frame++) {
				String suffix = String.format(Locale.ROOT, "_%02d", frame);
				Identifier model = ModelTemplates.TWO_LAYERED_ITEM.create(GoodOldTimes.id("item/" + ForestryApiary.HABITAT_LOCATOR_ID + suffix),
						TextureMapping.layered(texture(""), texture("_needle" + suffix)), generators.modelOutput);
				needles.add(ItemModelUtils.override(ItemModelUtils.plainModel(model), frame == 0 ? 0.0F : frame - 0.5F));
			}
			// past the last needle the first one is again the nearest
			needles.add(ItemModelUtils.override(needles.getFirst().model(), NEEDLES - 0.5F));
			generators.itemModelOutput.accept(ForestryApiary.HABITAT_LOCATOR,
					ItemModelUtils.rangeSelect(new HabitatLocatorScreen.Needle(), NEEDLES, needles));
		}

		private static Material texture(String suffix) {
			return new Material(GoodOldTimes.id("item/" + ForestryApiary.HABITAT_LOCATOR_ID + suffix));
		}

		@Override
		public String getName() {
			return "Forestry apiary models";
		}
	}

	/**
	 * The apiary: a sturdy machine in the middle, glass on its four sides and tin gears in the corners. The
	 * beealyzer comes from the carpenter, with two buckets of water and no box. The habitat locator is four bronze
	 * ingots around a redstone dust.
	 */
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
					shaped(RecipeCategory.MISC, ForestryApiary.APIARY_ITEM).pattern("X#X").pattern("#Y#").pattern("X#X")
							.define('#', Items.GLASS).define('X', ForestryData.TIN_GEARS).define('Y', ForestryItems.STURDY_MACHINE)
							.unlockedBy("has_sturdy_machine", has(ForestryItems.STURDY_MACHINE))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(ForestryApiary.APIARY_ID)));
					shaped(RecipeCategory.TOOLS, ForestryApiary.HABITAT_LOCATOR).pattern(" X ").pattern("X#X").pattern(" X ")
							.define('X', CoreTags.BRONZE_INGOTS).define('#', Items.REDSTONE)
							.unlockedBy("has_bronze_ingot", has(CoreTags.BRONZE_INGOTS))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(ForestryApiary.HABITAT_LOCATOR_ID)));
					Map<Character, Ingredient> key = Map.of('X', tag(CoreTags.TIN_INGOTS), '#', Ingredient.of(Items.GLASS_PANE),
							'R', Ingredient.of(Items.REDSTONE), 'D', Ingredient.of(Items.DIAMOND));
					output.accept(ResourceKey.create(Registries.RECIPE,
							GoodOldTimes.id(CarpenterRecipe.ID.getPath() + "/" + ForestryApiary.BEEALYZER_ID)),
							new CarpenterRecipe(100, Optional.of(new ForestryRecipes.FluidAmount(Fluids.WATER, 2000)), Optional.empty(),
									ShapedRecipePattern.of(key, "X#X", "X#X", "RDR"), new ItemStackTemplate(ForestryApiary.BEEALYZER)), null);
				}
			};
		}

		@Override
		public String getName() {
			return "Forestry apiary recipes";
		}
	}
}
