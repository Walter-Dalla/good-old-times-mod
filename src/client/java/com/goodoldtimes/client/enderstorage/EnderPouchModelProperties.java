package com.goodoldtimes.client.enderstorage;

import com.goodoldtimes.enderstorage.EnderFrequency;
import com.goodoldtimes.enderstorage.EnderStorage;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The two item-model properties the ender pouch's model reads from the stack's frequency, as the
 * original's four sprite layers: the bag closed or open, then one dot per button in its colour.
 */
public final class EnderPouchModelProperties {
	private EnderPouchModelProperties() {
	}

	private static int frequency(ItemStack stack) {
		return stack.getOrDefault(EnderStorage.FREQUENCY, 0);
	}

	/** {@code good-old-times:ender_colour}: the colour (0…15) of button {@code index} (0…2) of the frequency. */
	public record Colour(int index) implements RangeSelectItemModelProperty {
		public static final MapCodec<Colour> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
				Codec.intRange(0, EnderFrequency.BUTTONS - 1).fieldOf("index").forGetter(Colour::index)).apply(instance, Colour::new));

		@Override
		public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
			return EnderFrequency.colour(frequency(stack), index);
		}

		@Override
		public MapCodec<Colour> type() {
			return MAP_CODEC;
		}
	}

	/** {@code good-old-times:ender_open}: whether the frequency is open, as last told by the server. */
	public record Open() implements ConditionalItemModelProperty {
		public static final MapCodec<Open> MAP_CODEC = MapCodec.unit(new Open());

		@Override
		public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed,
				ItemDisplayContext context) {
			return EnderOpenFrequencies.isOpen(frequency(stack));
		}

		@Override
		public MapCodec<Open> type() {
			return MAP_CODEC;
		}
	}
}
