package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.Ic2MachineGameTests.check;

import com.goodoldtimes.ic2.Ic2Mining;
import com.goodoldtimes.ic2.PumpBlockEntity;
import com.goodoldtimes.ic2.device.PumpRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * In-world checks of the IndustrialCraft 2 mining area. Numbers come from {@link PumpRule} and
 * {@code docs/modpack/industrialcraft-2-mineracao.md}: a pump with energy is ready after
 * {@link PumpRule#READY} ticks and pumps on that same tick.
 */
public class Ic2MiningGameTests {
	/** The pump's spot, above the source; the structure's floor is two blocks down. */
	private static final BlockPos PUMP = new BlockPos(3, 2, 3);
	private static final BlockPos BELOW = PUMP.below();
	/** Ticks a little after the first pumping, so the dropped item has settled. */
	private static final int AFTER_READY = PumpRule.READY + 5;
	/** How far from the pump a dropped item is looked for. */
	private static final double DROP_RADIUS = 2.0;

	/** 200 EU charge the pump in 200 ticks; then the water source below becomes a water bucket, dropped beside it. */
	@GameTest(maxTicks = AFTER_READY + 20)
	public void pumpFillsABucketFromTheWaterBelow(GameTestHelper helper) {
		pool(helper, Blocks.WATER);
		PumpBlockEntity pump = pump(helper);
		pump.setItem(PumpBlockEntity.CONTAINER_SLOT, new ItemStack(Items.BUCKET));
		pump.rule().setEnergy(PumpRule.CAPACITY);
		helper.startSequence()
				.thenExecuteAfter(PumpRule.READY - 10, () -> {
					check(helper, pump.getItem(PumpBlockEntity.CONTAINER_SLOT).is(Items.BUCKET), "pumped before tick " + PumpRule.READY);
					check(helper, pump.rule().charge() > 0 && !pump.rule().ready(), "charge " + pump.rule().charge());
					helper.assertBlockPresent(Blocks.WATER, BELOW);
				})
				.thenExecuteAfter(AFTER_READY - (PumpRule.READY - 10), () -> {
					check(helper, pump.getItem(PumpBlockEntity.CONTAINER_SLOT).isEmpty(), "the bucket is still in the slot");
					check(helper, !helper.getBlockState(BELOW).is(Blocks.WATER) || !helper.getBlockState(BELOW).getFluidState().isSource(),
							"the source is still there: " + helper.getBlockState(BELOW));
					check(helper, pump.rule().charge() == 0 && pump.rule().energy() == 0,
							"charge " + pump.rule().charge() + ", energy " + pump.rule().energy());
					helper.assertItemEntityPresent(Items.WATER_BUCKET, PUMP, DROP_RADIUS);
				})
				.thenSucceed();
	}

	/** Places the pump. */
	private static PumpBlockEntity pump(GameTestHelper helper) {
		helper.setBlock(PUMP, Ic2Mining.PUMP.defaultBlockState());
		return helper.getBlockEntity(PUMP, PumpBlockEntity.class);
	}

	/** A one-block pool of {@code fluid} under the pump: the source walled in by stone, so it neither spreads nor drains. */
	private static void pool(GameTestHelper helper, Block fluid) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				helper.setBlock(BELOW.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
				if (dx != 0 || dz != 0) {
					helper.setBlock(BELOW.offset(dx, 0, dz), Blocks.STONE.defaultBlockState());
				}
			}
		}
		helper.setBlock(BELOW, fluid.defaultBlockState());
	}
}
