package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.CpuBlock;
import com.goodoldtimes.redpower.RedPowerControl;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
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

/** Data of RedPower control: recipes, loot and models of the blocks and items of {@link RedPowerControl}. */
final class RedPowerControlData {
	private RedPowerControlData() {
	}

	private static TagKey<Item> itemTag(String id) {
		return TagKey.create(Registries.ITEM, Identifier.parse(id));
	}

	/** An item of the mod that another class registers. */
	private static Item modItem(String id) {
		return BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		RedPowerDisksData.addProviders(pack);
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
					shaped(RecipeCategory.REDSTONE, RedPowerControl.REDPOWER_CPU_ITEM, 1).pattern("WWW").pattern("RDR").pattern("WBW")
							.define('B', modItem("ribbon_cable"))
							.define('W', itemTag("minecraft:planks"))
							.define('R', modItem("red_doped_wafer"))
							.define('D', Items.DIAMOND_BLOCK)
							.unlockedBy("has_ribbon_cable", has(modItem("ribbon_cable")))
							.save(output, key("redpower_cpu"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "RedPower control recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(RedPowerControl.REDPOWER_CPU);
		}

		@Override
		public String getName() {
			return "RedPower control loot";
		}
	}

	/** The faces are tiles of the original sheet, drawn from it whole ({@code RenderCPU.java:23-39}); every front looks north. */
	static final class Models extends FabricModelProvider {
		private static final String SHEET = GoodOldTimes.id("block/redpower/control").toString();
		/** What flies off a block that breaks: a piece of the sheet would be any tile of it. */
		private static final String PARTICLE = "minecraft:block/stone";
		private static final int[] FROM = {0, 0, 0};
		private static final int[] TO = {16, 16, 16};

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Identifier processor = GoodOldTimes.id("block/redpower_cpu");
			Map<String, double[]> faces = Map.of("down", tile(23), "up", turned(tile(21)), "north", tile(24), "south", tile(22),
					"west", tile(20), "east", tile(20));
			generators.modelOutput.accept(processor, () -> BoxModels.model(BoxModels.BLOCK, BoxModels.textures("particle", PARTICLE, "sheet", SHEET),
					List.of(BoxModels.element(FROM, TO, BoxModels.faces("#sheet", "#sheet", "#sheet"), faces, BoxModels.FACES))));
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(RedPowerControl.REDPOWER_CPU, BlockModelGenerators.plainVariant(processor))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
			generators.registerSimpleItemModel(RedPowerControl.REDPOWER_CPU, processor);
		}

		/** The place of a tile of the sheet, 16 of them to a row, in the 16 x 16 units of a model. */
		private static double[] tile(int index) {
			int column = index % 16;
			int row = index / 16;
			return new double[] {column, row, column + 1, row + 1};
		}

		/** Half a turn: on the top of a block the drawing goes up toward the back. */
		private static double[] turned(double[] tile) {
			return new double[] {tile[2], tile[3], tile[0], tile[1]};
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "RedPower control models";
		}
	}
}
