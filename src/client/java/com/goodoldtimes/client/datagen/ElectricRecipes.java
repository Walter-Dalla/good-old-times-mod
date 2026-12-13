package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.goodoldtimes.ic2.ElectricShapedRecipe;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.ItemLike;

/**
 * Writes {@code good-old-times:electric_shaped} recipes: the builder for every recipe whose result
 * is an electric item, so that the result is born with the ingredients' charge. A recipe whose
 * result is not electric stays a plain shaped recipe.
 */
public final class ElectricRecipes {
	private ElectricRecipes() {
	}

	/**
	 * Saves an electric shaped recipe under {@code id}. {@code rows} are the pattern's rows separated
	 * by {@code /}; the recipe is unlocked by {@code criterion}, as a vanilla shaped recipe is.
	 */
	public static void shaped(RecipeOutput output, ResourceKey<Recipe<?>> id, ItemLike result, int count, String rows,
			Map<Character, Ingredient> key, String criterionName, Criterion<?> criterion) {
		List<String> pattern = List.of(rows.split("/"));
		ShapedRecipeBuilder builder = ShapedRecipeBuilder.shaped(output.lookup(Registries.ITEM), RecipeCategory.MISC, result, count);
		pattern.forEach(builder::pattern);
		key.forEach(builder::define);
		builder.unlockedBy(criterionName, criterion);
		// The vanilla builder writes the advancement; its shaped recipe is swapped for the electric one.
		builder.save(new Swapping(output, ShapedRecipePattern.of(key, pattern), new ItemStackTemplate(result.asItem(), count)), id);
	}

	/** Passes everything through, with the shaped recipe replaced by an electric one of the same pattern and result. */
	private record Swapping(RecipeOutput output, ShapedRecipePattern pattern, ItemStackTemplate result) implements RecipeOutput {
		@Override
		public void accept(ResourceKey<Recipe<?>> id, Recipe<?> recipe, AdvancementHolder advancement) {
			if (!(recipe instanceof ShapedRecipe shaped)) {
				throw new IllegalStateException("not a shaped recipe: " + id);
			}
			output.accept(id, new ElectricShapedRecipe(new Recipe.CommonInfo(shaped.showNotification()),
					new CraftingRecipe.CraftingBookInfo(shaped.category(), shaped.group()), pattern, result), advancement);
		}

		@Override
		public Advancement.Builder advancement() {
			return output.advancement();
		}

		@Override
		public <S> HolderGetter<S> lookup(ResourceKey<? extends Registry<? extends S>> registry) {
			return output.lookup(registry);
		}

		/** Deprecated in the game, but abstract: passed through as the rest. */
		@Override
		@SuppressWarnings("deprecation")
		public <S> Stream<Holder.Reference<S>> listContextElements(ResourceKey<? extends Registry<? extends S>> registry) {
			return output.listContextElements(registry);
		}

		@Override
		public Identifier getRecipeIdentifier(Identifier identifier) {
			return output.getRecipeIdentifier(identifier);
		}
	}
}
