package com.goodoldtimes.portalgun;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/**
 * The sound events of Portal Gun, ids {@code good-old-times:portalgun.<name>}, each with the
 * volume the original plays it at ({@code docs/modpack/portal-gun.md}, section Sons). Each one names its
 * files in {@code assets/good-old-times/sounds.json}; the files are under {@code sounds/portalgun/}.
 */
public final class PortalGunSounds {
	/** A blue shot left the gun. */
	public static final SoundEvent FIRE_BLUE = register("fire_blue");
	/** An orange shot left the gun. */
	public static final SoundEvent FIRE_ORANGE = register("fire_orange");
	/** A blue portal opened. */
	public static final SoundEvent OPEN_BLUE = register("open_blue");
	/** An orange portal opened. */
	public static final SoundEvent OPEN_ORANGE = register("open_orange");
	/** A shot hit a surface that takes no portal. */
	public static final SoundEvent INVALID_SURFACE = register("invalid_surface");
	/** A portal closed. */
	public static final SoundEvent CLOSE = register("close");
	/** Something went into a portal. */
	public static final SoundEvent ENTER = register("enter");
	/** Something came out of a portal. */
	public static final SoundEvent EXIT = register("exit");
	/** The gun became the held item. */
	public static final SoundEvent EQUIP = register("equip");
	/** The reset key closed the gun's portals. */
	public static final SoundEvent RESET = register("reset");

	/** Volume of both shots. */
	public static final float VOLUME_FIRE = 0.3F;
	/** Volume of both portal openings. */
	public static final float VOLUME_OPEN = 0.3F;
	/** Volume of the equip sound. */
	public static final float VOLUME_EQUIP = 0.3F;
	/** Volume of the reset sound. */
	public static final float VOLUME_RESET = 0.3F;
	/** Volume of a shot that hit a surface taking no portal. */
	public static final float VOLUME_INVALID_SURFACE = 0.4F;
	/** Volume of a portal closing. */
	public static final float VOLUME_CLOSE = 0.15F;
	/** Volume of something going into a portal. */
	public static final float VOLUME_ENTER = 0.1F;
	/** Volume of something coming out of a portal. */
	public static final float VOLUME_EXIT = 0.1F;

	private PortalGunSounds() {
	}

	private static SoundEvent register(String name) {
		return Registry.register(BuiltInRegistries.SOUND_EVENT, GoodOldTimes.id("portalgun." + name),
				SoundEvent.createVariableRangeEvent(GoodOldTimes.id("portalgun." + name)));
	}

	/** Called once from {@link PortalGun#register()}: loads the class, which registers the events. */
	static void register() {
	}
}
