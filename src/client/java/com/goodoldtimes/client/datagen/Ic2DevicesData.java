package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.Ic2Devices;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.energy.TransformerTier;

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
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;

/** Data of the IndustrialCraft 2 devices area: recipes, loot and models. */
final class Ic2DevicesData {
	private Ic2DevicesData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/**
	 * The teleporter, the frequency transmitter and the small devices as 1.95b made them. Its second teleporter shape,
	 * with the industrial diamond, is not written: the item does not exist.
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
					shaped(RecipeCategory.TOOLS, Ic2Devices.FREQUENCY_TRANSMITTER)
							.pattern("c").pattern("C").pattern("C")
							.define('c', Ic2.cableItem(CableType.COPPER_CABLE))
							.define('C', Ic2Materials.ELECTRONIC_CIRCUIT)
							.unlockedBy("has_electronic_circuit", has(Ic2Materials.ELECTRONIC_CIRCUIT))
							.save(output, key("frequency_transmitter"));
					shaped(RecipeCategory.TRANSPORTATION, Ic2Devices.TELEPORTER_ITEM)
							.pattern("GFG").pattern("CMC").pattern("GDG")
							.define('G', ConventionalItemTags.GLOWSTONE_DUSTS)
							.define('F', Ic2Devices.FREQUENCY_TRANSMITTER)
							.define('C', Ic2.cableItem(CableType.COPPER_CABLE))
							.define('M', Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM)
							.define('D', ConventionalItemTags.DIAMOND_GEMS)
							.unlockedBy("has_frequency_transmitter", has(Ic2Devices.FREQUENCY_TRANSMITTER))
							.save(output, key("teleporter"));
					shaped(RecipeCategory.REDSTONE, Ic2Devices.TESLA_COIL_ITEM)
							.pattern("RRR").pattern("RMR").pattern("ICI")
							.define('R', Items.REDSTONE)
							.define('M', Ic2.transformerItem(TransformerTier.MV))
							.define('I', Ic2MaterialsData.REFINED_IRON_INGOTS)
							.define('C', Ic2Materials.ELECTRONIC_CIRCUIT)
							.unlockedBy("has_electronic_circuit", has(Ic2Materials.ELECTRONIC_CIRCUIT))
							.save(output, key("tesla_coil"));
					shaped(RecipeCategory.REDSTONE, Ic2Devices.MAGNETIZER_ITEM)
							.pattern("RFR").pattern("RMR").pattern("RFR")
							.define('R', Items.REDSTONE)
							.define('F', Ic2Construction.IRON_FENCE_ITEM)
							.define('M', Ic2Materials.MACHINE_BLOCK_ITEM)
							.unlockedBy("has_iron_fence", has(Ic2Construction.IRON_FENCE_ITEM))
							.save(output, key("magnetizer"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 devices recipes";
		}
	}

	/**
	 * As in 1.2.5 the teleporter drops an advanced machine casing and the Tesla coil a machine casing
	 * (the wrench saves the block itself); the magnetizer drops itself.
	 */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropOther(Ic2Devices.TELEPORTER, Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM);
			dropOther(Ic2Devices.TESLA_COIL, Ic2Materials.MACHINE_BLOCK_ITEM);
			dropSelf(Ic2Devices.MAGNETIZER);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 devices loot";
		}
	}

	/**
	 * The teleporter as a column, {@code block/teleporter_side} around and {@code block/teleporter_top}
	 * on top and bottom, idle and active (it does not turn); the Tesla coil and the magnetizer as one
	 * column each (they neither turn nor change look); the frequency transmitter as a flat item.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Identifier idle = ModelTemplates.CUBE_COLUMN.create(Ic2Devices.TELEPORTER, column(""), generators.modelOutput);
			Identifier active = ModelTemplates.CUBE_COLUMN.createWithSuffix(Ic2Devices.TELEPORTER, "_active", column("_active"),
					generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(Ic2Devices.TELEPORTER)
					.with(PropertyDispatch.initial(MachineBlock.ACTIVE)
							.select(false, BlockModelGenerators.plainVariant(idle))
							.select(true, BlockModelGenerators.plainVariant(active))));
			generators.registerSimpleItemModel(Ic2Devices.TELEPORTER, idle);
			simpleColumn(generators, Ic2Devices.TESLA_COIL);
			simpleColumn(generators, Ic2Devices.MAGNETIZER);
		}

		/** One column model, {@code block/<id>_side} around and {@code block/<id>_top} on top and bottom, for every state and the item. */
		private static void simpleColumn(BlockModelGenerators generators, Block block) {
			Identifier model = ModelTemplates.CUBE_COLUMN.create(block,
					TextureMapping.column(TextureMapping.getBlockTexture(block, "_side"), TextureMapping.getBlockTexture(block, "_top")),
					generators.modelOutput);
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(model)));
			generators.registerSimpleItemModel(block, model);
		}

		private static TextureMapping column(String look) {
			return TextureMapping.column(TextureMapping.getBlockTexture(Ic2Devices.TELEPORTER, "_side" + look),
					TextureMapping.getBlockTexture(Ic2Devices.TELEPORTER, "_top" + look));
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(Ic2Devices.FREQUENCY_TRANSMITTER, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 devices models";
		}
	}
}
