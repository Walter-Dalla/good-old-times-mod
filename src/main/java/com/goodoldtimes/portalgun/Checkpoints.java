package com.goodoldtimes.portalgun;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.CheckpointRule;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Options;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Part;
import com.goodoldtimes.portalgun.rule.PlacementRule;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueOutput;

/**
 * The checkpoint each player reached last and what it stored
 * ({@code docs/modpack/portal-gun-dispositivos.md}, section "Ponto de controle"). In memory only: lost
 * when the player leaves or changes dimension, when the block is removed and when the server stops.
 * The original stored the player's raw save data; this stores the parts {@link Part} names.
 */
public final class Checkpoints {
	/**
	 * Which portals and which devices of the dimension a checkpoint stores and restores.
	 *
	 * @param network the portals
	 * @param devices which of the loaded devices; only asked about the kinds a checkpoint stores
	 */
	public record Scope(PortalNetwork network, Predicate<Entity> devices) {
		static Scope whole(ServerLevel level) {
			return new Scope(PortalNetwork.of(level), device -> true);
		}
	}

	/** One device, with its position and UUID in its data. */
	private record Device(EntityType<?> type, CompoundTag data) {
	}

	/** {@link Part#CONDITION}. */
	private record Condition(float health, CompoundTag food, int experienceLevel, float experienceProgress, int totalExperience,
			List<MobEffectInstance> effects) {
	}

	/**
	 * A player's checkpoint.
	 *
	 * @param options   the block's options when it was reached
	 * @param condition null unless the options restore it
	 * @param portals   null unless the options restore them
	 * @param devices   null unless the options restore them
	 */
	private record Stored(ResourceKey<Level> dimension, BlockPos pos, Options options, float yaw, float pitch, List<ItemStack> inventory,
			@Nullable Condition condition, PortalNetwork.@Nullable Snapshot portals, @Nullable List<Device> devices) {
		boolean isAt(Level level, BlockPos block) {
			return dimension.equals(level.dimension()) && pos.equals(block);
		}
	}

	private static final String REACHED = "message.good-old-times.test_checkpoint.reached";

	private static final Map<UUID, Stored> STORED = new ConcurrentHashMap<>();

	private Checkpoints() {
	}

	/** {@code player} is over the enabled checkpoint at {@code pos}: it becomes the player's, unless it counts as the one they have. */
	public static void set(ServerPlayer player, BlockPos pos) {
		set(player, pos, Scope.whole(player.level()));
	}

	/** {@link #set(ServerPlayer, BlockPos)} that stores only what is in {@code scope}. */
	public static void set(ServerPlayer player, BlockPos pos, Scope scope) {
		ServerLevel level = player.level();
		BlockPos current = current(player);
		if (!(level.getBlockEntity(pos) instanceof CheckpointBlockEntity checkpoint)
				|| current != null && CheckpointRule.sameCheckpoint(cell(current), cell(pos), cell -> isCheckpoint(level, cell))) {
			return;
		}
		Options options = checkpoint.options();
		STORED.put(player.getUUID(), new Stored(level.dimension(), pos.immutable(), options, player.getYRot(), player.getXRot(),
				inventory(player), CheckpointRule.restores(options.restore()).contains(Part.CONDITION) ? condition(player) : null,
				options.portals() ? scope.network().snapshot() : null, options.devices() ? devices(level, scope) : null));
		if (options.message()) {
			player.sendSystemMessage(Component.translatable(REACHED));
		}
	}

	/** The block of the checkpoint {@code player} has in the dimension they are in, or null. */
	public static @Nullable BlockPos current(ServerPlayer player) {
		Stored stored = STORED.get(player.getUUID());
		return stored != null && stored.dimension().equals(player.level().dimension()) ? stored.pos() : null;
	}

	/** {@code player} has no checkpoint any more. */
	public static void forget(ServerPlayer player) {
		STORED.remove(player.getUUID());
	}

	/** The checkpoint at {@code pos} was removed: nobody has it any more. */
	static void forgetBlock(Level level, BlockPos pos) {
		STORED.values().removeIf(stored -> stored.isAt(level, pos));
	}

	private static boolean isCheckpoint(ServerLevel level, PlacementRule.Pos cell) {
		return level.getBlockEntity(new BlockPos(cell.x(), cell.y(), cell.z())) instanceof CheckpointBlockEntity;
	}

	private static PlacementRule.Pos cell(BlockPos pos) {
		return new PlacementRule.Pos(pos.getX(), pos.getY(), pos.getZ());
	}

	private static List<ItemStack> inventory(ServerPlayer player) {
		Inventory inventory = player.getInventory();
		List<ItemStack> stacks = new ArrayList<>();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			stacks.add(inventory.getItem(slot).copy());
		}
		return stacks;
	}

	private static Condition condition(ServerPlayer player) {
		TagValueOutput food = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, player.level().registryAccess());
		player.getFoodData().addAdditionalSaveData(food);
		return new Condition(player.getHealth(), food.buildResult(), player.experienceLevel, player.experienceProgress, player.totalExperience,
				player.getActiveEffects().stream().map(MobEffectInstance::new).toList());
	}

	/** The cubes, turrets, radios, gun pedestals and energy pellets loaded in {@code level} and in {@code scope}. */
	private static List<Entity> loadedDevices(ServerLevel level, Scope scope) {
		List<Entity> found = new ArrayList<>();
		for (Entity entity : level.getAllEntities()) {
			boolean device = entity instanceof CubeEntity || entity instanceof TurretEntity || entity instanceof RadioEntity
					|| entity instanceof GunPedestalEntity || entity instanceof PelletEntity;
			if (device && !entity.isRemoved() && scope.devices().test(entity)) {
				found.add(entity);
			}
		}
		return found;
	}

	private static List<Device> devices(ServerLevel level, Scope scope) {
		return loadedDevices(level, scope).stream().map(entity -> new Device(entity.getType(), save(level, entity))).toList();
	}

	private static CompoundTag save(ServerLevel level, Entity entity) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		entity.saveWithoutId(output);
		return output.buildResult();
	}
}
