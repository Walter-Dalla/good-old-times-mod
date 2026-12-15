package com.goodoldtimes.forestry;

import java.util.Optional;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.ForestryRecipes.FluidAmount;
import com.goodoldtimes.forestry.ForestryRecipes.MachineInput;
import com.goodoldtimes.forestry.ForestryRecipes.MachineRecipe;
import com.goodoldtimes.forestry.factory.CarpenterRule;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;

/**
 * A recipe of the carpenter, as data: a shaped pattern of the 3 x 3 grid, anywhere in it and
 * mirrored too, with a liquid and a box when it asks for them.
 * <p>
 * JSON: {@code {"type":"good-old-times:forestry_carpenter","time":10,"fluid":"minecraft:water","amount":250,
 * "box":"<ingredient>","pattern":["#","#"],"key":{"#":"#minecraft:logs"},
 * "result":{"id":"good-old-times:impregnated_stick","count":2}}}; {@code fluid} and {@code amount} come
 * together or not at all, {@code box} may be left out, {@code pattern} and {@code key} are the ones of the
 * game's shaped recipe.
 */
public record CarpenterRecipe(int time, Optional<FluidAmount> liquid, Optional<Ingredient> box, ShapedRecipePattern pattern,
		ItemStackTemplate result) implements MachineRecipe {
	/** {@code good-old-times:forestry_carpenter}, the id of the type and of the serializer. */
	public static final Identifier ID = GoodOldTimes.id("forestry_carpenter");
	public static final RecipeType<CarpenterRecipe> TYPE = ForestryRecipes.type(ID);

	/** Width and height of the grid. */
	private static final int GRID_SIDE = 3;

	private static final MapCodec<CarpenterRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			ExtraCodecs.POSITIVE_INT.fieldOf("time").forGetter(CarpenterRecipe::time),
			ForestryRecipes.together(ForestryRecipes.FLUID_CODEC.optionalFieldOf("fluid"), ExtraCodecs.POSITIVE_INT.optionalFieldOf("amount"),
					FluidAmount::new, FluidAmount::fluid, FluidAmount::amount).forGetter(CarpenterRecipe::liquid),
			Ingredient.CODEC.optionalFieldOf("box").forGetter(CarpenterRecipe::box),
			ShapedRecipePattern.MAP_CODEC.forGetter(CarpenterRecipe::pattern),
			ForestryRecipes.RESULT_CODEC.fieldOf("result").forGetter(CarpenterRecipe::result))
			.apply(instance, CarpenterRecipe::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, CarpenterRecipe> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, CarpenterRecipe::time,
			ByteBufCodecs.optional(FluidAmount.STREAM_CODEC), CarpenterRecipe::liquid,
			Ingredient.OPTIONAL_CONTENTS_STREAM_CODEC, CarpenterRecipe::box,
			ShapedRecipePattern.STREAM_CODEC, CarpenterRecipe::pattern,
			ItemStackTemplate.STREAM_CODEC, CarpenterRecipe::result,
			CarpenterRecipe::new);
	public static final RecipeSerializer<CarpenterRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	/**
	 * What {@link CarpenterRule} reads of this recipe.
	 *
	 * @param boxStack the stack of the box slot, which this recipe uses only when it asks for a box
	 */
	public CarpenterRule.Recipe toRule(ItemStack boxStack) {
		return new CarpenterRule.Recipe(new CarpenterRule.Product(ForestryRecipes.itemId(result), result.count()), time,
				liquid.map(FluidAmount::fluidId).orElse(null), liquid.map(FluidAmount::amount).orElse(0),
				box.isPresent() ? ForestryRecipes.itemId(boxStack) : null);
	}

	/** The first nine stacks are the grid, row by row, and the next one the box. An empty grid matches nothing. */
	@Override
	public boolean matches(MachineInput input, Level level) {
		CraftingInput grid = CraftingInput.of(GRID_SIDE, GRID_SIDE, input.stacks().subList(0, CarpenterRule.GRID_SLOTS));
		return !grid.isEmpty() && pattern.matches(grid)
				&& (box.isEmpty() || box.get().test(input.getItem(CarpenterRule.BOX_SLOT)));
	}

	/** A new stack of the result; the input is not touched. */
	@Override
	public ItemStack assemble(MachineInput input) {
		return result.create();
	}

	@Override
	public RecipeSerializer<CarpenterRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<CarpenterRecipe> getType() {
		return TYPE;
	}
}
