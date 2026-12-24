package com.goodoldtimes.wirelessredstone;

import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.wirelessredstone.JamServer.InRange;
import com.goodoldtimes.wirelessredstone.ether.RepRule;
import com.goodoldtimes.wirelessredstone.ether.RepRule.Volley;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The redstone ether pulse in the air ({@code docs/modpack/wireless-redstone.md}, section "Rastreador e
 * REP no mundo"): it flies as a snowball and, on whatever it hits, lets out the bolts {@link RepRule} counts.
 */
public class RepEntity extends ThrowableItemProjectile {
	static final float SIZE = 0.25F;
	private static final float SPEED = 1.5F;
	private static final float SPREAD = 1.0F;
	private static final double GRAVITY = 0.03;
	/** Share of the speed left after each tick, in the air and in water. */
	private static final float AIR_DRAG = 0.99F;
	private static final float WATER_DRAG = 0.8F;
	/** How far from the eyes it starts: to the side of the hand, and down from where the tracker does. */
	private static final double ASIDE = 0.16;
	private static final double DOWN = 0.1;

	/** Where it was before the move of this tick: it goes off there, not on the thing it hits. */
	private Vec3 tickStart = Vec3.ZERO;

	public RepEntity(EntityType<? extends RepEntity> type, Level level) {
		super(type, level);
	}

	/** One as it leaves the hand, added to the level. */
	static RepEntity throwFrom(ServerLevel level, LivingEntity thrower) {
		float yaw = thrower.getYRot() * Mth.DEG_TO_RAD;
		Vec3 from = new Vec3(thrower.getX() - Mth.cos(yaw) * ASIDE, thrower.getEyeY() + TrackerEntity.ABOVE_EYES - DOWN,
				thrower.getZ() - Mth.sin(yaw) * ASIDE);
		return launch(level, thrower, from, thrower.getLookAngle());
	}

	/** One just thrown from {@code from} the way of {@code direction}, added to the level. */
	public static RepEntity launch(ServerLevel level, @Nullable LivingEntity thrower, Vec3 from, Vec3 direction) {
		RepEntity rep = new RepEntity(WirelessEntities.REP_ENTITY, level);
		rep.setOwner(thrower);
		rep.setPos(from);
		rep.shoot(direction.x, direction.y, direction.z, SPEED, SPREAD);
		// The game slows it down before each move and the original after it: this makes the first move the one it was thrown with.
		rep.setDeltaMovement(rep.getDeltaMovement().add(0.0, GRAVITY, 0.0).scale(1.0 / AIR_DRAG));
		level.addFreshEntity(rep);
		return rep;
	}

	/** The one a player has in the air, or null. */
	static @Nullable RepEntity thrownBy(ServerLevel level, Entity thrower) {
		List<? extends RepEntity> flying = level.getEntities(EntityTypeTest.forExactClass(RepEntity.class), rep -> rep.ownedBy(thrower));
		return flying.isEmpty() ? null : flying.getFirst();
	}

	@Override
	protected Item getDefaultItem() {
		return WirelessEntities.REP;
	}

	/** The game takes it off before the drag of the same tick, and the original after it. */
	@Override
	protected double getDefaultGravity() {
		return GRAVITY / (isInWater() ? WATER_DRAG : AIR_DRAG);
	}

	@Override
	protected float getAirDrag() {
		return AIR_DRAG;
	}

	@Override
	public void tick() {
		tickStart = position();
		super.tick();
		if (level() instanceof ServerLevel level && !isRemoved() && meetsBlock(level)) {
			detonateFrom(level, tickStart);
		}
	}

	/**
	 * Whether the move of this tick went through a block that the game lets it pass, as a plant or a torch:
	 * the original stopped at everything but fire and liquids.
	 */
	private boolean meetsBlock(ServerLevel level) {
		BlockHitResult hit = level.clip(new ClipContext(tickStart, position(), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, this));
		return hit.getType() == HitResult.Type.BLOCK && !level.getBlockState(hit.getBlockPos()).is(BlockTags.FIRE);
	}

	@Override
	protected void onHit(HitResult hit) {
		super.onHit(hit);
		if (level() instanceof ServerLevel level) {
			detonateFrom(level, tickStart);
		}
	}

	/** Goes off where it is; returns what it let out. */
	public Volley detonate() {
		return level() instanceof ServerLevel level ? detonateFrom(level, position()) : new Volley(0, 0, 0);
	}

	private Volley detonateFrom(ServerLevel level, Vec3 from) {
		if (isRemoved()) {
			return new Volley(0, 0, 0);
		}
		InRange found = JamServer.inRange(level, from);
		Volley volley = RepRule.volley(found.creatures().size(), found.nodes().size());
		for (LivingEntity creature : found.creatures().subList(0, volley.creatures())) {
			for (int bolt = 0; bolt < RepRule.BOLTS_PER_CREATURE; bolt++) {
				BoltServer.fire(level, from, JamServer.aim(creature), null);
			}
		}
		for (BlockPos node : found.nodes().subList(0, volley.nodes())) {
			BoltServer.fire(level, from, Vec3.atCenterOf(node), node);
		}
		RandomGenerator places = new Random(level.getRandom().nextLong());
		for (int stray = 0; stray < volley.strays(); stray++) {
			BoltServer.fire(level, from, from.add(RepRule.stray(places), RepRule.stray(places), RepRule.stray(places)), null);
		}
		discard();
		return volley;
	}

	/** In 1.2.5 only a player goes through a portal. */
	@Override
	public boolean canUsePortal(boolean ignorePassenger) {
		return false;
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return true;
	}
}
