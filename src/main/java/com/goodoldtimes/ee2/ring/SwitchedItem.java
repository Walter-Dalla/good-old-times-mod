package com.goodoldtimes.ee2.ring;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Sounds;
import com.goodoldtimes.ee2.power.Ee2HotbarItem;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** An item the toggle key switches on and off ({@code docs/modpack/equivalent-exchange-2-aneis.md}, "Ligar e desligar"). */
public abstract class SwitchedItem extends Item implements Ee2HotbarItem {
	/** Volume of the sounds of the switch. */
	private static final float VOLUME = 0.8F;

	protected SwitchedItem(Item.Properties properties) {
		super(properties);
	}

	public static boolean isActive(ItemStack stack) {
		return stack.getOrDefault(Ee2Components.ACTIVE, false);
	}

	@Override
	public void onToggle(ItemStack stack, ServerLevel level, ServerPlayer player) {
		playSwitch(level, player, flip(stack), 1.0F);
	}

	/** Switches {@code stack} the other way; whether it is on now. One that is off is again equal to a new one. */
	static boolean flip(ItemStack stack) {
		if (isActive(stack)) {
			stack.remove(Ee2Components.ACTIVE);
			return false;
		}
		stack.set(Ee2Components.ACTIVE, true);
		return true;
	}

	/** The sound of switching on or off, its pitch {@code base} over a draw from 0.8 to 1.2. */
	static void playSwitch(ServerLevel level, ServerPlayer player, boolean on, float base) {
		play(level, player, on ? Ee2Sounds.HEAL : Ee2Sounds.BREAK, VOLUME, drawnPitch(level.getRandom(), base));
	}

	static float drawnPitch(RandomSource random, float base) {
		return base / (random.nextFloat() * 0.4F + 0.8F);
	}

	/** A sound at the player, heard by everyone near. */
	static void play(ServerLevel level, ServerPlayer player, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
	}
}
