package com.goodoldtimes.ic2;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * The sound events of the IndustrialCraft 2 electric items, ids {@code good-old-times:ic2.<name>}.
 * Each one names its files in {@code assets/good-old-times/sounds.json}; the files are under
 * {@code sounds/ic2/} ({@code docs/modpack/README.md} § Regra de uso do material original).
 */
public final class Ic2Sounds {
	/** A wrench turned or removed a block. */
	public static final SoundEvent WRENCH = register("wrench");
	/** A shot of the mining laser in the mining, horizontal or super-heat mode. */
	public static final SoundEvent MINING_LASER = register("mining_laser");
	public static final SoundEvent MINING_LASER_LOW_FOCUS = register("mining_laser_low_focus");
	public static final SoundEvent MINING_LASER_LONG_RANGE = register("mining_laser_long_range");
	/** One shot of the scatter mode, for all its beams. */
	public static final SoundEvent MINING_LASER_SCATTER = register("mining_laser_scatter");
	public static final SoundEvent MINING_LASER_EXPLOSIVE = register("mining_laser_explosive");
	/** A scan paid by either scanner. */
	public static final SoundEvent OD_SCANNER = register("od_scanner");
	/** The insulation cutter took a layer off a cable. */
	public static final SoundEvent INSULATION_CUTTERS = register("insulation_cutters");
	/** A treetap got resin out of a rubber wood. */
	public static final SoundEvent TREETAP = register("treetap");
	/** The chainsaw cut a block: one of its two use sounds at random. */
	public static final SoundEvent CHAINSAW_USE = register("chainsaw_use");
	/** Looped while the chainsaw is the held item. */
	public static final SoundEvent CHAINSAW_IDLE = register("chainsaw_idle");
	/** Once, when the chainsaw stops being the held item. */
	public static final SoundEvent CHAINSAW_STOP = register("chainsaw_stop");
	/** Looped while a jetpack fires. */
	public static final SoundEvent JETPACK_LOOP = register("jetpack_loop");
	/** A drill broke a pickaxe block with a paid operation. */
	public static final SoundEvent DRILL_HARD = register("drill_hard");
	/** A drill broke any other block with a paid operation. */
	public static final SoundEvent DRILL_SOFT = register("drill_soft");
	/** Looped while the local player breaks a block with a drill that can pay. */
	public static final SoundEvent DRILL_USE_LOOP = register("drill_use_loop");
	/** The nano saber was turned on. */
	public static final SoundEvent NANOSABRE_POWERUP = register("nanosabre_powerup");
	/** A hit or a block broken with the saber on: one of its three swing sounds at random. */
	public static final SoundEvent NANOSABRE_SWING = register("nanosabre_swing");
	/** Looped while the held item is a saber that is on. */
	public static final SoundEvent NANOSABRE_IDLE = register("nanosabre_idle");
	/** A right-click of the RE battery moved charge into the hotbar. */
	public static final SoundEvent BATTERY_USE = register("battery_use");
	/** The quantum boots paid a boosted jump. */
	public static final SoundEvent QUANTUM_BOOTS = register("quantum_boots");
	/** Looped while a charged quantum helmet is under water. */
	public static final SoundEvent QUANTUM_HELMET_LOOP = register("quantum_helmet_loop");

	private Ic2Sounds() {
	}

	private static SoundEvent register(String name) {
		return Registry.register(BuiltInRegistries.SOUND_EVENT, GoodOldTimes.id("ic2." + name),
				SoundEvent.createVariableRangeEvent(GoodOldTimes.id("ic2." + name)));
	}

	/** Called once from {@link Ic2#register()}: loads the class, which registers the events. */
	public static void register() {
	}

	/** Plays {@code sound} once at {@code at}, from the server so every player near hears it; nothing on a client. */
	public static void play(Level level, Entity at, SoundEvent sound) {
		if (!level.isClientSide()) {
			level.playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
		}
	}

	/** Plays {@code sound} once at the centre of the block at {@code pos}, from the server; nothing on a client. */
	public static void play(Level level, BlockPos pos, SoundEvent sound) {
		if (!level.isClientSide()) {
			level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound, SoundSource.PLAYERS, 1.0F, 1.0F);
		}
	}
}
