package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Chest;
import com.goodoldtimes.ee2.Ee2Materials;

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
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;

/** Data of the alchemical chest: recipe, loot and models. */
final class Ee2ChestData {
	private Ee2ChestData() {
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
					shaped(RecipeCategory.DECORATIONS, Ee2Chest.ALCHEMICAL_CHEST).pattern("LMH").pattern("SDS").pattern("ICI")
							.define('L', Ee2Materials.LOW_COVALENCE_DUST)
							.define('M', Ee2Materials.MEDIUM_COVALENCE_DUST)
							.define('H', Ee2Materials.HIGH_COVALENCE_DUST)
							.define('S', Items.STONE)
							.define('D', Items.DIAMOND)
							.define('I', Items.IRON_INGOT)
							.define('C', Items.CHEST)
							.unlockedBy("has_low_covalence_dust", has(Ee2Materials.LOW_COVALENCE_DUST))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id("alchemical_chest")));
				}
			};
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 alchemical chest recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			add(Ee2Chest.ALCHEMICAL_CHEST, this::createNameableBlockEntityTable);
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 alchemical chest loot";
		}
	}

	/**
	 * The block's model has only its particle: the chest is drawn by its renderer. The item is a full cube, as in the
	 * original, which never drew the chest's shape in a slot or in the hand: the front, the top, and the side on every
	 * other face, the bottom included.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Block chest = Ee2Chest.ALCHEMICAL_CHEST;
			TextureMapping particle = new TextureMapping().put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(chest, "_side"));
			TextureMapping cube = TextureMapping.orientableCubeOnlyTop(chest)
					.put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(chest, "_side"));
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(chest,
					BlockModelGenerators.plainVariant(ModelTemplates.PARTICLE_ONLY.create(chest, particle, generators.modelOutput))));
			generators.registerSimpleItemModel(chest, ModelTemplates.CUBE_ORIENTABLE_TOP_BOTTOM.createWithSuffix(chest, "_item",
					cube, generators.modelOutput));
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 alchemical chest models";
		}
	}
}
