package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Rings;
import com.goodoldtimes.ee2.ring.ArcaneRingItem.Mode;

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
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of Equivalent Exchange 2 rings: recipes and models of the items of {@link Ee2Rings}. */
final class Ee2RingsData {
	private Ee2RingsData() {
	}

	private static TagKey<Item> itemTag(String id) {
		return TagKey.create(Registries.ITEM, Identifier.parse(id));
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
					shaped(RecipeCategory.MISC, Ee2Rings.HARVEST_GODDESS_BAND, 1).pattern("SYS").pattern("DBD").pattern("SRS")
							.define('S', itemTag("minecraft:saplings"))
							.define('Y', Items.DANDELION)
							.define('R', Items.POPPY)
							.define('D', modItem("dark_matter"))
							.define('B', modItem("iron_band"))
							.unlockedBy("has_iron_band", has(modItem("iron_band")))
							.save(output, key("harvest_goddess_band"));
					shaped(RecipeCategory.MISC, Ee2Rings.HARVEST_GODDESS_BAND, 1).pattern("SRS").pattern("DBD").pattern("SYS")
							.define('S', itemTag("minecraft:saplings"))
							.define('Y', Items.DANDELION)
							.define('R', Items.POPPY)
							.define('D', modItem("dark_matter"))
							.define('B', modItem("iron_band"))
							.unlockedBy("has_iron_band", has(modItem("iron_band")))
							.save(output, key("harvest_goddess_band_turned"));
					shaped(RecipeCategory.MISC, Ee2Rings.ARCHANGELS_SMITE, 1).pattern("#F#").pattern("DRD").pattern("#F#")
							.define('#', Items.BOW)
							.define('F', Items.FEATHER)
							.define('D', modItem("dark_matter"))
							.define('R', modItem("iron_band"))
							.unlockedBy("has_iron_band", has(modItem("iron_band")))
							.save(output, key("archangels_smite"));
					// The band stays in the grid.
					shapeless(RecipeCategory.BUILDING_BLOCKS, Items.GRASS_BLOCK, 1)
							.requires(Ee2Rings.HARVEST_GODDESS_BAND)
							.requires(Items.DIRT)
							.unlockedBy("has_harvest_goddess_band", has(Ee2Rings.HARVEST_GODDESS_BAND))
							.save(output, key("harvest_goddess_band/grass_block"));
					// The zero ring and the band stay in the grid; the other two rings are used up.
					shapeless(RecipeCategory.MISC, Ee2Rings.RING_OF_ARCANA, 1)
							.requires(modItem("ring_of_ignition"))
							.requires(modItem("zero_ring"))
							.requires(modItem("swiftwolfs_rending_gale"))
							.requires(Ee2Rings.HARVEST_GODDESS_BAND)
							.requires(modItem("red_matter"), 5)
							.unlockedBy("has_red_matter", has(modItem("red_matter")))
							.save(output, key("ring_of_arcana"));
					// The ring stays in the grid.
					shapeless(RecipeCategory.BUILDING_BLOCKS, Items.ICE, 1)
							.requires(Ee2Rings.RING_OF_ARCANA)
							.requires(Items.WATER_BUCKET)
							.unlockedBy("has_ring_of_arcana", has(Ee2Rings.RING_OF_ARCANA))
							.save(output, key("ring_of_arcana/ice"));
					shapeless(RecipeCategory.BUILDING_BLOCKS, Items.GRASS_BLOCK, 1)
							.requires(Ee2Rings.RING_OF_ARCANA)
							.requires(Items.DIRT)
							.unlockedBy("has_ring_of_arcana", has(Ee2Rings.RING_OF_ARCANA))
							.save(output, key("ring_of_arcana/grass_block"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 rings recipes";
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
			Ee2PassiveData.Models.switched(generators, Ee2Rings.HARVEST_GODDESS_BAND);
			generators.generateFlatItem(Ee2Rings.ARCHANGELS_SMITE, ModelTemplates.FLAT_ITEM);
			generators.itemModelOutput.accept(Ee2Rings.RING_OF_ARCANA, ItemModelUtils.select(new ComponentContents<>(Ee2Rings.ARCANE_MODE),
					switched(generators, "", "_active"),
					ItemModelUtils.when(Mode.FIRE, switched(generators, "_active_2", "_active_3")),
					ItemModelUtils.when(Mode.WIND, switched(generators, "_active_4", "_active_5")),
					ItemModelUtils.when(Mode.EARTH, switched(generators, "_active_6", "_active_7"))));
		}

		/** One mode of the Ring of Arcana, off and on. */
		private static ItemModel.Unbaked switched(ItemModelGenerators generators, String off, String on) {
			return ItemModelUtils.select(new ComponentContents<>(Ee2Components.ACTIVE), arcana(generators, off), ItemModelUtils.when(true, arcana(generators, on)));
		}

		private static ItemModel.Unbaked arcana(ItemModelGenerators generators, String suffix) {
			return ItemModelUtils.plainModel(suffix.isEmpty() ? generators.createFlatItemModel(Ee2Rings.RING_OF_ARCANA, ModelTemplates.FLAT_ITEM)
					: generators.createFlatItemModel(Ee2Rings.RING_OF_ARCANA, suffix, ModelTemplates.FLAT_ITEM));
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 rings models";
		}
	}
}
