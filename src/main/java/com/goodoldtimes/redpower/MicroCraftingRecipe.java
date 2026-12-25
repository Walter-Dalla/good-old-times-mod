package com.goodoldtimes.redpower;

import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.micro.MicroMaterials;

import com.mojang.serialization.MapCodec;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Cutting, joining and turning microblocks in the crafting grid ({@code docs/modpack/redpower-2-serras.md}
 * § Cortar, juntar e virar): a saw beside, above or below one piece cuts it; pieces of one family and
 * material join; a strip or a column alone turns into the other. What comes out is {@link Micro}'s rule;
 * here the grid is only read. Its JSON has no field but the type.
 */
public class MicroCraftingRecipe extends CustomRecipe {
	/** Side of the ring, and how many pieces are in it. */
	private static final int RING_SIDE = 3;
	private static final int RING_PIECES = 8;

	public static final MicroCraftingRecipe INSTANCE = new MicroCraftingRecipe();
	public static final MapCodec<MicroCraftingRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
	public static final StreamCodec<RegistryFriendlyByteBuf, MicroCraftingRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
	public static final RecipeSerializer<MicroCraftingRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return !assemble(input).isEmpty();
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		int saw = -1;
		int piece = -1;
		int pieces = 0;
		List<MicroPart> parts = new ArrayList<>();
		for (int cell = 0; cell < input.size(); cell++) {
			ItemStack stack = input.getItem(cell);
			if (stack.isEmpty()) {
				continue;
			}
			if (stack.getItem() instanceof SawItem) {
				if (saw >= 0) {
					return ItemStack.EMPTY;
				}
				saw = cell;
				continue;
			}
			piece = cell;
			pieces++;
			MicroPart part = partOf(stack);
			if (part != null) {
				parts.add(part);
			}
		}
		if (saw >= 0) {
			return pieces == 1 ? cut(input, saw, piece) : ItemStack.EMPTY;
		}
		if (parts.isEmpty() || parts.size() != pieces) {
			return ItemStack.EMPTY;
		}
		MicroPart first = parts.getFirst();
		return result(pieces == 1 ? Micro.turn(first.shape()) : join(input, parts), first.knownMaterial());
	}

	private static ItemStack cut(CraftingInput input, int saw, int piece) {
		int columns = Math.abs(saw % input.width() - piece % input.width());
		int rows = Math.abs(saw / input.width() - piece / input.width());
		ItemStack stack = input.getItem(piece);
		MicroPart part = partOf(stack);
		MicroMaterials.Material material = part == null ? materialOf(stack) : part.knownMaterial();
		if (columns + rows != 1 || material == null || ((SawItem) input.getItem(saw).getItem()).sharpness() < material.hardness()) {
			return ItemStack.EMPTY;
		}
		return result(Micro.cut(part == null ? null : part.shape(), columns == 1), material);
	}

	/** The microblock a stack is; null for another item, also for a jacketed wire, which carries its material the same way. */
	private static @Nullable MicroPart partOf(ItemStack stack) {
		return stack.is(RedPowerMicro.ITEM) ? stack.get(RedPowerMicro.PART) : null;
	}

	/** Two or more pieces, in any cells. */
	private static Micro.@Nullable Result join(CraftingInput input, List<MicroPart> parts) {
		MicroPart first = parts.getFirst();
		int sum = 0;
		for (MicroPart part : parts) {
			if (part.shape().family() != first.shape().family() || !part.material().equals(first.material())) {
				return null;
			}
			sum += part.shape().eighths();
		}
		boolean ring = parts.size() == RING_PIECES && input.width() == RING_SIDE && input.height() == RING_SIDE
				&& input.getItem(1, 1).isEmpty() && new HashSet<>(parts).size() == 1;
		return Micro.join(first.shape().family(), parts.size(), sum, first.shape().eighths(), ring);
	}

	/** The material whose whole block {@code stack} is; null when it is none. */
	private static MicroMaterials.@Nullable Material materialOf(ItemStack stack) {
		String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
		for (MicroMaterials.Material material : MicroMaterials.all()) {
			if (material.block().equals(id)) {
				return material;
			}
		}
		return null;
	}

	/** The items of a result of the rule; none when there is no result or this version does not know the material. */
	private static ItemStack result(Micro.@Nullable Result result, MicroMaterials.@Nullable Material material) {
		if (result == null || material == null) {
			return ItemStack.EMPTY;
		}
		return result.shape() == null
				? new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(material.block())), result.count())
				: RedPowerMicro.stack(result.shape(), material.id(), result.count());
	}

	@Override
	public RecipeSerializer<MicroCraftingRecipe> getSerializer() {
		return SERIALIZER;
	}
}
