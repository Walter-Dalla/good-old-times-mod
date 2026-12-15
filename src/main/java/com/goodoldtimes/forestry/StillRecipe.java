package com.goodoldtimes.forestry;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.ForestryRecipes.FluidAmount;
import com.goodoldtimes.forestry.ForestryRecipes.MachineInput;
import com.goodoldtimes.forestry.ForestryRecipes.MachineRecipe;
import com.goodoldtimes.forestry.factory.StillRule;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * A recipe of the still, as data: each of the {@code time} steps of a batch turns {@code input} into
 * {@code output}.
 * <p>
 * JSON: {@code {"type":"good-old-times:forestry_still","time":100,"input":{"fluid":"good-old-times:biomass",
 * "amount":10},"output":{"fluid":"good-old-times:biofuel","amount":3}}}.
 */
public record StillRecipe(int time, FluidAmount input, FluidAmount output) implements MachineRecipe {
	/** {@code good-old-times:forestry_still}, the id of the type and of the serializer. */
	public static final Identifier ID = GoodOldTimes.id("forestry_still");
	public static final RecipeType<StillRecipe> TYPE = ForestryRecipes.type(ID);

	private static final MapCodec<StillRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			ExtraCodecs.POSITIVE_INT.fieldOf("time").forGetter(StillRecipe::time),
			FluidAmount.MAP_CODEC.fieldOf("input").forGetter(StillRecipe::input),
			FluidAmount.MAP_CODEC.fieldOf("output").forGetter(StillRecipe::output))
			.apply(instance, StillRecipe::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, StillRecipe> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, StillRecipe::time,
			FluidAmount.STREAM_CODEC, StillRecipe::input,
			FluidAmount.STREAM_CODEC, StillRecipe::output,
			StillRecipe::new);
	public static final RecipeSerializer<StillRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	/** What {@link StillRule} reads of this recipe. */
	public StillRule.Recipe toRule() {
		return new StillRule.Recipe(input.fluidId(), input.amount(), output.fluidId(), output.amount(), time);
	}

	/** The tank holds the liquid, in any amount: the rule waits for a whole batch. */
	@Override
	public boolean matches(MachineInput tank, Level level) {
		return input.fluidId().equals(tank.fluid());
	}

	/** No item: the batch makes a liquid. */
	@Override
	public ItemStack assemble(MachineInput tank) {
		return ItemStack.EMPTY;
	}

	@Override
	public RecipeSerializer<StillRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<StillRecipe> getType() {
		return TYPE;
	}
}
