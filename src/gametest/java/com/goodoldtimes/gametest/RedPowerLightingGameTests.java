package com.goodoldtimes.gametest;

import com.goodoldtimes.redpower.LampBlock;
import com.goodoldtimes.redpower.RedPowerLighting;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

/** In-world checks of the RedPower 2 lamps. */
public class RedPowerLightingGameTests {
	private static final BlockPos LAMP = new BlockPos(3, 2, 3);
	private static final LampBlock RED = RedPowerLighting.lamps().get(DyeColor.RED);

	/** Every face of the lamp is tried; the state is read right after the power appears, in the same tick. */
	@GameTest
	public void lampLightsInTheSameTickAsThePower(GameTestHelper helper) {
		BlockPos.betweenClosedStream(LAMP.offset(-1, -1, -1), LAMP.offset(1, 1, 1))
				.filter(pos -> pos.distManhattan(LAMP) == 1)
				.forEach(power -> {
					helper.setBlock(LAMP, RED);
					helper.assertBlockProperty(LAMP, LampBlock.LIT, false);
					helper.setBlock(power, Blocks.REDSTONE_BLOCK);
					helper.assertBlockProperty(LAMP, LampBlock.LIT, true);
					helper.setBlock(power, Blocks.AIR);
				});
		helper.succeed();
	}

	/** One of two powers leaving keeps it lit; the last one leaving puts it out with no wait. */
	@GameTest
	public void lampGoesOffInTheSameTickThePowerLeaves(GameTestHelper helper) {
		helper.setBlock(LAMP, RED);
		helper.setBlock(LAMP.east(), Blocks.REDSTONE_BLOCK);
		helper.setBlock(LAMP.west(), Blocks.REDSTONE_BLOCK);
		helper.setBlock(LAMP.east(), Blocks.AIR);
		helper.assertBlockProperty(LAMP, LampBlock.LIT, true);
		helper.setBlock(LAMP.west(), Blocks.AIR);
		helper.assertBlockProperty(LAMP, LampBlock.LIT, false);
		helper.succeed();
	}

	/** The light engine runs apart from the tick, so the light of the block is waited for. */
	@GameTest
	public void litLampGivesLightFifteen(GameTestHelper helper) {
		helper.setBlock(LAMP, RED);
		helper.assertValueEqual(helper.getBlockState(LAMP).getLightEmission(), 0, "light of the unlit lamp");
		helper.setBlock(LAMP.below(), Blocks.REDSTONE_BLOCK);
		helper.assertValueEqual(helper.getBlockState(LAMP).getLightEmission(), 15, "light of the lit lamp");
		helper.succeedWhen(() -> helper.assertValueEqual(
				helper.getLevel().getBrightness(LightLayer.BLOCK, helper.absolutePos(LAMP)), 15, "block light at the lamp"));
	}

	@GameTest
	public void lampPlacedBesidePowerStartsLit(GameTestHelper helper) {
		helper.setBlock(LAMP.north(), Blocks.REDSTONE_BLOCK);
		helper.setBlock(LAMP, RED);
		helper.assertBlockProperty(LAMP, LampBlock.LIT, true);
		helper.succeed();
	}

	/**
	 * Dust with a second dust to its north runs north to south unless something else draws it: the lamp
	 * to its west does, and the power of the line then lights the lamp.
	 */
	@GameTest
	public void redstoneDustPointsAtTheLamp(GameTestHelper helper) {
		BlockPos dust = LAMP.east();
		helper.setBlock(dust.below(), Blocks.STONE);
		helper.setBlock(dust.north().below(), Blocks.STONE);
		helper.setBlock(LAMP, RED);
		helper.setBlock(dust.north(), Blocks.REDSTONE_WIRE);
		helper.setBlock(dust, Blocks.REDSTONE_WIRE);
		helper.assertBlockProperty(dust, RedstoneWireBlock.WEST, RedstoneSide.SIDE);
		helper.assertBlockProperty(dust, RedstoneWireBlock.NORTH, RedstoneSide.SIDE);
		helper.assertBlockProperty(dust, RedstoneWireBlock.EAST, RedstoneSide.NONE);
		helper.assertBlockProperty(LAMP, LampBlock.LIT, false);
		helper.setBlock(dust.north().east(), Blocks.REDSTONE_BLOCK);
		helper.assertBlockProperty(LAMP, LampBlock.LIT, true);
		helper.succeed();
	}

	/** Every colour, lit, drops one of its own item. */
	@GameTest
	public void lampDropsItself(GameTestHelper helper) {
		helper.setBlock(LAMP.below(), Blocks.REDSTONE_BLOCK);
		RedPowerLighting.lamps().forEach((colour, lamp) -> {
			helper.setBlock(LAMP, lamp);
			helper.getLevel().destroyBlock(helper.absolutePos(LAMP), true);
			helper.assertItemEntityCountIs(RedPowerLighting.lampItems().get(colour), LAMP, 2.0, 1);
		});
		helper.succeed();
	}
}
