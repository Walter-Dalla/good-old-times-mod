package com.goodoldtimes.ic2;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import com.goodoldtimes.ic2.brew.BarrelRule;
import com.goodoldtimes.ic2.brew.Booze;
import com.goodoldtimes.ic2.brew.BoozeRule;
import com.goodoldtimes.ic2.brew.Effect;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.Level;

/**
 * A stone mug of booze: the drink is the {@link Ic2Brewing#BOOZE} component, and the mug is named
 * after it ("Strong Alcfree Brew", "Rum", "Black Stuff"; the 1.95b names, the same in every
 * language). Its look follows the drink: one per beer age, the black stuff and rum, kept as the
 * first string of the custom model data. Drunk in 32 ticks with the drink animation (it gives the
 * stone mug back), it feeds and gives the effects of {@link BoozeRule#drink}.
 */
public class BoozeMugItem extends Item {
	/** The looks of a mug, by beer time ratio (0 to 5), then rum. */
	public static final List<String> LOOKS = List.of("brew", "youngster", "beer", "ale", "dragonblood", "black_stuff", "rum");

	/** The game effect of each effect name of the drink rules. */
	public static final Map<String, Holder<MobEffect>> EFFECTS = Map.ofEntries(
			Map.entry(Effect.MINING_FATIGUE, MobEffects.MINING_FATIGUE),
			Map.entry(Effect.STRENGTH, MobEffects.STRENGTH),
			Map.entry(Effect.SLOWNESS, MobEffects.SLOWNESS),
			Map.entry(Effect.RESISTANCE, MobEffects.RESISTANCE),
			Map.entry(Effect.NAUSEA, MobEffects.NAUSEA),
			Map.entry(Effect.INSTANT_DAMAGE, MobEffects.INSTANT_DAMAGE),
			Map.entry(Effect.FIRE_RESISTANCE, MobEffects.FIRE_RESISTANCE),
			Map.entry(Effect.BLINDNESS, MobEffects.BLINDNESS),
			Map.entry(Effect.POISON, MobEffects.POISON),
			Map.entry(Effect.SPEED, MobEffects.SPEED),
			Map.entry(Effect.HASTE, MobEffects.HASTE));

	public BoozeMugItem(Item.Properties properties) {
		super(properties);
	}

	/** A mug of {@code booze}, with its look. */
	public static ItemStack of(Booze booze) {
		ItemStack stack = new ItemStack(Ic2Brewing.BOOZE_MUG);
		stack.set(Ic2Brewing.BOOZE, booze);
		stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(look(booze)), List.of()));
		return stack;
	}

	/** The look of a drink: the beer's age, the black stuff, rum; an empty value looks like a brew. */
	public static String look(Booze booze) {
		if (booze.type() == BarrelRule.RUM) {
			return "rum";
		}
		if (booze.type() == BarrelRule.BEER) {
			return LOOKS.get(Math.min(booze.timeRatio(), BarrelRule.BLACK_STUFF));
		}
		return LOOKS.get(0);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
		Booze booze = stack.getOrDefault(Ic2Brewing.BOOZE, Booze.EMPTY);
		ItemStack left = super.finishUsingItem(stack, level, entity);
		if (level instanceof ServerLevel) {
			drink(entity, booze, new Random(level.getRandom().nextLong()));
		}
		return left;
	}

	/** What drinking {@code booze} does to {@code drinker}, its current effects read first; {@code random} draws the black stuff. */
	public static void drink(LivingEntity drinker, Booze booze, Random random) {
		BoozeRule.Drink drink = BoozeRule.drink(booze, current(drinker), random);
		if (drink.food() > 0 && drinker instanceof Player player) {
			player.getFoodData().eat(drink.food(), drink.saturationModifier());
		}
		apply(drinker, drink.effects());
	}

	/** The drinker's effects that the drink rules know, as rule values. */
	static List<Effect> current(LivingEntity drinker) {
		List<Effect> effects = new ArrayList<>();
		EFFECTS.forEach((name, holder) -> {
			MobEffectInstance instance = drinker.getEffect(holder);
			if (instance != null) {
				effects.add(new Effect(name, instance.getDuration(), instance.getAmplifier()));
			}
		});
		return effects;
	}

	/** Adds each effect through the game's usual merge with one already there. */
	static void apply(LivingEntity drinker, List<Effect> effects) {
		for (Effect effect : effects) {
			drinker.addEffect(new MobEffectInstance(EFFECTS.get(effect.name()), effect.duration(), effect.amplifier()));
		}
	}

	@Override
	public Component getName(ItemStack stack) {
		return Component.literal(stack.getOrDefault(Ic2Brewing.BOOZE, Booze.EMPTY).name());
	}
}
