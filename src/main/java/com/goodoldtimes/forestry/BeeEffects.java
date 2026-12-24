package com.goodoldtimes.forestry;

import java.util.List;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.apiculture.BreedingRule.Rolls;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.EffectRule;
import com.goodoldtimes.forestry.apiculture.EffectRule.Effect;
import com.goodoldtimes.forestry.apiculture.FlowerRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** What the effect alleles of a working queen do around her apiary. */
public final class BeeEffects {
	/** The armour pieces that weaken the bee effects on whoever wears them. */
	public static final TagKey<Item> APIARIST_ARMOR = TagKey.create(Registries.ITEM, GoodOldTimes.id("apiarist_armor"));

	private static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

	private BeeEffects() {
	}

	/**
	 * Applies the two effects and returns the per-effect counters the apiary saves; {@code state} is
	 * what the previous call returned, all zeros the first time.
	 */
	public static int[] apply(ServerLevel level, BlockPos apiary, String activeEffect, String inactiveEffect, int[] territory, int[] state) {
		return EffectRule.tick(activeEffect, inactiveEffect, state, new InWorld(level, apiary, territory, BeeFlowers.rolls(level.getRandom())));
	}

	private record InWorld(ServerLevel level, BlockPos apiary, int[] territory, Rolls rolls) implements EffectRule.Fire {
		@Override
		public int fire(Effect effect) {
			int[] area = EffectRule.area(effect, territory);
			switch (effect.kind()) {
				case NOTHING -> {
				}
				case HURT_LIVING -> hurt(effect, LivingEntity.class, area);
				case HURT_MONSTERS -> hurt(effect, Monster.class, area);
				case HURT_PLAYERS -> hurt(effect, Player.class, area);
				case REGENERATE -> {
					for (Player player : within(Player.class, area)) {
						player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, EffectRule.REGENERATION_TICKS));
					}
				}
				case POISON -> {
					for (Player player : within(Player.class, area)) {
						int pieces = pieces(player);
						if (EffectRule.takesHold(effect, pieces, rolls)) {
							player.addEffect(new MobEffectInstance(MobEffects.POISON, EffectRule.poisonTicks(pieces)));
						}
					}
				}
				case GIVE_EXPERIENCE -> within(Player.class, area).forEach(player -> player.giveExperiencePoints(EffectRule.EXPERIENCE));
				case FREEZE_WATER -> freeze(area);
				case RADIATE -> {
					hurt(effect, LivingEntity.class, area);
					destroyOneBlock(area);
				}
				case LIGHT_FUSE -> {
					return EffectRule.lightFuse(effect, within(Player.class, area).stream().map(BeeEffects::pieces).toList(), rolls, this::hiss);
				}
				case IGNITE -> {
					for (LivingEntity target : within(LivingEntity.class, area)) {
						int pieces = pieces(target);
						if (EffectRule.takesHold(effect, pieces, rolls)) {
							target.igniteForSeconds(EffectRule.fireSeconds(pieces));
						}
					}
				}
			}
			return 0;
		}

		/** From the corner of the apiary's block, not its middle, as the original. */
		@Override
		public void explode(int force) {
			level.explode(null, apiary.getX(), apiary.getY(), apiary.getZ(), force, Level.ExplosionInteraction.BLOCK);
		}

		private <T extends LivingEntity> List<T> within(Class<T> type, int[] area) {
			BlockPos corner = apiary.offset(-(area[0] / 2), -(area[1] / 2), -(area[2] / 2));
			return level.getEntitiesOfClass(type, new AABB(corner.getX(), corner.getY(), corner.getZ(),
					corner.getX() + area[0], corner.getY() + area[1], corner.getZ() + area[2]));
		}

		private void hurt(Effect effect, Class<? extends LivingEntity> type, int[] area) {
			for (LivingEntity target : within(type, area)) {
				int damage = EffectRule.damage(effect, pieces(target));
				if (damage > 0) {
					target.hurtServer(level, level.damageSources().generic(), damage);
				}
			}
		}

		private void hiss() {
			RandomSource random = level.getRandom();
			float pitch = (1.0F + (random.nextFloat() - random.nextFloat()) * 0.2F) * 0.7F;
			level.playSound(null, apiary.getX(), apiary.getY(), apiary.getZ(), SoundEvents.CREEPER_HURT, SoundSource.BLOCKS, 4.0F, pitch);
		}

		private void freeze(int[] area) {
			if (!EffectRule.freezesAt(temperature(level.getBiome(apiary)))) {
				return;
			}
			for (int i = 0; i < EffectRule.FREEZE_TRIES; i++) {
				BlockPos pos = BeeFlowers.at(apiary, FlowerRule.randomSpot(area, rolls));
				if (level.hasChunkAt(pos) && freezes(level.getBlockState(pos)) && level.isEmptyBlock(pos.above())) {
					level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
				}
			}
		}

		/** Whatever a container holds is lost with it. A block that nothing breaks stays, and the bee tries another spot. */
		private void destroyOneBlock(int[] area) {
			for (int i = 0; i < EffectRule.DESTROY_TRIES; i++) {
				int[] spot = FlowerRule.randomSpot(area, rolls);
				BlockPos pos = BeeFlowers.at(apiary, spot);
				if (EffectRule.spares(spot[0], spot[1], spot[2]) || !level.hasChunkAt(pos)) {
					continue;
				}
				BlockState state = level.getBlockState(pos);
				if (state.isAir() || state.getDestroySpeed(level, pos) < 0) {
					continue;
				}
				level.removeBlockEntity(pos);
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS);
				return;
			}
		}
	}

	private static boolean freezes(BlockState state) {
		return state.is(Blocks.WATER) && state.getFluidState().isSource();
	}

	/** The apiarist's armour a player wears, 0 to 4 pieces; nobody else is protected by it. */
	private static int pieces(LivingEntity wearer) {
		if (!(wearer instanceof Player)) {
			return 0;
		}
		return (int) ARMOR.stream().filter(slot -> wearer.getItemBySlot(slot).is(APIARIST_ARMOR)).count();
	}

	private static Temperature temperature(Holder<Biome> biome) {
		for (Map.Entry<Temperature, TagKey<Biome>> level : ForestryBees.TEMPERATURE.entrySet()) {
			if (biome.is(level.getValue())) {
				return level.getKey();
			}
		}
		return null;
	}
}
