package com.goodoldtimes.portalgun;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.GunRule;
import com.goodoldtimes.portalgun.rule.PortalColour;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * What the gun's keys do, decided on the server ({@code docs/modpack/portal-gun.md}, section "Controles"):
 * the client sends {@link FirePayload} and {@link ResetPayload}; the server tells each player
 * holding a gun which portals of the gun's pair are open ({@link OpenPortalsPayload}). The
 * original read the keys and fired in the client tick. Called from {@link PortalGun#register()}.
 */
public final class PortalGunActions {
	/**
	 * Fire a shot of {@code colour}; id {@code good-old-times:portal_fire}, client to server, the
	 * colour's index. An index that names no colour decodes to a null colour, which the receiver
	 * ignores: a bad byte from a client drops the shot, not the connection.
	 */
	public record FirePayload(@Nullable PortalColour colour) implements CustomPacketPayload {
		public static final Type<FirePayload> TYPE = new Type<>(GoodOldTimes.id("portal_fire"));
		public static final StreamCodec<ByteBuf, FirePayload> CODEC = ByteBufCodecs.VAR_INT.map(
				index -> new FirePayload(index >= 0 && index < PortalColour.values().length ? PortalColour.values()[index] : null),
				payload -> payload.colour() == null ? -1 : payload.colour().ordinal());

		@Override
		public Type<FirePayload> type() {
			return TYPE;
		}
	}

	/** Close the portals of the gun's pair; id {@code good-old-times:portal_reset}, client to server. */
	public record ResetPayload() implements CustomPacketPayload {
		public static final Type<ResetPayload> TYPE = new Type<>(GoodOldTimes.id("portal_reset"));
		public static final StreamCodec<ByteBuf, ResetPayload> CODEC = StreamCodec.unit(new ResetPayload());

		@Override
		public Type<ResetPayload> type() {
			return TYPE;
		}
	}

	/**
	 * Which portals of the pair of the gun in the main hand are open: bit 1 the blue one, bit 2 the
	 * orange one ({@link PortalNetwork#mask}); id {@code good-old-times:portal_open}, server to client.
	 */
	public record OpenPortalsPayload(byte mask) implements CustomPacketPayload {
		public static final Type<OpenPortalsPayload> TYPE = new Type<>(GoodOldTimes.id("portal_open"));
		public static final StreamCodec<ByteBuf, OpenPortalsPayload> CODEC = ByteBufCodecs.BYTE.map(OpenPortalsPayload::new, OpenPortalsPayload::mask);

		@Override
		public Type<OpenPortalsPayload> type() {
			return TYPE;
		}
	}

	/** The last mask sent to a player, with the dimension and the pair it was about. */
	private record Sent(ResourceKey<Level> level, ChannelKey key, int mask) {
	}

	private static final Map<UUID, Sent> SENT = new ConcurrentHashMap<>();
	/** The server tick of each player's last shot: one shot a tick at most, as the original's key edge allowed. */
	private static final Map<UUID, Integer> LAST_SHOT = new ConcurrentHashMap<>();

	private PortalGunActions() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(FirePayload.TYPE, FirePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ResetPayload.TYPE, ResetPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OpenPortalsPayload.TYPE, OpenPortalsPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(FirePayload.TYPE, PortalGunActions::fire);
		ServerPlayNetworking.registerGlobalReceiver(ResetPayload.TYPE, PortalGunActions::reset);
		ServerTickEvents.END_SERVER_TICK.register(PortalGunActions::sendMasks);
		ServerPlayConnectionEvents.DISCONNECT.register(PortalGunActions::onDisconnect);
	}

	/**
	 * The receiver of {@link FirePayload}: a gun in the main hand that may fire the colour shoots
	 * it, remembers it as its last colour and plays the shot's sound at the player. A payload with
	 * no colour, a dead or spectating player and a second shot in the same server tick are ignored.
	 * With something held it is no shot, whatever colour the gun fires: see {@link GrabHolding#fire}.
	 */
	public static void fire(FirePayload payload, ServerPlayNetworking.Context context) {
		ServerPlayer player = context.player();
		ItemStack stack = player.getMainHandItem();
		if (payload.colour() == null || !canAct(player) || !(stack.getItem() instanceof PortalGunItem)) {
			return;
		}
		if (GrabHolding.fire(player, payload.colour()) || !GunRule.canFire(PortalGunItem.single(stack), payload.colour())) {
			return;
		}
		int tick = context.server().getTickCount();
		Integer last = LAST_SHOT.put(player.getUUID(), tick);
		if (last != null && last == tick) {
			return;
		}
		ServerLevel level = player.level();
		PortalProjectileEntity.fire(level, player, PortalGunItem.key(stack, player), payload.colour());
		stack.set(PortalGun.LAST, payload.colour());
		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				payload.colour() == PortalColour.BLUE ? PortalGunSounds.FIRE_BLUE : PortalGunSounds.FIRE_ORANGE, SoundSource.PLAYERS,
				PortalGunSounds.VOLUME_FIRE, 1.0F);
	}

	/**
	 * The receiver of {@link ResetPayload}: a gun in the main hand that may reset closes both
	 * portals of its pair and plays the reset sound at the player, even with no portal open. A
	 * dead or spectating player is ignored.
	 */
	public static void reset(ResetPayload payload, ServerPlayNetworking.Context context) {
		ServerPlayer player = context.player();
		ItemStack stack = player.getMainHandItem();
		if (!canAct(player) || !(stack.getItem() instanceof PortalGunItem) || !GunRule.canReset(PortalGunItem.single(stack))) {
			return;
		}
		ServerLevel level = player.level();
		PortalNetwork.of(level).closeKey(level, PortalGunItem.key(stack, player));
		level.playSound(null, player.getX(), player.getY(), player.getZ(), PortalGunSounds.RESET, SoundSource.PLAYERS,
				PortalGunSounds.VOLUME_RESET, 1.0F);
	}

	/** Whether the player may use the gun's keys: alive and not a spectator. */
	public static boolean canAct(Player player) {
		return player.isAlive() && !player.isSpectator();
	}

	/**
	 * End of each server tick: each player holding a gun in the main hand gets the mask of the
	 * gun's pair in the player's dimension when the dimension, the pair or the mask differs from
	 * what was sent last.
	 */
	private static void sendMasks(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ItemStack stack = player.getMainHandItem();
			if (!(stack.getItem() instanceof PortalGunItem) || !ServerPlayNetworking.canSend(player, OpenPortalsPayload.TYPE)) {
				continue;
			}
			ServerLevel level = player.level();
			ChannelKey key = PortalGunItem.key(stack, player);
			int mask = PortalNetwork.of(level).mask(key);
			if (markSent(player.getUUID(), level.dimension(), key, mask)) {
				ServerPlayNetworking.send(player, new OpenPortalsPayload((byte) mask));
			}
		}
	}

	/**
	 * Whether the mask has to be sent to {@code player}: the dimension, the pair or the mask differs
	 * from what was sent last (or nothing was). When it does, this is recorded as sent.
	 */
	public static boolean markSent(UUID player, ResourceKey<Level> level, ChannelKey key, int mask) {
		Sent now = new Sent(level, key, mask);
		return !now.equals(SENT.put(player, now));
	}

	/** A player who leaves is sent the mask again when back. */
	public static void onDisconnect(ServerGamePacketListenerImpl handler, MinecraftServer server) {
		SENT.remove(handler.getPlayer().getUUID());
		LAST_SHOT.remove(handler.getPlayer().getUUID());
	}
}
