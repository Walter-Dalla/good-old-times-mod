package com.goodoldtimes.ic2;

import java.util.List;

import com.goodoldtimes.ic2.brew.BarrelRule;
import com.goodoldtimes.ic2.brew.Booze;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/**
 * A stone mug of booze: the drink is the {@link Ic2Brewing#BOOZE} component, and the mug is named
 * after it ("Strong Alcfree Brew", "Rum", "Black Stuff"; the 1.95b names, the same in every
 * language). Its look follows the drink: one per beer age, the black stuff and rum, kept as the
 * first string of the custom model data.
 */
public class BoozeMugItem extends Item {
	/** The looks of a mug, by beer time ratio (0 to 5), then rum. */
	public static final List<String> LOOKS = List.of("brew", "youngster", "beer", "ale", "dragonblood", "black_stuff", "rum");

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
	public Component getName(ItemStack stack) {
		return Component.literal(stack.getOrDefault(Ic2Brewing.BOOZE, Booze.EMPTY).name());
	}
}
