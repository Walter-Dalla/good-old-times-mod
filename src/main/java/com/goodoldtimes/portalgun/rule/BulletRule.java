package com.goodoldtimes.portalgun.rule;

import java.util.List;

import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;

/**
 * A turret's bullet, with no game class: the barrels it leaves from, its speed, its life and what it
 * does to what it meets. The spec is the section "Bala" of {@code docs/modpack/portal-gun-torretas.md}.
 */
public final class BulletRule {
	/** Width of a bullet's box. */
	public static final float WIDTH = 0.0625F;
	/** Height of a bullet's box. */
	public static final float HEIGHT = 0.03125F;
	/** Blocks per tick, before the spread. */
	public static final float SPEED = 3.999F;
	/** Damage to a living thing, with the turret as the attacker. */
	public static final int DAMAGE = 2;
	/** Age, in ticks, after which a bullet is gone: the turret's range and 5 more blocks, at 4 a tick. */
	public static final int LIFE = (int) Math.ceil((TurretRule.RANGE + 5.0) / 4.0);
	/** Spread of the direction per axis, for a gaussian of 1; multiplied by {@link #SPREAD_FACTOR}. */
	public static final float SPREAD = 0.0075F;
	/** Factor on {@link #SPREAD}. */
	public static final float SPREAD_FACTOR = 2.8F;
	/** Blocks between a barrel and the middle of the body, sideways. */
	public static final double SIDE = 0.23;
	/** Blocks between a barrel and the height of the eye, up or down. */
	public static final double RISE = 0.06;
	/** Blocks from the barrel to the place the bullet is born at, along the head's look. */
	public static final double MUZZLE = 0.75;
	/** On its first tick the bullet first moves its speed over this. */
	public static final double FIRST_STEP = 16.0;
	/** Through iron bars the bullet goes on its speed over this past the hit. */
	public static final double BARS_STEP = 10.0;
	/** A living thing is hurt by 1 hit in this many. */
	public static final int HIT_CHANCE = 5;
	/** A player who is not hurt hears the bullet pass 1 time in this many. */
	public static final int PASS_CHANCE = 4;
	/** Ticks of the timer of a turret hit by another turret. */
	public static final int FRIENDLY_FIRE_TICKS = TurretCycle.FRIENDLY_FIRE_TICKS;
	/** Pitch of the ricochet off a cube or the radio; 1 off a block. */
	public static final float ENTITY_RICOCHET_PITCH = 1.3F;
	/** How much an entity's box grows on every side for a bullet. */
	public static final double MARGIN = 0.3;

	private BulletRule() {
	}

	/** The two barrels of a shot: the upper ones (1 and 3) on even shot numbers, the lower ones (2 and 4) on odd. */
	public static List<Integer> pair(int shotNumber) {
		return shotNumber % 2 == 0 ? List.of(1, 3) : List.of(2, 4);
	}

	/**
	 * A barrel, from the turret's feet.
	 *
	 * @param bodyYaw the body's, not the head's, in degrees
	 * @param index   1 upper left, 2 lower left, 3 upper right, 4 lower right, seen from the turret
	 */
	public static Point barrel(float bodyYaw, int index) {
		double side = index <= 2 ? SIDE : -SIDE;
		double rise = index % 2 == 1 ? RISE : -RISE;
		double radians = Math.toRadians(bodyYaw);
		return new Point(side * Math.cos(radians), TurretRule.EYE_HEIGHT + rise, side * Math.sin(radians));
	}

	/** Where a bullet is born, from the turret's feet: {@link #MUZZLE} ahead of its barrel, where the head looks. */
	public static Point start(float bodyYaw, float yaw, float pitch, int index) {
		Point barrel = barrel(bodyYaw, index);
		Point look = look(yaw, pitch);
		return new Point(barrel.x() + look.x() * MUZZLE, barrel.y() + look.y() * MUZZLE, barrel.z() + look.z() * MUZZLE);
	}

	/**
	 * A bullet's velocity: {@link #SPEED} along the head's look, each axis of the unit direction moved
	 * by its gaussian. The length changes with the spread.
	 *
	 * @param yaw    the head's, in degrees
	 * @param pitch  the head's, negative = up
	 * @param gaussX standard gaussian, as the other two
	 */
	public static Point direction(float yaw, float pitch, double gaussX, double gaussY, double gaussZ) {
		Point look = look(yaw, pitch);
		return new Point(spread(look.x(), gaussX), spread(look.y(), gaussY), spread(look.z(), gaussZ));
	}

	private static Point look(float yaw, float pitch) {
		return ProjectileRule.start(0.0, 0.0, 0.0, yaw, pitch).direction();
	}

	private static double spread(double axis, double gauss) {
		return (axis + gauss * SPREAD * SPREAD_FACTOR) * SPEED;
	}

	/** Whether a bullet of this age, 0 on its first tick, is gone. */
	public static boolean expired(int age) {
		return age > LIFE;
	}

	/** What an entity is to a bullet. Items, arrows and the turret that fired are never met. */
	public enum Kind {
		LIVING,
		PLAYER,
		TURRET,
		/** A test cube or the radio. */
		HARD,
		/** The gun pedestal and everything else that is not alive: boat, minecart, grabbed block. */
		OTHER
	}

	/** What a bullet does to the entity it meets. */
	public enum EntityHit {
		/** {@link #DAMAGE} and the hit sound. */
		HURT(true),
		/** Nothing but the passing sound, for that player. */
		WHIZZ(true),
		/** Nothing at all. */
		MISS(true),
		/** The turret's friendly-fire timer starts, {@link TurretCycle.State#shotAt}. */
		FRIENDLY(true),
		/** The ricochet sound at {@link #ENTITY_RICOCHET_PITCH}. */
		RICOCHET(true),
		/** The bullet flies on; a block met in the same tick does not count. */
		PASS(false);

		private final boolean ends;

		EntityHit(boolean ends) {
			this.ends = ends;
		}

		/** Whether the bullet is gone. */
		public boolean ends() {
			return ends;
		}
	}

	/**
	 * A bullet meets an entity.
	 *
	 * @param hurtRoll uniform in 0 … {@link #HIT_CHANCE} - 1; 0 hurts
	 * @param passRoll uniform in 0 … {@link #PASS_CHANCE} - 1; 0 is heard
	 */
	public static EntityHit onEntity(Kind kind, int hurtRoll, int passRoll) {
		return switch (kind) {
			case LIVING -> hurtRoll == 0 ? EntityHit.HURT : EntityHit.MISS;
			case PLAYER -> hurtRoll == 0 ? EntityHit.HURT : passRoll == 0 ? EntityHit.WHIZZ : EntityHit.MISS;
			case TURRET -> EntityHit.FRIENDLY;
			case HARD -> EntityHit.RICOCHET;
			case OTHER -> EntityHit.PASS;
		};
	}

	/** What a block is to a bullet. */
	public enum BlockKind {
		IRON_BARS,
		/** Glass, panes and glowstone. */
		GLASS,
		/** A cell of a dissolving field. */
		FIELD,
		OTHER
	}

	/** What a bullet does to the block it meets. Every one that ends it shows the block's break particle. */
	public enum BlockHit {
		/** The bullet goes on from {@link #pastBars}. */
		PASS(false),
		/** The game's glass sound, at 0.1. */
		GLASS(true),
		/** No sound. */
		SILENT(true),
		/** The ricochet sound, at 0.05. */
		RICOCHET(true);

		private final boolean ends;

		BlockHit(boolean ends) {
			this.ends = ends;
		}

		/** Whether the bullet is gone. */
		public boolean ends() {
			return ends;
		}
	}

	/** A bullet meets a block. */
	public static BlockHit onBlock(BlockKind kind) {
		return switch (kind) {
			case IRON_BARS -> BlockHit.PASS;
			case GLASS -> BlockHit.GLASS;
			case FIELD -> BlockHit.SILENT;
			case OTHER -> BlockHit.RICOCHET;
		};
	}

	/** Where a bullet is put after iron bars it hit at {@code hit}; it still moves its whole speed in that tick. */
	public static Point pastBars(Point hit, Point velocity) {
		return new Point(hit.x() + velocity.x() / BARS_STEP, hit.y() + velocity.y() / BARS_STEP, hit.z() + velocity.z() / BARS_STEP);
	}

	/** Whether the bullet is gone this tick by what it is in: water (with a bubble) or lava. */
	public static boolean endsIn(boolean water, boolean lava) {
		return water || lava;
	}
}
