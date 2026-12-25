package com.goodoldtimes.ee2.element;

import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.area.AreaBinding;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A shot of the elemental items ({@code docs/modpack/equivalent-exchange-2-elementos.md}, Projéteis): it flies straight,
 * without gravity, until something is in its way. The server decides every hit, the client only moves it for the
 * renderer. Never saved with the world.
 */
public abstract class EssenceEntity extends Entity {
	/** Blocks a tick of most of the shots. */
	protected static final double SPEED = 1.991F;
	/** The tick of flight from which it hits something: the first blocks of the way are never looked at. */
	private static final int FIRST_HIT_TICK = 3;
	/** How much wider than itself an entity is hit, to each side. */
	private static final double HIT_MARGIN = 0.3F;
	/** In the original a player's shot leaves from 0.12 above the eyes, less 0.1. */
	private static final double ABOVE_EYES = 0.12F - 0.1;
	private static final double ASIDE = 0.16F;
	private static final double RENDER_DISTANCE = 320.0;
	/** Blocks beyond the world's height where a shot that nothing stops ends. */
	private static final int BEYOND = 64;

	private @Nullable ServerPlayer shooter;
	/** What was in the hand at the shot: it decides, in adventure mode, which blocks the shot may change. */
	private ItemStack tool = ItemStack.EMPTY;
	private int age;

	protected EssenceEntity(EntityType<? extends EssenceEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	/** Sends {@code shot} from the head of {@code shooter} along the look, and adds it to the level. */
	protected static <T extends EssenceEntity> T launch(T shot, ServerLevel level, ServerPlayer shooter, double speed) {
		EssenceEntity essence = shot;
		essence.shooter = shooter;
		essence.tool = shooter.getMainHandItem().copy();
		float yaw = shooter.getYRot() * Mth.DEG_TO_RAD;
		float pitch = shooter.getXRot() * Mth.DEG_TO_RAD;
		shot.setPos(shooter.getX() - Mth.cos(yaw) * ASIDE, shooter.getEyeY() + ABOVE_EYES, shooter.getZ() - Mth.sin(yaw) * ASIDE);
		Vec3 look = new Vec3(-Mth.sin(yaw) * Mth.cos(pitch), -Mth.sin(pitch), Mth.cos(yaw) * Mth.cos(pitch));
		shot.setDeltaMovement(look.normalize().scale(speed));
		shot.setOldPosAndRot();
		level.addFreshEntity(shot);
		return shot;
	}

	@Override
	public void tick() {
		super.tick();
		Vec3 velocity = getDeltaMovement();
		if (!(level() instanceof ServerLevel level)) {
			setPos(position().add(velocity));
			return;
		}
		ServerPlayer owner = shooter;
		if (owner == null || owner.isRemoved() || owner.level() != level) {
			discard();
			return;
		}
		Vec3 from = position().add(velocity);
		Vec3 to = from.add(velocity);
		// Where nothing ticks it would hang, and go on when somebody came near.
		if (from.y > level.getMaxY() + BEYOND || from.y < level.getMinY() - BEYOND || !level.isPositionEntityTicking(BlockPos.containing(from))
				|| !level.hasChunkAt(BlockPos.containing(to))) {
			discard();
			return;
		}
		boolean ends = diesInWater() && isInWater();
		if (ends) {
			fizzle(level);
		}
		setPos(from);
		age++;
		ends |= passes(level, owner);
		// As in the original, a shot that ends in this tick still hits what is ahead of it.
		if (age >= FIRST_HIT_TICK) {
			HitResult block = blockAhead(level, from, to);
			boolean blocked = block.getType() != HitResult.Type.MISS;
			Entity target = entityAhead(level, owner, from, blocked && !hitsBehindBlocks() ? block.getLocation() : to);
			if (target != null) {
				hitEntity(level, owner, target);
				ends = true;
			} else if (blocked) {
				hitBlock(level, owner);
				ends = true;
			}
		}
		if (ends) {
			discard();
		}
	}

	/** Whether water of any level puts it out. */
	protected boolean diesInWater() {
		return true;
	}

	/** Whether a source of water or lava ahead stops it as a block does. */
	protected boolean stopsAtLiquids() {
		return true;
	}

	/** Whether a creature in the stretch of this tick is hit also from behind the block that stops the shot. */
	protected boolean hitsBehindBlocks() {
		return true;
	}

	/** Whether it flies through {@code entity}. */
	protected boolean ignores(Entity entity, ServerPlayer shooter) {
		return false;
	}

	/** Each tick, at the place it just reached; whether the flight ends here. */
	protected boolean passes(ServerLevel level, ServerPlayer shooter) {
		return false;
	}

	protected abstract void hitEntity(ServerLevel level, ServerPlayer shooter, Entity target);

	/** A block is ahead. What happens, happens where the shot is and not at the block. */
	protected abstract void hitBlock(ServerLevel level, ServerPlayer shooter);

	private BlockHitResult blockAhead(ServerLevel level, Vec3 from, Vec3 to) {
		ClipContext.Fluid fluid = stopsAtLiquids() ? ClipContext.Fluid.SOURCE_ONLY : ClipContext.Fluid.NONE;
		return level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, fluid, this));
	}

	/** The nearest entity in the way. */
	private @Nullable Entity entityAhead(ServerLevel level, ServerPlayer owner, Vec3 from, Vec3 to) {
		Entity nearest = null;
		double distance = Double.POSITIVE_INFINITY;
		for (Entity entity : level.getEntities(this, getBoundingBox().expandTowards(getDeltaMovement()).inflate(1.0),
				entity -> entity.isPickable() && !entity.isSpectator() && !ignores(entity, owner))) {
			AABB box = entity.getBoundingBox().inflate(HIT_MARGIN);
			// From inside the box, what counts is the way out.
			Optional<Vec3> hit = box.clip(from, to).or(() -> box.clip(to, from));
			if (hit.isPresent() && from.distanceToSqr(hit.get()) < distance) {
				nearest = entity;
				distance = from.distanceToSqr(hit.get());
			}
		}
		return nearest;
	}

	/** The block an entity counts as being in: that of the head in a player, whose y was the eyes' in the original. */
	protected static BlockPos cellOf(Entity entity) {
		return entity instanceof Player player ? ElementItem.head(player) : entity.blockPosition();
	}

	/** Whether the one who fired may change the block at {@code pos}. */
	protected boolean mayChange(ServerLevel level, BlockPos pos) {
		return shooter != null && level.hasChunkAt(pos) && AreaBinding.mayChange(level, shooter, pos, Direction.UP, tool);
	}

	/** Four smokes a quarter of the speed behind it, moving with it, and a hiss. */
	protected void fizzle(ServerLevel level) {
		Vec3 velocity = getDeltaMovement();
		Vec3 behind = position().subtract(velocity.scale(0.25));
		for (int i = 0; i < 4; i++) {
			// A count of 0 sends the offsets as the particle's speed.
			level.sendParticles(ParticleTypes.SMOKE, behind.x, behind.y, behind.z, 0, velocity.x, velocity.y, velocity.z, 1.0);
		}
		hiss(level);
	}

	protected void hiss(ServerLevel level) {
		level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.NEUTRAL, 1.0F,
				1.2F / (random.nextFloat() * 0.2F + 0.9F));
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < RENDER_DISTANCE * RENDER_DISTANCE;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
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
