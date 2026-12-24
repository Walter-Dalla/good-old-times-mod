package com.goodoldtimes.client.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.ElectricItem;
import com.goodoldtimes.ic2.Ic2Electric;
import com.mojang.serialization.MapCodec;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;

/**
 * {@code good-old-times:battery_charge}: the charge level a rechargeable store shows, 0 (empty) to 4 (full), one icon each
 * ({@code docs/modpack/industrialcraft-2-itens.md} § Baterias).
 */
public record BatteryChargeProperty() implements RangeSelectItemModelProperty {
	public static final MapCodec<BatteryChargeProperty> MAP_CODEC = MapCodec.unit(new BatteryChargeProperty());
	/** The level of a full store; the levels go from 0 to it. */
	public static final int FULL = 4;
	/** The original's wear between a full and an empty store: its bar of 27, less the two ends. */
	private static final int STEPS = 25;

	/**
	 * The level of a store holding {@code charge} of {@code max} EU. The original picks the icon from
	 * the item's wear, which each charge and discharge sets to 1 plus the missing charge in
	 * {@link #STEPS} steps, rounded down. (Its battery class also has a rounding version of this
	 * rule, which nothing calls.)
	 */
	public static int level(long charge, long max) {
		if (max <= 0) {
			return 0;
		}
		long wear = 1 + (max - charge) * STEPS / max;
		if (wear <= 1) {
			return FULL;
		} else if (wear <= 8) {
			return 3;
		} else if (wear <= 14) {
			return 2;
		}
		return wear <= 20 ? 1 : 0;
	}

	@Override
	public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
		return stack.getItem() instanceof ElectricItem item ? level(Ic2Electric.charge(stack), item.spec().maxCharge()) : 0;
	}

	@Override
	public MapCodec<BatteryChargeProperty> type() {
		return MAP_CODEC;
	}
}
