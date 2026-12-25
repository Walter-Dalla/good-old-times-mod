package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Devices;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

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
import net.minecraft.world.item.crafting.Recipe;

/** Data of Equivalent Exchange 2 devices: tags, recipes, loot and models of the plain blocks and items of {@link Ee2Devices}. */
final class Ee2DevicesData {
	private Ee2DevicesData() {
	}

	/** An item of the mod that another class registers. */
	private static Item modItem(String id) {
		return BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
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
					shaped(RecipeCategory.MISC, Ee2Devices.BODY_STONE, 1).pattern("LLL").pattern("DXD").pattern("LLL")
							.define('L', Items.SUGAR)
							.define('D', modItem("red_matter"))
							.define('X', Items.LAPIS_LAZULI)
							.unlockedBy("has_sugar", has(Items.SUGAR))
							.save(output, key("body_stone"));
					shaped(RecipeCategory.MISC, Ee2Devices.SOUL_STONE, 1).pattern("LLL").pattern("DXD").pattern("LLL")
							.define('L', Items.GLOWSTONE_DUST)
							.define('D', modItem("red_matter"))
							.define('X', Items.LAPIS_LAZULI)
							.unlockedBy("has_glowstone_dust", has(Items.GLOWSTONE_DUST))
							.save(output, key("soul_stone"));
					shapeless(RecipeCategory.MISC, Ee2Devices.LIFE_STONE, 1)
							.requires(Ee2Devices.BODY_STONE)
							.requires(Ee2Devices.SOUL_STONE)
							.unlockedBy("has_body_stone", has(Ee2Devices.BODY_STONE))
							.save(output, key("life_stone"));
					shaped(RecipeCategory.MISC, Ee2Devices.MIND_STONE, 1).pattern("LLL").pattern("DXD").pattern("LLL")
							.define('L', Items.BOOK)
							.define('D', modItem("red_matter"))
							.define('X', Items.LAPIS_LAZULI)
							.unlockedBy("has_book", has(Items.BOOK))
							.save(output, key("mind_stone"));
					shaped(RecipeCategory.MISC, Ee2Devices.WATCH_OF_FLOWING_TIME, 1).pattern("DOD").pattern("GCG").pattern("DOD")
							.define('D', modItem("dark_matter"))
							.define('O', Items.OBSIDIAN)
							.define('G', Items.GLOWSTONE)
							.define('C', Items.CLOCK)
							.unlockedBy("has_dark_matter", has(modItem("dark_matter")))
							.save(output, key("watch_of_flowing_time"));
					shaped(RecipeCategory.MISC, Ee2Devices.WATCH_OF_FLOWING_TIME, 1).pattern("DGD").pattern("OCO").pattern("DGD")
							.define('D', modItem("dark_matter"))
							.define('O', Items.OBSIDIAN)
							.define('G', Items.GLOWSTONE)
							.define('C', Items.CLOCK)
							.unlockedBy("has_dark_matter", has(modItem("dark_matter")))
							.save(output, key("watch_of_flowing_time_turned"));
					shaped(RecipeCategory.MISC, Ee2Devices.MERCURIAL_EYE, 1).pattern("OBO").pattern("BRB").pattern("BDB")
							.define('O', Items.OBSIDIAN)
							.define('B', Items.BRICKS)
							.define('R', modItem("red_matter"))
							.define('D', Items.DIAMOND)
							.unlockedBy("has_obsidian", has(Items.OBSIDIAN))
							.save(output, key("mercurial_eye"));
					shaped(RecipeCategory.MISC, Ee2Devices.LOW_DIVINING_ROD, 1).pattern("LLL").pattern("LSL").pattern("LLL")
							.define('L', modItem("low_covalence_dust"))
							.define('S', Items.STICK)
							.unlockedBy("has_low_covalence_dust", has(modItem("low_covalence_dust")))
							.save(output, key("low_divining_rod"));
					shaped(RecipeCategory.MISC, Ee2Devices.MEDIUM_DIVINING_ROD, 1).pattern("LLL").pattern("LSL").pattern("LLL")
							.define('L', modItem("medium_covalence_dust"))
							.define('S', Ee2Devices.LOW_DIVINING_ROD)
							.unlockedBy("has_medium_covalence_dust", has(modItem("medium_covalence_dust")))
							.save(output, key("medium_divining_rod"));
					shaped(RecipeCategory.MISC, Ee2Devices.HIGH_DIVINING_ROD, 1).pattern("LLL").pattern("LSL").pattern("LLL")
							.define('L', modItem("high_covalence_dust"))
							.define('S', Ee2Devices.MEDIUM_DIVINING_ROD)
							.unlockedBy("has_high_covalence_dust", has(modItem("high_covalence_dust")))
							.save(output, key("high_divining_rod"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 devices recipes";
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
			switched(generators, Ee2Devices.BODY_STONE);
			switched(generators, Ee2Devices.SOUL_STONE);
			switched(generators, Ee2Devices.LIFE_STONE);
			switched(generators, Ee2Devices.MIND_STONE);
			switched(generators, Ee2Devices.WATCH_OF_FLOWING_TIME);
			generators.generateFlatItem(Ee2Devices.MERCURIAL_EYE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Devices.LOW_DIVINING_ROD, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Devices.MEDIUM_DIVINING_ROD, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Devices.HIGH_DIVINING_ROD, ModelTemplates.FLAT_ITEM);
		}

		/** An item that shows its second texture while it is switched on. */
		private static void switched(ItemModelGenerators generators, Item item) {
			ItemModel.Unbaked off = ItemModelUtils.plainModel(generators.createFlatItemModel(item, ModelTemplates.FLAT_ITEM));
			ItemModel.Unbaked on = ItemModelUtils.plainModel(generators.createFlatItemModel(item, "_active", ModelTemplates.FLAT_ITEM));
			generators.itemModelOutput.accept(item, ItemModelUtils.select(new ComponentContents<>(Ee2Components.ACTIVE), off,
					ItemModelUtils.when(true, on)));
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 devices models";
		}
	}
}
