package com.goodoldtimes.ee2.nova;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Sounds;
import com.goodoldtimes.ee2.LootBallEntity;
import com.goodoldtimes.ee2.NovaPrimedEntity;
import com.goodoldtimes.ee2.nova.BlastRule.Cell;
import com.goodoldtimes.ee2.nova.BlastRule.Drop;
import com.goodoldtimes.ee2.nova.BlastRule.Hit;
import com.goodoldtimes.ee2.nova.BlastRule.Loot;
import com.goodoldtimes.ee2.nova.BlastRule.Point;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Applies {@link BlastRule} to the world: the only code that does, for the novas, the lens and the armour. */
public final class BlastBinding {
	/**
	 * What a combustion hurts with, id {@code good-old-times:combustion}; data in {@code data/good-old-times/damage_type}. An
	 * explosion like the game's, but the difficulty does not change it: in the original only monsters and arrows depended on it.
	 */
	public static final ResourceKey<DamageType> COMBUSTION_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, GoodOldTimes.id("combustion"));

	private static final float SOUND_VOLUME = 4;
	/** The y of a player was that of the eyes. */
	private static final double EYES = 1.62;
	/** Farther than this from a player, the original's client did not draw the smoke. */
	private static final double SMOKE_RANGE = 16;

	private BlastBinding() {
	}

	/** A block that is lit, and gives no drop, when one of these explosions reaches it. */
	public interface Ignitable {
		/**
		 * Called while the block and its block entity are still there; the explosion removes them right after. The block's
		 * own {@code wasExploded}, for the game's explosions, is not called too.
		 */
		void ignitedByBlast(ServerLevel level, BlockPos pos, BlockState state);
	}

	/**
	 * Explodes in one tick, in the original's order: pushes and hurts what is around, plays the sound, clears the blocks
	 * one by one and leaves a loot ball with what they gave. The content of a container falls where it was.
	 *
	 * @param owner a player of this level, whom the explosion does not touch and who gets the loot ball; null = nobody, and
	 *     the ball appears at the centre
	 */
	public static void explode(ServerLevel level, BlastKind kind, float size, Vec3 centre, @Nullable ServerPlayer owner) {
		Explosion explosion = new ServerExplosion(level, null, null, new ExplosionDamageCalculator(), centre, size, false,
				Explosion.BlockInteraction.DESTROY);
		RandomSource random = level.getRandom();
		Point middle = new Point(centre.x, centre.y, centre.z);
		List<Cell> cells = BlastRule.destroyed(kind, size, middle, new View(level, explosion), random::nextFloat);
		pushAndHurt(level, kind, size, centre, owner);

		float pitch = (1 + (random.nextFloat() - random.nextFloat()) * 0.2F) * 0.7F;
		level.playSound(null, centre.x, centre.y, centre.z, kind == BlastRule.NOVA ? Ee2Sounds.NOVA : Ee2Sounds.KINESIS, SoundSource.BLOCKS,
				SOUND_VOLUME, pitch);
		level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, true, true, centre.x, centre.y, centre.z, 1, 0, 0, 0, 0);

		Drops drops = new Drops();
		for (Cell cell : cells) {
			smoke(level, random, cell, centre, size);
			clear(level, new BlockPos(cell.x(), cell.y(), cell.z()), explosion, drops);
		}
		drops.release(level, middle, BlastRule.ballAt(middle, owner == null ? null : position(owner)));
	}

	private static void pushAndHurt(ServerLevel level, BlastKind kind, float size, Vec3 centre, @Nullable ServerPlayer owner) {
		double side = 2 * (BlastRule.reach(kind, size) + 2);
		// Nobody is to blame for the damage, as in the original.
		DamageSource source = level.damageSources().source(COMBUSTION_DAMAGE);
		Point middle = new Point(centre.x, centre.y, centre.z);
		for (Entity entity : level.getEntities(owner, AABB.ofSize(centre, side, side, side))) {
			Hit hit = BlastRule.hit(kind, size, middle, position(entity), ServerExplosion.getSeenPercent(centre, entity));
			if (hit == null) {
				continue;
			}
			if (hit.damage() > 0) {
				entity.hurtServer(level, source, hit.damage());
			}
			entity.addDeltaMovement(hit.x(), hit.y(), hit.z());
			entity.needsSync = true;
			// A player moves on its own client, which has to be told.
			entity.syncVelocity |= entity instanceof Player;
		}
	}

	/** Where the original had the entity: a player at the eyes, these others at the middle of their box, the rest at the feet. */
	private static Point position(Entity entity) {
		double y = switch (entity) {
			case Player player -> player.getY() + EYES;
			case ItemEntity _, LootBallEntity _, ExperienceOrb _, PrimedTnt _, NovaPrimedEntity _, FallingBlockEntity _, EndCrystal _,
					VehicleEntity _ -> entity.getBoundingBox().getCenter().y;
			default -> entity.getY();
		};
		return new Point(entity.getX(), y, entity.getZ());
	}

	private static void clear(ServerLevel level, BlockPos pos, Explosion explosion, Drops drops) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir()) {
			return;
		}
		if (state.getBlock() instanceof Ignitable ignitable) {
			ignitable.ignitedByBlast(level, pos, state);
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			return;
		}
		if (state.getBlock().dropFromExplosion(explosion)) {
			Block.getDrops(state, level, pos, level.getBlockEntity(pos), null, ItemStack.EMPTY).forEach(drops::add);
		}
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		state.getBlock().wasExploded(level, pos, explosion);
	}

	private static void smoke(ServerLevel level, RandomSource random, Cell cell, Vec3 centre, float size) {
		Vec3 point = new Vec3(cell.x() + random.nextFloat(), cell.y() + random.nextFloat(), cell.z() + random.nextFloat());
		Vec3 away = point.subtract(centre);
		double distance = away.length();
		double speed = 0.5 / (distance / size + 0.1) * (random.nextFloat() * random.nextFloat() + 0.3F);
		Vec3 motion = away.normalize().scale(speed);
		if (random.nextInt(8) == 0) {
			draw(level, ParticleTypes.POOF, point.add(centre).scale(0.5), motion);
		}
		if (random.nextInt(8) == 0) {
			draw(level, ParticleTypes.SMOKE, point, motion);
		}
	}

	/** One particle, sent only to who is near enough to see it: a cataclysm in the open clears tens of thousands of positions. */
	private static void draw(ServerLevel level, ParticleOptions particle, Vec3 at, Vec3 motion) {
		for (ServerPlayer player : level.players()) {
			if (player.getEyePosition().distanceToSqr(at) <= SMOKE_RANGE * SMOKE_RANGE) {
				// A count of zero is one particle with this motion.
				level.sendParticles(player, particle, false, false, at.x, at.y, at.z, 0, motion.x, motion.y, motion.z, 1);
			}
		}
	}

	/** An item and its components: stacks of the same kind merge. */
	private record Kind(Item item, DataComponentPatch components) {
	}

	/** What the blocks gave, as the rule takes it, with one item of each kind to turn it back into stacks. */
	private static final class Drops {
		private final Map<Kind, String> keys = new HashMap<>();
		private final Map<String, ItemStack> samples = new HashMap<>();
		private final List<Drop> given = new ArrayList<>();

		void add(ItemStack stack) {
			if (stack.isEmpty()) {
				return;
			}
			String key = keys.computeIfAbsent(new Kind(stack.getItem(), stack.getComponentsPatch()), kind -> Integer.toString(keys.size()));
			samples.putIfAbsent(key, stack.copyWithCount(1));
			given.add(new Drop(key, stack.getCount(), stack.getMaxStackSize()));
		}

		void release(ServerLevel level, Point centre, Point ballAt) {
			Loot loot = BlastRule.loot(given);
			if (!loot.ball().isEmpty()) {
				level.addFreshEntity(new LootBallEntity(level, ballAt.x(), ballAt.y(), ballAt.z(), stacks(loot.ball())));
			}
			for (ItemStack stack : stacks(loot.ground())) {
				ItemEntity item = new ItemEntity(level, centre.x(), centre.y(), centre.z(), stack);
				item.setDefaultPickUpDelay();
				level.addFreshEntity(item);
			}
		}

		private List<ItemStack> stacks(List<Drop> drops) {
			return drops.stream().map(drop -> samples.get(drop.key()).copyWithCount(drop.count())).toList();
		}
	}

	/** The level as the rule reads it. A state with a resistance of its own gives it through the game's calculator. */
	private static final class View implements BlastWorld {
		private final ServerLevel level;
		private final Explosion explosion;
		private final ExplosionDamageCalculator calculator = new ExplosionDamageCalculator();
		private final Set<Block> undeclared = BlastRule.UNDECLARED.stream()
				.map(id -> BuiltInRegistries.BLOCK.getValue(Identifier.parse(id))).collect(Collectors.toSet());
		private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		View(ServerLevel level, Explosion explosion) {
			this.level = level;
			this.explosion = explosion;
		}

		@Override
		public boolean loaded(int x, int y, int z) {
			return !level.isOutsideBuildHeight(y) && level.hasChunkAt(pos.set(x, y, z));
		}

		@Override
		public boolean air(int x, int y, int z) {
			return level.getBlockState(pos.set(x, y, z)).isAir();
		}

		@Override
		public float resistance(int x, int y, int z) {
			BlockState state = level.getBlockState(pos.set(x, y, z));
			return undeclared.contains(state.getBlock()) ? 0
					: Math.max(state.getBlock().getExplosionResistance(), state.getFluidState().getExplosionResistance());
		}

		@Override
		public float resistanceInPlace(int x, int y, int z) {
			BlockState state = level.getBlockState(pos.set(x, y, z));
			return calculator.getBlockExplosionResistance(explosion, level, pos, state, state.getFluidState()).orElse(0F);
		}
	}
}
