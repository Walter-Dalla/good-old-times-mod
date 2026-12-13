package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import com.goodoldtimes.buildcraft.BuildCraftFactory;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.FactoryMachine;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.MiningWellBlockEntity;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.factory.DigKind;
import com.goodoldtimes.buildcraft.factory.MiningWellRule;
import com.goodoldtimes.buildcraft.transport.PipeKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** In-world checks of the mining well, the mining pipe, the frame and the quarry of BuildCraft Factory. */
public class BuildCraftFactoryGameTests {
	/** The well's spot; the cells below it, down to the structure's floor, are set by each test. */
	private static final BlockPos WELL = new BlockPos(3, 5, 3);
	/** MJ given to the well on each tick it is fed: one dig's worth. */
	private static final float FEED = MiningWellRule.WORK_COST;
	/** Ticks a fed well is left to run into what stops it. */
	private static final int RUN_TICKS = 20;
	/**
	 * Two digs' worth plus the 1 MJ the store may lose at a loss mark in between: enough for two
	 * digs, never for a third.
	 */
	private static final float TWO_DIGS = 2 * MiningWellRule.WORK_COST + 1;

	/**
	 * A well over three stone blocks over bedrock, a chest east of it, 25 MJ a tick: the three cells
	 * become mining pipe, the chest holds the three cobblestone, and once on the bedrock the well
	 * asks power pipes for nothing.
	 */
	@GameTest(maxTicks = 100)
	public void miningWellDigsAColumnIntoAChest(GameTestHelper helper) {
		for (int i = 1; i <= 3; i++) {
			helper.setBlock(WELL.below(i), Blocks.STONE);
		}
		helper.setBlock(WELL.below(4), Blocks.BEDROCK);
		helper.setBlock(WELL.east(), Blocks.CHEST);
		MiningWellBlockEntity well = well(helper);
		feed(helper, well);
		helper.succeedWhen(() -> {
			for (int i = 1; i <= 3; i++) {
				check(helper, helper.getBlockState(WELL.below(i)).is(BuildCraftFactory.MINING_PIPE), "no pipe " + i + " below the well");
			}
			int held = BuildCraftItemPipeGameTests.chest(helper, WELL.east()).countItem(Items.COBBLESTONE);
			check(helper, held == 3, "the chest holds " + held + " cobblestone");
			check(helper, helper.getBlockState(WELL.below(4)).is(Blocks.BEDROCK), "the bedrock is gone");
			check(helper, well.mjReceiver().powerRequest() == 0, "the well still asks " + well.mjReceiver().powerRequest());
		});
	}

	/**
	 * Lava (a source held in by stone) right under a well fed 25 MJ a tick: it stays, and the well
	 * asks power pipes for nothing. The well keeps spending what it is given, so its store is not checked.
	 */
	@GameTest(maxTicks = RUN_TICKS + 20)
	public void miningWellStopsOnLava(GameTestHelper helper) {
		BlockPos lava = WELL.below();
		walledIn(helper, lava);
		helper.setBlock(lava, Blocks.LAVA);
		MiningWellBlockEntity well = well(helper);
		feed(helper, well);
		helper.runAfterDelay(RUN_TICKS, () -> {
			check(helper, helper.getBlockState(lava).is(Blocks.LAVA), "the lava is now " + helper.getBlockState(lava));
			check(helper, well.mjReceiver().powerRequest() == 0, "the well still asks " + well.mjReceiver().powerRequest());
			helper.succeed();
		});
	}

	/**
	 * Under the well: air, then water (a source held in by stone), then stone. With two digs' worth
	 * of MJ, the air and the water become mining pipe and the stone stays: each costs 25 MJ, the
	 * same as a solid block.
	 */
	@GameTest(maxTicks = RUN_TICKS + 20)
	public void miningWellDigsThroughWaterAndAir(GameTestHelper helper) {
		BlockPos air = WELL.below();
		BlockPos water = WELL.below(2);
		BlockPos stone = WELL.below(3);
		helper.setBlock(air, Blocks.AIR);
		walledIn(helper, water);
		helper.setBlock(water, Blocks.WATER);
		MiningWellBlockEntity well = well(helper);
		well.mjReceiver().receive(TWO_DIGS, MjSide.WEST);
		helper.runAfterDelay(RUN_TICKS, () -> {
			check(helper, helper.getBlockState(air).is(BuildCraftFactory.MINING_PIPE), "the air is now " + helper.getBlockState(air));
			check(helper, helper.getBlockState(water).is(BuildCraftFactory.MINING_PIPE), "the water is now " + helper.getBlockState(water));
			check(helper, helper.getBlockState(stone).is(Blocks.STONE), "the stone is now " + helper.getBlockState(stone));
			check(helper, well.buffer().stored() < MiningWellRule.WORK_COST, "the well still holds " + well.buffer().stored() + " MJ");
			helper.succeed();
		});
	}

	/**
	 * A well over one stone block over bedrock, with a cobblestone transport pipe east of it leading
	 * to a chest and no inventory beside the well: the cobblestone goes into the pipe and reaches the
	 * chest, none on the ground.
	 */
	@GameTest(maxTicks = 400)
	public void miningWellFeedsAPipe(GameTestHelper helper) {
		helper.setBlock(WELL.below(), Blocks.STONE);
		helper.setBlock(WELL.below(2), Blocks.BEDROCK);
		BlockPos pipe = WELL.east();
		helper.setBlock(pipe, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pipe.east(), Blocks.CHEST);
		MiningWellBlockEntity well = well(helper);
		feed(helper, well);
		helper.succeedWhen(() -> {
			int held = BuildCraftItemPipeGameTests.chest(helper, pipe.east()).countItem(Items.COBBLESTONE);
			check(helper, held == 1, "the chest after the pipe holds " + held + " cobblestone");
			check(helper, helper.getBlockEntity(pipe, ItemPipeBlockEntity.class).items().isEmpty(), "the pipe still holds items");
			check(helper, BuildCraftItemPipeGameTests.groundCount(helper, Items.COBBLESTONE) == 0, "cobblestone on the ground");
		});
	}

	/** A barrier under a well fed 25 MJ a tick stays, and the well asks power pipes for nothing. */
	@GameTest(maxTicks = RUN_TICKS + 20)
	public void miningWellLeavesIndestructibleBlocks(GameTestHelper helper) {
		helper.setBlock(WELL.below(), Blocks.BARRIER);
		MiningWellBlockEntity well = well(helper);
		feed(helper, well);
		helper.runAfterDelay(RUN_TICKS, () -> {
			check(helper, helper.getBlockState(WELL.below()).is(Blocks.BARRIER), "the barrier is now " + helper.getBlockState(WELL.below()));
			check(helper, well.mjReceiver().powerRequest() == 0, "the well still asks " + well.mjReceiver().powerRequest());
			helper.succeed();
		});
	}

	/**
	 * How a digging machine sorts the cases the well tests do not reach: flowing lava blocks, the
	 * snow layer is soft, a waterlogged slab is solid, and a position that is not loaded blocks.
	 */
	@GameTest
	public void digKindSortsTheEdgeCases(GameTestHelper helper) {
		BlockPos flowingLava = new BlockPos(1, 2, 1);
		BlockPos snow = new BlockPos(3, 2, 1);
		BlockPos slab = new BlockPos(5, 2, 1);
		helper.setBlock(flowingLava, Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 2));
		helper.setBlock(snow, Blocks.SNOW);
		helper.setBlock(slab, Blocks.OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
		checkKind(helper, flowingLava, DigKind.BLOCKING);
		checkKind(helper, snow, DigKind.SOFT);
		checkKind(helper, slab, DigKind.SOLID);
		BlockPos unloaded = helper.absolutePos(BlockPos.ZERO).offset(1_000_000, 0, 1_000_000);
		check(helper, !helper.getLevel().isLoaded(unloaded), "the far position is loaded");
		DigKind far = FactoryMachine.digKind(helper.getLevel(), unloaded);
		check(helper, far == DigKind.BLOCKING, "an unloaded position is " + far);
		helper.succeed();
	}

	/** The block at the test position {@code pos} sorts as {@code expected}. */
	private static void checkKind(GameTestHelper helper, BlockPos pos, DigKind expected) {
		BlockState state = helper.getBlockState(pos);
		DigKind kind = FactoryMachine.digKind(helper.getLevel(), helper.absolutePos(pos));
		check(helper, kind == expected, state + " is " + kind + ", not " + expected);
	}

	/** Places the well at {@link #WELL} and returns its block entity. */
	private static MiningWellBlockEntity well(GameTestHelper helper) {
		helper.setBlock(WELL, BuildCraftFactory.MINING_WELL);
		return helper.getBlockEntity(WELL, MiningWellBlockEntity.class);
	}

	/** {@link #FEED} MJ into the well on every tick, as an engine on its west face would. */
	private static void feed(GameTestHelper helper, MiningWellBlockEntity well) {
		helper.onEachTick(() -> well.mjReceiver().receive(FEED, MjSide.WEST));
	}

	/** Stone on the four sides of {@code pos} and under it, so a fluid set there stays. */
	private static void walledIn(GameTestHelper helper, BlockPos pos) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			helper.setBlock(pos.relative(side), Blocks.STONE);
		}
		helper.setBlock(pos.below(), Blocks.STONE);
	}
}
