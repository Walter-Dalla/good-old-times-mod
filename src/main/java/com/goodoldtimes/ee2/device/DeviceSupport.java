package com.goodoldtimes.ee2.device;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.Ee2Sounds;
import com.goodoldtimes.ee2.charge.ChargeRule;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/** What the stones, the watch and the eye do alike. */
final class DeviceSupport {
	private static final float VOLUME = 0.8F;

	private DeviceSupport() {
	}

	/** Switches the item on or off, with its sound. */
	static void toggle(ItemStack stack, ServerLevel level, ServerPlayer player) {
		if (isOn(stack)) {
			stack.remove(Ee2Components.ACTIVE);
			play(level, player, Ee2Sounds.BREAK, 1.0F);
		} else {
			stack.set(Ee2Components.ACTIVE, true);
			play(level, player, Ee2Sounds.HEAL, 1.0F);
		}
	}

	static boolean isOn(ItemStack stack) {
		return stack.getOrDefault(Ee2Components.ACTIVE, false);
	}

	/** Plays {@code sound} at the player, its pitch drawn from {@code top / 1.2} to {@code top / 0.8}. */
	static void play(ServerLevel level, ServerPlayer player, SoundEvent sound, float top) {
		level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, VOLUME,
				top / (level.getRandom().nextFloat() * 0.4F + 0.8F));
	}

	/** One tick of the charge of a stack in a player's inventory. */
	static void charge(ItemStack stack, ServerLevel level, Entity owner, int max) {
		if (owner instanceof ServerPlayer player) {
			Ee2Power.play(level, player, ChargeRule.tickStack(stack, max));
		}
	}
}
