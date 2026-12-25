package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.Ee2Sounds;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;

/** In-world checks of Equivalent Exchange 2; each area has its own class. */
public class Ee2GameTests {
	private static final BlockPos PUSHED = new BlockPos(3, 2, 3);

	/** The original's matter blocks carried a tile entity, which the 1.2.5 piston never moves. */
	@GameTest
	public void pistonsDoNotMoveTheMatterBlocks(GameTestHelper helper) {
		helper.assertTrue(pushable(helper, Blocks.COBBLESTONE), "a piston moves cobblestone");
		for (Block block : List.of(Ee2Materials.DARK_MATTER_BLOCK, Ee2Materials.RED_MATTER_BLOCK)) {
			helper.assertFalse(pushable(helper, block), "a piston moves " + block);
		}
		helper.succeed();
	}

	@GameTest
	public void matterBlocksKeepTheOriginalStrength(GameTestHelper helper) {
		assertStrength(helper, Ee2Materials.DARK_MATTER_BLOCK, 1000000.0F);
		assertStrength(helper, Ee2Materials.RED_MATTER_BLOCK, 2000000.0F);
		helper.succeed();
	}

	private static void assertStrength(GameTestHelper helper, Block block, float strength) {
		helper.assertValueEqual(block.defaultDestroyTime(), strength, "hardness of " + block);
		helper.assertValueEqual(block.getExplosionResistance(), strength, "explosion resistance of " + block);
	}

	/** The ids are saved in every world, so a changed one loses what stacks hold. */
	@GameTest
	public void componentsAndSoundsKeepTheirIds(GameTestHelper helper) {
		assertIds(helper, BuiltInRegistries.DATA_COMPONENT_TYPE,
				List.of(Ee2Components.KLEIN_POINTS, Ee2Components.STORED_EMC, Ee2Components.CHARGE, Ee2Components.MODE, Ee2Components.ACTIVE),
				List.of("ee2_klein_points", "ee2_stored_emc", "ee2_charge", "ee2_mode", "ee2_active"));
		assertIds(helper, BuiltInRegistries.SOUND_EVENT,
				List.of(Ee2Sounds.TRANSMUTE, Ee2Sounds.CHARGE_TICK, Ee2Sounds.FLASH, Ee2Sounds.BREAK, Ee2Sounds.HEAL,
						Ee2Sounds.DESTRUCT, Ee2Sounds.GUST, Ee2Sounds.KINESIS, Ee2Sounds.LAUNCH, Ee2Sounds.NOVA,
						Ee2Sounds.PHILBALL, Ee2Sounds.TOCK, Ee2Sounds.WALL, Ee2Sounds.WATERBALL, Ee2Sounds.WIND),
				List.of("ee2.transmute", "ee2.charge_tick", "ee2.flash", "ee2.break", "ee2.heal",
						"ee2.destruct", "ee2.gust", "ee2.kinesis", "ee2.launch", "ee2.nova",
						"ee2.philball", "ee2.tock", "ee2.wall", "ee2.waterball", "ee2.wind"));
		helper.succeed();
	}

	private static <T> void assertIds(GameTestHelper helper, Registry<T> registry, List<? extends T> entries, List<String> paths) {
		for (int i = 0; i < paths.size(); i++) {
			helper.assertValueEqual(String.valueOf(registry.getKey(entries.get(i))), "good-old-times:" + paths.get(i), "id " + paths.get(i));
		}
	}

	/** Whether a piston pushing east would move {@code block}. */
	private static boolean pushable(GameTestHelper helper, Block block) {
		helper.setBlock(PUSHED, block);
		return PistonBaseBlock.isPushable(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(PUSHED), Direction.EAST, false, Direction.EAST);
	}
}
