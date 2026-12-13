package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import java.util.HashMap;
import java.util.Map;

import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.EngineBlock;
import com.goodoldtimes.buildcraft.EngineKind;
import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.PowerPipeBlockEntity;
import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.PipeTransport;
import com.goodoldtimes.buildcraft.transport.PowerPipeRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * In-world checks of the BuildCraft pipes that carry MJ. The mod has no machine that asks for MJ
 * yet: a lodestone placed by these tests is a test-only receiver asking 100 MJ, found by the MJ
 * lookup once the test gave its position one ({@link #receiver}).
 */
public class BuildCraftPowerPipeGameTests {
	private static final Map<BlockPos, TestReceiver> RECEIVERS = new HashMap<>();
	private static final int REQUEST = 100;
	private static final double INJECTED = 10.0;
	private static final int INJECT_TICKS = 20;

	static {
		BuildCraftEnergy.MJ.registerForBlocks((level, pos, state, entity, context) -> RECEIVERS.get(pos), Blocks.LODESTONE);
	}

	/** Every power pipe, placed, has a {@code power_pipe} block entity of its own kind. */
	@GameTest
	public void powerPipesHaveTheirBlockEntity(GameTestHelper helper) {
		BuildCraftTransportGameTests.checkBlockEntities(helper, PipeTransport.POWER, BuildCraftTransport.POWER_PIPE);
		helper.succeed();
	}

	/**
	 * Two lines of three conductive pipes, one stone and one golden, each ending on a test receiver:
	 * 10 MJ injected into the west face of each first pipe on each of 20 ticks. Each receiver gets
	 * less than was injected and more than zero, and the golden line delivers more than the stone one.
	 */
	@GameTest(maxTicks = 60)
	public void powerReachesTheReceiver(GameTestHelper helper) {
		BlockPos stoneStart = new BlockPos(1, 2, 1);
		BlockPos goldStart = new BlockPos(1, 2, 4);
		TestReceiver stone = line(helper, stoneStart, PipeKind.STONE_CONDUCTIVE_PIPE, true);
		TestReceiver gold = line(helper, goldStart, PipeKind.GOLDEN_CONDUCTIVE_PIPE, true);
		inject(helper, stoneStart);
		inject(helper, goldStart);
		helper.runAfterDelay(INJECT_TICKS + 20, () -> {
			double injected = INJECTED * INJECT_TICKS;
			check(helper, stone.received > 0 && stone.received < injected, "the stone line delivered " + stone.received);
			check(helper, gold.received > 0 && gold.received < injected, "the golden line delivered " + gold.received);
			check(helper, gold.received > stone.received, "golden " + gold.received + ", stone " + stone.received);
			helper.succeed();
		});
	}

	/** The same stone line with no receiver: what is injected never leaves the first pipe. */
	@GameTest(maxTicks = 40)
	public void noRequestNoPower(GameTestHelper helper) {
		BlockPos start = new BlockPos(1, 2, 3);
		line(helper, start, PipeKind.STONE_CONDUCTIVE_PIPE, false);
		inject(helper, start);
		helper.onEachTick(() -> {
			PowerPipeRule second = pipeAt(helper, start.east()).rule();
			for (MjSide face : MjSide.values()) {
				check(helper, second.power(face) == 0 && second.nextPower(face) == 0, "the second pipe got power on " + face);
			}
		});
		helper.runAfterDelay(INJECT_TICKS + 10, helper::succeed);
	}

	/**
	 * A stone pipe given requests and power for the next tick, saved and loaded into a new block
	 * entity: every face key is in the tag and each face comes back with its four values.
	 */
	@GameTest
	public void savedPipeKeepsItsPower(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.STONE_CONDUCTIVE_PIPE));
		PowerPipeBlockEntity original = pipeAt(helper, pos);
		long time = helper.getLevel().getGameTime();
		original.rule().receive(MjSide.WEST, 12.5, time);
		original.rule().request(MjSide.EAST, 40, time);
		original.rule().load(MjSide.NORTH, 7, 8, 3.25, 4.5);
		CompoundTag tag = original.saveWithFullMetadata(helper.getLevel().registryAccess());
		for (String key : new String[] {"down", "up", "north", "south", "west", "east"}) {
			check(helper, tag.contains(key), "saved no " + key + ": " + tag);
		}
		BlockEntity loaded = BlockEntity.loadStatic(original.getBlockPos(), original.getBlockState(), tag, helper.getLevel().registryAccess());
		check(helper, loaded instanceof PowerPipeBlockEntity, "loaded " + loaded);
		PowerPipeRule before = original.rule();
		PowerPipeRule after = ((PowerPipeBlockEntity) loaded).rule();
		for (MjSide face : MjSide.values()) {
			check(helper, after.request(face) == before.request(face) && after.nextRequest(face) == before.nextRequest(face),
					face + " requests " + after.request(face) + " / " + after.nextRequest(face));
			check(helper, after.power(face) == before.power(face) && after.nextPower(face) == before.nextPower(face),
					face + " power " + after.power(face) + " / " + after.nextPower(face));
		}
		check(helper, after.nextPower(MjSide.WEST) > 0 && after.nextRequest(MjSide.EAST) == 40 && after.nextRequest(MjSide.NORTH) == 8,
				"the values set were not kept");
		helper.succeed();
	}

	/**
	 * A powered redstone engine, a wooden conductive pipe, two stone conductive pipes and a test
	 * receiver in a row: the engine turns to the wooden pipe, the wooden pipe points at the engine, and
	 * the receiver gets MJ.
	 */
	@GameTest(maxTicks = 300)
	public void engineFeedsTheReceiverThroughPipes(GameTestHelper helper) {
		BlockPos enginePos = new BlockPos(0, 2, 3);
		BlockPos wood = enginePos.east();
		helper.setBlock(wood, BuildCraftTransport.block(PipeKind.WOODEN_CONDUCTIVE_PIPE));
		helper.setBlock(wood.east(), BuildCraftTransport.block(PipeKind.STONE_CONDUCTIVE_PIPE));
		helper.setBlock(wood.east(2), BuildCraftTransport.block(PipeKind.STONE_CONDUCTIVE_PIPE));
		TestReceiver receiver = new TestReceiver(REQUEST);
		receiver(helper, wood.east(3), receiver);
		helper.setBlock(enginePos, BuildCraftEnergy.block(EngineKind.REDSTONE));
		helper.setBlock(enginePos.north(), Blocks.REDSTONE_BLOCK);
		helper.succeedWhen(() -> {
			check(helper, helper.getBlockState(enginePos).getValue(EngineBlock.FACING) == Direction.EAST,
					"the engine faces " + helper.getBlockState(enginePos).getValue(EngineBlock.FACING));
			check(helper, helper.getBlockState(wood).getValue(GenericPipeBlock.TARGET) == GenericPipeBlock.Target.WEST,
					"the wooden pipe points at " + helper.getBlockState(wood).getValue(GenericPipeBlock.TARGET));
			check(helper, receiver.received > 0, "the receiver got nothing");
		});
	}

	/** A redstone engine placed beside a stone conductive pipe only does not turn to it: it stays facing up. */
	@GameTest
	public void stonePipeIsNoEngineTarget(GameTestHelper helper) {
		BlockPos enginePos = new BlockPos(3, 2, 3);
		helper.setBlock(enginePos.east(), BuildCraftTransport.block(PipeKind.STONE_CONDUCTIVE_PIPE));
		helper.setBlock(enginePos, BuildCraftEnergy.block(EngineKind.REDSTONE));
		helper.runAfterDelay(2, () -> {
			check(helper, helper.getBlockState(enginePos).getValue(EngineBlock.FACING) == Direction.UP,
					"the engine faces " + helper.getBlockState(enginePos).getValue(EngineBlock.FACING));
			check(helper, pipeAt(helper, enginePos.east()).mjReceiver() == null, "the stone pipe takes MJ");
			helper.succeed();
		});
	}

	/**
	 * Power moving through a stone line to a test receiver: within the sync period the middle pipe sends
	 * the clients a sync, and its update tag is no longer the one of the idle pipe.
	 */
	@GameTest(maxTicks = 40)
	public void movingPowerIsSynced(GameTestHelper helper) {
		BlockPos start = new BlockPos(1, 2, 3);
		line(helper, start, PipeKind.STONE_CONDUCTIVE_PIPE, true);
		PowerPipeBlockEntity middle = pipeAt(helper, start.east());
		CompoundTag idle = middle.getUpdateTag(helper.getLevel().registryAccess());
		long begin = helper.getLevel().getGameTime();
		inject(helper, start);
		helper.runAfterDelay(INJECT_TICKS, () -> {
			check(helper, middle.lastSyncTime() >= begin, "no sync since the power came: last at " + middle.lastSyncTime());
			CompoundTag now = middle.getUpdateTag(helper.getLevel().registryAccess());
			check(helper, !now.equals(idle), "the update tag did not change: " + now);
			helper.succeed();
		});
	}

	/** A wooden conductive pipe loaded from a tag with MJ keeps it in the store engines feed and saves it back. */
	@GameTest
	public void savedWoodenConductivePipeKeepsItsStore(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.WOODEN_CONDUCTIVE_PIPE));
		PowerPipeBlockEntity original = pipeAt(helper, pos);
		CompoundTag tag = original.saveWithFullMetadata(helper.getLevel().registryAccess());
		check(helper, tag.contains("mj"), "saved no mj: " + tag);
		tag.putFloat("mj", 123.5F);
		BlockEntity loaded = BlockEntity.loadStatic(original.getBlockPos(), original.getBlockState(), tag, helper.getLevel().registryAccess());
		check(helper, loaded instanceof PowerPipeBlockEntity, "loaded " + loaded);
		PowerPipeBlockEntity back = (PowerPipeBlockEntity) loaded;
		check(helper, back.mjReceiver() instanceof MjBuffer store && store.stored() == 123.5F, "mj " + back.mjReceiver());
		CompoundTag again = back.saveWithFullMetadata(helper.getLevel().registryAccess());
		check(helper, again.getFloatOr("mj", 0.0F) == 123.5F, "saved back " + again);
		helper.succeed();
	}

	/** Three pipes of {@code kind} eastwards from {@code start}, and a test receiver after them when {@code withReceiver}. */
	private static TestReceiver line(GameTestHelper helper, BlockPos start, PipeKind kind, boolean withReceiver) {
		for (int i = 0; i < 3; i++) {
			helper.setBlock(start.east(i), BuildCraftTransport.block(kind));
		}
		TestReceiver receiver = new TestReceiver(REQUEST);
		if (withReceiver) {
			receiver(helper, start.east(3), receiver);
		}
		return receiver;
	}

	/** {@link #INJECTED} MJ into the west face of the pipe at {@code pos} on each of the first {@link #INJECT_TICKS} ticks. */
	private static void inject(GameTestHelper helper, BlockPos pos) {
		int[] ticks = {0};
		helper.onEachTick(() -> {
			if (ticks[0]++ < INJECT_TICKS) {
				pipeAt(helper, pos).rule().receive(MjSide.WEST, INJECTED, helper.getLevel().getGameTime());
			}
		});
	}

	/** The test receiver at {@code pos}: a lodestone whose MJ lookup gives {@code receiver}. */
	static void receiver(GameTestHelper helper, BlockPos pos, TestReceiver receiver) {
		RECEIVERS.put(helper.absolutePos(pos), receiver);
		helper.setBlock(pos, Blocks.LODESTONE);
	}

	static PowerPipeBlockEntity pipeAt(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, PowerPipeBlockEntity.class);
	}

	/** A receiver that asks for a fixed amount and adds up what it gets. */
	static final class TestReceiver implements MjReceiver {
		private final int request;
		double received;

		TestReceiver(int request) {
			this.request = request;
		}

		@Override
		public int minReceived() {
			return 1;
		}

		@Override
		public int maxReceived() {
			return 1000;
		}

		@Override
		public int powerRequest() {
			return request;
		}

		@Override
		public void receive(float quantity, MjSide from) {
			received += quantity;
		}
	}
}
