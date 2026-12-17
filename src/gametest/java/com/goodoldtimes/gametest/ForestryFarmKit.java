package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.forestry.FactoryMachineBlockEntity;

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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** What the gametests of Forestry's farms share. Positions are relative to the test. */
final class ForestryFarmKit {
	/** Replaces a block without its block entity spilling what it holds. */
	private static final int WITHOUT_SPILLING = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;

	/** The padding of a test with a whole plot: what stands on {@link #PLOT_CENTRE} may work twelve blocks to each side. */
	static final int PLOT_PADDING = 16;
	static final BlockPos PLOT_CENTRE = new BlockPos(4, 2, 4);
	private static final int PLOT_REACH = 12;
	private static final int PLOT_TOP = 10;
	private static final int WITHOUT_UPDATES = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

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

	/** Empties the plot, the walls of the test included, over a floor of stone one block below its centre. */
	static void clearPlot(GameTestHelper helper) {
		for (BlockPos pos : plot(-1)) {
			Block block = pos.getY() < PLOT_CENTRE.getY() ? Blocks.STONE : Blocks.AIR;
			helper.getLevel().setBlock(helper.absolutePos(pos), block.defaultBlockState(), WITHOUT_UPDATES);
		}
		lyingOnPlot(helper).forEach(ItemEntity::discard);
	}

	/** Leaves nothing of the plot, its floor included, to grow, flow or fall next to the other tests. */
	static void removePlot(GameTestHelper helper) {
		for (BlockPos pos : plot(-1)) {
			helper.getLevel().setBlock(helper.absolutePos(pos), Blocks.AIR.defaultBlockState(), WITHOUT_UPDATES);
		}
		lyingOnPlot(helper).forEach(ItemEntity::discard);
	}

	/** The cells of the plot that hold a block like that, above its floor. */
	static List<BlockPos> blocksOnPlot(GameTestHelper helper, Predicate<BlockState> wanted) {
		List<BlockPos> found = new ArrayList<>();
		for (BlockPos pos : plot(0)) {
			if (wanted.test(helper.getBlockState(pos))) {
				found.add(pos.immutable());
			}
		}
		return found;
	}

	/** As {@link #lying}, over the whole plot, which is wider than the test. */
	static int lyingOnPlot(GameTestHelper helper, Item item) {
		return lyingOnPlot(helper).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static List<ItemEntity> lyingOnPlot(GameTestHelper helper) {
		BlockPos centre = helper.absolutePos(PLOT_CENTRE);
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(centre).inflate(PLOT_REACH + 1));
	}

	private static Iterable<BlockPos> plot(int bottom) {
		return BlockPos.betweenClosed(PLOT_CENTRE.offset(-PLOT_REACH, bottom, -PLOT_REACH), PLOT_CENTRE.offset(PLOT_REACH, PLOT_TOP, PLOT_REACH));
	}

	/** One run of the machine's own ticker, on the MJ it has. */
	static void tick(GameTestHelper helper, FactoryMachineBlockEntity machine) {
		ServerLevel level = helper.getLevel();
		BlockState state = machine.getBlockState();
		@SuppressWarnings("unchecked")
		BlockEntityTicker<BlockEntity> ticker = (BlockEntityTicker<BlockEntity>) state.getTicker(level, machine.getType());
		Objects.requireNonNull(ticker).tick(level, machine.getBlockPos(), state, machine);
	}

	/** One tick with a full MJ store, which is then emptied: the machine rests when the game itself ticks it. */
	static void step(GameTestHelper helper, FactoryMachineBlockEntity machine) {
		machine.mj().setStored(machine.mj().capacity());
		tick(helper, machine);
		machine.mj().setStored(0.0F);
	}
}
