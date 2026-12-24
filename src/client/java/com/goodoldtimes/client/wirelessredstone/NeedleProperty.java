package com.goodoldtimes.client.wirelessredstone;

import com.goodoldtimes.wirelessredstone.WirelessFrequency;
import com.mojang.serialization.MapCodec;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * {@code good-old-times:wireless_needle}: the number of the drawing of a triangulator's needle, 0 to
 * {@code NeedleRule.FRAMES} - 1, or {@link #NONE} when it has no needle.
 */
public record NeedleProperty() implements RangeSelectItemModelProperty {
	public static final MapCodec<NeedleProperty> MAP_CODEC = MapCodec.unit(new NeedleProperty());
	/** Below every drawing, so the model falls back to nothing. */
	static final int NONE = -1;

	@Override
	public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
		return WirelessDevicesClient.needleFrame(WirelessFrequency.of(stack));
	}

	@Override
	public MapCodec<NeedleProperty> type() {
		return MAP_CODEC;
	}
}
