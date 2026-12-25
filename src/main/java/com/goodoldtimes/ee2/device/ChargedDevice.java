package com.goodoldtimes.ee2.device;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.charge.ChargeRule;
import com.goodoldtimes.ee2.power.Ee2HotbarItem;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** A device that is charged: it climbs to its charge in any slot of the inventory, and its bar shows how far it is. */
abstract class ChargedDevice extends Item implements Ee2HotbarItem {
	private final int maxCharge;

	ChargedDevice(Item.Properties properties, int maxCharge) {
		super(properties);
		this.maxCharge = maxCharge;
	}

	@Override
	public final int maxCharge() {
		return maxCharge;
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		DeviceSupport.charge(stack, level, owner, maxCharge);
	}

	/** Empty without any charge. */
	@Override
	public boolean isBarVisible(ItemStack stack) {
		return true;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.round(fill(stack) * Item.MAX_BAR_WIDTH);
	}

	/** The durability bar's colours: green full, red empty. */
	@Override
	public int getBarColor(ItemStack stack) {
		return Mth.hsvToRgb(fill(stack) / 3.0F, 1.0F, 1.0F);
	}

	private float fill(ItemStack stack) {
		return ChargeRule.fill(ChargeRule.state(stack), maxCharge);
	}
}
