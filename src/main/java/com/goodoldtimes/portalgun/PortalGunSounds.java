package com.goodoldtimes.portalgun;

import java.util.List;
import java.util.stream.IntStream;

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

	/** A launch plate throws what stands on it. */
	public static final SoundEvent PLATE_LAUNCH = register("plate_launch");
	/** A gun pedestal charges to fire. */
	public static final SoundEvent PEDESTAL_FIRE = register("pedestal_fire");
	/** A gun pedestal turns. */
	public static final SoundEvent PEDESTAL_TURN = register("pedestal_turn");
	/** A cube vent opens to drop a cube. */
	public static final SoundEvent VENT_OPEN = register("vent_open");
	/** A cube vent closes. */
	public static final SoundEvent VENT_CLOSE = register("vent_close");
	/** An energy pellet bounces off a surface. */
	public static final SoundEvent PELLET_BOUNCE = register("pellet_bounce");
	/** An energy pellet bursts; louder when it kills ({@link #VOLUME_PELLET_BURST_KILL}). */
	public static final SoundEvent PELLET_BURST = register("pellet_burst");
	/** A pellet launcher fires a pellet. */
	public static final SoundEvent PELLET_LAUNCH = register("pellet_launch");
	/** A pellet catcher takes a pellet. */
	public static final SoundEvent PELLET_CAUGHT = register("pellet_caught");
	/** A dissolving field turns on. */
	public static final SoundEvent FIELD_START = register("field_start");
	/** A dissolving field turns off. */
	public static final SoundEvent FIELD_STOP = register("field_stop");
	/** A heat beam emitter lights its beam. */
	public static final SoundEvent BEAM_START = register("beam_start");
	/** A beam receiver or sensor is hit by a beam. */
	public static final SoundEvent BEAM_RECEIVER_ON = register("beam_receiver_on");
	/** A beam receiver or sensor loses its beam. */
	public static final SoundEvent BEAM_RECEIVER_OFF = register("beam_receiver_off");
	/** A heat beam burns a creature. */
	public static final SoundEvent BEAM_BURN = register("beam_burn");
	/** The player picks something up with the gun. */
	public static final SoundEvent GRAB_START = register("grab_start");
	/** The player lets go of what the gun holds. */
	public static final SoundEvent GRAB_STOP = register("grab_stop");
	/** The grab key finds nothing to hold. */
	public static final SoundEvent GRAB_FAIL = register("grab_fail");
	/** A bouncing cube lands. */
	public static final SoundEvent CUBE_BOUNCE = register("cube_bounce");
	/** A turret opens its wings. */
	public static final SoundEvent TURRET_DEPLOY_MOVE = register("turret_deploy_move");
	/** A turret closes its wings. */
	public static final SoundEvent TURRET_RETRACT_MOVE = register("turret_retract_move");
	/** A turret fires. */
	public static final SoundEvent TURRET_SHOOT = register("turret_shoot");
	/** A turret bullet ricochets. */
	public static final SoundEvent TURRET_RICOCHET = register("turret_ricochet");
	/** A turret bullet flies past. */
	public static final SoundEvent TURRET_BULLET_PASS = register("turret_bullet_pass");
	/** A turret bullet hits a creature. */
	public static final SoundEvent TURRET_BULLET_HIT = register("turret_bullet_hit");
	/** A guard turret finds a target. */
	public static final SoundEvent TURRET_VOICE_ACTIVE = register("turret_voice_active");
	/** A guard turret searches on its own. */
	public static final SoundEvent TURRET_VOICE_AUTOSEARCH = register("turret_voice_autosearch");
	/** A guard turret opens. */
	public static final SoundEvent TURRET_VOICE_DEPLOY = register("turret_voice_deploy");
	/** A guard turret shuts down. */
	public static final SoundEvent TURRET_VOICE_DISABLED = register("turret_voice_disabled");
	/** A guard turret is under water. */
	public static final SoundEvent TURRET_VOICE_DROWNING = register("turret_voice_drowning");
	/** A guard turret is on fire. */
	public static final SoundEvent TURRET_VOICE_ONFIRE = register("turret_voice_onfire");
	/** A guard turret is picked up. */
	public static final SoundEvent TURRET_VOICE_PICKUP = register("turret_voice_pickup");
	/** A guard turret loses its target and closes. */
	public static final SoundEvent TURRET_VOICE_RETIRE = register("turret_voice_retire");
	/** A guard turret looks for a lost target. */
	public static final SoundEvent TURRET_VOICE_SEARCH = register("turret_voice_search");
	/** A guard turret is shot at. */
	public static final SoundEvent TURRET_VOICE_SHOTAT = register("turret_voice_shotat");
	/** A guard turret is thrown. */
	public static final SoundEvent TURRET_VOICE_LAUNCHED = register("turret_voice_launched");
	/** A faulty turret opens. */
	public static final SoundEvent FAULTY_VOICE_DEPLOY = register("faulty_voice_deploy");
	/** A faulty turret fires with nothing. */
	public static final SoundEvent FAULTY_VOICE_DRYFIRE = register("faulty_voice_dryfire");
	/** A faulty turret has something around it. */
	public static final SoundEvent FAULTY_VOICE_AROUND = register("faulty_voice_around");
	/** A faulty turret is placed. */
	public static final SoundEvent FAULTY_VOICE_INTRO = register("faulty_voice_intro");
	/** A faulty turret loses its target. */
	public static final SoundEvent FAULTY_VOICE_LOST = register("faulty_voice_lost");
	/** A faulty turret is picked up. */
	public static final SoundEvent FAULTY_VOICE_PICKUP = register("faulty_voice_pickup");
	/** A faulty turret closes. */
	public static final SoundEvent FAULTY_VOICE_RETIRE = register("faulty_voice_retire");
	/** A faulty turret finds a target. */
	public static final SoundEvent FAULTY_VOICE_FOUND = register("faulty_voice_found");
	/** A singing turret is knocked over. */
	public static final SoundEvent SINGING_VOICE_DEATH = register("singing_voice_death");
	/** A singing turret is placed. */
	public static final SoundEvent SINGING_VOICE_INTRO = register("singing_voice_intro");
	/** A singing turret speaks. */
	public static final SoundEvent SINGING_VOICE_CHATTER = register("singing_voice_chatter");
	/** Four singing turrets sing the song. */
	public static final SoundEvent TURRET_SERENADE = register("turret_serenade");
	/** The radio tune disc plays in a jukebox. */
	public static final SoundEvent DISC_RADIO_TUNE = register("disc_radio_tune");
	/** The closing song disc plays in a jukebox. */
	public static final SoundEvent DISC_CLOSING_SONG = register("disc_closing_song");
	/** The second closing song disc plays in a jukebox. */
	public static final SoundEvent DISC_SECOND_CLOSING_SONG = register("disc_second_closing_song");
	/** The pellet's hum pieces, played in order. */
	public static final List<SoundEvent> PELLET_HUM = registerAll("pellet_hum_", 17);
	/** The radio's pieces, played in order. */
	public static final List<SoundEvent> RADIO = registerAll("radio_", 22);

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

	/** Volume of the sound when a launch plate throws what stands on it. */
	public static final float VOLUME_PLATE_LAUNCH = 0.5F;
	/** Volume of the sound when a gun pedestal charges to fire. */
	public static final float VOLUME_PEDESTAL_FIRE = 0.4F;
	/** Volume of the sound when a gun pedestal turns. */
	public static final float VOLUME_PEDESTAL_TURN = 0.2F;
	/** Volume of the sound when a cube vent opens to drop a cube. */
	public static final float VOLUME_VENT_OPEN = 0.1F;
	/** Volume of the sound when a cube vent closes. */
	public static final float VOLUME_VENT_CLOSE = 0.1F;
	/** Volume of the sound when an energy pellet bounces off a surface. */
	public static final float VOLUME_PELLET_BOUNCE = 0.4F;
	/** Volume of the sound when an energy pellet bursts; louder when it kills ({@link #VOLUME_PELLET_BURST_KILL}). */
	public static final float VOLUME_PELLET_BURST = 0.4F;
	/** Volume of a pellet bursting when it kills. */
	public static final float VOLUME_PELLET_BURST_KILL = 1.0F;
	/** Volume of the sound when a pellet launcher fires a pellet. */
	public static final float VOLUME_PELLET_LAUNCH = 0.5F;
	/** Volume of the sound when a pellet catcher takes a pellet. */
	public static final float VOLUME_PELLET_CAUGHT = 1.0F;
	/** Volume of the sound when a dissolving field turns on. */
	public static final float VOLUME_FIELD_START = 0.1F;
	/** Volume of the sound when a dissolving field turns off. */
	public static final float VOLUME_FIELD_STOP = 0.3F;
	/** Volume of the sound when a heat beam emitter lights its beam. */
	public static final float VOLUME_BEAM_START = 0.1F;
	/** Volume of the sound when a beam receiver or sensor is hit by a beam. */
	public static final float VOLUME_BEAM_RECEIVER_ON = 0.3F;
	/** Volume of the sound when a beam receiver or sensor loses its beam. */
	public static final float VOLUME_BEAM_RECEIVER_OFF = 0.3F;
	/** Volume of the sound when a heat beam burns a creature. */
	public static final float VOLUME_BEAM_BURN = 0.2F;
	/** Volume of the sound when the player picks something up with the gun. */
	public static final float VOLUME_GRAB_START = 0.3F;
	/** Volume of the sound when the player lets go of what the gun holds. */
	public static final float VOLUME_GRAB_STOP = 0.3F;
	/** Volume of the sound when the grab key finds nothing to hold. */
	public static final float VOLUME_GRAB_FAIL = 0.3F;
	/** Volume of the sound when a bouncing cube lands. */
	public static final float VOLUME_CUBE_BOUNCE = 0.2F;
	/** Volume of the sound when a pellet hums in flight. */
	public static final float VOLUME_PELLET_HUM = 0.3F;
	/** Volume of the sound when a turret opens its wings. */
	public static final float VOLUME_TURRET_DEPLOY_MOVE = 0.4F;
	/** Volume of the sound when a turret closes its wings. */
	public static final float VOLUME_TURRET_RETRACT_MOVE = 0.4F;
	/** Volume of the sound when a turret fires. */
	public static final float VOLUME_TURRET_SHOOT = 0.4F;
	/** Volume of the sound when a turret bullet ricochets. */
	public static final float VOLUME_TURRET_RICOCHET = 0.05F;
	/** Volume of the sound when a turret bullet flies past. */
	public static final float VOLUME_TURRET_BULLET_PASS = 0.1F;
	/** Volume of the sound when a turret bullet hits a creature. */
	public static final float VOLUME_TURRET_BULLET_HIT = 0.05F;
	/** Volume of the sound when a guard turret finds a target (every voice family). */
	public static final float VOLUME_TURRET_VOICE = 0.4F;
	/** Volume of the sound when a radio plays a piece. */
	public static final float VOLUME_RADIO = 0.4F;

	private PortalGunSounds() {
	}

	private static SoundEvent register(String name) {
		return Registry.register(BuiltInRegistries.SOUND_EVENT, GoodOldTimes.id("portalgun." + name),
				SoundEvent.createVariableRangeEvent(GoodOldTimes.id("portalgun." + name)));
	}

	private static List<SoundEvent> registerAll(String prefix, int count) {
		return IntStream.rangeClosed(1, count).mapToObj(n -> register(prefix + n)).toList();
	}

	/** Called once from {@link PortalGun#register()}: loads the class, which registers the events. */
	static void register() {
	}
}
