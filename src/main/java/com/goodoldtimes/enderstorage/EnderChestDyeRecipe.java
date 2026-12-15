package com.goodoldtimes.enderstorage;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Recolouring an ender chest in the crafting grid ({@code docs/modpack/enderstorage.md} § Receitas):
 * an ender chest in the middle column and three dyes in the row just below it give one chest whose
 * colours are the dyes, left to right, whatever frequency the chest had. No other cell is looked
 * at, and whatever lies there is used up too. Its JSON has no field but the type.
 *
 * <p>The game hands the recipe the grid trimmed to its occupied rectangle, so the rule is read on
 * that: three columns wide, a chest in the middle column of a row and a dye in each cell of the
 * next row. With nothing else in the grid these are exactly the original's two places (chest in
 * the top or the middle row of the 3 × 3 grid).
 */
public class EnderChestDyeRecipe extends CustomRecipe {
	private static final int WIDTH = 3;

	public static final EnderChestDyeRecipe INSTANCE = new EnderChestDyeRecipe();
	public static final MapCodec<EnderChestDyeRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
	public static final StreamCodec<RegistryFriendlyByteBuf, EnderChestDyeRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
	public static final RecipeSerializer<EnderChestDyeRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return frequency(input) >= 0;
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		int frequency = frequency(input);
		if (frequency < 0) {
			return ItemStack.EMPTY;
		}
		ItemStack chest = new ItemStack(EnderStorage.ENDER_CHEST_ITEM);
		chest.set(EnderStorage.FREQUENCY, frequency);
		return chest;
	}

	/** The frequency of the recoloured chest, from the first row that holds the pattern; −1 when none does. */
	private static int frequency(CraftingInput input) {
		if (input.width() != WIDTH) {
			return -1;
		}
		for (int row = 0; row + 1 < input.height(); row++) {
			if (!input.getItem(1, row).is(EnderStorage.ENDER_CHEST_ITEM)) {
				continue;
			}
			int left = EnderStorage.dyeColour(input.getItem(0, row + 1));
			int middle = EnderStorage.dyeColour(input.getItem(1, row + 1));
			int right = EnderStorage.dyeColour(input.getItem(2, row + 1));
			if (left >= 0 && middle >= 0 && right >= 0) {
				return EnderFrequency.of(left, middle, right);
			}
		}
		return -1;
	}

	@Override
	public RecipeSerializer<EnderChestDyeRecipe> getSerializer() {
		return SERIALIZER;
	}
}
