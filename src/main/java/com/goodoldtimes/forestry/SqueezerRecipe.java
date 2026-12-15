package com.goodoldtimes.forestry;

import java.util.List;
import java.util.Optional;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.ForestryRecipes.FluidAmount;
import com.goodoldtimes.forestry.ForestryRecipes.MachineInput;
import com.goodoldtimes.forestry.ForestryRecipes.MachineRecipe;
import com.goodoldtimes.forestry.factory.SqueezerRule;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.BuiltInRegistries;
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
 * A recipe of the squeezer, as data: one to nine ingredients pressed into a liquid in {@code time}
 * work steps, sometimes leaving a remnant. {@link SqueezerRule} says when the slots cover it.
 * <p>
 * JSON: {@code {"type":"good-old-times:forestry_squeezer","ingredients":[{"ingredient":"minecraft:apple",
 * "count":1}],"time":10,"fluid":"good-old-times:apple_juice","amount":200,"remnant":{"id":"good-old-times:mulch",
 * "count":1},"chance":40}}; an ingredient's {@code count} may be left out for 1, {@code remnant} and
 * {@code chance} (percent, 0 to 100) come together or not at all.
 */
public record SqueezerRecipe(List<Part> ingredients, int time, FluidAmount liquid, Optional<Remnant> remnant) implements MachineRecipe {
	/** {@code good-old-times:forestry_squeezer}, the id of the type and of the serializer. */
	public static final Identifier ID = GoodOldTimes.id("forestry_squeezer");
	public static final RecipeType<SqueezerRecipe> TYPE = ForestryRecipes.type(ID);

	/** One ingredient and how many items of it, in a single slot, one press takes. */
	public record Part(Ingredient ingredient, int count) {
		private static final Codec<Part> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Ingredient.CODEC.fieldOf("ingredient").forGetter(Part::ingredient),
				ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(Part::count))
				.apply(instance, Part::new));
		private static final StreamCodec<RegistryFriendlyByteBuf, Part> STREAM_CODEC = StreamCodec.composite(
				Ingredient.CONTENTS_STREAM_CODEC, Part::ingredient,
				ByteBufCodecs.VAR_INT, Part::count,
				Part::new);

		private boolean accepts(String item) {
			return ingredient.test(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(item))));
		}
	}

	/** What may be left, with its chance in percent. */
	public record Remnant(ItemStackTemplate item, int chance) {
		private static final MapCodec<Optional<Remnant>> OPTIONAL_CODEC = ForestryRecipes.together(
				ForestryRecipes.RESULT_CODEC.optionalFieldOf("remnant"), ExtraCodecs.intRange(0, 100).optionalFieldOf("chance"),
				Remnant::new, Remnant::item, Remnant::chance);
		private static final StreamCodec<RegistryFriendlyByteBuf, Remnant> STREAM_CODEC = StreamCodec.composite(
				ItemStackTemplate.STREAM_CODEC, Remnant::item,
				ByteBufCodecs.VAR_INT, Remnant::chance,
				Remnant::new);
	}

	private static final MapCodec<SqueezerRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Part.CODEC.listOf(1, SqueezerRule.INPUT_SLOTS).fieldOf("ingredients").forGetter(SqueezerRecipe::ingredients),
			ExtraCodecs.POSITIVE_INT.fieldOf("time").forGetter(SqueezerRecipe::time),
			FluidAmount.MAP_CODEC.forGetter(SqueezerRecipe::liquid),
			Remnant.OPTIONAL_CODEC.forGetter(SqueezerRecipe::remnant))
			.apply(instance, SqueezerRecipe::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, SqueezerRecipe> STREAM_CODEC = StreamCodec.composite(
			Part.STREAM_CODEC.apply(ByteBufCodecs.list(SqueezerRule.INPUT_SLOTS)), SqueezerRecipe::ingredients,
			ByteBufCodecs.VAR_INT, SqueezerRecipe::time,
			FluidAmount.STREAM_CODEC, SqueezerRecipe::liquid,
			ByteBufCodecs.optional(Remnant.STREAM_CODEC), SqueezerRecipe::remnant,
			SqueezerRecipe::new);
	public static final RecipeSerializer<SqueezerRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	public SqueezerRecipe {
		ingredients = List.copyOf(ingredients);
	}

	/**
	 * What {@link SqueezerRule} reads of this recipe.
	 *
	 * @param id this recipe's id, the same at every lookup: another id starts the press over
	 */
	public SqueezerRule.Recipe toRule(String id) {
		return new SqueezerRule.Recipe(id,
				ingredients.stream().map(part -> new SqueezerRule.Ingredient(part::accepts, part.count())).toList(), time,
				new SqueezerRule.Liquid(liquid.fluidId(), liquid.amount()),
				remnant.map(left -> new SqueezerRule.Remnant(ForestryRecipes.itemId(left.item()), left.item().count())).orElse(null),
				remnant.map(Remnant::chance).orElse(0));
	}

	@Override
	public boolean matches(MachineInput input, Level level) {
		return toRule("").matches(input.size(),
				slot -> input.getItem(slot).isEmpty() ? null : ForestryRecipes.itemId(input.getItem(slot)),
				slot -> input.getItem(slot).getCount());
	}

	/** The remnant, chance aside: the press makes a liquid. */
	@Override
	public ItemStack assemble(MachineInput input) {
		return remnant.map(left -> left.item().create()).orElse(ItemStack.EMPTY);
	}

	@Override
	public RecipeSerializer<SqueezerRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<SqueezerRecipe> getType() {
		return TYPE;
	}
}
