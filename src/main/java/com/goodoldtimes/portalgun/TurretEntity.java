package com.goodoldtimes.portalgun;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.rule.TurretCycle;
import com.goodoldtimes.portalgun.rule.TurretCycle.Moment;
import com.goodoldtimes.portalgun.rule.TurretRule;
import com.goodoldtimes.portalgun.rule.TurretRule.Kind;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A turret ({@code docs/modpack/portal-gun-torretas.md}): guard, singing or faulty, one entity type
 * with a {@link #kind()}. A mob with no goals; its body never turns by itself and its head is its yaw
 * and pitch. Saved besides the mob's own data: {@code kind} ({@link Kind#serial()}) and
 * {@code body_yaw} in degrees. Nothing else of its state is saved, as in the original: a loaded
 * turret is closed, and a bouncy one is an ordinary one.
 */
public class TurretEntity extends Mob {
	private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(TurretEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> BODY_YAW = SynchedEntityData.defineId(TurretEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Integer> RETRACTION = SynchedEntityData.defineId(TurretEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> BOUNCY = SynchedEntityData.defineId(TurretEntity.class, EntityDataSerializers.BOOLEAN);

	private static final String KIND_TAG = "kind";
	private static final String BODY_YAW_TAG = "body_yaw";

	private boolean introduced;
	private int lastRetraction;
	private int previousRetraction;

	public TurretEntity(EntityType<? extends TurretEntity> type, Level level) {
		super(type, level);
	}

	/** Any damage kills it, no blow moves it and it never walks. */
	static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 1.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
				.add(Attributes.MOVEMENT_SPEED, 0.0);
	}

	/**
	 * A turret placed by the item of {@code item}, standing in the middle of {@code cell}, added to the level.
	 *
	 * @param playerYaw the yaw of who placed it
	 * @param roll      uniform in 0 … {@link TurretRule#DIFFERENT_CHANCE}, see {@link TurretRule#placesSinging}
	 */
	public static TurretEntity place(ServerLevel level, BlockPos cell, Kind item, float playerYaw, int roll) {
		Kind kind = TurretRule.placesSinging(item, roll) ? Kind.SINGING : item;
		TurretEntity turret = new TurretEntity(PortalGunTurrets.TEST_TURRET, level);
		turret.entityData.set(KIND, kind.ordinal());
		turret.snapTo(cell.getX() + 0.5, cell.getY(), cell.getZ() + 0.5);
		turret.faceBody(TurretRule.placementYaw(playerYaw, kind));
		level.addFreshEntity(turret);
		return turret;
	}

	/** Which of the three turrets it is. */
	public Kind kind() {
		return Kind.values()[entityData.get(KIND)];
	}

	/** How far its sides are out, 0 closed … {@link TurretCycle#OPEN}; on both sides. */
	public int retraction() {
		return entityData.get(RETRACTION);
	}

	/** {@link #retraction()} a tick ago, for the renderer. */
	public int previousRetraction() {
		return previousRetraction;
	}

	/** The yaw its body faces, in degrees; the head's is the entity's yaw. On both sides. */
	public float bodyYaw() {
		return entityData.get(BODY_YAW);
	}

	/** Whether cyan dye made it bounce. On both sides. */
	public boolean isBouncy() {
		return entityData.get(BOUNCY);
	}

	private void setBodyYaw(float yaw) {
		entityData.set(BODY_YAW, yaw);
		yBodyRot = yaw;
	}

	/** Turns body and head to {@code yaw}. */
	private void faceBody(float yaw) {
		setBodyYaw(yaw);
		turnHead(yaw, 0.0F);
		setOldPosAndRot();
		yBodyRotO = yaw;
		yHeadRotO = yaw;
	}

	private void turnHead(float yaw, float pitch) {
		setYRot(yaw);
		setYHeadRot(yaw);
		setXRot(pitch);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		previousRetraction = lastRetraction;
		lastRetraction = retraction();
		if (level() instanceof ServerLevel && !isRemoved() && !introduced) {
			introduced = true;
			say(Moment.INTRO);
		}
	}

	/** Says what {@code moment} makes a turret of its kind say, if anything. */
	private void say(Moment moment) {
		TurretCycle.voice(kind(), moment).ifPresent(name -> {
			SoundEvent voice = BuiltInRegistries.SOUND_EVENT.getValueOrThrow(
					ResourceKey.create(Registries.SOUND_EVENT, GoodOldTimes.id("portalgun." + name)));
			playSound(voice, PortalGunSounds.VOLUME_TURRET_VOICE, 1.0F);
		});
	}

	/** The body faces {@link #bodyYaw()}; the game would turn it after the head. */
	@Override
	protected void tickHeadTurn(float yaw) {
		yBodyRot = bodyYaw();
	}

	/** The game's look control would level the head each tick. */
	@Override
	public boolean isLookControlActive() {
		return false;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(KIND, Kind.GUARD.ordinal());
		builder.define(BODY_YAW, 0.0F);
		builder.define(RETRACTION, 0);
		builder.define(BOUNCY, false);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString(KIND_TAG, kind().serial());
		output.putFloat(BODY_YAW_TAG, bodyYaw());
	}

	/** An unknown kind is a guard. */
	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		String serial = input.getStringOr(KIND_TAG, Kind.GUARD.serial());
		Kind loaded = Kind.GUARD;
		for (Kind kind : Kind.values()) {
			if (kind.serial().equals(serial)) {
				loaded = kind;
			}
		}
		entityData.set(KIND, loaded.ordinal());
		faceBody(input.getFloatOr(BODY_YAW_TAG, 0.0F));
	}

	/** It never despawns. */
	@Override
	public boolean requiresCustomPersistence() {
		return true;
	}

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected @Nullable SoundEvent getHurtSound(DamageSource source) {
		return null;
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return null;
	}
}
