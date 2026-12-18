package com.goodoldtimes.portalgun;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.CubeRule;
import com.goodoldtimes.portalgun.rule.CubeRule.Kind;
import com.goodoldtimes.portalgun.rule.HitCounter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A test cube ({@code docs/modpack/portal-gun-dispositivos.md}, section "Cubos"): weight, friendly or
 * prism, one entity type with a {@link #kind()}. Solid for the others and moved by the server alone.
 * Saved: {@code kind} ({@link Kind#serialName()}), {@code bouncy}, {@code from_vent} and, for a cube
 * of a vent, {@code vent} (that block's position).
 */
public class CubeEntity extends Entity {
	private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(CubeEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> BOUNCY = SynchedEntityData.defineId(CubeEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> LIT = SynchedEntityData.defineId(CubeEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> FROM_VENT = SynchedEntityData.defineId(CubeEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> STORED = SynchedEntityData.defineId(CubeEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Float> PITCH = SynchedEntityData.defineId(CubeEntity.class, EntityDataSerializers.FLOAT);

	/** Side of the box of a cube stored in a vent, and how high over the bottom of the vent's cell it is kept. */
	private static final float STORED_SIZE = 0.05F;
	private static final double STORED_HEIGHT = 0.1;
	private static final EntityDimensions STORED_DIMENSIONS = EntityDimensions.fixed(STORED_SIZE, STORED_SIZE).withEyeHeight(STORED_SIZE / 2);

	/** How far around its box, besides its speed, the cube pushes others. */
	private static final double PUSH_MARGIN = 0.05;
	/** How far around its own box a creature pushes a cube it walks into. */
	private static final double CREATURE_REACH = 0.2;
	private static final int DROP_PUFFS = 3;
	private static final double PARTICLE_SPEED = 0.02;

	private static final String KIND_TAG = "kind";
	private static final String BOUNCY_TAG = "bouncy";
	private static final String FROM_VENT_TAG = "from_vent";
	private static final String VENT_TAG = "vent";

	private final HitCounter hits = new HitCounter(CubeRule.HITS, CubeRule.HIT_WINDOW);
	/** The vent it came from; a marked cube without one removes itself. */
	private @Nullable BlockPos vent;
	/** Ticks since the last beam, while lit. */
	private int litTicks;
	/** Degrees it turns per tick, in yaw and pitch. */
	private float spin;
	/** It touched something on the last tick. */
	private boolean touched;

	public CubeEntity(EntityType<? extends CubeEntity> type, Level level) {
		super(type, level);
		blocksBuilding = true;
	}

	/** A cube of {@code kind} in the middle of {@code cell}, turned as {@link CubeRule#placementYaw} says, added to the level. */
	public static CubeEntity place(ServerLevel level, BlockPos cell, Kind kind, float playerYaw) {
		CubeEntity cube = new CubeEntity(PortalGunCubes.TEST_CUBE, level);
		cube.entityData.set(KIND, kind.ordinal());
		cube.snapTo(cell.getX() + 0.5, cell.getY() + 0.5 - CubeRule.SIZE / 2, cell.getZ() + 0.5, CubeRule.placementYaw(playerYaw), 0.0F);
		level.addFreshEntity(cube);
		return cube;
	}

	/** A cube of {@code kind} made by the vent at {@code vent} and stored in it, added to the level. */
	static CubeEntity store(ServerLevel level, BlockPos vent, Kind kind) {
		CubeEntity cube = new CubeEntity(PortalGunCubes.TEST_CUBE, level);
		cube.entityData.set(KIND, kind.ordinal());
		cube.entityData.set(FROM_VENT, true);
		cube.entityData.set(STORED, true);
		cube.vent = vent.immutable();
		cube.setYRot(CubeRule.placementYaw(0.0F));
		cube.stayIn(vent);
		cube.setOldPosAndRot();
		level.addFreshEntity(cube);
		return cube;
	}

	/** Its vent lets it go: it grows to its full size and falls out. */
	void letGo() {
		entityData.set(STORED, false);
	}

	/** Whether it waits in its vent, {@link #STORED_SIZE} small. On both sides. */
	public boolean isStored() {
		return entityData.get(STORED);
	}

	/** Which of the three cubes it is. On both sides. */
	public Kind kind() {
		return Kind.values()[entityData.get(KIND)];
	}

	/** Whether cyan dye made it bounce. On both sides. */
	public boolean isBouncy() {
		return entityData.get(BOUNCY);
	}

	/** Whether a vent made it, for ever, also after the vent let it go. On both sides. */
	public boolean fromVent() {
		return entityData.get(FROM_VENT);
	}

	/** Whether a beam lit it in the last {@link CubeRule#LIT_TICKS} ticks. On both sides. */
	public boolean isLit() {
		return entityData.get(LIT);
	}

	/** How far it is rolled over, in degrees without limit: the game would keep {@code getXRot()} within 90. On both sides. */
	public float pitch() {
		return entityData.get(PITCH);
	}

	/** A heat beam touches it: a prism cube lights up for {@link CubeRule#LIT_TICKS} ticks, another kind does not. */
	public void lightUp() {
		if (kind() == Kind.PRISM) {
			litTicks = 0;
			entityData.set(LIT, true);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level) || isRemoved()) {
			return;
		}
		hits.tick();
		if (fromVent()) {
			if (!hasItsVent(level)) {
				discard();
				return;
			}
			if (isStored()) {
				stayIn(vent);
				return;
			}
		}
		move(MoverType.SELF, getDeltaMovement());
		applyEffectsFromBlocks();
		if (isRemoved()) {
			return;
		}
		if (isLit() && ++litTicks > CubeRule.LIT_TICKS) {
			entityData.set(LIT, false);
		}
		if (!GrabHolding.isHeld(this)) {
			Vec3 speed = getDeltaMovement();
			setDeltaMovement(speed.x * CubeRule.DRAG, CubeRule.fall(speed.y), speed.z * CubeRule.DRAG);
			push(level);
			roll();
		}
		if (isInWater()) {
			entityData.set(BOUNCY, false);
		}
	}

	/**
	 * Whether its vent is there and keeps it, as the stored cube or as the released one; false for a cube
	 * whose data names no vent. While the vent's chunk is not loaded nothing is known, and the cube stays
	 * as it is.
	 */
	private boolean hasItsVent(ServerLevel level) {
		if (vent == null) {
			return false;
		}
		if (!level.hasChunkAt(vent)) {
			return true;
		}
		if (!(level.getBlockEntity(vent) instanceof CubeVentBlockEntity block) || !block.keeps(this, blockPosition().equals(vent))) {
			return false;
		}
		entityData.set(STORED, block.stores(this));
		return true;
	}

	/** Still, dark and in its place in the vent at {@code pos}. */
	private void stayIn(BlockPos pos) {
		setPos(pos.getX() + 0.5, pos.getY() + STORED_HEIGHT, pos.getZ() + 0.5);
		setDeltaMovement(Vec3.ZERO);
		entityData.set(LIT, false);
	}

	/** Held, it is level and turned as the player; {@link GrabHolding} gives it its speed, and it neither falls nor pushes. */
	void turnWithHolder(float playerYaw) {
		setYRot(playerYaw);
		entityData.set(PITCH, 0.0F);
		spin = 0.0F;
	}

	/** Turns by the spin of the last contact, takes a new one on a contact, and bounces or comes to rest on the ground. */
	private void roll() {
		setYRot(getYRot() + spin);
		float pitch = pitch() + spin;
		boolean touches = horizontalCollision || verticalCollision;
		if (touches) {
			spin = CubeRule.spin(random::nextFloat);
			if (isBouncy()) {
				setSpeed(CubeRule.bounce(pitch, random::nextFloat));
			}
		} else if (touched && isBouncy()) {
			playSound(PortalGunSounds.CUBE_BOUNCE, PortalGunSounds.VOLUME_CUBE_BOUNCE, 1.0F);
		}
		touched = touches;
		if (onGround() && !isBouncy()) {
			spin = 0.0F;
			pitch = (float) (pitch * CubeRule.GROUND_PITCH);
			Vec3 speed = getDeltaMovement();
			setSpeed(CubeRule.landed(speed.x, speed.y, speed.z, random::nextFloat));
		}
		entityData.set(PITCH, pitch);
	}

	private void setSpeed(CubeRule.Motion motion) {
		setDeltaMovement(motion.vx(), motion.vy(), motion.vz());
	}

	/**
	 * The cube and everything pushable it reaches push each other apart, but for what stands on it and
	 * for a cube or a grabbed block it stands on. A turret it reaches falls over, unless it stands on
	 * the cube or someone holds it.
	 */
	private void push(ServerLevel level) {
		AABB box = getBoundingBox();
		Vec3 speed = getDeltaMovement();
		AABB reach = box.inflate(PUSH_MARGIN + Math.abs(speed.x), Math.abs(speed.y), PUSH_MARGIN + Math.abs(speed.z));
		for (Entity entity : level.getEntities(this, reach, Entity::isPushable)) {
			AABB other = entity.getBoundingBox();
			if (other.minY >= box.maxY) {
				continue;
			}
			if (!(entity instanceof CubeEntity || entity instanceof GrabbedBlockEntity) || other.maxY > box.minY) {
				push(entity);
			}
			if (entity instanceof TurretEntity turret && !turret.isHeld()) {
				turret.knockOver();
			}
		}
		// A creature that walks into a solid thing pushed it in 1.2.5; today's only pushes what it overlaps, never a solid cube.
		AABB touch = box.inflate(CREATURE_REACH, 0.0, CREATURE_REACH);
		for (LivingEntity creature : level.getEntitiesOfClass(LivingEntity.class, touch,
				entity -> entity.isPushable() && !entity.getBoundingBox().intersects(box))) {
			creature.push(this);
		}
	}

	/** A poppy makes a weight cube friendly, a friendly cube answers with hearts, cyan dye makes any other bounce. */
	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 at) {
		ItemStack stack = player.getItemInHand(hand);
		boolean befriended = CubeRule.becomesFriendly(kind(), stack.is(Items.POPPY), fromVent());
		if (befriended || CubeRule.showsHearts(kind(), fromVent())) {
			if (level() instanceof ServerLevel level) {
				if (befriended) {
					entityData.set(KIND, Kind.FRIENDLY.ordinal());
					stack.consume(1, player);
				}
				showHearts(level);
			}
			return InteractionResult.SUCCESS;
		}
		if (stack.is(Items.DYE.pick(DyeColor.CYAN)) && CubeRule.takesDye(kind(), fromVent())) {
			if (!level().isClientSide()) {
				entityData.set(BOUNCY, true);
				stack.consume(1, player);
			}
			return InteractionResult.SUCCESS;
		}
		return super.interact(player, hand, at);
	}

	private void showHearts(ServerLevel level) {
		for (int i = 0; i < CubeRule.HEARTS; i++) {
			level.sendParticles(ParticleTypes.HEART, getX() + random.nextFloat() * 2.0F - 1.0F, getEyeY() + random.nextFloat(),
					getZ() + random.nextFloat() * 2.0F - 1.0F, 0, random.nextGaussian() * PARTICLE_SPEED, random.nextGaussian() * PARTICLE_SPEED,
					random.nextGaussian() * PARTICLE_SPEED, 1.0);
		}
	}

	/** No damage hurts it; each hit hops it, and enough quick ones turn it into its item. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (isRemoved() || isInvulnerableToBase(source) || !CubeRule.takesHits(fromVent())) {
			return false;
		}
		addDeltaMovement(0.0, CubeRule.HIT_HOP, 0.0);
		if (hits.hit()) {
			for (int i = 0; i < DROP_PUFFS; i++) {
				level.sendParticles(ParticleTypes.POOF, getRandomX(1.0), getY(random.nextDouble()), getRandomZ(1.0), 0,
						random.nextGaussian() * PARTICLE_SPEED, random.nextGaussian() * PARTICLE_SPEED, random.nextGaussian() * PARTICLE_SPEED, 1.0);
			}
			PortalGunCubes.dropNear(level, getEyePosition(), PortalGunCubes.cube(kind()));
			discard();
		}
		return false;
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public boolean isPushable() {
		return !isRemoved();
	}

	@Override
	public boolean canBeCollidedWith(@Nullable Entity other) {
		return !isRemoved();
	}

	/** Every thing stops it, not only the solid ones; what has no body of its own (a display, a cloud) does not. */
	@Override
	public boolean canCollideWith(Entity other) {
		return !other.noPhysics && !isPassengerOfSameVehicle(other);
	}

	@Override
	public EntityDimensions getDimensions(Pose pose) {
		return isStored() ? STORED_DIMENSIONS : super.getDimensions(pose);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (STORED.equals(accessor)) {
			refreshDimensions();
		}
	}

	/** A released cube grows inside the vent's full block; the game would look for a free place around it. */
	@Override
	public boolean fudgePositionAfterSizeChange(EntityDimensions previous) {
		return false;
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
	public ItemStack getPickResult() {
		return new ItemStack(PortalGunCubes.cube(kind()));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(KIND, Kind.WEIGHT.ordinal());
		builder.define(BOUNCY, false);
		builder.define(LIT, false);
		builder.define(FROM_VENT, false);
		builder.define(STORED, false);
		builder.define(PITCH, 0.0F);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.putString(KIND_TAG, kind().serialName());
		output.putBoolean(BOUNCY_TAG, isBouncy());
		output.putBoolean(FROM_VENT_TAG, fromVent());
		output.storeNullable(VENT_TAG, BlockPos.CODEC, vent);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		entityData.set(KIND, kindOf(input.getStringOr(KIND_TAG, "")).ordinal());
		entityData.set(BOUNCY, input.getBooleanOr(BOUNCY_TAG, false));
		entityData.set(FROM_VENT, input.getBooleanOr(FROM_VENT_TAG, false));
		vent = input.read(VENT_TAG, BlockPos.CODEC).orElse(null);
	}

	/** The kind saved as {@code name}; an unknown one is a weight cube. */
	static Kind kindOf(String name) {
		for (Kind kind : Kind.values()) {
			if (kind.serialName().equals(name)) {
				return kind;
			}
		}
		return Kind.WEIGHT;
	}
}
