package com.goodoldtimes.wirelessredstone;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.wirelessredstone.ether.Ether;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The wireless remote: transmits on its frequency from a press of the use button until its release.
 * The spec is the section "Controle remoto e triangulador" of {@code docs/modpack/wireless-redstone.md}.
 *
 * <p>It is not an "item in use" of the game, which would stop the player from hitting, mining and
 * clicking: the server keeps who has one on, and the client tells it of the release. Only the server
 * turns it on: a client does not know that its player is jammed. In the ether the remote is a mobile
 * emitter whose key is the UUID of the player.
 */
public final class RemoteItem extends Item {
	/** A block entity a click with the remote tunes: it takes the remote's frequency, 1 to 5000. */
	public interface FrequencyHolder {
		/** Called on the server only. */
		void setFrequency(int frequency);
	}

	/**
	 * On the stack of a remote while it is on, id {@code good-old-times:wireless_remote_on}: what the
	 * drawing and the drop key read. It turns nothing on: a stack left with it is put out in the inventory.
	 */
	public static final DataComponentType<Unit> LIT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("wireless_remote_on"),
			DataComponentType.<Unit>builder().persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC).build());

	/** A remote that is on: the hand, the stack and the frequency it was turned on with. */
	private record Held(InteractionHand hand, ItemStack stack, int frequency) {
	}

	/** By player, the remotes that are on. */
	private static final Map<UUID, Held> ON = new HashMap<>();

	RemoteItem(Properties properties) {
		super(properties);
	}

	static void register() {
		UseBlockCallback.EVENT.register(RemoteItem::useBlock);
		UseItemCallback.EVENT.register((player, level, hand) -> isOtherHandOfRemote(player, hand) ? InteractionResult.FAIL : InteractionResult.PASS);
		ServerTickEvents.END_SERVER_TICK.register(RemoteItem::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ON.clear());
	}

	/** Whether the stack is a remote that shows as on. */
	public static boolean isLit(ItemStack stack) {
		return stack.has(LIT);
	}

	/** Whether the click is the off hand's turn after a remote took it: 1.2.5 had one hand. */
	private static boolean isOtherHandOfRemote(Player player, InteractionHand hand) {
		ItemStack main = player.getMainHandItem();
		return hand == InteractionHand.OFF_HAND && main.getItem() instanceof RemoteItem && WirelessFrequency.of(main) != Ether.NO_FREQUENCY
				&& !player.isSecondaryUseActive();
	}

	/** On a block that takes a frequency the click only gives it; on any other the remote turns on and the block is used as well. */
	private static InteractionResult useBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (player.isSpectator()) {
			return InteractionResult.PASS;
		}
		if (isOtherHandOfRemote(player, hand)) {
			return InteractionResult.FAIL;
		}
		ItemStack remote = player.getItemInHand(hand);
		if (!(remote.getItem() instanceof RemoteItem) || player.isSecondaryUseActive()) {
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

	/**
	 * Comes again every few ticks while the button is held, and a remote that is on ignores it. The
	 * answer is a failure so that the hand does not dip each time.
	 */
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
		return InteractionResult.FAIL;
	}

	private static void turnOn(ServerPlayer player, InteractionHand hand) {
		ItemStack remote = player.getItemInHand(hand);
		int frequency = WirelessFrequency.of(remote);
		if (isOn(player) && ON.get(player.getUUID()).frequency == frequency) {
			return;
		}
		// One that left the hand, or was tuned while on, goes off before it goes on again.
		release(player);
		if (frequency == Ether.NO_FREQUENCY || !mayTransmit(player)) {
			return;
		}
		remote.set(LIT, Unit.INSTANCE);
		ON.put(player.getUUID(), new Held(hand, remote, frequency));
		EtherState.get(player.level().getServer()).addMobile(player.getUUID(), frequency);
	}

	/** Whether the player has a remote on that is still in the hand it was turned on with. */
	public static boolean isOn(ServerPlayer player) {
		Held held = ON.get(player.getUUID());
		return held != null && player.getItemInHand(held.hand) == held.stack;
	}

	private static boolean mayTransmit(ServerPlayer player) {
		return player.isAlive() && !player.isSpectator() && player.containerMenu == player.inventoryMenu && !JamServer.isJammed(player);
	}

	/** Turns off the remote of the player; nothing happens when none is on. */
	public static void release(ServerPlayer player) {
		turnOff(player.level().getServer(), player.getUUID());
	}

	private static void turnOff(MinecraftServer server, UUID player) {
		Held held = ON.remove(player);
		if (held != null) {
			held.stack.remove(LIT);
			EtherState.get(server).removeMobile(player);
		}
	}

	/** Turns off the remotes nobody released: another slot or item, a menu, a jam, a death, a player who left. */
	private static void tick(MinecraftServer server) {
		for (UUID id : List.copyOf(ON.keySet())) {
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player == null || !isOn(player) || !mayTransmit(player)) {
				turnOff(server, id);
			}
		}
	}

	/** Puts out a stack nobody has on: saved lit, or moved away in the tick it was on. */
	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		Held held = ON.get(owner.getUUID());
		if (isLit(stack) && (held == null || held.stack != stack)) {
			stack.remove(LIT);
		}
	}

	/** Going on or off does not lower the hand. */
	@Override
	public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack before, ItemStack after) {
		return !differOnlyInLight(before, after);
	}

	/** Going on or off does not start the mining again. */
	@Override
	public boolean allowContinuingBlockBreaking(Player player, ItemStack before, ItemStack after) {
		return differOnlyInLight(before, after);
	}

	private static boolean differOnlyInLight(ItemStack before, ItemStack after) {
		return ItemStack.matches(unlit(before), unlit(after));
	}

	private static ItemStack unlit(ItemStack stack) {
		ItemStack unlit = stack.copy();
		unlit.remove(LIT);
		return unlit;
	}

	@Override
	public Component getName(ItemStack stack) {
		return WirelessDevices.name(super.getName(stack), stack);
	}
}
