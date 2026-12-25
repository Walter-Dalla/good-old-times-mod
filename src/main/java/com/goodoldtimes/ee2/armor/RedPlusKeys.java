package com.goodoldtimes.ee2.armor;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.area.Shape;
import com.goodoldtimes.ee2.nova.BlastBinding;
import com.goodoldtimes.ee2.nova.BlastRule;
import com.goodoldtimes.ee2.power.ArmorKeys;
import com.goodoldtimes.ee2.power.PowerState;
import com.goodoldtimes.ee2.power.PowerState.Mode;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What the upgraded pieces do with the keys ({@code docs/modpack/equivalent-exchange-2-armaduras.md}, Teclas): two modes to
 * switch, the combustion of the chestplate, the lightning of the helmet and the dive of the greaves. All of it is free.
 */
public final class RedPlusKeys implements ArmorKeys {
	private static final int TOGGLE_WAIT = 20;
	private static final double LOOK_RANGE = 150.0;
	/** The original's walk along the look gives up after this many blocks, before the whole range when the look is slanted. */
	private static final int LOOK_BLOCKS = 202;

	private static final double DIVE = 0.97;
	private static final double MOB_RANGE = 7.0;
	private static final double SHOT_RANGE = 5.0;
	private static final double PUSH = 0.2;
	private static final double LIFT = 0.06F;
	/** The most the shockwave gives on an axis: the original's push has no end beside the player, and stops the game. */
	private static final double MOST_PUSH = 10.0;

	/** The combustion of the chestplate, around the eyes. */
	@Override
	public void extra(ServerPlayer player) {
		if (attacks(player, EquipmentSlot.CHEST)) {
			BlastBinding.explode(player.level(), BlastRule.COMBUSTION, BlastRule.ARMOR_SIZE, eyes(player), player);
		}
	}

	/** Switches the powers that attack, of any piece but the boots. */
	@Override
	public void charge(ServerPlayer player) {
		if (MatterArmorItem.hasPowers(player, EquipmentSlot.CHEST) || MatterArmorItem.hasPowers(player, EquipmentSlot.LEGS)
				|| MatterArmorItem.hasPowers(player, EquipmentSlot.HEAD)) {
			next(player, Mode.ARMOR_OFFENSIVE);
		}
	}

	/** Switches the powers of movement of the boots. */
	@Override
	public void toggle(ServerPlayer player) {
		if (MatterArmorItem.hasPowers(player, EquipmentSlot.FEET)) {
			next(player, Mode.ARMOR_MOVEMENT);
		}
	}

	private static void next(ServerPlayer player, Mode mode) {
		PowerState state = PowerState.of(player.getUUID());
		if (state.toggleCooldown() <= 0) {
			player.sendSystemMessage(Component.translatable(state.next(mode)));
			state.setToggleCooldown(TOGGLE_WAIT);
		}
	}

	/** The lightning of the helmet, in any weather and under any roof, on the block the player looks at. */
	@Override
	public void release(ServerPlayer player) {
		if (!attacks(player, EquipmentSlot.HEAD)) {
			return;
		}
		BlockPos pos = lookedAt(player);
		LightningBolt bolt = pos == null ? null : EntityTypes.LIGHTNING_BOLT.create(player.level(), EntitySpawnReason.TRIGGERED);
		if (bolt != null) {
			bolt.snapTo(pos.getX(), pos.getY(), pos.getZ());
			player.level().addFreshEntity(bolt);
		}
	}

	/** Whether the piece in {@code slot} has powers and the ones that attack are on. The mode is only looked at with the piece worn. */
	private static boolean attacks(ServerPlayer player, EquipmentSlot slot) {
		return MatterArmorItem.hasPowers(player, slot) && PowerState.of(player.getUUID()).isOn(Mode.ARMOR_OFFENSIVE);
	}

	private static Vec3 eyes(Player player) {
		return player.position().add(0.0, Shape.EYES, 0.0);
	}

	/** The first block on the look, a source of a liquid too; null when there is none in reach, or a chunk that is not loaded comes first. */
	private static @Nullable BlockPos lookedAt(ServerPlayer player) {
		Level level = player.level();
		Vec3 from = eyes(player);
		Vec3 to = from.add(player.getLookAngle().scale(LOOK_RANGE));
		ClipContext look = new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, player);
		int[] walked = {0};
		BlockPos end = BlockGetter.traverseBlocks(from, to, look, (context, pos) -> {
			if (++walked[0] > LOOK_BLOCKS || !level.hasChunkAt(pos)) {
				return BlockPos.ZERO;
			}
			BlockState state = level.getBlockState(pos);
			boolean hit = context.getBlockShape(state, level, pos).clip(from, to, pos) != null
					|| context.getFluidShape(state.getFluidState(), level, pos).clip(from, to, pos) != null;
			return hit ? pos.immutable() : null;
		}, context -> BlockPos.ZERO);
		return end == BlockPos.ZERO ? null : end;
	}

	/** The server's part of one tick of the greaves: with sneak held, the shockwave. Returns whether the player dives. */
	static boolean shockwave(ServerPlayer player) {
		if (!Ee2Power.isHeld(player, Ee2Power.KEY_SNEAK) || !attacks(player, EquipmentSlot.LEGS)) {
			return false;
		}
		Vec3 centre = eyes(player);
		push(player.level().getEntitiesOfClass(Mob.class, RedPlusPassives.around(player, MOB_RANGE)), centre);
		push(player.level().getEntitiesOfClass(AbstractArrow.class, RedPlusPassives.around(player, SHOT_RANGE)), centre);
		push(player.level().getEntitiesOfClass(AbstractHurtingProjectile.class, RedPlusPassives.around(player, SHOT_RANGE)), centre);
		return true;
	}

	private static void push(List<? extends Entity> pushed, Vec3 centre) {
		for (Entity entity : pushed) {
			double x = push(entity.getX() - centre.x);
			double z = push(entity.getZ() - centre.z);
			if (entity instanceof Projectile) {
				// The game leaves out an arrow stuck in a block: given a speed, it would come loose on the client.
				entity.push(x, LIFT, z);
			} else {
				// Not Entity.push, which a creature may refuse.
				entity.addDeltaMovement(x, LIFT, z);
				entity.needsSync = true;
			}
		}
	}

	/** The nearer on an axis, the stronger; nothing on the axis where the two are level. */
	private static double push(double distance) {
		return distance == 0.0 ? 0.0 : Math.clamp(PUSH / distance, -MOST_PUSH, MOST_PUSH);
	}

	/**
	 * The client's part of the dive, after {@link RedPlusPassives#move}.
	 *
	 * @param moves the flags the server sent last
	 * @param sneaking whether the sneak key is held
	 */
	public static void dive(Player player, int moves, boolean sneaking) {
		if (sneaking && (moves & RedPlusPassives.GREAVES) != 0 && Ee2Power.canAct(player) && MatterArmorItem.hasPowers(player, EquipmentSlot.LEGS)) {
			Vec3 speed = player.getDeltaMovement();
			player.setDeltaMovement(speed.x, speed.y - DIVE, speed.z);
		}
	}
}
