package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.RedPowerTubes;
import com.google.gson.JsonObject;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of RedPower 2's pneumatic tubes. Recipes: {@code RedPowerMachine-2.0pr5b2/RedPowerMachine.java:283-289}. */
final class RedPowerTubesData {
	private RedPowerTubesData() {
	}

	/** An item of the mod that another class registers. */
	private static Item modItem(String id) {
		return BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(BlockStates::new);
		pack.addProvider(ItemModels::new);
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
					shaped(RecipeCategory.REDSTONE, RedPowerTubes.PNEUMATIC_TUBE, 8).pattern("BGB")
							.define('B', modItem("brass_ingot"))
							.define('G', Items.GLASS)
							.unlockedBy("has_brass_ingot", has(modItem("brass_ingot")))
							.save(output, key("pneumatic_tube"));
					shapeless(RecipeCategory.REDSTONE, RedPowerTubes.REDSTONE_TUBE, 1)
							.requires(RedPowerTubes.PNEUMATIC_TUBE)
							.requires(Items.REDSTONE)
							.unlockedBy("has_pneumatic_tube", has(RedPowerTubes.PNEUMATIC_TUBE))
							.save(output, key("redstone_tube"));
					shapeless(RecipeCategory.REDSTONE, RedPowerTubes.RESTRICTION_TUBE, 1)
							.requires(RedPowerTubes.PNEUMATIC_TUBE)
							.requires(Items.IRON_INGOT)
							.unlockedBy("has_pneumatic_tube", has(RedPowerTubes.PNEUMATIC_TUBE))
							.save(output, key("restriction_tube"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "RedPower tubes recipes";
		}
	}

	/** Empty: what the block drops is its tube and covers, which only the code knows. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			add(RedPowerTubes.TUBE_BLOCK, noDrop());
		}

		@Override
		public String getName() {
			return "RedPower tubes loot";
		}
	}

	/** The block state names only the type of its model, the one of every block with covers: {@code MicroModels} draws it in code. */
	static final class BlockStates implements DataProvider {
		private final PackOutput.PathProvider blockStates;

		BlockStates(FabricPackOutput output) {
			this.blockStates = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "blockstates");
		}

		@Override
		public CompletableFuture<?> run(CachedOutput cache) {
			JsonObject model = new JsonObject();
			model.addProperty("fabric:type", GoodOldTimes.id("microblock").toString());
			JsonObject variants = new JsonObject();
			variants.add("", model);
			JsonObject blockState = new JsonObject();
			blockState.add("variants", variants);
			return DataProvider.saveStable(cache, blockState, blockStates.json(GoodOldTimes.id("redpower_tube")));
		}

		@Override
		public String getName() {
			return "RedPower tubes block states";
		}
	}

	/** The item names only the type of its model, one for the three kinds: the tube is drawn in code. */
	static final class ItemModels implements DataProvider {
		private final PackOutput.PathProvider items;

		ItemModels(FabricPackOutput output) {
			this.items = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "items");
		}

		@Override
		public CompletableFuture<?> run(CachedOutput cache) {
			JsonObject model = new JsonObject();
			model.addProperty("type", GoodOldTimes.id("redpower_tube").toString());
			JsonObject item = new JsonObject();
			item.add("model", model);
			return CompletableFuture.allOf(Stream.of(RedPowerTubes.PNEUMATIC_TUBE, RedPowerTubes.REDSTONE_TUBE, RedPowerTubes.RESTRICTION_TUBE)
					.map(tube -> DataProvider.saveStable(cache, item, items.json(BuiltInRegistries.ITEM.getKey(tube)))).toArray(CompletableFuture[]::new));
		}

		@Override
		public String getName() {
			return "RedPower tubes item models";
		}
	}
}
