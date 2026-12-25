package com.goodoldtimes.ee2;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.charge.ChargeRule;
import com.goodoldtimes.ee2.power.ArmorKeys;
import com.goodoldtimes.ee2.power.HotbarTicker;
import com.goodoldtimes.ee2.power.PowerState;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The seven keys of Equivalent Exchange 2 as the server sees them ({@code docs/modpack/equivalent-exchange-2-poder.md}).
 * Five act once per press: the client sends a {@link KeyPayload} and the {@link Ee2KeyItem} in the main hand answers
 * it; with any other item there, or nothing, the armour answers ({@link ArmorKeys}). The other two, jump and sneak, are
 * a state asked with {@link #isHeld}. Registers the repair with covalence dust too.
 */
public final class Ee2Power {
	/** The keys by the number they travel with, which is the original's. */
	public static final int KEY_EXTRA = 0;
	public static final int KEY_CHARGE = 1;
	public static final int KEY_TOGGLE = 2;
	public static final int KEY_RELEASE = 3;
	public static final int KEY_LEFT_CLICK = 4;
	/** Held, not pressed: asked with {@link #isHeld}, as {@link #KEY_SNEAK}. */
	public static final int KEY_JUMP = 5;
	public static final int KEY_SNEAK = 6;

	/** One press of a key; id {@code good-old-times:ee2_key}, client to server. */
	public record KeyPayload(int key) implements CustomPacketPayload {
		public static final Type<KeyPayload> TYPE = new Type<>(GoodOldTimes.id("ee2_key"));
		public static final StreamCodec<ByteBuf, KeyPayload> CODEC = ByteBufCodecs.VAR_INT.map(KeyPayload::new, KeyPayload::key);

		@Override
		public Type<KeyPayload> type() {
			return TYPE;
		}
	}

	/** The held keys of one client, a bit each ({@link #heldBit}), sent when they change; id {@code good-old-times:ee2_held}, client to server. */
	public record HeldPayload(byte flags) implements CustomPacketPayload {
		public static final Type<HeldPayload> TYPE = new Type<>(GoodOldTimes.id("ee2_held"));
		public static final StreamCodec<ByteBuf, HeldPayload> CODEC = ByteBufCodecs.BYTE.map(HeldPayload::new, HeldPayload::flags);

		@Override
		public Type<HeldPayload> type() {
			return TYPE;
		}
	}

	/** Server side: the last flags each player's client sent. */
	private static final Map<UUID, Byte> HELD = new ConcurrentHashMap<>();
	/** Client side: the local player's flags. */
	private static volatile byte localHeld;
	private static @Nullable ArmorKeys armorKeys;

	private Ee2Power() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(KeyPayload.TYPE, KeyPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(KeyPayload.TYPE, (payload, context) -> handle(context.player(), payload.key()));
		PayloadTypeRegistry.serverboundPlay().register(HeldPayload.TYPE, HeldPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(HeldPayload.TYPE, (payload, context) -> hold(context.player(), payload.flags()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> forget(handler.getPlayer()));
		HotbarTicker.register();
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, GoodOldTimes.id("ee2_covalence_repair"), CovalenceRepairRecipe.SERIALIZER);
	}

	/** Whether the player may use the keys: alive and not a spectator, who keeps the inventory. */
	public static boolean canAct(Player player) {
		return player.isAlive() && !player.isSpectator();
	}

	/** Says who answers the keys for the armour; called once, while the mod registers. */
	public static void setArmorKeys(ArmorKeys keys) {
		if (armorKeys != null) {
			throw new IllegalStateException("The armour keys already have an owner");
		}
		armorKeys = keys;
	}

	/** The receiver of {@link KeyPayload}: a client can send any number, with anything in the hand. */
	public static void handle(ServerPlayer player, int key) {
		handle(player, key, armorKeys);
	}

	/**
	 * {@code key} to the {@link Ee2KeyItem} in the main hand, which keeps it even when it does nothing with it; without
	 * one, to {@code armor}, null for none.
	 */
	public static void handle(ServerPlayer player, int key, @Nullable ArmorKeys armor) {
		ItemStack stack = player.getMainHandItem();
		if (stack.getItem() instanceof Ee2KeyItem item) {
			dispatch(item, stack, player.level(), player, key, player.isShiftKeyDown());
		} else if (armor != null && canAct(player)) {
			switch (key) {
				case KEY_EXTRA -> armor.extra(player);
				case KEY_CHARGE -> armor.charge(player);
				case KEY_TOGGLE -> armor.toggle(player);
				case KEY_RELEASE -> armor.release(player);
				default -> {
				}
			}
		}
	}

	/** The bit of {@link #KEY_JUMP} or {@link #KEY_SNEAK} in the flags of the held keys. */
	public static int heldBit(int key) {
		if (key != KEY_JUMP && key != KEY_SNEAK) {
			throw new IllegalArgumentException("Not a held key: " + key);
		}
		return 1 << key - KEY_JUMP;
	}

	/**
	 * Whether {@link #KEY_JUMP} or {@link #KEY_SNEAK} is down for {@code player}: on the server, as the player's client
	 * last said (up when it never said anything); on the client, the local player's.
	 */
	public static boolean isHeld(Player player, int key) {
		int flags = player.level().isClientSide() ? localHeld : HELD.getOrDefault(player.getUUID(), (byte) 0);
		return (flags & heldBit(key)) != 0;
	}

	/** The receiver of {@link HeldPayload}: replaces what the player's client said before. */
	public static void hold(ServerPlayer player, byte flags) {
		HELD.put(player.getUUID(), flags);
	}

	/** A player who leaves holds no key any more, and loses the modes and the effects. */
	public static void forget(ServerPlayer player) {
		HELD.remove(player.getUUID());
		PowerState.forget(player.getUUID());
	}

	/** Client side: what {@link #isHeld} answers there. */
	public static void setLocalHeld(byte flags) {
		localHeld = flags;
	}

	/** What {@code key} does to {@code stack}, whose item is {@code item}; an unknown key, or a player who {@link #canAct cannot act}, does nothing. */
	public static void dispatch(Ee2KeyItem item, ItemStack stack, ServerLevel level, ServerPlayer player, int key, boolean sneaking) {
		if (!canAct(player)) {
			return;
		}
		switch (key) {
			case KEY_EXTRA -> item.onExtra(stack, level, player);
			case KEY_CHARGE -> {
				if (sneaking) {
					play(level, player, ChargeRule.unchargeStack(stack, item.maxCharge()));
				} else {
					ChargeRule.raiseGoalOf(stack, item.maxCharge());
				}
			}
			case KEY_TOGGLE -> item.onToggle(stack, level, player);
			case KEY_RELEASE -> item.onRelease(stack, level, player);
			case KEY_LEFT_CLICK -> item.onLeftClick(stack, level, player);
			default -> {
			}
		}
	}

	/** Plays a sound of the charge at the player, heard by everyone near; null plays nothing. */
	public static void play(ServerLevel level, ServerPlayer player, ChargeRule.@Nullable Cue cue) {
		if (cue == null) {
			return;
		}
		SoundEvent sound = switch (cue.sound()) {
			case TICK -> Ee2Sounds.CHARGE_TICK;
			case FLASH -> Ee2Sounds.FLASH;
			case BREAK -> Ee2Sounds.BREAK;
		};
		level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, cue.volume(), cue.pitch());
	}
}
