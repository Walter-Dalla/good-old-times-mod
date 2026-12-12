package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.item.ElectricSpec;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** A rechargeable battery: the RE battery and the two crystals. Its bar shows the charge. */
public class BatteryItem extends Item implements ElectricItem {
	private final ElectricSpec spec;

	public BatteryItem(Item.Properties properties, ElectricSpec spec) {
		super(properties);
		this.spec = spec;
	}

	@Override
	public ElectricSpec spec() {
		return spec;
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return Ic2Electric.barVisible(stack);
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Ic2Electric.barWidth(stack);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return Ic2Electric.barColor(stack);
	}
}
