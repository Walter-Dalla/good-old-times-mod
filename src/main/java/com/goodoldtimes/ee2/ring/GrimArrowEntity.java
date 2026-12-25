package com.goodoldtimes.ee2.ring;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.Ee2Rings;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The arrow of the Archangel's Smite: the game's own, that after a few ticks turns to the nearest creature it sees and
 * follows it without losing speed ({@code docs/modpack/equivalent-exchange-2-aneis.md}, "A flecha").
 */
public class GrimArrowEntity extends AbstractArrow {
	private static final float SPEED = 1.5F;
	private static final float DAMAGE = 4;
	private static final double GRAVITY = 0.03;
	/** How far around the box of another entity the arrow still hits it. */
	private static final float MARGIN = 0.3F;
	private static final double SIGHT = 16;
	/** It follows nothing up to this tick of its flight. */
	private static final int STRAIGHT_TICKS = 3;
	/** From this tick on it can hit who shot it. */
	private static final int OWNER_SAFE_TICKS = 5;
	/** From this tick on it can itself be hit. */
	private static final int OUT_OF_BOW_TICKS = 2;
	/** Damage of a blow that sends it back. */
	private static final float DEFLECTING_BLOW = 8;
	/** How far off its course a turn may be, drawn once for each arrow. */
	private final float spread = 0.35F + random.nextFloat() * 5.0F;

	private int flightTicks;
	private @Nullable LivingEntity target;

	public GrimArrowEntity(EntityType<? extends GrimArrowEntity> type, Level level) {
		super(type, level);
	}

	/** Shoots from the player's eyes where he looks; stuck in a block, the arrow can be taken as a plain one. */
	static void shoot(ServerLevel level, Player player) {
		GrimArrowEntity arrow = new GrimArrowEntity(Ee2Rings.GRIM_ARROW, level);
		arrow.setOwner(player);
		arrow.pickup = Pickup.ALLOWED;
		float yaw = player.getYRot() + arrow.random.nextFloat();
		float pitch = player.getXRot() + arrow.random.nextFloat();
		double side = yaw * Mth.DEG_TO_RAD;
		// The player of the original shot from 0.12 above his eyes.
		arrow.snapTo(player.getX() - Math.cos(side) * 0.16, player.getEyeY() + 0.12 - 0.1, player.getZ() - Math.sin(side) * 0.16, yaw, pitch);
		arrow.head(Vec3.directionFromRotation(pitch, yaw));
		level.addFreshEntity(arrow);
	}

	/**
	 * Lets go of an arrow at rest at {@code from}, with the sound of a bow: it falls for its first ticks and then goes
	 * for the nearest creature in sight. Nobody can take it afterwards.
	 *
	 * @param owner whom the arrow never follows and who is to blame for the blow; with null it may follow anyone, players too
	 */
	public static GrimArrowEntity shootAt(ServerLevel level, Vec3 from, @Nullable LivingEntity owner) {
		GrimArrowEntity arrow = new GrimArrowEntity(Ee2Rings.GRIM_ARROW, level);
		arrow.setOwner(owner);
		arrow.pickup = Pickup.DISALLOWED;
		arrow.setPos(from);
		level.addFreshEntity(arrow);
		level.playSound(null, from.x, from.y, from.z, SoundEvents.ARROW_SHOOT, SoundSource.BLOCKS, 0.8F, SwitchedItem.drawnPitch(level.getRandom(), 0.8F));
		return arrow;
	}

	@Override
	public void tick() {
		if (isInGround()) {
			flightTicks = 0;
			target = null;
		} else {
			flightTicks++;
			if (flightTicks > STRAIGHT_TICKS && level() instanceof ServerLevel) {
				follow();
			}
		}
		super.tick();
	}

	private void follow() {
		if (target == null || !canFollow(target)) {
			target = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SIGHT), this::canFollow).stream()
					.min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
		}
		if (target != null) {
			head(target.getBoundingBox().getCenter().subtract(position()));
		}
	}

	private boolean canFollow(LivingEntity entity) {
		return entity.isAlive() && entity != getOwner() && !entity.isSpectator() && !(entity instanceof ArmorStand) && entity.level() == level()
				&& level().clip(new ClipContext(position(), entity.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType()
						== HitResult.Type.MISS;
	}

	/** Turns to {@code direction} at full speed, a little off it. */
	private void head(Vec3 direction) {
		Vec3 course = direction.normalize().add(random.nextGaussian() * 0.0075 * spread, random.nextGaussian() * 0.0075 * spread,
				random.nextGaussian() * 0.0075 * spread);
		setDeltaMovement(course.scale(SPEED));
		setYRot((float) (Mth.atan2(course.x, course.z) * Mth.RAD_TO_DEG));
		setXRot((float) (Mth.atan2(course.y, course.horizontalDistance()) * Mth.RAD_TO_DEG));
		yRotO = getYRot();
		xRotO = getXRot();
		needsSync = true;
	}

	/** It loses no speed, not even in water. */
	@Override
	protected float getAirDrag() {
		return 1.0F;
	}

	@Override
	protected float getWaterInertia() {
		return 1.0F;
	}

	@Override
	protected double getDefaultGravity() {
		return target == null ? GRAVITY : 0;
	}

	@Override
	protected Collection<EntityHitResult> findHitEntities(Vec3 from, Vec3 to) {
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(level(), this, from, to,
				getBoundingBox().expandTowards(getDeltaMovement()).inflate(1.0), this::canHitEntity, MARGIN);
		return hit == null ? List.of() : List.of(hit);
	}

	@Override
	protected boolean canHitEntity(Entity entity) {
		return entity.isPickable() && !(entity instanceof GrimArrowEntity) && (entity != getOwner() || flightTicks >= OWNER_SAFE_TICKS)
				&& !(entity instanceof LivingEntity living && living.isDeadOrDying());
	}

	/** Always the same damage, and every arrow of a volley hurts a creature: it has no moment of rest between them. */
	@Override
	protected void onHitEntity(EntityHitResult hit) {
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		level.playSound(null, getX(), getY(), getZ(), SoundEvents.ARROW_HIT, getSoundSource(), 1.0F, 1.2F / (random.nextFloat() * 0.2F + 0.9F));
		Entity entity = hit.getEntity();
		DamageSource source = getOwner() instanceof LivingEntity owner ? damageSources().mobAttack(owner) : damageSources().arrow(this, null);
		if (entity instanceof LivingEntity living && !(living instanceof Player) && living.damageCooldownTime > 10) {
			// The rest goes on for other blows, and as in it the creature is not thrown back again.
			int rest = living.damageCooldownTime;
			Vec3 motion = living.getDeltaMovement();
			living.damageCooldownTime = 0;
			living.hurtServer(level, source, DAMAGE);
			living.damageCooldownTime = rest;
			living.setDeltaMovement(motion);
		} else {
			entity.hurtServer(level, source, DAMAGE);
		}
		discard();
	}

	@Override
	public boolean isPickable() {
		return isAlive() && !isInGround() && flightTicks >= OUT_OF_BOW_TICKS;
	}

	@Override
	public boolean isAttackable() {
		return true;
	}

	/** A strong blow sends the arrow where the attacker looks, and then after who shot it. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		Entity attacker = source.getEntity();
		if (amount < DEFLECTING_BLOW || isInGround() || attacker == null) {
			return false;
		}
		Pickup kept = pickup;
		target = getOwner() instanceof LivingEntity owner ? owner : null;
		setOwner(attacker);
		pickup = kept;
		setDeltaMovement(attacker.getLookAngle());
		needsSync = true;
		return true;
	}

	@Override
	protected ItemStack getDefaultPickupItem() {
		return new ItemStack(Items.ARROW);
	}
}
