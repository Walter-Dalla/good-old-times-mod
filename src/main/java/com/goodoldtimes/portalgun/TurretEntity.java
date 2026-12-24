package com.goodoldtimes.portalgun;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.rule.BulletRule;
import com.goodoldtimes.portalgun.rule.PortalPlane;
import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;
import com.goodoldtimes.portalgun.rule.TurretCycle;
import com.goodoldtimes.portalgun.rule.TurretCycle.Event;
import com.goodoldtimes.portalgun.rule.TurretCycle.Head;
import com.goodoldtimes.portalgun.rule.TurretCycle.Moment;
import com.goodoldtimes.portalgun.rule.TurretRule;
import com.goodoldtimes.portalgun.rule.TurretRule.Angles;
import com.goodoldtimes.portalgun.rule.TurretRule.Kind;
import com.goodoldtimes.portalgun.rule.TurretRule.Opening;
import com.goodoldtimes.portalgun.rule.TurretRule.Target;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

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
	/** {@link #held}, for the renderer: a held turret shows no laser sight. */
	private static final EntityDataAccessor<Boolean> HELD = SynchedEntityData.defineId(TurretEntity.class, EntityDataSerializers.BOOLEAN);

	/** Seconds a fire source sets it burning for; its fuse is shorter. */
	private static final float BURN_SECONDS = 8.0F;
	/** A bouncing turret's body spins 0 … this many degrees a tick, less one, either way. */
	private static final int SPIN_ROLLS = 23;
	/** How much of the spin its head and its pitch take. */
	private static final float HEAD_SPIN = 0.2F;
	private static final float PITCH_SPIN = 0.05F;
	/** Its fastest bounce up or down, in blocks a tick; sideways it is 1. */
	private static final double BOUNCE_RISE = 1.5;
	/** The game plays a jukebox song this loud: heard up to 64 blocks away. */
	private static final float SONG_VOLUME = 4.0F;

	private static final String KIND_TAG = "kind";
	private static final String BODY_YAW_TAG = "body_yaw";

	/** Server thread only; a level that is gone leaves with its key. */
	private static final Map<ServerLevel, PortalsByChunk> PORTALS_BY_CHUNK = new WeakHashMap<>();

	private TurretCycle.State state = TurretCycle.State.NEW;
	/** What it shoots at, as the last look found it: it may have died or left since. */
	private @Nullable Entity target;
	/** With a target seen through a portal, the point of that portal the head looks at. */
	private @Nullable Point throughPortal;
	private boolean company;
	/** Singing turrets only: it sees as many turrets as a choir takes. */
	private boolean ready;
	/** Singing turrets only: enough of those it sees are ready, with a player near. */
	private boolean choir;
	private boolean leadsSong;
	/** A player holds it with the gun. Not saved: a reload forgets who holds what. */
	private boolean held;
	/** The first damage was taken: it has spoken and dropped its item. */
	private boolean shutDown;
	/** Bounces left to a bouncy turret. */
	private int bounces;
	private float spin;
	/** It touched a block on the last tick. */
	private boolean touched;
	private boolean introduced;
	private int lastRetraction;
	private int previousRetraction;

	public TurretEntity(EntityType<? extends TurretEntity> type, Level level) {
		super(type, level);
		bounces = rollBounces();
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

	/** A player took it with the gun: it opens, speaks once and searches until {@link #putDown}. */
	public void pickedUp() {
		held = true;
		entityData.set(HELD, true);
		target = null;
		throughPortal = null;
	}

	/** Held, its body faces where the player looks. */
	void turnWithHolder(float playerYaw) {
		setBodyYaw(Mth.positiveModulo(playerYaw, 360.0F));
	}

	/** Nobody holds it any more. */
	public void putDown() {
		held = false;
		entityData.set(HELD, false);
	}

	/** Whether a player holds it, between {@link #pickedUp} and {@link #putDown}. Known on the server only. */
	public boolean isHeld() {
		return held;
	}

	/** Whether a player holds it, as the client knows it. */
	public boolean isHeldSynced() {
		return entityData.get(HELD);
	}

	/** Whether the song its choir is singing was started by this turret. Known on the server only. */
	public boolean leadsSong() {
		return leadsSong;
	}

	/** A launch plate threw it: it says so on its next tick. */
	public void setLaunched() {
		state = state.launched();
	}

	/**
	 * It crossed a portal pair, which turned its head: its body now faces where the head does. The
	 * original meant to keep the angle between the two, but gives both the same yaw, so the angle is lost.
	 */
	void leftAPortal() {
		setBodyYaw(Mth.positiveModulo(getYRot(), 360.0F));
		yBodyRotO = bodyYaw();
	}

	/** Kills it as a blow does; a burning one, which nothing hurts, goes on burning. */
	public void knockOver() {
		if (level() instanceof ServerLevel level) {
			hurtServer(level, damageSources().generic(), getMaxHealth());
		}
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
		if (level() instanceof ServerLevel level && !isRemoved()) {
			if (!introduced) {
				introduced = true;
				say(Moment.INTRO);
			}
			if (state.retraction() == 0) {
				turnHead(bodyYaw(), getXRot());
			}
			if (level.getGameTime() % TurretRule.SCAN_PERIOD == 0 && !isDeadOrDying()) {
				look(level);
			}
			boolean touches = horizontalCollision || verticalCollision;
			if (isBouncy() && !isDeadOrDying() && !isDrowning()) {
				bounce(touches);
			}
			touched = touches;
			runCycle(level);
		}
	}

	/** It falls over by its own movement, and knocks over every turret it touches. */
	@Override
	protected void customServerAiStep(ServerLevel level) {
		Vec3 velocity = getDeltaMovement();
		if (TurretCycle.fallsOver(velocity.x, velocity.z, onGround(), held, isBouncy())) {
			knockOver();
		}
		AABB reach = getBoundingBox().inflate(TurretCycle.TOUCH_MARGIN + Math.abs(velocity.x), Math.abs(velocity.y),
				TurretCycle.TOUCH_MARGIN + Math.abs(velocity.z));
		level.getEntitiesOfClass(TurretEntity.class, reach, other -> other != this && !other.held).forEach(TurretEntity::knockOver);
	}

	/** One tick of bouncing: it spins, flies off what it touches at random, and dies of its last bounce. */
	private void bounce(boolean touches) {
		clearFire();
		if (!held) {
			setBodyYaw(Mth.positiveModulo(bodyYaw() + spin, 360.0F));
			turnHead(getYRot() + spin * HEAD_SPIN, getXRot() + spin * PITCH_SPIN);
			if (touches) {
				spin = random.nextInt(SPIN_ROLLS) * sign();
				// The original takes the sine of the degrees as if they were radians: any direction comes out.
				setDeltaMovement(random.nextFloat() * Math.sin(getYRot()), random.nextFloat() * BOUNCE_RISE * sign(),
						random.nextFloat() * Math.cos(getYRot()));
			} else if (touched) {
				bounces--;
				playSound(PortalGunSounds.CUBE_BOUNCE, PortalGunSounds.VOLUME_CUBE_BOUNCE, 1.0F);
				if (random.nextInt(TurretCycle.BOUNCE_VOICE_CHANCE) == 0) {
					say(Moment.BOUNCE);
				}
				if (bounces <= 0) {
					knockOver();
				}
			}
		}
		if (isInWater()) {
			entityData.set(BOUNCY, false);
			bounces = rollBounces();
		}
	}

	private int rollBounces() {
		return TurretCycle.bounces(random.nextInt(TurretCycle.BOUNCE_ROLLS));
	}

	private int sign() {
		return random.nextBoolean() ? 1 : -1;
	}

	private boolean isDrowning() {
		return state.drownTime() > 0 || getAirSupply() < TurretCycle.DROWN_AIR;
	}

	/** Cyan dye makes it bounce. */
	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!stack.is(Items.DYE.pick(DyeColor.CYAN))) {
			return super.mobInteract(player, hand);
		}
		if (!level().isClientSide()) {
			entityData.set(BOUNCY, true);
			stack.consume(1, player);
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * Fire sets it burning, and burning it takes no damage. Any other damage kills it; with the first
	 * it speaks and leaves its item, unless it is drowning.
	 */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (amount <= 0.0F || isDeadOrDying() || isInvulnerableTo(level, source)) {
			return false;
		}
		if (source.is(DamageTypeTags.IS_FIRE)) {
			igniteForSeconds(BURN_SECONDS);
		}
		if (isOnFire() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return false;
		}
		if (!shutDown) {
			shutDown = true;
			if (!isDrowning()) {
				say(Moment.DISABLED);
				if (TurretRule.DROPS) {
					PortalGunCubes.dropNear(level, position(), PortalGunTurrets.item(kind()));
				}
			}
		}
		return super.hurtServer(level, source, Math.max(amount, getMaxHealth()));
	}

	@Override
	protected int calculateFallDamage(double distance, float multiplier) {
		return isBouncy() ? 0 : Mth.ceil((distance - TurretCycle.SAFE_FALL) * multiplier);
	}

	/** Looks for a target and for company; a held guard or faulty turret looks for neither. */
	private void look(ServerLevel level) {
		if (kind() == Kind.SINGING) {
			company = !preyWithin(level, TurretRule.RANGE, this::hasLineOfSight).isEmpty();
			List<TurretEntity> others = turretsSeen(level);
			ready = TurretCycle.ready(others.size());
			Player player = level.getNearestPlayer(this, TurretRule.SERENADE_RANGE);
			choir = TurretCycle.sings((int) others.stream().filter(other -> other.ready).count(),
					player == null ? Double.POSITIVE_INFINITY : distanceTo(player));
			return;
		}
		if (held) {
			return;
		}
		List<LivingEntity> prey = preyWithin(level, TurretRule.RANGE, this::sees);
		target = TurretRule.nearest(prey.stream().map(entity -> new TurretRule.Candidate(entity.getId(), distanceTo(entity))).toList())
				.map(nearest -> prey.stream().filter(entity -> entity.getId() == nearest.id()).findFirst().orElseThrow())
				.orElse(null);
		throughPortal = null;
		if (TurretRule.SEES_THROUGH_PORTALS) {
			lookThroughPortals(level, target == null ? Double.POSITIVE_INFINITY : distanceTo(target));
		}
		company = !preyWithin(level, TurretRule.NEAR, this::hasLineOfSight).isEmpty();
	}

	/**
	 * Takes as target the creature {@link TurretRule#throughPortals} chooses among those seen through the
	 * linked pairs of wall portals, if it wins over the one at {@code direct}. Floor and ceiling portals are
	 * not looked through. The portals come in the order of {@link #wallPortalsNear}, not in the original's,
	 * which was the order they entered its list.
	 *
	 * <p>Cost: the portals come from {@link #wallPortalsNear}; the link and the two sights are asked only
	 * of a portal in range. No chunk is loaded for it: a link whose exit chunk is not loaded is passed by.
	 */
	private void lookThroughPortals(ServerLevel level, double direct) {
		Point feet = point(position());
		List<List<TurretRule.Beyond>> beyond = new ArrayList<>();
		List<List<Entity>> creatures = new ArrayList<>();
		List<Point> aims = new ArrayList<>();
		for (BlockPos cell : wallPortalsNear(level)) {
			PortalNetwork.Target link = PortalNetwork.of(level).linkOf(cell).orElse(null);
			if (link == null || link.set() != PortalPlane.WALL || !level.hasChunkAt(link.cell())
					|| !(level.getBlockEntity(cell) instanceof PortalBlockEntity portal)) {
				continue;
			}
			Opening in = new Opening(cell.getX(), cell.getY(), cell.getZ(), portal.plane().type());
			Vec3 middle = vec(in.middle());
			Vec3 way = middle.subtract(getEyePosition());
			double left = TurretRule.RANGE - position().distanceTo(middle);
			if (left < 0.0 || !TurretRule.inCone(TurretRule.PORTAL_CONE, bodyYaw(), getXRot(), way.x, way.y, way.z)
					|| !clearSight(getEyePosition(), middle)) {
				continue;
			}
			Opening out = new Opening(link.cell().getX(), link.cell().getY(), link.cell().getZ(), link.type());
			Vec3 exit = vec(out.middle());
			List<Entity> near = level.getEntities(this, new AABB(link.cell()).inflate(left), TurretEntity::isPreyThroughAPortal);
			creatures.add(near);
			aims.add(in.aim());
			beyond.add(near.stream().map(entity -> {
				Point place = point(entity.position());
				return new TurretRule.Beyond(TurretRule.wayThrough(in, out, feet, place),
						TurretRule.seenThrough(in, out, feet, getEyeY(), place, entity.getBoundingBox().maxY)
								&& clearSight(exit, entity.getEyePosition()));
			}).toList());
		}
		TurretRule.throughPortals(beyond, direct).ifPresent(choice -> {
			target = creatures.get(choice.portal()).get(choice.creature());
			throughPortal = aims.get(choice.portal());
		});
	}

	/**
	 * The lower cells of the linked wall portals of the loaded chunks the range touches, at most 16.
	 *
	 * <p>Cost: every turret looks on the same tick of {@link TurretRule#SCAN_PERIOD}, and the cells of
	 * a chunk are kept for that tick ({@link #PORTALS_BY_CHUNK}): the block entities of a chunk are
	 * walked once per scan whatever the number of turrets near it, and only for chunks near a turret.
	 */
	private List<BlockPos> wallPortalsNear(ServerLevel level) {
		AABB reach = AABB.ofSize(position(), 2.0 * TurretRule.RANGE, 2.0 * TurretRule.RANGE, 2.0 * TurretRule.RANGE);
		PortalsByChunk known = PORTALS_BY_CHUNK.get(level);
		if (known == null || known.tick() != level.getGameTime()) {
			known = new PortalsByChunk(level.getGameTime(), new HashMap<>());
			PORTALS_BY_CHUNK.put(level, known);
		}
		List<BlockPos> cells = new ArrayList<>();
		for (int x = SectionPos.blockToSectionCoord(reach.minX); x <= SectionPos.blockToSectionCoord(reach.maxX); x++) {
			for (int z = SectionPos.blockToSectionCoord(reach.minZ); z <= SectionPos.blockToSectionCoord(reach.maxZ); z++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
				if (chunk != null) {
					cells.addAll(known.cells().computeIfAbsent(ChunkPos.pack(x, z), key -> wallPortalsOf(chunk)));
				}
			}
		}
		return cells;
	}

	private static List<BlockPos> wallPortalsOf(LevelChunk chunk) {
		List<BlockPos> cells = new ArrayList<>();
		for (BlockEntity entity : chunk.getBlockEntities().values()) {
			if (entity instanceof PortalBlockEntity portal && portal.linked() && portal.plane().set() == PortalPlane.WALL && !portal.plane().top()) {
				cells.add(portal.getBlockPos());
			}
		}
		return cells;
	}

	/** The wall portal cells found in each chunk on one tick, by {@link ChunkPos#pack}. */
	private record PortalsByChunk(long tick, Map<Long, List<BlockPos>> cells) {
	}

	/**
	 * What a turret shoots at through a portal: what it attacks, and also the gun pedestal and the radio,
	 * which the original leaves out of the direct search only.
	 */
	private static boolean isPreyThroughAPortal(Entity entity) {
		return entity.isAlive() && (entity instanceof GunPedestalEntity || entity instanceof RadioEntity
				|| entity instanceof LivingEntity living && TurretRule.attacks(classify(living)));
	}

	private static Point point(Vec3 at) {
		return new Point(at.x, at.y, at.z);
	}

	private static Vec3 vec(Point at) {
		return new Vec3(at.x(), at.y(), at.z());
	}

	/** The other live turrets of any kind it sees nearby, in every direction. */
	private List<TurretEntity> turretsSeen(ServerLevel level) {
		return level.getEntitiesOfClass(TurretEntity.class, getBoundingBox().inflate(TurretRule.NEAR), other -> other != this && other.isAlive()
				&& distanceToSqr(other) < TurretRule.NEAR * TurretRule.NEAR && hasLineOfSight(other));
	}

	/**
	 * Every turret of a choir comes here within a few ticks: the one with the lowest entity id starts
	 * the song for all, and the players in range read what plays.
	 */
	private void startSong(ServerLevel level) {
		leadsSong = turretsSeen(level).stream().noneMatch(other -> other.state.singing() && other.getId() < getId());
		if (!leadsSong) {
			return;
		}
		level.playSound(null, getX(), getY(), getZ(), PortalGunSounds.TURRET_SERENADE, SoundSource.RECORDS, SONG_VOLUME, 1.0F);
		Component line = Component.translatable("record.nowPlaying", Component.translatable("message." + GoodOldTimes.MOD_ID + ".turret_serenade"));
		listeners(level).forEach(player -> player.sendOverlayMessage(line));
	}

	/** Any turret that leaves the choir silences it, as in the original: the one that started the song may be gone. */
	private void stopSong(ServerLevel level) {
		leadsSong = false;
		ClientboundStopSoundPacket stop = new ClientboundStopSoundPacket(PortalGunSounds.TURRET_SERENADE.location(), SoundSource.RECORDS);
		listeners(level).forEach(player -> player.connection.send(stop));
	}

	private List<ServerPlayer> listeners(ServerLevel level) {
		return level.getPlayers(player -> distanceTo(player) < TurretRule.SERENADE_RANGE);
	}

	/** What a turret attacks, nearer than {@code range} from its feet, that {@code seen} accepts. */
	private List<LivingEntity> preyWithin(ServerLevel level, double range, Predicate<LivingEntity> seen) {
		return level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range), entity -> entity.isAlive()
				&& TurretRule.attacks(classify(entity)) && distanceToSqr(entity) < range * range && seen.test(entity));
	}

	/** An armour stand, which the original's game did not have, is a thing and not a creature. */
	private static Target classify(LivingEntity entity) {
		return switch (entity) {
			case Player player -> Target.PLAYER;
			case TurretEntity turret -> Target.NOT_LIVING;
			case ArmorStand stand -> Target.NOT_LIVING;
			case TamableAnimal animal when animal.isTame() -> Target.TAMED_PET;
			default -> Target.OTHER_LIVING;
		};
	}

	/** Whether {@code entity} is in the sight cone with nothing between the two eyes. */
	private boolean sees(LivingEntity entity) {
		Vec3 way = entity.getEyePosition().subtract(getEyePosition());
		return TurretRule.inCone(TurretRule.CONE, bodyYaw(), getXRot(), way.x, way.y, way.z) && clearSight(getEyePosition(), entity.getEyePosition());
	}

	/** Whether no block with an outline and no still fluid is on the way; iron bars are looked through. */
	private boolean clearSight(Vec3 from, Vec3 to) {
		ClipContext way = new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, this) {
			@Override
			public VoxelShape getBlockShape(BlockState state, BlockGetter level, BlockPos pos) {
				return state.is(Blocks.IRON_BARS) ? Shapes.empty() : super.getBlockShape(state, level, pos);
			}
		};
		return level().clip(way).getType() == HitResult.Type.MISS;
	}

	/** One tick of {@link TurretCycle#step}. */
	private void runCycle(ServerLevel level) {
		TurretCycle.Rolls rolls = new TurretCycle.Rolls(random.nextInt(TurretCycle.COMPANY_CHANCE), random.nextInt(TurretCycle.DRY_FIRE_CHANCE),
				random.nextInt(TurretCycle.ARMS_CHANCE), random.nextInt(TurretCycle.OPEN + 1));
		TurretCycle.Step step = TurretCycle.step(state, new TurretCycle.Inputs(kind(), target != null, company, choir, held, isBouncy(),
				isOnFire(), getAirSupply(), isDeadOrDying(), rolls));
		state = step.next();
		if (state.drownTime() > 0) {
			level.sendParticles(ParticleTypes.POOF, getX(), getEyeY(), getZ(), 0, getDeltaMovement().x, 0.1, getDeltaMovement().z, 1.0);
		}
		entityData.set(RETRACTION, state.retraction());
		moveHead(step.head());
		step.voices().forEach(this::say);
		step.events().forEach(event -> act(level, event, step.shot()));
	}

	/** The head is brought back to its limit from the body, then turns. */
	private void moveHead(Head head) {
		float body = bodyYaw();
		// Both yaws may have gone round: the head's is taken on the body's turn.
		float yaw = body + Mth.wrapDegrees(getYRot() - body);
		float limited = Math.clamp(yaw, body - TurretRule.HEAD_LIMIT, body + TurretRule.HEAD_LIMIT);
		Angles wanted = switch (head) {
			case Head.Stay() -> new Angles(limited, getXRot());
			case Head.FromBody(float side, float pitch) -> new Angles(body + side, pitch);
			case Head.AtTarget() -> target == null ? new Angles(limited, getXRot()) : towards(target);
		};
		Angles next = TurretRule.aim(yaw, getXRot(), wanted.yaw(), wanted.pitch(), body);
		turnHead(next.yaw(), next.pitch());
	}

	/** Where the head points for a target: at its middle, or at the portal it is seen through. */
	private Angles towards(Entity entity) {
		if (throughPortal != null) {
			return TurretRule.towards(throughPortal.x() - getX(), throughPortal.y() - getEyeY(), throughPortal.z() - getZ());
		}
		Vec3 way = entity.getBoundingBox().getCenter().subtract(getEyePosition());
		return TurretRule.towards(entity.getX() - getX(), way.y, entity.getZ() - getZ());
	}

	private void act(ServerLevel level, Event event, int shot) {
		switch (event) {
			case OPEN_SOUND -> playSound(PortalGunSounds.TURRET_DEPLOY_MOVE, PortalGunSounds.VOLUME_TURRET_DEPLOY_MOVE, 1.0F);
			case CLOSE_SOUND -> playSound(PortalGunSounds.TURRET_RETRACT_MOVE, PortalGunSounds.VOLUME_TURRET_RETRACT_MOVE, 1.0F);
			case FIRE -> {
				BulletRule.pair(shot).forEach(barrel -> TurretBulletEntity.fire(level, this, barrel));
				playSound(PortalGunSounds.TURRET_SHOOT, PortalGunSounds.VOLUME_TURRET_SHOOT, 1.0F / (random.nextFloat() * 0.2F + 0.9F));
			}
			case EXPLODE -> {
				level.explode(this, getX(), getY(), getZ(), TurretRule.EXPLOSION_POWER, Level.ExplosionInteraction.MOB);
				vanish(level);
			}
			case DROWNED -> vanish(level);
			case START_SONG -> startSong(level);
			case STOP_SONG -> stopSong(level);
		}
	}

	/** Gone in a puff, with no item. */
	private void vanish(ServerLevel level) {
		level.broadcastEntityEvent(this, EntityEvent.POOF);
		discard();
	}

	/** The bullet of another turret hit it: it is not hurt, and says so once in a while. */
	void shotAt() {
		state = state.shotAt();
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
		builder.define(HELD, false);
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
