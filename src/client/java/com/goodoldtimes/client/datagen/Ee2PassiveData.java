package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Passive;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.recipe.v1.ingredient.DefaultCustomIngredients;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.properties.select.ComponentContents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/** Data of Equivalent Exchange 2 passive items: tags, recipes, loot and models of the plain blocks and items of {@link Ee2Passive}. */
final class Ee2PassiveData {
	private Ee2PassiveData() {
	}

	/** An item of the mod that another class registers. */
	private static Item modItem(String id) {
		return BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
	}

	/** The item while it is not active, whatever else it carries: a gem that is off still remembers what it makes. */
	private static Ingredient switchedOff(Item item) {
		return DefaultCustomIngredients.difference(Ingredient.of(item),
				DefaultCustomIngredients.components(Ingredient.of(item), components -> components.set(Ee2Components.ACTIVE, true)));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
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
					shaped(RecipeCategory.MISC, Ee2Passive.TALISMAN_OF_REPAIR, 1).pattern("LMH").pattern("SPS").pattern("HML")
							.define('L', modItem("low_covalence_dust"))
							.define('M', modItem("medium_covalence_dust"))
							.define('H', modItem("high_covalence_dust"))
							.define('S', Items.STRING)
							.define('P', Items.PAPER)
							.unlockedBy("has_low_covalence_dust", has(modItem("low_covalence_dust")))
							.save(output, key("talisman_of_repair"));
					shaped(RecipeCategory.MISC, Ee2Passive.TALISMAN_OF_REPAIR, 1).pattern("HML").pattern("SPS").pattern("LMH")
							.define('L', modItem("low_covalence_dust"))
							.define('M', modItem("medium_covalence_dust"))
							.define('H', modItem("high_covalence_dust"))
							.define('S', Items.STRING)
							.define('P', Items.PAPER)
							.unlockedBy("has_low_covalence_dust", has(modItem("low_covalence_dust")))
							.save(output, key("talisman_of_repair_mirrored"));
					shaped(RecipeCategory.MISC, Ee2Passive.GEM_OF_ETERNAL_DENSITY, 1).pattern("DOD").pattern("MDM").pattern("DOD")
							.define('D', Items.DIAMOND)
							.define('O', Items.OBSIDIAN)
							.define('M', modItem("dark_matter"))
							.unlockedBy("has_diamond", has(Items.DIAMOND))
							.save(output, key("gem_of_eternal_density"));
					shaped(RecipeCategory.MISC, Ee2Passive.GEM_OF_ETERNAL_DENSITY, 1).pattern("DMD").pattern("ODO").pattern("DMD")
							.define('D', Items.DIAMOND)
							.define('O', Items.OBSIDIAN)
							.define('M', modItem("dark_matter"))
							.unlockedBy("has_diamond", has(Items.DIAMOND))
							.save(output, key("gem_of_eternal_density_turned"));
					shaped(RecipeCategory.MISC, Ee2Passive.BLACK_HOLE_BAND, 1).pattern("SSS").pattern("MBM").pattern("SSS")
							.define('S', Items.STRING)
							.define('M', modItem("dark_matter"))
							.define('B', modItem("iron_band"))
							.unlockedBy("has_string", has(Items.STRING))
							.save(output, key("black_hole_band"));
					shapeless(RecipeCategory.MISC, Ee2Passive.VOID_RING, 1)
							.requires(switchedOff(Ee2Passive.BLACK_HOLE_BAND))
							.requires(switchedOff(Ee2Passive.GEM_OF_ETERNAL_DENSITY))
							.requires(modItem("red_matter"))
							.requires(modItem("red_matter"))
							.unlockedBy("has_black_hole_band", has(Ee2Passive.BLACK_HOLE_BAND))
							.save(output, key("void_ring"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 passive items recipes";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(Ee2Passive.TALISMAN_OF_REPAIR, ModelTemplates.FLAT_ITEM);
			switched(generators, Ee2Passive.GEM_OF_ETERNAL_DENSITY);
			switched(generators, Ee2Passive.BLACK_HOLE_BAND);
			switched(generators, Ee2Passive.VOID_RING);
		}

		/** An item that shows its second texture while it is switched on. */
		static void switched(ItemModelGenerators generators, Item item) {
			ItemModel.Unbaked off = ItemModelUtils.plainModel(generators.createFlatItemModel(item, ModelTemplates.FLAT_ITEM));
			ItemModel.Unbaked on = ItemModelUtils.plainModel(generators.createFlatItemModel(item, "_active", ModelTemplates.FLAT_ITEM));
			generators.itemModelOutput.accept(item, ItemModelUtils.select(new ComponentContents<>(Ee2Components.ACTIVE), off,
					ItemModelUtils.when(true, on)));
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 passive items models";
		}
	}
}
