package com.goodoldtimes.ic2;

import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.RemoveStatusEffectsConsumeEffect;

/**
 * Terra wart: a rare food that gives no hunger points, can be eaten at any time, and once eaten
 * takes away nausea, mining fatigue, hunger, slowness and weakness. Eating takes the game's usual
 * time for food, as 1.2.5's food did.
 */
public class TerraWartItem extends Item {
	/** The effects a terra wart cures. */
	public static final List<Holder<MobEffect>> CURES = List.of(
			MobEffects.NAUSEA, MobEffects.MINING_FATIGUE, MobEffects.HUNGER, MobEffects.SLOWNESS, MobEffects.WEAKNESS);

	public TerraWartItem(Item.Properties properties) {
		super(properties);
	}

	/** No nutrition, saturation modifier 1, always edible, rare; eating it removes {@link #CURES}. */
	public static Item.Properties properties() {
		return new Item.Properties()
				.rarity(Rarity.RARE)
				.food(new FoodProperties.Builder().nutrition(0).saturationModifier(1.0F).alwaysEdible().build(),
						Consumables.defaultFood().onConsume(new RemoveStatusEffectsConsumeEffect(HolderSet.direct(CURES))).build());
	}
}
