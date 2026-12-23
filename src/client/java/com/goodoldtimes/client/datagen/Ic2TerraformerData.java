package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Terraformer;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.TerraformerBlueprintItem;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

/** Data of the IndustrialCraft 2 terraformer area: recipes, loot and models. */
final class Ic2TerraformerData {
	/** The programmed blueprints, in the order of their recipes in 1.95b. */
	private static final List<TerraformerBlueprintItem> PROGRAMMED = List.of(Ic2Terraformer.CULTIVATION_BLUEPRINT,
			Ic2Terraformer.DESERTIFICATION_BLUEPRINT, Ic2Terraformer.IRRIGATION_BLUEPRINT, Ic2Terraformer.CHILLING_BLUEPRINT,
			Ic2Terraformer.FLATIFICATION_BLUEPRINT, Ic2Terraformer.MUSHROOM_BLUEPRINT);

	private Ic2TerraformerData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/**
	 * The terraformer, the blank blueprint and the six programs as 1.95b made them, plus its five
	 * recipes that wipe a programmed blueprint back to blank (the mushroom one had none).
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
					shaped(RecipeCategory.MISC, Ic2Terraformer.TERRAFORMER_ITEM)
							.pattern("GTG").pattern("DMD").pattern("GDG")
							.define('G', ConventionalItemTags.GLOWSTONE_DUSTS)
							.define('T', Ic2Terraformer.TERRAFORMER_BLUEPRINT)
							.define('D', Items.DIRT)
							.define('M', Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM)
							.unlockedBy("has_terraformer_blueprint", has(Ic2Terraformer.TERRAFORMER_BLUEPRINT))
							.save(output, key("terraformer"));
					shaped(RecipeCategory.MISC, Ic2Terraformer.TERRAFORMER_BLUEPRINT)
							.pattern(" C ").pattern(" A ").pattern("R R")
							.define('C', Ic2Materials.ELECTRONIC_CIRCUIT)
							.define('A', Ic2Materials.ADVANCED_CIRCUIT)
							.define('R', ConventionalItemTags.REDSTONE_DUSTS)
							.unlockedBy("has_advanced_circuit", has(Ic2Materials.ADVANCED_CIRCUIT))
							.save(output, key("terraformer_blueprint"));
					ring(Ic2Terraformer.CULTIVATION_BLUEPRINT, Items.WHEAT_SEEDS);
					ring(Ic2Terraformer.DESERTIFICATION_BLUEPRINT, Items.SAND);
					ring(Ic2Terraformer.IRRIGATION_BLUEPRINT, Items.WATER_BUCKET);
					ring(Ic2Terraformer.CHILLING_BLUEPRINT, Items.SNOWBALL);
					ring(Ic2Terraformer.FLATIFICATION_BLUEPRINT, Items.DIRT);
					shaped(RecipeCategory.MISC, Ic2Terraformer.MUSHROOM_BLUEPRINT)
							.pattern("mMm").pattern("M#M").pattern("mMm")
							.define('#', Ic2Terraformer.TERRAFORMER_BLUEPRINT)
							.define('M', Items.BROWN_MUSHROOM)
							.define('m', Items.MYCELIUM)
							.unlockedBy("has_terraformer_blueprint", has(Ic2Terraformer.TERRAFORMER_BLUEPRINT))
							.save(output, key(name(Ic2Terraformer.MUSHROOM_BLUEPRINT)));
					for (TerraformerBlueprintItem blueprint : PROGRAMMED) {
						if (blueprint != Ic2Terraformer.MUSHROOM_BLUEPRINT) {
							shapeless(RecipeCategory.MISC, Ic2Terraformer.TERRAFORMER_BLUEPRINT)
									.requires(blueprint)
									.unlockedBy("has_" + name(blueprint), has(blueprint))
									.save(output, key("terraformer_blueprint_from_" + name(blueprint)));
						}
					}
				}

				/** A programmed blueprint: the blank one with four of {@code ingredient} on its sides. */
				private void ring(TerraformerBlueprintItem result, ItemLike ingredient) {
					shaped(RecipeCategory.MISC, result)
							.pattern(" S ").pattern("S#S").pattern(" S ")
							.define('#', Ic2Terraformer.TERRAFORMER_BLUEPRINT)
							.define('S', ingredient)
							.unlockedBy("has_terraformer_blueprint", has(Ic2Terraformer.TERRAFORMER_BLUEPRINT))
							.save(output, key(name(result)));
				}
			};
		}

		private static String name(ItemLike item) {
			return BuiltInRegistries.ITEM.getKey(item.asItem()).getPath();
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 terraformer recipes";
		}
	}

	/** As in 1.2.5 the terraformer drops an advanced machine casing (the wrench saves the terraformer itself). */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropOther(Ic2Terraformer.TERRAFORMER, Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 terraformer loot";
		}
	}

	/**
	 * The terraformer as a cube with {@code block/terraformer_side} around and
	 * {@code block/terraformer_top} above, idle and active, and {@code block/terraformer_bottom} below
	 * in both looks (it does not turn); the blueprints as flat items.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Identifier idle = ModelTemplates.CUBE_BOTTOM_TOP.create(Ic2Terraformer.TERRAFORMER, faces(""), generators.modelOutput);
			Identifier active = ModelTemplates.CUBE_BOTTOM_TOP.createWithSuffix(Ic2Terraformer.TERRAFORMER, "_active", faces("_active"),
					generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(Ic2Terraformer.TERRAFORMER)
					.with(PropertyDispatch.initial(MachineBlock.ACTIVE)
							.select(false, BlockModelGenerators.plainVariant(idle))
							.select(true, BlockModelGenerators.plainVariant(active))));
			generators.registerSimpleItemModel(Ic2Terraformer.TERRAFORMER, idle);
		}

		private static TextureMapping faces(String look) {
			return new TextureMapping()
					.put(TextureSlot.SIDE, TextureMapping.getBlockTexture(Ic2Terraformer.TERRAFORMER, "_side" + look))
					.put(TextureSlot.TOP, TextureMapping.getBlockTexture(Ic2Terraformer.TERRAFORMER, "_top" + look))
					.put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(Ic2Terraformer.TERRAFORMER, "_bottom"));
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(Ic2Terraformer.TERRAFORMER_BLUEPRINT, ModelTemplates.FLAT_ITEM);
			for (TerraformerBlueprintItem blueprint : PROGRAMMED) {
				generators.generateFlatItem(blueprint, ModelTemplates.FLAT_ITEM);
			}
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 terraformer models";
		}
	}
}
