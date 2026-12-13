package com.goodoldtimes.ic2;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;
import net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/**
 * The filled fuel can ({@code docs/modpack/industrialcraft-2-armaduras.md} § Latas de combustível):
 * one to a stack, its fuel value in {@link #FUEL_VALUE}. In a furnace or a fuel generator it burns
 * for value x 2 ticks, at most {@link #MAX_BURN_TICKS}, and the empty can is given back (the
 * item's crafting remainder). A can with no value is no fuel.
 */
public class FilledFuelCanItem extends Item {
	/** The fuel value a can from the creative tab holds. */
	public static final int CREATIVE_VALUE = 15288;
	/** Longest burn of one can, in ticks. */
	public static final int MAX_BURN_TICKS = 32767;

	/** The can's fuel value, saved with it and sent to the client; absent = 0. */
	public static final DataComponentType<Integer> FUEL_VALUE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("fuel_value"),
			DataComponentType.<Integer>builder()
					.persistent(ExtraCodecs.NON_NEGATIVE_INT)
					.networkSynchronized(ByteBufCodecs.VAR_INT)
					.build());

	public FilledFuelCanItem(Item.Properties properties) {
		super(properties);
	}

	/** Burn ticks of a can of {@code value}. */
	public static int burnTicks(int value) {
		return (int) Math.min((long) value * 2, MAX_BURN_TICKS);
	}

	public static int value(ItemStack stack) {
		return stack.getOrDefault(FUEL_VALUE, 0);
	}

	/**
	 * Writes the can's fuel value and the burn time the furnaces read from the stack; at 0 both go
	 * away.
	 */
	public static void setValue(ItemStack stack, int value) {
		if (value > 0) {
			stack.set(FUEL_VALUE, value);
			stack.set(DataComponents.COOKING_FUEL, new CookingFuel(new ResolvableInt.Constant(burnTicks(value)),
					ResolvableFloat.fromKey(ContextFloatProviders.COOKING_DEFAULT_SPEED_MULTIPLIER)));
		} else {
			stack.remove(FUEL_VALUE);
			stack.remove(DataComponents.COOKING_FUEL);
		}
	}

	/** A filled can of {@code value}. */
	public static ItemStack filled(Item item, int value) {
		ItemStack stack = new ItemStack(item);
		setValue(stack, value);
		return stack;
	}
}
