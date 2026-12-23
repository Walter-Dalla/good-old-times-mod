package com.goodoldtimes.client.datagen;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.Ic2Devices;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.LuminatorBlock;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.energy.TransformerTier;
import com.google.gson.JsonObject;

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
import net.minecraft.core.Direction;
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
					shaped(RecipeCategory.REDSTONE, Ic2Devices.LUMINATOR_ITEM, 8)
							.pattern("ICI").pattern("GTG").pattern("GGG")
							.define('I', Ic2MaterialsData.REFINED_IRON_INGOTS)
							.define('C', Ic2.cableItem(CableType.COPPER_CABLE))
							.define('G', Items.GLASS)
							.define('T', Ic2.cableItem(CableType.ULTRA_LOW_CURRENT_CABLE))
							.unlockedBy("has_copper_cable", has(Ic2.cableItem(CableType.COPPER_CABLE)))
							.save(output, key("luminator"));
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
	 * The teleporter with its own top and bottom, idle and active (it does not turn; the bottom is the
	 * same in both looks); the magnetizer with its own top and bottom and the Tesla coil as a column
	 * (they neither turn nor change look); the luminator as boxes written here; the
	 * frequency transmitter as a flat item.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Identifier idle = ModelTemplates.CUBE_BOTTOM_TOP.create(Ic2Devices.TELEPORTER, teleporter(""), generators.modelOutput);
			Identifier active = ModelTemplates.CUBE_BOTTOM_TOP.createWithSuffix(Ic2Devices.TELEPORTER, "_active", teleporter("_active"),
					generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(Ic2Devices.TELEPORTER)
					.with(PropertyDispatch.initial(MachineBlock.ACTIVE)
							.select(false, BlockModelGenerators.plainVariant(idle))
							.select(true, BlockModelGenerators.plainVariant(active))));
			generators.registerSimpleItemModel(Ic2Devices.TELEPORTER, idle);
			// Every face of the Tesla coil is the same picture in 1.95b, so a column is enough.
			oneLook(generators, Ic2Devices.TESLA_COIL, ModelTemplates.CUBE_COLUMN.create(Ic2Devices.TESLA_COIL,
					TextureMapping.column(TextureMapping.getBlockTexture(Ic2Devices.TESLA_COIL, "_side"),
							TextureMapping.getBlockTexture(Ic2Devices.TESLA_COIL, "_top")), generators.modelOutput));
			oneLook(generators, Ic2Devices.MAGNETIZER, ModelTemplates.CUBE_BOTTOM_TOP.create(Ic2Devices.MAGNETIZER,
					TextureMapping.cubeBottomTop(Ic2Devices.MAGNETIZER), generators.modelOutput));
			luminator(generators);
		}

		/**
		 * The luminator: one box per facing and support kind ({@link LuminatorBlock#box}), with
		 * {@code block/luminator} dark and {@code block/luminator_lit} lit; the item a thin upright
		 * column of the dark texture, as 1.2.5 drew it in the inventory.
		 */
		private static void luminator(BlockModelGenerators generators) {
			Identifier dark = TextureMapping.getBlockTexture(Ic2Devices.LUMINATOR).sprite();
			Identifier lit = TextureMapping.getBlockTexture(Ic2Devices.LUMINATOR, "_lit").sprite();
			Set<Identifier> written = new HashSet<>();
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(Ic2Devices.LUMINATOR)
					.with(PropertyDispatch.initial(LuminatorBlock.FACING, LuminatorBlock.FULL_COVER, LuminatorBlock.LIT)
							.generate((facing, fullCover, on) -> {
								boolean full = fullCover || facing == Direction.UP;
								String name = "block/luminator_" + facing.getSerializedName() + (full ? "" : "_small") + (on ? "_lit" : "");
								Identifier model = GoodOldTimes.id(name);
								if (written.add(model)) {
									generators.modelOutput.accept(model, () -> boxModel(LuminatorBlock.box(facing, full), on ? lit : dark));
								}
								return BlockModelGenerators.plainVariant(model);
							})));
			Identifier item = GoodOldTimes.id("block/luminator_inventory");
			generators.modelOutput.accept(item, () -> boxModel(new int[] {6, 0, 6, 10, 16, 10}, dark));
			generators.registerSimpleItemModel(Ic2Devices.LUMINATOR, item);
		}

		/** A model of one box, every face showing {@code texture}. */
		private static JsonObject boxModel(int[] box, Identifier texture) {
			JsonObject model = BoxModels.model(BoxModels.BLOCK,
					BoxModels.textures("particle", texture.toString(), "lamp", texture.toString()),
					List.of(BoxModels.element(new int[] {box[0], box[1], box[2]}, new int[] {box[3], box[4], box[5]},
							BoxModels.faces("#lamp", "#lamp", "#lamp"))));
			model.addProperty("ambientocclusion", false);
			return model;
		}

		/** The one {@code model} for every state of the block and for its item. */
		private static void oneLook(BlockModelGenerators generators, Block block, Identifier model) {
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(model)));
			generators.registerSimpleItemModel(block, model);
		}

		private static TextureMapping teleporter(String look) {
			return new TextureMapping()
					.put(TextureSlot.SIDE, TextureMapping.getBlockTexture(Ic2Devices.TELEPORTER, "_side" + look))
					.put(TextureSlot.TOP, TextureMapping.getBlockTexture(Ic2Devices.TELEPORTER, "_top" + look))
					.put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(Ic2Devices.TELEPORTER, "_bottom"));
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
