package com.goodoldtimes.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/**
 * A recipe of the macerator, the extractor or the compressor, as data: an ingredient, how many of
 * it one operation takes, and the result. It matches a stack of the ingredient holding at least
 * the count, as in 1.2.5, and the operation takes the count.
 * <p>
 * JSON: {@code {"type":"good-old-times:macerating","ingredient":"#c:ores/iron","count":1,
 * "result":{"id":"good-old-times:iron_dust","count":2}}}; {@code count} is 1 to 64 and may be left
 * out for 1. The recipes are never shown in a recipe book.
 */
public final class MachineRecipe implements Recipe<SingleRecipeInput> {
	/** The largest count a recipe may take. */
	public static final int MAX_COUNT = 64;

	/** The three machines that read these recipes; each has its own recipe type and serializer, with the same id. */
	public enum Process {
		MACERATING("macerating"),
		EXTRACTING("extracting"),
		COMPRESSING("compressing");

		private final Identifier id;
		private final RecipeType<MachineRecipe> type;
		private final RecipeSerializer<MachineRecipe> serializer;

		Process(String path) {
			this.id = GoodOldTimes.id(path);
			String name = id.toString();
			this.type = new RecipeType<>() {
				@Override
				public String toString() {
					return name;
				}
			};
			this.serializer = new RecipeSerializer<>(mapCodec(this), streamCodec(this));
		}

		/** {@code good-old-times:<macerating|extracting|compressing>}, the id of the type and of the serializer. */
		public Identifier id() {
			return id;
		}

		public RecipeType<MachineRecipe> type() {
			return type;
		}

		public RecipeSerializer<MachineRecipe> serializer() {
			return serializer;
		}
	}

	private final Process process;
	private final Ingredient ingredient;
	private final int count;
	private final ItemStackTemplate result;

	public MachineRecipe(Process process, Ingredient ingredient, int count, ItemStackTemplate result) {
		this.process = process;
		this.ingredient = ingredient;
		this.count = count;
		this.result = result;
	}

	private static MapCodec<MachineRecipe> mapCodec(Process process) {
		return RecordCodecBuilder.mapCodec(instance -> instance.group(
				Ingredient.CODEC.fieldOf("ingredient").forGetter(MachineRecipe::ingredient),
				Codec.intRange(1, MAX_COUNT).optionalFieldOf("count", 1).forGetter(MachineRecipe::count),
				ItemStackTemplate.CODEC.fieldOf("result").forGetter(MachineRecipe::result))
				.apply(instance, (ingredient, count, result) -> new MachineRecipe(process, ingredient, count, result)));
	}

	private static StreamCodec<RegistryFriendlyByteBuf, MachineRecipe> streamCodec(Process process) {
		return StreamCodec.composite(
				Ingredient.CONTENTS_STREAM_CODEC, MachineRecipe::ingredient,
				ByteBufCodecs.VAR_INT, MachineRecipe::count,
				ItemStackTemplate.STREAM_CODEC, MachineRecipe::result,
				(ingredient, count, result) -> new MachineRecipe(process, ingredient, count, result));
	}

	public Process process() {
		return process;
	}

	public Ingredient ingredient() {
		return ingredient;
	}

	/** How many of the ingredient one operation takes. */
	public int count() {
		return count;
	}

	public ItemStackTemplate result() {
		return result;
	}

	/** A stack of the ingredient that holds at least the count. */
	@Override
	public boolean matches(SingleRecipeInput input, Level level) {
		ItemStack stack = input.item();
		return ingredient.test(stack) && stack.getCount() >= count;
	}

	/** A new stack of the result; the input is not touched. */
	@Override
	public ItemStack assemble(SingleRecipeInput input) {
		return result.create();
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
	public RecipeSerializer<MachineRecipe> getSerializer() {
		return process.serializer();
	}

	@Override
	public RecipeType<MachineRecipe> getType() {
		return process.type();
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
