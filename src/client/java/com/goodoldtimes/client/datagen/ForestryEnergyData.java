package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.core.UprightTurn;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.forestry.ForestryEnergy;
import com.goodoldtimes.forestry.ForestryEngineBlock;
import com.goodoldtimes.forestry.ForestryEngineKind;
import com.goodoldtimes.forestry.ForestryItems;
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
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/**
 * Data of Forestry's engines: their models, loot and recipes. Called from {@link ForestryData#addProviders}.
 */
final class ForestryEnergyData {
	private ForestryEnergyData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/**
	 * Each engine, shaped 3 x 3 on the crafting table: three of its metal (by tag) on top, glass in
	 * the middle, a piston between two of its gears below. Bronze makes the biogas engine, copper
	 * the peat-fired one, tin the electrical one.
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
					engine(ForestryEngineKind.BIOGAS, CoreTags.BRONZE_INGOTS, ForestryItems.BRONZE_GEAR);
					engine(ForestryEngineKind.PEAT_FIRED, ConventionalItemTags.COPPER_INGOTS, ForestryItems.COPPER_GEAR);
					engine(ForestryEngineKind.ELECTRICAL, CoreTags.TIN_INGOTS, ForestryItems.TIN_GEAR);
				}

				private void engine(ForestryEngineKind kind, TagKey<Item> metal, Item gear) {
					shaped(RecipeCategory.MISC, ForestryEnergy.item(kind)).pattern("###").pattern(" X ").pattern("YVY")
							.define('#', metal).define('X', Items.GLASS).define('Y', gear).define('V', Items.PISTON)
							.unlockedBy("has_gear", has(gear))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(kind.id())));
				}
			};
		}

		@Override
		public String getName() {
			return "Forestry energy recipes";
		}
	}

	/** Each engine drops itself. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			for (ForestryEngineKind kind : ForestryEngineKind.values()) {
				dropSelf(ForestryEnergy.block(kind));
			}
		}

		@Override
		public String getName() {
			return "Forestry energy loot";
		}
	}

	/**
	 * Each engine in the world: its boiler, {@code block/<kind>_base}, pointing up and turned by
	 * {@code facing} (the block entity renderer draws the moving parts). The item shows the whole
	 * engine pointing up at rest, {@code block/<kind>}: boiler, cool trunk and piston. The sheets are
	 * 64 x 32 box unwraps ({@link BoxModels#unwrapped}).
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			for (ForestryEngineKind kind : ForestryEngineKind.values()) {
				Identifier base = GoodOldTimes.id("block/" + kind.id() + "_base");
				Identifier whole = GoodOldTimes.id("block/" + kind.id());
				generators.modelOutput.accept(base, () -> baseModel(kind));
				generators.modelOutput.accept(whole, () -> wholeModel(kind));
				generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(ForestryEnergy.block(kind),
						BlockModelGenerators.plainVariant(base)).with(PropertyDispatch.modify(ForestryEngineBlock.FACING).generate(UprightTurn::variant)));
				generators.registerSimpleItemModel(ForestryEnergy.block(kind), whole);
			}
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		/** The boiler alone: 16 x 6 x 16 at the bottom. */
		private static JsonObject baseModel(ForestryEngineKind kind) {
			String base = GoodOldTimes.id("block/" + kind.id() + "_base").toString();
			return BoxModels.model(BoxModels.BLOCK, BoxModels.textures("particle", base, "base", base), List.of(boiler()));
		}

		/** The boiler, the trunk (8 x 12 x 8, from 4 up) and the piston at rest (12 x 4 x 12, on the boiler). */
		private static JsonObject wholeModel(ForestryEngineKind kind) {
			String base = GoodOldTimes.id("block/" + kind.id() + "_base").toString();
			String trunk = GoodOldTimes.id("block/forestry_engine_trunk_low").toString();
			String piston = GoodOldTimes.id("block/" + kind.id() + "_piston").toString();
			// the trunk's bottom is inside the boiler, the piston's bottom lies on the boiler's top
			return BoxModels.model(BoxModels.BLOCK,
					BoxModels.textures("particle", base, "base", base, "trunk", trunk, "piston", piston),
					List.of(boiler(),
							BoxModels.unwrapped("#trunk", new int[] {4, 4, 4}, new int[] {8, 12, 8}, List.of("down"), List.of()),
							BoxModels.unwrapped("#piston", new int[] {2, 6, 2}, new int[] {12, 4, 12}, List.of("down"), List.of())));
		}

		private static JsonObject boiler() {
			return BoxModels.unwrapped("#base", new int[] {0, 0, 0}, new int[] {16, 6, 16}, List.of(),
					List.of("down", "north", "south", "west", "east"));
		}

		@Override
		public String getName() {
			return "Forestry energy models";
		}
	}
}
