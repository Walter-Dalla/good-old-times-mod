package com.goodoldtimes.forestry;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.ForestryRecipes.MachineInput;
import com.goodoldtimes.forestry.ForestryRecipes.MachineRecipe;
import com.goodoldtimes.forestry.factory.MoistenerRule;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * A recipe of the moistener, as data: one {@code ingredient} becomes {@code result} in {@code time}
 * ticks at speed 1.
 * <p>
 * JSON: {@code {"type":"good-old-times:forestry_moistener","ingredient":"minecraft:wheat_seeds",
 * "result":{"id":"minecraft:mycelium","count":1},"time":5000}}.
 */
public record MoistenerRecipe(Ingredient ingredient, ItemStackTemplate result, int time) implements MachineRecipe {
	/** {@code good-old-times:forestry_moistener}, the id of the type and of the serializer. */
	public static final Identifier ID = GoodOldTimes.id("forestry_moistener");
	public static final RecipeType<MoistenerRecipe> TYPE = ForestryRecipes.type(ID);

	private static final MapCodec<MoistenerRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Ingredient.CODEC.fieldOf("ingredient").forGetter(MoistenerRecipe::ingredient),
			ForestryRecipes.RESULT_CODEC.fieldOf("result").forGetter(MoistenerRecipe::result),
			ExtraCodecs.POSITIVE_INT.fieldOf("time").forGetter(MoistenerRecipe::time))
			.apply(instance, MoistenerRecipe::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, MoistenerRecipe> STREAM_CODEC = StreamCodec.composite(
			Ingredient.CONTENTS_STREAM_CODEC, MoistenerRecipe::ingredient,
			ItemStackTemplate.STREAM_CODEC, MoistenerRecipe::result,
			ByteBufCodecs.VAR_INT, MoistenerRecipe::time,
			MoistenerRecipe::new);
	public static final RecipeSerializer<MoistenerRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	/**
	 * What {@link MoistenerRule} reads of this recipe.
	 *
	 * @param resource the stack that matched: another item of the same tag is another recipe to the rule
	 */
	public MoistenerRule.Recipe toRule(ItemStack resource) {
		return new MoistenerRule.Recipe(ForestryRecipes.itemId(resource),
				new MoistenerRule.Product(ForestryRecipes.itemId(result), result.count()), time);
	}

	@Override
	public boolean matches(MachineInput input, Level level) {
		return ingredient.test(input.getItem(0));
	}

	/** A new stack of the result; the input is not touched. */
	@Override
	public ItemStack assemble(MachineInput input) {
		return result.create();
	}

	@Override
	public RecipeSerializer<MoistenerRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<MoistenerRecipe> getType() {
		return TYPE;
	}
}
