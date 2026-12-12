package com.goodoldtimes.ic2;

import java.math.BigDecimal;
import java.util.function.Consumer;

import com.goodoldtimes.ic2.machine.Upgrades;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * One of the three machine upgrades. The item does nothing by itself: an electric machine counts
 * the upgrades in its upgrade slots ({@link ElectricMachineBlockEntity#upgrades()}). The tooltip
 * says the effect of one upgrade, with the numbers taken from {@link Upgrades}.
 */
public class UpgradeItem extends Item {
	/** The three upgrades. */
	public enum Type {
		OVERCLOCKER,
		TRANSFORMER,
		ENERGY_STORAGE
	}

	/** A large base, so the factor of one upgrade reads to three decimals from the integer rules. */
	private static final int FACTOR_BASE = 1000;

	private final Type type;

	public UpgradeItem(Type type, Properties properties) {
		super(properties);
		this.type = type;
	}

	public Type type() {
		return type;
	}

	/** {@code tooltip.good-old-times.<item id>}, filled with the effect of one upgrade. */
	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
		String key = "tooltip.good-old-times." + switch (type) {
			case OVERCLOCKER -> "overclocker_upgrade";
			case TRANSFORMER -> "transformer_upgrade";
			case ENERGY_STORAGE -> "energy_storage_upgrade";
		};
		Upgrades one = switch (type) {
			case OVERCLOCKER -> new Upgrades(1, 0, 0);
			case TRANSFORMER -> new Upgrades(0, 1, 0);
			case ENERGY_STORAGE -> new Upgrades(0, 0, 1);
		};
		Component line = switch (type) {
			case OVERCLOCKER -> Component.translatable(key, factor(one.ticks(FACTOR_BASE)), factor(one.energyPerTick(FACTOR_BASE)));
			case TRANSFORMER -> Component.translatable(key, one.maxInput(1));
			case ENERGY_STORAGE -> Component.translatable(key, one.extraStorage());
		};
		tooltip.accept(line.copy().withStyle(ChatFormatting.GRAY));
	}

	/** {@code value} ÷ {@link #FACTOR_BASE}, written without trailing zeros (0.7, 1.6). */
	private static String factor(int value) {
		return BigDecimal.valueOf(value, 3).stripTrailingZeros().toPlainString();
	}
}
