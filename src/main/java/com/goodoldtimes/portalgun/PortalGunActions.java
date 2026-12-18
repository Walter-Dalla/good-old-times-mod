package com.goodoldtimes.portalgun;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.GrabRule;
import com.goodoldtimes.portalgun.rule.GunRule;
import com.goodoldtimes.portalgun.rule.MoonRule;
import com.goodoldtimes.portalgun.rule.PortalColour;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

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

	/**
	 * The player reached a portal linked to the moon: the client turns the camera to the moon and zooms
	 * out from it; id {@code good-old-times:portal_moon}, server to client, empty.
	 */
	public record MoonPayload() implements CustomPacketPayload {
		public static final Type<MoonPayload> TYPE = new Type<>(GoodOldTimes.id("portal_moon"));
		public static final StreamCodec<ByteBuf, MoonPayload> CODEC = StreamCodec.unit(new MoonPayload());

		@Override
		public Type<MoonPayload> type() {
			return TYPE;
		}
	}

	/** The last mask sent to a player, with the dimension and the pair it was about. */
	private record Sent(ResourceKey<Level> level, ChannelKey key, int mask) {
	}

	/** The portals a player shot at the moon, and the server tick that opens them all. */
	private record MoonShot(int due, Set<PortalNetwork.Side> sides) {
	}

	/** Blocks as {@code level} has them, air where the chunk is not loaded: a ray through it loads nothing. */
	record LoadedBlocks(ServerLevel level) implements BlockGetter {
		@Override
		public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
			return level.hasChunkAt(pos) ? level.getBlockEntity(pos) : null;
		}

		@Override
		public BlockState getBlockState(BlockPos pos) {
			return level.hasChunkAt(pos) ? level.getBlockState(pos) : Blocks.AIR.defaultBlockState();
		}

		@Override
		public FluidState getFluidState(BlockPos pos) {
			return getBlockState(pos).getFluidState();
		}

		@Override
		public int getHeight() {
			return level.getHeight();
		}

		@Override
		public int getMinY() {
			return level.getMinY();
		}
	}

	private static final Map<UUID, MoonShot> MOON_SHOTS = new ConcurrentHashMap<>();
	private static final Map<UUID, Sent> SENT = new ConcurrentHashMap<>();
	/** The server tick of each player's last shot: one shot a tick at most, as the original's key edge allowed. */
	private static final Map<UUID, Integer> LAST_SHOT = new ConcurrentHashMap<>();

	private PortalGunActions() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(FirePayload.TYPE, FirePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ResetPayload.TYPE, ResetPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OpenPortalsPayload.TYPE, OpenPortalsPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(MoonPayload.TYPE, MoonPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(FirePayload.TYPE, PortalGunActions::fire);
		ServerPlayNetworking.registerGlobalReceiver(ResetPayload.TYPE, PortalGunActions::reset);
		ServerTickEvents.END_SERVER_TICK.register(PortalGunActions::openMoonPortals);
		ServerTickEvents.END_SERVER_TICK.register(PortalGunActions::sendMasks);
		ServerPlayConnectionEvents.DISCONNECT.register(PortalGunActions::onDisconnect);
	}

	/**
	 * The receiver of {@link FirePayload}: a gun in the main hand that may fire the colour shoots
	 * it, remembers it as its last colour and plays the shot's sound at the player. A payload with
	 * no colour, a dead or spectating player and a second shot in the same server tick are ignored.
	 * With something held it is no shot, whatever colour the gun fires: see {@link GrabHolding#fire}. Nor is
	 * it with the look on a gun pedestal, which the click is for.
	 * A shot aimed at the moon also opens a moon portal of its colour, {@link MoonRule#COUNTDOWN} ticks
	 * later.
	 */
	public static void fire(FirePayload payload, ServerPlayNetworking.Context context) {
		ServerPlayer player = context.player();
		ItemStack stack = player.getMainHandItem();
		if (payload.colour() == null || !canAct(player) || !(stack.getItem() instanceof PortalGunItem)) {
			return;
		}
		if (GrabHolding.fire(player, payload.colour()) || !GunRule.canFire(PortalGunItem.single(stack), payload.colour())
				|| looksAtPedestal(player)) {
			return;
		}
		int tick = context.server().getTickCount();
		Integer last = LAST_SHOT.put(player.getUUID(), tick);
		if (last != null && last == tick) {
			return;
		}
		ServerLevel level = player.level();
		ChannelKey key = PortalGunItem.key(stack, player);
		PortalProjectileEntity.fire(level, player, key, payload.colour());
		if (aimsAtTheMoon(level, player)) {
			PortalNetwork.Side side = new PortalNetwork.Side(key, payload.colour());
			PortalNetwork.of(level).awaitMoon(side);
			// A second shot does not start the count again: both portals open when the first one does.
			MOON_SHOTS.computeIfAbsent(player.getUUID(), id -> new MoonShot(tick + MoonRule.COUNTDOWN, new HashSet<>())).sides().add(side);
		}
		stack.set(PortalGun.LAST, payload.colour());
		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				payload.colour() == PortalColour.BLUE ? PortalGunSounds.FIRE_BLUE : PortalGunSounds.FIRE_ORANGE, SoundSource.PLAYERS,
				PortalGunSounds.VOLUME_FIRE, 1.0F);
	}

	/** The celestial fraction of {@code level}, on either side: 0 at noon, 0.5 at midnight. */
	public static double celestialFraction(Level level) {
		return level.environmentAttributes().getDimensionValue(EnvironmentAttributes.SUN_ANGLE) / 360.0;
	}

	/** Whether {@code player} looks at the moon with nothing in the way, in the overworld. */
	private static boolean aimsAtTheMoon(ServerLevel level, ServerPlayer player) {
		if (level.dimension() != Level.OVERWORLD) {
			return false;
		}
		if (!MoonRule.aimed(celestialFraction(level), player.getYRot(), player.getXRot())) {
			return false;
		}
		Vec3 eyes = player.getEyePosition();
		return new LoadedBlocks(level).clip(new ClipContext(eyes, eyes.add(player.getLookAngle().scale(MoonRule.AIM_RAY)),
				ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player)).getType() == HitResult.Type.MISS;
	}

	/** End of each server tick: the moon portals whose countdown ended open, unless closed meanwhile. */
	private static void openMoonPortals(MinecraftServer server) {
		for (Iterator<MoonShot> shots = MOON_SHOTS.values().iterator(); shots.hasNext();) {
			MoonShot shot = shots.next();
			if (server.getTickCount() >= shot.due()) {
				shots.remove();
				ServerLevel level = server.overworld();
				shot.sides().forEach(side -> PortalNetwork.of(level).openAwaitedMoon(level, side));
			}
		}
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

	/** Whether the nearest thing {@code player} looks at, up to {@link GrabRule#REACH} blocks and the first block, is a gun pedestal. */
	public static boolean looksAtPedestal(Player player) {
		Vec3 eyes = player.getEyePosition();
		Vec3 to = player.pick(GrabRule.REACH, 1.0F, false).getLocation();
		EntityHitResult looked = ProjectileUtil.getEntityHitResult(player, eyes, to,
				player.getBoundingBox().expandTowards(to.subtract(eyes)).inflate(1.0),
				entity -> entity.isPickable() && !entity.isSpectator(), eyes.distanceToSqr(to));
		return looked != null && looked.getEntity() instanceof GunPedestalEntity;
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

	/** A player who leaves is sent the mask again when back; a moon portal still awaited does not open. */
	public static void onDisconnect(ServerGamePacketListenerImpl handler, MinecraftServer server) {
		SENT.remove(handler.getPlayer().getUUID());
		LAST_SHOT.remove(handler.getPlayer().getUUID());
		MoonShot shot = MOON_SHOTS.remove(handler.getPlayer().getUUID());
		if (shot != null) {
			// The countdown was the player's; a side another player's shot awaits too stays awaited.
			ServerLevel level = server.overworld();
			shot.sides().stream().filter(side -> MOON_SHOTS.values().stream().noneMatch(other -> other.sides().contains(side)))
					.forEach(side -> PortalNetwork.of(level).forgetMoon(side));
		}
	}
}
