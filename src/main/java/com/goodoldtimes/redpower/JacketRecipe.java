package com.goodoldtimes.redpower;

import com.mojang.serialization.MapCodec;

import org.jspecify.annotations.Nullable;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Eight thin covers of one material around a centre make jacketed wires of that material: four around an ingot of
 * red or blue alloy, one around a plain bundled cable. Its JSON has no field but the type.
 * Spec: {@code RedPowerWiring-2.0pr5b2/RedPowerWiring.java:34-45}.
 */
public final class JacketRecipe extends CustomRecipe {
	private static final int SIDE = 3;
	private static final int CENTRE = 4;
	private static final int FROM_AN_INGOT = 4;

	public static final JacketRecipe INSTANCE = new JacketRecipe();
	public static final MapCodec<JacketRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
	public static final StreamCodec<RegistryFriendlyByteBuf, JacketRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
	public static final RecipeSerializer<JacketRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return !assemble(input).isEmpty();
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		if (input.width() != SIDE || input.height() != SIDE) {
			return ItemStack.EMPTY;
		}
		MicroPart cover = cover(input.getItem(0));
		if (!JacketItem.takes(cover)) {
			return ItemStack.EMPTY;
		}
		for (int cell = 1; cell < input.size(); cell++) {
			if (cell != CENTRE && !cover.equals(cover(input.getItem(cell)))) {
				return ItemStack.EMPTY;
			}
		}
		ItemStack centre = input.getItem(CENTRE);
		if (centre.is(RedPowerMaterials.RED_ALLOY_INGOT)) {
			return RedPowerWires.JACKETED_WIRE.stack(cover.material(), FROM_AN_INGOT);
		}
		if (centre.is(RedPowerWires.BUNDLED_CABLE)) {
			return RedPowerWires.JACKETED_CABLE.stack(cover.material(), 1);
		}
		if (centre.is(RedPowerMaterials.BLUE_ALLOY_INGOT)) {
			return RedPowerWires.JACKETED_BLUE_ALLOY_WIRE.stack(cover.material(), FROM_AN_INGOT);
		}
		return ItemStack.EMPTY;
	}

	/** What a thin cover is; null for anything else, a jacketed wire too. */
	private static @Nullable MicroPart cover(ItemStack stack) {
		MicroPart part = stack.is(RedPowerMicro.ITEM) ? stack.get(RedPowerMicro.PART) : null;
		return part != null && part.shape().equals(JacketItem.THIN_COVER) ? part : null;
	}

	@Override
	public RecipeSerializer<JacketRecipe> getSerializer() {
		return SERIALIZER;
	}
}
