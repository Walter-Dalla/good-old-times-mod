package com.goodoldtimes.forestry;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.ForestryRecipes.MachineInput;
import com.goodoldtimes.forestry.ForestryRecipes.MachineRecipe;
import com.goodoldtimes.forestry.factory.CentrifugeRule;
import com.mojang.serialization.Codec;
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
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * A recipe of the centrifuge, as data: one {@code ingredient} splits into up to nine products in
 * {@code time} work steps, each product with its own chance. An empty list of products is allowed: the
 * ingredient is used up and nothing comes out.
 * <p>
 * JSON: {@code {"type":"good-old-times:forestry_centrifuge","ingredient":"<ingredient>","time":5,
 * "products":[{"id":"<item>","count":1,"chance":100}]}}; {@code count} may be left out for 1,
 * {@code chance} is a percent, 1 to 100.
 */
public record CentrifugeRecipe(Ingredient ingredient, int time, List<Product> products) implements MachineRecipe {
	/** The most products a recipe may have: one per output slot. */
	public static final int MAX_PRODUCTS = CentrifugeRule.SLOTS - CentrifugeRule.FIRST_OUTPUT_SLOT;

	/** {@code good-old-times:forestry_centrifuge}, the id of the type and of the serializer. */
	public static final Identifier ID = GoodOldTimes.id("forestry_centrifuge");
	public static final RecipeType<CentrifugeRecipe> TYPE = ForestryRecipes.type(ID);

	/** Items that come out {@code chance} times in a hundred. */
	public record Product(Item item, int count, int chance) {
		private static final Codec<Product> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Item.CODEC.xmap(holder -> holder.value(), BuiltInRegistries.ITEM::wrapAsHolder).fieldOf("id").forGetter(Product::item),
				ExtraCodecs.intRange(1, Item.ABSOLUTE_MAX_STACK_SIZE).optionalFieldOf("count", 1).forGetter(Product::count),
				ExtraCodecs.intRange(1, 100).fieldOf("chance").forGetter(Product::chance))
				.apply(instance, Product::new));
		private static final StreamCodec<RegistryFriendlyByteBuf, Product> STREAM_CODEC = StreamCodec.composite(
				ByteBufCodecs.registry(Registries.ITEM), Product::item,
				ByteBufCodecs.VAR_INT, Product::count,
				ByteBufCodecs.VAR_INT, Product::chance,
				Product::new);
	}

	private static final MapCodec<CentrifugeRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Ingredient.CODEC.fieldOf("ingredient").forGetter(CentrifugeRecipe::ingredient),
			ExtraCodecs.POSITIVE_INT.fieldOf("time").forGetter(CentrifugeRecipe::time),
			Product.CODEC.listOf(0, MAX_PRODUCTS).fieldOf("products").forGetter(CentrifugeRecipe::products))
			.apply(instance, CentrifugeRecipe::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, CentrifugeRecipe> STREAM_CODEC = StreamCodec.composite(
			Ingredient.CONTENTS_STREAM_CODEC, CentrifugeRecipe::ingredient,
			ByteBufCodecs.VAR_INT, CentrifugeRecipe::time,
			Product.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_PRODUCTS)), CentrifugeRecipe::products,
			CentrifugeRecipe::new);
	public static final RecipeSerializer<CentrifugeRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	public CentrifugeRecipe {
		products = List.copyOf(products);
	}

	/**
	 * What {@link CentrifugeRule} reads of this recipe.
	 *
	 * @param resource the stack that matched: another item of the same tag is another recipe to the rule
	 */
	public CentrifugeRule.Recipe toRule(ItemStack resource) {
		return new CentrifugeRule.Recipe(ForestryRecipes.itemId(resource), time, products.stream()
				.map(product -> new CentrifugeRule.Chance(
						new CentrifugeRule.Product(BuiltInRegistries.ITEM.getKey(product.item()).toString(), product.count()), product.chance()))
				.toList());
	}

	@Override
	public boolean matches(MachineInput input, Level level) {
		return ingredient.test(input.getItem(0));
	}

	/** The first product, chance aside, or nothing when there is none; the input is not touched. */
	@Override
	public ItemStack assemble(MachineInput input) {
		if (products.isEmpty()) {
			return ItemStack.EMPTY;
		}
		Product first = products.getFirst();
		return new ItemStack(first.item(), first.count());
	}

	@Override
	public RecipeSerializer<CentrifugeRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<CentrifugeRecipe> getType() {
		return TYPE;
	}
}
