package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.compactsolars.CompactSolars;
import com.goodoldtimes.compactsolars.SolarArrayKind;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Generators;
import com.goodoldtimes.ic2.energy.TransformerTier;
import com.goodoldtimes.ic2.generator.GeneratorKind;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;

/**
 * Data of Compact Solars: recipes, loot tables and models of the three arrays. The mining tags come from
 * {@code CoreBlocks.register} through {@code CoreData}.
 */
final class CompactSolarsData {
	private CompactSolarsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/**
	 * Each array from eight of the level below around a transformer ({@code SSS / SXS / SSS}): the
	 * IC2 solar panel and the LV transformer, then the LV array and the MV transformer, then the MV
	 * array and the HV transformer. Each recipe id is its result's id.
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
					array(SolarArrayKind.LV, Ic2Generators.item(GeneratorKind.SOLAR_PANEL), Ic2.transformerItem(TransformerTier.LV));
					array(SolarArrayKind.MV, CompactSolars.item(SolarArrayKind.LV), Ic2.transformerItem(TransformerTier.MV));
					array(SolarArrayKind.HV, CompactSolars.item(SolarArrayKind.MV), Ic2.transformerItem(TransformerTier.HV));
				}

				private void array(SolarArrayKind kind, Item surround, Item middle) {
					shaped(RecipeCategory.MISC, CompactSolars.item(kind))
							.pattern("SSS").pattern("SXS").pattern("SSS")
							.define('S', surround).define('X', middle)
							.unlockedBy("has_" + BuiltInRegistries.ITEM.getKey(surround).getPath(), has(surround))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(kind.id())));
				}
			};
		}

		@Override
		public String getName() {
			return "Compact Solars recipes";
		}
	}

	/** Each array drops itself; the item in its slot spills on its own. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			for (SolarArrayKind kind : SolarArrayKind.values()) {
				dropSelf(CompactSolars.block(kind));
			}
		}

		@Override
		public String getName() {
			return "Compact Solars loot";
		}
	}

	/** One cube per array, {@code block/<id>_top}, {@code _bottom} and {@code _side}; the item shows the cube. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			for (SolarArrayKind kind : SolarArrayKind.values()) {
				Block block = CompactSolars.block(kind);
				Identifier model = TexturedModel.CUBE_BOTTOM_TOP.create(block, generators.modelOutput);
				generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(model)));
				generators.registerSimpleItemModel(block, model);
			}
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "Compact Solars models";
		}
	}
}
