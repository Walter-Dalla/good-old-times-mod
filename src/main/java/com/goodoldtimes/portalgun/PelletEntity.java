package com.goodoldtimes.portalgun;

import java.util.Comparator;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.PelletRule;
import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The energy pellet ({@code docs/modpack/portal-gun-energia.md}, section "Esfera de energia"): flies
 * straight with no gravity, turns back from block faces, kills the living thing it touches, knocks turrets over, stays in
 * a catcher it flies into and, when its life is over, fades, bursts and tells its launcher. The server decides everything; the client only moves it for the renderer.
 * Its box is flat, at the height its path is traced from.
 */
public class PelletEntity extends Entity {
	private static final String LAUNCHER = "launcher";
	private static final String BOUNCES = "bounces";
	private static final String HUM = "hum";
	/** How far the original draws a pellet: its box's mean side, 64 blocks for each block of it, ten times that. */
	private static final double VIEW_DISTANCE = 170.0;
	/** How far behind the pellet its puffs and its bubble appear, in ticks of flight. */
	private static final double TRAIL = 0.25;
	/** A fading pellet leaves one puff fewer than its fade counter divided by this. */
	private static final int PUFF_PERIOD = 4;

	/** A player touched leaves with the pellet's horizontal speed times this, and this much faster upward. */
	private static final double PLAYER_PUSH = 5.0;
	private static final double PLAYER_LIFT = 0.42;

	/** The cloud a radio goes in: as many puffs as a creature's. */
	private static final int RADIO_PUFFS = 20;
	private static final double PUFF_SPEED = 0.02;

	/** The fade counter, for the renderer. */
	private static final EntityDataAccessor<Integer> FADE = SynchedEntityData.defineId(PelletEntity.class, EntityDataSerializers.INT);
	/** {@link #bounces} as of its last bounce, for the renderer; not saved, so 0 after a reload until it bounces again. */
	private static final EntityDataAccessor<Integer> SHOWN_BOUNCES = SynchedEntityData.defineId(PelletEntity.class, EntityDataSerializers.INT);

	private @Nullable BlockPos launcher;
	private int bounces;
	/** The next piece of the hum. */
	private int hum = 1;
	/** Ticks of flight; not saved, as in the original. */
	private int age;
	private PelletRule.Fade fade = PelletRule.Fade.NONE;

	public PelletEntity(EntityType<? extends PelletEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	/**
	 * A pellet that leaves the block at {@code from} toward {@code facing}, added to the level.
	 *
	 * @param launcher the launcher told when the pellet ends, null = none
	 */
	public static PelletEntity launch(ServerLevel level, BlockPos from, Direction facing, @Nullable BlockPos launcher) {
		PelletEntity pellet = new PelletEntity(PortalGunEnergy.ENERGY_PELLET, level);
		pellet.launcher = launcher;
		pellet.setPos(vector(PelletRule.start(facing.get3DDataValue(), from.getX(), from.getY(), from.getZ())));
		pellet.setDeltaMovement(vector(PelletRule.velocity(facing.get3DDataValue())));
		pellet.setOldPosAndRot();
		level.addFreshEntity(pellet);
		return pellet;
	}

	/** The fade counter, 0 … {@link PelletRule#FADE}; known to the client. */
	public int fadeTicks() {
		return entityData.get(FADE);
	}

	/** How many times the pellet turned back. */
	public int bounces() {
		return bounces;
	}

	/** How many times the pellet turned back, as of its last bounce since it was loaded; known to the client. */
	public int shownBounces() {
		return entityData.get(SHOWN_BOUNCES);
	}

	/** A heat beam crosses the pellet this tick: it lives while the beam does so, and ends soon after. */
	public void beamTouch() {
		setFade(fade.crossedByBeam());
	}

	/** It crossed a portal pair: its bounces are counted from 0 again. */
	void leftAPortal() {
		bounces = 0;
	}

	/** The pellet goes back the way it came, which counts as a bounce. */
	public void turnBack() {
		bounced(getDeltaMovement().reverse());
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			serverTick(level);
		}
		if (!isRemoved()) {
			setPos(position().add(getDeltaMovement()));
		}
	}

	/** What is on the way, the end of life, the hum, then water and lava; the pellet moves after it, at its new speed. */
	private void serverTick(ServerLevel level) {
		meetWhatIsAhead(level);
		if (isRemoved()) {
			return;
		}
		PelletRule.Fade next = fade.step(PelletRule.fades(bounces, distanceFromLauncher(), age));
		if (next != fade) {
			setFade(next);
			for (int i = 1; i < next.ticks() / PUFF_PERIOD; i++) {
				trail(level, ParticleTypes.POOF);
			}
			if (next.ended()) {
				burst(level, PortalGunSounds.VOLUME_PELLET_BURST);
				return;
			}
		}
		age++;
		if (age % PelletRule.HUM_PERIOD == 0) {
			play(PortalGunSounds.PELLET_HUM.get(hum - 1), PortalGunSounds.VOLUME_PELLET_HUM, 1.0F);
			hum = PelletRule.nextHum(hum);
		}
		boolean inWater = isIn(level, FluidTags.WATER);
		if (PelletRule.endsAtOnce(inWater, isIn(level, FluidTags.LAVA))) {
			if (inWater) {
				trail(level, ParticleTypes.BUBBLE);
			}
			burst(level, PortalGunSounds.VOLUME_PELLET_BURST);
		}
	}

	private void meetWhatIsAhead(ServerLevel level) {
		Vec3 from = position();
		Vec3 to = from.add(getDeltaMovement());
		Optional<BlockHitResult> face = PortalGunEnergy.trace(level, from, to,
				(state, hit) -> isCatcher(state) && meetCatcher(state, hit) == PelletRule.Catch.PASS);
		Vec3 end = face.map(BlockHitResult::getLocation).orElse(to);
		Optional<PortalGunEnergy.Met> nearest = PortalGunEnergy.entitiesOnTheWay(level, this, from, end).stream()
				.min(Comparator.comparingDouble(met -> met.at().distanceToSqr(from)));
		if (nearest.isPresent()) {
			// As in the original, the block face of this tick does not count then, whatever the entity is.
			meetEntity(level, nearest.get().entity());
			return;
		}
		face.ifPresent(hit -> meetBlock(level, hit));
	}

	/** Any other thing, a boat or a cart, does not touch the pellet. */
	private void meetEntity(ServerLevel level, Entity entity) {
		switch (entity) {
			case TurretEntity turret when turret.isHeld() -> turnBack();
			case TurretEntity turret -> turret.knockOver();
			case LivingEntity living -> kill(level, living);
			case RadioEntity radio -> destroy(level, radio);
			case GrabbedBlockEntity block -> turnBack();
			case CubeEntity cube -> {
				Vec3 velocity = getDeltaMovement();
				bounced(vector(PelletRule.bounceOffCube(getX() - cube.getX(), getZ() - cube.getZ(), velocity.x, velocity.y, velocity.z,
						cube.getYRot())));
			}
			default -> { }
		}
	}

	/** The radio dies as a creature does, in a puff, and leaves its item. */
	private void destroy(ServerLevel level, RadioEntity radio) {
		Vec3 middle = radio.getBoundingBox().getCenter();
		double reach = radio.getBbWidth() / 2.0;
		level.sendParticles(ParticleTypes.POOF, middle.x, middle.y, middle.z, RADIO_PUFFS, reach, reach, reach, PUFF_SPEED);
		radio.hurtServer(level, level.damageSources().thrown(this, null), PelletRule.KILL_DAMAGE);
		radio.discard();
		burst(level, PortalGunSounds.VOLUME_PELLET_BURST_KILL);
	}

	private static boolean isCatcher(BlockState state) {
		return state.getBlock() instanceof PelletDeviceBlock device && device.kind() == PelletDeviceBlock.Kind.CATCHER;
	}

	private PelletRule.Catch meetCatcher(BlockState state, BlockHitResult hit) {
		Vec3 velocity = getDeltaMovement();
		return PelletRule.catcher(
				PelletRule.speedIntoFace(state.getValue(FaceDeviceBlock.FACING).get3DDataValue(), velocity.x, velocity.y, velocity.z),
				FaceDeviceBlock.isActive(state), blockPosition().equals(hit.getBlockPos()));
	}

	/** A catcher that can takes the pellet, whose launcher is not told; any other face turns it back. */
	private void meetBlock(ServerLevel level, BlockHitResult hit) {
		BlockState state = level.getBlockState(hit.getBlockPos());
		if (isCatcher(state) && meetCatcher(state, hit) == PelletRule.Catch.CATCH
				&& level.getBlockEntity(hit.getBlockPos()) instanceof PelletDeviceBlockEntity catcher) {
			catcher.take(level, launcher);
			play(PortalGunSounds.PELLET_CAUGHT, PortalGunSounds.VOLUME_PELLET_CAUGHT, randomPitch());
			discard();
			return;
		}
		bounceOff(hit);
	}

	/**
	 * {@link PelletRule#KILL_MODE}: the living thing is left with a health of 1 and then hurt, which
	 * kills it with the game's own death sound and drops. A player is thrown along the pellet's way;
	 * anything else is gone at once in a puff, dead or not.
	 */
	private void kill(ServerLevel level, LivingEntity living) {
		if (living.isAlive()) {
			living.setHealth(1.0F);
			living.hurtServer(level, level.damageSources().thrown(this, null), PelletRule.KILL_DAMAGE);
		}
		if (living instanceof Player) {
			Vec3 velocity = getDeltaMovement();
			living.setDeltaMovement(velocity.x * PLAYER_PUSH, PortalTravel.movement(living).y + PLAYER_LIFT, velocity.z * PLAYER_PUSH);
			if (living instanceof ServerPlayer player) {
				player.connection.send(new ClientboundSetEntityMotionPacket(player));
			}
			burst(level, PortalGunSounds.VOLUME_PELLET_BURST);
			return;
		}
		level.broadcastEntityEvent(living, EntityEvent.POOF);
		living.discard();
		burst(level, PortalGunSounds.VOLUME_PELLET_BURST_KILL);
	}

	private void bounceOff(BlockHitResult hit) {
		Vec3 velocity = getDeltaMovement();
		bounced(vector(PelletRule.bounce(velocity.x, velocity.y, velocity.z, hit.getDirection().get3DDataValue())));
	}

	private void bounced(Vec3 velocity) {
		setDeltaMovement(velocity);
		bounces++;
		entityData.set(SHOWN_BOUNCES, bounces);
		play(PortalGunSounds.PELLET_BOUNCE, PortalGunSounds.VOLUME_PELLET_BOUNCE, randomPitch());
	}

	/** From the corner of the launcher's cell, as the original measures it; 0 for a pellet of no launcher. */
	private double distanceFromLauncher() {
		return launcher == null ? 0.0 : position().distanceTo(Vec3.atLowerCornerOf(launcher));
	}

	private void setFade(PelletRule.Fade fade) {
		this.fade = fade;
		entityData.set(FADE, fade.ticks());
	}

	/** In another level the launcher's position means another block, so the pellet has no launcher there. */
	@Override
	public void restoreFrom(Entity old) {
		super.restoreFrom(old);
		if (old.level() != level()) {
			launcher = null;
		}
	}

	/**
	 * The pellet ends with its sound and its launcher starts the refire delay. The launcher is told
	 * however far it is, as in the original, even if its chunk must be loaded for it: one never told
	 * would wait for ever.
	 */
	private void burst(ServerLevel level, float volume) {
		play(PortalGunSounds.PELLET_BURST, volume, randomPitch());
		discard();
		if (launcher != null && level.getBlockEntity(launcher) instanceof PelletDeviceBlockEntity device) {
			device.pelletEnded();
		}
	}

	private boolean isIn(ServerLevel level, TagKey<Fluid> tag) {
		BlockPos cell = blockPosition();
		FluidState fluid = level.getFluidState(cell);
		return fluid.is(tag) && getY() < cell.getY() + fluid.getHeight(level, cell);
	}

	/** One particle a little behind the pellet, moving with it. */
	private void trail(ServerLevel level, SimpleParticleType particle) {
		Vec3 velocity = getDeltaMovement();
		Vec3 behind = position().subtract(velocity.scale(TRAIL));
		// A count of 0 sends the offsets as the particle's speed.
		level.sendParticles(particle, behind.x, behind.y, behind.z, 0, velocity.x, velocity.y, velocity.z, 1.0);
	}

	private void play(SoundEvent sound, float volume, float pitch) {
		level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.BLOCKS, volume, pitch);
	}

	private float randomPitch() {
		return 1.0F / (random.nextFloat() * 0.2F + 0.9F);
	}

	private static Vec3 vector(Point point) {
		return new Vec3(point.x(), point.y(), point.z());
	}

	/** As in the original, the pellet can be aimed at, though nothing hurts it. */
	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < VIEW_DISTANCE * VIEW_DISTANCE;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(FADE, 0);
		builder.define(SHOWN_BOUNCES, 0);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		launcher = input.read(LAUNCHER, BlockPos.CODEC).orElse(null);
		bounces = input.getIntOr(BOUNCES, 0);
		hum = Math.clamp(input.getIntOr(HUM, 1), 1, PelletRule.HUM_PIECES);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.storeNullable(LAUNCHER, BlockPos.CODEC, launcher);
		output.putInt(BOUNCES, bounces);
		output.putInt(HUM, hum);
	}
}
