package com.goodoldtimes.ic2;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.server.level.ServerPlayer;

/** The IndustrialCraft 2 advancements; called from {@link Ic2#register()}. */
public final class Ic2Advancements {
	private Ic2Advancements() {
	}

	static void register() {
	}

	/** Awards {@code good-old-times:ic2/<name>} to the player; nothing when no such advancement exists. */
	public static void award(ServerPlayer player, String name) {
		var holder = player.level().getServer().getAdvancements().get(GoodOldTimes.id("ic2/" + name));
		if (holder != null) {
			player.getAdvancements().award(holder, "done");
		}
	}
}
