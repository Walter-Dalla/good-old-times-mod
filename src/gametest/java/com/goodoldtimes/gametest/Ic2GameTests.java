package com.goodoldtimes.gametest;

import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.EuStorageBlockEntity;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.energy.RedstoneMode;
import com.goodoldtimes.ic2.energy.StorageTier;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * In-world checks of the IndustrialCraft 2 electric blocks. Blocks stand side by side: a storage
 * block's facing touching another block's input face is a path of loss 0.1, with no cable.
 */
public class Ic2GameTests {
	/** The middle of the empty 8 × 8 × 8 structure, away from its walls. */
	private static final BlockPos A = new BlockPos(3, 2, 3);
	/** East of {@link #A}. */
	private static final BlockPos B = A.east();
	private static final int TICKS = 10;

	/** A BatBox facing another one fills it packet by packet, and loses exactly what it gives. */
	@GameTest
	public void batBoxFeedsTheBatBoxItFaces(GameTestHelper helper) {
		EuStorageBlockEntity a = storage(helper, A, StorageTier.BATBOX, Direction.EAST, 3200);
		EuStorageBlockEntity b = storage(helper, B, StorageTier.BATBOX, Direction.UP, 0);
		helper.runAfterDelay(TICKS, () -> {
			int gained = b.buffer().energy();
			check(helper, gained > 0, "B received nothing");
			check(helper, gained % 32 == 0, "B holds " + gained + ", not a multiple of 32");
			check(helper, a.buffer().energy() + gained == 3200, "A holds " + a.buffer().energy() + " after giving " + gained);
			helper.succeed();
		});
	}

	/** A BatBox beside A but not on A's facing gets nothing. */
	@GameTest
	public void batBoxOnlyFeedsThroughItsFace(GameTestHelper helper) {
		EuStorageBlockEntity a = storage(helper, A, StorageTier.BATBOX, Direction.WEST, 3200);
		EuStorageBlockEntity b = storage(helper, B, StorageTier.BATBOX, Direction.UP, 0);
		helper.runAfterDelay(TICKS, () -> {
			check(helper, b.buffer().energy() == 0, "B received " + b.buffer().energy());
			check(helper, a.buffer().energy() == 3200, "A gave " + (3200 - a.buffer().energy()));
			helper.succeed();
		});
	}

	/** An MFE packet (128) is above a BatBox's limit (32): the BatBox is gone, with no drop of itself. */
	@GameTest
	public void mfeBlowsUpTheBatBoxItFeeds(GameTestHelper helper) {
		storage(helper, A, StorageTier.MFE, Direction.EAST, 1280);
		storage(helper, B, StorageTier.BATBOX, Direction.UP, 0);
		helper.runAfterDelay(TICKS, () -> {
			helper.assertBlockPresent(Blocks.AIR, B);
			helper.assertItemEntityNotPresent(Ic2.storageItem(StorageTier.BATBOX), B, 8.0);
			helper.succeed();
		});
	}

	/** A block placed after the source's first emissions is found: the placement reaches the network. */
	@GameTest
	public void batBoxPlacedLaterIsFed(GameTestHelper helper) {
		storage(helper, A, StorageTier.BATBOX, Direction.EAST, 3200);
		helper.startSequence()
				.thenExecuteAfter(5, () -> storage(helper, B, StorageTier.BATBOX, Direction.UP, 0))
				.thenExecuteAfter(TICKS, () -> check(helper, energy(helper, B) > 0, "B placed later received nothing"))
				.thenSucceed();
	}

	/** Turning a feeding BatBox away from its receiver stops the flow. */
	@GameTest
	public void batBoxTurnedAwayStopsFeeding(GameTestHelper helper) {
		storage(helper, A, StorageTier.BATBOX, Direction.EAST, 3200);
		storage(helper, B, StorageTier.BATBOX, Direction.UP, 0);
		int[] atTurn = new int[1];
		helper.startSequence()
				.thenExecuteAfter(TICKS, () -> {
					check(helper, energy(helper, B) > 0, "B was not fed before the turn");
					BlockState state = helper.getBlockState(A);
					helper.setBlock(A, state.setValue(EuStorageBlock.FACING, Direction.NORTH));
					atTurn[0] = energy(helper, B);
				})
				.thenExecuteAfter(TICKS, () -> check(helper, energy(helper, B) == atTurn[0],
						"B grew from " + atTurn[0] + " to " + energy(helper, B) + " after the turn"))
				.thenSucceed();
	}

	/** Energy and redstone mode are written and read back. */
	@GameTest
	public void storageKeepsEnergyAndModeThroughSaveAndLoad(GameTestHelper helper) {
		EuStorageBlockEntity saved = storage(helper, A, StorageTier.MFSU, Direction.UP, 1234567);
		saved.buffer().setMode(RedstoneMode.HOLD_WHEN_POWERED_UNLESS_FULL);
		CompoundTag tag = saved.saveWithoutMetadata(helper.getLevel().registryAccess());
		check(helper, tag.getIntOr("energy", -1) == 1234567, "saved energy " + tag);
		check(helper, tag.getIntOr("redstone_mode", -1) == 5, "saved mode " + tag);

		EuStorageBlockEntity loaded = new EuStorageBlockEntity(helper.absolutePos(B), saved.getBlockState());
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		check(helper, loaded.buffer().energy() == 1234567, "loaded energy " + loaded.buffer().energy());
		check(helper, loaded.buffer().mode() == RedstoneMode.HOLD_WHEN_POWERED_UNLESS_FULL, "loaded mode " + loaded.buffer().mode());

		CompoundTag wrong = tag.copy();
		wrong.putInt("redstone_mode", 9);
		wrong.putInt("energy", Integer.MAX_VALUE);
		EuStorageBlockEntity clamped = new EuStorageBlockEntity(helper.absolutePos(B), saved.getBlockState());
		clamped.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), wrong));
		check(helper, clamped.buffer().mode() == RedstoneMode.NOTHING, "mode 9 read as " + clamped.buffer().mode());
		check(helper, clamped.buffer().energy() == StorageTier.MFSU.capacity() + StorageTier.MFSU.output() - 1,
				"energy read as " + clamped.buffer().energy());
		helper.succeed();
	}

	/** Places a storage block of {@code tier} facing {@code facing} and sets its energy. */
	private static EuStorageBlockEntity storage(GameTestHelper helper, BlockPos pos, StorageTier tier, Direction facing, int energy) {
		helper.setBlock(pos, Ic2.storageBlock(tier).defaultBlockState().setValue(EuStorageBlock.FACING, facing));
		EuStorageBlockEntity storage = helper.getBlockEntity(pos, EuStorageBlockEntity.class);
		storage.buffer().setEnergy(energy);
		return storage;
	}

	private static int energy(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, EuStorageBlockEntity.class).buffer().energy();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
