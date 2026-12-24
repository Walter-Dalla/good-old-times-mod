package com.goodoldtimes.ee2;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** The sound events of Equivalent Exchange 2, ids {@code good-old-times:ee2.<name>}. */
public final class Ee2Sounds {
	public static final SoundEvent TRANSMUTE = register("transmute");
	public static final SoundEvent CHARGE_TICK = register("charge_tick");
	public static final SoundEvent FLASH = register("flash");
	public static final SoundEvent BREAK = register("break");
	public static final SoundEvent HEAL = register("heal");

	private Ee2Sounds() {
	}

	private static SoundEvent register(String name) {
		return Registry.register(BuiltInRegistries.SOUND_EVENT, GoodOldTimes.id("ee2." + name),
				SoundEvent.createVariableRangeEvent(GoodOldTimes.id("ee2." + name)));
	}

	/** Called once from {@link Ee2#register()}: loads the class, which registers the events. */
	static void register() {
	}
}
