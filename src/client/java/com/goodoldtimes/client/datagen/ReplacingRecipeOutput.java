package com.goodoldtimes.client.datagen;

import java.util.stream.Stream;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;

/**
 * Passes everything through, with the recipe a builder made replaced by {@code recipe} (the
 * vanilla builders write only a plain result); the builder's unlock advancement is kept.
 */
record ReplacingRecipeOutput(RecipeOutput output, Recipe<?> recipe) implements RecipeOutput {
	@Override
	public void accept(ResourceKey<Recipe<?>> id, Recipe<?> built, AdvancementHolder advancement) {
		if (built.getClass() != recipe.getClass()) {
			throw new IllegalStateException("the builder made " + built.getClass().getSimpleName() + " for " + id);
		}
		output.accept(id, recipe, advancement);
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
