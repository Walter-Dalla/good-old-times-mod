package com.goodoldtimes.wirelessredstone;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.LoadedLevel;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.FrequencyRule;
import com.goodoldtimes.wirelessredstone.ether.TrackerRule;
import com.goodoldtimes.wirelessredstone.ether.TrackerRule.Harm;
import com.goodoldtimes.wirelessredstone.ether.TrackerRule.Hold;
import com.goodoldtimes.wirelessredstone.ether.TrackerRule.State;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The tracker in the world ({@code docs/modpack/wireless-redstone.md}, section "Rastreador e REP no mundo"):
 * it flies, holds on to what it touches and transmits its frequency wherever it goes. When it does
 * each thing is in {@link TrackerRule}; this class is the movement, the contact and the ether.
 *
 * <p>Saved: {@code frequency}, {@code item}, {@code clock} and, while it has a target, {@code target} (its
 * UUID), {@code target_is_player}, {@code offset} (from the middle of the target, in blocks) and {@code offset_yaw} (the turn of the
 * target's body the offset was taken at). With no {@code target} it is loose: there is no other mark of it.
 */
public class TrackerEntity extends Entity implements TriangulatorItem.Attached {
	private static final EntityDataAccessor<Integer> FREQUENCY = SynchedEntityData.defineId(TrackerEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> ITEM = SynchedEntityData.defineId(TrackerEntity.class, EntityDataSerializers.BOOLEAN);
	/** The network id of the target while it is there, or {@link #NOBODY}. */
	private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(TrackerEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Vector3fc> OFFSET = SynchedEntityData.defineId(TrackerEntity.class, EntityDataSerializers.VECTOR3);
	private static final EntityDataAccessor<Float> OFFSET_YAW = SynchedEntityData.defineId(TrackerEntity.class, EntityDataSerializers.FLOAT);

	/** Side of its box, in blocks. */
	static final float SIZE = 0.25F;
	/** How far above the eyes it leaves the thrower, as in the original's single player. */
	static final double ABOVE_EYES = 0.12;

	/** Not the network id of any entity. */
	private static final int NOBODY = -1;
	/** How much wider and taller than itself a target is to the touch. */
	private static final double EXTRA_WIDTH = 0.4;
	private static final double EXTRA_HEIGHT = 0.2;
	/** The step of both searches along a line. */
	private static final double STEP = 0.05;
	/** How far around it looks for something to hold on to. */
	private static final double SEARCH = 10.0;

	private static final String FREQUENCY_TAG = "frequency";
	private static final String TARGET_TAG = "target";
	private static final String ITEM_TAG = "item";
	private static final String CLOCK_TAG = "clock";
	private static final String OFFSET_TAG = "offset";
	private static final String OFFSET_YAW_TAG = "offset_yaw";

	private static final String TARGET_IS_PLAYER_TAG = "target_is_player";

	/** Ticks in a row a target that is no player may be missing where everything around is loaded, before the tracker lets go. */
	private static final int LOST_TICKS = 5;

	/** Every loaded tracker that has a target, on all servers of this process; not {@code equals}, which goes by network id. */
	private static final Set<TrackerEntity> HOLDING = Collections.newSetFromMap(new IdentityHashMap<>());

	private State state = State.THROWN;
	/** The target as last seen, also after it left; null before it is found. */
	private @Nullable Entity holder;
	private boolean isTargetPlayer;
	/** Ticks in a row the target was missing where it should be; counted again after a load. */
	private int missedTicks;
	private boolean isTransmitting;
	/** The two ends of its last move; null before the first one. */
	private @Nullable Vec3 lastFrom;
	private @Nullable Vec3 lastTo;

	public TrackerEntity(EntityType<? extends TrackerEntity> type, Level level) {
		super(type, level);
	}

	/** A tracker as it leaves the hand, added to the level. */
	static TrackerEntity throwFrom(ServerLevel level, LivingEntity thrower, int frequency) {
		Vec3 from = new Vec3(thrower.getX(), thrower.getEyeY() + ABOVE_EYES, thrower.getZ());
		return launch(level, from, thrower.getLookAngle().scale(TrackerRule.THROW_SPEED), frequency);
	}

	/** A tracker just thrown from {@code from} at {@code speed} blocks a tick, added to the level. */
	public static TrackerEntity launch(ServerLevel level, Vec3 from, Vec3 speed, int frequency) {
		TrackerEntity tracker = new TrackerEntity(WirelessEntities.TRACKER, level);
		tracker.snapTo(from.x, from.y, from.z, 0.0F, 0.0F);
		tracker.setDeltaMovement(speed);
		tracker.entityData.set(FREQUENCY, frequency);
		level.addFreshEntity(tracker);
		return tracker;
	}

	/** The frequency it transmits. On both sides. */
	public int frequency() {
		return entityData.get(FREQUENCY);
	}

	/** Whether it can be picked up now. On both sides. */
	public boolean isItem() {
		return entityData.get(ITEM);
	}

	/** Whom it holds on to, or waits for; null when loose. Server only. */
	@Override
	public @Nullable UUID attachedTo() {
		return state.target();
	}

	/** Where its life is. Server only. */
	public State state() {
		return state;
	}

	/** Puts it at another point of its life. Server only. */
	public void setState(State state) {
		this.state = state;
		entityData.set(ITEM, state.item());
	}

	/** Whom it holds on to, when it is there; for drawing. */
	public @Nullable Entity shownTarget() {
		int id = entityData.get(TARGET);
		return id == NOBODY ? null : level().getEntity(id);
	}

	/** From the middle of its target to the tracker, the target's body turned to {@code bodyYaw}. */
	public Vec3 offset(float bodyYaw) {
		// The yaw grows clockwise and the turn is counterclockwise.
		return new Vec3(entityData.get(OFFSET)).yRot(-(bodyYaw - entityData.get(OFFSET_YAW)) * Mth.DEG_TO_RAD);
	}

	/** The turn of the part of an entity a tracker sticks to: the body, not the head. */
	private static float bodyYaw(Entity entity) {
		return entity instanceof LivingEntity living ? living.yBodyRot : entity.getYRot();
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level) || isRemoved()) {
			return;
		}
		if (state.isOver()) {
			discard();
			return;
		}
		Vec3 start = position();
		boolean isTargetPresent = true;
		if (state.isAttached()) {
			isTargetPresent = follow(level);
		} else {
			fly(level);
		}
		if (isRemoved()) {
			return;
		}
		lastFrom = start;
		lastTo = position();
		setState(state.ticked(isOnFire(), isTargetPresent));
		clearFire();
		transmit(level, state.transmits(isTargetPresent));
	}

	/** Takes to {@code target} the loaded trackers that hold on to it, wherever they are. */
	static void bringTo(Entity target) {
		for (TrackerEntity tracker : List.copyOf(HOLDING)) {
			if (tracker.state.isTarget(target.getUUID()) && tracker.level().getServer() == target.level().getServer()) {
				tracker.goTo(target);
			}
		}
	}

	/**
	 * Before the levels run, so before a chunk that nobody holds any more can unload: every tracker goes to
	 * where its target is. One that was left far behind, by a teleport, would never run its own tick again.
	 */
	static void keepUp(MinecraftServer server) {
		for (TrackerEntity tracker : List.copyOf(HOLDING)) {
			if (tracker.level() instanceof ServerLevel level && level.getServer() == server) {
				Entity target = tracker.findTarget(level);
				if (target != null) {
					tracker.goTo(target);
				}
				if (tracker.level() == level && !tracker.isRemoved()) {
					// Its own tick may not run where it is now, and then nothing else says so.
					tracker.transmit(level, tracker.state.transmits(target != null));
				}
				Player player = server.getPlayerList().getPlayer(tracker.state.target());
				if (player != null && !player.isAlive() && tracker.level() == level) {
					// A dead player leaves the world after a second and holds no chunk while they look at the screen of their death. In
					// 1.2.5 the world around them stayed. Asked for from the death on: once they are gone it may already be unloading.
					level.getChunkSource().addTicketWithRadius(WirelessWorld.WAKE, chunkPosition(tracker), 1);
				}
			}
		}
	}

	static void clear() {
		HOLDING.clear();
	}

	private static ChunkPos chunkPosition(Entity entity) {
		return ChunkPos.containing(entity.blockPosition());
	}

	private void goTo(Entity target) {
		if (target.level() == level()) {
			setPos(place(target));
		} else if (target.level() instanceof ServerLevel there) {
			teleport(new TeleportTransition(there, place(target), Vec3.ZERO, getYRot(), getXRot(), TeleportTransition.DO_NOTHING));
		}
	}

	/** The target, wherever it is; null when it is not in the world. */
	private @Nullable Entity findTarget(ServerLevel level) {
		Entity target = level.getEntityInAnyDimension(state.target());
		// Where the chunk is not loaded yet the game does not find it, and it is there.
		return target == null && holder != null && !holder.isRemoved() ? holder : target;
	}

	/** Whether every entity around was read from the disk, so that a target not found is not there. */
	private boolean isAllLoadedAround(ServerLevel level) {
		ChunkPos centre = chunkPosition(this);
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				if (!level.areEntitiesLoaded(ChunkPos.pack(centre.x() + x, centre.z() + z))) {
					return false;
				}
			}
		}
		return true;
	}

	/** One tick on its target; returns whether the target is there. */
	private boolean follow(ServerLevel level) {
		Entity target = findTarget(level);
		// It changed dimension while this tracker was not loaded.
		if (target != null && target.level() != level) {
			goTo(target);
			return true;
		}
		HOLDING.add(this);
		boolean isPresent = target != null;
		if (isPresent) {
			holder = target;
			isTargetPlayer = target instanceof Player;
			entityData.set(TARGET, target.getId());
			setPos(place(target));
			// It does not move by itself, so the lava it is carried into says nothing.
			if (isInLava()) {
				lavaHurt();
			}
		} else {
			entityData.set(TARGET, NOBODY);
		}
		// A player may be out of the game: they are always waited for. Anything else is waited for only while its chunk may still load.
		missedTicks = !isPresent && !isTargetPlayer && isAllLoadedAround(level) ? missedTicks + 1 : 0;
		boolean isGone = !isPresent && holder != null && holder.getRemovalReason() != null && holder.getRemovalReason().shouldDestroy()
				|| missedTicks >= LOST_TICKS;
		if (!isRemoved() && (isPresent || isGone) && TrackerRule.hold(isGone, isTargetPlayer, isPresent && target.isOnFire(),
				isPresent && isPulled(level)) == Hold.DROP) {
			letGo();
		}
		return isPresent;
	}

	private Vec3 place(Entity target) {
		return target.position().add(0.0, target.getBbHeight() / 2.0 - SIZE, 0.0).add(offset(bodyYaw(target)));
	}

	private void letGo() {
		setState(state.detached());
		HOLDING.remove(this);
		holder = null;
		missedTicks = 0;
		entityData.set(TARGET, NOBODY);
		setDeltaMovement(random.nextFloat() - 0.5, random.nextFloat() - 0.5, random.nextFloat() - 0.5);
	}

	/** Whether a sticky piston that is retracting takes it off. */
	private boolean isPulled(ServerLevel level) {
		BlockPos cell = BlockPos.containing(getBoundingBox().getCenter());
		for (Direction side : Direction.values()) {
			BlockPos pos = cell.relative(side, TrackerRule.PISTON_DISTANCE);
			if (LoadedLevel.isThere(level, pos) && level.getBlockEntity(pos) instanceof PistonMovingBlockEntity piston && !piston.isExtending()
					&& piston.getMovedState().is(Blocks.STICKY_PISTON)) {
				Direction facing = piston.getDirection();
				if (TrackerRule.isPulledBy(pos.getX() - cell.getX(), pos.getY() - cell.getY(), pos.getZ() - cell.getZ(),
						facing.getStepX(), facing.getStepY(), facing.getStepZ())) {
					return true;
				}
			}
		}
		return false;
	}

	/** One tick loose: it falls, bounces and holds on to what it touched in the tick before. */
	private void fly(ServerLevel level) {
		Vec3 start = position();
		Vec3 speed = getDeltaMovement();
		double drag = onGround() ? TrackerRule.GROUND_DRAG : 1.0;
		setDeltaMovement(speed.x * drag, speed.y - TrackerRule.GRAVITY, speed.z * drag);
		leaveBlock(level);
		Vec3 wanted = getDeltaMovement();
		move(MoverType.SELF, wanted);
		boolean isBlockedX = horizontalCollision && !Mth.equal(getX() - start.x, wanted.x);
		boolean isBlockedZ = horizontalCollision && !Mth.equal(getZ() - start.z, wanted.z);
		double x = TrackerRule.bounced(wanted.x, isBlockedX);
		double z = TrackerRule.bounced(wanted.z, isBlockedZ);
		setDeltaMovement(x, getDeltaMovement().y, z);
		Vec3 away = new Vec3(isBlockedX ? Math.signum(x) * TrackerRule.BOUNCE_STEP : 0.0, 0.0,
				isBlockedZ ? Math.signum(z) * TrackerRule.BOUNCE_STEP : 0.0);
		if (level.noCollision(this, getBoundingBox().move(away))) {
			setPos(position().add(away));
		}
		leaveBlock(level);
		applyEffectsFromBlocks();
		if (!isRemoved()) {
			holdOnToTouched(level, start);
		}
	}

	/** Pushes it out of a full block it is inside of. */
	private void leaveBlock(ServerLevel level) {
		Vec3 centre = getBoundingBox().getCenter();
		BlockPos cell = BlockPos.containing(centre);
		if (LoadedLevel.isThere(level, cell) && level.getBlockState(cell).isCollisionShapeFullBlock(level, cell)) {
			moveTowardsClosestSpace(centre.x, centre.y, centre.z);
		}
	}

	/** Holds on to the first thing found along the move of the tick before, from its end back to its start. */
	private void holdOnToTouched(ServerLevel level, Vec3 start) {
		Vec3 back = start.equals(lastTo) && lastFrom != null ? lastFrom.subtract(start) : Vec3.ZERO;
		Vec3 from = start.add(0.0, SIZE / 2.0, 0.0);
		for (Entity entity : level.getEntities(this, AABB.ofSize(position(), 2.0 * SEARCH, 2.0 * SEARCH, 2.0 * SEARCH))) {
			// A part of the dragon has no life of its own to follow.
			if (!state.canAttachTo(entity.getBbWidth()) || entity instanceof EnderDragonPart) {
				continue;
			}
			for (double d = 0.0; d <= back.length(); d += STEP) {
				Vec3 at = from.add(back.normalize().scale(d)).subtract(middle(entity));
				if (isWithin(at, entity.getBbWidth() + EXTRA_WIDTH, entity.getBbHeight() + EXTRA_HEIGHT)) {
					holdOnTo(entity, at);
					return;
				}
			}
		}
	}

	private static Vec3 middle(Entity entity) {
		return entity.position().add(0.0, entity.getBbHeight() / 2.0, 0.0);
	}

	private static boolean isWithin(Vec3 at, double width, double height) {
		return Math.abs(at.y) <= height / 2.0 && Math.abs(at.x) <= width / 2.0 && Math.abs(at.z) <= width / 2.0;
	}

	/** Sticks to the outside of an entity, on the side of {@code at}, counted from its middle. */
	private void holdOnTo(Entity entity, Vec3 at) {
		Vec3 far = at.add(0.0, SIZE / 2.0, 0.0).normalize().scale(Math.max(entity.getBbWidth(), entity.getBbHeight()));
		Vec3 offset = far;
		for (double d = 0.0; d <= far.length(); d += STEP) {
			Vec3 closer = far.subtract(far.normalize().scale(d));
			if (isWithin(closer, entity.getBbWidth(), entity.getBbHeight())) {
				offset = closer;
				break;
			}
		}
		setState(state.attachedTo(entity.getUUID()));
		HOLDING.add(this);
		holder = entity;
		isTargetPlayer = entity instanceof Player;
		entityData.set(TARGET, entity.getId());
		entityData.set(OFFSET, new Vector3f((float) offset.x, (float) offset.y, (float) offset.z));
		entityData.set(OFFSET_YAW, bodyYaw(entity));
		setDeltaMovement(Vec3.ZERO);
		setPos(place(entity));
	}

	private void transmit(ServerLevel level, boolean on) {
		if (on == isTransmitting) {
			return;
		}
		isTransmitting = on;
		EtherState ether = EtherState.get(level.getServer());
		if (on) {
			ether.addMobile(getUUID(), frequency());
		} else {
			ether.removeMobile(getUUID());
		}
	}

	/** The one that comes out in another dimension goes on transmitting: the frequency does not blink. */
	@Override
	public void restoreFrom(Entity old) {
		super.restoreFrom(old);
		if (old instanceof TrackerEntity tracker) {
			isTransmitting = tracker.isTransmitting;
			tracker.isTransmitting = false;
			if (state.isAttached()) {
				HOLDING.add(this);
			}
		}
	}

	@Override
	public void onRemoval(RemovalReason reason) {
		if (level() instanceof ServerLevel level) {
			HOLDING.remove(this);
			transmit(level, false);
		}
		super.onRemoval(reason);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (isRemoved() || !harm(source).destroys()) {
			return false;
		}
		discard();
		return true;
	}

	private static Harm harm(DamageSource source) {
		if (source.is(DamageTypes.LAVA)) {
			return Harm.LAVA;
		}
		if (source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
			return Harm.VOID;
		}
		return source.is(DamageTypeTags.IS_FIRE) ? Harm.FIRE : Harm.OTHER;
	}

	/** As an item it goes to whoever walks over it, with its frequency. */
	@Override
	public void playerTouch(Player player) {
		if (level().isClientSide() || isRemoved() || !state.item()) {
			return;
		}
		ItemStack stack = new ItemStack(WirelessEntities.WIRELESS_TRACKER);
		WirelessFrequency.set(stack, frequency());
		if (player.getInventory().add(stack)) {
			playSound(SoundEvents.ITEM_PICKUP, 0.2F, ((random.nextFloat() - random.nextFloat()) * 0.7F + 1.0F) * 2.0F);
			player.take(this, 1);
			discard();
		}
	}

	/** In 1.2.5 only a player goes through a portal; it changes dimension with its target. */
	@Override
	public boolean canUsePortal(boolean ignorePassenger) {
		return false;
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return true;
	}

	@Override
	protected MovementEmission getMovementEmission() {
		return MovementEmission.NONE;
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(FREQUENCY, Ether.NO_FREQUENCY);
		builder.define(ITEM, false);
		builder.define(TARGET, NOBODY);
		builder.define(OFFSET, new Vector3f());
		builder.define(OFFSET_YAW, 0.0F);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.putInt(FREQUENCY_TAG, frequency());
		output.putBoolean(ITEM_TAG, state.item());
		output.putInt(CLOCK_TAG, state.clock());
		if (state.isAttached()) {
			output.store(TARGET_TAG, UUIDUtil.CODEC, state.target());
			output.putBoolean(TARGET_IS_PLAYER_TAG, isTargetPlayer);
			output.store(OFFSET_TAG, Vec3.CODEC, new Vec3(entityData.get(OFFSET)));
			output.putFloat(OFFSET_YAW_TAG, entityData.get(OFFSET_YAW));
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		int frequency = input.getIntOr(FREQUENCY_TAG, Ether.NO_FREQUENCY);
		entityData.set(FREQUENCY, FrequencyRule.isSettable(frequency) ? frequency : Ether.NO_FREQUENCY);
		setState(new State(input.read(TARGET_TAG, UUIDUtil.CODEC).orElse(null), input.getBooleanOr(ITEM_TAG, false),
				input.getIntOr(CLOCK_TAG, State.THROWN.clock())));
		// Without the mark it waits, which loses nothing.
		isTargetPlayer = input.getBooleanOr(TARGET_IS_PLAYER_TAG, true);
		entityData.set(OFFSET, input.read(OFFSET_TAG, Vec3.CODEC).orElse(Vec3.ZERO).toVector3f());
		entityData.set(OFFSET_YAW, input.getFloatOr(OFFSET_YAW_TAG, 0.0F));
	}
}
