package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.forestry.FermenterRecipe;
import com.goodoldtimes.forestry.ForestryBrewing;
import com.goodoldtimes.forestry.ForestryContainers;
import com.goodoldtimes.forestry.ForestryFluids;
import com.goodoldtimes.forestry.ForestryItems;
import com.goodoldtimes.forestry.ForestryRecipes;
import com.goodoldtimes.forestry.ForestryRecipes.FluidAmount;
import com.goodoldtimes.forestry.LiquidContainerItem;
import com.goodoldtimes.forestry.SqueezerRecipe;
import com.goodoldtimes.forestry.StillRecipe;
import com.goodoldtimes.forestry.factory.LiquidContainers;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Data of Forestry's fermenter, still and squeezer, and the recipes they run. Called from {@link ForestryData}. */
final class ForestryBrewingData {
	private ForestryBrewingData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(MachineRecipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/**
	 * The three machines, shaped 3 x 3 on the crafting table around a sturdy machine: the fermenter
	 * and the still with glass on the four sides and bronze gears or redstone in the corners, the
	 * squeezer with tin ingots down the left and right columns and glass at the top and bottom centre.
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
					machine(ForestryBrewing.FERMENTER_ITEM, ForestryBrewing.FERMENTER_ID, "#Y#", tag(ForestryData.BRONZE_GEARS));
					machine(ForestryBrewing.STILL_ITEM, ForestryBrewing.STILL_ID, "#Y#", Ingredient.of(Items.REDSTONE));
					machine(ForestryBrewing.SQUEEZER_ITEM, ForestryBrewing.SQUEEZER_ID, "XYX", tag(CoreTags.TIN_INGOTS));
				}

				private void machine(ItemLike result, String id, String middle, Ingredient corner) {
					shaped(RecipeCategory.MISC, result).pattern("X#X").pattern(middle).pattern("X#X")
							.define('#', Items.GLASS).define('X', corner).define('Y', ForestryItems.STURDY_MACHINE)
							.unlockedBy("has_sturdy_machine", has(ForestryItems.STURDY_MACHINE))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id)));
				}
			};
		}

		@Override
		public String getName() {
			return "Forestry brewing recipes";
		}
	}

	/** Each machine drops itself. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(ForestryBrewing.FERMENTER);
			dropSelf(ForestryBrewing.STILL);
			dropSelf(ForestryBrewing.SQUEEZER);
		}

		@Override
		public String getName() {
			return "Forestry brewing loot";
		}
	}

	/** Each machine's models, by {@link ForestryBottlingData#machineModels}. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			ForestryBottlingData.machineModels(generators, ForestryBrewing.FERMENTER, ForestryBrewing.FERMENTER_ID);
			ForestryBottlingData.machineModels(generators, ForestryBrewing.STILL, ForestryBrewing.STILL_ID);
			ForestryBottlingData.machineModels(generators, ForestryBrewing.SQUEEZER, ForestryBrewing.SQUEEZER_ID);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "Forestry brewing models";
		}
	}

	/**
	 * What the three machines make, one file per recipe in the folder of its type
	 * ({@code forestry_fermenter/}, {@code forestry_still/}, {@code forestry_squeezer/}).
	 */
	static final class MachineRecipes extends FabricRecipeProvider {
		/** Work steps of every squeezer recipe. */
		private static final int SQUEEZER_TIME = 10;

		MachineRecipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					ferment("saplings", tag(ItemTags.SAPLINGS), 800);
					ferment("cactus", Ingredient.of(Items.CACTUS), 200);
					ferment("wheat", Ingredient.of(Items.WHEAT), 100);
					ferment("sugar_cane", Ingredient.of(Items.SUGAR_CANE), 200);
					ferment("brown_mushroom", Ingredient.of(Items.BROWN_MUSHROOM), 200);
					ferment("red_mushroom", Ingredient.of(Items.RED_MUSHROOM), 200);

					save(StillRecipe.ID, "biofuel", new StillRecipe(100, new FluidAmount(ForestryFluids.BIOMASS, 10),
							new FluidAmount(ForestryFluids.BIOFUEL, 3)));

					squeeze("apple", Ingredient.of(Items.APPLE), ForestryFluids.APPLE_JUICE, 200, ForestryRecipes.MULCH, 40);
					squeeze("seeds", tag(ConventionalItemTags.SEEDS), ForestryFluids.SEED_OIL, 100, null, 0);
					squeeze("cactus", Ingredient.of(Items.CACTUS), Fluids.WATER, 500, null, 0);
					for (LiquidContainerItem can : ForestryContainers.all()) {
						if (can.row() != null && can.row().empty().equals(itemId(ForestryContainers.CAN))) {
							squeeze(Identifier.parse(itemId(can)).getPath(), Ingredient.of(can),
									BuiltInRegistries.FLUID.getValue(Identifier.parse(can.row().fluid())), LiquidContainers.UNITS,
									CoreItems.TIN_INGOT, 5);
						}
					}
				}

				/** One resource with each of the three liquids: water plain, apple juice and honey half as much again. */
				private void ferment(String name, Ingredient resource, int value) {
					ferment(name + "_with_water", resource, value, Fluids.WATER, 1.0F);
					ferment(name + "_with_apple_juice", resource, value, ForestryFluids.APPLE_JUICE, 1.5F);
					ferment(name + "_with_honey", resource, value, ForestryFluids.HONEY, 1.5F);
				}

				private void ferment(String name, Ingredient resource, int value, Fluid liquid, float modifier) {
					save(FermenterRecipe.ID, name, new FermenterRecipe(resource, value, liquid, modifier, ForestryFluids.BIOMASS));
				}

				/** @param remnant what may be left with {@code chance} percent, or null for nothing */
				private void squeeze(String name, Ingredient ingredient, Fluid liquid, int amount, @Nullable ItemLike remnant, int chance) {
					save(SqueezerRecipe.ID, name, new SqueezerRecipe(List.of(new SqueezerRecipe.Part(ingredient, 1)), SQUEEZER_TIME,
							new FluidAmount(liquid, amount), remnant == null ? Optional.empty()
									: Optional.of(new SqueezerRecipe.Remnant(new ItemStackTemplate(remnant.asItem()), chance))));
				}

				private void save(Identifier type, String name, Recipe<?> recipe) {
					output.accept(ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(type.getPath() + "/" + name)), recipe, null);
				}
			};
		}

		private static String itemId(ItemLike item) {
			return BuiltInRegistries.ITEM.getKey(item.asItem()).toString();
		}

		@Override
		public String getName() {
			return "Forestry brewing machine recipes";
		}
	}
}
