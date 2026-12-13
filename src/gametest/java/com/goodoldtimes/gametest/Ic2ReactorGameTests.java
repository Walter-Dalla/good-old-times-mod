package com.goodoldtimes.gametest;

import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.EuStorageBlockEntity;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Reactor;
import com.goodoldtimes.ic2.ReactorBlockEntity;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.reactor.ReactorRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * In-world checks of the IndustrialCraft 2 reactor area. A BatBox stands beside the reactor, its
 * input face touching: every packet arrives whole.
 */
public class Ic2ReactorGameTests {
	/** The middle of the empty 8 × 8 × 8 structure, two blocks above its floor. */
	private static final BlockPos A = new BlockPos(3, 2, 3);
	/** East of {@link #A}: the BatBox. */
	private static final BlockPos B = A.east();
	private static final int TICKS = 10;
	/** Long enough for at least two reactor ticks, whatever the phase. */
	private static final int TWO_REACTOR_TICKS = 2 * ReactorRule.TICK_PERIOD + 5;

	/**
	 * A uranium cell alone pulses once per reactor tick: 10 EU per game tick go out, every game
	 * tick, and the cell has worn by one use per reactor tick.
	 */
	@GameTest(maxTicks = 100)
	public void reactorWithOneUraniumCellEmitsTenEuPerTick(GameTestHelper helper) {
		ReactorBlockEntity reactor = reactor(helper, A);
		EuStorageBlockEntity batBox = batBox(helper, B);
		reactor.setItem(0, new ItemStack(Ic2Reactor.URANIUM_CELL));
		int[] before = new int[1];
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, reactor.output() == 10, "output " + reactor.output()))
				.thenExecute(() -> {
					before[0] = batBox.buffer().energy();
					check(helper, reactor.getItem(0).getDamageValue() == 1, "the cell has damage " + reactor.getItem(0).getDamageValue());
				})
				.thenExecuteAfter(TICKS, () -> check(helper, batBox.buffer().energy() - before[0] == 10 * TICKS,
						"the BatBox got " + (batBox.buffer().energy() - before[0]) + " EU in " + TICKS + " ticks"))
				.thenSucceed();
	}

	/** Under a redstone signal the uranium does not pulse: no output, no wear, no heat. */
	@GameTest(maxTicks = 100)
	public void reactorStopsUnderRedstone(GameTestHelper helper) {
		ReactorBlockEntity reactor = reactor(helper, A);
		EuStorageBlockEntity batBox = batBox(helper, B);
		helper.setBlock(A.above(), Blocks.REDSTONE_BLOCK);
		reactor.setItem(0, new ItemStack(Ic2Reactor.URANIUM_CELL));
		helper.runAfterDelay(TWO_REACTOR_TICKS, () -> {
			check(helper, reactor.output() == 0, "output " + reactor.output());
			check(helper, reactor.getItem(0).is(Ic2Reactor.URANIUM_CELL) && reactor.getItem(0).getDamageValue() == 0,
					"the cell is " + reactor.getItem(0) + " with damage " + reactor.getItem(0).getDamageValue());
			check(helper, reactor.heat() == 0, "heat " + reactor.heat());
			check(helper, batBox.buffer().energy() == 0, "the BatBox holds " + batBox.buffer().energy());
			helper.succeed();
		});
	}

	/** What is no reactor part is thrown out at the next reactor tick. */
	@GameTest(maxTicks = 100)
	public void reactorThrowsOutWhatIsNoPart(GameTestHelper helper) {
		ReactorBlockEntity reactor = reactor(helper, A);
		reactor.setItem(1, new ItemStack(Items.STONE));
		helper.runAfterDelay(TWO_REACTOR_TICKS, () -> {
			check(helper, reactor.getItem(1).isEmpty(), "slot 1 holds " + reactor.getItem(1));
			helper.assertItemEntityPresent(Items.STONE, A, 2.0);
			helper.succeed();
		});
	}

	private static ReactorBlockEntity reactor(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Ic2Reactor.NUCLEAR_REACTOR);
		return helper.getBlockEntity(pos, ReactorBlockEntity.class);
	}

	/** An empty BatBox whose output faces up: every other face takes energy in. */
	private static EuStorageBlockEntity batBox(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Ic2.storageBlock(StorageTier.BATBOX).defaultBlockState().setValue(EuStorageBlock.FACING, Direction.UP));
		return helper.getBlockEntity(pos, EuStorageBlockEntity.class);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
