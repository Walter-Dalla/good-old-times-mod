package com.goodoldtimes.ic2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.explosion.ExplosionRule;
import com.goodoldtimes.ic2.explosion.ExplosionWorld;
import com.goodoldtimes.ic2.explosion.PointExplosionRule;
import com.goodoldtimes.wirelessredstone.BoltServer.SpecialResistance;

import com.mojang.serialization.MapCodec;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The IndustrialCraft 2 explosion bound to the world ({@code docs/modpack/industrialcraft-2-explosivos.md}),
 * used by every IC2 explosion, and the registration of the explosives; called from {@link Ic2#register()}.
 */
public final class Ic2Explosives {
	/** Damage type of the nuke, id {@code good-old-times:nuke}. */
	public static final ResourceKey<DamageType> NUKE = ResourceKey.create(Registries.DAMAGE_TYPE, GoodOldTimes.id("nuke"));

	/** Industrial TNT, id {@code good-old-times:industrial_tnt}: fuse 60, power 5.5, drop rate 0.9; a hand break primes it. */
	public static final ExplosiveBlock INDUSTRIAL_TNT = CoreBlocks.register("industrial_tnt",
			properties -> new ExplosiveBlock(new ExplosiveBlock.Spec(60, 5.5F, 0.9F, DamageTypes.EXPLOSION, true), properties),
			explosive(), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final BlockItem INDUSTRIAL_TNT_ITEM = CoreItems.register("industrial_tnt",
			properties -> new BlockItem(INDUSTRIAL_TNT, properties), new Item.Properties().useBlockDescriptionPrefix());

	/**
	 * Nuke, id {@code good-old-times:nuke}: fuse 300, power 35, drop rate 0.05, its own damage type;
	 * remembers who placed it; a hand break drops it.
	 */
	public static final ExplosiveBlock.Remembering NUKE_BLOCK = CoreBlocks.register("nuke",
			properties -> new ExplosiveBlock.Remembering(new ExplosiveBlock.Spec(300, 35.0F, 0.05F, NUKE, false), properties),
			explosive(), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final BlockItem NUKE_ITEM = CoreItems.register("nuke",
			properties -> new BlockItem(NUKE_BLOCK, properties), new Item.Properties().useBlockDescriptionPrefix().rarity(Rarity.UNCOMMON));
	/** Who placed a nuke, id {@code good-old-times:nuke}. */
	public static final BlockEntityType<ExplosiveBlock.Placer> PLACER = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("nuke"), FabricBlockEntityTypeBuilder.create(ExplosiveBlock.Placer::new, NUKE_BLOCK).build());

	private static final ResourceKey<EntityType<?>> PRIMED_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("primed_explosive"));
	/** A primed IC2 explosive, id {@code good-old-times:primed_explosive}; saved with the world. */
	public static final EntityType<PrimedExplosiveEntity> PRIMED = Registry.register(BuiltInRegistries.ENTITY_TYPE, PRIMED_KEY,
			EntityType.Builder.<PrimedExplosiveEntity>of(PrimedExplosiveEntity::new, MobCategory.MISC)
					.fireImmune()
					.sized(0.98F, 0.98F)
					.eyeHeight(0.15F)
					.noLootTable()
					.clientTrackingRange(10)
					.updateInterval(10)
					.build(PRIMED_KEY));

	/** A stick of dynamite on the floor or a wall, id {@code good-old-times:dynamite}; no item of its own. */
	public static final DynamiteBlock DYNAMITE_BLOCK = CoreBlocks.register("dynamite", properties -> new DynamiteBlock(false, properties),
			dynamite(), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	/** The same stick with a remote linked, id {@code good-old-times:dynamite_remote}; no item of its own. */
	public static final DynamiteBlock DYNAMITE_REMOTE_BLOCK = CoreBlocks.register("dynamite_remote",
			properties -> new DynamiteBlock(true, properties), dynamite(), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	/** The dispense behaviour type that shoots a lit stick, id {@code good-old-times:throw_dynamite}. */
	public static final MapCodec<DynamiteItem.Dispense> THROW_DYNAMITE = Registry.register(BuiltInRegistries.DISPENSE_BEHAVIOR_TYPE,
			GoodOldTimes.id("throw_dynamite"), DynamiteItem.Dispense.MAP_CODEC);
	/** The dispense behaviour of both dynamite items, data file {@code good-old-times:dynamite}. */
	public static final ResourceKey<List<DispenseBehavior>> DISPENSE_DYNAMITE = ResourceKey.create(Registries.DISPENSE_BEHAVIOR,
			GoodOldTimes.id("dynamite"));
	/** Dynamite, id {@code good-old-times:dynamite}: stacks of 16, placed on a block or thrown; a dispenser shoots it. */
	public static final DynamiteItem DYNAMITE = CoreItems.register("dynamite", properties -> new DynamiteItem(false, properties),
			new Item.Properties().stacksTo(16).dispensed(DISPENSE_DYNAMITE));
	/** Sticky dynamite, id {@code good-old-times:sticky_dynamite}: stacks of 16, always thrown; a dispenser shoots it. */
	public static final DynamiteItem STICKY_DYNAMITE = CoreItems.register("sticky_dynamite", properties -> new DynamiteItem(true, properties),
			new Item.Properties().stacksTo(16).dispensed(DISPENSE_DYNAMITE));

	/** The dynamite remote, id {@code good-old-times:dynamite_remote_control} (the block holds {@code dynamite_remote}): stack of 1. */
	public static final RemoteItem DYNAMITE_REMOTE_CONTROL = CoreItems.register("dynamite_remote_control", RemoteItem::new,
			new Item.Properties().stacksTo(1));

	private static final ResourceKey<EntityType<?>> DYNAMITE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("dynamite"));
	/** A lit stick of dynamite, id {@code good-old-times:dynamite}; saved with the world. */
	public static final EntityType<DynamiteEntity> DYNAMITE_ENTITY = Registry.register(BuiltInRegistries.ENTITY_TYPE, DYNAMITE_KEY,
			dynamiteEntity(DYNAMITE_KEY));
	private static final ResourceKey<EntityType<?>> STICKY_DYNAMITE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("sticky_dynamite"));
	/** A lit stick of sticky dynamite, id {@code good-old-times:sticky_dynamite}; saved with the world. */
	public static final EntityType<DynamiteEntity> STICKY_DYNAMITE_ENTITY = Registry.register(BuiltInRegistries.ENTITY_TYPE, STICKY_DYNAMITE_KEY,
			dynamiteEntity(STICKY_DYNAMITE_KEY));

	/** Ticks before an item an explosion drops can be picked up. */
	private static final int PICKUP_DELAY = 10;
	private static final float SOUND_VOLUME = 4.0F;
	/** Blocks each way around the centre that the point explosion reads. */
	private static final int POINT_REACH = 1;

	private Ic2Explosives() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, INDUSTRIAL_TNT_ITEM, NUKE_ITEM, DYNAMITE, STICKY_DYNAMITE, DYNAMITE_REMOTE_CONTROL);
		ServerLifecycleEvents.SERVER_STOPPED.register(RemoteItem::forget);
	}

	/** The 1.95b explosive blocks: broken at once, grass sound, no blast resistance. */
	private static BlockBehaviour.Properties explosive() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.FIRE)
				.instabreak()
				.sound(BlockSoundSets.GRASS)
				.ignitedByLava();
	}

	/** The 1.95b dynamite stick: no collision, broken at once, grass sound, ticks at random, no drop of its own. */
	private static BlockBehaviour.Properties dynamite() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.FIRE)
				.noCollision()
				.instabreak()
				.sound(BlockSoundSets.GRASS)
				.randomTicks()
				.ignitedByLava();
	}

	/** A lit stick: half a block wide, tracked 160 blocks away and sent every 5 ticks, as 1.95b registered it. */
	private static EntityType<DynamiteEntity> dynamiteEntity(ResourceKey<EntityType<?>> key) {
		return EntityType.Builder.<DynamiteEntity>of(DynamiteEntity::new, MobCategory.MISC)
				.sized(0.5F, 0.5F)
				.eyeHeight(0.0F)
				.noLootTable()
				.clientTrackingRange(10)
				.updateInterval(5)
				.build(key);
	}

	/** {@link #explode(ServerLevel, double, double, double, float, float, ResourceKey, ServerPlayer)} with the game's explosion damage and no igniter. */
	public static void explode(ServerLevel level, double x, double y, double z, float power, float dropRate) {
		explode(level, x, y, z, power, dropRate, DamageTypes.EXPLOSION, null);
	}

	/**
	 * Explodes in one tick: hurts and pushes the living things the rays reach, plays the sound,
	 * removes the destroyed blocks (each may drop its items with {@code dropRate}, merged per pair
	 * of columns), lets each removed block react as to an explosion, and spawns the drops. Never
	 * loads a chunk. {@code igniter} is the player who set it off, when known.
	 */
	public static void explode(ServerLevel level, double x, double y, double z, float power, float dropRate,
			ResourceKey<DamageType> damageType, @Nullable ServerPlayer igniter) {
		if (power <= 0.0F) {
			return;
		}
		RandomSource levelRandom = level.getRandom();
		Random random = new Random(levelRandom.nextLong());
		double reach = power / 0.4;
		List<LivingEntity> living = level.getEntitiesOfClass(LivingEntity.class,
				new AABB(x - reach, y - reach, z - reach, x + reach, y + reach, z + reach), entity -> !entity.isSpectator());
		List<double[]> positions = new ArrayList<>(living.size());
		for (LivingEntity entity : living) {
			positions.add(new double[] {entity.getX(), entity.getY(), entity.getZ()});
		}
		ExplosionRule.Result result = ExplosionRule.explode(new LevelView(level, new Vec3(x, y, z)), random, x, y, z, power, positions);

		DamageSource source = level.damageSources().source(damageType);
		for (ExplosionRule.Hit hit : result.hits()) {
			LivingEntity entity = living.get(hit.index());
			entity.hurtServer(level, source, hit.damage());
			if (damageType == NUKE && igniter != null && entity == igniter && entity.isDeadOrDying()) {
				Ic2Advancements.award(igniter, "die_from_own_nuke");
			}
			entity.addDeltaMovement(hit.pushX(), hit.pushY(), hit.pushZ());
			entity.needsSync = true;
		}

		float pitch = (1.0F + (levelRandom.nextFloat() - levelRandom.nextFloat()) * 0.2F) * 0.7F;
		level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, SOUND_VOLUME, pitch);
		if (damageType != NUKE) {
			level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
		}

		Explosion explosion = new ServerExplosion(level, null, source, new ExplosionDamageCalculator(), new Vec3(x, y, z), power, false,
				Explosion.BlockInteraction.DESTROY);
		List<ExplosionRule.Drop<Kind>> drops = new ArrayList<>();
		Map<Kind, ItemStack> samples = new HashMap<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (ExplosionRule.Destroyed destroyed : result.destroyed()) {
			pos.set(destroyed.x(), destroyed.y(), destroyed.z());
			BlockState state = level.getBlockState(pos);
			if (state.isAir()) {
				continue;
			}
			BlockPos at = pos.immutable();
			if (destroyed.mayDrop() && ExplosionRule.dropsItems(random, dropRate) && state.getBlock().dropFromExplosion(explosion)) {
				BlockEntity blockEntity = level.getBlockEntity(at);
				for (ItemStack stack : Block.getDrops(state, level, at, blockEntity, null, ItemStack.EMPTY)) {
					if (stack.isEmpty()) {
						continue;
					}
					Kind kind = new Kind(stack.getItem(), stack.getComponentsPatch());
					samples.putIfAbsent(kind, stack.copyWithCount(1));
					drops.add(new ExplosionRule.Drop<>(at.getX(), at.getY(), at.getZ(), kind, stack.getCount()));
				}
			}
			level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			state.getBlock().wasExploded(level, at, explosion);
		}

		for (ExplosionRule.Stack<Kind> stack : ExplosionRule.mergeDrops(drops, random)) {
			ItemEntity item = new ItemEntity(level, stack.x(), stack.y(), stack.z(), samples.get(stack.item()).copyWithCount(stack.count()));
			item.setPickUpDelay(PICKUP_DELAY);
			level.addFreshEntity(item);
		}
	}

	/**
	 * The dynamite's small explosion ({@link PointExplosionRule}) in one tick: every block of the box
	 * of one block each way around the centre whose blast resistance / 10 is at most {@code size} is
	 * removed (dropping its items with {@code dropRate}, then reacting to the explosion, so dynamite
	 * chains), and every entity within twice the size is hurt with the game's explosion damage
	 * ({@code entityFactor} scales it) and pushed away. {@code centre} is the block position as 1.95b
	 * takes it: the thrower's coordinates truncated toward zero; the rule lowers a negative x or z by
	 * one. Never loads a chunk.
	 */
	public static void explodePoint(ServerLevel level, BlockPos centre, float size, float dropRate, float entityFactor) {
		int cx = PointExplosionRule.centre(centre.getX());
		int cy = centre.getY();
		int cz = PointExplosionRule.centre(centre.getZ());
		Vec3 middle = new Vec3(cx, cy, cz);
		List<int[]> destroyed = PointExplosionRule.destroyed(new LevelView(level, middle), centre.getX(), cy, centre.getZ(), size, POINT_REACH);
		RandomSource random = level.getRandom();

		float radius = PointExplosionRule.entityRadius(size);
		AABB box = new AABB(Math.floor(cx - radius - 1.0), Math.floor(cy - radius - 1.0), Math.floor(cz - radius - 1.0),
				Math.floor(cx + radius + 1.0), Math.floor(cy + radius + 1.0), Math.floor(cz + radius + 1.0));
		DamageSource source = level.damageSources().explosion(null, null);
		for (Entity entity : level.getEntities((Entity) null, box, entity -> !entity.isSpectator())) {
			double dx = entity.getX() - cx;
			double dy = entity.getY() - cy;
			double dz = entity.getZ() - cz;
			double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
			double over = distance / radius;
			if (over > 1.0) {
				continue;
			}
			double exposure = ServerExplosion.getSeenPercent(middle, entity);
			int damage = PointExplosionRule.damage(over, exposure, size, entityFactor);
			if (damage > 0) {
				entity.hurtServer(level, source, damage);
			}
			double push = PointExplosionRule.push(over, exposure);
			if (distance > 0.0) {
				entity.addDeltaMovement(dx / distance * push, dy / distance * push, dz / distance * push);
				entity.needsSync = true;
			}
		}

		float pitch = (1.0F + (random.nextFloat() - random.nextFloat()) * 0.2F) * 0.7F;
		level.playSound(null, cx, cy, cz, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, SOUND_VOLUME, pitch);
		Explosion explosion = new ServerExplosion(level, null, source, new ExplosionDamageCalculator(), middle, size, false,
				Explosion.BlockInteraction.DESTROY);
		Random dropRandom = new Random(random.nextLong());
		for (int i = destroyed.size() - 1; i >= 0; i--) {
			int[] at = destroyed.get(i);
			BlockPos pos = new BlockPos(at[0], at[1], at[2]);
			pointParticles(level, random, pos, middle, size);
			BlockState state = level.getBlockState(pos);
			if (state.isAir()) {
				continue;
			}
			if (ExplosionRule.dropsItems(dropRandom, dropRate) && state.getBlock().dropFromExplosion(explosion)) {
				for (ItemStack stack : Block.getDrops(state, level, pos, level.getBlockEntity(pos), null, ItemStack.EMPTY)) {
					Block.popResource(level, pos, stack);
				}
			}
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			state.getBlock().wasExploded(level, pos, explosion);
		}
	}

	/** The puff and the smoke 1.95b shows at a random point of each block the point explosion destroys, moving away from the centre. */
	private static void pointParticles(ServerLevel level, RandomSource random, BlockPos pos, Vec3 middle, float size) {
		double x = pos.getX() + random.nextFloat();
		double y = pos.getY() + random.nextFloat();
		double z = pos.getZ() + random.nextFloat();
		double dx = x - middle.x;
		double dy = y - middle.y;
		double dz = z - middle.z;
		double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (length == 0.0) {
			return;
		}
		double speed = 0.5 / (length / (size * 2.0) + 0.1) * (random.nextFloat() * random.nextFloat() + 0.3F) / length;
		dx *= speed;
		dy *= speed;
		dz *= speed;
		level.sendParticles(ParticleTypes.POOF, (x + middle.x) / 2.0, (y + middle.y) / 2.0, (z + middle.z) / 2.0, 0, dx, dy, dz, 1.0);
		level.sendParticles(ParticleTypes.SMOKE, x, y, z, 0, dx, dy, dz, 1.0);
	}

	/** An item and its components: drops of the same kind add up. */
	private record Kind(Item item, DataComponentPatch components) {
	}

	/** The level as the explosion rule reads it: block resistance, bedrock only whitelisted, loaded chunks only. */
	private static final class LevelView implements ExplosionWorld {
		private final ServerLevel level;
		private final Vec3 centre;
		private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		LevelView(ServerLevel level, Vec3 centre) {
			this.level = level;
			this.centre = centre;
		}

		@Override
		public double resistance(int x, int y, int z) {
			BlockState state = level.getBlockState(pos.set(x, y, z));
			if (state.isAir()) {
				return -1.0;
			}
			float block = switch (state.getBlock()) {
				case SpecialResistance special -> special.blastResistance(level, pos, centre);
				case CableBlock cable -> cable.explosionResistance(state);
				case Block other -> other.getExplosionResistance();
			};
			return Math.max(block, state.getFluidState().getExplosionResistance());
		}

		@Override
		public boolean whitelisted(int x, int y, int z) {
			return level.getBlockState(pos.set(x, y, z)).is(Blocks.BEDROCK);
		}

		@Override
		public boolean loaded(int x, int y, int z) {
			return level.isLoaded(pos.set(x, y, z));
		}

		@Override
		public int minY() {
			return level.getMinY();
		}

		@Override
		public int maxY() {
			return level.getMaxY();
		}
	}
}
