package com.goodoldtimes.ee2;

import com.mojang.serialization.Codec;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;

/** The data components of the stacks of Equivalent Exchange 2, saved with them and sent to the client. */
public final class Ee2Components {
	/** EMC held by a Klein star. */
	public static final DataComponentType<Long> KLEIN_POINTS = register("ee2_klein_points", DataComponentType.<Long>builder()
			.persistent(ExtraCodecs.NON_NEGATIVE_LONG)
			.networkSynchronized(ByteBufCodecs.VAR_LONG)
			// The held item would replay its raise animation at every change.
			.ignoreSwapAnimation()
			.build());
	/** EMC the Gem of Eternal Density and the Void Ring hold between condensations. */
	public static final DataComponentType<Long> STORED_EMC = register("ee2_stored_emc", DataComponentType.<Long>builder()
			.persistent(ExtraCodecs.NON_NEGATIVE_LONG)
			.networkSynchronized(ByteBufCodecs.VAR_LONG)
			.ignoreSwapAnimation()
			.build());
	/** Charge level of a chargeable item, 0 to its maximum. */
	public static final DataComponentType<Integer> CHARGE = register("ee2_charge", DataComponentType.<Integer>builder()
			.persistent(ExtraCodecs.NON_NEGATIVE_INT)
			.networkSynchronized(ByteBufCodecs.VAR_INT)
			.ignoreSwapAnimation()
			.build());
	/** The charge level a chargeable item climbs to; absent = 0, as {@link #CHARGE_TICKS}. */
	public static final DataComponentType<Integer> CHARGE_GOAL = register("ee2_charge_goal", DataComponentType.<Integer>builder()
			.persistent(ExtraCodecs.NON_NEGATIVE_INT)
			.networkSynchronized(ByteBufCodecs.VAR_INT)
			.ignoreSwapAnimation()
			.build());
	/** Ticks counted for the next charge level; saved, as the original writes them on the stack. */
	public static final DataComponentType<Integer> CHARGE_TICKS = register("ee2_charge_ticks", DataComponentType.<Integer>builder()
			.persistent(ExtraCodecs.NON_NEGATIVE_INT)
			.networkSynchronized(ByteBufCodecs.VAR_INT)
			.ignoreSwapAnimation()
			.build());
	/** Shape mode of the Philosopher's Stone, 0 to 2. */
	public static final DataComponentType<Integer> MODE = register("ee2_mode", DataComponentType.<Integer>builder()
			.persistent(ExtraCodecs.intRange(0, 2))
			.networkSynchronized(ByteBufCodecs.VAR_INT)
			.build());
	/** Whether a passive item is switched on. */
	public static final DataComponentType<Boolean> ACTIVE = register("ee2_active", DataComponentType.<Boolean>builder()
			.persistent(Codec.BOOL)
			.networkSynchronized(ByteBufCodecs.BOOL)
			.build());
	/**
	 * Fuel left on an item of power, of 16 bits, below 0 when it owes; absent = 0. Written only through
	 * {@link com.goodoldtimes.ee2.power.PowerPayer#setFuel}.
	 */
	public static final DataComponentType<Integer> FUEL = register("ee2_fuel", DataComponentType.<Integer>builder()
			.persistent(Codec.INT)
			.networkSynchronized(ByteBufCodecs.VAR_INT)
			.ignoreSwapAnimation()
			.build());

	private Ee2Components() {
	}

	private static <T> DataComponentType<T> register(String id, DataComponentType<T> type) {
		return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, GoodOldTimes.id(id), type);
	}

	/** Called once from {@link Ee2#register()}: loads the class, which registers the components. */
	static void register() {
	}
}
