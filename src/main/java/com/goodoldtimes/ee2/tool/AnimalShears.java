package com.goodoldtimes.ee2.tool;

import com.goodoldtimes.ee2.power.FuelMeter;
import com.goodoldtimes.ee2.power.FuelMeter.Levels;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Shearing a sheep or a mooshroom by hitting it, with the matter shears or the katar. With charge it costs fuel and may
 * bring one more of the animal.
 *
 * @param clonePercent the chance, in a hundred, of the new animal for each level paid
 * @param chargePerWool how many charge levels give one wool more
 */
record AnimalShears(int clonePercent, int chargePerWool) {
	static final AnimalShears DARK = new AnimalShears(1, 8);
	static final AnimalShears RED = new AnimalShears(2, 4);
	static final AnimalShears KATAR = new AnimalShears(3, 2);

	private static final double EYES = 1.62;
	private static final int MUSHROOMS = 5;
	/** How far below and above the animal the new one looks for ground. */
	private static final int GROUND_SEARCH = 5;

	static boolean shears(Entity target) {
		return target instanceof Sheep || target instanceof MushroomCow;
	}

	/** What makes a hit of {@code damage} take 1 in all, which is healed at once. */
	static float damageBonus(float damage) {
		return 1.0F - damage;
	}

	/** After a hit on {@code target}, which may have killed it: a dying animal is shorn like any other. */
	void hit(ToolUse use, LivingEntity target) {
		if (!shears(target) || target.isRemoved()) {
			return;
		}
		if (target instanceof Sheep sheep) {
			if (!sheep.isSheared()) {
				shear(use, sheep);
			}
		} else if (target instanceof MushroomCow mooshroom) {
			shear(use, mooshroom);
		}
		// Too late for a mooshroom: the cow keeps the wound.
		target.heal(1.0F);
	}

	private void shear(ToolUse use, Sheep sheep) {
		if (use.charge > 0 && !pay(use, sheep)) {
			return;
		}
		sheep.setSheared(true);
		int wool = 3 + use.level.getRandom().nextInt(2) + use.charge / chargePerWool;
		drop(use.level, new Vec3(use.player.getX(), use.player.getY() + EYES, use.player.getZ()), new ItemStack(Blocks.WOOL.pick(sheep.getColor()), wool));
	}

	/** It turns into a cow. With charge the mushrooms are lost: the original makes them and never puts them in the world. */
	private void shear(ToolUse use, MushroomCow mooshroom) {
		if (use.charge > 0 && !pay(use, mooshroom)) {
			return;
		}
		float health = mooshroom.getHealth();
		ItemStack mushroom = new ItemStack(mooshroom.getVariant().getBlockState().getBlock());
		mooshroom.convertTo(EntityTypes.COW, ConversionParams.single(mooshroom, false, false), cow -> {
			// That of a mooshroom killed by the hit is 0: the cow falls over dying, and gives nothing more.
			cow.setHealth(health);
			cow.setAge(0);
		});
		double top = mooshroom.getY() + mooshroom.getBbHeight();
		use.level.sendParticles(ParticleTypes.EXPLOSION, mooshroom.getX(), mooshroom.getY(0.5), mooshroom.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
		if (use.charge == 0) {
			for (int i = 0; i < MUSHROOMS; i++) {
				drop(use.level, new Vec3(mooshroom.getX(), top, mooshroom.getZ()), mushroom.copy());
			}
		}
	}

	/** Pays for the charge and draws for the new animal; false when no level could be paid, and nothing is sheared. */
	private boolean pay(ToolUse use, AgeableMob animal) {
		Levels paid = FuelMeter.shear(use.fuel(), use.charge, use::buy);
		use.setFuel(paid.balance());
		if (paid.levels() == 0) {
			return false;
		}
		use.swing();
		use.flash();
		RandomSource random = use.level.getRandom();
		if (random.nextInt(100) < clonePercent * paid.levels()) {
			clone(use, animal);
		}
		return true;
	}

	/** A new adult as far from the animal, to the south-east, as the player is; none without ground there. */
	static void clone(ToolUse use, AgeableMob animal) {
		Vec3 at = animal.position().add(Math.abs(animal.getX() - use.player.getX()), 0.0, Math.abs(animal.getZ() - use.player.getZ()));
		for (int y = -GROUND_SEARCH; y <= GROUND_SEARCH; y++) {
			BlockPos ground = BlockPos.containing(at).above(y);
			if (use.level.hasChunkAt(ground) && !use.level.getBlockState(ground).isAir() && use.level.getBlockState(ground.above()).isAir()) {
				AgeableMob copy = animal instanceof Sheep ? EntityTypes.SHEEP.create(use.level, EntitySpawnReason.TRIGGERED)
						: EntityTypes.MOOSHROOM.create(use.level, EntitySpawnReason.TRIGGERED);
				if (copy == null) {
					return;
				}
				if (animal instanceof Sheep sheep && copy instanceof Sheep other) {
					other.setColor(sheep.getColor());
				} else if (animal instanceof MushroomCow mooshroom) {
					copy.setComponent(DataComponents.MOOSHROOM_VARIANT, mooshroom.getVariant());
				}
				copy.snapTo(at.x, at.y + y + 1.0, at.z);
				use.level.addFreshEntity(copy);
				return;
			}
		}
	}

	private static void drop(ServerLevel level, Vec3 at, ItemStack stack) {
		level.addFreshEntity(new ItemEntity(level, at.x, at.y, at.z, stack));
	}
}
