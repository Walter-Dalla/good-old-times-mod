package com.goodoldtimes.ee2.pedestal;

import java.util.function.Consumer;

import com.goodoldtimes.ee2.Ee2Devices;
import com.goodoldtimes.ee2.Ee2Elements;
import com.goodoldtimes.ee2.Ee2Passive;
import com.goodoldtimes.ee2.Ee2Rings;
import com.goodoldtimes.ee2.Ee2Sounds;
import com.goodoldtimes.ee2.pedestal.effect.ArchangelEffect;
import com.goodoldtimes.ee2.pedestal.effect.AttractionEffect;
import com.goodoldtimes.ee2.pedestal.effect.ItemReach;
import com.goodoldtimes.ee2.storage.StorageAdapter;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;

/**
 * What the rings, amulets and trinkets of Equivalent Exchange 2 do on a pedestal
 * ({@code docs/modpack/equivalent-exchange-2-pedestal.md}, "Efeitos").
 */
public final class ItemPedestalEffects {
	private static final int REPAIR_INTERVAL = 2;
	private static final int HEAL_INTERVAL = 20;
	private static final int BURN_CHANCE = 5;
	private static final float BURN_DAMAGE = 3.0F;
	private static final float BURN_SECONDS = 40.0F;

	private ItemPedestalEffects() {
	}

	/** Called once from {@code Ee2Pedestal}. */
	public static void register() {
		PedestalEffects.register(Ee2Passive.BLACK_HOLE_BAND, new AttractionEffect());
		PedestalEffects.register(Ee2Passive.TALISMAN_OF_REPAIR, whileOn(ItemPedestalEffects::repair));
		PedestalEffects.register(Ee2Devices.SOUL_STONE, ItemPedestalEffects::heal);
		PedestalEffects.register(Ee2Elements.RING_OF_IGNITION, whileOn(ItemPedestalEffects::burn));
		// The original never calls the frost it has for this ring: it switches on and does nothing.
		PedestalEffects.register(Ee2Elements.ZERO_RING, whileOn(context -> {
		}));
		PedestalEffects.register(Ee2Rings.ARCHANGELS_SMITE, new ArchangelEffect());
	}

	/** Runs {@code work} in each tick switched on, and holds the switch for a second after it goes on. */
	private static PedestalEffect whileOn(Consumer<PedestalContext> work) {
		return context -> {
			if (context.justActivated()) {
				context.setCooldown(ItemReach.COOLDOWN);
			}
			if (context.activated()) {
				work.accept(context);
			}
		};
	}

	/**
	 * One point of wear off what each player near carries, not wears, every 2 ticks. As in the original the players share
	 * the count: of two, only the first is served, in every tick.
	 */
	private static void repair(PedestalContext context) {
		int timer = context.timer();
		for (Player player : context.level().getEntitiesOfClass(Player.class, ItemReach.box(context.pos()))) {
			if (timer >= REPAIR_INTERVAL) {
				timer = 0;
				StorageAdapter.repair(player.getInventory(), Inventory.INVENTORY_SIZE);
			}
			timer++;
		}
		if (timer != context.timer()) {
			context.setTimer(timer);
		}
	}

	/** Half a heart for each hurt player near, first after a whole interval. */
	private static void heal(PedestalContext context) {
		if (context.justActivated()) {
			context.setCooldown(ItemReach.COOLDOWN);
			context.setTimer(HEAL_INTERVAL);
		}
		if (!context.activated()) {
			return;
		}
		int timer = context.timer();
		if (timer <= 0) {
			timer = HEAL_INTERVAL;
			ServerLevel level = context.level();
			for (Player player : level.getEntitiesOfClass(Player.class, ItemReach.box(context.pos()), Player::isAlive)) {
				if (player.getHealth() < player.getMaxHealth()) {
					level.playSound(null, player.getX(), player.getY(), player.getZ(), Ee2Sounds.HEAL, SoundSource.PLAYERS, 0.8F, 1.5F);
					player.heal(1.0F);
				}
			}
		}
		context.setTimer(timer - 1);
	}

	/** Sets monsters alight, and no block. */
	private static void burn(PedestalContext context) {
		ServerLevel level = context.level();
		for (Monster monster : level.getEntitiesOfClass(Monster.class, ItemReach.box(context.pos()))) {
			if (level.getRandom().nextInt(BURN_CHANCE) == 0) {
				monster.hurtServer(level, level.damageSources().inFire(), BURN_DAMAGE);
				monster.igniteForSeconds(BURN_SECONDS);
			}
		}
	}
}
