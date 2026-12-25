package com.goodoldtimes.ee2.device;

import java.util.List;
import java.util.Set;

import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.area.Shape;
import com.goodoldtimes.ee2.charge.ChargeRule;
import com.goodoldtimes.ee2.energy.TimeFactor;
import com.goodoldtimes.ee2.power.PowerPayer;
import com.goodoldtimes.ee2.power.PowerState;
import com.goodoldtimes.ee2.power.PowerState.Mode;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Watch of Flowing Time ({@code docs/modpack/equivalent-exchange-2-dispositivos.md}, Relógio): on the hotbar it slows
 * the creatures around and moves the time of day, for nothing; switched on, it also hurries the machines
 * ({@link TimeFactor}), for a duration that is paid.
 */
public class WatchItem extends ChargedDevice {
	public static final int MAX_CHARGE = 4;
	/** How far from the player's eyes the slowness reaches, in blocks to each side. */
	private static final double RANGE = 10.0;
	/** Time of day moved per tick and charge level. */
	private static final int TIME_STEP = 2;
	/** Eight days: the hour and the moon are the same after them. */
	private static final int MOON_CYCLE = 8 * 24_000;
	/** What is never slowed, besides items, experience and players: the mod's projectiles. */
	private static final Set<String> SPARED = Set.of("good-old-times:grim_arrow", "good-old-times:philosopher_essence",
			"good-old-times:lava_essence", "good-old-times:water_essence", "good-old-times:wind_essence", "good-old-times:hyperkinesis",
			"good-old-times:pyrokinesis");

	public WatchItem(Item.Properties properties) {
		super(properties, MAX_CHARGE);
	}

	/** Called once from {@code Ee2Devices}, after the hotbar's own tick is hooked. */
	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getAllLevels().forEach(WatchItem::tellTimeFactor));
	}

	/** Counts the watches at work on the hotbars of the players in the dimension, each by its charge plus one. */
	public static void tellTimeFactor(ServerLevel level) {
		int watches = 0;
		for (ServerPlayer player : level.players()) {
			if (Ee2Power.canAct(player)) {
				for (ItemStack stack : hotbar(player)) {
					if (stack.getItem() instanceof WatchItem && DeviceSupport.isOn(stack) && PowerPayer.duration(player, stack.getItem()) > 0) {
						watches += ChargeRule.level(stack) + 1;
					}
				}
			}
		}
		TimeFactor.setWatches(level, watches);
	}

	/**
	 * Divides the horizontal speed of what is in {@code box}, once: by 2, 6, 12, 257 or 626 for a charge of 0 to 4.
	 *
	 * @return the entities it slowed
	 */
	public static List<Entity> slow(ServerLevel level, AABB box, int charge) {
		int divisor = divisor(charge);
		List<Entity> slowed = level.getEntities((Entity) null, box, WatchItem::slows);
		for (Entity entity : slowed) {
			Vec3 speed = entity.getDeltaMovement();
			entity.setDeltaMovement(speed.x / divisor, speed.y, speed.z / divisor);
			// The client moves arrows, TNT and falling blocks by itself between updates.
			entity.needsSync = true;
		}
		return slowed;
	}

	private static int divisor(int charge) {
		int step = charge + 1;
		return step < 4 ? step * (step + 1) : step * step * step * step + 1;
	}

	private static boolean slows(Entity entity) {
		return !(entity instanceof ItemEntity) && !(entity instanceof ExperienceOrb) && !(entity instanceof Player)
				&& !SPARED.contains(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString());
	}

	@Override
	public void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
		player.sendSystemMessage(Component.translatable(PowerState.of(player.getUUID()).next(Mode.WATCH)));
	}

	@Override
	public void onToggle(ItemStack stack, ServerLevel level, ServerPlayer player) {
		DeviceSupport.toggle(stack, level, player);
	}

	@Override
	public boolean hasDuration() {
		return true;
	}

	@Override
	public int drain(ItemStack stack) {
		int step = ChargeRule.level(stack) + 1;
		return step * step;
	}

	@Override
	public void passive(ItemStack stack, ServerLevel level, ServerPlayer player) {
		int charge = ChargeRule.level(stack);
		switch (PowerState.of(player.getUUID()).get(Mode.WATCH)) {
			case 1 -> moveTime(level, charge * TIME_STEP);
			case 2 -> moveTime(level, -charge * TIME_STEP);
			default -> {
			}
		}
		slow(level, AABB.ofSize(player.position().add(0.0, Shape.EYES, 0.0), 2 * RANGE, 2 * RANGE, 2 * RANGE), charge);
		keepOne(stack, level, player);
	}

	/** The time was one for all dimensions; today that is the overworld's clock, which does not go below 0. */
	private static void moveTime(ServerLevel level, int step) {
		if (step != 0) {
			level.getServer().overworld().dimensionType().defaultClock().ifPresent(clock -> {
				boolean before = level.clockManager().getInstance(clock).totalTicks() + step < 0;
				level.clockManager().addTicks(clock, before ? step + MOON_CYCLE : step);
			});
		}
	}

	/**
	 * Leaves one watch on. As in the original, the watch whose turn it is toggles itself, and not the others, once for
	 * each ordered pair of watches that are on: of two the first goes off, of three only the first stays, and one that is
	 * off comes on when it has two others on after it.
	 */
	private static void keepOne(ItemStack stack, ServerLevel level, ServerPlayer player) {
		List<ItemStack> hotbar = hotbar(player);
		for (ItemStack one : hotbar) {
			if (one.getItem() instanceof WatchItem && DeviceSupport.isOn(one)) {
				for (ItemStack other : hotbar) {
					if (one != other && other.getItem() instanceof WatchItem && DeviceSupport.isOn(other)) {
						DeviceSupport.toggle(stack, level, player);
					}
				}
			}
		}
	}

	private static List<ItemStack> hotbar(ServerPlayer player) {
		return player.getInventory().getNonEquipmentItems().subList(0, Inventory.getSelectionSize());
	}
}
