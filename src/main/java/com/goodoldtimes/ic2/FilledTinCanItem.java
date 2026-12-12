package com.goodoldtimes.ic2;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.Level;

/**
 * The filled tin can of IndustrialCraft 2: food of 2 hunger points and saturation modifier 0.95,
 * eaten in 20 ticks, that also heals 2 health points and gives the empty tin can back (dropped at
 * the player's feet when the inventory has no room).
 */
public class FilledTinCanItem extends Item {
	public static final FoodProperties FOOD = new FoodProperties.Builder().nutrition(2).saturationModifier(0.95F).build();
	/** 20 ticks. */
	public static final Consumable CONSUMABLE = Consumables.defaultFood().consumeSeconds(1.0F).build();
	private static final float HEAL = 2.0F;

	public FilledTinCanItem(Properties properties) {
		super(properties.food(FOOD, CONSUMABLE));
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
		ItemStack left = super.finishUsingItem(stack, level, entity);
		if (level instanceof ServerLevel server && entity instanceof Player player) {
			player.heal(HEAL);
			ItemStack can = new ItemStack(Ic2Materials.TIN_CAN);
			if (!player.getInventory().add(can)) {
				player.spawnAtLocation(server, can);
			}
		}
		return left;
	}
}
