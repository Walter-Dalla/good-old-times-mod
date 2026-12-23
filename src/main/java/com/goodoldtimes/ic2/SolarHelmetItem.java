package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The solar helmet ({@code docs/modpack/industrialcraft-2-armaduras.md} § Capacete solar e botas):
 * no protection, no durability. Worn, each tick it adds 1 EU, past the transfer limit, to an
 * electric chest piece while the solar panel's sun test holds over the wearer's head.
 */
public class SolarHelmetItem extends Item implements Ic2ArmorDamage.Absorbing {
	public SolarHelmetItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
		if (slot != EquipmentSlot.HEAD || !(entity instanceof LivingEntity wearer)) {
			return;
		}
		ItemStack chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
		// The block over the one at the eyes (1.2.5 kept a player's y at the eyes), truncated as there.
		BlockPos over = new BlockPos((int) wearer.getX(), (int) wearer.getEyeY() + 1, (int) wearer.getZ());
		if (Ic2Electric.isElectric(chest) && GeneratorBlockEntity.sunVisible(level, over)) {
			Ic2Electric.charge(chest, 1, Integer.MAX_VALUE, true, false);
		}
	}
}
