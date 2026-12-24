package com.goodoldtimes.forestry;

import java.util.List;

import com.goodoldtimes.forestry.apiculture.BreedingRule.Rolls;
import com.goodoldtimes.forestry.apiculture.FlowerRule;
import com.goodoldtimes.forestry.apiculture.FlowerRule.Provider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * The flowers around an apiary: whether a bee finds one and which one it plants. {@code territory}
 * holds the three sizes, x, y and z, of the active territory allele.
 */
public final class BeeFlowers {
	private BeeFlowers() {
	}

	public static boolean hasFlower(ServerLevel level, BlockPos apiary, String flowerProvider, int[] territory) {
		TagKey<Block> flowers = TagKey.create(Registries.BLOCK, Identifier.parse(provider(flowerProvider).acceptTag()));
		for (int[] spot : FlowerRule.scan(territory)) {
			BlockPos pos = at(apiary, spot);
			if (level.hasChunkAt(pos) && level.getBlockState(pos).is(flowers)) {
				return true;
			}
		}
		return false;
	}

	/** Rolls the chance to grow, {@code flowering} in 100, and tries a few spots. Returns whether one of them took. */
	public static boolean grow(ServerLevel level, BlockPos apiary, String flowerProvider, int flowering, int[] territory) {
		Provider provider = provider(flowerProvider);
		Rolls rolls = rolls(level.getRandom());
		if (rolls.below(100) >= flowering) {
			return false;
		}
		for (int i = 0; i < FlowerRule.TRIES; i++) {
			BlockPos pos = at(apiary, FlowerRule.randomSpot(territory, rolls));
			if (level.hasChunkAt(pos) && growAt(level, pos, provider, rolls)) {
				return true;
			}
		}
		return false;
	}

	private static boolean growAt(ServerLevel level, BlockPos pos, Provider provider, Rolls rolls) {
		return switch (provider.growth()) {
			case PLANT_FLOWER -> plant(level, pos, rolls);
			case ADVANCE_NETHER_WART -> advance(level, pos, Blocks.NETHER_WART, NetherWartBlock.AGE);
			case ADVANCE_WHEAT -> advance(level, pos, Blocks.WHEAT, CropBlock.AGE);
			case NOTHING -> true;
		};
	}

	/** Only dirt and the grass block hold it, as the original asks; the light does not matter. */
	private static boolean plant(ServerLevel level, BlockPos pos, Rolls rolls) {
		if (!level.isEmptyBlock(pos)) {
			return false;
		}
		BlockState ground = level.getBlockState(pos.below());
		if (!ground.is(Blocks.DIRT) && !ground.is(Blocks.GRASS_BLOCK)) {
			return false;
		}
		Block flower = rolls.coin() ? Blocks.POPPY : Blocks.DANDELION;
		return level.setBlockAndUpdate(pos, flower.defaultBlockState());
	}

	private static boolean advance(ServerLevel level, BlockPos pos, Block plant, IntegerProperty age) {
		BlockState state = level.getBlockState(pos);
		if (!state.is(plant)) {
			return false;
		}
		int now = state.getValue(age);
		int next = plant == Blocks.WHEAT ? FlowerRule.grownWheat(now) : FlowerRule.grownWart(now);
		return next >= 0 && level.setBlockAndUpdate(pos, state.setValue(age, next));
	}

	private static Provider provider(String id) {
		Provider provider = FlowerRule.PROVIDERS.get(id);
		if (provider == null) {
			throw new IllegalArgumentException("no flower provider " + id);
		}
		return provider;
	}

	static BlockPos at(BlockPos apiary, int[] spot) {
		return apiary.offset(spot[0], spot[1], spot[2]);
	}

	/** The chance of the bee rules, drawn from the world's. */
	static Rolls rolls(RandomSource random) {
		return new Rolls() {
			@Override
			public boolean coin() {
				return random.nextBoolean();
			}

			@Override
			public int below(int bound) {
				return random.nextInt(bound);
			}

			@Override
			public void shuffle(List<?> list) {
				Util.shuffle(list, random);
			}
		};
	}
}
