package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.core.UprightTurn;
import com.goodoldtimes.client.forestry.ForestryEngineGeometry;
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
	 * engine pointing up, a quarter through its stroke and cool, {@code block/<kind>}: the boxes of
	 * {@link ForestryEngineGeometry#boxes}. The sheets are 64 x 32 box unwraps ({@link BoxModels#unwrapped}).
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

		/** Every box of the engine at the item's progress, on whole pixels (the piston is 0.005 off). */
		private static JsonObject wholeModel(ForestryEngineKind kind) {
			String base = GoodOldTimes.id("block/" + kind.id() + "_base").toString();
			String trunk = GoodOldTimes.id("block/forestry_engine_trunk_low").toString();
			String piston = GoodOldTimes.id("block/" + kind.id() + "_piston").toString();
			String extension = GoodOldTimes.id("block/" + kind.id() + "_extension").toString();
			return BoxModels.model(BoxModels.BLOCK,
					BoxModels.textures("particle", base, "base", base, "trunk", trunk, "piston", piston, "extension", extension),
					ForestryEngineGeometry.boxes(ForestryEngineGeometry.ITEM_PROGRESS).stream().map(Models::element).toList());
		}

		/** The faces left out are inside the other boxes: the trunk's bottom, the top and the bottom of a bellows slice. */
		private static JsonObject element(ForestryEngineGeometry.Box box) {
			int[] from = new int[3];
			int[] size = new int[3];
			for (int axis = 0; axis < 3; axis++) {
				from[axis] = Math.round(box.corners()[axis]);
				size[axis] = Math.round(box.corners()[axis + 3]) - from[axis];
			}
			return switch (box.part()) {
				case BOILER -> boiler();
				case PISTON -> BoxModels.unwrapped("#piston", from, size, List.of(), List.of());
				case SLICE -> BoxModels.unwrapped("#extension", from, size, List.of("down", "up"), List.of());
				case TRUNK -> BoxModels.unwrapped("#trunk", from, size, List.of("down"), List.of());
			};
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
