package com.goodoldtimes.ee2.element;

import java.util.List;
import java.util.stream.Stream;

import com.goodoldtimes.ee2.power.PowerPayer;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.item.ItemStack;

/**
 * What an item does for a player just by being one of the nine stacks of the hotbar, switched on or not
 * ({@code docs/modpack/equivalent-exchange-2-elementos.md}, Proteções and Voo). An item only has to implement this: the
 * damage and the flight look for it by themselves.
 */
public interface HotbarGift {
	/** How an item lifts its player at this moment. */
	enum Lift {
		NONE,
		/** The player may fly, for free. */
		MAY_FLY,
		/** The player is flying, whether they want it or not. */
		FLYING,
		/** The player may fly, and the item is switched on, and pays for it, while they do. */
		PAID
	}

	/** Fire, lava and what burns do not hurt. */
	default boolean fireproof() {
		return false;
	}

	/** Falls do not hurt. */
	default boolean softLanding() {
		return false;
	}

	default Lift lift(ServerPlayer player) {
		return Lift.NONE;
	}

	/** Called once: the damage the gifts refuse. */
	static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(entity instanceof ServerPlayer player) || !refuses(player, source));
	}

	private static boolean refuses(ServerPlayer player, DamageSource source) {
		// In 1.2.5 the ball of a ghast hurt also who did not burn, and an ender pearl also who did not fall.
		return source.is(DamageTypeTags.IS_FIRE) && !(source.getDirectEntity() instanceof LargeFireball) && isFireproof(player)
				|| source.is(DamageTypeTags.IS_FALL) && !source.is(DamageTypes.ENDER_PEARL) && gifts(player).anyMatch(HotbarGift::softLanding);
	}

	static boolean isFireproof(ServerPlayer player) {
		return gifts(player).anyMatch(HotbarGift::fireproof);
	}

	private static Stream<HotbarGift> gifts(ServerPlayer player) {
		return hotbar(player).stream().map(ItemStack::getItem).filter(HotbarGift.class::isInstance).map(HotbarGift.class::cast);
	}

	/** The nine live stacks. */
	static List<ItemStack> hotbar(ServerPlayer player) {
		return player.getInventory().getNonEquipmentItems().subList(0, Inventory.getSelectionSize());
	}

	/**
	 * Every tick of a fireproof item: the flames go out four times as fast, and at once in lava, which does not set the
	 * player on fire.
	 */
	static void coolDown(ServerPlayer player) {
		int left = player.getRemainingFireTicks();
		if (left <= 0) {
			return;
		}
		if (player.isInLava() || left <= 3) {
			player.clearFire();
			player.setSharedFlagOnFire(false);
		} else {
			player.setRemainingFireTicks(left - 3);
		}
	}

	/** Whether there is time left of the effect of {@code stack}, bought now if there was none. */
	static boolean hasTime(ServerPlayer player, ItemStack stack, Runnable renew) {
		if (PowerPayer.duration(player, stack.getItem()) <= 0) {
			renew.run();
		}
		return PowerPayer.duration(player, stack.getItem()) > 0;
	}
}
