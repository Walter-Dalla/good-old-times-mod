package com.goodoldtimes.ic2;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * The foam sprayer's refills in the crafting grid, as 1.95b lists them ({@code
 * docs/modpack/industrialcraft-2-espuma.md} § Recarga na bancada): a sprayer and one pellet,
 * anywhere in the grid, give the sprayer 200 damage lower, for the damages of the table only; eight
 * pellets around an empty sprayer fill it to damage 1. Its JSON has no field but the type.
 */
public class SprayerRefillRecipe extends CustomRecipe {
	/** Damage of the highest sprayer one pellet refills: the empty one. */
	public static final int HIGHEST = SprayerItem.EMPTY;
	/** Damage of the lowest sprayer one pellet refills. */
	public static final int LOWEST = 201;
	/** The table's step between two refillable damages. */
	public static final int STEP = 100;
	/** Damage one pellet takes off. */
	public static final int PELLET = 200;
	/** Damage of the sprayer eight pellets fill. */
	public static final int FULL = 1;
	/** Pellets around the sprayer of the shaped refill. */
	public static final int RING = 8;

	public static final SprayerRefillRecipe INSTANCE = new SprayerRefillRecipe();
	public static final MapCodec<SprayerRefillRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
	public static final StreamCodec<RegistryFriendlyByteBuf, SprayerRefillRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
	public static final RecipeSerializer<SprayerRefillRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	/**
	 * The damage a sprayer of {@code damage} has after one pellet: 200 less, for 1601, 1501, … 201;
	 * -1 for any other damage, which 1.95b did not refill.
	 */
	public static int refilled(int damage) {
		if (damage < LOWEST || damage > HIGHEST || (damage - LOWEST) % STEP != 0) {
			return -1;
		}
		return damage - PELLET;
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return result(input) >= 0;
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		int damage = result(input);
		if (damage < 0) {
			return ItemStack.EMPTY;
		}
		ItemStack sprayer = ItemStack.EMPTY;
		for (ItemStack stack : input.items()) {
			if (stack.is(Ic2Foam.CF_SPRAYER)) {
				sprayer = stack.copyWithCount(1);
			}
		}
		sprayer.setDamageValue(damage);
		return sprayer;
	}

	/** The damage the refilled sprayer gets; -1 when the grid is no refill. */
	private static int result(CraftingInput input) {
		ItemStack sprayer = null;
		int pellets = 0;
		for (ItemStack stack : input.items()) {
			if (stack.isEmpty()) {
				continue;
			}
			if (stack.is(Ic2Foam.CF_PELLET)) {
				pellets++;
			} else if (stack.is(Ic2Foam.CF_SPRAYER) && sprayer == null) {
				sprayer = stack;
			} else {
				return -1;
			}
		}
		if (sprayer == null) {
			return -1;
		}
		if (pellets == 1) {
			return refilled(sprayer.getDamageValue());
		}
		boolean ring = pellets == RING && input.width() == 3 && input.height() == 3 && input.getItem(1, 1) == sprayer;
		return ring && sprayer.getDamageValue() == SprayerItem.EMPTY ? FULL : -1;
	}

	@Override
	public RecipeSerializer<SprayerRefillRecipe> getSerializer() {
		return SERIALIZER;
	}
}
