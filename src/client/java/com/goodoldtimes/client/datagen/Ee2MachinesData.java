package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Chest;
import com.goodoldtimes.ee2.Ee2Machines;
import com.goodoldtimes.ee2.Ee2Materials;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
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

/** Data of the machines of Equivalent Exchange 2: recipes, loot and models. */
final class Ee2MachinesData {
	private Ee2MachinesData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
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
					shaped(RecipeCategory.DECORATIONS, Ee2Machines.ENERGY_CONDENSER).pattern("ODO").pattern("DAD").pattern("ODO")
							.define('O', Items.OBSIDIAN)
							.define('A', Ee2Chest.ALCHEMICAL_CHEST_ITEM)
							.define('D', Items.DIAMOND)
							.unlockedBy("has_alchemical_chest", has(Ee2Chest.ALCHEMICAL_CHEST_ITEM))
							.save(output, key("energy_condenser"));
					shaped(RecipeCategory.DECORATIONS, Ee2Machines.DARK_MATTER_FURNACE).pattern("DDD").pattern("DFD").pattern("DDD")
							.define('D', Ee2Materials.DARK_MATTER_BLOCK_ITEM)
							.define('F', Items.FURNACE)
							.unlockedBy("has_dark_matter_block", has(Ee2Materials.DARK_MATTER_BLOCK_ITEM))
							.save(output, key("dark_matter_furnace"));
					shaped(RecipeCategory.DECORATIONS, Ee2Machines.RED_MATTER_FURNACE).pattern(" R ").pattern("RFR")
							.define('R', Ee2Materials.RED_MATTER_BLOCK_ITEM)
							.define('F', Ee2Machines.DARK_MATTER_FURNACE_ITEM)
							.unlockedBy("has_red_matter_block", has(Ee2Materials.RED_MATTER_BLOCK_ITEM))
							.save(output, key("red_matter_furnace"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String path) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(path));
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 machines recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			add(Ee2Machines.ENERGY_CONDENSER, this::createNameableBlockEntityTable);
			add(Ee2Machines.DARK_MATTER_FURNACE, this::createNameableBlockEntityTable);
			add(Ee2Machines.RED_MATTER_FURNACE, this::createNameableBlockEntityTable);
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 machines loot";
		}
	}

	/**
	 * The condenser's model has only its particle: a renderer draws it. Its item is a full cube, as in the original: the
	 * front, the top on both ends, and the side on the other faces.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Block condenser = Ee2Machines.ENERGY_CONDENSER;
			TextureMapping particle = new TextureMapping().put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(condenser, "_side"));
			TextureMapping cube = TextureMapping.orientableCubeOnlyTop(condenser)
					.put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(condenser, "_top"));
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(condenser,
					BlockModelGenerators.plainVariant(ModelTemplates.PARTICLE_ONLY.create(condenser, particle, generators.modelOutput))));
			generators.registerSimpleItemModel(condenser, ModelTemplates.CUBE_ORIENTABLE_TOP_BOTTOM.createWithSuffix(condenser, "_item",
					cube, generators.modelOutput));
			furnace(generators, Ee2Machines.DARK_MATTER_FURNACE, Ee2Materials.DARK_MATTER_BLOCK);
			furnace(generators, Ee2Machines.RED_MATTER_FURNACE, Ee2Materials.RED_MATTER_BLOCK);
		}

		/** Only the front is its own, the same burning or not; the other faces are those of the matter block. */
		private static void furnace(BlockModelGenerators generators, Block furnace, Block matter) {
			TextureMapping faces = new TextureMapping()
					.put(TextureSlot.FRONT, TextureMapping.getBlockTexture(furnace, "_front"))
					.put(TextureSlot.SIDE, TextureMapping.getBlockTexture(matter))
					.put(TextureSlot.TOP, TextureMapping.getBlockTexture(matter));
			Identifier model = ModelTemplates.CUBE_ORIENTABLE.create(furnace, faces, generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(furnace, BlockModelGenerators.plainVariant(model))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
			generators.registerSimpleItemModel(furnace, model);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 machines models";
		}
	}
}
