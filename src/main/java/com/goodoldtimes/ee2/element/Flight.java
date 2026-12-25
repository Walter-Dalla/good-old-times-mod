package com.goodoldtimes.ee2.element;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.element.HotbarGift.Lift;
import com.goodoldtimes.ee2.power.Ee2HotbarItem;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;

/**
 * The flight the {@link HotbarGift gifts} of the hotbar give a survival or adventure player
 * ({@code docs/modpack/equivalent-exchange-2-elementos.md}, Voo). It takes back only the leave to fly it gave itself.
 */
public final class Flight {
	/** Before the turns of the hotbar, which spend the time of the items this switches. */
	private static final Identifier PHASE = GoodOldTimes.id("ee2_flight");
	/** How far below the feet a liquid still counts. */
	private static final double BELOW = 0.2;
	private static final Map<UUID, Flight> STATES = new HashMap<>();

	private boolean granted;
	private boolean inWater;
	private boolean inLava;

	private Flight() {
	}

	/** Called once. */
	public static void register() {
		ServerTickEvents.END_SERVER_TICK.addPhaseOrdering(PHASE, Event.DEFAULT_PHASE);
		ServerTickEvents.END_SERVER_TICK.register(PHASE, server -> List.copyOf(server.getPlayerList().getPlayers()).forEach(Flight::tick));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> STATES.remove(handler.player.getUUID()));
	}

	private static Flight of(ServerPlayer player) {
		return STATES.computeIfAbsent(player.getUUID(), id -> new Flight());
	}

	/** Looks for water around the player, for {@link #inWater}. */
	static void feelWater(ServerPlayer player) {
		of(player).inWater = touches(player, FluidTags.WATER);
	}

	/** Looks for lava around the player, for {@link #inLava}. */
	static void feelLava(ServerPlayer player) {
		of(player).inLava = touches(player, FluidTags.LAVA);
	}

	/** As last seen by an evertide amulet on the hotbar: without one it stays as it was. */
	static boolean inWater(ServerPlayer player) {
		return of(player).inWater;
	}

	/** As last seen by a volcanite amulet on the hotbar. */
	static boolean inLava(ServerPlayer player) {
		return of(player).inLava;
	}

	private static boolean touches(ServerPlayer player, TagKey<Fluid> liquid) {
		AABB box = player.getBoundingBox();
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY - BELOW, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
			if (player.level().hasChunkAt(pos) && player.level().getFluidState(pos).is(liquid)) {
				return true;
			}
		}
		return false;
	}

	private static void tick(ServerPlayer player) {
		boolean joined = !STATES.containsKey(player.getUUID());
		Flight state = of(player);
		if (!player.isAlive() || !player.gameMode.isSurvival()) {
			// A change of game mode decides the flight anew by itself.
			state.granted = false;
			return;
		}
		Abilities abilities = player.getAbilities();
		boolean wasFlying = abilities.flying;
		boolean lifted = false;
		boolean free = false;
		boolean paid = false;
		for (ItemStack stack : HotbarGift.hotbar(player)) {
			Lift lift = stack.getItem() instanceof HotbarGift gift ? gift.lift(player) : Lift.NONE;
			lifted |= lift != Lift.NONE;
			free |= lift == Lift.MAY_FLY || lift == Lift.FLYING;
			paid |= lift == Lift.PAID;
			// Who left the game in the air comes back in it.
			abilities.flying |= lift == Lift.FLYING || joined && lift == Lift.PAID && ElementItem.isOn(stack);
		}
		if (paid) {
			payForFlight(player, abilities, free);
		}
		boolean changed = abilities.flying != wasFlying;
		if (lifted && !abilities.mayfly) {
			abilities.mayfly = true;
			state.granted = true;
			changed = true;
		} else if (!lifted && state.granted) {
			abilities.mayfly = false;
			abilities.flying = false;
			state.granted = false;
			changed = true;
		}
		if (changed) {
			player.onUpdateAbilities();
		}
	}

	/** Switches the first paid item on in the air; on the ground, or when another item lifts the player and the time ends, all off. */
	private static void payForFlight(ServerPlayer player, Abilities abilities, boolean free) {
		for (ItemStack stack : HotbarGift.hotbar(player)) {
			if (!(stack.getItem() instanceof HotbarGift gift) || gift.lift(player) != Lift.PAID || !(stack.getItem() instanceof Ee2HotbarItem item)) {
				continue;
			}
			boolean on = ElementItem.isOn(stack);
			if (abilities.flying && !free) {
				if (!on) {
					item.onToggle(stack, player.level(), player);
				}
				return;
			}
			if (on && !(abilities.flying && HotbarGift.hasTime(player, stack, () -> item.renew(stack, player)))) {
				item.onToggle(stack, player.level(), player);
			}
		}
	}
}
