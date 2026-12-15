package com.goodoldtimes.forestry;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.ForestryRecipes.MachineInput;
import com.goodoldtimes.forestry.ForestryRecipes.MachineRecipe;
import com.goodoldtimes.forestry.factory.FermenterRule;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/**
 * A recipe of the fermenter, as data: one {@code ingredient} ferments {@code value} units of
 * {@code fluid}, each giving {@code modifier} units of the fluid {@code result}.
 * <p>
 * JSON: {@code {"type":"good-old-times:forestry_fermenter","ingredient":"#minecraft:saplings","value":800,
 * "fluid":"minecraft:water","modifier":1.0,"result":"good-old-times:biomass"}}; {@code value} and
 * {@code modifier} are above 0.
 */
public record FermenterRecipe(Ingredient ingredient, int value, Fluid fluid, float modifier, Fluid result) implements MachineRecipe {
	/** {@code good-old-times:forestry_fermenter}, the id of the type and of the serializer. */
	public static final Identifier ID = GoodOldTimes.id("forestry_fermenter");
	public static final RecipeType<FermenterRecipe> TYPE = ForestryRecipes.type(ID);

	private static final MapCodec<FermenterRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Ingredient.CODEC.fieldOf("ingredient").forGetter(FermenterRecipe::ingredient),
			ExtraCodecs.POSITIVE_INT.fieldOf("value").forGetter(FermenterRecipe::value),
			ForestryRecipes.FLUID_CODEC.fieldOf("fluid").forGetter(FermenterRecipe::fluid),
			ExtraCodecs.POSITIVE_FLOAT.fieldOf("modifier").forGetter(FermenterRecipe::modifier),
			ForestryRecipes.FLUID_CODEC.fieldOf("result").forGetter(FermenterRecipe::result))
			.apply(instance, FermenterRecipe::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, FermenterRecipe> STREAM_CODEC = StreamCodec.composite(
			Ingredient.CONTENTS_STREAM_CODEC, FermenterRecipe::ingredient,
			ByteBufCodecs.VAR_INT, FermenterRecipe::value,
			ForestryRecipes.FLUID_STREAM_CODEC, FermenterRecipe::fluid,
			ByteBufCodecs.FLOAT, FermenterRecipe::modifier,
			ForestryRecipes.FLUID_STREAM_CODEC, FermenterRecipe::result,
			FermenterRecipe::new);
	public static final RecipeSerializer<FermenterRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	/** What {@link FermenterRule} reads of this recipe, once the item and the liquid matched. */
	public FermenterRule.Recipe toRule() {
		return new FermenterRule.Recipe(value, modifier, ForestryRecipes.fluidId(result));
	}

	/** The resource is the first stack and the tank holds the liquid. */
	@Override
	public boolean matches(MachineInput input, Level level) {
		return ForestryRecipes.fluidId(fluid).equals(input.fluid()) && ingredient.test(input.getItem(0));
	}

	/** No item: the batch makes a liquid. */
	@Override
	public ItemStack assemble(MachineInput input) {
		return ItemStack.EMPTY;
	}

	@Override
	public RecipeSerializer<FermenterRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<FermenterRecipe> getType() {
		return TYPE;
	}
}
