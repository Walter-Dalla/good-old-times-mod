package com.goodoldtimes.gametest;

import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.transport.PipeKind;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What the gametests of Forestry's farms share. Positions are relative to the test. */
final class ForestryFarmKit {
	/** Replaces a block without its block entity spilling what it holds. */
	private static final int WITHOUT_SPILLING = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;

	private ForestryFarmKit() {
	}

	/** Places {@code block} and gives its block entity. */
	static <T extends BlockEntity> T place(GameTestHelper helper, BlockPos pos, Block block, Class<T> type) {
		helper.setBlock(pos, block);
		return helper.getBlockEntity(pos, type);
	}

	/** An item pipe that keeps what enters it for a while: BuildCraft's cobblestone one. */
	static void pipe(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
	}

	static int count(Container container, Item item) {
		return container.countItem(item);
	}

	/** How many of {@code item} lie on the ground of the test. */
	static int lying(GameTestHelper helper, Item item) {
		return helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item))
				.mapToInt(ItemStack::getCount).sum();
	}

	/** As after a reload of the world: the same block with a new block entity, loaded from what the old one saved. */
	static <T extends BlockEntity> T reload(GameTestHelper helper, BlockPos pos, Class<T> type) {
		ServerLevel level = helper.getLevel();
		BlockEntity old = helper.getBlockEntity(pos, type);
		BlockPos at = old.getBlockPos();
		BlockState state = old.getBlockState();
		CompoundTag saved = old.saveWithFullMetadata(level.registryAccess());
		level.setBlock(at, Blocks.AIR.defaultBlockState(), WITHOUT_SPILLING);
		level.setBlock(at, state, WITHOUT_SPILLING);
		BlockEntity loaded = BlockEntity.loadStatic(at, state, saved, level.registryAccess());
		check(helper, loaded != null, "nothing loaded from " + saved);
		level.setBlockEntity(loaded);
		return helper.getBlockEntity(pos, type);
	}

	static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
