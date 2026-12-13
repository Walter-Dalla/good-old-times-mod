package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.brew.CoffeeRule;
import com.goodoldtimes.ic2.brew.Effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A mug of coffee of IndustrialCraft 2, one of the three kinds of {@link CoffeeRule} (cold, dark,
 * with milk and sugar). Drunk in 32 ticks with the drink animation (it gives the stone mug back),
 * it boosts speed and haste and, past the kind's limit, gives nausea and harm.
 */
public class CoffeeMugItem extends Item {
	private final int kind;

	/**
	 * @param kind {@link CoffeeRule#COLD}, {@link CoffeeRule#DARK} or {@link CoffeeRule#COFFEE}
	 */
	public CoffeeMugItem(int kind, Item.Properties properties) {
		super(properties);
		this.kind = kind;
	}

	public int kind() {
		return kind;
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
		ItemStack left = super.finishUsingItem(stack, level, entity);
		if (level instanceof ServerLevel) {
			drink(entity, kind);
		}
		return left;
	}

	/** What drinking a coffee of {@code kind} does to {@code drinker}, its speed and haste read first. */
	public static void drink(LivingEntity drinker, int kind) {
		BoozeMugItem.apply(drinker, CoffeeRule.drink(kind, effect(drinker, Effect.SPEED), effect(drinker, Effect.HASTE)));
	}

	private static Effect effect(LivingEntity drinker, String name) {
		MobEffectInstance instance = drinker.getEffect(BoozeMugItem.EFFECTS.get(name));
		return instance == null ? null : new Effect(name, instance.getDuration(), instance.getAmplifier());
	}
}
