package com.goodoldtimes.forestry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.forestry.factory.CarpenterRule;
import com.goodoldtimes.forestry.factory.CentrifugeRule;
import com.goodoldtimes.forestry.factory.FermenterRule;
import com.goodoldtimes.forestry.factory.MoistenerRule;
import com.goodoldtimes.forestry.factory.SqueezerRule;
import com.goodoldtimes.forestry.factory.StillRule;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/**
 * Forestry's recipe types of the processing machines and the plain items they use; the creative tab
 * lists the items in this order. The finders answer what the machine rules take, {@code null} when
 * nothing matches or on the client; among several matches the lowest recipe id wins.
 */
public final class ForestryRecipes {
	public static final Item MOULDY_WHEAT = CoreItems.register("mouldy_wheat", Item::new, new Item.Properties());
	public static final Item DECAYING_WHEAT = CoreItems.register("decaying_wheat", Item::new, new Item.Properties());
	public static final Item MULCH = CoreItems.register("mulch", Item::new, new Item.Properties());
	public static final Item HARDENED_MACHINE = CoreItems.register("hardened_machine", Item::new, new Item.Properties());
	public static final Item IMPREGNATED_STICK = CoreItems.register("impregnated_stick", Item::new, new Item.Properties());
	public static final Item WOOD_PULP = CoreItems.register("wood_pulp", Item::new, new Item.Properties());

	private ForestryRecipes() {
	}

	/** Fluid ids of tanks: sources only, never the empty fluid nor a flowing form. */
	static final Codec<Fluid> FLUID_CODEC = BuiltInRegistries.FLUID.byNameCodec().validate(fluid ->
			fluid.isSource(fluid.defaultFluidState()) ? DataResult.success(fluid)
					: DataResult.error(() -> "Not a still fluid: " + BuiltInRegistries.FLUID.getKey(fluid)));
	static final StreamCodec<RegistryFriendlyByteBuf, Fluid> FLUID_STREAM_CODEC = ByteBufCodecs.registry(Registries.FLUID);

	/** An item id and a count: the machine rules carry nothing else, so components are refused. */
	static final Codec<ItemStackTemplate> RESULT_CODEC = ItemStackTemplate.CODEC.validate(result ->
			result.components().isEmpty() ? DataResult.success(result)
					: DataResult.error(() -> "A machine result cannot have components: " + result));

	/** A fluid and tank units of it (1000 per bucket), as the keys {@code fluid} and {@code amount}. */
	public record FluidAmount(Fluid fluid, int amount) {
		static final MapCodec<FluidAmount> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
				FLUID_CODEC.fieldOf("fluid").forGetter(FluidAmount::fluid),
				ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(FluidAmount::amount))
				.apply(instance, FluidAmount::new));
		static final StreamCodec<RegistryFriendlyByteBuf, FluidAmount> STREAM_CODEC = StreamCodec.composite(
				FLUID_STREAM_CODEC, FluidAmount::fluid,
				ByteBufCodecs.VAR_INT, FluidAmount::amount,
				FluidAmount::new);

		/** The fluid's id. */
		public String fluidId() {
			return ForestryRecipes.fluidId(fluid);
		}
	}

	/** What a machine shows its recipes: its input stacks, the empty ones included, and the fluid id of its tank, if any. */
	public record MachineInput(List<ItemStack> stacks, @Nullable String fluid) implements RecipeInput {
		@Override
		public ItemStack getItem(int slot) {
			return stacks.get(slot);
		}

		@Override
		public int size() {
			return stacks.size();
		}
	}

	/** What the machine recipes share: not in any recipe book, and no notification. */
	public interface MachineRecipe extends Recipe<MachineInput> {
		@Override
		default boolean showNotification() {
			return false;
		}

		@Override
		default String group() {
			return "";
		}

		@Override
		default PlacementInfo placementInfo() {
			return PlacementInfo.NOT_PLACEABLE;
		}

		@Override
		default RecipeBookCategory recipeBookCategory() {
			return RecipeBookCategories.FURNACE_MISC;
		}
	}

	/** The squeezer's recipe for its input slots. */
	public static SqueezerRule.@Nullable Recipe squeezer(@Nullable Level level, List<ItemStack> stacks) {
		return find(level, SqueezerRecipe.TYPE, new MachineInput(stacks, null))
				.map(holder -> holder.value().toRule(holder.id().identifier().toString())).orElse(null);
	}

	/** The fermenter's recipe for a resource and the fluid id of its tank. */
	public static FermenterRule.@Nullable Recipe fermenter(@Nullable Level level, ItemStack resource, @Nullable String fluid) {
		return find(level, FermenterRecipe.TYPE, new MachineInput(List.of(resource), fluid))
				.map(holder -> holder.value().toRule()).orElse(null);
	}

	/** Whether some fermenter recipe takes the item, whatever the liquid. */
	public static boolean isFermenterResource(@Nullable Level level, ItemStack stack) {
		return any(level, FermenterRecipe.TYPE, recipe -> recipe.ingredient().test(stack));
	}

	/** Whether some fermenter recipe takes the liquid. */
	public static boolean isFermenterFluid(@Nullable Level level, String fluid) {
		return any(level, FermenterRecipe.TYPE, recipe -> fluidId(recipe.fluid()).equals(fluid));
	}

	/** The still's recipe for the fluid id of its tank. */
	public static StillRule.@Nullable Recipe still(@Nullable Level level, @Nullable String fluid) {
		return find(level, StillRecipe.TYPE, new MachineInput(List.of(), fluid))
				.map(holder -> holder.value().toRule()).orElse(null);
	}

	/** The carpenter's recipe whose grid (nine stacks, row by row) and box both match. */
	public static CarpenterRule.@Nullable Recipe carpenter(@Nullable Level level, List<ItemStack> grid, ItemStack box) {
		List<ItemStack> stacks = new ArrayList<>(grid);
		stacks.add(box);
		return find(level, CarpenterRecipe.TYPE, new MachineInput(stacks, null))
				.map(holder -> holder.value().toRule(box)).orElse(null);
	}

	/** Whether some carpenter recipe uses the liquid. */
	public static boolean isCarpenterFluid(@Nullable Level level, String fluid) {
		return any(level, CarpenterRecipe.TYPE, recipe -> recipe.liquid().filter(liquid -> liquid.fluidId().equals(fluid)).isPresent());
	}

	/** The moistener's recipe for its resource. */
	public static MoistenerRule.@Nullable Recipe moistener(@Nullable Level level, ItemStack resource) {
		return find(level, MoistenerRecipe.TYPE, new MachineInput(List.of(resource), null))
				.map(holder -> holder.value().toRule(resource)).orElse(null);
	}

	/** The centrifuge's recipe for its input. */
	public static CentrifugeRule.@Nullable Recipe centrifuge(@Nullable Level level, ItemStack resource) {
		return find(level, CentrifugeRecipe.TYPE, new MachineInput(List.of(resource), null))
				.map(holder -> holder.value().toRule(resource)).orElse(null);
	}

	private static <T extends MachineRecipe> Optional<RecipeHolder<T>> find(@Nullable Level level, RecipeType<T> type, MachineInput input) {
		if (!(level instanceof ServerLevel server)) {
			return Optional.empty();
		}
		return server.recipeAccess().getAllOfType(type).stream()
				.filter(holder -> holder.value().matches(input, server))
				.min(Comparator.comparing(holder -> holder.id().identifier().toString()));
	}

	private static <T extends MachineRecipe> boolean any(@Nullable Level level, RecipeType<T> type, Predicate<T> test) {
		return level instanceof ServerLevel server
				&& server.recipeAccess().getAllOfType(type).stream().anyMatch(holder -> test.test(holder.value()));
	}

	static String fluidId(Fluid fluid) {
		return BuiltInRegistries.FLUID.getKey(fluid).toString();
	}

	static String itemId(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	static String itemId(ItemStackTemplate template) {
		return BuiltInRegistries.ITEM.getKey(template.item().value()).toString();
	}

	static <T extends Recipe<?>> RecipeType<T> type(Identifier id) {
		return new RecipeType<>() {
			@Override
			public String toString() {
				return id.toString();
			}
		};
	}

	/** Two optional keys that only make sense together: both or neither, one alone is an error. */
	static <A, B, T> MapCodec<Optional<T>> together(MapCodec<Optional<A>> first, MapCodec<Optional<B>> second,
			BiFunction<A, B, T> join, Function<T, A> firstOf, Function<T, B> secondOf) {
		return Codec.mapPair(first, second).flatXmap(
				pair -> pair.getFirst().isPresent() == pair.getSecond().isPresent()
						? DataResult.success(pair.getFirst().map(a -> join.apply(a, pair.getSecond().orElseThrow())))
						: DataResult.error(() -> "Keys of " + first + " and " + second + " go together"),
				joined -> DataResult.success(Pair.of(joined.map(firstOf), joined.map(secondOf))));
	}

	/**
	 * The types {@code forestry_squeezer}, {@code forestry_fermenter}, {@code forestry_still},
	 * {@code forestry_carpenter}, {@code forestry_moistener} and {@code forestry_centrifuge}, then
	 * the items in the tab.
	 */
	static void register() {
		register(SqueezerRecipe.ID, SqueezerRecipe.TYPE, SqueezerRecipe.SERIALIZER);
		register(FermenterRecipe.ID, FermenterRecipe.TYPE, FermenterRecipe.SERIALIZER);
		register(StillRecipe.ID, StillRecipe.TYPE, StillRecipe.SERIALIZER);
		register(CarpenterRecipe.ID, CarpenterRecipe.TYPE, CarpenterRecipe.SERIALIZER);
		register(MoistenerRecipe.ID, MoistenerRecipe.TYPE, MoistenerRecipe.SERIALIZER);
		register(CentrifugeRecipe.ID, CentrifugeRecipe.TYPE, CentrifugeRecipe.SERIALIZER);
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, MOULDY_WHEAT, DECAYING_WHEAT, MULCH, HARDENED_MACHINE, IMPREGNATED_STICK, WOOD_PULP);
	}

	private static void register(Identifier id, RecipeType<?> type, RecipeSerializer<?> serializer) {
		Registry.register(BuiltInRegistries.RECIPE_TYPE, id, type);
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id, serializer);
	}
}
