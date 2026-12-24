package com.goodoldtimes.ee2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.charge.ChargeRule;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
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
 * The four keys of Equivalent Exchange 2 as the server sees them: the client sends one
 * {@link KeyPayload} per press and the {@link Ee2KeyItem} in the main hand answers it. Any other
 * item, or an empty hand, answers nothing. Registers the repair with covalence dust too.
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
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, GoodOldTimes.id("ee2_covalence_repair"), CovalenceRepairRecipe.SERIALIZER);
	}

	/** Whether the player may use the keys: alive and not a spectator, who keeps the inventory. */
	public static boolean canAct(Player player) {
		return player.isAlive() && !player.isSpectator();
	}

	/** The receiver of {@link KeyPayload}: a client can send any number, with anything in the hand. */
	public static void handle(ServerPlayer player, int key) {
		ItemStack stack = player.getMainHandItem();
		if (stack.getItem() instanceof Ee2KeyItem item) {
			dispatch(item, stack, player.level(), player, key, player.isShiftKeyDown());
		}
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
