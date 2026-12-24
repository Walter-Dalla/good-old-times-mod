package com.goodoldtimes.ee2;

import com.goodoldtimes.GoodOldTimes;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * The four keys of Equivalent Exchange 2 as the server sees them: the client sends one
 * {@link KeyPayload} per press and the {@link Ee2KeyItem} in the main hand answers it. Any other
 * item, or an empty hand, answers nothing.
 */
public final class Ee2Power {
	/** The keys by the number they travel with, which is the original's. */
	public static final int KEY_EXTRA = 0;
	public static final int KEY_CHARGE = 1;
	public static final int KEY_TOGGLE = 2;
	public static final int KEY_RELEASE = 3;

	/** One press of a key; id {@code good-old-times:ee2_key}, client to server. */
	public record KeyPayload(int key) implements CustomPacketPayload {
		public static final Type<KeyPayload> TYPE = new Type<>(GoodOldTimes.id("ee2_key"));
		public static final StreamCodec<ByteBuf, KeyPayload> CODEC = ByteBufCodecs.VAR_INT.map(KeyPayload::new, KeyPayload::key);

		@Override
		public Type<KeyPayload> type() {
			return TYPE;
		}
	}

	private Ee2Power() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(KeyPayload.TYPE, KeyPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(KeyPayload.TYPE, (payload, context) -> handle(context.player(), payload.key()));
	}

	/** The receiver of {@link KeyPayload}: a client can send any number, with anything in the hand. */
	public static void handle(ServerPlayer player, int key) {
		ItemStack stack = player.getMainHandItem();
		if (stack.getItem() instanceof Ee2KeyItem item) {
			dispatch(item, stack, player.level(), player, key, player.isShiftKeyDown());
		}
	}

	/** What {@code key} does to {@code stack}, whose item is {@code item}; an unknown key does nothing. */
	public static void dispatch(Ee2KeyItem item, ItemStack stack, ServerLevel level, ServerPlayer player, int key, boolean sneaking) {
		switch (key) {
			case KEY_EXTRA -> item.onExtra(stack, level, player);
			case KEY_TOGGLE -> item.onToggle(stack, level, player);
			case KEY_RELEASE -> item.onRelease(stack, level, player);
			default -> {
			}
		}
	}
}
