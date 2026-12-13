package com.goodoldtimes.client.datagen;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.CropBlock;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Crops;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.MachineRecipe;
import com.goodoldtimes.ic2.crop.CropCard;
import com.goodoldtimes.ic2.crop.CropSpecies;
import com.goodoldtimes.ic2.energy.CableType;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;

/**
 * Data of the IndustrialCraft 2 crops; called from {@link Ic2Data#addProviders}. The recipes of the
 * area; the crop sticks drop themselves and the crop-matron a machine casing; the crop-matron is a
 * cube turned to its facing; the sticks' models are the game's crop shape (four planes in a hash, as 1.2.5 drew
 * them): the single stick, the double stick, and one per species and size, built from the species
 * list so that species registered later get theirs.
 */
final class Ic2CropsData {
	private Ic2CropsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/**
	 * The recipes of 1.2.5 for the crop area: two crop sticks from four sticks; two fertilizer from
	 * scrap and bone meal, or from two scrap and a fertilizer; weed-ex from redstone, grin powder and
	 * an empty cell in a column. In the machines: the extractor makes a hydration cell from a coolant
	 * cell, the macerator two grin powder from a spider eye.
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
					shaped(RecipeCategory.MISC, Ic2Crops.CROP_ITEM, 2)
							.pattern("S S").pattern("S S")
							.define('S', Items.STICK)
							.unlockedBy("has_stick", has(Items.STICK))
							.save(output, key("crop"));
					shapeless(RecipeCategory.MISC, Ic2Crops.FERTILIZER, 2)
							.requires(Ic2Materials.SCRAP).requires(Items.BONE_MEAL)
							.unlockedBy("has_scrap", has(Ic2Materials.SCRAP))
							.save(output, key("fertilizer"));
					shapeless(RecipeCategory.MISC, Ic2Crops.FERTILIZER, 2)
							.requires(Ic2Materials.SCRAP).requires(Ic2Materials.SCRAP).requires(Ic2Crops.FERTILIZER)
							.unlockedBy("has_fertilizer", has(Ic2Crops.FERTILIZER))
							.save(output, key("fertilizer_from_fertilizer"));
					shaped(RecipeCategory.MISC, Ic2Crops.WEED_EX)
							.pattern("R").pattern("G").pattern("C")
							.define('R', Items.REDSTONE)
							.define('G', Ic2Crops.GRIN_POWDER)
							.define('C', Ic2Materials.EMPTY_CELL)
							.unlockedBy("has_grin_powder", has(Ic2Crops.GRIN_POWDER))
							.save(output, key("weed_ex"));
					Ic2MachinesData.MachineRecipeBuilder.of(MachineRecipe.Process.EXTRACTING, Ingredient.of(Ic2Materials.COOLANT_CELL),
							Ic2Crops.HYDRATION_CELL, 1).save(output, "coolant_cell");
					Ic2MachinesData.MachineRecipeBuilder.of(MachineRecipe.Process.MACERATING, Ingredient.of(Items.SPIDER_EYE),
							Ic2Crops.GRIN_POWDER, 2).save(output, "spider_eye");
					shaped(RecipeCategory.MISC, Ic2Crops.CROPMATRON_ITEM)
							.pattern("cBc").pattern("CMC").pattern("CCC")
							.define('c', Ic2Materials.ELECTRONIC_CIRCUIT)
							.define('B', Items.CHEST)
							.define('C', Ic2Crops.CROP_ITEM)
							.define('M', Ic2Materials.MACHINE_BLOCK_ITEM)
							.unlockedBy("has_machine_block", has(Ic2Materials.MACHINE_BLOCK_ITEM))
							.save(output, key("cropmatron"));
					shaped(RecipeCategory.TOOLS, Ic2Crops.CROPNALYZER)
							.pattern("cc ").pattern("RGR").pattern("RCR")
							.define('c', Ic2.cableItem(CableType.COPPER_CABLE))
							.define('R', Items.REDSTONE)
							.define('G', Items.GLASS)
							.define('C', Ic2Materials.ELECTRONIC_CIRCUIT)
							.unlockedBy("has_electronic_circuit", has(Ic2Materials.ELECTRONIC_CIRCUIT))
							.save(output, key("cropnalyzer"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 crop recipes";
		}
	}

	/** The texture and model name of a species at a size: {@code crop/<species>_<size>}. */
	static String plantName(CropCard card, int size) {
		return "crop/" + card.name().toLowerCase(Locale.ROOT).replace(' ', '_') + "_" + size;
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		/**
		 * One crop stick, double or not, whatever grew on it (as 1.2.5). The crop-matron drops a
		 * machine casing, as in 1.2.5 (the wrench saves the crop-matron itself).
		 */
		@Override
		public void generate() {
			dropSelf(Ic2Crops.CROP);
			dropOther(Ic2Crops.CROPMATRON, Ic2Materials.MACHINE_BLOCK_ITEM);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 crop loot";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Identifier single = cropModel(generators, "crop/stick");
			Identifier upgraded = cropModel(generators, "crop/double_stick");
			List<CropCard> species = CropSpecies.all();
			Map<String, Identifier> plants = new HashMap<>();
			for (CropCard card : species) {
				for (int size = 1; size <= card.maxSize(); size++) {
					String name = plantName(card, size);
					plants.put(name, cropModel(generators, name));
				}
			}
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(Ic2Crops.CROP)
					.with(PropertyDispatch.initial(CropBlock.SPECIES, CropBlock.SIZE, CropBlock.DOUBLE).generate((plant, size, isDouble) -> {
						if (plant == 0) {
							return variant(isDouble ? upgraded : single);
						}
						CropCard card = species.get(plant - 1);
						return variant(plants.get(plantName(card, Math.min(size, card.maxSize()))));
					})));
			cropmatron(generators);
		}

		/**
		 * The crop-matron: one cube, {@code block/cropmatron_front} on the north face and
		 * {@code block/cropmatron_side} on the rest, turned to its {@code facing}. It never shows
		 * active, so both values of {@code active} use the same cube.
		 */
		private static void cropmatron(BlockModelGenerators generators) {
			Material front = TextureMapping.getBlockTexture(Ic2Crops.CROPMATRON, "_front");
			Material side = TextureMapping.getBlockTexture(Ic2Crops.CROPMATRON, "_side");
			TextureMapping faces = new TextureMapping()
					.put(TextureSlot.NORTH, front)
					.put(TextureSlot.SOUTH, side)
					.put(TextureSlot.EAST, side)
					.put(TextureSlot.WEST, side)
					.put(TextureSlot.UP, side)
					.put(TextureSlot.DOWN, side)
					.put(TextureSlot.PARTICLE, side);
			Identifier cube = ModelTemplates.CUBE.create(Ic2Crops.CROPMATRON, faces, generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(Ic2Crops.CROPMATRON)
					.with(PropertyDispatch.initial(MachineBlock.ACTIVE).generate(active -> variant(cube)))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
			generators.registerSimpleItemModel(Ic2Crops.CROPMATRON, cube);
		}

		private static MultiVariant variant(Identifier model) {
			return BlockModelGenerators.plainVariant(model);
		}

		/** The game's crop shape with the texture {@code good-old-times:block/<name>}, saved under the same name. */
		private static Identifier cropModel(BlockModelGenerators generators, String name) {
			return ModelTemplates.CROP.create(GoodOldTimes.id("block/" + name),
					TextureMapping.crop(TextureMapping.getBlockTexture(Ic2Crops.CROP, name.substring("crop".length()))),
					generators.modelOutput);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(Ic2Crops.CROP_ITEM, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Crops.CROP_SEED, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Crops.FERTILIZER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Crops.HYDRATION_CELL, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Crops.WEED_EX, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Crops.GRIN_POWDER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Crops.TERRA_WART, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Crops.COFFEE_BEANS, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Crops.HOPS, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Crops.CROPNALYZER, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 crop models";
		}
	}
}
