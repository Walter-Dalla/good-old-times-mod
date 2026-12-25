package com.goodoldtimes.ee2;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.pedestal.PedestalBlockEntity;
import com.goodoldtimes.ee2.stone.MobTransmuteRule;
import com.goodoldtimes.ee2.stone.MobTransmuteRule.Outcome;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The projectile of the Philosopher's Stone ({@code docs/modpack/equivalent-exchange-2-pedra.md} § Projétil): it flies
 * straight and turns the mob it hits into another ({@link MobTransmuteRule}), paid by the one who fired it; a pedestal it hits
 * is switched as by a click of that player. The server
 * decides every hit, the client only moves it for the renderer. Not saved with the world.
 */
public class PhilosopherEssenceEntity extends Entity {
	/** Ticks it flies in open air. */
	public static final int LIFE = 60;
	/** Blocks a tick. */
	private static final double SPEED = 1.991F;
	/** The tick of flight from which it hits something: the first blocks of the way are never looked at. */
	private static final int FIRST_HIT_TICK = 2;
	/** How much wider than itself an entity is hit, to each side. */
	private static final double HIT_MARGIN = 0.3F;
	private static final double RENDER_DISTANCE = 320.0;

	private @Nullable ServerPlayer shooter;
	private int age;

	public PhilosopherEssenceEntity(EntityType<? extends PhilosopherEssenceEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	/** A shot from the eyes of {@code shooter}, a little to the side and below, along the look; added to the level. */
	public static PhilosopherEssenceEntity fire(ServerLevel level, ServerPlayer shooter) {
		PhilosopherEssenceEntity shot = new PhilosopherEssenceEntity(Ee2Stone.PHILOSOPHER_ESSENCE, level);
		shot.shooter = shooter;
		float yaw = shooter.getYRot() * Mth.DEG_TO_RAD;
		float pitch = shooter.getXRot() * Mth.DEG_TO_RAD;
		shot.setPos(shooter.getX() - Mth.cos(yaw) * 0.16F, shooter.getEyeY() - 0.1, shooter.getZ() - Mth.sin(yaw) * 0.16F);
		Vec3 look = new Vec3(-Mth.sin(yaw) * Mth.cos(pitch), -Mth.sin(pitch), Mth.cos(yaw) * Mth.cos(pitch));
		shot.setDeltaMovement(look.normalize().scale(SPEED));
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
		if (shooter == null || shooter.isRemoved() || shooter.level() != level) {
			discard();
			return;
		}
		boolean ends = isInWater();
		if (ends) {
			fizzle(level, velocity);
		}
		Vec3 from = position().add(velocity);
		Vec3 to = from.add(velocity);
		if (!level.hasChunkAt(BlockPos.containing(from)) || !level.hasChunkAt(BlockPos.containing(to))) {
			discard();
			return;
		}
		setPos(from);
		age++;
		// As the original, a shot that ends in this tick still hits what is ahead of it.
		if (age >= FIRST_HIT_TICK) {
			Entity target = entityAhead(level, from, to);
			if (target != null) {
				transmute(level, shooter, target);
				ends = true;
			} else {
				BlockHitResult block = blockAhead(level, from, to);
				if (block.getType() != HitResult.Type.MISS) {
					if (level.getBlockEntity(block.getBlockPos()) instanceof PedestalBlockEntity pedestal) {
						pedestal.activate(shooter);
					}
					ends = true;
				}
			}
		}
		if (ends || age >= LIFE) {
			discard();
		}
	}

	/** The nearest block, or source of water or lava, in the way; a miss when there is none. */
	private BlockHitResult blockAhead(ServerLevel level, Vec3 from, Vec3 to) {
		return level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, this));
	}

	/** The nearest entity in the way, also one behind a block nearer than it, as in the original. */
	private @Nullable Entity entityAhead(ServerLevel level, Vec3 from, Vec3 to) {
		Entity nearest = null;
		double distance = Double.POSITIVE_INFINITY;
		for (Entity entity : level.getEntities(this, getBoundingBox().expandTowards(to.subtract(from)).inflate(1.0),
				entity -> entity.isPickable() && !entity.isSpectator())) {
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

	/** Water puts it out: four smokes a quarter of the speed behind it, moving with it, and a hiss. */
	private void fizzle(ServerLevel level, Vec3 velocity) {
		Vec3 behind = position().subtract(velocity.scale(0.25));
		smoke(level, ParticleTypes.SMOKE, behind, velocity);
		level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.NEUTRAL, 1.0F, pitch());
	}

	/** The bed, the workstation and the bell a villager holds are free for another one, as when it dies: a removal alone keeps them taken. One already dying has left them, and another may hold them by now. */
	private static void leavePlaces(Entity old) {
		if (old instanceof Villager villager && villager.isAlive()) {
			villager.releasePoi(MemoryModuleType.HOME);
			villager.releasePoi(MemoryModuleType.JOB_SITE);
			villager.releasePoi(MemoryModuleType.POTENTIAL_JOB_SITE);
			villager.releasePoi(MemoryModuleType.MEETING_POINT);
		}
	}

	/** What a player gave the old mob or it picked up, and its lead, fall where it stood; the equipment it was born with goes with it. */
	private static void dropBelongings(ServerLevel level, Entity old) {
		if (old instanceof Mob mob) {
			mob.dropPreservedEquipment(level);
			mob.dropLeash();
		}
	}

	/** Replaces {@code target} by what the rule makes of it, where it stands, if {@code payer} can pay; else nothing changes. */
	private void transmute(ServerLevel level, ServerPlayer payer, Entity target) {
		boolean waterEvaporates = level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, target.blockPosition());
		Outcome outcome = MobTransmuteRule.pick(BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString(), waterEvaporates,
				level.getRandom().nextInt(MobTransmuteRule.ROLLS), level.getRandom().nextInt(MobTransmuteRule.EXTRA_ROLLS));
		if (outcome == null) {
			return;
		}
		List<ItemStack> inventory = payer.getInventory().getNonEquipmentItems();
		Optional<List<FuelPayer.Slot>> paid = FuelPayer.payEssence(inventory.stream().map(PhilosopherEssenceEntity::slot).toList(), outcome.price());
		if (paid.isEmpty()) {
			return;
		}
		Vec3 at = target.position();
		Entity made = make(level, outcome);
		if (made == null) {
			return;
		}
		made.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		// Nobody pays, and the old mob stays, when the new one does not come into the world.
		if (!level.addFreshEntity(made)) {
			return;
		}
		leavePlaces(target);
		dropBelongings(level, target);
		target.discard();
		take(inventory, paid.get());
		payer.getInventory().setChanged();
		level.playSound(null, at.x, at.y, at.z, Ee2Sounds.TRANSMUTE, SoundSource.NEUTRAL, 1.0F, pitch());
		smoke(level, ParticleTypes.LARGE_SMOKE, at, new Vec3(0.0, 0.1, 0.0));
	}

	/** The mob as it comes, without the steps of a natural spawn, so with nothing random but what the rule drew. */
	public static @Nullable Entity make(ServerLevel level, Outcome outcome) {
		Entity made = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(outcome.mob())).create(level, EntitySpawnReason.CONVERSION);
		if (made instanceof Sheep sheep) {
			sheep.setColor(DyeColor.byId(outcome.detail()));
		} else if (made instanceof AbstractCubeMob cube) {
			cube.setSize(outcome.detail(), true);
		} else if (made instanceof Mob mob) {
			// In 1.2.5 these two were born armed.
			if (mob.getType() == EntityTypes.SKELETON) {
				mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
			} else if (mob.getType() == EntityTypes.ZOMBIFIED_PIGLIN) {
				mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
			}
		}
		return made;
	}

	private static FuelPayer.Slot slot(ItemStack stack) {
		return stack.isEmpty() ? FuelPayer.Slot.EMPTY : new FuelPayer.Slot(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount(),
				stack.getItem() instanceof KleinStarItem ? KleinStarItem.points(stack) : 0);
	}

	/** Leaves in {@code inventory} what the payment left. */
	private static void take(List<ItemStack> inventory, List<FuelPayer.Slot> left) {
		for (int i = 0; i < inventory.size(); i++) {
			ItemStack stack = inventory.get(i);
			FuelPayer.Slot slot = left.get(i);
			if (stack.getCount() != slot.count()) {
				stack.setCount(slot.count());
			}
			if (stack.getItem() instanceof KleinStarItem && KleinStarItem.points(stack) != slot.points()) {
				KleinStarItem.setPoints(stack, slot.points());
			}
		}
	}

	/** Four particles at one point, all moving at {@code speed}. */
	private static void smoke(ServerLevel level, ParticleOptions particle, Vec3 at, Vec3 speed) {
		for (int i = 0; i < 4; i++) {
			// A count of 0 sends the offsets as the particle's speed.
			level.sendParticles(particle, at.x, at.y, at.z, 0, speed.x, speed.y, speed.z, 1.0);
		}
	}

	private float pitch() {
		return 1.2F / (random.nextFloat() * 0.2F + 0.9F);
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
