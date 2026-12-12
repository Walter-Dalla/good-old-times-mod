package com.goodoldtimes.gametest;

import com.goodoldtimes.buildcraft.BuildCraftFluids;
import com.goodoldtimes.buildcraft.OilDepositFeature;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/** In-world checks of BuildCraft: the oil and the fuel. */
public class BuildCraftGameTests {
	/** Where the oil source of the bucket test is placed. */
	private static final BlockPos SOURCE = new BlockPos(3, 2, 3);
	/** The block between the two sources of {@link #oilMakesNoNewSource}. */
	private static final BlockPos MIDDLE = new BlockPos(3, 2, 3);

	/** An oil source placed in the world is a source of oil; the bucket takes it whole and leaves air. */
	@GameTest
	public void oilBucketRoundTrip(GameTestHelper helper) {
		helper.setBlock(SOURCE, BuildCraftFluids.OIL_BLOCK);
		BlockState state = helper.getBlockState(SOURCE);
		FluidState fluid = state.getFluidState();
		check(helper, fluid.getType() == BuildCraftFluids.OIL && fluid.isSource(), "placed oil holds " + fluid);
		ItemStack bucket = ((BucketPickup) state.getBlock()).pickupBlock(null, helper.getLevel(), helper.absolutePos(SOURCE), state);
		check(helper, bucket.is(BuildCraftFluids.OIL_BUCKET) && bucket.getCount() == 1, "picked up " + bucket);
		check(helper, helper.getBlockState(SOURCE).isAir(), "left behind " + helper.getBlockState(SOURCE));
		helper.succeed();
	}

	/**
	 * Two oil sources with one empty block between them, on stone and walled in by stone: water
	 * would make the middle a third source; oil leaves it flowing.
	 */
	@GameTest(maxTicks = 80)
	public void oilMakesNoNewSource(GameTestHelper helper) {
		BlockPos west = MIDDLE.west();
		BlockPos east = MIDDLE.east();
		for (BlockPos pos : new BlockPos[] {west, MIDDLE, east}) {
			helper.setBlock(pos.below(), Blocks.STONE);
			helper.setBlock(pos.north(), Blocks.STONE);
			helper.setBlock(pos.south(), Blocks.STONE);
		}
		helper.setBlock(west.west(), Blocks.STONE);
		helper.setBlock(east.east(), Blocks.STONE);
		helper.setBlock(west, BuildCraftFluids.OIL_BLOCK);
		helper.setBlock(east, BuildCraftFluids.OIL_BLOCK);
		helper.runAfterDelay(6 * BuildCraftFluids.OIL_TICK_DELAY, () -> {
			FluidState middle = helper.getBlockState(MIDDLE).getFluidState();
			check(helper, middle.getType() == BuildCraftFluids.OIL, "the middle holds " + middle);
			check(helper, !middle.isSource(), "the middle became a source");
			check(helper, helper.getBlockState(west).getFluidState().isSource() && helper.getBlockState(east).getFluidState().isSource(),
					"a source was lost");
			helper.succeed();
		});
	}

	/** The fuel is never a block and its bucket cannot pour, but a tank reads one bucket of fuel in it. */
	@GameTest
	public void fuelIsNeverABlock(GameTestHelper helper) {
		BlockState legacy = BuildCraftFluids.FUEL.defaultFluidState().createLegacyBlock();
		check(helper, legacy.isAir(), "the fuel's block is " + legacy);
		check(helper, !(BuildCraftFluids.FUEL_BUCKET instanceof BucketItem), "the fuel bucket is a BucketItem");
		ItemStack stack = new ItemStack(BuildCraftFluids.FUEL_BUCKET);
		Storage<FluidVariant> storage = FluidStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
		check(helper, storage != null, "no fluid storage in the fuel bucket");
		long fuel = 0;
		for (StorageView<FluidVariant> view : storage) {
			if (view.getResource().equals(FluidVariant.of(BuildCraftFluids.FUEL))) {
				fuel += view.getAmount();
			}
		}
		check(helper, fuel == FluidConstants.BUCKET, "fuel in the bucket: " + fuel);
		helper.succeed();
	}

	/**
	 * The oil deposit's world over the test level: it sees the sand and the air of a column built
	 * here and its top, and {@code setOil} leaves an oil source. No ceiling over the structure, so the
	 * column is the highest block. The rule itself never runs here: it writes at absolute depths,
	 * outside the structure, in a world kept between runs.
	 */
	@GameTest(skyAccess = true)
	public void oilWorldAdapterReadsAndWrites(GameTestHelper helper) {
		BlockPos sand = new BlockPos(2, 2, 2);
		helper.setBlock(sand.below(), Blocks.STONE);
		helper.setBlock(sand, Blocks.SAND);
		BlockPos at = helper.absolutePos(sand);
		OilDepositFeature.LevelWorld world = new OilDepositFeature.LevelWorld(helper.getLevel(), new OilDepositFeature(), at);
		check(helper, world.isSand(at.getX(), at.getY(), at.getZ()) && !world.isAir(at.getX(), at.getY(), at.getZ()), "the sand is not seen");
		check(helper, world.isAir(at.getX(), at.getY() + 1, at.getZ()), "the air above the sand is not seen");
		check(helper, !world.isSand(at.getX(), at.getY() - 1, at.getZ()), "the stone reads as sand");
		check(helper, world.top(at.getX(), at.getZ()) == at.getY(), "top " + world.top(at.getX(), at.getZ()) + ", sand at " + at.getY());
		world.setOil(at.getX(), at.getY() + 1, at.getZ());
		FluidState oil = helper.getBlockState(sand.above()).getFluidState();
		check(helper, oil.getType() == BuildCraftFluids.OIL && oil.isSource(), "setOil left " + helper.getBlockState(sand.above()));
		check(helper, world.isOil(at.getX(), at.getY() + 1, at.getZ()), "the oil is not seen");
		// no spill around the structure before the next run
		helper.setBlock(sand.above(), Blocks.AIR);
		helper.succeed();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
