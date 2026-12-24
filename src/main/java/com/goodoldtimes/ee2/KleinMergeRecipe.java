package com.goodoldtimes.ee2;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Merging Klein stars in the crafting grid ({@code docs/modpack/equivalent-exchange-2-materiais.md}
 * § Estrelas de Klein): four of one level in a 2 × 2 square, whatever their charge, and nothing else give
 * one of the next level holding the sum of their points, which always fits: it holds what four hold. Its
 * JSON has no field but the type.
 *
 * <p>The original wrote the sum when the result was taken; here the result already carries it.
 */
public class KleinMergeRecipe extends CustomRecipe {
	/** Side of the square; the game hands the recipe the grid trimmed to its occupied rectangle. */
	private static final int SIDE = 2;

	public static final KleinMergeRecipe INSTANCE = new KleinMergeRecipe();
	public static final MapCodec<KleinMergeRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
	public static final StreamCodec<RegistryFriendlyByteBuf, KleinMergeRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
	public static final RecipeSerializer<KleinMergeRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return mergedLevel(input) > 0;
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		int level = mergedLevel(input);
		if (level == 0) {
			return ItemStack.EMPTY;
		}
		long points = 0;
		for (ItemStack star : input.items()) {
			points += KleinStarItem.points(star);
		}
		ItemStack merged = new ItemStack(Ee2Klein.KLEIN_STARS.get(level - KleinStarRule.MIN_LEVEL));
		KleinStarItem.setPoints(merged, points);
		return merged;
	}

	/** The level of the star the grid makes; 0 when it makes none. */
	private static int mergedLevel(CraftingInput input) {
		if (input.width() != SIDE || input.height() != SIDE
				|| !(input.getItem(0).getItem() instanceof KleinStarItem star) || star.level() == KleinStarRule.MAX_LEVEL) {
			return 0;
		}
		for (ItemStack stack : input.items()) {
			if (!stack.is(star)) {
				return 0;
			}
		}
		return star.level() + 1;
	}

	@Override
	public RecipeSerializer<KleinMergeRecipe> getSerializer() {
		return SERIALIZER;
	}
}
