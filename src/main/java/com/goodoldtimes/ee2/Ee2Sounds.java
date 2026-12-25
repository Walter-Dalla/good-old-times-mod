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
	public static final SoundEvent DESTRUCT = register("destruct");
	public static final SoundEvent GUST = register("gust");
	public static final SoundEvent KINESIS = register("kinesis");
	public static final SoundEvent LAUNCH = register("launch");
	public static final SoundEvent NOVA = register("nova");
	public static final SoundEvent PHILBALL = register("philball");
	public static final SoundEvent TOCK = register("tock");
	public static final SoundEvent WALL = register("wall");
	public static final SoundEvent WATERBALL = register("waterball");
	public static final SoundEvent WIND = register("wind");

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
