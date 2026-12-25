package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Elements;
import com.goodoldtimes.ee2.Ee2Nova;
import com.goodoldtimes.ee2.element.ElementComponents;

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
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Recipes and models of the elemental items of Equivalent Exchange 2 ({@link Ee2Elements}). */
final class Ee2ElementsData {
	private Ee2ElementsData() {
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
					shaped(RecipeCategory.MISC, Ee2Elements.DESTRUCTION_CATALYST, 1).pattern("#C#").pattern("CFC").pattern("#C#")
							.define('#', Ee2Nova.NOVA_CATALYST_ITEM)
							.define('C', modItem("mobius_fuel"))
							.define('F', Items.FLINT_AND_STEEL)
							.unlockedBy("has_nova_catalyst", has(Ee2Nova.NOVA_CATALYST_ITEM))
							.save(output, key("destruction_catalyst"));
					shaped(RecipeCategory.MISC, Ee2Elements.HYPERKINETIC_LENS, 1).pattern("DDD").pattern("MCM").pattern("DDD")
							.define('D', Items.DIAMOND)
							.define('C', Ee2Nova.NOVA_CATALYST_ITEM)
							.define('M', modItem("dark_matter"))
							.unlockedBy("has_nova_catalyst", has(Ee2Nova.NOVA_CATALYST_ITEM))
							.save(output, key("hyperkinetic_lens"));
					// The original's second recipe, catalyst and lens swapped, is this one mirrored, which the game accepts by itself.
					shaped(RecipeCategory.MISC, Ee2Elements.CATALYTIC_LENS, 1).pattern("DDD").pattern("CDL").pattern("DDD")
							.define('D', modItem("dark_matter"))
							.define('C', Ee2Elements.DESTRUCTION_CATALYST)
							.define('L', Ee2Elements.HYPERKINETIC_LENS)
							.unlockedBy("has_destruction_catalyst", has(Ee2Elements.DESTRUCTION_CATALYST))
							.save(output, key("catalytic_lens"));
					shaped(RecipeCategory.MISC, Ee2Elements.EVERTIDE_AMULET, 1).pattern("WWW").pattern("DDD").pattern("WWW")
							.define('W', Items.WATER_BUCKET)
							.define('D', modItem("dark_matter"))
							.unlockedBy("has_water_bucket", has(Items.WATER_BUCKET))
							.save(output, key("evertide_amulet"));
					shaped(RecipeCategory.MISC, Ee2Elements.VOLCANITE_AMULET, 1).pattern("LLL").pattern("DDD").pattern("LLL")
							.define('L', Items.LAVA_BUCKET)
							.define('D', modItem("dark_matter"))
							.unlockedBy("has_lava_bucket", has(Items.LAVA_BUCKET))
							.save(output, key("volcanite_amulet"));
					shaped(RecipeCategory.MISC, Ee2Elements.SWIFTWOLFS_RENDING_GALE, 1).pattern("DFD").pattern("FBF").pattern("DFD")
							.define('D', modItem("dark_matter"))
							.define('F', Items.FEATHER)
							.define('B', modItem("iron_band"))
							.unlockedBy("has_dark_matter", has(modItem("dark_matter")))
							.save(output, key("swiftwolfs_rending_gale"));
					shaped(RecipeCategory.MISC, Ee2Elements.RING_OF_IGNITION, 1).pattern("SFS").pattern("DBD").pattern("SFS")
							.define('S', Items.FLINT_AND_STEEL)
							.define('F', modItem("mobius_fuel"))
							.define('D', modItem("dark_matter"))
							.define('B', modItem("iron_band"))
							.unlockedBy("has_flint_and_steel", has(Items.FLINT_AND_STEEL))
							.save(output, key("ring_of_ignition"));
					shaped(RecipeCategory.MISC, Ee2Elements.ZERO_RING, 1).pattern("SBS").pattern("DRD").pattern("SBS")
							.define('S', Items.SNOW_BLOCK)
							.define('B', Items.SNOWBALL)
							.define('D', modItem("dark_matter"))
							.define('R', modItem("iron_band"))
							.unlockedBy("has_snow_block", has(Items.SNOW_BLOCK))
							.save(output, key("zero_ring"));
					// The amulets and the ring stay in the grid.
					shapeless(RecipeCategory.MISC, Items.WATER_BUCKET, 1)
							.requires(Ee2Elements.EVERTIDE_AMULET)
							.requires(Items.BUCKET)
							.unlockedBy("has_evertide_amulet", has(Ee2Elements.EVERTIDE_AMULET))
							.save(output, key("water_bucket_from_evertide_amulet"));
					shapeless(RecipeCategory.MISC, Items.LAVA_BUCKET, 1)
							.requires(Ee2Elements.VOLCANITE_AMULET)
							.requires(Items.BUCKET)
							.requires(Items.REDSTONE)
							.unlockedBy("has_volcanite_amulet", has(Ee2Elements.VOLCANITE_AMULET))
							.save(output, key("lava_bucket_from_volcanite_amulet"));
					shaped(RecipeCategory.MISC, modItem("iron_band"), 1).pattern("III").pattern("IVI").pattern("III")
							.define('I', Items.IRON_INGOT)
							.define('V', Ee2Elements.VOLCANITE_AMULET)
							.unlockedBy("has_volcanite_amulet", has(Ee2Elements.VOLCANITE_AMULET))
							.save(output, key("iron_band_from_volcanite_amulet"));
					shapeless(RecipeCategory.MISC, Items.ICE, 1)
							.requires(Ee2Elements.ZERO_RING)
							.requires(Items.WATER_BUCKET)
							.unlockedBy("has_zero_ring", has(Ee2Elements.ZERO_RING))
							.save(output, key("ice_from_zero_ring"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 elemental items recipes";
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
			generators.generateFlatItem(Ee2Elements.DESTRUCTION_CATALYST, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Elements.HYPERKINETIC_LENS, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Elements.CATALYTIC_LENS, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Elements.EVERTIDE_AMULET, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Elements.VOLCANITE_AMULET, ModelTemplates.FLAT_ITEM);
			switched(generators, Ee2Elements.RING_OF_IGNITION);
			switched(generators, Ee2Elements.ZERO_RING);
			Item gale = Ee2Elements.SWIFTWOLFS_RENDING_GALE;
			ItemModel.Unbaked still = byComponent(Ee2Components.ACTIVE, texture(generators, gale, ""), texture(generators, gale, "_active"));
			ItemModel.Unbaked pushing = byComponent(Ee2Components.ACTIVE, texture(generators, gale, "_active_2"), texture(generators, gale, "_active_3"));
			generators.itemModelOutput.accept(gale, byComponent(ElementComponents.PUSHING, still, pushing));
		}

		/** An item that shows its second texture while it is switched on. */
		private static void switched(ItemModelGenerators generators, Item item) {
			generators.itemModelOutput.accept(item, byComponent(Ee2Components.ACTIVE, texture(generators, item, ""), texture(generators, item, "_active")));
		}

		private static ItemModel.Unbaked byComponent(DataComponentType<Boolean> component, ItemModel.Unbaked off, ItemModel.Unbaked on) {
			return ItemModelUtils.select(new ComponentContents<>(component), off, ItemModelUtils.when(true, on));
		}

		private static ItemModel.Unbaked texture(ItemModelGenerators generators, Item item, String suffix) {
			return ItemModelUtils.plainModel(suffix.isEmpty() ? generators.createFlatItemModel(item, ModelTemplates.FLAT_ITEM)
					: generators.createFlatItemModel(item, suffix, ModelTemplates.FLAT_ITEM));
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 elemental items models";
		}
	}
}
