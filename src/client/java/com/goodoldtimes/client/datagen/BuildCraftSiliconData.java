package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.AssemblyRecipe;
import com.goodoldtimes.buildcraft.BuildCraftSilicon;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/**
 * Data of BuildCraft Silicon and the gates: the assembly table, the chipsets and the gates.
 * Called from {@link BuildCraftData#addProviders}.
 */
final class BuildCraftSiliconData {
	private BuildCraftSiliconData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(AssemblyRecipes::new);
	}

	/** Saves one assembly recipe as {@code good-old-times:assembly/<path of the result>}. No advancement. */
	static void assembly(RecipeOutput output, List<Item> ingredients, int energy, Item result, int count) {
		String name = BuiltInRegistries.ITEM.getKey(result).getPath();
		ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(AssemblyRecipe.ID.getPath() + "/" + name));
		output.accept(key, new AssemblyRecipe(ingredients, energy, new ItemStackTemplate(result, count)), null);
	}

	/** The assembly table's recipes of BuildCraft 3.1.5. */
	static final class AssemblyRecipes extends FabricRecipeProvider {
		AssemblyRecipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					assembly(output, List.of(Items.REDSTONE), 10000, BuildCraftSilicon.REDSTONE_CHIPSET, 1);
					assembly(output, List.of(Items.REDSTONE, Items.IRON_INGOT), 20000, BuildCraftSilicon.REDSTONE_IRON_CHIPSET, 1);
					assembly(output, List.of(Items.REDSTONE, Items.GOLD_INGOT), 40000, BuildCraftSilicon.REDSTONE_GOLDEN_CHIPSET, 1);
					assembly(output, List.of(Items.REDSTONE, Items.DIAMOND), 80000, BuildCraftSilicon.REDSTONE_DIAMOND_CHIPSET, 1);
				}
			};
		}

		@Override
		public String getName() {
			return "BuildCraft Silicon assembly recipes";
		}
	}
}
