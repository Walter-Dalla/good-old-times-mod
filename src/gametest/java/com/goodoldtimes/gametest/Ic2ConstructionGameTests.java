package com.goodoldtimes.gametest;

import com.goodoldtimes.ic2.Ic2Construction;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** In-world checks of the IndustrialCraft 2 construction area. */
public class Ic2ConstructionGameTests {
	/** A hand click leaves the reinforced door shut; a redstone block beside it opens it. */
	@GameTest
	public void reinforcedDoorOpensOnlyWithRedstone(GameTestHelper helper) {
		BlockPos lower = new BlockPos(2, 1, 2);
		helper.setBlock(lower.below(), Blocks.STONE);
		BlockState door = Ic2Construction.REINFORCED_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
		helper.setBlock(lower, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
		helper.setBlock(lower.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
		check(helper, Ic2Construction.REINFORCED_DOOR.getExplosionResistance() == Ic2Construction.BLAST_RESISTANCE,
				"door blast resistance " + Ic2Construction.REINFORCED_DOOR.getExplosionResistance());
		check(helper, Ic2Construction.REINFORCED_STONE.getExplosionResistance() == 90.0F,
				"stone blast resistance " + Ic2Construction.REINFORCED_STONE.getExplosionResistance());
		check(helper, Ic2Construction.REINFORCED_GLASS.getExplosionResistance() == 90.0F,
				"glass blast resistance " + Ic2Construction.REINFORCED_GLASS.getExplosionResistance());
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.useBlock(lower, player);
		helper.useBlock(lower.above(), player);
		check(helper, !helper.getBlockState(lower).getValue(DoorBlock.OPEN), "a hand opened the door");
		helper.setBlock(lower.east(), Blocks.REDSTONE_BLOCK);
		helper.succeedWhen(() -> {
			check(helper, helper.getBlockState(lower).getValue(DoorBlock.OPEN), "redstone left the lower half shut");
			check(helper, helper.getBlockState(lower.above()).getValue(DoorBlock.OPEN), "redstone left the upper half shut");
		});
	}

	static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, message);
	}
}
