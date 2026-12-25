package com.goodoldtimes.redpower;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.base.AlloyMatch;
import com.goodoldtimes.redpower.micro.MicroMaterials;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * A recipe of the alloy furnace, as data: one to nine ingredients, each with how many items it
 * takes, and the result. {@link AlloyMatch} says when the input slots cover it and what it leaves
 * in them.
 * <p>
 * JSON: {@code {"type":"good-old-times:alloy_smelting","ingredients":[{"ingredient":"#c:ingots/tin",
 * "count":1},{"ingredient":"#c:ingots/copper","count":3}],"result":{"id":"good-old-times:brass_ingot",
 * "count":4}}}; {@code count} is 1 to 64 and may be left out for 1. The recipes are never shown in a
 * recipe book.
 */
public final class AlloyRecipe implements Recipe<AlloyRecipe.Input> {
	/** The most ingredients a recipe may have: one per input slot. */
	public static final int MAX_INGREDIENTS = 9;
	/** The largest count of one ingredient. */
	public static final int MAX_COUNT = 64;

	/** {@code good-old-times:alloy_smelting}, the id of the type and of the serializer. */
	public static final Identifier ID = GoodOldTimes.id("alloy_smelting");

	public static final RecipeType<AlloyRecipe> TYPE = new RecipeType<>() {
		@Override
		public String toString() {
			return ID.toString();
		}
	};

	/** One ingredient and how many items of it one operation takes. */
	public record Part(Ingredient ingredient, int count) {
		private static final Codec<Part> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Ingredient.CODEC.fieldOf("ingredient").forGetter(Part::ingredient),
				Codec.intRange(1, MAX_COUNT).optionalFieldOf("count", 1).forGetter(Part::count))
				.apply(instance, Part::new));
		private static final StreamCodec<RegistryFriendlyByteBuf, Part> STREAM_CODEC = StreamCodec.composite(
				Ingredient.CONTENTS_STREAM_CODEC, Part::ingredient,
				ByteBufCodecs.VAR_INT, Part::count,
				Part::new);
	}

	/** The furnace's input slots, the empty ones included. */
	public record Input(List<ItemStack> stacks) implements RecipeInput {
		@Override
		public ItemStack getItem(int slot) {
			return stacks.get(slot);
		}

		@Override
		public int size() {
			return stacks.size();
		}
	}

	private static final MapCodec<AlloyRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Part.CODEC.listOf(1, MAX_INGREDIENTS).fieldOf("ingredients").forGetter(AlloyRecipe::ingredients),
			ItemStackTemplate.CODEC.fieldOf("result").forGetter(AlloyRecipe::result))
			.apply(instance, AlloyRecipe::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, AlloyRecipe> STREAM_CODEC = StreamCodec.composite(
			Part.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_INGREDIENTS)), AlloyRecipe::ingredients,
			ItemStackTemplate.STREAM_CODEC, AlloyRecipe::result,
			AlloyRecipe::new);

	public static final RecipeSerializer<AlloyRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	private final List<Part> ingredients;
	private final ItemStackTemplate result;
	private final List<AlloyMatch.Need<Ingredient>> needs;

	public AlloyRecipe(List<Part> ingredients, ItemStackTemplate result) {
		this.ingredients = List.copyOf(ingredients);
		this.result = result;
		this.needs = this.ingredients.stream().map(part -> new AlloyMatch.Need<>(part.ingredient(), part.count())).toList();
	}

	/** The recipe the furnace makes of {@code input}: among those that match, the one with the lowest id. */
	public static Optional<RecipeHolder<AlloyRecipe>> find(ServerLevel level, Input input) {
		if (input.isEmpty()) {
			return Optional.empty();
		}
		return AlloyMatch.choose(level.recipeAccess().getAllOfType(TYPE), holder -> holder.id().identifier().toString(),
				holder -> holder.value().matches(input, level));
	}

	public List<Part> ingredients() {
		return ingredients;
	}

	public ItemStackTemplate result() {
		return result;
	}

	@Override
	public boolean matches(Input input, Level level) {
		return AlloyMatch.matches(needs, slots(input), accepting(input));
	}

	/** The input slots after one operation, in the same order; the input is not touched. */
	public List<ItemStack> consume(Input input) {
		return AlloyMatch.consume(needs, slots(input), accepting(input), AlloyRecipe::container).stream()
				.map(slot -> slot == null ? ItemStack.EMPTY : slot.kind().copyWithCount(slot.count()))
				.toList();
	}

	/** A new stack of the result; the input is not touched. */
	@Override
	public ItemStack assemble(Input input) {
		return result.create();
	}

	/** Jacketed wires melt only with others of their material: the first of the materials' table that has enough. */
	private BiPredicate<Ingredient, ItemStack> accepting(Input input) {
		return JacketItem.materials().stream().map(MicroMaterials.Material::id).filter(material -> holds(input, material))
				.map(AlloyRecipe::accepting).filter(accepts -> AlloyMatch.matches(needs, slots(input), accepts)).findFirst().orElse(accepting(""));
	}

	private static boolean holds(Input input, String material) {
		return slots(input).stream().anyMatch(slot -> slot != null && slot.kind().get(RedPowerMicro.PART) instanceof MicroPart part
				&& part.material().equals(material));
	}

	/** Tools and armour melt only without any damage; what carries a material, only when it is this one. */
	private static BiPredicate<Ingredient, ItemStack> accepting(String material) {
		return (ingredient, stack) -> {
			MicroPart part = stack.get(RedPowerMicro.PART);
			return ingredient.test(stack) && !stack.isDamaged() && (part == null || part.material().equals(material));
		};
	}

	private static List<AlloyMatch.Slot<ItemStack>> slots(Input input) {
		List<AlloyMatch.Slot<ItemStack>> slots = new ArrayList<>(input.size());
		for (ItemStack stack : input.stacks()) {
			slots.add(stack.isEmpty() ? null : new AlloyMatch.Slot<>(stack, stack.getCount()));
		}
		return slots;
	}

	/** What a used up slot keeps: the item's crafting remainder, {@code null} when it has none. */
	private static AlloyMatch.@Nullable Slot<ItemStack> container(ItemStack stack) {
		ItemStackTemplate remainder = stack.getCraftingRemainder();
		if (remainder == null) {
			return null;
		}
		ItemStack left = remainder.create();
		return new AlloyMatch.Slot<>(left, left.getCount());
	}

	@Override
	public boolean showNotification() {
		return false;
	}

	@Override
	public String group() {
		return "";
	}

	@Override
	public RecipeSerializer<AlloyRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<AlloyRecipe> getType() {
		return TYPE;
	}

	/** Not in any recipe book. */
	@Override
	public PlacementInfo placementInfo() {
		return PlacementInfo.NOT_PLACEABLE;
	}

	@Override
	public RecipeBookCategory recipeBookCategory() {
		return RecipeBookCategories.FURNACE_MISC;
	}
}
