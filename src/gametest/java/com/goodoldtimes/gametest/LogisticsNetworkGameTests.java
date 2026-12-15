package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import java.util.Set;
import java.util.UUID;

import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.routing.PathSearch;
import com.goodoldtimes.logisticspipes.routing.RouterNet;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;

/** In-world checks of Logistics Pipes: the routing network. */
public class LogisticsNetworkGameTests {
	/** A pipe that joined the network, saved and loaded, has the same router id. */
	@GameTest
	public void routerIdSurvivesSaveAndLoad(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		helper.succeedWhen(() -> {
			LogisticsPipeBlockEntity pipe = pipe(helper, pos);
			check(helper, pipe.net() != null, "the pipe is in no network");
			CompoundTag saved = pipe.saveWithFullMetadata(helper.getLevel().registryAccess());
			check(helper, saved.contains("routerId"), "no routerId key: " + saved);
			BlockEntity loaded = BlockEntity.loadStatic(pipe.getBlockPos(), pipe.getBlockState(), saved, helper.getLevel().registryAccess());
			check(helper, loaded instanceof LogisticsPipeBlockEntity, "loaded " + loaded);
			check(helper, pipe.routerId() != null && pipe.routerId().equals(((LogisticsPipeBlockEntity) loaded).routerId()),
					"the id " + pipe.routerId() + " came back as " + ((LogisticsPipeBlockEntity) loaded).routerId());
		});
	}

	/** A second pipe placed with the saved data of the first joins under an id of its own. */
	@GameTest(maxTicks = 40)
	public void copiedPipeTakesAnIdOfItsOwn(GameTestHelper helper) {
		BlockPos first = new BlockPos(1, 2, 3);
		BlockPos copy = new BlockPos(5, 2, 3);
		helper.setBlock(first, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		UUID[] id = new UUID[1];
		helper.startSequence().thenWaitUntil(() -> check(helper, pipe(helper, first).net() != null, "the first is in no network"))
				.thenExecute(() -> {
					id[0] = pipe(helper, first).routerId();
					CompoundTag saved = pipe(helper, first).saveWithoutMetadata(helper.getLevel().registryAccess());
					helper.setBlock(copy, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
					pipe(helper, copy).loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
					check(helper, id[0].equals(pipe(helper, copy).routerId()), "the copy was not given the id");
				})
				.thenWaitUntil(() -> check(helper, pipe(helper, copy).net() != null, "the copy is in no network"))
				.thenExecute(() -> {
					check(helper, id[0].equals(pipe(helper, first).routerId()), "the first pipe lost its id");
					check(helper, !id[0].equals(pipe(helper, copy).routerId()), "two pipes of the network share an id");
				})
				.thenSucceed();
	}

	/**
	 * Two pipes side by side: breaking one takes its router out of the network at once, and the
	 * other's next search no longer finds it.
	 */
	@GameTest(maxTicks = 100)
	public void routerLeavesWhenThePipeIsBroken(GameTestHelper helper) {
		BlockPos kept = new BlockPos(3, 2, 3);
		BlockPos broken = kept.east();
		helper.setBlock(kept, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		helper.setBlock(broken, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		helper.startSequence().thenWaitUntil(() -> seeEachOther(helper, kept, Direction.EAST, broken, 1))
				.thenExecute(() -> {
					RouterNet net = pipe(helper, kept).net();
					UUID here = pipe(helper, kept).routerId();
					UUID gone = pipe(helper, broken).routerId();
					check(helper, net.reachable(here, gone), "no route to the pipe beside");
					helper.destroyBlock(broken);
					check(helper, !net.reachable(gone, gone), "the broken pipe is still in the network");
					check(helper, !net.reachable(here, gone), "there is still a route to the broken pipe");
				})
				.thenWaitUntil(() -> check(helper, pipe(helper, kept).found().isEmpty(), "the other pipe still finds the broken one"))
				.thenSucceed();
	}

	/**
	 * A pipe whose block entity unloads leaves the network; ticking again, as after its chunk comes
	 * back, it returns under the same id and searches at once.
	 */
	@GameTest(maxTicks = 100)
	public void routerLeavesWhenItUnloadsAndComesBack(GameTestHelper helper) {
		BlockPos unloaded = new BlockPos(3, 2, 3);
		BlockPos other = unloaded.east();
		helper.setBlock(unloaded, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		helper.setBlock(other, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		UUID[] id = new UUID[1];
		helper.startSequence().thenWaitUntil(() -> seeEachOther(helper, unloaded, Direction.EAST, other, 1))
				.thenExecute(() -> {
					LogisticsPipeBlockEntity pipe = pipe(helper, unloaded);
					RouterNet net = pipe.net();
					id[0] = pipe.routerId();
					ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.invoker().onUnload(pipe, helper.getLevel());
					check(helper, pipe.net() == null && !net.reachable(id[0], id[0]), "the unloaded pipe is still in the network");
					pipe.serverTick();
					check(helper, pipe.net() == net && id[0].equals(pipe.routerId()), "it came back as " + pipe.routerId());
					check(helper, net.reachable(id[0], pipe(helper, other).routerId()), "it did not search on its first tick back");
				})
				.thenSucceed();
	}

	/**
	 * A pipe between two others, east and above: its update tag carries both faces as bits, the
	 * saved data does not, and a pipe that loads the tag, as the client does, has the same faces.
	 * With the two gone the faces empty out.
	 */
	@GameTest(maxTicks = 100)
	public void routedArmsReachTheUpdateTag(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		helper.setBlock(pos.east(), LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		helper.setBlock(pos.above(), LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		Set<Direction> faces = Set.of(Direction.UP, Direction.EAST);
		helper.startSequence().thenWaitUntil(() -> check(helper, pipe(helper, pos).routedFaces().equals(faces),
				"routed faces " + pipe(helper, pos).routedFaces()))
				.thenExecute(() -> {
					LogisticsPipeBlockEntity pipe = pipe(helper, pos);
					CompoundTag tag = pipe.getUpdateTag(helper.getLevel().registryAccess());
					check(helper, tag.getByteOr("routed", (byte) 0) == 0b100010, "the update tag: " + tag);
					check(helper, !tag.contains("routerId"), "the router id is sent to the client: " + tag);
					CompoundTag saved = pipe.saveWithoutMetadata(helper.getLevel().registryAccess());
					check(helper, !saved.contains("routed"), "the faces are saved: " + saved);
					LogisticsPipeBlockEntity client = new LogisticsPipeBlockEntity(pipe.getBlockPos(), pipe.getBlockState());
					client.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
					check(helper, client.routedFaces().equals(faces), "the client reads " + client.routedFaces());
					helper.destroyBlock(pos.east());
					helper.destroyBlock(pos.above());
				})
				.thenWaitUntil(() -> check(helper, pipe(helper, pos).routedFaces().isEmpty(),
						"still routed: " + pipe(helper, pos).routedFaces()))
				.thenSucceed();
	}

	/** Both pipes found each other, {@code b} towards {@code side} of {@code a} in a straight line, at {@code metric}. */
	private static void seeEachOther(GameTestHelper helper, BlockPos a, Direction side, BlockPos b, int metric) {
		sees(helper, a, side, b, metric);
		sees(helper, b, side.getOpposite(), a, metric);
	}

	private static void sees(GameTestHelper helper, BlockPos from, Direction side, BlockPos to, int metric) {
		UUID target = pipe(helper, to).routerId();
		check(helper, target != null, "the pipe at " + to + " is in no network");
		PathSearch.Found<BlockPos> way = pipe(helper, from).found().get(target);
		check(helper, way != null, "the pipe at " + from + " does not find the one at " + to);
		check(helper, way.metric() == metric, "metric " + way.metric() + " from " + from + ", not " + metric);
		check(helper, way.firstHop().name().equals(side.name()), "the route leaves by " + way.firstHop() + ", not " + side);
		check(helper, way.path().size() == metric + 1 && way.path().getFirst().equals(helper.absolutePos(from))
				&& way.path().getLast().equals(helper.absolutePos(to)), "the path is " + way.path());
	}

	static LogisticsPipeBlockEntity pipe(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, LogisticsPipeBlockEntity.class);
	}
}
