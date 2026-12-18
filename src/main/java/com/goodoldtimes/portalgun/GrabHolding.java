package com.goodoldtimes.portalgun;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.rule.GrabRule;
import com.goodoldtimes.portalgun.rule.GrabRule.Kind;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Which player holds which entity with the grab key, and how it moves, on the server
 * ({@code docs/modpack/portal-gun-portais.md}, section "Agarrar"; numbers and decisions in
 * {@link GrabRule}). The client sends {@link GrabPayload} and is told with {@link HoldingPayload}.
 * Registered by {@link PortalGunGrab#register()}.
 */
public final class GrabHolding {
	/** The grab key or the zoom key; id {@code good-old-times:portal_grab}, client to server. Any other byte is ignored. */
	public record GrabPayload(byte action) implements CustomPacketPayload {
		/** Catches what the player looks at, or lets go of what is held. */
		public static final byte TOGGLE = 0;
		/** Only lets go. */
		public static final byte DROP = 1;

		public static final Type<GrabPayload> TYPE = new Type<>(GoodOldTimes.id("portal_grab"));
		public static final StreamCodec<ByteBuf, GrabPayload> CODEC = ByteBufCodecs.BYTE.map(GrabPayload::new, GrabPayload::action);

		@Override
		public Type<GrabPayload> type() {
			return TYPE;
		}
	}

	/** Whether the player holds something; id {@code good-old-times:portal_holding}, server to client, sent when it changes. */
	public record HoldingPayload(boolean holding) implements CustomPacketPayload {
		public static final Type<HoldingPayload> TYPE = new Type<>(GoodOldTimes.id("portal_holding"));
		public static final StreamCodec<ByteBuf, HoldingPayload> CODEC = ByteBufCodecs.BOOL.map(HoldingPayload::new, HoldingPayload::holding);

		@Override
		public Type<HoldingPayload> type() {
			return TYPE;
		}
	}

	/** The pack options the key obeys, as the constants of {@link GrabRule} name them. */
	public record Options(int entityMode, boolean blockWhitelist, Set<String> blockList) {
		static final Options PACK = new Options(GrabRule.GRAB_ENTITY_MODE, GrabRule.GRAB_BLOCK_WHITELIST, GrabRule.GRAB_BLOCK_LIST);
	}

	private record Held(ServerPlayer player, Entity entity, ServerLevel level) {
	}

	/** Largest offset drawn on each axis for the direction of a throw that has none. */
	private static final double RANDOM_THROW = 0.01;

	private static final Map<UUID, Held> HELD = new ConcurrentHashMap<>();

	private static @Nullable Options testOptions;

	private GrabHolding() {
	}

	/**
	 * Gametests only: other options than the pack's for every player, null to go back. Tests run side
	 * by side, so set it, use the key and clear it within one tick. Never saved.
	 *
	 * @throws IllegalStateException in a game that is not a development one
	 */
	public static void setOptionsForTest(@Nullable Options options) {
		if (!FabricLoader.getInstance().isDevelopmentEnvironment()) {
			throw new IllegalStateException("The grab options are the pack's outside a development environment");
		}
		testOptions = options;
	}

	/** Whether a player holds {@code entity}. */
	public static boolean isHeld(Entity entity) {
		return holderOf(entity) != null;
	}

	/** The player who holds {@code entity}, or null. */
	public static @Nullable ServerPlayer holderOf(Entity entity) {
		for (Held held : HELD.values()) {
			if (held.entity() == entity) {
				return held.player();
			}
		}
		return null;
	}

	/** What {@code player} holds, or null. */
	public static @Nullable Entity heldBy(ServerPlayer player) {
		Held held = HELD.get(player.getUUID());
		return held == null ? null : held.entity();
	}

	/** The receiver of {@link GrabPayload}. A dead or spectating player is ignored. */
	public static void grab(GrabPayload payload, ServerPlayNetworking.Context context) {
		ServerPlayer player = context.player();
		if (!PortalGunActions.canAct(player)) {
			return;
		}
		if (payload.action() != GrabPayload.TOGGLE && payload.action() != GrabPayload.DROP) {
			return;
		}
		boolean gun = holdsGun(player);
		if (heldBy(player) != null) {
			release(player, gun);
		} else if (payload.action() == GrabPayload.TOGGLE) {
			Entity caught = target(player, gun);
			if (caught != null) {
				hold(player, caught);
			}
			if (gun) {
				sound(player, caught == null ? PortalGunSounds.GRAB_FAIL : PortalGunSounds.GRAB_START,
						caught == null ? PortalGunSounds.VOLUME_GRAB_FAIL : PortalGunSounds.VOLUME_GRAB_START);
			}
		}
	}

	private static boolean holdsGun(ServerPlayer player) {
		return player.getMainHandItem().getItem() instanceof PortalGunItem;
	}

	/** The entity the key catches, a block already lifted, or null: nothing in reach, or a refusal. */
	private static @Nullable Entity target(ServerPlayer player, boolean gun) {
		Options options = testOptions == null ? Options.PACK : testOptions;
		HitResult looked = look(player);
		if (looked instanceof EntityHitResult hit) {
			Entity entity = hit.getEntity();
			if (!GrabRule.canGrabEntity(options.entityMode(), kind(entity), entity == player.getVehicle(), gun)) {
				return null;
			}
			Entity caught = entity.getVehicle() == null ? entity : entity.getVehicle();
			return isHeld(caught) ? null : caught;
		}
		if (!gun || !(looked instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			return null;
		}
		ServerLevel level = player.level();
		BlockState state = level.getBlockState(hit.getBlockPos());
		Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		boolean special = state.is(Blocks.GLASS) || state.is(Blocks.GLOWSTONE) || state.is(Blocks.CAKE) || state.is(Blocks.TNT);
		return GrabRule.canGrabBlock(options.blockWhitelist(), options.blockList(), id.toString(), state.is(Blocks.BEDROCK),
				id.getNamespace().equals(GoodOldTimes.MOD_ID), state.isSolidRender(), special)
				&& mayTake(player, level, hit.getBlockPos(), state)
				? GrabbedBlockEntity.lift(level, hit.getBlockPos()) : null;
	}

	/**
	 * Whether the game lets {@code player} take the block away, as when breaking it: not in a protected
	 * place, not in a game mode that may not build there, and a command block and the like only for
	 * who may use them.
	 */
	private static boolean mayTake(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
		return player.mayInteract(level, pos) && !player.blockActionRestricted(level, pos, player.gameMode())
				&& (!(state.getBlock() instanceof GameMasterBlock) || player.canUseGameMasterBlocks());
	}

	/** What the player looks at within {@link GrabRule#REACH}: the nearest entity up to the first block, else that block. */
	private static HitResult look(ServerPlayer player) {
		HitResult block = player.pick(GrabRule.REACH, 1.0F, false);
		Vec3 eyes = player.getEyePosition();
		Vec3 to = block.getLocation();
		AABB around = player.getBoundingBox().expandTowards(to.subtract(eyes)).inflate(1.0);
		EntityHitResult entity = ProjectileUtil.getEntityHitResult(player, eyes, to, around,
				candidate -> candidate.isPickable() && !candidate.isSpectator(), eyes.distanceToSqr(to));
		return entity == null ? block : entity;
	}

	/** What {@code entity} is to the rule. */
	private static Kind kind(Entity entity) {
		return switch (entity) {
			case GrabbedBlockEntity block -> Kind.GRABBED_BLOCK;
			case CubeEntity cube -> Kind.CUBE;
			case RadioEntity radio -> Kind.RADIO;
			case TurretEntity turret -> turret.isBouncy() ? Kind.BOUNCY_TURRET : Kind.TURRET;
			case GunPedestalEntity pedestal -> Kind.PEDESTAL;
			case PelletEntity pellet -> Kind.PELLET;
			case HangingEntity painting -> Kind.PAINTING;
			case LivingEntity living -> Kind.OTHER_LIVING;
			default -> Kind.OTHER;
		};
	}

	private static void hold(ServerPlayer player, Entity entity) {
		HELD.put(player.getUUID(), new Held(player, entity, player.level()));
		if (entity instanceof TurretEntity turret) {
			turret.pickedUp();
		}
		tell(player, true);
	}

	/** The one way out of holding. */
	private static void forget(UUID player) {
		Held held = HELD.remove(player);
		if (held != null && held.entity() instanceof TurretEntity turret) {
			turret.putDown();
		}
	}

	/** {@link #forget} for a player who is still here; {@code withSound} plays the stop sound at the player. */
	private static void release(ServerPlayer player, boolean withSound) {
		forget(player.getUUID());
		tell(player, false);
		if (withSound) {
			sound(player, PortalGunSounds.GRAB_STOP, PortalGunSounds.VOLUME_GRAB_STOP);
		}
	}

	/**
	 * A fire key pressed with the gun in hand: whatever the player holds is let go, and blue also
	 * throws it, unless it is a living thing.
	 *
	 * @return whether something was held, and so no portal is shot
	 */
	static boolean fire(ServerPlayer player, PortalColour colour) {
		Entity entity = heldBy(player);
		if (entity == null) {
			return false;
		}
		if (colour == PortalColour.BLUE && GrabRule.pushedByThrow(kind(entity))) {
			double dx = entity.getX() - player.getX();
			double dz = entity.getZ() - player.getZ();
			RandomSource random = player.getRandom();
			while (dx * dx + dz * dz < GrabRule.THROW_MIN_DISTANCE_SQUARED) {
				dx = (random.nextDouble() - random.nextDouble()) * RANDOM_THROW;
				dz = (random.nextDouble() - random.nextDouble()) * RANDOM_THROW;
			}
			Point push = GrabRule.throwPush(dx, dz);
			entity.push(push.x(), push.y(), push.z());
		}
		release(player, true);
		return true;
	}

	private static void tell(ServerPlayer player, boolean holding) {
		if (ServerPlayNetworking.canSend(player, HoldingPayload.TYPE)) {
			ServerPlayNetworking.send(player, new HoldingPayload(holding));
		}
	}

	private static void sound(ServerPlayer player, SoundEvent sound, float volume) {
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, 1.0F);
	}

	/** End of each server tick: what is held moves towards the point in front of its holder, or is let go. */
	static void tick(MinecraftServer server) {
		for (Held held : List.copyOf(HELD.values())) {
			ServerPlayer player = held.player();
			Entity entity = held.entity();
			boolean gun = holdsGun(player);
			if (player.isRemoved() || !PortalGunActions.canAct(player) || player.level() != held.level()) {
				release(player, false);
			} else if (entity.isRemoved() || entity == player.getVehicle()) {
				release(player, gun);
			} else if (!staysHeld(entity, gun)) {
				release(player, false);
			} else {
				move(player, entity);
			}
		}
	}

	/** Whether {@code entity} stays held with or without a gun in its holder's main hand. */
	private static boolean staysHeld(Entity entity, boolean gunInHand) {
		return gunInHand || GrabRule.heldWithoutGun(kind(entity));
	}

	/**
	 * Gives {@code entity} the speed of {@link GrabRule#speed} towards the hold point, after a jump to
	 * the player's eyes when it is too far, and turns it with the player. The original's position of
	 * an entity is the middle of its box, but a creature's, the radio included, is at its feet.
	 */
	private static void move(ServerPlayer player, Entity entity) {
		Vec3 eyes = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		Point point = GrabRule.holdPoint(eyes.x, eyes.y, eyes.z, look.x, look.y, look.z);
		double aboveFeet = entity instanceof LivingEntity || entity instanceof RadioEntity ? 0.0 : entity.getBbHeight() / 2.0;
		Vec3 position = entity.position().add(0.0, aboveFeet, 0.0);
		if (GrabRule.mustSnap(position.distanceTo(new Vec3(point.x(), point.y(), point.z())))) {
			entity.teleportTo(eyes.x, eyes.y - aboveFeet, eyes.z);
		}
		entity.setDeltaMovement(GrabRule.speed(point.x(), entity.getX()), GrabRule.speed(point.y(), entity.getBoundingBox().getCenter().y),
				GrabRule.speed(point.z(), entity.getZ()));
		entity.resetFallDistance();
		entity.setOnGround(false);
		entity.needsSync = true;
		switch (entity) {
			case CubeEntity cube -> cube.turnWithHolder(player.getYRot());
			case TurretEntity turret -> turret.turnWithHolder(player.getYRot());
			case RadioEntity radio -> radio.setYRot(player.getYRot() - 180.0F);
			// Held, it never reaches the age at which a falling block gives up.
			case FallingBlockEntity falling -> falling.time = 2;
			default -> { }
		}
	}

	/** A player who leaves lets go. */
	static void onDisconnect(ServerGamePacketListenerImpl handler, MinecraftServer server) {
		forget(handler.getPlayer().getUUID());
	}

	/** A server that stopped leaves nothing held for the next one of the same game. */
	static void onServerStopped(MinecraftServer server) {
		List.copyOf(HELD.keySet()).forEach(GrabHolding::forget);
	}
}
