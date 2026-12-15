package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.redpower.AlloyFurnaceBlock;
import com.goodoldtimes.redpower.RedPowerAlloy;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;

/** Data of RedPower 2's alloy furnace, added from {@link RedPowerData}. */
final class RedPowerAlloyData {
	private RedPowerAlloyData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/** Eight blocks of bricks around an empty centre. */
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
					shaped(RecipeCategory.DECORATIONS, RedPowerAlloy.ALLOY_FURNACE_ITEM)
							.pattern("###").pattern("# #").pattern("###")
							.define('#', Items.BRICKS)
							.unlockedBy("has_bricks", has(Items.BRICKS))
							.save(output);
				}
			};
		}

		@Override
		public String getName() {
			return "RedPower alloy recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(RedPowerAlloy.ALLOY_FURNACE);
		}

		@Override
		public String getName() {
			return "RedPower alloy loot";
		}
	}

	/** One cube unlit and one lit, which differ in the front; the block state turns the front to {@code facing}. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Block furnace = RedPowerAlloy.ALLOY_FURNACE;
			Identifier unlit = ModelTemplates.CUBE_ORIENTABLE.create(furnace, TextureMapping.orientableCubeOnlyTop(furnace), generators.modelOutput);
			Identifier lit = ModelTemplates.CUBE_ORIENTABLE.createWithSuffix(furnace, "_lit", TextureMapping.orientableCubeOnlyTop(furnace)
					.put(TextureSlot.FRONT, TextureMapping.getBlockTexture(furnace, "_front_lit")), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(furnace)
					.with(PropertyDispatch.initial(AlloyFurnaceBlock.LIT)
							.select(false, BlockModelGenerators.plainVariant(unlit))
							.select(true, BlockModelGenerators.plainVariant(lit)))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
			generators.registerSimpleItemModel(furnace, unlit);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "RedPower alloy models";
		}
	}
}
