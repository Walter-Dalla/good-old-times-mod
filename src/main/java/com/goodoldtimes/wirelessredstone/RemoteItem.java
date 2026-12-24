package com.goodoldtimes.wirelessredstone;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.goodoldtimes.wirelessredstone.ether.Ether;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The wireless remote: transmits on its frequency while the use button is held. The spec is the
 * section "Controle remoto" of {@code docs/modpack/wireless-redstone.md}.
 *
 * <p>Only the server turns it on: a client does not know that its player is jammed, so it waits to be
 * told that the item is in use. In the ether the remote is a mobile emitter whose key is the UUID of
 * the player.
 */
public final class RemoteItem extends Item {
	/** A block entity a click with the remote tunes: it takes the remote's frequency, 1 to 5000. */
	public interface FrequencyHolder {
		/** Called on the server only. */
		void setFrequency(int frequency);
	}

	/** The players whose remote is on. */
	private static final Set<UUID> ON = new HashSet<>();

	RemoteItem(Properties properties) {
		super(properties);
	}

	static void register() {
		UseBlockCallback.EVENT.register(RemoteItem::useBlock);
		ServerTickEvents.END_SERVER_TICK.register(RemoteItem::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ON.clear());
	}

	/** Whether the player is holding down the use of a remote. */
	public static boolean isOn(Player player) {
		return player.isUsingItem() && player.getUseItem().getItem() instanceof RemoteItem;
	}

	/** On a block that takes a frequency the click only gives it; on any other the remote turns on and the block is used as well. */
	private static InteractionResult useBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		ItemStack remote = player.getItemInHand(hand);
		if (!(remote.getItem() instanceof RemoteItem) || player.isSecondaryUseActive() || player.isSpectator()) {
			return InteractionResult.PASS;
		}
		int frequency = WirelessFrequency.of(remote);
		if (frequency != Ether.NO_FREQUENCY && level.getBlockEntity(hit.getBlockPos()) instanceof FrequencyHolder holder) {
			if (!level.isClientSide()) {
				holder.setFrequency(frequency);
			}
			return InteractionResult.SUCCESS;
		}
		if (player instanceof ServerPlayer server) {
			turnOn(server, hand);
		}
		return InteractionResult.PASS;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player.isSecondaryUseActive()) {
			return WirelessDevices.openScreen(player, hand);
		}
		if (WirelessFrequency.of(player.getItemInHand(hand)) == Ether.NO_FREQUENCY) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer server) {
			turnOn(server, hand);
		}
		return InteractionResult.CONSUME;
	}

	private static void turnOn(ServerPlayer player, InteractionHand hand) {
		int frequency = WirelessFrequency.of(player.getItemInHand(hand));
		if (frequency == Ether.NO_FREQUENCY || isOn(player) || JamServer.isJammed(player)) {
			return;
		}
		player.startUsingItem(hand);
		ON.add(player.getUUID());
		EtherState.get(player.level().getServer()).addMobile(player.getUUID(), frequency);
	}

	@Override
	public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
		if (entity instanceof ServerPlayer player) {
			turnOff(player.level().getServer(), player.getUUID());
		}
		return false;
	}

	private static void turnOff(MinecraftServer server, UUID player) {
		if (ON.remove(player)) {
			EtherState.get(server).removeMobile(player);
		}
	}

	/** Turns off the remotes nobody released: another slot, a menu, a jam, a death, a player who left. */
	private static void tick(MinecraftServer server) {
		for (UUID id : List.copyOf(ON)) {
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player != null && isOn(player)) {
				if (player.isAlive() && player.containerMenu == player.inventoryMenu && !JamServer.isJammed(player)) {
					continue;
				}
				player.stopUsingItem();
			}
			turnOff(server, id);
		}
	}

	/** No end but the release. */
	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return Integer.MAX_VALUE;
	}

	@Override
	public Component getName(ItemStack stack) {
		return WirelessDevices.name(super.getName(stack), stack);
	}
}
