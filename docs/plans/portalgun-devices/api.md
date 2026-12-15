# API sheet — portalgun-devices (Minecraft 26.4 / Fabric, from scripts/mc-api.sh on 19659eb7, 2026-12-14)

Signatures of the classes the lanes call and `src/` does not use yet (or uses in one or two places). Read this first; call `/home/walter/good-old-times/scripts/mc-api.sh show <Class> <regex>` only for what is missing. Members are filtered to the ones the plan needs; patterns already in the repo are cited in the lane files by file and symbol. `ABSENT` under a heading means the class does not exist in 26.4.

## net.minecraft.world.entity.Entity
```
public boolean blocksBuilding;
public boolean horizontalCollision;
public boolean verticalCollision;
public boolean verticalCollisionBelow;
public double fallDistance;
public boolean noPhysics;
public int tickCount;
public net.minecraft.world.entity.EntityType<?> getType();
public int getId();
public void kill(net.minecraft.server.level.ServerLevel);
public final void discard();
protected abstract void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData$Builder);
public final void setPos(net.minecraft.world.phys.Vec3);
public void setPos(double, double, double);
public void tick();
public final void igniteForSeconds(float);
public void setRemainingFireTicks(int);
public int getRemainingFireTicks();
public boolean onGround();
public void move(net.minecraft.world.entity.MoverType, net.minecraft.world.phys.Vec3);
public void playSound(net.minecraft.sounds.SoundEvent, float, float);
public void playSound(net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent>, float, float);
public void playSound(net.minecraft.sounds.SoundEvent);
public void playSound(net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent>);
public void setNoGravity(boolean);
protected double getDefaultGravity();
protected void applyGravity();
public boolean fireImmune();
public boolean isInWater();
public boolean isInWaterOrRain();
public boolean isUnderWater();
public boolean isInLava();
public void snapTo(net.minecraft.world.phys.Vec3);
public void snapTo(double, double, double);
public void snapTo(net.minecraft.core.BlockPos, float, float);
public void snapTo(net.minecraft.world.phys.Vec3, float, float);
public void snapTo(double, double, double, float, float);
public double distanceToSqr(double, double, double);
public double distanceToSqr(net.minecraft.world.entity.Entity);
public double distanceToSqr(net.minecraft.world.phys.Vec3);
public void push(net.minecraft.world.entity.Entity);
public void push(net.minecraft.world.phys.Vec3);
public void push(double, double, double);
public abstract boolean hurtServer(net.minecraft.server.level.ServerLevel, net.minecraft.world.damagesource.DamageSource, float);
public boolean hurtClient(net.minecraft.world.damagesource.DamageSource);
public final net.minecraft.world.phys.Vec3 getViewVector(float);
public float getViewXRot(float);
public float getViewYRot(float);
public float getXRot(float);
public float getYRot(float);
public final net.minecraft.world.phys.Vec3 getEyePosition();
public final net.minecraft.world.phys.Vec3 getEyePosition(float);
public net.minecraft.world.phys.HitResult pick(double, float, boolean);
public boolean isPickable();
public boolean isPushable();
protected abstract void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput);
protected abstract void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput);
public net.minecraft.world.entity.item.ItemEntity spawnAtLocation(net.minecraft.server.level.ServerLevel, net.minecraft.world.level.ItemLike);
public net.minecraft.world.entity.item.ItemEntity spawnAtLocation(net.minecraft.server.level.ServerLevel, net.minecraft.world.item.ItemStack);
public net.minecraft.world.entity.item.ItemEntity spawnAtLocation(net.minecraft.server.level.ServerLevel, net.minecraft.world.item.ItemStack, net.minecraft.world.phys.Vec3);
public net.minecraft.world.entity.item.ItemEntity spawnAtLocation(net.minecraft.server.level.ServerLevel, net.minecraft.world.item.ItemStack, float);
public boolean isAlive();
public net.minecraft.world.InteractionResult interact(net.minecraft.world.entity.player.Player, net.minecraft.world.InteractionHand, net.minecraft.world.phys.Vec3);
public boolean canCollideWith(net.minecraft.world.entity.Entity);
public boolean canBeCollidedWith(net.minecraft.world.entity.Entity);
public net.minecraft.world.phys.Vec3 getVehicleAttachmentPoint(net.minecraft.world.entity.Entity);
public void ejectPassengers();
public void stopRiding();
public net.minecraft.world.phys.Vec3 getLookAngle();
public void teleportToPortalDestination(net.minecraft.server.level.ServerLevel, net.minecraft.world.level.portal.TeleportTransition);
public void lerpMotion(net.minecraft.world.phys.Vec3);
public boolean isOnFire();
public boolean isPassenger();
public int getMaxAirSupply();
public int getAirSupply();
public void resetFallDistance();
public boolean isAttackable();
public boolean skipAttackInteraction(net.minecraft.world.entity.Entity);
protected final boolean isInvulnerableToBase(net.minecraft.world.damagesource.DamageSource);
public boolean canUsePortal(boolean);
public java.util.UUID getUUID();
public boolean teleportTo(net.minecraft.server.level.ServerLevel, double, double, double, java.util.Set<net.minecraft.world.entity.Relative>, float, float, boolean);
public void teleportTo(double, double, double);
public void refreshDimensions();
public final net.minecraft.world.phys.AABB getBoundingBox();
public boolean isPassengerOfSameVehicle(net.minecraft.world.entity.Entity);
public net.minecraft.world.entity.Entity getVehicle();
public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity);
public net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose);
public net.minecraft.world.phys.Vec3 position();
public net.minecraft.core.BlockPos blockPosition();
public net.minecraft.world.phys.Vec3 getDeltaMovement();
public void setDeltaMovement(net.minecraft.world.phys.Vec3);
public void addDeltaMovement(net.minecraft.world.phys.Vec3);
public void setDeltaMovement(double, double, double);
public void addDeltaMovement(double, double, double);
public void recreateFromPacket(net.minecraft.network.protocol.game.ClientboundAddEntityPacket);
public net.minecraft.world.item.ItemStack getPickResult();
public float getYRot();
public void setYRot(float);
public float getXRot();
public void setXRot(float);
public final boolean isRemoved();
public net.minecraft.world.level.Level level();
```

## net.minecraft.world.entity.LivingEntity
```
public int hurtTime;
public int hurtDuration;
public int deathTime;
public float yBodyRot;
public float yBodyRotO;
public float yHeadRot;
public float yHeadRotO;
public static net.minecraft.world.entity.ai.attributes.AttributeSupplier$Builder createLivingAttributes();
public boolean canBreatheUnderwater();
public boolean isBaby();
protected void tickDeath();
public boolean canAttack(net.minecraft.world.entity.LivingEntity);
public boolean canBeSeenAsEnemy();
public void heal(float);
public void healNaturally(float);
public float getHealth();
public void setHealth(float);
public boolean isDeadOrDying();
public boolean hurtServer(net.minecraft.server.level.ServerLevel, net.minecraft.world.damagesource.DamageSource, float);
public net.minecraft.world.damagesource.DamageSource getLastDamageSource();
public net.minecraft.world.damagesource.DamageSource getLastDamageSource(int);
protected void playHurtSound(net.minecraft.world.damagesource.DamageSource);
public void die(net.minecraft.world.damagesource.DamageSource);
protected void dropAllDeathLoot(net.minecraft.server.level.ServerLevel, net.minecraft.world.damagesource.DamageSource);
protected void dropCustomDeathLoot(net.minecraft.server.level.ServerLevel, net.minecraft.world.damagesource.DamageSource, boolean);
public void knockback(double, double, double, net.minecraft.world.damagesource.DamageSource, float, boolean);
public void knockback(double, double, double, net.minecraft.world.damagesource.DamageSource, float);
protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource);
protected net.minecraft.sounds.SoundEvent getDeathSound();
public boolean causeFallDamage(double, float, net.minecraft.world.damagesource.DamageSource);
public void animateHurt(float);
public final float getMaxHealth();
public boolean swing(net.minecraft.world.InteractionHand, net.minecraft.world.item.component.SwingAnimation, boolean);
public void makePoofParticles();
public double getAttributeValue(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute>);
public net.minecraft.world.item.ItemStack getItemBySlot(net.minecraft.world.entity.EquipmentSlot);
public void travel(net.minecraft.world.phys.Vec3);
protected void travelFlying(net.minecraft.world.phys.Vec3, float);
protected void travelFlying(net.minecraft.world.phys.Vec3, float, float);
protected void travelInFluid(net.minecraft.world.phys.Vec3);
protected void travelInWater(net.minecraft.world.phys.Vec3, double, boolean, double);
public void aiStep();
public boolean isSensitiveToWater();
protected void pushEntities();
protected void doPush(net.minecraft.world.entity.Entity);
public boolean hasLineOfSight(net.minecraft.world.entity.Entity);
public boolean hasLineOfSight(net.minecraft.world.entity.Entity, net.minecraft.world.level.ClipContext$Block, net.minecraft.world.level.ClipContext$Fluid, double);
public boolean isPushable();
public boolean isAffectedByPotions();
```

## net.minecraft.world.entity.Mob
```
protected void registerGoals();
public static net.minecraft.world.entity.ai.attributes.AttributeSupplier$Builder createMobAttributes();
protected net.minecraft.world.entity.ai.control.BodyRotationControl createBodyControl();
public int getAmbientSoundInterval();
public void playAmbientSound();
protected net.minecraft.sounds.SoundEvent getAmbientSound();
public void aiStep();
public boolean removeWhenFarAway(double);
public boolean requiresCustomPersistence();
public void checkDespawn();
protected final void serverAiStep();
protected void customServerAiStep(net.minecraft.server.level.ServerLevel);
public int getMaxHeadXRot();
public int getMaxHeadYRot();
public int getHeadRotSpeed();
public void lookAt(net.minecraft.world.entity.Entity, float, float);
protected void dropCustomDeathLoot(net.minecraft.server.level.ServerLevel, net.minecraft.world.damagesource.DamageSource, boolean);
public void setPersistenceRequired();
public boolean isPersistenceRequired();
protected net.minecraft.world.InteractionResult mobInteract(net.minecraft.world.entity.player.Player, net.minecraft.world.InteractionHand);
public boolean canBeLeashed();
public void setNoAi(boolean);
public boolean isNoAi();
```

## net.minecraft.world.entity.ai.attributes.AttributeSupplier$Builder
```
public class net.minecraft.world.entity.ai.attributes.AttributeSupplier$Builder {
public net.minecraft.world.entity.ai.attributes.AttributeSupplier$Builder();
public net.minecraft.world.entity.ai.attributes.AttributeSupplier$Builder add(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute>);
public net.minecraft.world.entity.ai.attributes.AttributeSupplier$Builder add(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute>, double);
public net.minecraft.world.entity.ai.attributes.AttributeSupplier build();
}
```

## net.minecraft.world.entity.ai.attributes.Attributes
```
public static final net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> ARMOR;
public static final net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> ARMOR_TOUGHNESS;
public static final net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> EXPLOSION_KNOCKBACK_RESISTANCE;
public static final net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> FOLLOW_RANGE;
public static final net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> GRAVITY;
public static final net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> KNOCKBACK_RESISTANCE;
public static final net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> MAX_HEALTH;
public static final net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> MOVEMENT_SPEED;
public static final net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> STEP_HEIGHT;
```

## net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry
```
public final class net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry {
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry$ModifyDefaultAttribute> MODIFY;
public static void register(net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.LivingEntity>, net.minecraft.world.entity.ai.attributes.AttributeSupplier$Builder);
public static void register(net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.LivingEntity>, net.minecraft.world.entity.ai.attributes.AttributeSupplier);
}
```

## net.minecraft.world.entity.TamableAnimal
```
public boolean isTame();
public net.minecraft.world.entity.EntityReference<net.minecraft.world.entity.LivingEntity> getOwnerReference();
public boolean isOwnedBy(net.minecraft.world.entity.LivingEntity);
```

## net.minecraft.world.entity.EntityType
```
public T spawn(net.minecraft.server.level.ServerLevel, net.minecraft.world.item.ItemStack, net.minecraft.world.entity.LivingEntity, net.minecraft.core.BlockPos, net.minecraft.world.entity.EntitySpawnReason, boolean, boolean);
public T spawn(net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos, net.minecraft.world.entity.EntitySpawnReason);
public T spawn(net.minecraft.server.level.ServerLevel, net.minecraft.world.entity.PostSpawnProcessor<T>, net.minecraft.core.BlockPos, net.minecraft.world.entity.EntitySpawnReason, boolean, boolean);
public T create(net.minecraft.server.level.ServerLevel, net.minecraft.world.entity.PostSpawnProcessor<T>, net.minecraft.core.BlockPos, net.minecraft.world.entity.EntitySpawnReason, boolean, boolean);
public T create(net.minecraft.world.level.Level, net.minecraft.world.entity.EntitySpawnReason);
public T create(net.minecraft.world.level.Level, net.minecraft.world.entity.EntitySpawnRequest);
public static java.util.Optional<net.minecraft.world.entity.Entity> create(net.minecraft.world.level.storage.ValueInput, net.minecraft.world.level.Level, net.minecraft.world.entity.EntitySpawnRequest);
public static java.util.Optional<net.minecraft.world.entity.Entity> create(net.minecraft.world.entity.EntityType<?>, net.minecraft.world.level.storage.ValueInput, net.minecraft.world.level.Level, net.minecraft.world.entity.EntitySpawnReason);
public net.minecraft.world.entity.EntityDimensions getDimensions();
```

## net.minecraft.world.entity.EntitySpawnReason
```
public final class net.minecraft.world.entity.EntitySpawnReason extends java.lang.Enum<net.minecraft.world.entity.EntitySpawnReason> {
public static final net.minecraft.world.entity.EntitySpawnReason NATURAL;
public static final net.minecraft.world.entity.EntitySpawnReason CHUNK_GENERATION;
public static final net.minecraft.world.entity.EntitySpawnReason SPAWNER;
public static final net.minecraft.world.entity.EntitySpawnReason STRUCTURE;
public static final net.minecraft.world.entity.EntitySpawnReason BREEDING;
public static final net.minecraft.world.entity.EntitySpawnReason MOB_SUMMONED;
public static final net.minecraft.world.entity.EntitySpawnReason JOCKEY;
public static final net.minecraft.world.entity.EntitySpawnReason EVENT;
public static final net.minecraft.world.entity.EntitySpawnReason CONVERSION;
public static final net.minecraft.world.entity.EntitySpawnReason REINFORCEMENT;
public static final net.minecraft.world.entity.EntitySpawnReason TRIGGERED;
public static final net.minecraft.world.entity.EntitySpawnReason BUCKET;
public static final net.minecraft.world.entity.EntitySpawnReason SPAWN_ITEM_USE;
public static final net.minecraft.world.entity.EntitySpawnReason COMMAND;
public static final net.minecraft.world.entity.EntitySpawnReason DISPENSER;
public static final net.minecraft.world.entity.EntitySpawnReason PATROL;
public static final net.minecraft.world.entity.EntitySpawnReason TRIAL_SPAWNER;
public static final net.minecraft.world.entity.EntitySpawnReason LOAD;
public static final net.minecraft.world.entity.EntitySpawnReason DIMENSION_TRAVEL;
public static net.minecraft.world.entity.EntitySpawnReason[] values();
public static net.minecraft.world.entity.EntitySpawnReason valueOf(java.lang.String);
public static boolean isSpawner(net.minecraft.world.entity.EntitySpawnReason);
public static boolean ignoresLightRequirements(net.minecraft.world.entity.EntitySpawnReason);
}
```

## net.minecraft.world.entity.EntityDimensions
```
public net.minecraft.world.phys.AABB makeBoundingBox(net.minecraft.world.phys.Vec3);
public net.minecraft.world.phys.AABB makeBoundingBox(double, double, double);
public static net.minecraft.world.entity.EntityDimensions scalable(float, float);
public static net.minecraft.world.entity.EntityDimensions fixed(float, float);
public net.minecraft.world.entity.EntityDimensions withEyeHeight(float);
public float width();
public float height();
public float eyeHeight();
public boolean fixed();
```

## net.minecraft.network.syncher.SynchedEntityData
```
public static <T> net.minecraft.network.syncher.EntityDataAccessor<T> defineId(java.lang.Class<? extends net.minecraft.network.syncher.SyncedDataHolder>, net.minecraft.network.syncher.EntityDataSerializer<T>);
public <T> T get(net.minecraft.network.syncher.EntityDataAccessor<T>);
public <T> void set(net.minecraft.network.syncher.EntityDataAccessor<T>, T);
public <T> void set(net.minecraft.network.syncher.EntityDataAccessor<T>, T, boolean);
```

## net.minecraft.network.syncher.SynchedEntityData$Builder
```
public class net.minecraft.network.syncher.SynchedEntityData$Builder {
public net.minecraft.network.syncher.SynchedEntityData$Builder(net.minecraft.network.syncher.SyncedDataHolder);
public <T> net.minecraft.network.syncher.SynchedEntityData$Builder define(net.minecraft.network.syncher.EntityDataAccessor<T>, T);
public net.minecraft.network.syncher.SynchedEntityData build();
}
```

## net.minecraft.network.syncher.EntityDataSerializers
```
public static final net.minecraft.network.syncher.EntityDataSerializer<java.lang.Byte> BYTE;
public static final net.minecraft.network.syncher.EntityDataSerializer<java.lang.Integer> INT;
public static final net.minecraft.network.syncher.EntityDataSerializer<java.lang.Float> FLOAT;
public static final net.minecraft.network.syncher.EntityDataSerializer<java.lang.String> STRING;
public static final net.minecraft.network.syncher.EntityDataSerializer<net.minecraft.world.item.ItemStack> ITEM_STACK;
public static final net.minecraft.network.syncher.EntityDataSerializer<net.minecraft.world.level.block.state.BlockState> BLOCK_STATE;
public static final net.minecraft.network.syncher.EntityDataSerializer<java.util.Optional<net.minecraft.world.level.block.state.BlockState>> OPTIONAL_BLOCK_STATE;
public static final net.minecraft.network.syncher.EntityDataSerializer<java.lang.Boolean> BOOLEAN;
public static final net.minecraft.network.syncher.EntityDataSerializer<net.minecraft.core.BlockPos> BLOCK_POS;
public static final net.minecraft.network.syncher.EntityDataSerializer<java.util.Optional<net.minecraft.core.BlockPos>> OPTIONAL_BLOCK_POS;
public static final net.minecraft.network.syncher.EntityDataSerializer<java.util.OptionalInt> OPTIONAL_UNSIGNED_INT;
```

## net.minecraft.world.entity.item.ItemEntity
```
public net.minecraft.world.entity.item.ItemEntity(net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.item.ItemEntity>, net.minecraft.world.level.Level);
public net.minecraft.world.entity.item.ItemEntity(net.minecraft.world.level.Level, double, double, double, net.minecraft.world.item.ItemStack);
public net.minecraft.world.entity.item.ItemEntity(net.minecraft.world.level.Level, double, double, double, net.minecraft.world.item.ItemStack, double, double, double);
public net.minecraft.world.item.ItemStack getItem();
public int getAge();
public void setDefaultPickUpDelay();
public void setNoPickUpDelay();
public void setPickUpDelay(int);
public boolean hasPickUpDelay();
```

## net.minecraft.world.damagesource.DamageSources
```
public final net.minecraft.world.damagesource.DamageSource source(net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType>);
public final net.minecraft.world.damagesource.DamageSource source(net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType>, net.minecraft.world.entity.Entity);
public final net.minecraft.world.damagesource.DamageSource source(net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType>, net.minecraft.world.entity.Entity, net.minecraft.world.entity.Entity);
public net.minecraft.world.damagesource.DamageSource inFire();
public net.minecraft.world.damagesource.DamageSource onFire();
public net.minecraft.world.damagesource.DamageSource lava();
public net.minecraft.world.damagesource.DamageSource drown();
public net.minecraft.world.damagesource.DamageSource fall();
public net.minecraft.world.damagesource.DamageSource fellOutOfWorld();
public net.minecraft.world.damagesource.DamageSource generic();
public net.minecraft.world.damagesource.DamageSource magic();
public net.minecraft.world.damagesource.DamageSource mobAttack(net.minecraft.world.entity.LivingEntity);
public net.minecraft.world.damagesource.DamageSource playerAttack(net.minecraft.world.entity.player.Player);
public net.minecraft.world.damagesource.DamageSource mobProjectile(net.minecraft.world.entity.Entity, net.minecraft.world.entity.LivingEntity);
public net.minecraft.world.damagesource.DamageSource thrown(net.minecraft.world.entity.Entity, net.minecraft.world.entity.Entity);
public net.minecraft.world.damagesource.DamageSource explosion(net.minecraft.world.level.Explosion);
public net.minecraft.world.damagesource.DamageSource explosion(net.minecraft.world.entity.Entity, net.minecraft.world.entity.Entity);
public net.minecraft.world.damagesource.DamageSource genericKill();
```

## net.minecraft.world.damagesource.DamageSource
```
public net.minecraft.world.entity.Entity getDirectEntity();
public net.minecraft.world.entity.Entity getEntity();
public boolean is(net.minecraft.tags.TagKey<net.minecraft.world.damagesource.DamageType>);
public boolean is(net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType>);
public net.minecraft.core.Holder<net.minecraft.world.damagesource.DamageType> typeHolder();
```

## net.minecraft.tags.DamageTypeTags
```
public static final net.minecraft.tags.TagKey<net.minecraft.world.damagesource.DamageType> BYPASSES_ARMOR;
public static final net.minecraft.tags.TagKey<net.minecraft.world.damagesource.DamageType> BYPASSES_INVULNERABILITY;
public static final net.minecraft.tags.TagKey<net.minecraft.world.damagesource.DamageType> IS_FIRE;
public static final net.minecraft.tags.TagKey<net.minecraft.world.damagesource.DamageType> IS_PROJECTILE;
public static final net.minecraft.tags.TagKey<net.minecraft.world.damagesource.DamageType> IS_EXPLOSION;
public static final net.minecraft.tags.TagKey<net.minecraft.world.damagesource.DamageType> IS_FALL;
public static final net.minecraft.tags.TagKey<net.minecraft.world.damagesource.DamageType> IS_DROWNING;
```

## net.minecraft.world.level.Level
```
protected final net.minecraft.util.RandomSource random;
public boolean isClientSide();
public boolean setBlock(net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, int, int);
public boolean removeBlock(net.minecraft.core.BlockPos, boolean);
public boolean destroyBlock(net.minecraft.core.BlockPos, boolean, net.minecraft.world.entity.Entity, int);
public abstract void sendBlockUpdated(net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.block.state.BlockState, int);
public void updateNeighborsAt(net.minecraft.core.BlockPos, net.minecraft.world.level.block.Block, net.minecraft.world.level.redstone.Orientation);
public void updateNeighborsAtExceptFromFacing(net.minecraft.core.BlockPos, net.minecraft.world.level.block.Block, net.minecraft.core.Direction, net.minecraft.world.level.redstone.Orientation);
public void playSound(net.minecraft.world.entity.Entity, net.minecraft.core.BlockPos, net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundSource, float, float);
public void playSound(net.minecraft.world.entity.Entity, double, double, double, net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundSource);
public void playSound(net.minecraft.world.entity.Entity, double, double, double, net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundSource, float, float);
public void playSound(net.minecraft.world.entity.Entity, double, double, double, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent>, net.minecraft.sounds.SoundSource, float, float);
public void playSound(net.minecraft.world.entity.Entity, net.minecraft.world.entity.Entity, net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundSource, float, float);
public void playSound(net.minecraft.world.entity.Entity, net.minecraft.world.entity.Entity, net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundSource);
public void playSound(net.minecraft.world.entity.Entity, net.minecraft.world.entity.Entity, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent>, net.minecraft.sounds.SoundSource, float, float);
public void playSound(net.minecraft.world.entity.Entity, net.minecraft.world.entity.Entity, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent>, net.minecraft.sounds.SoundSource);
public void addParticle(net.minecraft.core.particles.ParticleOptions, double, double, double, double, double, double);
public void addParticle(net.minecraft.core.particles.ParticleOptions, boolean, boolean, double, double, double, double, double, double);
public void explode(net.minecraft.world.entity.Entity, double, double, double, float, net.minecraft.world.level.Level$ExplosionInteraction);
public void explode(net.minecraft.world.entity.Entity, double, double, double, float, boolean, net.minecraft.world.level.Level$ExplosionInteraction);
public void explode(net.minecraft.world.entity.Entity, net.minecraft.world.damagesource.DamageSource, net.minecraft.world.level.ExplosionDamageCalculator, net.minecraft.world.phys.Vec3, float, boolean, net.minecraft.world.level.Level$ExplosionInteraction);
public void explode(net.minecraft.world.entity.Entity, net.minecraft.world.damagesource.DamageSource, net.minecraft.world.level.ExplosionDamageCalculator, double, double, double, float, boolean, net.minecraft.world.level.Level$ExplosionInteraction);
public abstract void explode(net.minecraft.world.entity.Entity, net.minecraft.world.damagesource.DamageSource, net.minecraft.world.level.ExplosionDamageCalculator, double, double, double, float, boolean, net.minecraft.world.level.Level$ExplosionInteraction, net.minecraft.core.particles.ParticleOptions, net.minecraft.core.particles.ParticleOptions, net.minecraft.util.random.WeightedList<net.minecraft.core.particles.ExplosionParticleInfo>, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent>);
public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(net.minecraft.core.BlockPos);
public void removeBlockEntity(net.minecraft.core.BlockPos);
public java.util.List<net.minecraft.world.entity.Entity> getEntities(net.minecraft.world.entity.Entity, net.minecraft.world.phys.AABB, java.util.function.Predicate<? super net.minecraft.world.entity.Entity>);
public <T extends net.minecraft.world.entity.Entity> java.util.List<T> getEntities(net.minecraft.world.level.entity.EntityTypeTest<net.minecraft.world.entity.Entity, T>, net.minecraft.world.phys.AABB, java.util.function.Predicate<? super T>);
public <T extends net.minecraft.world.entity.Entity> void getEntities(net.minecraft.world.level.entity.EntityTypeTest<net.minecraft.world.entity.Entity, T>, net.minecraft.world.phys.AABB, java.util.function.Predicate<? super T>, java.util.List<? super T>);
public <T extends net.minecraft.world.entity.Entity> void getEntities(net.minecraft.world.level.entity.EntityTypeTest<net.minecraft.world.entity.Entity, T>, net.minecraft.world.phys.AABB, java.util.function.Predicate<? super T>, java.util.List<? super T>, int);
public long getOverworldClockTime();
public long getDefaultClockTime();
public void blockEvent(net.minecraft.core.BlockPos, net.minecraft.world.level.block.Block, int, int);
public abstract void destroyBlockProgress(int, net.minecraft.core.BlockPos, int);
public net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension();
public net.minecraft.util.RandomSource getRandom();
protected abstract net.minecraft.world.level.entity.LevelEntityGetter<net.minecraft.world.entity.Entity> getEntities();
public net.minecraft.world.damagesource.DamageSources damageSources();
public abstract net.minecraft.world.clock.ClockManager clockManager();
public abstract net.minecraft.world.attribute.EnvironmentAttributeSystem environmentAttributes();
public net.minecraft.world.attribute.EnvironmentAttributeReader environmentAttributes();
```

## net.minecraft.world.level.Level$ExplosionInteraction
```
public final class net.minecraft.world.level.Level$ExplosionInteraction extends java.lang.Enum<net.minecraft.world.level.Level$ExplosionInteraction> implements net.minecraft.util.StringRepresentable {
public static final net.minecraft.world.level.Level$ExplosionInteraction NONE;
public static final net.minecraft.world.level.Level$ExplosionInteraction BLOCK;
public static final net.minecraft.world.level.Level$ExplosionInteraction MOB;
public static final net.minecraft.world.level.Level$ExplosionInteraction TNT;
public static final net.minecraft.world.level.Level$ExplosionInteraction TRIGGER;
public static final com.mojang.serialization.Codec<net.minecraft.world.level.Level$ExplosionInteraction> CODEC;
public static net.minecraft.world.level.Level$ExplosionInteraction[] values();
public static net.minecraft.world.level.Level$ExplosionInteraction valueOf(java.lang.String);
public java.lang.String getSerializedName();
}
```

## net.minecraft.server.level.ServerLevel
```
public <T extends net.minecraft.world.entity.Entity> java.util.List<? extends T> getEntities(net.minecraft.world.level.entity.EntityTypeTest<net.minecraft.world.entity.Entity, T>, java.util.function.Predicate<? super T>);
public <T extends net.minecraft.world.entity.Entity> void getEntities(net.minecraft.world.level.entity.EntityTypeTest<net.minecraft.world.entity.Entity, T>, java.util.function.Predicate<? super T>, java.util.List<? super T>);
public <T extends net.minecraft.world.entity.Entity> void getEntities(net.minecraft.world.level.entity.EntityTypeTest<net.minecraft.world.entity.Entity, T>, java.util.function.Predicate<? super T>, java.util.List<? super T>, int);
public java.util.List<net.minecraft.server.level.ServerPlayer> getPlayers(java.util.function.Predicate<? super net.minecraft.server.level.ServerPlayer>);
public java.util.List<net.minecraft.server.level.ServerPlayer> getPlayers(java.util.function.Predicate<? super net.minecraft.server.level.ServerPlayer>, int);
public boolean addFreshEntity(net.minecraft.world.entity.Entity);
public net.minecraft.server.MinecraftServer getServer();
public <T extends net.minecraft.core.particles.ParticleOptions> int sendParticles(T, double, double, double, int, double, double, double, double);
public <T extends net.minecraft.core.particles.ParticleOptions> int sendParticles(T, double, double, double, int, double, double, double, double, net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket$RandomizationType);
public <T extends net.minecraft.core.particles.ParticleOptions> int sendParticles(T, double, double, double, int, double, double, double, double, double, double);
public <T extends net.minecraft.core.particles.ParticleOptions> int sendParticles(T, double, double, double, int, double, double, double, double, double, double, net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket$RandomizationType);
public <T extends net.minecraft.core.particles.ParticleOptions> int sendParticles(T, boolean, boolean, double, double, double, int, double, double, double, double);
public <T extends net.minecraft.core.particles.ParticleOptions> int sendParticles(T, boolean, boolean, double, double, double, int, double, double, double, double, net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket$RandomizationType);
public <T extends net.minecraft.core.particles.ParticleOptions> int sendParticles(T, boolean, boolean, double, double, double, int, double, double, double, double, double, double, net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket$RandomizationType);
public <T extends net.minecraft.core.particles.ParticleOptions> boolean sendParticles(net.minecraft.server.level.ServerPlayer, T, boolean, boolean, double, double, double, int, double, double, double, double);
public final boolean sendParticles(net.minecraft.server.level.ServerPlayer, boolean, double, double, double, net.minecraft.network.protocol.Packet<?>);
public net.minecraft.world.entity.Entity getEntity(int);
public net.minecraft.world.level.storage.SavedDataStorage getDataStorage();
public net.minecraft.world.level.storage.LevelData$RespawnData getRespawnData();
public java.util.List<net.minecraft.server.level.ServerPlayer> players();
public java.lang.Iterable<net.minecraft.world.entity.Entity> getAllEntities();
protected net.minecraft.world.level.entity.LevelEntityGetter<net.minecraft.world.entity.Entity> getEntities();
```

## net.minecraft.world.level.BlockGetter
```
public default net.minecraft.world.phys.BlockHitResult isBlockInLine(net.minecraft.world.level.ClipBlockStateContext);
public default net.minecraft.world.phys.BlockHitResult clip(net.minecraft.world.level.ClipContext);
public default net.minecraft.world.phys.BlockHitResult clipWithInteractionOverride(net.minecraft.world.phys.Vec3, net.minecraft.world.phys.Vec3, net.minecraft.core.BlockPos, net.minecraft.world.phys.shapes.VoxelShape, net.minecraft.world.level.block.state.BlockState);
public static <T, C> T traverseBlocks(net.minecraft.world.phys.Vec3, net.minecraft.world.phys.Vec3, C, java.util.function.BiFunction<C, net.minecraft.core.BlockPos, T>, java.util.function.Function<C, T>);
```

## net.minecraft.world.level.ClipContext
```
public class net.minecraft.world.level.ClipContext {
public net.minecraft.world.level.ClipContext(net.minecraft.world.phys.Vec3, net.minecraft.world.phys.Vec3, net.minecraft.world.level.ClipContext$Block, net.minecraft.world.level.ClipContext$Fluid, net.minecraft.world.entity.Entity);
public net.minecraft.world.level.ClipContext(net.minecraft.world.phys.Vec3, net.minecraft.world.phys.Vec3, net.minecraft.world.level.ClipContext$Block, net.minecraft.world.level.ClipContext$Fluid, net.minecraft.world.phys.shapes.CollisionContext);
public net.minecraft.world.phys.Vec3 getTo();
public net.minecraft.world.phys.Vec3 getFrom();
public net.minecraft.world.phys.shapes.VoxelShape getBlockShape(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos);
public net.minecraft.world.phys.shapes.VoxelShape getFluidShape(net.minecraft.world.level.material.FluidState, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos);
}
```

## net.minecraft.world.level.ClipContext$Block
```
public final class net.minecraft.world.level.ClipContext$Block extends java.lang.Enum<net.minecraft.world.level.ClipContext$Block> implements net.minecraft.world.level.ClipContext$ShapeGetter {
public static final net.minecraft.world.level.ClipContext$Block COLLIDER;
public static final net.minecraft.world.level.ClipContext$Block OUTLINE;
public static final net.minecraft.world.level.ClipContext$Block VISUAL;
public static net.minecraft.world.level.ClipContext$Block[] values();
public static net.minecraft.world.level.ClipContext$Block valueOf(java.lang.String);
public net.minecraft.world.phys.shapes.VoxelShape get(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos, net.minecraft.world.phys.shapes.CollisionContext);
}
```

## net.minecraft.world.level.ClipContext$Fluid
```
public final class net.minecraft.world.level.ClipContext$Fluid extends java.lang.Enum<net.minecraft.world.level.ClipContext$Fluid> {
public static final net.minecraft.world.level.ClipContext$Fluid NONE;
public static final net.minecraft.world.level.ClipContext$Fluid SOURCE_ONLY;
public static final net.minecraft.world.level.ClipContext$Fluid ANY;
public static final net.minecraft.world.level.ClipContext$Fluid WATER;
public static net.minecraft.world.level.ClipContext$Fluid[] values();
public static net.minecraft.world.level.ClipContext$Fluid valueOf(java.lang.String);
public boolean canPick(net.minecraft.world.level.material.FluidState);
}
```

## net.minecraft.world.entity.projectile.ProjectileUtil
```
public static net.minecraft.world.phys.HitResult getHitResultOnMoveVector(net.minecraft.world.entity.Entity, java.util.function.Predicate<net.minecraft.world.entity.Entity>);
public static net.minecraft.world.phys.HitResult getHitResultOnMoveVector(net.minecraft.world.entity.Entity, java.util.function.Predicate<net.minecraft.world.entity.Entity>, net.minecraft.world.level.ClipContext$Block);
public static net.minecraft.world.phys.HitResult getHitResultOnViewVector(net.minecraft.world.entity.Entity, java.util.function.Predicate<net.minecraft.world.entity.Entity>, double);
public static net.minecraft.world.phys.EntityHitResult getEntityHitResult(net.minecraft.world.entity.Entity, net.minecraft.world.phys.Vec3, net.minecraft.world.phys.Vec3, net.minecraft.world.phys.AABB, java.util.function.Predicate<net.minecraft.world.entity.Entity>, double);
public static net.minecraft.world.phys.EntityHitResult getEntityHitResult(net.minecraft.world.level.Level, net.minecraft.world.entity.projectile.Projectile, net.minecraft.world.phys.Vec3, net.minecraft.world.phys.Vec3, net.minecraft.world.phys.AABB, java.util.function.Predicate<net.minecraft.world.entity.Entity>);
public static net.minecraft.world.phys.EntityHitResult getEntityHitResult(net.minecraft.world.level.Level, net.minecraft.world.entity.Entity, net.minecraft.world.phys.Vec3, net.minecraft.world.phys.Vec3, net.minecraft.world.phys.AABB, java.util.function.Predicate<net.minecraft.world.entity.Entity>, float);
```

## net.minecraft.world.phys.EntityHitResult
```
public class net.minecraft.world.phys.EntityHitResult extends net.minecraft.world.phys.HitResult {
public net.minecraft.world.phys.EntityHitResult(net.minecraft.world.entity.Entity);
public net.minecraft.world.phys.EntityHitResult(net.minecraft.world.entity.Entity, net.minecraft.world.phys.Vec3);
public net.minecraft.world.entity.Entity getEntity();
public net.minecraft.world.phys.HitResult$Type getType();
}
```

## net.minecraft.world.phys.AABB
```
public net.minecraft.world.phys.AABB(double, double, double, double, double, double);
public net.minecraft.world.phys.AABB(net.minecraft.core.BlockPos);
public net.minecraft.world.phys.AABB(net.minecraft.world.phys.Vec3, net.minecraft.world.phys.Vec3);
public net.minecraft.world.phys.AABB expandTowards(net.minecraft.world.phys.Vec3);
public net.minecraft.world.phys.AABB expandTowards(double, double, double);
public net.minecraft.world.phys.AABB inflate(double, double, double);
public net.minecraft.world.phys.AABB inflate(double);
public net.minecraft.world.phys.AABB minmax(net.minecraft.world.phys.AABB);
public net.minecraft.world.phys.AABB move(double, double, double);
public net.minecraft.world.phys.AABB move(net.minecraft.core.BlockPos);
public net.minecraft.world.phys.AABB move(net.minecraft.world.phys.Vec3);
public net.minecraft.world.phys.AABB move(org.joml.Vector3f);
public boolean intersects(net.minecraft.world.phys.AABB);
public boolean intersects(double, double, double, double, double, double);
public boolean intersects(net.minecraft.world.phys.Vec3, net.minecraft.world.phys.Vec3);
public boolean intersects(net.minecraft.core.BlockPos);
public boolean contains(net.minecraft.world.phys.Vec3);
public boolean contains(double, double, double);
public double getSize();
public net.minecraft.world.phys.AABB deflate(double, double, double);
public net.minecraft.world.phys.AABB deflate(double);
public java.util.Optional<net.minecraft.world.phys.Vec3> clip(net.minecraft.world.phys.Vec3, net.minecraft.world.phys.Vec3);
public static java.util.Optional<net.minecraft.world.phys.Vec3> clip(double, double, double, double, double, double, net.minecraft.world.phys.Vec3, net.minecraft.world.phys.Vec3);
public static net.minecraft.world.phys.BlockHitResult clip(java.lang.Iterable<net.minecraft.world.phys.AABB>, net.minecraft.world.phys.Vec3, net.minecraft.world.phys.Vec3, net.minecraft.core.BlockPos);
public net.minecraft.world.phys.Vec3 getCenter();
public static net.minecraft.world.phys.AABB ofSize(net.minecraft.world.phys.Vec3, double, double, double);
```

## net.minecraft.world.level.block.state.BlockBehaviour
```
protected net.minecraft.world.level.block.state.BlockState updateShape(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.LevelReader, net.minecraft.world.level.ScheduledTickAccess, net.minecraft.core.BlockPos, net.minecraft.core.Direction, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.util.RandomSource);
protected boolean skipRendering(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.block.state.BlockState, net.minecraft.core.Direction);
protected void neighborChanged(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.world.level.block.Block, net.minecraft.world.level.redstone.Orientation, boolean);
protected void onPlace(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, boolean);
protected void affectNeighborsAfterRemoval(net.minecraft.world.level.block.state.BlockState, net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos, boolean);
protected net.minecraft.world.InteractionResult useWithoutItem(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.world.entity.player.Player, net.minecraft.world.phys.BlockHitResult);
protected net.minecraft.world.InteractionResult useItemOn(net.minecraft.world.item.ItemStack, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.world.entity.player.Player, net.minecraft.world.InteractionHand, net.minecraft.world.phys.BlockHitResult);
protected net.minecraft.world.level.block.RenderShape getRenderShape(net.minecraft.world.level.block.state.BlockState);
protected boolean canBeReplaced(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.item.context.BlockPlaceContext);
protected boolean canBeReplaced(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.material.Fluid);
protected java.util.List<net.minecraft.world.item.ItemStack> getDrops(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.storage.loot.LootParams$Builder);
protected net.minecraft.world.phys.shapes.VoxelShape getInteractionShape(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos);
protected boolean canSurvive(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.LevelReader, net.minecraft.core.BlockPos);
protected float getShadeBrightness(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos);
protected net.minecraft.world.phys.shapes.VoxelShape getShape(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos, net.minecraft.world.phys.shapes.CollisionContext);
protected net.minecraft.world.phys.shapes.VoxelShape getCollisionShape(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos, net.minecraft.world.phys.shapes.CollisionContext);
protected net.minecraft.world.phys.shapes.VoxelShape getVisualShape(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos, net.minecraft.world.phys.shapes.CollisionContext);
protected void randomTick(net.minecraft.world.level.block.state.BlockState, net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos, net.minecraft.util.RandomSource);
protected void tick(net.minecraft.world.level.block.state.BlockState, net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos, net.minecraft.util.RandomSource);
protected float getDestroyProgress(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.entity.player.Player, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos);
protected boolean isSignalSource(net.minecraft.world.level.block.state.BlockState);
protected int getSignal(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos, net.minecraft.core.Direction);
protected void entityInside(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.world.entity.Entity, net.minecraft.world.entity.InsideBlockEffectApplier, boolean);
protected int getDirectSignal(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos, net.minecraft.core.Direction);
protected boolean propagatesSkylightDown(net.minecraft.world.level.block.state.BlockState);
```

## net.minecraft.world.level.block.state.BlockBehaviour$Properties
```
public net.minecraft.world.level.block.state.BlockBehaviour$Properties mapColor(net.minecraft.world.level.material.MapColor);
public net.minecraft.world.level.block.state.BlockBehaviour$Properties mapColor(java.util.function.Function<net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.material.MapColor>);
public net.minecraft.world.level.block.state.BlockBehaviour$Properties noCollision();
public net.minecraft.world.level.block.state.BlockBehaviour$Properties noOcclusion();
public net.minecraft.world.level.block.state.BlockBehaviour$Properties sound(net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet>);
public net.minecraft.world.level.block.state.BlockBehaviour$Properties lightLevel(java.util.function.ToIntFunction<net.minecraft.world.level.block.state.BlockState>);
public net.minecraft.world.level.block.state.BlockBehaviour$Properties strength(float, float);
public net.minecraft.world.level.block.state.BlockBehaviour$Properties instabreak();
public net.minecraft.world.level.block.state.BlockBehaviour$Properties strength(float);
public net.minecraft.world.level.block.state.BlockBehaviour$Properties dynamicShape();
public net.minecraft.world.level.block.state.BlockBehaviour$Properties noLootTable();
public net.minecraft.world.level.block.state.BlockBehaviour$Properties overrideLootTable(java.util.Optional<net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable>>);
public net.minecraft.world.level.block.state.BlockBehaviour$Properties pushReaction(net.minecraft.world.level.material.PushReaction);
public net.minecraft.world.level.block.state.BlockBehaviour$Properties air();
public net.minecraft.world.level.block.state.BlockBehaviour$Properties isRedstoneConductor(net.minecraft.world.level.block.state.BlockBehaviour$StatePredicate);
public net.minecraft.world.level.block.state.BlockBehaviour$Properties isSuffocating(net.minecraft.world.level.block.state.BlockBehaviour$StatePredicate);
public net.minecraft.world.level.block.state.BlockBehaviour$Properties isViewBlocking(net.minecraft.world.level.block.state.BlockBehaviour$StateArgumentPredicate<net.minecraft.world.phys.AABB>);
public net.minecraft.world.level.block.state.BlockBehaviour$Properties requiresCorrectToolForDrops();
public net.minecraft.world.level.block.state.BlockBehaviour$Properties destroyTime(float);
public net.minecraft.world.level.block.state.BlockBehaviour$Properties explosionResistance(float);
public net.minecraft.world.level.block.state.BlockBehaviour$Properties noTerrainParticles();
public net.minecraft.world.level.block.state.BlockBehaviour$Properties replaceable();
```

## net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase
```
public boolean isSolid();
public boolean isAir();
public boolean liquid();
public boolean isRedstoneConductor(net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos);
public boolean isSignalSource();
public int getSignal(net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos, net.minecraft.core.Direction);
public int getDirectSignal(net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos, net.minecraft.core.Direction);
public boolean isSolidRender();
public boolean canOcclude();
public net.minecraft.world.phys.shapes.VoxelShape getCollisionShape(net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos);
public net.minecraft.world.phys.shapes.VoxelShape getCollisionShape(net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos, net.minecraft.world.phys.shapes.CollisionContext);
public boolean canBeReplaced(net.minecraft.world.item.context.BlockPlaceContext);
public boolean canBeReplaced(net.minecraft.world.level.material.Fluid);
public boolean canBeReplaced();
public boolean is(net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block>, java.util.function.Predicate<net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase>);
public net.minecraft.world.level.material.FluidState getFluidState();
public boolean isFaceSturdy(net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos, net.minecraft.core.Direction);
public boolean isFaceSturdy(net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos, net.minecraft.core.Direction, net.minecraft.world.level.block.SupportType);
public boolean isCollisionShapeFullBlock(net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos);
```

## net.minecraft.world.level.block.Block
```
public static net.minecraft.world.phys.shapes.VoxelShape box(double, double, double, double, double, double);
public static void dropResources(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.Level, net.minecraft.core.BlockPos);
public static void dropResources(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.LevelAccessor, net.minecraft.core.BlockPos, net.minecraft.world.level.block.entity.BlockEntity);
public static void dropResources(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.world.level.block.entity.BlockEntity, net.minecraft.world.entity.Entity, net.minecraft.world.item.ItemStack);
public static void popResource(net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.world.item.ItemStack);
public static void popResourceFromFace(net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.core.Direction, net.minecraft.world.item.ItemStack);
public void stepOn(net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.entity.Entity);
public net.minecraft.world.level.block.state.BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext);
public void setPlacedBy(net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.entity.LivingEntity, net.minecraft.world.item.ItemStack);
public void fallOn(net.minecraft.world.level.Level, net.minecraft.world.level.block.state.BlockState, net.minecraft.core.BlockPos, net.minecraft.world.entity.Entity, double);
public void spawnDestroyParticles(net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState);
public net.minecraft.world.level.block.state.BlockState playerWillDestroy(net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.entity.player.Player);
protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition$Builder<net.minecraft.world.level.block.Block, net.minecraft.world.level.block.state.BlockState>);
protected final void registerDefaultState(net.minecraft.world.level.block.state.BlockState);
public final net.minecraft.world.level.block.state.BlockState defaultBlockState();
```

## net.minecraft.world.entity.InsideBlockEffectApplier
```
public interface net.minecraft.world.entity.InsideBlockEffectApplier {
public static final net.minecraft.world.entity.InsideBlockEffectApplier NOOP;
public abstract void apply(net.minecraft.world.entity.InsideBlockEffectType);
public abstract void runBefore(net.minecraft.world.entity.InsideBlockEffectType, java.util.function.Consumer<net.minecraft.world.entity.Entity>);
public abstract void runAfter(net.minecraft.world.entity.InsideBlockEffectType, java.util.function.Consumer<net.minecraft.world.entity.Entity>);
}
```

## net.minecraft.world.level.redstone.Orientation
```
public net.minecraft.core.Direction getFront();
public net.minecraft.core.Direction getUp();
public net.minecraft.core.Direction getSide();
public net.minecraft.world.level.redstone.Orientation$SideBias getSideBias();
public java.util.List<net.minecraft.core.Direction> getDirections();
```

## net.minecraft.world.level.block.Blocks
```
public static final net.minecraft.world.level.block.Block BEDROCK;
public static final net.minecraft.world.level.block.Block GLASS;
public static final net.minecraft.world.level.block.Block SHORT_GRASS;
public static final net.minecraft.world.level.block.Block FERN;
public static final net.minecraft.world.level.block.Block MOVING_PISTON;
public static final net.minecraft.world.level.block.Block TNT;
public static final net.minecraft.world.level.block.Block FIRE;
public static final net.minecraft.world.level.block.Block SOUL_FIRE;
public static final net.minecraft.world.level.block.Block SNOW;
public static final net.minecraft.world.level.block.Block GLOWSTONE;
public static final net.minecraft.world.level.block.Block CAKE;
public static final net.minecraft.world.level.block.ColorCollection<net.minecraft.world.level.block.Block> STAINED_GLASS;
public static final net.minecraft.world.level.block.Block VINE;
public static final net.minecraft.world.level.block.Block POTTED_FERN;
public static final net.minecraft.world.level.block.Block TALL_GRASS;
public static final net.minecraft.world.level.block.Block LARGE_FERN;
public static final net.minecraft.world.level.block.Block CAMPFIRE;
public static final net.minecraft.world.level.block.Block SOUL_CAMPFIRE;
public static final net.minecraft.world.level.block.Block WEEPING_VINES;
public static final net.minecraft.world.level.block.Block WEEPING_VINES_PLANT;
public static final net.minecraft.world.level.block.Block TWISTING_VINES;
public static final net.minecraft.world.level.block.Block TWISTING_VINES_PLANT;
public static final net.minecraft.world.level.block.Block CANDLE_CAKE;
public static final net.minecraft.world.level.block.ColorCollection<net.minecraft.world.level.block.Block> DYED_CANDLE_CAKE;
public static final net.minecraft.world.level.block.Block TINTED_GLASS;
public static final net.minecraft.world.level.block.Block POWDER_SNOW;
public static final net.minecraft.world.level.block.Block CAVE_VINES;
public static final net.minecraft.world.level.block.Block CAVE_VINES_PLANT;
```

## net.minecraft.world.item.Item
```
public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext);
public net.minecraft.world.InteractionResult use(net.minecraft.world.level.Level, net.minecraft.world.entity.player.Player, net.minecraft.world.InteractionHand);
public net.minecraft.world.InteractionResult interactLivingEntity(net.minecraft.world.item.ItemStack, net.minecraft.world.entity.player.Player, net.minecraft.world.entity.LivingEntity, net.minecraft.world.InteractionHand);
public void inventoryTick(net.minecraft.world.item.ItemStack, net.minecraft.server.level.ServerLevel, net.minecraft.world.entity.Entity, net.minecraft.world.entity.EquipmentSlot);
public void appendHoverText(net.minecraft.world.item.ItemStack, net.minecraft.world.item.Item$TooltipContext, net.minecraft.world.item.component.TooltipDisplay, java.util.function.Consumer<net.minecraft.network.chat.Component>, net.minecraft.world.item.TooltipFlag);
public net.minecraft.network.chat.Component getName(net.minecraft.world.item.ItemStack);
public boolean useOnRelease(net.minecraft.world.item.ItemStack);
public net.minecraft.world.item.ItemStack getDefaultInstance();
```

## net.minecraft.world.item.Item$Properties
```
public net.minecraft.world.item.Item$Properties stacksTo(int);
public net.minecraft.world.item.Item$Properties rarity(net.minecraft.world.item.Rarity);
public net.minecraft.world.item.Item$Properties fireResistant();
public net.minecraft.world.item.Item$Properties jukeboxPlayable(net.minecraft.resources.ResourceKey<net.minecraft.world.item.JukeboxSong>);
public net.minecraft.world.item.Item$Properties equippable(net.minecraft.world.entity.EquipmentSlot);
public net.minecraft.world.item.Item$Properties equippableUnswappable(net.minecraft.world.entity.EquipmentSlot);
public net.minecraft.world.item.Item$Properties humanoidArmor(net.minecraft.world.item.equipment.ArmorMaterial, net.minecraft.world.item.equipment.ArmorType);
public net.minecraft.world.item.Item$Properties overrideDescription(java.lang.String);
public net.minecraft.world.item.Item$Properties useItemDescriptionPrefix();
public <T> net.minecraft.world.item.Item$Properties component(net.minecraft.core.component.DataComponentType<T>, T);
```

## net.minecraft.world.item.JukeboxSong
```
public final class net.minecraft.world.item.JukeboxSong extends java.lang.Record {
public static final com.mojang.serialization.Codec<net.minecraft.world.item.JukeboxSong> DIRECT_CODEC;
public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, net.minecraft.world.item.JukeboxSong> DIRECT_STREAM_CODEC;
public static final com.mojang.serialization.Codec<net.minecraft.core.Holder<net.minecraft.world.item.JukeboxSong>> CODEC;
public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, net.minecraft.core.Holder<net.minecraft.world.item.JukeboxSong>> STREAM_CODEC;
public net.minecraft.world.item.JukeboxSong(net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent>, net.minecraft.network.chat.Component, float, int);
public int lengthInTicks();
public boolean hasFinished(long);
public static java.util.Optional<net.minecraft.core.Holder<net.minecraft.world.item.JukeboxSong>> fromStack(net.minecraft.world.item.ItemStack);
public final java.lang.String toString();
public final int hashCode();
public final boolean equals(java.lang.Object);
public net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> soundEvent();
public net.minecraft.network.chat.Component description();
public float lengthInSeconds();
public int comparatorOutput();
}
```

## net.minecraft.world.item.JukeboxPlayable
```
public final class net.minecraft.world.item.JukeboxPlayable extends java.lang.Record implements net.minecraft.world.item.component.TooltipProvider {
public static final com.mojang.serialization.Codec<net.minecraft.world.item.JukeboxPlayable> CODEC;
public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, net.minecraft.world.item.JukeboxPlayable> STREAM_CODEC;
public net.minecraft.world.item.JukeboxPlayable(net.minecraft.core.Holder<net.minecraft.world.item.JukeboxSong>);
public void addToTooltip(net.minecraft.world.item.Item$TooltipContext, java.util.function.Consumer<net.minecraft.network.chat.Component>, net.minecraft.world.item.TooltipFlag, net.minecraft.core.component.DataComponentGetter);
public static net.minecraft.world.InteractionResult tryInsertIntoJukebox(net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.world.item.ItemStack, net.minecraft.world.entity.player.Player);
public final java.lang.String toString();
public final int hashCode();
public final boolean equals(java.lang.Object);
public net.minecraft.core.Holder<net.minecraft.world.item.JukeboxSong> song();
}
```

## net.minecraft.world.item.JukeboxSongs
```
public static final net.minecraft.resources.ResourceKey<net.minecraft.world.item.JukeboxSong> CAT;
public static void bootstrap(net.minecraft.data.worldgen.BootstrapContext<net.minecraft.world.item.JukeboxSong>);
```

## net.minecraft.world.item.equipment.Equippable
```
public static net.minecraft.world.item.equipment.Equippable$Builder builder(net.minecraft.world.entity.EquipmentSlot);
public net.minecraft.world.entity.EquipmentSlot slot();
public java.util.Optional<net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent>> equipSound();
public java.util.Optional<net.minecraft.resources.ResourceKey<net.minecraft.world.item.equipment.EquipmentAsset>> assetId();
```

## net.minecraft.world.item.equipment.Equippable$Builder
```
public class net.minecraft.world.item.equipment.Equippable$Builder {
public net.minecraft.world.item.equipment.Equippable$Builder setEquipSound(net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent>);
public net.minecraft.world.item.equipment.Equippable$Builder noEquidSound();
public net.minecraft.world.item.equipment.Equippable$Builder setAsset(net.minecraft.resources.ResourceKey<net.minecraft.world.item.equipment.EquipmentAsset>);
public net.minecraft.world.item.equipment.Equippable$Builder setCameraOverlay(net.minecraft.resources.Identifier);
public net.minecraft.world.item.equipment.Equippable$Builder setAllowedEntities(net.minecraft.world.entity.EntityType<?>...);
public net.minecraft.world.item.equipment.Equippable$Builder setAllowedEntities(net.minecraft.core.HolderSet<net.minecraft.world.entity.EntityType<?>>);
public net.minecraft.world.item.equipment.Equippable$Builder setDispensable(boolean);
public net.minecraft.world.item.equipment.Equippable$Builder setSwappable(boolean);
public net.minecraft.world.item.equipment.Equippable$Builder setDamageOnHurt(boolean);
public net.minecraft.world.item.equipment.Equippable$Builder setEquipOnInteract(boolean);
public net.minecraft.world.item.equipment.Equippable$Builder setCanBeSheared(boolean);
public net.minecraft.world.item.equipment.Equippable$Builder setShearingSound(net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent>);
public net.minecraft.world.item.equipment.Equippable$Builder noShearingSound();
public net.minecraft.world.item.equipment.Equippable build();
}
```

## net.minecraft.world.entity.player.Player
```
public int experienceLevel;
public int totalExperience;
public float experienceProgress;
public net.minecraft.world.entity.player.Inventory getInventory();
public net.minecraft.world.entity.player.Abilities getAbilities();
public net.minecraft.world.food.FoodData getFoodData();
public boolean addItem(net.minecraft.world.item.ItemStack);
public boolean isSpectator();
public boolean isCreative();
public double blockInteractionRange();
public double entityInteractionRange();
```

## net.minecraft.world.entity.player.Inventory
```
public int getSelectedSlot();
public net.minecraft.world.item.ItemStack getSelectedItem();
public net.minecraft.world.item.ItemStack setSelectedItem(net.minecraft.world.item.ItemStack);
public net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> getNonEquipmentItems();
public boolean add(net.minecraft.world.item.ItemStack);
public boolean add(int, net.minecraft.world.item.ItemStack);
public void placeItemBackInInventory(net.minecraft.world.item.ItemStack, net.minecraft.util.Prediction);
public void placeItemBackInInventory(net.minecraft.world.item.ItemStack, boolean, net.minecraft.util.Prediction);
public net.minecraft.world.item.ItemStack removeItem(int, int);
public void removeItem(net.minecraft.world.item.ItemStack);
public net.minecraft.world.item.ItemStack removeItemNoUpdate(int);
public void setItem(int, net.minecraft.world.item.ItemStack);
public void save(net.minecraft.world.level.storage.ValueOutput$TypedOutputList<net.minecraft.world.ItemStackWithSlot>);
public void load(net.minecraft.world.level.storage.ValueInput$TypedInputList<net.minecraft.world.ItemStackWithSlot>);
public int getContainerSize();
public net.minecraft.world.item.ItemStack getItem(int);
public void dropAll();
public boolean contains(net.minecraft.world.item.ItemStack);
public boolean contains(net.minecraft.tags.TagKey<net.minecraft.world.item.Item>);
public boolean contains(java.util.function.Predicate<net.minecraft.world.item.ItemStack>);
public void replaceWith(net.minecraft.world.entity.player.Inventory);
public void clearContent();
```

## net.minecraft.server.level.ServerPlayer
```
public net.minecraft.server.network.ServerGamePacketListenerImpl connection;
public final net.minecraft.server.level.ServerPlayerGameMode gameMode;
public void setExperiencePoints(int);
public void setExperienceLevels(int);
public void giveExperienceLevels(int);
public void die(net.minecraft.world.damagesource.DamageSource);
public boolean hurtServer(net.minecraft.server.level.ServerLevel, net.minecraft.world.damagesource.DamageSource, float);
public java.util.OptionalInt openMenu(net.minecraft.world.MenuProvider);
public void closeContainer();
public void giveExperiencePoints(int);
public void lookAt(net.minecraft.commands.arguments.EntityAnchorArgument$Anchor, net.minecraft.world.phys.Vec3);
public void lookAt(net.minecraft.commands.arguments.EntityAnchorArgument$Anchor, net.minecraft.world.entity.Entity, net.minecraft.commands.arguments.EntityAnchorArgument$Anchor);
public void restoreFrom(net.minecraft.server.level.ServerPlayer, boolean);
public void teleportTo(double, double, double);
public boolean teleportTo(net.minecraft.server.level.ServerLevel, double, double, double, java.util.Set<net.minecraft.world.entity.Relative>, float, float, boolean);
public void snapTo(double, double, double);
public net.minecraft.server.level.ServerLevel level();
public boolean setGameMode(net.minecraft.world.level.GameType);
public net.minecraft.world.level.GameType gameMode();
public void sendSystemMessage(net.minecraft.network.chat.Component);
public void sendSystemMessage(net.minecraft.network.chat.Component, boolean);
public void setCamera(net.minecraft.world.entity.Entity);
public net.minecraft.server.level.ServerPlayer$RespawnConfig getRespawnConfig();
public void setRespawnPosition(net.minecraft.server.level.ServerPlayer$RespawnConfig, boolean);
public net.minecraft.world.level.Level level();
```

## net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents
```
public final class net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents {
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents$CopyFrom> COPY_FROM;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents$AfterRespawn> AFTER_RESPAWN;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents$Join> JOIN;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents$Leave> LEAVE;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents$AllowDeath> ALLOW_DEATH;
}
```

## net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents$AfterRespawn
```
public interface net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents$AfterRespawn {
public abstract void afterRespawn(net.minecraft.server.level.ServerPlayer, net.minecraft.server.level.ServerPlayer, boolean);
}
```

## net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents$CopyFrom
```
public interface net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents$CopyFrom {
public abstract void copyFromPlayer(net.minecraft.server.level.ServerPlayer, net.minecraft.server.level.ServerPlayer, boolean);
}
```

## net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents
```
public final class net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents {
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents$AllowDamage> ALLOW_DAMAGE;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents$AfterDamage> AFTER_DAMAGE;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents$AllowDeath> ALLOW_DEATH;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents$AfterDeath> AFTER_DEATH;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents$MobConversion> MOB_CONVERSION;
}
```

## net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents$AfterDeath
```
public interface net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents$AfterDeath {
public abstract void afterDeath(net.minecraft.world.entity.LivingEntity, net.minecraft.world.damagesource.DamageSource);
}
```

## net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents$AllowDeath
```
public interface net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents$AllowDeath {
public abstract boolean allowDeath(net.minecraft.world.entity.LivingEntity, net.minecraft.world.damagesource.DamageSource, float);
}
```

## net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents
```
public final class net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents {
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents$AfterEntityChange> AFTER_ENTITY_CHANGE_LEVEL;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents$AfterPlayerChange> AFTER_PLAYER_CHANGE_LEVEL;
}
```

## net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents$AfterPlayerChange
```
public interface net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents$AfterPlayerChange {
public abstract void afterChangeLevel(net.minecraft.server.level.ServerPlayer, net.minecraft.server.level.ServerLevel, net.minecraft.server.level.ServerLevel);
}
```

## net.fabricmc.fabric.api.event.player.UseEntityCallback
```
public interface net.fabricmc.fabric.api.event.player.UseEntityCallback {
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.event.player.UseEntityCallback> EVENT;
public abstract net.minecraft.world.InteractionResult interact(net.minecraft.world.entity.player.Player, net.minecraft.world.level.Level, net.minecraft.world.InteractionHand, net.minecraft.world.entity.Entity, net.minecraft.world.phys.EntityHitResult);
}
```

## net.fabricmc.fabric.api.event.player.AttackEntityCallback
```
public interface net.fabricmc.fabric.api.event.player.AttackEntityCallback {
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.event.player.AttackEntityCallback> EVENT;
public abstract net.minecraft.world.InteractionResult interact(net.minecraft.world.entity.player.Player, net.minecraft.world.level.Level, net.minecraft.world.InteractionHand, net.minecraft.world.entity.Entity, net.minecraft.world.phys.EntityHitResult);
}
```

## net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
```
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents$Join> JOIN;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents$Disconnect> DISCONNECT;
```

## net.minecraft.world.attribute.EnvironmentAttributes
```
public static final net.minecraft.world.attribute.EnvironmentAttribute<java.lang.Float> SUN_ANGLE;
public static final net.minecraft.world.attribute.EnvironmentAttribute<java.lang.Float> MOON_ANGLE;
public static final net.minecraft.world.attribute.EnvironmentAttribute<net.minecraft.world.level.MoonPhase> MOON_PHASE;
```

## net.minecraft.world.attribute.EnvironmentAttributeReader
```
public interface net.minecraft.world.attribute.EnvironmentAttributeReader {
public static final net.minecraft.world.attribute.EnvironmentAttributeReader EMPTY;
public abstract <Value> Value getDimensionValue(net.minecraft.world.attribute.EnvironmentAttribute<Value>);
public default <Value> Value getValue(net.minecraft.world.attribute.EnvironmentAttribute<Value>, net.minecraft.core.BlockPos);
public default <Value> Value getValue(net.minecraft.world.attribute.EnvironmentAttribute<Value>, net.minecraft.world.phys.Vec3);
public abstract <Value> Value getValue(net.minecraft.world.attribute.EnvironmentAttribute<Value>, net.minecraft.world.phys.Vec3, net.minecraft.world.attribute.SpatialAttributeInterpolator);
public default <Value> Value getValue(net.minecraft.world.level.storage.loot.LootContext, net.minecraft.world.attribute.EnvironmentAttribute<Value>);
}
```

## net.minecraft.world.clock.ClockManager
```
public interface net.minecraft.world.clock.ClockManager {
public abstract net.minecraft.world.clock.ClockInstance getInstance(net.minecraft.core.Holder<net.minecraft.world.clock.WorldClock>);
}
```

## net.minecraft.world.clock.ClockTimeMarkers
```
public interface net.minecraft.world.clock.ClockTimeMarkers {
public static final net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<net.minecraft.world.clock.ClockTimeMarker>> ROOT_ID;
public static final net.minecraft.resources.ResourceKey<net.minecraft.world.clock.ClockTimeMarker> DAY;
public static final net.minecraft.resources.ResourceKey<net.minecraft.world.clock.ClockTimeMarker> NOON;
public static final net.minecraft.resources.ResourceKey<net.minecraft.world.clock.ClockTimeMarker> NIGHT;
public static final net.minecraft.resources.ResourceKey<net.minecraft.world.clock.ClockTimeMarker> MIDNIGHT;
public static final net.minecraft.resources.ResourceKey<net.minecraft.world.clock.ClockTimeMarker> WAKE_UP_FROM_SLEEP;
public static final net.minecraft.resources.ResourceKey<net.minecraft.world.clock.ClockTimeMarker> ROLL_VILLAGE_SIEGE;
public static net.minecraft.resources.ResourceKey<net.minecraft.world.clock.ClockTimeMarker> createKey(java.lang.String);
}
```

## net.minecraft.core.particles.ParticleTypes
```
public static final net.minecraft.core.particles.SimpleParticleType BUBBLE;
public static final net.minecraft.core.particles.ParticleType<net.minecraft.core.particles.GeyserBaseParticleOptions> GEYSER_POOF;
public static final net.minecraft.core.particles.SimpleParticleType CRIT;
public static final net.minecraft.core.particles.SimpleParticleType END_ROD;
public static final net.minecraft.core.particles.SimpleParticleType EXPLOSION;
public static final net.minecraft.core.particles.SimpleParticleType FIREWORK;
public static final net.minecraft.core.particles.SimpleParticleType FLAME;
public static final net.minecraft.core.particles.SimpleParticleType HEART;
public static final net.minecraft.core.particles.SimpleParticleType LARGE_SMOKE;
public static final net.minecraft.core.particles.SimpleParticleType POOF;
public static final net.minecraft.core.particles.SimpleParticleType SMOKE;
public static final net.minecraft.core.particles.SimpleParticleType ELECTRIC_SPARK;
```

# Client

## net.minecraft.client.renderer.entity.EntityRenderer
```
protected float shadowRadius;
protected net.minecraft.client.renderer.entity.EntityRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider$Context);
public boolean shouldRender(T, net.minecraft.client.renderer.culling.Frustum, double, double, double, float);
protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(T, float);
protected boolean affectedByCulling(T);
public net.minecraft.world.phys.Vec3 getRenderOffset(S);
public void submit(S, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.SubmitNodeCollector, net.minecraft.client.renderer.state.level.CameraRenderState);
protected void submitNameDisplay(S, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.SubmitNodeCollector, net.minecraft.client.renderer.state.level.CameraRenderState);
protected final <S extends net.minecraft.client.renderer.entity.state.EntityRenderState> void submitNameDisplay(S, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.SubmitNodeCollector, net.minecraft.client.renderer.state.level.CameraRenderState, int);
protected float getShadowRadius(S);
public abstract S createRenderState();
public final S createRenderState(T, float);
public void extractRenderState(T, S, float);
```

## net.minecraft.client.renderer.entity.state.EntityRenderState
```
public class net.minecraft.client.renderer.entity.state.EntityRenderState implements net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState {
public static final int NO_OUTLINE;
public net.minecraft.world.entity.EntityType<?> entityType;
public double x;
public double y;
public double z;
public float ageInTicks;
public float boundingBoxWidth;
public float boundingBoxHeight;
public float eyeHeight;
public double distanceToCameraSq;
public boolean isInvisible;
public boolean isDiscrete;
public boolean displayFireAnimation;
public int lightCoords;
public int outlineColor;
public net.minecraft.world.phys.Vec3 passengerOffset;
public net.minecraft.network.chat.Component nameTag;
public net.minecraft.network.chat.Component scoreText;
public net.minecraft.world.phys.Vec3 nameTagAttachment;
public java.util.List<net.minecraft.client.renderer.entity.state.EntityRenderState$LeashState> leashStates;
public float shadowRadius;
public final java.util.List<net.minecraft.client.renderer.entity.state.EntityRenderState$ShadowPiece> shadowPieces;
public net.minecraft.client.renderer.entity.state.EntityRenderState();
public boolean appearsGlowing();
public void fillCrashReportCategory(net.minecraft.CrashReportCategory);
}
```

## net.minecraft.client.renderer.entity.NoopRenderer
```
public class net.minecraft.client.renderer.entity.NoopRenderer<T extends net.minecraft.world.entity.Entity> extends net.minecraft.client.renderer.entity.EntityRenderer<T, net.minecraft.client.renderer.entity.state.EntityRenderState> {
public net.minecraft.client.renderer.entity.NoopRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider$Context);
public net.minecraft.client.renderer.entity.state.EntityRenderState createRenderState();
}
```

## net.minecraft.client.renderer.entity.EntityRendererProvider$Context
```
public class net.minecraft.client.renderer.entity.EntityRendererProvider$Context {
public net.minecraft.client.renderer.entity.EntityRendererProvider$Context(net.minecraft.client.renderer.entity.EntityRenderDispatcher, net.minecraft.client.renderer.block.BlockModelResolver, net.minecraft.client.renderer.item.ItemModelResolver, net.minecraft.client.renderer.MapRenderer, net.minecraft.server.packs.resources.ResourceManager, net.minecraft.client.model.geom.EntityModelSet, net.minecraft.client.resources.model.EquipmentAssetManager, net.minecraft.client.resources.model.sprite.AtlasManager, net.minecraft.client.gui.Font, net.minecraft.client.renderer.PlayerSkinRenderCache, net.minecraft.client.resources.palette.PalettedTextureManager);
public net.minecraft.client.renderer.entity.EntityRenderDispatcher getEntityRenderDispatcher();
public net.minecraft.client.renderer.block.BlockModelResolver getBlockModelResolver();
public net.minecraft.client.renderer.item.ItemModelResolver getItemModelResolver();
public net.minecraft.client.renderer.MapRenderer getMapRenderer();
public net.minecraft.server.packs.resources.ResourceManager getResourceManager();
public net.minecraft.client.model.geom.EntityModelSet getModelSet();
public net.minecraft.client.resources.model.EquipmentAssetManager getEquipmentAssets();
public net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer getEquipmentRenderer();
public net.minecraft.client.resources.model.sprite.SpriteGetter getSprites();
public net.minecraft.client.renderer.texture.TextureAtlas getAtlas(net.minecraft.resources.Identifier);
public net.minecraft.client.model.geom.ModelPart bakeLayer(net.minecraft.client.model.geom.ModelLayerLocation);
public net.minecraft.client.gui.Font getFont();
public net.minecraft.client.renderer.PlayerSkinRenderCache getPlayerSkinRenderCache();
}
```

## net.minecraft.client.renderer.entity.MobRenderer
```
public net.minecraft.client.renderer.entity.MobRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider$Context, M, float);
protected boolean shouldShowName(T, double);
protected float getShadowRadius(S);
protected boolean shouldShowName(net.minecraft.world.entity.LivingEntity, double);
protected float getShadowRadius(net.minecraft.client.renderer.entity.state.EntityRenderState);
protected boolean shouldShowName(net.minecraft.world.entity.Entity, double);
```

## net.minecraft.client.renderer.entity.LivingEntityRenderer
```
public net.minecraft.client.renderer.entity.LivingEntityRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider$Context, M, float);
protected final boolean addLayer(net.minecraft.client.renderer.entity.layers.RenderLayer<S, M>);
public M getModel();
protected boolean shouldRenderLayers(S);
protected int getModelTint(S);
public abstract net.minecraft.resources.Identifier getTextureLocation(S);
protected boolean isBodyVisible(S);
protected void setupRotations(S, com.mojang.blaze3d.vertex.PoseStack, float, float);
protected float getFlipDegrees();
protected float getWhiteOverlayProgress(S);
protected void scale(S, com.mojang.blaze3d.vertex.PoseStack);
public void extractRenderState(T, S, float);
public void extractRenderState(net.minecraft.world.entity.Entity, net.minecraft.client.renderer.entity.state.EntityRenderState, float);
```

## net.minecraft.client.renderer.entity.state.LivingEntityRenderState
```
public class net.minecraft.client.renderer.entity.state.LivingEntityRenderState extends net.minecraft.client.renderer.entity.state.EntityRenderState {
public float bodyRot;
public float yRot;
public float xRot;
public float deathTime;
public float walkAnimationPos;
public float walkAnimationSpeed;
public float scale;
public float ageScale;
public float ticksSinceKineticHitFeedback;
public boolean isUpsideDown;
public boolean isFullyFrozen;
public boolean isBaby;
public boolean isInWater;
public boolean isAutoSpinAttack;
public boolean hasRedOverlay;
public boolean isInvisibleToPlayer;
public net.minecraft.core.Direction bedOrientation;
public net.minecraft.world.entity.Pose pose;
public final net.minecraft.client.renderer.item.ItemStackRenderState headItem;
public float wornHeadAnimationPos;
public net.minecraft.world.level.block.SkullBlock$Type wornHeadType;
public net.minecraft.world.item.component.ResolvableProfile wornHeadProfile;
public net.minecraft.client.renderer.entity.state.LivingEntityRenderState();
public boolean hasPose(net.minecraft.world.entity.Pose);
}
```

## net.minecraft.client.model.EntityModel
```
public abstract class net.minecraft.client.model.EntityModel<T extends net.minecraft.client.renderer.entity.state.EntityRenderState> extends net.minecraft.client.model.Model<T> {
public static final float MODEL_Y_OFFSET;
protected net.minecraft.client.model.EntityModel(net.minecraft.client.model.geom.ModelPart);
protected net.minecraft.client.model.EntityModel(net.minecraft.client.model.geom.ModelPart, java.util.function.Function<net.minecraft.resources.Identifier, net.minecraft.client.renderer.rendertype.RenderType>);
}
```

## net.minecraft.client.model.Model
```
protected final java.util.function.Function<net.minecraft.resources.Identifier, net.minecraft.client.renderer.rendertype.RenderType> renderType;
public net.minecraft.client.model.Model(net.minecraft.client.model.geom.ModelPart, java.util.function.Function<net.minecraft.resources.Identifier, net.minecraft.client.renderer.rendertype.RenderType>);
public final java.util.function.Function<net.minecraft.resources.Identifier, net.minecraft.client.renderer.rendertype.RenderType> renderType();
public final net.minecraft.client.renderer.rendertype.RenderType renderType(net.minecraft.resources.Identifier);
public final net.minecraft.client.model.geom.ModelPart root();
public final java.util.List<net.minecraft.client.model.geom.ModelPart> allParts();
public void setupAnim(S);
public final void resetPose();
```

## net.minecraft.client.model.geom.ModelPart
```
public float x;
public float y;
public float z;
public float xRot;
public float yRot;
public float zRot;
public float xScale;
public float yScale;
public float zScale;
public boolean visible;
public void resetPose();
public net.minecraft.client.model.geom.ModelPart getChild(java.lang.String);
public void setPos(float, float, float);
public void setRotation(float, float, float);
public void offsetPos(org.joml.Vector3f);
public void offsetRotation(org.joml.Vector3f);
```

## net.minecraft.client.model.geom.ModelLayerLocation
```
public final class net.minecraft.client.model.geom.ModelLayerLocation extends java.lang.Record {
public net.minecraft.client.model.geom.ModelLayerLocation(net.minecraft.resources.Identifier, java.lang.String);
public java.lang.String toString();
public final int hashCode();
public final boolean equals(java.lang.Object);
public net.minecraft.resources.Identifier model();
public java.lang.String layer();
}
```

## net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry
```
public final class net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry {
public static void registerModelLayer(net.minecraft.client.model.geom.ModelLayerLocation, net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry$TexturedLayerDefinitionProvider);
public static void registerArmorModelLayers(net.minecraft.client.renderer.entity.ArmorModelSet<net.minecraft.client.model.geom.ModelLayerLocation>, net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry$TexturedArmorModelSetProvider);
}
```

## net.minecraft.client.model.geom.builders.LayerDefinition
```
public net.minecraft.client.model.geom.ModelPart bakeRoot();
public static net.minecraft.client.model.geom.builders.LayerDefinition create(net.minecraft.client.model.geom.builders.MeshDefinition, int, int);
```

## net.minecraft.client.model.geom.builders.PartDefinition
```
public net.minecraft.client.model.geom.builders.PartDefinition addOrReplaceChild(java.lang.String, net.minecraft.client.model.geom.builders.CubeListBuilder, net.minecraft.client.model.geom.PartPose);
public net.minecraft.client.model.geom.builders.PartDefinition addOrReplaceChild(java.lang.String, net.minecraft.client.model.geom.builders.PartDefinition);
public net.minecraft.client.model.geom.builders.PartDefinition getChild(java.lang.String);
public java.util.Set<java.util.Map$Entry<java.lang.String, net.minecraft.client.model.geom.builders.PartDefinition>> getChildren();
```

## net.minecraft.client.model.geom.builders.CubeListBuilder
```
public net.minecraft.client.model.geom.builders.CubeListBuilder texOffs(int, int);
public net.minecraft.client.model.geom.builders.CubeListBuilder mirror();
public net.minecraft.client.model.geom.builders.CubeListBuilder mirror(boolean);
public net.minecraft.client.model.geom.builders.CubeListBuilder addBox(java.lang.String, float, float, float, int, int, int, net.minecraft.client.model.geom.builders.CubeDeformation, int, int);
public net.minecraft.client.model.geom.builders.CubeListBuilder addBox(java.lang.String, float, float, float, int, int, int, int, int);
public net.minecraft.client.model.geom.builders.CubeListBuilder addBox(float, float, float, float, float, float);
public net.minecraft.client.model.geom.builders.CubeListBuilder addBox(float, float, float, float, float, float, java.util.Set<net.minecraft.core.Direction>);
public net.minecraft.client.model.geom.builders.CubeListBuilder addBox(java.lang.String, float, float, float, float, float, float);
public net.minecraft.client.model.geom.builders.CubeListBuilder addBox(java.lang.String, float, float, float, float, float, float, net.minecraft.client.model.geom.builders.CubeDeformation);
public net.minecraft.client.model.geom.builders.CubeListBuilder addBox(float, float, float, float, float, float, boolean);
public net.minecraft.client.model.geom.builders.CubeListBuilder addBox(float, float, float, float, float, float, net.minecraft.client.model.geom.builders.CubeDeformation, float, float);
public net.minecraft.client.model.geom.builders.CubeListBuilder addBox(float, float, float, float, float, float, net.minecraft.client.model.geom.builders.CubeDeformation);
public static net.minecraft.client.model.geom.builders.CubeListBuilder create();
```

## net.minecraft.client.model.geom.PartPose
```
public static final net.minecraft.client.model.geom.PartPose ZERO;
public static net.minecraft.client.model.geom.PartPose offset(float, float, float);
public static net.minecraft.client.model.geom.PartPose rotation(float, float, float);
public static net.minecraft.client.model.geom.PartPose offsetAndRotation(float, float, float, float, float, float);
```

## net.minecraft.client.renderer.entity.FallingBlockRenderer
```
public class net.minecraft.client.renderer.entity.FallingBlockRenderer extends net.minecraft.client.renderer.entity.EntityRenderer<net.minecraft.world.entity.item.FallingBlockEntity, net.minecraft.client.renderer.entity.state.FallingBlockRenderState> {
public net.minecraft.client.renderer.entity.FallingBlockRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider$Context);
public boolean shouldRender(net.minecraft.world.entity.item.FallingBlockEntity, net.minecraft.client.renderer.culling.Frustum, double, double, double, float);
public void submit(net.minecraft.client.renderer.entity.state.FallingBlockRenderState, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.SubmitNodeCollector, net.minecraft.client.renderer.state.level.CameraRenderState);
public net.minecraft.client.renderer.entity.state.FallingBlockRenderState createRenderState();
public void extractRenderState(net.minecraft.world.entity.item.FallingBlockEntity, net.minecraft.client.renderer.entity.state.FallingBlockRenderState, float);
public void extractRenderState(net.minecraft.world.entity.Entity, net.minecraft.client.renderer.entity.state.EntityRenderState, float);
public net.minecraft.client.renderer.entity.state.EntityRenderState createRenderState();
public void submit(net.minecraft.client.renderer.entity.state.EntityRenderState, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.SubmitNodeCollector, net.minecraft.client.renderer.state.level.CameraRenderState);
public boolean shouldRender(net.minecraft.world.entity.Entity, net.minecraft.client.renderer.culling.Frustum, double, double, double, float);
}
```

## net.minecraft.client.renderer.entity.state.FallingBlockRenderState
```
public class net.minecraft.client.renderer.entity.state.FallingBlockRenderState extends net.minecraft.client.renderer.entity.state.EntityRenderState {
public final net.minecraft.client.renderer.block.MovingBlockRenderState movingBlockRenderState;
public net.minecraft.client.renderer.entity.state.FallingBlockRenderState();
}
```

## net.minecraft.client.renderer.entity.ItemEntityRenderer
```
public void extractRenderState(net.minecraft.world.entity.item.ItemEntity, net.minecraft.client.renderer.entity.state.ItemEntityRenderState, float);
public void submit(net.minecraft.client.renderer.entity.state.ItemEntityRenderState, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.SubmitNodeCollector, net.minecraft.client.renderer.state.level.CameraRenderState);
public static void submitMultipleFromCount(com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.SubmitNodeCollector, int, net.minecraft.client.renderer.entity.state.ItemClusterRenderState, net.minecraft.util.RandomSource);
public static void submitMultipleFromCount(com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.SubmitNodeCollector, int, net.minecraft.client.renderer.entity.state.ItemClusterRenderState, net.minecraft.util.RandomSource, net.minecraft.world.phys.AABB);
public static void renderMultipleFromCount(com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.SubmitNodeCollector, int, net.minecraft.client.renderer.entity.state.ItemClusterRenderState, net.minecraft.util.RandomSource);
public void extractRenderState(net.minecraft.world.entity.Entity, net.minecraft.client.renderer.entity.state.EntityRenderState, float);
public void submit(net.minecraft.client.renderer.entity.state.EntityRenderState, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.SubmitNodeCollector, net.minecraft.client.renderer.state.level.CameraRenderState);
```

## net.minecraft.client.renderer.entity.state.ItemEntityRenderState
```
public class net.minecraft.client.renderer.entity.state.ItemEntityRenderState extends net.minecraft.client.renderer.entity.state.ItemClusterRenderState {
public float bobOffset;
public net.minecraft.client.renderer.entity.state.ItemEntityRenderState();
}
```

## net.minecraft.client.renderer.item.ItemStackRenderState
```
public void clear();
public boolean isEmpty();
public boolean usesBlockLight();
public void submit(com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.SubmitNodeCollector, int, int, int);
public net.minecraft.world.phys.AABB getModelBoundingBox();
```

## net.minecraft.client.renderer.item.ItemModelResolver
```
public class net.minecraft.client.renderer.item.ItemModelResolver {
public net.minecraft.client.renderer.item.ItemModelResolver(net.minecraft.client.resources.model.ModelManager);
public void updateForLiving(net.minecraft.client.renderer.item.ItemStackRenderState, net.minecraft.world.item.ItemStack, net.minecraft.world.item.ItemDisplayContext, net.minecraft.world.entity.LivingEntity);
public void updateForNonLiving(net.minecraft.client.renderer.item.ItemStackRenderState, net.minecraft.world.item.ItemStack, net.minecraft.world.item.ItemDisplayContext, net.minecraft.world.entity.Entity);
public void updateForTopItem(net.minecraft.client.renderer.item.ItemStackRenderState, net.minecraft.world.item.ItemStack, net.minecraft.world.item.ItemDisplayContext, net.minecraft.world.level.Level, net.minecraft.world.entity.ItemOwner, int);
public void appendItemLayers(net.minecraft.client.renderer.item.ItemStackRenderState, net.minecraft.world.item.ItemStack, net.minecraft.world.item.ItemDisplayContext, net.minecraft.world.level.Level, net.minecraft.world.entity.ItemOwner, int);
public boolean shouldPlaySwapAnimation(net.minecraft.world.item.ItemStack);
public float swapAnimationScale(net.minecraft.world.item.ItemStack);
}
```

## net.minecraft.client.renderer.SubmitNodeCollector
```
public interface net.minecraft.client.renderer.SubmitNodeCollector extends net.minecraft.client.renderer.OrderedSubmitNodeCollector {
public abstract net.minecraft.client.renderer.OrderedSubmitNodeCollector order(int);
}
```

## net.minecraft.client.renderer.OrderedSubmitNodeCollector
```
public interface net.minecraft.client.renderer.OrderedSubmitNodeCollector extends net.fabricmc.fabric.api.client.renderer.v1.render.FabricOrderedSubmitNodeCollector,net.fabricmc.fabric.api.client.rendering.v1.FabricOrderedSubmitNodeCollector {
public abstract void submitShadow(com.mojang.blaze3d.vertex.PoseStack, float, java.util.List<net.minecraft.client.renderer.entity.state.EntityRenderState$ShadowPiece>);
public abstract void submitNameTag(com.mojang.blaze3d.vertex.PoseStack, net.minecraft.world.phys.Vec3, int, net.minecraft.network.chat.Component, boolean, int, net.minecraft.client.renderer.state.level.CameraRenderState);
public abstract void submitText(com.mojang.blaze3d.vertex.PoseStack, float, float, net.minecraft.util.FormattedCharSequence, boolean, net.minecraft.client.gui.Font$DisplayMode, int, int, int, int);
public abstract void submitTextBackground(com.mojang.blaze3d.vertex.PoseStack, float, float, float, float, int, net.minecraft.client.gui.Font$DisplayMode, int);
public abstract void submitFlame(com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.entity.state.EntityRenderState, org.joml.Quaternionf);
public abstract void submitLeash(com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.entity.state.EntityRenderState$LeashState);
public abstract <S> void submitModel(net.minecraft.client.model.Model<? super S>, S, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.rendertype.RenderType, int, int, int, net.minecraft.client.renderer.texture.UvMapping, int);
public default <S> void submitModel(net.minecraft.client.model.Model<? super S>, S, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.rendertype.RenderType, int, int, int);
public default <S> void submitModel(net.minecraft.client.model.Model<? super S>, S, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.resources.Identifier, int, int, int);
public default <S> void submitModel(net.minecraft.client.model.Model<S>, S, com.mojang.blaze3d.vertex.PoseStack, int, int, int, net.minecraft.client.resources.model.sprite.SpriteId, net.minecraft.client.resources.model.sprite.SpriteGetter, int);
public abstract <S> void submitCrumblingOverlay(net.minecraft.client.model.Model<? super S>, S, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.rendertype.RenderType, int, int, int, net.minecraft.client.renderer.feature.ModelFeatureRenderer$CrumblingOverlay);
public default void submitCrumblingOverlay(net.minecraft.client.model.geom.ModelPart, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.rendertype.RenderType, int, int, int, net.minecraft.client.renderer.feature.ModelFeatureRenderer$CrumblingOverlay);
public default void submitModelPart(net.minecraft.client.model.geom.ModelPart, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.rendertype.RenderType, int, int, net.minecraft.client.renderer.texture.UvMapping);
public default void submitModelPart(net.minecraft.client.model.geom.ModelPart, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.rendertype.RenderType, int, int, net.minecraft.client.renderer.texture.UvMapping, int);
public default void submitModelPart(net.minecraft.client.model.geom.ModelPart, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.rendertype.RenderType, int, int, net.minecraft.client.renderer.texture.UvMapping, int, int);
public abstract void submitMovingBlock(com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.block.MovingBlockRenderState, int);
public abstract void submitBlockModel(com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.rendertype.RenderType, java.util.List<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart>, int[], int, int, int);
public abstract void submitBreakingBlockModel(com.mojang.blaze3d.vertex.PoseStack, java.util.List<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart>, int, boolean);
public abstract void submitShapeOutline(com.mojang.blaze3d.vertex.PoseStack, net.minecraft.world.phys.shapes.VoxelShape, net.minecraft.client.renderer.rendertype.RenderType, int, float, boolean);
public abstract void submitItem(com.mojang.blaze3d.vertex.PoseStack, net.minecraft.world.item.ItemDisplayContext, int, int, int, int[], net.minecraft.client.resources.model.geometry.ItemQuads, net.minecraft.client.renderer.item.ItemStackRenderState$FoilType);
public abstract void submitCustomGeometry(com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.rendertype.RenderType, net.minecraft.client.renderer.SubmitNodeCollector$CustomGeometryRenderer);
public abstract void submitQuadParticleGroup(net.minecraft.client.renderer.state.level.QuadParticleRenderState);
public abstract void submitGizmoPrimitives(net.minecraft.client.renderer.gizmos.DrawableGizmoPrimitives$Group, net.minecraft.client.renderer.state.level.CameraRenderState, boolean);
}
```

## net.minecraft.client.gui.screens.Screen
```
protected final net.minecraft.client.Minecraft minecraft;
public int width;
public int height;
protected final net.minecraft.client.gui.Font font;
protected net.minecraft.client.gui.screens.Screen(net.minecraft.network.chat.Component);
protected net.minecraft.client.gui.screens.Screen(net.minecraft.client.Minecraft, net.minecraft.client.gui.Font, net.minecraft.network.chat.Component);
public net.minecraft.network.chat.Component getTitle();
public final void extractRenderStateWithTooltipAndSubtitles(net.minecraft.client.gui.GuiGraphicsExtractor);
public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor);
public boolean shouldCloseOnEsc();
public void onClose();
protected <T extends net.minecraft.client.gui.components.events.GuiEventListener & net.minecraft.client.gui.components.Renderable & net.minecraft.client.gui.narration.NarratableEntry> T addRenderableWidget(T);
public final void init(int, int);
protected void rebuildWidgets();
protected void init();
public void tick();
public void extractBackground(net.minecraft.client.gui.GuiGraphicsExtractor);
protected static void extractBackgroundScreen(net.minecraft.client.gui.GuiGraphicsExtractor, net.minecraft.client.gui.screens.Screen);
public boolean isPauseScreen();
public boolean canInterruptWithAnotherScreen();
```

## net.minecraft.client.gui.components.Button
```
protected final net.minecraft.client.gui.components.Button$OnPress onPress;
public static net.minecraft.client.gui.components.Button$Builder<?> builder(net.minecraft.network.chat.Component, net.minecraft.client.gui.components.Button$OnPress);
public void onPress(net.minecraft.client.input.InputWithModifiers);
```

## net.minecraft.client.gui.components.Button$Builder
```
public class net.minecraft.client.gui.components.Button$Builder<B extends net.minecraft.client.gui.components.Button$Builder<B>> {
protected final net.minecraft.network.chat.Component message;
protected final net.minecraft.client.gui.components.Button$OnPress onPress;
protected net.minecraft.client.gui.components.Tooltip tooltip;
protected int x;
protected int y;
protected int width;
protected int height;
protected net.minecraft.client.gui.components.Button$CreateNarration createNarration;
protected net.minecraft.client.gui.components.Button$Builder(net.minecraft.network.chat.Component, net.minecraft.client.gui.components.Button$OnPress);
public B pos(int, int);
public B width(int);
public B size(int, int);
public B bounds(int, int, int, int);
public B tooltip(net.minecraft.client.gui.components.Tooltip);
public B tooltip(net.minecraft.network.chat.Component);
public B createNarration(net.minecraft.client.gui.components.Button$CreateNarration);
public net.minecraft.client.gui.components.Button build();
}
```

## net.minecraft.client.gui.components.AbstractWidget
```
public boolean active;
protected boolean visible;
public void setTooltip(net.minecraft.client.gui.components.Tooltip);
public void setTooltipDelay(java.time.Duration);
public void setMessage(net.minecraft.network.chat.Component);
public net.minecraft.network.chat.Component getMessage();
public void setX(int);
public void setY(int);
```

## net.minecraft.client.Minecraft
```
public net.minecraft.client.multiplayer.ClientLevel level;
public net.minecraft.client.player.LocalPlayer player;
public net.minecraft.client.sounds.MusicManager getMusicManager();
public void setScreenAndShow(net.minecraft.client.gui.screens.Screen);
public static net.minecraft.client.Minecraft getInstance();
public net.minecraft.client.sounds.SoundManager getSoundManager();
```

## net.minecraft.client.sounds.MusicManager
```
public class net.minecraft.client.sounds.MusicManager {
public net.minecraft.client.sounds.MusicManager(net.minecraft.client.Minecraft);
public void tick();
public void startPlaying(net.minecraft.sounds.Music);
public void showNowPlayingToastIfNeeded();
public void stopPlaying(net.minecraft.sounds.Music);
public void stopPlaying();
public boolean isPlayingMusic(net.minecraft.sounds.Music);
public java.lang.String getCurrentMusicTranslationKey();
public void setMinutesBetweenSongs(net.minecraft.client.sounds.MusicManager$MusicFrequency);
}
```

# Notes (planner, 2026-12-14)
- No `Level.getTimeOfDay` in 26.4: the sky angles are environment attributes. Server side: `level.environmentAttributes().getDimensionValue(EnvironmentAttributes.SUN_ANGLE)` (degrees; `MOON_ANGLE` likewise); the client draws `SkyRenderState.moonAngle`. Clock in a gametest: `docs/fabric-delta/26.4.md` line 133 (`level.clockManager().moveToTimeMarker(...)`, `ClockTimeMarkers`).
- `ServerEntityLevelChangeEvents` is the 26.4 name of the dimension-change events (`ServerEntityWorldChangeEvents` is ABSENT).
- `ModelLayerRegistry` is the Fabric class for entity model layers (`EntityModelLayerRegistry` is ABSENT).
- `Entity.fallDistance` is a public `double` field; `resetFallDistance()` clears it.
- An entity type with no renderer breaks a client that meets it: wave W2 registers `NoopRenderer::new` for each new type, wave W3 replaces it.
- Patterns already in `src/` (read them instead of looking the API up): entity type registration `PortalGun.PORTAL_PROJECTILE`; synced entity data and a simple entity renderer `PortalProjectileEntity`, `PortalProjectileRenderer`, `MiningLaserEntity`; payloads both ways `PortalGunActions`; keys `PortalGunInput`; block entity renderer `PortalRenderer`; armour without wear `Ic2Armor`; drawing an item model from a renderer: the classes of `src/client` that use `ItemModelResolver`; smelting and shapeless recipes in datagen: `SimpleCookingRecipeBuilder`, `ShapelessRecipeBuilder` users under `src/client/java/com/goodoldtimes/client/datagen/`.
- Jukebox song data shape: read `data/minecraft/jukebox_song/cat.json` from the game jar.
