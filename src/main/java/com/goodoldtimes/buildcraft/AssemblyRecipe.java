package com.goodoldtimes.buildcraft;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.silicon.AssemblyRule;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * A recipe of the assembly table, as data: the kinds of item it takes (one of each), the MJ
 * lasers must hand over and the result. It can be made when every kind sits in some slot of the
 * table; counts are never compared ({@link AssemblyRule}).
 * <p>
 * JSON: {@code {"type":"good-old-times:assembly","ingredients":["minecraft:redstone"],
 * "energy":10000,"result":{"id":"good-old-times:redstone_chipset"}}}; {@code ingredients} is a
 * non-empty list of item ids, {@code energy} a positive whole number of MJ, {@code result} an item
 * and a count (1 when left out). The recipes are never shown in a recipe book.
 */
public final class AssemblyRecipe implements Recipe<RecipeInput> {
	/** {@code good-old-times:assembly}, the id of the recipe type and of its serializer. */
	public static final Identifier ID = GoodOldTimes.id("assembly");
	public static final RecipeType<AssemblyRecipe> TYPE = new RecipeType<>() {
		@Override
		public String toString() {
			return ID.toString();
		}
	};
	private static final MapCodec<AssemblyRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			ExtraCodecs.nonEmptyList(BuiltInRegistries.ITEM.byNameCodec().listOf()).fieldOf("ingredients").forGetter(AssemblyRecipe::ingredients),
			ExtraCodecs.POSITIVE_INT.fieldOf("energy").forGetter(AssemblyRecipe::energy),
			ItemStackTemplate.CODEC.fieldOf("result").forGetter(AssemblyRecipe::result))
			.apply(instance, AssemblyRecipe::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, AssemblyRecipe> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.registry(Registries.ITEM).apply(ByteBufCodecs.list()), AssemblyRecipe::ingredients,
			ByteBufCodecs.VAR_INT, AssemblyRecipe::energy,
			ItemStackTemplate.STREAM_CODEC, AssemblyRecipe::result,
			AssemblyRecipe::new);
	public static final RecipeSerializer<AssemblyRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	private final List<Item> ingredients;
	private final int energy;
	private final ItemStackTemplate result;

	public AssemblyRecipe(List<Item> ingredients, int energy, ItemStackTemplate result) {
		this.ingredients = List.copyOf(ingredients);
		this.energy = energy;
		this.result = result;
	}

	/** The kinds of item taken, one of each, in the order the table takes them. */
	public List<Item> ingredients() {
		return ingredients;
	}

	/** The MJ lasers must hand over. */
	public int energy() {
		return energy;
	}

	public ItemStackTemplate result() {
		return result;
	}

	/** What {@link AssemblyRule} reads of this recipe. */
	public AssemblyRule.Spec<Item> spec() {
		return new AssemblyRule.Spec<>(ingredients, energy);
	}

	/** Every ingredient kind sits in some slot of {@code input}. */
	@Override
	public boolean matches(RecipeInput input, Level level) {
		for (Item ingredient : ingredients) {
			boolean found = false;
			for (int i = 0; i < input.size() && !found; i++) {
				found = input.getItem(i).is(ingredient);
			}
			if (!found) {
				return false;
			}
		}
		return true;
	}

	/** A new stack of the result; the input is not touched. */
	@Override
	public ItemStack assemble(RecipeInput input) {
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
	public RecipeSerializer<AssemblyRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<AssemblyRecipe> getType() {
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
