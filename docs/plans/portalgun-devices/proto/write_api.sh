#!/usr/bin/env bash
# Writes ../api.md from scripts/mc-api.sh (run from anywhere).
set -u
ROOT=/home/walter/good-old-times
OUT=$ROOT/.impl/portalgun-devices/api.md
M=$ROOT/scripts/mc-api.sh
{
echo "# API sheet — portalgun-devices (Minecraft 26.4 / Fabric, from scripts/mc-api.sh on 19659eb7, 2026-12-14)"
echo
echo "Signatures of the classes the lanes call and \`src/\` does not use yet (or uses in one or two places). Read this first; call \`/home/walter/good-old-times/scripts/mc-api.sh show <Class> <regex>\` only for what is missing. Members are filtered to the ones the plan needs; patterns already in the repo are cited in the lane files by file and symbol. \`ABSENT\` under a heading means the class does not exist in 26.4."
} > "$OUT"
sec() { # class regex
  { echo; echo "## $1"; echo '```'; if [ -n "${2:-}" ]; then "$M" show "$1" "$2" 2>&1; else "$M" show "$1" 2>&1; fi | grep -v '^Compiled from' | sed 's/^  //' ; echo '```'; } >> "$OUT"
}
sec net.minecraft.world.entity.Entity 'interact|hurtServer|hurtClient|isPickable|isPushable|canBeCollidedWith|canCollideWith|defineSynchedData|AdditionalSaveData|void push\(|DeltaMovement|void move\(|fireImmune|igniteForSeconds|RemainingFireTicks|isOnFire|resetFallDistance|fallDistance|snapTo|void setPos\(|teleportTo|spawnAtLocation|void discard|void kill|void playSound|getBoundingBox|isInWater|isInLava|onGround|horizontalCollision|verticalCollision|YRot|XRot|isAlive|isRemoved|blocksBuilding|void tick\(|getEyePosition|getLookAngle|getViewVector|getVehicle|isPassenger|stopRiding|noPhysics|setNoGravity|getDefaultGravity|applyGravity|distanceToSqr|getAirSupply|getMaxAirSupply|isUnderWater|position\(|blockPosition|level\(|getType\(|getId\(|getUUID|tickCount|getPickResult|isAttackable|skipAttackInteraction|getAddEntityPacket|recreateFromPacket|lerpMotion|canUsePortal|getDimensions|refreshDimensions|ejectPassengers|invulnerable|isInvulnerableToBase|pick\('
sec net.minecraft.world.entity.LivingEntity 'hurtServer|void die\(|getHealth|setHealth|void knockback|causeFallDamage|hasLineOfSight|void heal|yBodyRot|yHeadRot|createLivingAttributes|isDeadOrDying|deathTime|tickDeath|getMaxHealth|dropAllDeathLoot|dropCustomDeathLoot|isPushable|pushEntities|doPush|void travel|aiStep|getAttributeValue|canBreatheUnderwater|isAffectedByPotions|isSensitiveToWater|getHurtSound|getDeathSound|playHurtSound|hurtTime|hurtDuration|invulnerableTime|animateHurt|makePoofParticles|getLastDamageSource|canBeSeenAsEnemy|canAttack|swing\(|getItemBySlot|isBaby'
sec net.minecraft.world.entity.Mob 'createMobAttributes|registerGoals|removeWhenFarAway|setPersistenceRequired|mobInteract|aiStep|customServerAiStep|getAmbientSound|setNoAi|isNoAi|requiresCustomPersistence|checkDespawn|getMaxHeadYRot|getMaxHeadXRot|getHeadRotSpeed|lookAt|isPersistenceRequired|canBeLeashed|dropCustomDeathLoot|getBodyRotationControl|createBodyControl|serverAiStep|playAmbientSound'
sec net.minecraft.world.entity.ai.attributes.AttributeSupplier\$Builder
sec net.minecraft.world.entity.ai.attributes.Attributes 'MAX_HEALTH|KNOCKBACK_RESISTANCE|MOVEMENT_SPEED|FOLLOW_RANGE|ARMOR|GRAVITY|STEP_HEIGHT'
sec net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry
sec net.minecraft.world.entity.TamableAnimal 'isTame|getOwner|isOwnedBy'
sec net.minecraft.world.entity.EntityType 'create\(|spawn\(|getDimensions|is\('
sec net.minecraft.world.entity.EntitySpawnReason
sec net.minecraft.world.entity.EntityDimensions 'scalable|fixed|width|height|eyeHeight|makeBoundingBox|withEyeHeight'
sec net.minecraft.network.syncher.SynchedEntityData 'defineId|get\(|set\('
sec net.minecraft.network.syncher.SynchedEntityData\$Builder
sec net.minecraft.network.syncher.EntityDataSerializers 'INT;|BYTE;|BOOLEAN;|FLOAT;|ITEM_STACK;|BLOCK_STATE;|OPTIONAL_BLOCK_STATE|COMPOUND_TAG|BLOCK_POS;|STRING;'
sec net.minecraft.world.entity.item.ItemEntity 'getAge|hasPickUpDelay|getItem|setPickUpDelay|setDefaultPickUpDelay|setNoPickUpDelay|ItemEntity\('
sec net.minecraft.world.damagesource.DamageSources 'generic|genericKill|fellOutOfWorld|thrown|mobProjectile|explosion|onFire|inFire|mobAttack|playerAttack|magic|fall\(|drown|lava|source\('
sec net.minecraft.world.damagesource.DamageSource 'getEntity|getDirectEntity|is\(|typeHolder'
sec net.minecraft.tags.DamageTypeTags 'IS_FIRE|IS_FALL|IS_EXPLOSION|BYPASSES_ARMOR|IS_PROJECTILE|IS_DROWNING|BYPASSES_INVULNERABILITY'
sec net.minecraft.world.level.Level 'explode|ExplosionInteraction|hasNeighborSignal|getBestNeighborSignal|getDirectSignalTo|hasSignal|getSignal|updateNeighborsAt|void playSound|removeBlock|destroyBlock|boolean setBlock\(|getEntities\(|getEntitiesOfClass|getBlockEntity|environmentAttributes|clockManager|getOverworldClockTime|getDefaultClockTime|dimension\(|damageSources|addFreshEntity|getNearestPlayer|players\(|isClientSide|sendBlockUpdated|blockEvent|levelEvent|getGameTime|random|getRandom|addParticle'
sec net.minecraft.world.level.Level\$ExplosionInteraction
sec net.minecraft.server.level.ServerLevel 'sendParticles|getEntity\(|getAllEntities|getEntities\(|getPlayers|players\(|addFreshEntity|getServer|getDataStorage|getRespawnData|getSharedSpawnPos'
sec net.minecraft.world.level.BlockGetter 'clip\(|clipWithInteractionOverride|isBlockInLine|traverseBlocks'
sec net.minecraft.world.level.ClipContext
sec net.minecraft.world.level.ClipContext\$Block
sec net.minecraft.world.level.ClipContext\$Fluid
sec net.minecraft.world.entity.projectile.ProjectileUtil 'getEntityHitResult|getHitResult'
sec net.minecraft.world.phys.EntityHitResult
sec net.minecraft.world.phys.AABB 'inflate|clip\(|intersects|expandTowards|ofSize|move\(|contains|getCenter|minmax|AABB\(|getSize|deflate'
sec net.minecraft.world.level.block.state.BlockBehaviour 'isSignalSource|getSignal|getDirectSignal|neighborChanged|entityInside|getShape|getCollisionShape|useWithoutItem|useItemOn|canSurvive|updateShape|onPlace|affectNeighborsAfterRemoval|getRenderShape|getDestroyProgress|skipRendering|propagatesSkylightDown|void tick\(|randomTick|getVisualShape|getInteractionShape|canBeReplaced|getLightBlock|getShadeBrightness|getDrops|playerDestroy'
sec net.minecraft.world.level.block.state.BlockBehaviour\$Properties 'noCollision|strength|lightLevel|noLootTable|pushReaction|noOcclusion|replaceable|sound\(|isRedstoneConductor|instabreak|air\(|destroyTime|explosionResistance|dynamicShape|isViewBlocking|isSuffocating|noTerrainParticles|requiresCorrectToolForDrops|mapColor|overrideLootTable|dropsLike'
sec net.minecraft.world.level.block.state.BlockBehaviour\$BlockStateBase 'isRedstoneConductor|isSolidRender|isFaceSturdy|canBeReplaced|isCollisionShapeFullBlock|getSignal|getDirectSignal|isSignalSource|isAir|isSolid\(|canOcclude|blocksMotion|liquid\(|getFluidState|getCollisionShape|is\('
sec net.minecraft.world.level.block.Block 'setPlacedBy|playerWillDestroy|getStateForPlacement|popResource|dropResources|box\(|updateEntityMovementAfterFallOn|fallOn|stepOn|createBlockStateDefinition|defaultBlockState|registerDefaultState|spawnDestroyParticles'
sec net.minecraft.world.entity.InsideBlockEffectApplier
sec net.minecraft.world.level.redstone.Orientation 'getFront|getUp|getSide|getDirections'
sec net.minecraft.world.level.block.Blocks 'VINE|SHORT_GRASS|TALL_GRASS|FERN;|SNOW;|GLOWSTONE;|BEDROCK;|MOVING_PISTON|FIRE;|GLASS;|TNT;|CAKE;'
sec net.minecraft.world.item.Item 'useOn|use\(|inventoryTick|interactLivingEntity|appendHoverText|getDefaultInstance|getName\('
sec net.minecraft.world.item.Item\$Properties 'jukeboxPlayable|equippable|stacksTo|component\(|humanoidArmor|rarity|fireResistant|useItemDescriptionPrefix|overrideDescription'
sec net.minecraft.world.item.JukeboxSong
sec net.minecraft.world.item.JukeboxPlayable
sec net.minecraft.world.item.JukeboxSongs 'CAT|bootstrap|create'
sec net.minecraft.world.item.equipment.Equippable 'builder|setDamageOnHurt|slot\(|equipSound|assetId'
sec net.minecraft.world.item.equipment.Equippable\$Builder
sec net.minecraft.world.entity.player.Player 'getInventory|displayClientMessage|getAbilities|void swing|isShiftKeyDown|getItemInHand|setItemInHand|addItem|drop\(|isCreative|isSpectator|getMainHandItem|blockInteractionRange|entityInteractionRange|canInteractWithBlock|canInteractWithEntity|getFoodData|totalExperience|experienceLevel|experienceProgress'
sec net.minecraft.world.entity.player.Inventory 'boolean add\(|contains|getContainerSize|getItem\(|setItem\(|void save|void load|replaceWith|clearContent|getSelectedItem|setSelectedItem|getSelectedSlot|placeItemBackInInventory|removeItem|getNonEquipmentItems|dropAll'
sec net.minecraft.server.level.ServerPlayer 'teleportTo|sendSystemMessage|getRespawnConfig|setRespawnPosition|restoreFrom|connection|level\(|setGameMode|gameMode|openMenu|closeContainer|hurtServer|void die\(|getServer|serverLevel|setCamera|lookAt|snapTo|setExperience|giveExperience'
sec net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents
sec net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents\$AfterRespawn
sec net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents\$CopyFrom
sec net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents
sec net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents\$AfterDeath
sec net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents\$AllowDeath
sec net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents
sec net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents\$AfterPlayerChange
sec net.fabricmc.fabric.api.event.player.UseEntityCallback
sec net.fabricmc.fabric.api.event.player.AttackEntityCallback
sec net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents 'DISCONNECT|JOIN'
sec net.minecraft.world.attribute.EnvironmentAttributes 'SUN_ANGLE|MOON_ANGLE|MOON_PHASE'
sec net.minecraft.world.attribute.EnvironmentAttributeReader
sec net.minecraft.world.clock.ClockManager
sec net.minecraft.world.clock.ClockTimeMarkers
sec net.minecraft.core.particles.ParticleTypes ' HEART;| SMOKE;|LARGE_SMOKE|POOF|BUBBLE;| FLAME;|ELECTRIC_SPARK| CRIT;|EXPLOSION;|END_ROD|FIREWORK'
echo >> "$OUT"; echo "# Client" >> "$OUT"
sec net.minecraft.client.renderer.entity.EntityRenderer 'extractRenderState|createRenderState|void submit|getRenderOffset|shouldRender|EntityRenderer\(|getShadowRadius|shadowRadius|affectedByCulling|getBoundingBoxForCulling'
sec net.minecraft.client.renderer.entity.state.EntityRenderState
sec net.minecraft.client.renderer.entity.NoopRenderer
sec net.minecraft.client.renderer.entity.EntityRendererProvider\$Context
sec net.minecraft.client.renderer.entity.MobRenderer 'MobRenderer\(|shouldShowName|getShadowRadius'
sec net.minecraft.client.renderer.entity.LivingEntityRenderer 'LivingEntityRenderer\(|getTextureLocation|extractRenderState|setupRotations|scale\(|getFlipDegrees|shouldRenderLayers|getModel|addLayer|isBodyVisible|getWhiteOverlayProgress'
sec net.minecraft.client.renderer.entity.state.LivingEntityRenderState
sec net.minecraft.client.model.EntityModel
sec net.minecraft.client.model.Model 'Model\(|root\(|renderType|setupAnim|resetPose|allParts'
sec net.minecraft.client.model.geom.ModelPart 'xRot|yRot|zRot| x;| y;| z;|visible|getChild|setPos|setRotation|resetPose|xScale|yScale|zScale'
sec net.minecraft.client.model.geom.ModelLayerLocation
sec net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry
sec net.minecraft.client.model.geom.builders.LayerDefinition 'create|bakeRoot'
sec net.minecraft.client.model.geom.builders.PartDefinition 'addOrReplaceChild|getChild'
sec net.minecraft.client.model.geom.builders.CubeListBuilder 'create|texOffs|addBox|mirror'
sec net.minecraft.client.model.geom.PartPose 'offset|rotation|offsetAndRotation|ZERO'
sec net.minecraft.client.renderer.entity.FallingBlockRenderer
sec net.minecraft.client.renderer.entity.state.FallingBlockRenderState
sec net.minecraft.client.renderer.entity.ItemEntityRenderer 'submit|extractRenderState|renderMultipleFromCount|submitMultipleFromCount'
sec net.minecraft.client.renderer.entity.state.ItemEntityRenderState
sec net.minecraft.client.renderer.item.ItemStackRenderState 'submit|isEmpty|clear|usesBlockLight|getModelBoundingBox'
sec net.minecraft.client.renderer.item.ItemModelResolver
sec net.minecraft.client.renderer.SubmitNodeCollector
sec net.minecraft.client.renderer.OrderedSubmitNodeCollector
sec net.minecraft.client.gui.screens.Screen 'Screen\(|void init\(|addRenderableWidget|addRenderableOnly|void onClose|isPauseScreen|void extractRenderState|void render|width;|height;|minecraft;|font;|getTitle|shouldCloseOnEsc|void tick\(|rebuildWidgets|extractBackground|renderBackground'
sec net.minecraft.client.gui.components.Button 'builder|onPress|setMessage'
sec net.minecraft.client.gui.components.Button\$Builder
sec net.minecraft.client.gui.components.AbstractWidget 'active;|visible;|setMessage|getMessage|setX|setY|setTooltip'
sec net.minecraft.client.Minecraft 'setScreen|getInstance|player;|level;|screen;|execute\(|getSoundManager|getMusicManager'
sec net.minecraft.client.sounds.MusicManager


cat "$ROOT/.impl/portalgun-devices/proto/api_notes.md" >> "$OUT"
