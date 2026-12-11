package com.goodoldtimes.gametest;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** In-world checks of the shared core: the tin blocks and the tin generation. */
public class CoreGameTests {
	private static final String[] TIN_FEATURES = {"ore_tin", "ore_tin_large"};
	/** Side of the test box; the empty gametest structure is 8 x 8 x 8. */
	private static final int BOX = 8;
	private static final int TRIES = 20;

	/** The tin ore resists like the game's iron ore (1.2.5 gave both 5, on the old scale). */
	@GameTest
	public void tinOreResistsLikeIronOre(GameTestHelper helper) {
		helper.assertValueEqual(Blocks.IRON_ORE.getExplosionResistance(), CoreBlocks.TIN_ORE.getExplosionResistance(), "explosion resistance");
		helper.assertValueEqual(Blocks.IRON_ORE.defaultDestroyTime(), CoreBlocks.TIN_ORE.defaultDestroyTime(), "hardness");
		helper.succeed();
	}

	/** The biome modifier puts both tin passes in an Overworld biome and in no End biome. */
	@GameTest
	public void plainsHasBothTinPassesAndTheEndNone(GameTestHelper helper) {
		RegistryAccess access = helper.getLevel().registryAccess();
		Biome plains = access.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS).value();
		Biome end = access.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.THE_END).value();
		for (String id : TIN_FEATURES) {
			PlacedFeature placed = access.lookupOrThrow(Registries.PLACED_FEATURE)
					.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, GoodOldTimes.id(id))).value();
			helper.assertTrue(plains.getGenerationSettings().hasFeature(placed), "plains lacks " + id);
			helper.assertFalse(end.getGenerationSettings().hasFeature(placed), "the end has " + id);
		}
		helper.succeed();
	}

	/** Each tin vein, placed in a box of stone, leaves tin ore within 20 tries. */
	@GameTest
	public void tinVeinsReplaceStone(GameTestHelper helper) {
		for (String id : TIN_FEATURES) {
			boolean found = false;
			for (int run = 0; run < TRIES && !found; run++) {
				found = placeIn(helper, id, Blocks.STONE) > 0;
			}
			helper.assertTrue(found, id + " left no tin ore in stone in " + TRIES + " tries");
		}
		fill(helper, Blocks.AIR);
		helper.succeed();
	}

	/** No tin vein replaces deepslate: tin has no deepslate variant. */
	@GameTest
	public void tinVeinsLeaveDeepslate(GameTestHelper helper) {
		for (String id : TIN_FEATURES) {
			for (int run = 0; run < TRIES; run++) {
				int tin = placeIn(helper, id, Blocks.DEEPSLATE);
				helper.assertValueEqual(0, tin, id + " tin ore in deepslate");
			}
		}
		fill(helper, Blocks.AIR);
		helper.succeed();
	}

	/** Fills the box with {@code base}, places feature {@code id} at its centre, counts the tin ore left in the box. */
	private static int placeIn(GameTestHelper helper, String id, Block base) {
		ServerLevel level = helper.getLevel();
		Feature feature = level.registryAccess().lookupOrThrow(Registries.FEATURE)
				.getOrThrow(ResourceKey.create(Registries.FEATURE, GoodOldTimes.id(id))).value();
		fill(helper, base);
		feature.place(level, level.getChunkSource().getGenerator(), level.getRandom(), helper.absolutePos(new BlockPos(BOX / 2, BOX / 2, BOX / 2)));
		int tin = 0;
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, BOX - 1, BOX - 1, BOX - 1)) {
			if (helper.getBlockState(pos).is(CoreBlocks.TIN_ORE)) {
				tin++;
			}
		}
		return tin;
	}

	private static void fill(GameTestHelper helper, Block block) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, BOX - 1, BOX - 1, BOX - 1)) {
			helper.setBlock(pos, block);
		}
	}
}
