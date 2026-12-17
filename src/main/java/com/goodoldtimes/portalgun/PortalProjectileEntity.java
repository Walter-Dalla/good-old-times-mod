package com.goodoldtimes.portalgun;

import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.ColourRule;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.goodoldtimes.portalgun.rule.ProjectileRule;
import com.goodoldtimes.portalgun.rule.SparkRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The shot of the portal gun ({@code docs/modpack/portal-gun.md}, section "Projétil"). It flies
 * {@link ProjectileRule#SPEED} blocks a tick in {@link ProjectileRule#STEPS} steps; the first
 * block it hits gets a portal of its key and colour, or the sparks of a refused shot, which a
 * dissolving field it enters gives too. The server
 * decides every hit, the client only moves it for the renderer. Not saved with the world.
 */
public class PortalProjectileEntity extends Entity {
	/** Colour of the shot, 0xRRGGBB, for the renderer. */
	private static final EntityDataAccessor<Integer> RGB = SynchedEntityData.defineId(PortalProjectileEntity.class, EntityDataSerializers.INT);

	private @Nullable ChannelKey key;
	private PortalColour colour = PortalColour.BLUE;

	public PortalProjectileEntity(EntityType<? extends PortalProjectileEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	/**
	 * A shot of {@code colour} for {@code key} from the eyes of {@code shooter}
	 * ({@link ProjectileRule#start}), added to the level.
	 */
	public static PortalProjectileEntity fire(ServerLevel level, LivingEntity shooter, ChannelKey key, PortalColour colour) {
		ProjectileRule.Start start = ProjectileRule.start(shooter.getX(), shooter.getEyeY(), shooter.getZ(), shooter.getYRot(), shooter.getXRot());
		ProjectileRule.Point position = start.position();
		ProjectileRule.Point velocity = start.velocity();
		return launch(level, new Vec3(position.x(), position.y(), position.z()), new Vec3(velocity.x(), velocity.y(), velocity.z()), key, colour);
	}

	/** A shot of {@code colour} for {@code key} at {@code position}, moving {@code velocity} a tick, added to the level. */
	public static PortalProjectileEntity launch(ServerLevel level, Vec3 position, Vec3 velocity, ChannelKey key, PortalColour colour) {
		PortalProjectileEntity shot = new PortalProjectileEntity(PortalGun.PORTAL_PROJECTILE, level);
		shot.key = key;
		shot.colour = colour;
		shot.entityData.set(RGB, ColourRule.rgb(key.channel(), colour, key.player()));
		shot.setPos(position);
		shot.setDeltaMovement(velocity);
		shot.setYRot(ProjectileRule.yaw(velocity.x, velocity.z));
		shot.setXRot(ProjectileRule.pitch(velocity.x, velocity.y, velocity.z));
		shot.setOldPosAndRot();
		level.addFreshEntity(shot);
		return shot;
	}

	/** The shot's colour as 0xRRGGBB ({@link ColourRule#rgb}). */
	public int rgb() {
		return entityData.get(RGB);
	}

	/** Which portal the shot opens. */
	public PortalColour colour() {
		return colour;
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) {
			setPos(position().add(getDeltaMovement()));
			return;
		}
		if (key == null) {
			discard();
			return;
		}
		Vec3 velocity = getDeltaMovement();
		Vec3 step = velocity.scale(1.0 / ProjectileRule.STEPS);
		for (int i = 0; i < ProjectileRule.STEPS; i++) {
			Vec3 from = position();
			if (level.getBlockState(blockPosition()).is(PortalGunFixtures.DISSOLVING_FIELD)) {
				refused(level, from);
				discard();
				return;
			}
			Vec3 to = from.add(step);
			BlockPos ahead = BlockPos.containing(to);
			if (!level.isInWorldBounds(ahead) || !level.isLoaded(ahead)) {
				discard();
				return;
			}
			BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
			if (hit.getType() != HitResult.Type.MISS) {
				if (level.getBlockState(hit.getBlockPos()).is(Blocks.IRON_BARS)) {
					ProjectileRule.Point past = ProjectileRule.afterPassThrough(point(hit.getLocation()), point(step));
					setPos(past.x(), past.y(), past.z());
					return;
				}
				hitBlock(level, hit, velocity);
				discard();
				return;
			}
			setPos(to);
			FluidState fluid = level.getFluidState(blockPosition());
			if (fluid.is(FluidTags.WATER)) {
				splash(level, velocity);
				discard();
				return;
			}
			if (fluid.is(FluidTags.LAVA)) {
				discard();
				return;
			}
		}
	}

	/** The portal of the hit face, with its sound, or the sparks and the sound of a refused shot. */
	private void hitBlock(ServerLevel level, BlockHitResult hit, Vec3 velocity) {
		Vec3 at = hit.getLocation();
		Optional<PortalNetwork.Opened> opened = PortalNetwork.of(level).open(level, key, colour, hit.getBlockPos(), hit.getDirection(),
				ProjectileRule.yaw(velocity.x, velocity.z));
		if (opened.isPresent()) {
			level.playSound(null, at.x, at.y, at.z, colour == PortalColour.BLUE ? PortalGunSounds.OPEN_BLUE : PortalGunSounds.OPEN_ORANGE,
					SoundSource.BLOCKS, PortalGunSounds.VOLUME_OPEN, 1.0F);
			return;
		}
		refused(level, at);
	}

	/** The sparks and the sound of a shot that opens nothing. */
	private void refused(ServerLevel level, Vec3 at) {
		// The colour option reads an alpha byte: the shot's colour is fully opaque.
		level.sendParticles(ColorParticleOption.create(PortalGun.PORTAL_SPARK, 0xFF000000 | rgb()), at.x, at.y, at.z, SparkRule.COUNT,
				0.0, 0.0, 0.0, 0.0);
		level.playSound(null, at.x, at.y, at.z, PortalGunSounds.INVALID_SURFACE, SoundSource.BLOCKS, PortalGunSounds.VOLUME_INVALID_SURFACE, 1.0F);
	}

	/** Four bubbles a quarter of the speed behind the shot, moving with it, and the game's splash. */
	private void splash(ServerLevel level, Vec3 velocity) {
		Vec3 behind = position().subtract(velocity.scale(0.25));
		for (int i = 0; i < 4; i++) {
			// A count of 0 sends the offsets as the particle's speed.
			level.sendParticles(ParticleTypes.BUBBLE, behind.x, behind.y, behind.z, 0, velocity.x, velocity.y, velocity.z, 1.0);
		}
		float volume = (float) Math.sqrt(velocity.x * velocity.x * 0.2 + velocity.y * velocity.y + velocity.z * velocity.z * 0.2) * 0.2F;
		float pitch = 1.0F + (random.nextFloat() - random.nextFloat()) * 0.4F;
		level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_SPLASH, SoundSource.NEUTRAL, volume, pitch);
	}

	private static ProjectileRule.Point point(Vec3 vector) {
		return new ProjectileRule.Point(vector.x, vector.y, vector.z);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(RGB, 0xFFFFFF);
	}

	/** Nothing hurts the shot. */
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
