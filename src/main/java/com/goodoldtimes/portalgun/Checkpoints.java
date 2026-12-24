package com.goodoldtimes.portalgun;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.CheckpointRule;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Options;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Part;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Restore;
import com.goodoldtimes.portalgun.rule.PlacementRule;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The checkpoint each player reached last and what it stored
 * ({@code docs/modpack/portal-gun-dispositivos.md}, section "Ponto de controle"). In memory only: lost
 * when the player leaves or changes dimension, when the block is removed and when the server stops.
 * The drops of a death whose inventory should come back are held meanwhile, and return to the world
 * where they lay when it does not.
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
		/** All of {@code level}: what the game uses. */
		public static Scope whole(ServerLevel level) {
			return new Scope(PortalNetwork.of(level), device -> true);
		}
	}

	/**
	 * One device, with its position and UUID in its data.
	 *
	 * @param pos the block it was in
	 */
	private record Device(EntityType<?> type, UUID id, BlockPos pos, CompoundTag data) {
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

	/** How far over the bottom of the checkpoint's block the player comes back. */
	private static final double RETURN_HEIGHT = 1.01;
	/** A death drop lies within the body's box grown by this much to each side, and up and down. */
	private static final double DROP_REACH = 3.0;
	private static final double DROP_REACH_VERTICAL = 2.0;
	/** A death drop is younger than this, in ticks. */
	private static final int DROP_MAX_AGE = 10;
	/** A death drop still cannot be picked up for more than this many ticks. */
	private static final int DROP_MIN_PICKUP_DELAY = 20;

	private static final String REACHED = "message.good-old-times.test_checkpoint.reached";

	private static final Map<UUID, Stored> STORED = new ConcurrentHashMap<>();

	/** A death drop taken out of the world, and where it lay. */
	private record Held(ResourceKey<Level> dimension, Vec3 position, ItemStack stack) {
	}

	/** The death drops of each player who died with a checkpoint that restores the inventory, until the respawn. */
	private static final Map<UUID, List<Held>> HELD = new ConcurrentHashMap<>();

	/** A player whose death is going on, and the items that came into the world since it began. */
	private record Dying(UUID player, List<ItemEntity> items) {
	}

	/** The deaths going on, the latest first; a death within another's belongs to the inner one. Server thread only. */
	private static final Deque<Dying> DYING = new ArrayDeque<>();

	private Checkpoints() {
	}

	/** Called once from {@link PortalGunFixtures#register()}. */
	static void register() {
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			if (entity instanceof ServerPlayer player) {
				DYING.push(new Dying(player.getUUID(), new ArrayList<>()));
			}
			return true;
		});
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof ItemEntity item && !DYING.isEmpty()) {
				DYING.peek().items().add(item);
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player) {
				onDeath(player, dropsOf(player));
			}
		});
		// A death that something stopped (a totem, another mod) left its entry behind.
		ServerTickEvents.END_SERVER_TICK.register(server -> DYING.clear());
		ServerPlayerEvents.AFTER_RESPAWN.register((before, player, alive) -> onRespawn(player, alive));
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register(Checkpoints::onLevelChange);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> onDisconnect(server, handler.getPlayer().getUUID()));
		// Before the levels are saved, so the items are in the save.
		ServerLifecycleEvents.SERVER_STOPPING.register(Checkpoints::giveBackAll);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			STORED.clear();
			HELD.clear();
			DYING.clear();
		});
	}

	/** {@code player} came back to the world; {@code alive} when back from the End, which is a change of dimension. */
	public static void onRespawn(ServerPlayer player, boolean alive) {
		if (alive) {
			forget(player);
		} else {
			restore(player);
		}
	}

	/** {@code player} went to another dimension, which forgets the checkpoint. */
	public static void onLevelChange(ServerPlayer player, ServerLevel origin, ServerLevel destination) {
		forget(player);
	}

	/**
	 * {@code player} left: the checkpoint is gone at once, and the drops held for them return to the world
	 * on the server thread, as this may be called on the network thread. Until then they stay held, so a
	 * server that stops first gives them back itself.
	 */
	public static void onDisconnect(MinecraftServer server, UUID player) {
		STORED.remove(player);
		server.execute(() -> {
			// A server that is stopping runs the task on the thread that asked for it. And a player already
			// back with a new checkpoint has had these drops since the respawn: what is held now is of a new death.
			if (server.isSameThread() && !STORED.containsKey(player)) {
				giveBack(server, player);
			}
		});
	}

	/** The items that came into the world while {@code player} was dying, and the end of that death. */
	private static List<ItemEntity> dropsOf(ServerPlayer player) {
		for (Dying dying : DYING) {
			if (dying.player().equals(player.getUUID())) {
				DYING.remove(dying);
				return dying.items();
			}
		}
		// A death that did not come through damage: nothing is known to be its drops.
		return List.of();
	}

	/**
	 * {@code player} just died, and {@code drops} came into the world during that death. When their
	 * checkpoint still stands and gives more than the place back, those that also look like death drops
	 * go: the inventory comes back with the player. They are held until then ({@link #giveBack}). Another
	 * player's drops, and an item another player threw, stay.
	 */
	private static void onDeath(ServerPlayer player, List<ItemEntity> drops) {
		Stored stored = standing(player);
		if (stored == null || stored.options().restore() == Restore.NONE) {
			return;
		}
		AABB around = player.getBoundingBox().inflate(DROP_REACH, DROP_REACH_VERTICAL, DROP_REACH);
		List<Held> held = new ArrayList<>();
		for (ItemEntity item : drops) {
			if (!item.isRemoved() && around.contains(item.position()) && isDeathDrop(item, player)) {
				held.add(new Held(item.level().dimension(), item.position(), item.getItem().copy()));
				item.discard();
			}
		}
		if (!held.isEmpty()) {
			HELD.computeIfAbsent(player.getUUID(), id -> new ArrayList<>()).addAll(held);
		}
	}

	/** The inventory of {@code player} will not come back: the drops held for them return to where they lay. Server thread only. */
	public static void giveBack(MinecraftServer server, UUID player) {
		List<Held> held = HELD.remove(player);
		if (held == null) {
			return;
		}
		for (Held drop : held) {
			ServerLevel level = server.getLevel(drop.dimension());
			if (level == null) {
				continue;
			}
			Vec3 at = drop.position();
			// The chunk may have been unloaded since the death.
			level.getChunkAt(BlockPos.containing(at));
			ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, drop.stack(), 0.0, 0.0, 0.0);
			item.setDefaultPickUpDelay();
			level.addFreshEntity(item);
		}
	}

	/** {@link #giveBack} for every player: the server stops, and what is held is only in memory. */
	public static void giveBackAll(MinecraftServer server) {
		for (UUID player : List.copyOf(HELD.keySet())) {
			giveBack(server, player);
		}
	}

	private static boolean isDeathDrop(ItemEntity item, ServerPlayer player) {
		return item.getAge() < DROP_MAX_AGE && pickupDelay(item) > DROP_MIN_PICKUP_DELAY
				&& (item.getOwner() == null || item.getOwner() == player);
	}

	/** The ticks until {@code item} can be picked up, read from its saved data: the game has no getter for them. */
	private static int pickupDelay(ItemEntity item) {
		return save((ServerLevel) item.level(), item).getShortOr("PickupDelay", (short) 0);
	}

	/**
	 * {@code player} respawned: they go back to their checkpoint with what it restores, when its block
	 * still stands; when it does not, the drops held for them return to the world.
	 */
	public static void restore(ServerPlayer player) {
		restore(player, Scope.whole(player.level()));
	}

	/** {@link #restore(ServerPlayer)} that touches only what is in {@code scope}. */
	public static void restore(ServerPlayer player, Scope scope) {
		Stored stored = standing(player);
		if (stored == null) {
			giveBack(player.level().getServer(), player.getUUID());
			return;
		}
		ServerLevel level = player.level();
		Set<Part> parts = CheckpointRule.restores(stored.options().restore());
		Vec3 place = Vec3.atBottomCenterOf(stored.pos()).add(0.0, RETURN_HEIGHT, 0.0);
		player.teleportTo(level, place.x, place.y, place.z, Set.of(), stored.yaw(), stored.pitch(), true);
		player.setDeltaMovement(Vec3.ZERO);
		player.resetFallDistance();
		if (parts.contains(Part.INVENTORY)) {
			Inventory inventory = player.getInventory();
			for (int slot = 0; slot < stored.inventory().size(); slot++) {
				inventory.setItem(slot, stored.inventory().get(slot).copy());
			}
			HELD.remove(player.getUUID());
		}
		if (parts.contains(Part.CONDITION) && stored.condition() != null) {
			restoreCondition(player, stored.condition());
		}
		if (stored.portals() != null) {
			scope.network().restore(level, stored.portals());
		}
		if (stored.devices() != null) {
			restoreDevices(level, stored.devices(), scope);
		}
	}

	private static void restoreCondition(ServerPlayer player, Condition condition) {
		player.removeAllEffects();
		condition.effects().forEach(effect -> player.addEffect(new MobEffectInstance(effect)));
		// After the effects: one of them may raise the most health there can be.
		player.setHealth(condition.health());
		player.getFoodData().readAdditionalSaveData(input(player.level(), condition.food()));
		player.totalExperience = condition.totalExperience();
		player.experienceProgress = condition.experienceProgress();
		player.setExperienceLevels(condition.experienceLevel());
	}

	/**
	 * Every loaded device goes, with no drop and no sound, and the stored ones come back, in one tick:
	 * with its old UUID a cube is known again by its vent. A pellet that goes tells its launcher nothing.
	 * A stored device whose chunk is not loaded is left as it is, and so is the device with its UUID:
	 * the one in that chunk cannot be found to remove, and a second with the same UUID would come when
	 * it loads. No gametest covers it: the test area cannot unload its own chunks.
	 */
	private static void restoreDevices(ServerLevel level, List<Device> devices, Scope scope) {
		Set<UUID> leftAlone = new HashSet<>();
		for (Device device : devices) {
			if (!level.hasChunkAt(device.pos())) {
				leftAlone.add(device.id());
			}
		}
		loadedDevices(level, scope).stream().filter(entity -> !leftAlone.contains(entity.getUUID())).forEach(Entity::discard);
		for (Device device : devices) {
			if (leftAlone.contains(device.id())) {
				continue;
			}
			Entity entity = device.type().create(level, EntitySpawnReason.LOAD);
			if (entity != null) {
				entity.load(input(level, device.data()));
				level.addFreshEntity(entity);
			}
		}
	}

	/** What {@code player} has stored, when its block still stands in the dimension they are in, or null. */
	private static @Nullable Stored standing(ServerPlayer player) {
		BlockPos pos = current(player);
		return pos != null && player.level().getBlockEntity(pos) instanceof CheckpointBlockEntity ? STORED.get(player.getUUID()) : null;
	}

	private static ValueInput input(ServerLevel level, CompoundTag tag) {
		return TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag);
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

	/** {@code player} has no checkpoint any more; the drops held for them return to the world. */
	public static void forget(ServerPlayer player) {
		STORED.remove(player.getUUID());
		giveBack(player.level().getServer(), player.getUUID());
	}

	/** The checkpoint at {@code pos} was removed: nobody has it any more, and the drops held for those who had it return to the world. */
	static void forgetBlock(ServerLevel level, BlockPos pos) {
		for (Map.Entry<UUID, Stored> entry : STORED.entrySet()) {
			if (entry.getValue().isAt(level, pos)) {
				STORED.remove(entry.getKey());
				giveBack(level.getServer(), entry.getKey());
			}
		}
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
		return loadedDevices(level, scope).stream().map(entity -> new Device(entity.getType(), entity.getUUID(), entity.blockPosition(), save(level, entity))).toList();
	}

	private static CompoundTag save(ServerLevel level, Entity entity) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		entity.saveWithoutId(output);
		return output.buildResult();
	}
}
