package com.goodoldtimes.client.ic2;

import java.util.HashMap;
import java.util.Map;

import com.goodoldtimes.ic2.ChainsawItem;
import com.goodoldtimes.ic2.ElectricToolItem;
import com.goodoldtimes.ic2.Ic2Armor;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2Sounds;
import com.goodoldtimes.ic2.NanoSaberItem;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * The looping sounds of the IndustrialCraft 2 items, heard only by the local player, as in the
 * original: each loop plays while its state lasts and stops when it ends, when the player dies or
 * leaves the world ({@code docs/modpack/industrialcraft-2-ferramentas.md} and
 * {@code industrialcraft-2-armaduras.md}, § Sons). One sound instance per loop at most.
 */
public final class Ic2LoopSounds {
	private static final Map<SoundEvent, Loop> PLAYING = new HashMap<>();
	/** Whether the worn jetpack fired this tick, as {@link Ic2ItemsClient} moved the player. */
	private static boolean jetpackFiring;
	/** Whether the chainsaw was the held item last tick. */
	private static boolean heldChainsaw;

	private Ic2LoopSounds() {
	}

	/** Registered after the tick that moves the wearer, so the jetpack state is this tick's. */
	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(Ic2LoopSounds::tick);
	}

	/** The local jetpack fired, or not, this tick. */
	public static void jetpackFiring(boolean firing) {
		jetpackFiring = firing;
	}

	private static void tick(Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		if (player == null || !player.isAlive() || minecraft.level == null) {
			stopAll();
			jetpackFiring = false;
			heldChainsaw = false;
			return;
		}
		ItemStack held = player.getMainHandItem();

		boolean chainsaw = held.getItem() instanceof ChainsawItem;
		keep(minecraft, player, Ic2Sounds.CHAINSAW_IDLE, chainsaw);
		if (heldChainsaw && !chainsaw) {
			minecraft.level.playLocalSound(player.getX(), player.getY(), player.getZ(), Ic2Sounds.CHAINSAW_STOP, SoundSource.PLAYERS, 1.0F,
					1.0F, false);
		}
		heldChainsaw = chainsaw;

		keep(minecraft, player, Ic2Sounds.JETPACK_LOOP, jetpackFiring);

		boolean drilling = ElectricToolItem.isDrill(held) && ((ElectricToolItem) held.getItem()).canOperate(held)
				&& minecraft.gameMode != null && minecraft.gameMode.isDestroying();
		keep(minecraft, player, Ic2Sounds.DRILL_USE_LOOP, drilling);

		keep(minecraft, player, Ic2Sounds.NANOSABRE_IDLE, held.getItem() instanceof NanoSaberItem && NanoSaberItem.isActive(held));

		ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
		keep(minecraft, player, Ic2Sounds.QUANTUM_HELMET_LOOP,
				head.is(Ic2Armor.QUANTUM_HELMET) && Ic2Electric.charge(head) > 0 && player.isUnderWater());
	}

	/** Starts the loop of {@code sound} when {@code on} and none plays for this player; stops it otherwise. */
	private static void keep(Minecraft minecraft, LocalPlayer player, SoundEvent sound, boolean on) {
		Loop loop = PLAYING.get(sound);
		if (loop != null && (!on || loop.isStopped() || loop.player != player)) {
			loop.end();
			PLAYING.remove(sound);
			loop = null;
		}
		if (on && loop == null) {
			loop = new Loop(sound, player);
			PLAYING.put(sound, loop);
			minecraft.getSoundManager().play(loop);
		}
	}

	private static void stopAll() {
		for (Loop loop : PLAYING.values()) {
			loop.end();
		}
		PLAYING.clear();
	}

	/** A looping sound that follows the player and ends when told or when the player is gone. */
	private static final class Loop extends AbstractTickableSoundInstance {
		private final LocalPlayer player;

		Loop(SoundEvent sound, LocalPlayer player) {
			super(sound, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
			this.player = player;
			this.looping = true;
			this.delay = 0;
			follow();
		}

		private void follow() {
			x = player.getX();
			y = player.getY();
			z = player.getZ();
		}

		@Override
		public void tick() {
			if (player.isRemoved() || !player.isAlive()) {
				stop();
				return;
			}
			follow();
		}

		void end() {
			stop();
		}
	}
}
