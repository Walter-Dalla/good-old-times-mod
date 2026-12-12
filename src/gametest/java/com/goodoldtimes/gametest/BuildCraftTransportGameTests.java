package com.goodoldtimes.gametest;

import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.GenericPipeBlockEntity;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.PipeTransport;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** In-world checks of the BuildCraft pipes as blocks: their block entities. */
public class BuildCraftTransportGameTests {
	/** The structure pipe, placed, has no block entity. */
	@GameTest
	public void structurePipeHasNoBlockEntity(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_STRUCTURE_PIPE));
		BlockEntity entity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
		check(helper, entity == null, "the structure pipe has " + entity);
		helper.succeed();
	}

	/**
	 * Places every pipe of {@code transport} on its own position, two blocks apart, and checks that
	 * each has a block entity of {@code type} whose kind is the block's kind.
	 */
	static void checkBlockEntities(GameTestHelper helper, PipeTransport transport, BlockEntityType<?> type) {
		int placed = 0;
		for (PipeKind kind : PipeKind.values()) {
			if (kind.transport() != transport) {
				continue;
			}
			BlockPos pos = new BlockPos(1 + 2 * (placed % 3), 2, 1 + 2 * (placed / 3));
			placed++;
			helper.setBlock(pos, BuildCraftTransport.block(kind));
			BlockEntity entity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
			check(helper, entity != null && entity.getType() == type, kind + " has " + entity);
			check(helper, ((GenericPipeBlockEntity) entity).kind() == kind, kind + " has the block entity of " + ((GenericPipeBlockEntity) entity).kind());
		}
		check(helper, placed > 0, "no pipe carries " + transport);
	}

	static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
