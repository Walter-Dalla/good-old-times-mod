package com.goodoldtimes.ic2;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.device.TeleporterRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * The teleporter ({@code docs/modpack/industrialcraft-2-aparelhos.md} § Teletransportador): its
 * target and its server tick. While powered by redstone and aiming at a teleporter, it is active
 * and sends the nearest living entity on top of it to the target, paid with the energy of the
 * storage blocks beside it. Saves {@code target_set}, {@code target_x}, {@code target_y} and
 * {@code target_z}.
 */
public class TeleporterBlockEntity extends BlockEntity implements MachineBlock.Ticking {
	private static final String TARGET_SET_TAG = "target_set";
	private static final String TARGET_X_TAG = "target_x";
	private static final String TARGET_Y_TAG = "target_y";
	private static final String TARGET_Z_TAG = "target_z";
	/** The order the storage blocks beside give their share in. */
	private static final Direction[] SOURCE_ORDER = {
			Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH};
	private static final EquipmentSlot[] ARMOUR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	/** Blue dust. */
	private static final DustParticleOptions BLUE = new DustParticleOptions(0x0000FF, 1.0F);
	/** Dust above an active teleporter each tick, per block of height. */
	private static final int IDLE_DUST = 2;
	/** Dust at each end of a jump, per block of height. */
	private static final int JUMP_DUST = 20;
	private static final double DUST_SPREAD = 0.3;

	private @Nullable BlockPos target;

	public TeleporterBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Devices.TELEPORTER_ENTITY, pos, state);
	}

	/** The teleporter this one sends to; {@code null} when it has none. */
	public @Nullable BlockPos target() {
		return target;
	}

	/** Aims this teleporter at {@code target}; {@code null} forgets the target. */
	public void setTarget(@Nullable BlockPos target) {
		this.target = target == null ? null : target.immutable();
		setChanged();
	}

	/** Whether {@code pos} holds a teleporter, loading its chunk to look as 1.95b did. */
	public static boolean isTeleporter(ServerLevel level, BlockPos pos) {
		return level.getBlockState(pos).is(Ic2Devices.TELEPORTER);
	}

	@Override
	public void serverTick(ServerLevel level) {
		if (target == null || !level.hasNeighborSignal(worldPosition)) {
			MachineBlock.setActive(level, worldPosition, false);
			return;
		}
		if (!isTeleporter(level, target)) {
			setTarget(null);
			MachineBlock.setActive(level, worldPosition, false);
			return;
		}
		MachineBlock.setActive(level, worldPosition, true);
		dust(level, worldPosition, IDLE_DUST);
		LivingEntity user = nearest(level);
		if (user != null) {
			teleport(level, user, target);
		}
	}

	/** The living entity nearest to the corner above the block, in the area from one block around to three up. */
	private @Nullable LivingEntity nearest(ServerLevel level) {
		int x = worldPosition.getX();
		int y = worldPosition.getY();
		int z = worldPosition.getZ();
		AABB area = new AABB(x - 1, y, z - 1, x + 2, y + 3, z + 2);
		List<LivingEntity> found = level.getEntitiesOfClass(LivingEntity.class, area,
				entity -> entity.isAlive() && !entity.isSpectator());
		LivingEntity nearest = null;
		double best = Double.MAX_VALUE;
		for (LivingEntity entity : found) {
			double distance = entity.distanceToSqr(x, y + 1, z);
			if (distance < best) {
				best = distance;
				nearest = entity;
			}
		}
		return nearest;
	}

	private void teleport(ServerLevel level, LivingEntity user, BlockPos to) {
		double distance = Math.sqrt(worldPosition.distSqr(to));
		TeleporterRule.Kind kind = kind(user);
		int cost = TeleporterRule.cost(weight(user, kind), distance);
		EuStorageBlockEntity[] sources = new EuStorageBlockEntity[SOURCE_ORDER.length];
		int[] stored = new int[SOURCE_ORDER.length];
		long available = 0;
		for (int i = 0; i < SOURCE_ORDER.length; i++) {
			if (level.getBlockEntity(worldPosition.relative(SOURCE_ORDER[i])) instanceof EuStorageBlockEntity storage) {
				sources[i] = storage;
				stored[i] = storage.buffer().energy();
				available += stored[i];
			}
		}
		if (cost > available) {
			return;
		}
		int[] taken = TeleporterRule.drain(cost, stored);
		for (int i = 0; i < taken.length; i++) {
			if (taken[i] > 0) {
				sources[i].buffer().setEnergy(stored[i] - taken[i]);
				sources[i].setChanged();
			}
		}
		user.teleportTo(level, to.getX() + 0.5, to.getY() + TeleporterRule.arrival(kind), to.getZ() + 0.5, Set.of(),
				user.getYRot(), user.getXRot(), false);
		Ic2Sounds.play(level, worldPosition, Ic2Sounds.TELE_USE);
		Ic2Sounds.play(level, to, Ic2Sounds.TELE_USE);
		dust(level, worldPosition, JUMP_DUST);
		dust(level, to, JUMP_DUST);
		if (user instanceof ServerPlayer player && TeleporterRule.awardsFarAway(kind, distance)) {
			Ic2Advancements.award(player, "teleport_far_away");
		}
	}

	private static TeleporterRule.Kind kind(LivingEntity entity) {
		if (entity instanceof Animal) {
			return TeleporterRule.Kind.ANIMAL;
		}
		return entity instanceof Player ? TeleporterRule.Kind.PLAYER : TeleporterRule.Kind.OTHER;
	}

	/** A player's weight counts every stack of the main inventory and the off hand, and every armour piece worn. */
	private static int weight(LivingEntity entity, TeleporterRule.Kind kind) {
		if (!(entity instanceof Player player)) {
			return TeleporterRule.weight(kind, new int[0], new int[0], 0);
		}
		List<ItemStack> stacks = new ArrayList<>(player.getInventory().getNonEquipmentItems());
		stacks.add(player.getOffhandItem());
		stacks.removeIf(ItemStack::isEmpty);
		int[] counts = new int[stacks.size()];
		int[] max = new int[stacks.size()];
		for (int i = 0; i < counts.length; i++) {
			counts[i] = stacks.get(i).getCount();
			max[i] = stacks.get(i).getMaxStackSize();
		}
		int armour = 0;
		for (EquipmentSlot slot : ARMOUR) {
			if (!player.getItemBySlot(slot).isEmpty()) {
				armour++;
			}
		}
		return TeleporterRule.weight(kind, counts, max, armour);
	}

	/** {@code count} blue dust in each of the two blocks above {@code pos}. */
	private static void dust(ServerLevel level, BlockPos pos, int count) {
		for (int up = 1; up <= 2; up++) {
			level.sendParticles(BLUE, pos.getX() + 0.5, pos.getY() + up + 0.5, pos.getZ() + 0.5, count,
					DUST_SPREAD, DUST_SPREAD, DUST_SPREAD, 0.0);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		target = input.getBooleanOr(TARGET_SET_TAG, false)
				? new BlockPos(input.getIntOr(TARGET_X_TAG, 0), input.getIntOr(TARGET_Y_TAG, 0), input.getIntOr(TARGET_Z_TAG, 0))
				: null;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean(TARGET_SET_TAG, target != null);
		if (target != null) {
			output.putInt(TARGET_X_TAG, target.getX());
			output.putInt(TARGET_Y_TAG, target.getY());
			output.putInt(TARGET_Z_TAG, target.getZ());
		}
	}
}
