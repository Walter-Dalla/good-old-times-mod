package com.goodoldtimes.ee2.armor;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.area.Shape;
import com.goodoldtimes.ee2.element.HotbarGift;
import com.goodoldtimes.ee2.power.PowerState;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What the four upgraded pieces do every tick just by being worn
 * ({@code docs/modpack/equivalent-exchange-2-armaduras.md}, Poderes contínuos). A player's movement is decided on its own
 * client, so {@link #move} runs there, and the server tells it with {@link MovesPayload} which powers are on.
 */
public final class RedPlusPassives {
	/** The bit of the movement powers of the boots in the flags of {@link MovesPayload}. */
	public static final int BOOTS = 1;
	/** The bit of the dive of the greaves, set while the server knows sneak is held. */
	public static final int GREAVES = 2;

	private static final double SLOW_RANGE = 5.0;
	private static final double SLOWED = 0.1F;
	private static final int LEAST_AIR = 20;
	private static final float AIR_PUSH = 0.04F;
	private static final double MOST_RISE = 1.0;
	private static final double FALL_DRAG = 0.88;
	private static final double CLIMB = 0.1;

	/** The powers that move the player and are on, a bit each; id {@code good-old-times:ee2_armor_moves}, server to client, sent when it changes. */
	public record MovesPayload(byte flags) implements CustomPacketPayload {
		public static final Type<MovesPayload> TYPE = new Type<>(GoodOldTimes.id("ee2_armor_moves"));
		public static final StreamCodec<ByteBuf, MovesPayload> CODEC = ByteBufCodecs.BYTE.map(MovesPayload::new, MovesPayload::flags);

		@Override
		public Type<MovesPayload> type() {
			return TYPE;
		}
	}

	/** What each player's client was last told; absent = nothing is on. */
	private static final Map<UUID, Byte> TOLD = new ConcurrentHashMap<>();

	private RedPlusPassives() {
	}

	/** Called once, while the mod registers. */
	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(MovesPayload.TYPE, MovesPayload.CODEC);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> TOLD.remove(handler.getPlayer().getUUID()));
		ServerTickEvents.END_SERVER_TICK.register(server -> List.copyOf(server.getPlayerList().getPlayers()).forEach(RedPlusPassives::tick));
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(entity instanceof ServerPlayer player) || !refuses(player, source));
	}

	private static boolean refuses(ServerPlayer player, DamageSource source) {
		// As with the items that protect from the hotbar: the ball of a ghast and an ender pearl hurt all the same.
		return source.is(DamageTypeTags.IS_FIRE) && !(source.getDirectEntity() instanceof LargeFireball)
				&& MatterArmorItem.hasPowers(player, EquipmentSlot.CHEST)
				|| source.is(DamageTypeTags.IS_FALL) && !source.is(DamageTypes.ENDER_PEARL) && MatterArmorItem.hasPowers(player, EquipmentSlot.FEET);
	}

	/** The server's part of one tick of {@code player}. */
	public static void tick(ServerPlayer player) {
		int moves = 0;
		if (Ee2Power.canAct(player)) {
			if (MatterArmorItem.hasPowers(player, EquipmentSlot.FEET)) {
				if (PowerState.of(player.getUUID()).isOn(PowerState.Mode.ARMOR_MOVEMENT)) {
					moves |= BOOTS;
				}
				// A mace needs the height of the fall for its smash.
				if (!(player.getMainHandItem().getItem() instanceof MaceItem)) {
					player.resetFallDistance();
				}
			}
			if (MatterArmorItem.hasPowers(player, EquipmentSlot.LEGS)) {
				slowMobs(player);
			}
			if (MatterArmorItem.hasPowers(player, EquipmentSlot.CHEST)) {
				HotbarGift.coolDown(player);
			}
			if (MatterArmorItem.hasPowers(player, EquipmentSlot.HEAD) && player.getAirSupply() < LEAST_AIR) {
				player.setAirSupply(LEAST_AIR);
			}
			if (RedPlusKeys.shockwave(player)) {
				moves |= GREAVES;
			}
		}
		tell(player, (byte) moves);
	}

	private static void slowMobs(ServerPlayer player) {
		for (Mob mob : player.level().getEntitiesOfClass(Mob.class, around(player, SLOW_RANGE))) {
			Vec3 speed = mob.getDeltaMovement();
			// Only one that goes east or south is slowed, as in the original.
			if (speed.x > 0.0 || speed.z > 0.0) {
				mob.setDeltaMovement(speed.multiply(SLOWED, 1.0, SLOWED));
				mob.needsSync = true;
			}
		}
	}

	/** The box that reaches {@code range} blocks from where 1.2.5 had the player, at the eyes. */
	static AABB around(Player player, double range) {
		return AABB.ofSize(player.position().add(0.0, Shape.EYES, 0.0), 2 * range, 2 * range, 2 * range);
	}

	private static void tell(ServerPlayer player, byte moves) {
		if (TOLD.getOrDefault(player.getUUID(), (byte) 0) != moves && ServerPlayNetworking.canSend(player, MovesPayload.TYPE)) {
			TOLD.put(player.getUUID(), moves);
			ServerPlayNetworking.send(player, new MovesPayload(moves));
		}
	}

	/**
	 * The client's part, after the player's own tick: the movement powers of the boots.
	 *
	 * @param moves the flags the server sent last
	 * @param jumping whether the jump key is held
	 */
	public static void move(Player player, int moves, boolean jumping) {
		if ((moves & BOOTS) == 0 || !Ee2Power.canAct(player) || !MatterArmorItem.hasPowers(player, EquipmentSlot.FEET)) {
			return;
		}
		boolean walking = !player.getAbilities().flying && !player.isInWater() && !player.isInLava();
		// In 1.2.5 a sprint did nothing in a liquid nor in flight, and sneaking or using an item ended it.
		if (walking && !player.isSprinting() && !player.isShiftKeyDown() && !player.isUsingItem()) {
			player.setSprinting(true);
		}
		if (walking && !player.onGround() && !player.isPassenger() && !player.isFallFlying()) {
			// The game's own push in the air is the original's 0.02, or 0.026 in a sprint: this is what the boots add to it.
			player.moveRelative(AIR_PUSH, new Vec3(player.xxa, 0.0, player.zza));
		}
		Vec3 speed = player.getDeltaMovement();
		double y = Math.min(speed.y, MOST_RISE);
		if (y < 0.0 && !player.isShiftKeyDown()) {
			y *= FALL_DRAG;
		}
		player.setDeltaMovement(speed.x, jumping ? y + CLIMB : y, speed.z);
	}
}
