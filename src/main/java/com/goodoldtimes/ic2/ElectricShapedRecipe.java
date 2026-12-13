package com.goodoldtimes.ic2;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;

/**
 * A shaped crafting recipe whose electric result is born with the summed charge of the electric
 * ingredients, cut to its max charge ({@code docs/modpack/industrialcraft-2-itens.md} § Receitas).
 * Its JSON has the fields of {@code minecraft:crafting_shaped}; only the type differs. It stays a
 * {@link ShapedRecipe}, so the recipe book places it as one.
 */
public class ElectricShapedRecipe extends ShapedRecipe {
	public static final MapCodec<ElectricShapedRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Recipe.CommonInfo.MAP_CODEC.forGetter(recipe -> recipe.commonInfo),
			CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(recipe -> recipe.bookInfo),
			ShapedRecipePattern.MAP_CODEC.forGetter(recipe -> recipe.pattern),
			ItemStackTemplate.CODEC.fieldOf("result").forGetter(recipe -> recipe.result))
			.apply(instance, ElectricShapedRecipe::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, ElectricShapedRecipe> STREAM_CODEC = StreamCodec.composite(
			Recipe.CommonInfo.STREAM_CODEC, recipe -> recipe.commonInfo,
			CraftingRecipe.CraftingBookInfo.STREAM_CODEC, recipe -> recipe.bookInfo,
			ShapedRecipePattern.STREAM_CODEC, recipe -> recipe.pattern,
			ItemStackTemplate.STREAM_CODEC, recipe -> recipe.result,
			ElectricShapedRecipe::new);

	/**
	 * Typed for {@link ShapedRecipe}, as {@link ShapedRecipe#getSerializer()} requires; it reads and
	 * writes only recipes of this class.
	 */
	public static final RecipeSerializer<ShapedRecipe> SERIALIZER = new RecipeSerializer<>(
			MAP_CODEC.xmap(recipe -> recipe, recipe -> (ElectricShapedRecipe) recipe),
			STREAM_CODEC.map(recipe -> recipe, recipe -> (ElectricShapedRecipe) recipe));

	/** Kept here too: the parent's copies are private and the codecs above read them. */
	private final ShapedRecipePattern pattern;
	private final ItemStackTemplate result;

	public ElectricShapedRecipe(Recipe.CommonInfo commonInfo, CraftingRecipe.CraftingBookInfo bookInfo, ShapedRecipePattern pattern,
			ItemStackTemplate result) {
		super(commonInfo, bookInfo, pattern, result);
		this.pattern = pattern;
		this.result = result;
	}

	@Override
	public RecipeSerializer<ShapedRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		ItemStack crafted = super.assemble(input);
		int charge = 0;
		for (ItemStack ingredient : input.items()) {
			if (Ic2Electric.isElectric(ingredient)) {
				charge += Ic2Electric.charge(ingredient);
			}
		}
		if (charge > 0) {
			Ic2Electric.charge(crafted, charge, Integer.MAX_VALUE, true, false);
		}
		return crafted;
	}
}
