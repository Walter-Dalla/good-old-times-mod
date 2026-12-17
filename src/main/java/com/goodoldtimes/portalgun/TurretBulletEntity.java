package com.goodoldtimes.portalgun;

import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.rule.BulletRule;
import com.goodoldtimes.portalgun.rule.ProjectileRule;
import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A guard turret's bullet ({@code docs/modpack/portal-gun-torretas.md}, section "Bala"). The server
 * decides what it meets, through {@link BulletRule}; the client only moves it for the renderer. Not
 * saved with the world.
 */
public class TurretBulletEntity extends Entity {
	/** The game's glass sound is this loud. */
	private static final float GLASS_VOLUME = 0.1F;
	/** A bubble is left this much of the speed behind. */
	private static final double BUBBLE_BEHIND = 0.25;
	/** A cell of a dissolving field, named by its id. */
	private static final ResourceKey<Block> FIELD = ResourceKey.create(Registries.BLOCK, GoodOldTimes.id("dissolving_field"));

	private @Nullable TurretEntity turret;
	private int age;

	public TurretBulletEntity(EntityType<? extends TurretBulletEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	/** The bullet of {@code barrel} of {@code turret}, along its head's look with the rule's spread, added to the level. */
	static TurretBulletEntity fire(ServerLevel level, TurretEntity turret, int barrel) {
		Point start = BulletRule.start(turret.bodyYaw(), turret.getYRot(), turret.getXRot(), barrel);
		Point velocity = BulletRule.direction(turret.getYRot(), turret.getXRot(), turret.getRandom().nextGaussian(),
				turret.getRandom().nextGaussian(), turret.getRandom().nextGaussian());
		return launch(level, turret, turret.position().add(vec(start)), vec(velocity));
	}

	/** A bullet of {@code turret} at {@code position}, moving {@code velocity} a tick, added to the level. */
	public static TurretBulletEntity launch(ServerLevel level, TurretEntity turret, Vec3 position, Vec3 velocity) {
		TurretBulletEntity bullet = new TurretBulletEntity(PortalGunTurrets.TURRET_BULLET, level);
		bullet.turret = turret;
		bullet.setPos(position);
		bullet.setDeltaMovement(velocity);
		bullet.setYRot(ProjectileRule.yaw(velocity.x, velocity.z));
		bullet.setXRot(ProjectileRule.pitch(velocity.x, velocity.y, velocity.z));
		bullet.setOldPosAndRot();
		level.addFreshEntity(bullet);
		return bullet;
	}

	@Override
	public void tick() {
		super.tick();
		Vec3 velocity = getDeltaMovement();
		if (!(level() instanceof ServerLevel level)) {
			setPos(position().add(velocity));
			return;
		}
		if (turret == null || !level.hasChunkAt(BlockPos.containing(position().add(velocity)))) {
			discard();
			return;
		}
		if (age == 0) {
			setPos(position().add(velocity.scale(1.0 / BulletRule.FIRST_STEP)));
			if (level.getBlockState(blockPosition()).is(ConventionalBlockTags.GLASS_BLOCKS)) {
				discard();
				return;
			}
		}
		// On the tick its age ends it, its way is still looked at once more, as in the original.
		boolean ends = BulletRule.expired(age) | meet(level, turret, velocity);
		FluidState fluid = fluidAround(level);
		if (BulletRule.endsIn(fluid.is(FluidTags.WATER), fluid.is(FluidTags.LAVA))) {
			if (fluid.is(FluidTags.WATER)) {
				Vec3 behind = position().subtract(velocity.scale(BUBBLE_BEHIND));
				// A count of 0 sends the offsets as the particle's speed.
				level.sendParticles(ParticleTypes.BUBBLE, behind.x, behind.y, behind.z, 0, velocity.x, velocity.y, velocity.z, 1.0);
			}
			ends = true;
		}
		if (ends) {
			discard();
			return;
		}
		setPos(position().add(velocity));
		age++;
	}

	/** The fluid the bullet is in: none above the surface, and none in iron bars, which it passes wet or dry. */
	private FluidState fluidAround(ServerLevel level) {
		BlockPos cell = blockPosition();
		FluidState fluid = level.getFluidState(cell);
		boolean inside = getY() < cell.getY() + fluid.getHeight(level, cell) && !level.getBlockState(cell).is(Blocks.IRON_BARS);
		return inside ? fluid : Fluids.EMPTY.defaultFluidState();
	}

	/**
	 * The first block on this tick's way, then the nearest entity before it.
	 *
	 * @return whether the bullet ends there
	 */
	private boolean meet(ServerLevel level, TurretEntity turret, Vec3 velocity) {
		Vec3 from = position();
		Vec3 to = from.add(velocity);
		BlockHitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, this));
		boolean blockHit = block.getType() != HitResult.Type.MISS;
		Met met = nearest(level, turret, from, blockHit ? block.getLocation() : to);
		if (met != null) {
			return hitEntity(level, turret, met.entity(), met.at());
		}
		return blockHit && hitBlock(level, block, velocity);
	}

	/** An entity on the way, and where the way crosses its box. */
	private record Met(Entity entity, Vec3 at) {
	}

	/** The nearest entity whose box, grown by {@link BulletRule#MARGIN}, the way crosses. */
	private @Nullable Met nearest(ServerLevel level, TurretEntity turret, Vec3 from, Vec3 to) {
		AABB around = getBoundingBox().expandTowards(to.subtract(from)).inflate(BulletRule.MARGIN);
		Met nearest = null;
		double distance = Double.MAX_VALUE;
		for (Entity other : level.getEntities(this, around, other -> other.isPickable() && other != turret && !(other instanceof AbstractArrow))) {
			AABB box = other.getBoundingBox().inflate(BulletRule.MARGIN);
			// From inside the box it is met on its way out.
			Optional<Vec3> hit = box.contains(from) ? box.clip(to, from) : box.clip(from, to);
			if (hit.isPresent() && from.distanceTo(hit.get()) < distance) {
				nearest = new Met(other, hit.get());
				distance = from.distanceTo(hit.get());
			}
		}
		return nearest;
	}

	/** What {@code entity} is to a bullet: the one place that decides it. */
	private static BulletRule.Kind classify(Entity entity) {
		return switch (entity) {
			case Player player -> BulletRule.Kind.PLAYER;
			case TurretEntity other -> BulletRule.Kind.TURRET;
			case LivingEntity living -> BulletRule.Kind.LIVING;
			default -> BulletRule.Kind.OTHER;
		};
	}

	private boolean hitEntity(ServerLevel level, TurretEntity turret, Entity entity, Vec3 at) {
		BulletRule.EntityHit hit = BulletRule.onEntity(classify(entity), random.nextInt(BulletRule.HIT_CHANCE), random.nextInt(BulletRule.PASS_CHANCE));
		switch (hit) {
			case HURT -> {
				entity.hurtServer(level, level.damageSources().mobAttack(turret), BulletRule.DAMAGE);
				level.playSound(null, at.x, at.y, at.z, PortalGunSounds.TURRET_BULLET_HIT, getSoundSource(),
						PortalGunSounds.VOLUME_TURRET_BULLET_HIT, 1.0F);
			}
			case WHIZZ -> {
				if (entity instanceof ServerPlayer player) {
					player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(PortalGunSounds.TURRET_BULLET_PASS),
							getSoundSource(), player.getX(), player.getY(), player.getZ(), PortalGunSounds.VOLUME_TURRET_BULLET_PASS, 1.0F,
							random.nextLong()));
				}
			}
			case FRIENDLY -> {
				if (entity instanceof TurretEntity other) {
					other.shotAt();
				}
			}
			case RICOCHET -> level.playSound(null, at.x, at.y, at.z, PortalGunSounds.TURRET_RICOCHET, getSoundSource(),
					PortalGunSounds.VOLUME_TURRET_RICOCHET, BulletRule.ENTITY_RICOCHET_PITCH);
			case MISS, PASS -> { }
		}
		return hit.ends();
	}

	private static BulletRule.BlockKind classify(BlockState state) {
		if (state.is(Blocks.IRON_BARS)) {
			return BulletRule.BlockKind.IRON_BARS;
		}
		if (state.is(ConventionalBlockTags.GLASS_BLOCKS) || state.is(ConventionalBlockTags.GLASS_PANES) || state.is(Blocks.GLOWSTONE)) {
			return BulletRule.BlockKind.GLASS;
		}
		return state.is(FIELD) ? BulletRule.BlockKind.FIELD : BulletRule.BlockKind.OTHER;
	}

	private boolean hitBlock(ServerLevel level, BlockHitResult block, Vec3 velocity) {
		BlockState state = level.getBlockState(block.getBlockPos());
		Vec3 at = block.getLocation();
		BulletRule.BlockHit hit = BulletRule.onBlock(classify(state));
		switch (hit) {
			case PASS -> setPos(vec(BulletRule.pastBars(point(at), point(velocity))));
			case GLASS -> SoundEvents.GLASS.breakSound().ifPresent(sound -> level.playSound(null, at.x, at.y, at.z, sound, getSoundSource(),
					GLASS_VOLUME, 1.0F + (random.nextFloat() - random.nextFloat()) * 0.2F));
			case RICOCHET -> level.playSound(null, at.x, at.y, at.z, PortalGunSounds.TURRET_RICOCHET, getSoundSource(),
					PortalGunSounds.VOLUME_TURRET_RICOCHET, 1.0F);
			case SILENT -> { }
		}
		if (hit.ends()) {
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
		}
		return hit.ends();
	}

	private static Point point(Vec3 vector) {
		return new Point(vector.x, vector.y, vector.z);
	}

	private static Vec3 vec(Point point) {
		return new Vec3(point.x(), point.y(), point.z());
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}

	/** Nothing hurts a bullet. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}
}
