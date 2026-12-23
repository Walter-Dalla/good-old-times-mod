package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.datagen.Ic2MachinesData.Faces;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Mining;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.MachineBlock;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;

/**
 * Data of the IndustrialCraft 2 mining area: recipes, loot and models of the pump, the miner, the
 * mining pipe and its tip.
 */
final class Ic2MiningData {
	private Ic2MiningData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/** The mining pipe (eight from refined iron and a treetap), the pump and the miner, as 1.95b shaped them. */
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
					shaped(RecipeCategory.MISC, Ic2Mining.MINING_PIPE_ITEM, 8)
							.pattern("I I").pattern("I I").pattern("ITI")
							.define('I', Ic2MaterialsData.REFINED_IRON_INGOTS)
							.define('T', Ic2Resources.TREETAP)
							.unlockedBy("has_refined_iron_ingot", has(Ic2MaterialsData.REFINED_IRON_INGOTS))
							.save(output, key("ic2_mining_pipe"));
					shaped(RecipeCategory.MISC, Ic2Mining.PUMP_ITEM)
							.pattern("cCc").pattern("cMc").pattern("PTP")
							.define('c', Ic2Materials.EMPTY_CELL)
							.define('C', Ic2Materials.ELECTRONIC_CIRCUIT)
							.define('M', Ic2Materials.MACHINE_BLOCK_ITEM)
							.define('P', Ic2Mining.MINING_PIPE_ITEM)
							.define('T', Ic2Resources.TREETAP)
							.unlockedBy("has_ic2_mining_pipe", has(Ic2Mining.MINING_PIPE_ITEM))
							.save(output, key("ic2_pump"));
					shaped(RecipeCategory.MISC, Ic2Mining.MINER_ITEM)
							.pattern("CMC").pattern(" P ").pattern(" P ")
							.define('C', Ic2Materials.ELECTRONIC_CIRCUIT)
							.define('M', Ic2Materials.MACHINE_BLOCK_ITEM)
							.define('P', Ic2Mining.MINING_PIPE_ITEM)
							.unlockedBy("has_ic2_mining_pipe", has(Ic2Mining.MINING_PIPE_ITEM))
							.save(output, key("miner"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 mining recipes";
		}
	}

	/**
	 * As in 1.2.5 the pump and the miner drop a machine casing (the wrench saves the machine itself);
	 * the pipe drops itself and its tip a pipe.
	 */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropOther(Ic2Mining.PUMP, Ic2Materials.MACHINE_BLOCK_ITEM);
			dropOther(Ic2Mining.MINER, Ic2Materials.MACHINE_BLOCK_ITEM);
			dropSelf(Ic2Mining.MINING_PIPE);
			dropOther(Ic2Mining.MINING_PIPE_TIP, Ic2Mining.MINING_PIPE_ITEM);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 mining loot";
		}
	}

	/**
	 * The pump and the miner as machines, idle and working, turned to their {@code facing}; the top
	 * and the bottom are the same in both looks.
	 * The mining pipe is the game's fence post (the 1.95b pole, 0.375 to 0.625 across) with its own
	 * texture, also as its item; the tip a plain cube.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Faces working = Faces.of("_top", "_front_active", "_side_active");
			Ic2MachinesData.Models.facingMachine(generators, Ic2Mining.PUMP, MachineBlock.ACTIVE, Faces.IDLE, working);
			Ic2MachinesData.Models.facingMachine(generators, Ic2Mining.MINER, MachineBlock.ACTIVE, Faces.IDLE, working);
			Identifier pipe = ModelTemplates.FENCE_POST.create(Ic2Mining.MINING_PIPE, TextureMapping.defaultTexture(Ic2Mining.MINING_PIPE),
					generators.modelOutput);
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(Ic2Mining.MINING_PIPE,
					BlockModelGenerators.plainVariant(pipe)));
			generators.registerSimpleItemModel(Ic2Mining.MINING_PIPE, pipe);
			generators.createTrivialCube(Ic2Mining.MINING_PIPE_TIP);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 mining models";
		}
	}
}
