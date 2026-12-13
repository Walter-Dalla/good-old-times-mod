package com.goodoldtimes.gametest;

import com.goodoldtimes.ic2.FoamWallBlock;
import com.goodoldtimes.ic2.Ic2Foam;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** In-world checks of the IndustrialCraft 2 foam area. */
public class Ic2FoamGameTests {
	/** Sand in hand turns the foam into a light grey wall at once and takes one sand. */
	@GameTest
	public void foamHardensWithSandAtOnce(GameTestHelper helper) {
		BlockPos foam = new BlockPos(2, 1, 2);
		helper.setBlock(foam, Ic2Foam.CONSTRUCTION_FOAM);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SAND, 2));
		helper.useBlock(foam, player);
		assertWall(helper, foam);
		check(helper, player.getMainHandItem().getCount() == 1, "sand left " + player.getMainHandItem().getCount());
		helper.succeed();
	}

	/** Beside a glowstone the foam's random ticks harden it into a light grey wall. */
	@GameTest
	public void foamHardensInLight(GameTestHelper helper) {
		BlockPos foam = new BlockPos(2, 1, 2);
		helper.setBlock(foam.east(), Blocks.GLOWSTONE);
		helper.setBlock(foam, Ic2Foam.CONSTRUCTION_FOAM);
		ServerLevel level = helper.getLevel();
		BlockPos absolute = helper.absolutePos(foam);
		helper.succeedWhen(() -> {
			BlockState state = helper.getBlockState(foam);
			if (state.is(Ic2Foam.CONSTRUCTION_FOAM)) {
				state.randomTick(level, absolute, level.getRandom());
			}
			assertWall(helper, foam);
		});
	}

	private static void assertWall(GameTestHelper helper, BlockPos pos) {
		BlockState state = helper.getBlockState(pos);
		check(helper, state.is(Ic2Foam.CONSTRUCTION_FOAM_WALL), "not a wall: " + state);
		check(helper, state.getValue(FoamWallBlock.COLOR) == DyeColor.LIGHT_GRAY, "wall colour " + state.getValue(FoamWallBlock.COLOR));
	}

	static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, message);
	}
}
