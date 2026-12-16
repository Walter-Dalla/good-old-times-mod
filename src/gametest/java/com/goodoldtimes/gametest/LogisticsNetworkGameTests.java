package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsDisplay;
import com.goodoldtimes.logisticspipes.LogisticsLevel;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.routing.PathSearch;
import com.goodoldtimes.logisticspipes.routing.RouterNet;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;

/** In-world checks of Logistics Pipes: the routing network. */
public class LogisticsNetworkGameTests {
	/** Longer than two search periods: what was not found by then is not going to be. */
	private static final int TWO_SEARCHES = 45;

	/** Each of the 13, placed, has a {@code logistics_pipe} block entity that knows its kind. */
	@GameTest
	public void everyLogisticsPipeHasItsBlockEntity(GameTestHelper helper) {
		for (LogisticsPipeKind kind : LogisticsPipeKind.values()) {
			BlockPos pos = apart(kind);
			helper.setBlock(pos, LogisticsBlocks.block(kind));
			BlockEntity entity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
			check(helper, entity != null && entity.getType() == LogisticsBlocks.PIPE, kind + " has " + entity);
			check(helper, pipe(helper, pos).logisticsKind() == kind, kind + " has the block entity of " + pipe(helper, pos).logisticsKind());
			check(helper, pipe(helper, pos).kind() == PipeKind.LOGISTICS_PIPE, kind + " is a pipe of kind " + pipe(helper, pos).kind());
		}
		helper.succeed();
	}

	/** Only the five chassis point to a face; placed, to none. */
	@GameTest
	public void chassisHasTheTargetProperty(GameTestHelper helper) {
		for (LogisticsPipeKind kind : LogisticsPipeKind.values()) {
			BlockPos pos = apart(kind);
			helper.setBlock(pos, LogisticsBlocks.block(kind));
			boolean target = helper.getBlockState(pos).hasProperty(GenericPipeBlock.TARGET);
			check(helper, target == kind.name().startsWith("CHASSIS"), kind + (target ? " has a target" : " has no target"));
			check(helper, !target || helper.getBlockState(pos).getValue(GenericPipeBlock.TARGET) == GenericPipeBlock.Target.NONE,
					kind + " starts with a target");
		}
		helper.succeed();
	}

	/** Each of the 13, broken, leaves one item of itself and nothing else. */
	@GameTest
	public void pipeDropsItselfWhenBroken(GameTestHelper helper) {
		for (LogisticsPipeKind kind : LogisticsPipeKind.values()) {
			BlockPos pos = apart(kind);
			helper.setBlock(pos, LogisticsBlocks.block(kind));
			helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
		}
		for (LogisticsPipeKind kind : LogisticsPipeKind.values()) {
			int dropped = BuildCraftItemPipeGameTests.groundCount(helper, LogisticsBlocks.item(kind));
			check(helper, dropped == 1, kind + " left " + dropped + " of itself");
		}
		helper.succeed();
	}

	/**
	 * A logistics pipe between a stone and a cobblestone pipe draws both arms, and each of the two
	 * draws its own towards it; a stone pipe beside a cobblestone one, further off, does not.
	 */
	@GameTest
	public void logisticsPipeJoinsStoneAndCobblestonePipes(GameTestHelper helper) {
		BlockPos middle = new BlockPos(3, 2, 2);
		helper.setBlock(middle, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		helper.setBlock(middle.west(), BuildCraftTransport.block(PipeKind.STONE_TRANSPORT_PIPE));
		helper.setBlock(middle.east(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		BlockPos stone = new BlockPos(3, 2, 5);
		helper.setBlock(stone, BuildCraftTransport.block(PipeKind.STONE_TRANSPORT_PIPE));
		helper.setBlock(stone.east(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.runAfterDelay(5, () -> {
			check(helper, arm(helper, middle, Direction.WEST) && arm(helper, middle.west(), Direction.EAST), "not joined to the stone pipe");
			check(helper, arm(helper, middle, Direction.EAST) && arm(helper, middle.east(), Direction.WEST), "not joined to the cobblestone pipe");
			check(helper, !arm(helper, stone, Direction.EAST), "stone joins cobblestone");
			helper.succeed();
		});
	}

	/** A basic logistics pipe item goes through a stripes pipe: the pipe there becomes it, and joins the network. */
	@GameTest(maxTicks = 200)
	public void stripesPipeTurnsIntoALogisticsPipe(GameTestHelper helper) {
		BlockPos stripes = new BlockPos(2, 2, 3);
		helper.setBlock(stripes.west(), Blocks.CHEST);
		helper.setBlock(stripes, BuildCraftTransport.block(PipeKind.STRIPES_TRANSPORT_PIPE));
		helper.setBlock(stripes.east(), Blocks.CHEST);
		BuildCraftItemPipeGameTests.insert(helper, stripes, Direction.WEST, new ItemStack(LogisticsBlocks.item(LogisticsPipeKind.BASIC)));
		BuildCraftItemPipeGameTests.insert(helper, stripes, Direction.WEST, new ItemStack(Items.DIAMOND, 6));
		helper.succeedWhen(() -> {
			check(helper, helper.getBlockState(stripes).is(LogisticsBlocks.block(LogisticsPipeKind.BASIC)),
					"the pipe is " + helper.getBlockState(stripes));
			check(helper, pipe(helper, stripes).net() != null, "the new pipe is in no network");
			check(helper, pipe(helper, stripes).items().stream().anyMatch(item -> item.stack().is(Items.DIAMOND) && item.stack().getCount() == 6),
					"the new pipe lost the diamonds");
		});
	}

	/** Five cobblestone pipes between two logistics pipes: each finds the other, at metric 6. */
	@GameTest(maxTicks = 100)
	public void twoPipesSeeEachOtherThroughPlainPipes(GameTestHelper helper) {
		BlockPos first = new BlockPos(0, 2, 3);
		line(helper, first, Direction.EAST, 5);
		helper.succeedWhen(() -> seeEachOther(helper, first, Direction.EAST, first.east(6), 6));
	}

	/** The longest straight line: 49 plain pipes between. It stands upright, where no other test is. */
	@GameTest(maxTicks = 100, skyAccess = true)
	public void fortyNinePipesBetweenIsSeen(GameTestHelper helper) {
		BlockPos first = new BlockPos(3, 1, 3);
		line(helper, first, Direction.UP, 49);
		helper.startSequence().thenWaitUntil(() -> seeEachOther(helper, first, Direction.UP, first.above(50), 50))
				.thenExecute(() -> clear(helper, first, 51))
				.thenSucceed();
	}

	/** One plain pipe more than the longest line: joined all the way, and neither end finds the other. */
	@GameTest(maxTicks = 100, skyAccess = true)
	public void fiftyPipesBetweenIsTooFar(GameTestHelper helper) {
		BlockPos first = new BlockPos(3, 1, 3);
		line(helper, first, Direction.UP, 50);
		helper.startSequence().thenExecuteAfter(TWO_SEARCHES, () -> {
			for (int i = 0; i <= 50; i++) {
				check(helper, arm(helper, first.above(i), Direction.UP) && arm(helper, first.above(i + 1), Direction.DOWN), "the line is cut above " + i);
			}
			findsNothing(helper, first);
			findsNothing(helper, first.above(51));
			clear(helper, first, 52);
		}).thenSucceed();
	}

	@GameTest(maxTicks = 150)
	public void ironPipeSplitsTheNetwork(GameTestHelper helper) {
		splitsTheNetwork(helper, PipeKind.IRON_TRANSPORT_PIPE);
	}

	@GameTest(maxTicks = 150)
	public void obsidianPipeSplitsTheNetwork(GameTestHelper helper) {
		splitsTheNetwork(helper, PipeKind.OBSIDIAN_TRANSPORT_PIPE);
	}

	/**
	 * Two logistics pipes with three plain pipes between, the middle one of {@code kind}: joined on
	 * both sides, yet neither end finds the other; with cobblestone in its place both do.
	 */
	private static void splitsTheNetwork(GameTestHelper helper, PipeKind kind) {
		BlockPos first = new BlockPos(1, 2, 3);
		BlockPos last = first.east(4);
		BlockPos middle = first.east(2);
		line(helper, first, Direction.EAST, 3);
		helper.setBlock(middle, BuildCraftTransport.block(kind));
		// The line stood whole for a moment, before any tick: no search ran over it.
		helper.startSequence().thenExecuteAfter(TWO_SEARCHES, () -> {
			check(helper, arm(helper, middle, Direction.WEST) && arm(helper, middle, Direction.EAST), kind + " is not joined to the line");
			findsNothing(helper, first);
			findsNothing(helper, last);
			helper.setBlock(middle, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		}).thenWaitUntil(() -> seeEachOther(helper, first, Direction.EAST, last, 4)).thenSucceed();
	}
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
					unload(helper, pipe);
					check(helper, pipe.net() == null && !net.reachable(id[0], id[0]), "the unloaded pipe is still in the network");
					pipe.serverTick();
					check(helper, pipe.net() == net && id[0].equals(pipe.routerId()), "it came back as " + pipe.routerId());
					check(helper, net.reachable(id[0], pipe(helper, other).routerId()), "it did not search on its first tick back");
				})
				.thenSucceed();
	}

	/** A pipe that left the network by unloading is not brought back by a neighbour's search. */
	@GameTest(maxTicks = 100)
	public void neighbourSearchLeavesAnUnloadedPipeOut(GameTestHelper helper) {
		BlockPos unloaded = new BlockPos(3, 2, 3);
		BlockPos neighbour = unloaded.east();
		helper.setBlock(unloaded, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		helper.setBlock(neighbour, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		helper.startSequence().thenWaitUntil(() -> seeEachOther(helper, unloaded, Direction.EAST, neighbour, 1))
				.thenExecute(() -> {
					LogisticsPipeBlockEntity pipe = pipe(helper, unloaded);
					RouterNet net = pipe.net();
					unload(helper, pipe);
					searchNow(helper, neighbour);
					check(helper, pipe.net() == null, "the search brought the unloaded pipe back");
					check(helper, !net.reachable(pipe.routerId(), pipe.routerId()), "the unloaded pipe is in the network");
					check(helper, pipe(helper, neighbour).found().isEmpty(), "the search found " + pipe(helper, neighbour).found());
				})
				.thenSucceed();
	}

	/**
	 * A pipe placed beside one that searches before the new one ticks: it joins then, and its own
	 * first tick searches at once, under the same id and the same place in the join order.
	 */
	@GameTest(maxTicks = 100)
	public void foundBeforeItsFirstTickJoinsOnce(GameTestHelper helper) {
		BlockPos old = new BlockPos(3, 2, 3);
		BlockPos placed = old.east();
		helper.setBlock(old, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		UUID[] id = new UUID[1];
		int[] offset = new int[1];
		helper.startSequence().thenWaitUntil(() -> check(helper, pipe(helper, old).net() != null, "the first pipe is in no network"))
				.thenExecute(() -> {
					// The arm is given: a block set by a test draws it only a tick later.
					helper.setBlock(placed, LogisticsBlocks.block(LogisticsPipeKind.BASIC).defaultBlockState()
							.setValue(GenericPipeBlock.CONNECTED.get(Direction.WEST), true));
					LogisticsPipeBlockEntity pipe = pipe(helper, placed);
					check(helper, pipe.net() == null && pipe.routerId() == null, "the placed pipe joined before any search");
					searchNow(helper, old);
					check(helper, pipe.net() != null && pipe.net() == pipe(helper, old).net(), "the search did not bring the placed pipe in");
					sees(helper, old, Direction.EAST, placed, 1);
					check(helper, pipe.found().isEmpty(), "the placed pipe searched without a tick");
					id[0] = pipe.routerId();
					offset[0] = pipe.net().offset(id[0]);
					pipe.serverTick();
					sees(helper, placed, Direction.WEST, old, 1);
				})
				.thenExecuteAfter(TWO_SEARCHES, () -> {
					LogisticsPipeBlockEntity pipe = pipe(helper, placed);
					check(helper, id[0].equals(pipe.routerId()), "the id became " + pipe.routerId());
					check(helper, pipe.net().offset(id[0]) == offset[0], "it joined a second time");
					seeEachOther(helper, old, Direction.EAST, placed, 1);
				})
				.thenSucceed();
	}

	/** Two pipes broken before their first tick, one of them already found by a neighbour: the network keeps neither. */
	@GameTest(maxTicks = 100)
	public void brokenBeforeItsFirstTickLeavesNothing(GameTestHelper helper) {
		BlockPos old = new BlockPos(3, 2, 3);
		BlockPos foundFirst = old.east();
		BlockPos neverFound = old.above(3);
		helper.setBlock(old, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		helper.startSequence().thenWaitUntil(() -> check(helper, pipe(helper, old).net() != null, "the first pipe is in no network"))
				.thenExecute(() -> {
					helper.setBlock(foundFirst, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
					helper.setBlock(neverFound, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
					LogisticsPipeBlockEntity found = pipe(helper, foundFirst);
					LogisticsPipeBlockEntity unseen = pipe(helper, neverFound);
					searchNow(helper, old);
					RouterNet net = pipe(helper, old).net();
					UUID id = found.routerId();
					check(helper, id != null && net.reachable(pipe(helper, old).routerId(), id), "the search did not bring the placed pipe in");
					helper.destroyBlock(foundFirst);
					helper.destroyBlock(neverFound);
					check(helper, found.net() == null && !net.reachable(id, id), "the broken pipe is still in the network");
					check(helper, unseen.net() == null && unseen.routerId() == null, "a pipe nobody saw joined");
					searchNow(helper, old);
					check(helper, pipe(helper, old).found().isEmpty() && pipe(helper, old).routedFaces().isEmpty(), "the broken pipe is still found");
				})
				.thenSucceed();
	}

	/**
	 * Each dimension has a network of its own, and loses it when it unloads. The End stands for a
	 * dimension that goes: no test puts anything in it.
	 */
	@GameTest
	public void networkIsForgottenWithItsLevel(GameTestHelper helper) {
		ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
		check(helper, end != null, "the server has no End");
		RouterNet here = LogisticsLevel.of(helper.getLevel());
		RouterNet there = LogisticsLevel.of(end);
		check(helper, here != there, "two dimensions share a network");
		check(helper, LogisticsLevel.of(end) == there, "the End has two networks");
		ServerLevelEvents.UNLOAD.invoker().onLevelUnload(end.getServer(), end);
		check(helper, LogisticsLevel.of(end) != there, "the network outlived its level");
		check(helper, LogisticsLevel.of(helper.getLevel()) == here, "another level lost its network");
		helper.succeed();
	}

	/**
	 * When the server stops, every network and every display is forgotten, and a pipe placed later
	 * joins a network of its own. The stop is told to the whole mod, and the networks of all the
	 * dimensions go, so the test is in the Nether: no test of the Overworld runs beside it. The other
	 * tests in the Nether do: none of them may read a network, an order screen, a remote or the wind,
	 * which the stop forgets and nothing restores. The start that follows gives the running server
	 * back to the Ender Storage.
	 */
	@GameTest(dimension = "minecraft:the_nether", maxTicks = 100)
	public void networkIsEmptyAfterTheServerStopHook(GameTestHelper helper) {
		BlockPos first = new BlockPos(1, 2, 1);
		BlockPos last = first.east(2);
		BlockPos later = new BlockPos(3, 2, 5);
		line(helper, first, Direction.EAST, 1);
		RouterNet[] old = new RouterNet[1];
		UUID[] ids = new UUID[2];
		helper.startSequence().thenWaitUntil(() -> seeEachOther(helper, first, Direction.EAST, last, 2))
				.thenExecute(() -> {
					ServerLevel level = helper.getLevel();
					old[0] = LogisticsLevel.of(level);
					ids[0] = pipe(helper, first).routerId();
					ids[1] = pipe(helper, last).routerId();
					ServerPlayer player = helper.makeMockServerPlayerInLevel();
					LogisticsDisplay.show(player, pipe(helper, first), router -> true);
					boolean shown = LogisticsDisplay.keptForTest(player.getUUID());
					boolean found = LogisticsLevel.pipe(level, ids[0]) == pipe(helper, first) && LogisticsLevel.pipe(level, ids[1]) == pipe(helper, last);

					ServerLifecycleEvents.SERVER_STOPPED.invoker().onServerStopped(level.getServer());
					ServerLifecycleEvents.SERVER_STARTED.invoker().onServerStarted(level.getServer());

					boolean kept = LogisticsDisplay.keptForTest(player.getUUID());
					level.getServer().getPlayerList().remove(player);
					check(helper, shown && found, "before the stop: shown " + shown + ", found " + found);
					check(helper, !kept, "the display outlived the server");
					check(helper, LogisticsLevel.of(level) != old[0], "the network outlived the server");
					for (UUID id : ids) {
						check(helper, !LogisticsLevel.of(level).reachable(id, id) && LogisticsLevel.pipe(level, id) == null, "a router outlived the server");
					}
					for (int i = 0; i < 3; i++) {
						helper.setBlock(first.east(i), Blocks.AIR);
					}
					helper.setBlock(later, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
				})
				.thenWaitUntil(() -> check(helper, pipe(helper, later).net() != null, "the pipe placed later is in no network"))
				.thenExecute(() -> {
					LogisticsPipeBlockEntity pipe = pipe(helper, later);
					check(helper, pipe.net() == LogisticsLevel.of(helper.getLevel()) && pipe.net() != old[0], "the pipe placed later joined the old network");
					check(helper, pipe.net().byCost(pipe.routerId()).equals(List.of(pipe.routerId())), "it reaches " + pipe.net().byCost(pipe.routerId()));
					check(helper, pipe.net().offset(pipe.routerId()) == 1, "it is not the first of its network");
					check(helper, LogisticsLevel.pipe(helper.getLevel(), pipe.routerId()) == pipe, "the network does not find it");
				})
				.thenSucceed();
	}

	/** The very block entity that was removed, put back in its place, joins again under its id. */
	@GameTest(maxTicks = 100)
	public void blockEntityPutBackJoinsAgain(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		LogisticsPipeBlockEntity pipe = pipe(helper, pos);
		UUID[] id = new UUID[1];
		helper.startSequence().thenWaitUntil(() -> check(helper, pipe.net() != null, "the pipe is in no network"))
				.thenExecute(() -> {
					id[0] = pipe.routerId();
					helper.getLevel().removeBlockEntity(helper.absolutePos(pos));
					check(helper, pipe.isRemoved() && pipe.net() == null, "the removed pipe is still in the network");
					helper.getLevel().setBlockEntity(pipe);
				})
				.thenWaitUntil(() -> check(helper, pipe.net() != null, "the pipe put back is in no network"))
				.thenExecute(() -> check(helper, pipe(helper, pos) == pipe && id[0].equals(pipe.routerId()), "it came back as " + pipe.routerId()))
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

	/** Tells the pipe its block entity unloads, as the game does when its chunk goes. */
	private static void unload(GameTestHelper helper, LogisticsPipeBlockEntity pipe) {
		ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.invoker().onUnload(pipe, helper.getLevel());
	}

	/** Makes the pipe search in this very tick: one that joins again searches at once. */
	private static void searchNow(GameTestHelper helper, BlockPos pos) {
		unload(helper, pipe(helper, pos));
		pipe(helper, pos).serverTick();
	}

	/** The pipe is in the network and its searches found no other pipe. */
	private static void findsNothing(GameTestHelper helper, BlockPos pos) {
		check(helper, pipe(helper, pos).net() != null, "the pipe at " + pos + " is in no network");
		check(helper, pipe(helper, pos).found().isEmpty(), "the pipe at " + pos + " finds " + pipe(helper, pos).found());
	}

	/** A basic logistics pipe, {@code between} cobblestone pipes towards {@code side}, and another one. */
	private static void line(GameTestHelper helper, BlockPos first, Direction side, int between) {
		for (int i = 0; i <= between + 1; i++) {
			Block block = i == 0 || i == between + 1 ? LogisticsBlocks.block(LogisticsPipeKind.BASIC)
					: BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE);
			helper.setBlock(first.relative(side, i), block);
		}
	}

	/** Takes away an upright line, which stands out of the test's structure. */
	private static void clear(GameTestHelper helper, BlockPos first, int height) {
		for (int i = 0; i < height; i++) {
			helper.setBlock(first.above(i), Blocks.AIR);
		}
	}

	/** A place for each kind, none beside another. */
	private static BlockPos apart(LogisticsPipeKind kind) {
		return new BlockPos(2 * (kind.ordinal() % 4), 2, 2 * (kind.ordinal() / 4));
	}

	private static boolean arm(GameTestHelper helper, BlockPos pos, Direction side) {
		return helper.getBlockState(pos).getValue(GenericPipeBlock.CONNECTED.get(side));
	}

	static LogisticsPipeBlockEntity pipe(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, LogisticsPipeBlockEntity.class);
	}
}
