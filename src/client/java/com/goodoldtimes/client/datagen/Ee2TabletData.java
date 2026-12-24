package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.Ee2Tablet;
import com.goodoldtimes.ee2.TransmutationTabletBlock;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.recipe.v1.ingredient.DefaultCustomIngredients;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/** Data of the transmutation tablet of Equivalent Exchange 2 ({@link Ee2Tablet}): models, loot and recipes. */
final class Ee2TabletData {
	private Ee2TabletData() {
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
					shaped(RecipeCategory.MISC, Ee2Tablet.PORTABLE_TRANSMUTATION_TABLET).pattern("DSD").pattern("STS").pattern("DSD")
							.define('D', Ee2Materials.DARK_MATTER_BLOCK_ITEM)
							.define('S', Items.STONE)
							.define('T', Ee2Tablet.TRANSMUTATION_TABLET_ITEM)
							.unlockedBy("has_transmutation_tablet", has(Ee2Tablet.TRANSMUTATION_TABLET_ITEM))
							.save(output, key("portable_transmutation_tablet"));
					tome("alchemical_tome", "LMH", "HML");
					tome("alchemical_tome_mirrored", "HML", "LMH");
				}

				/** Both stars must be full: the original asks for the damage that shows a full charge. */
				private void tome(String id, String top, String bottom) {
					Ingredient fullStar = DefaultCustomIngredients.components(Ingredient.of(Ee2Klein.KLEIN_STAR_OMEGA),
							components -> components.set(Ee2Components.KLEIN_POINTS, Ee2Klein.KLEIN_STAR_OMEGA.capacity()));
					shaped(RecipeCategory.MISC, Ee2Tablet.ALCHEMICAL_TOME).pattern(top).pattern("KBK").pattern(bottom)
							.define('L', Ee2Materials.LOW_COVALENCE_DUST)
							.define('M', Ee2Materials.MEDIUM_COVALENCE_DUST)
							.define('H', Ee2Materials.HIGH_COVALENCE_DUST)
							.define('K', fullStar)
							.define('B', Items.BOOK)
							.unlockedBy("has_klein_star_omega", has(Ee2Klein.KLEIN_STAR_OMEGA))
							.save(output, key(id));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 transmutation tablet recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(Ee2Tablet.TRANSMUTATION_TABLET);
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 transmutation tablet loot";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		/** A plate; each side shows the lowest rows of its texture, as in 1.2.5. */
		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Identifier plate = GoodOldTimes.id("block/transmutation_tablet");
			generators.modelOutput.accept(plate, () -> BoxModels.model(BoxModels.BLOCK,
					BoxModels.textures("particle", plate + "_top", "top", plate + "_top", "side", plate + "_side", "bottom", plate + "_bottom"),
					List.of(BoxModels.element(new double[] {0, 0, 0}, new double[] {16, TransmutationTabletBlock.HEIGHT, 16},
							BoxModels.faces("#bottom", "#top", "#side"), Map.of(), List.of("down")))));
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(Ee2Tablet.TRANSMUTATION_TABLET,
					BlockModelGenerators.plainVariant(plate)));
			generators.registerSimpleItemModel(Ee2Tablet.TRANSMUTATION_TABLET, plate);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(Ee2Tablet.PORTABLE_TRANSMUTATION_TABLET, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Tablet.ALCHEMICAL_TOME, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 transmutation tablet models";
		}
	}
}
