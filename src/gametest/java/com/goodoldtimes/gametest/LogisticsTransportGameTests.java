package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.chest;
import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.groundCount;
import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.insert;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.LogisticsNetworkGameTests.pipe;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.GateMenu;
import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.gate.GateKind;
import com.goodoldtimes.buildcraft.gate.Statements;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.TravelingItem;
import com.goodoldtimes.logisticspipes.BasicLogic;
import com.goodoldtimes.logisticspipes.ItemKey;
import com.goodoldtimes.logisticspipes.ItemSinkMenu;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsClicks;
import com.goodoldtimes.logisticspipes.LogisticsDisplay;
import com.goodoldtimes.logisticspipes.LogisticsItems;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.PipeHost;
import com.goodoldtimes.logisticspipes.PipeLogic;
import com.goodoldtimes.logisticspipes.routing.RoutedTag;
import com.goodoldtimes.logisticspipes.routing.SinkPriority;
import com.goodoldtimes.logisticspipes.routing.SinkReply;
import com.goodoldtimes.logisticspipes.routing.TransportMode;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of Logistics Pipes: items moving through the pipes. */
public class LogisticsTransportGameTests {
	/** A click with the wrench reaches the pipe's logic, once, standing or sneaking; not before the pipe joined. */
	@GameTest
	public void wrenchReachesTheLogic(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		Probe logic = logistics(helper, pos);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
		helper.useBlock(pos, player);
		check(helper, logic.wrenches == 0, "the wrench reached a pipe out of the network");
		helper.startSequence().thenWaitUntil(() -> joined(helper, pos))
				.thenExecute(() -> {
					helper.useBlock(pos, player);
					check(helper, logic.wrenches == 1, "one click reached the logic " + logic.wrenches + " times");
					player.setShiftKeyDown(true);
					InteractionResult result = gameClick(helper, player, pos);
					check(helper, result == InteractionResult.SUCCESS && logic.wrenches == 2, "the sneaking click: " + result + ", " + logic.wrenches + " in all");
				})
				.thenSucceed();
	}

	/**
	 * On a pipe with a gate the wrench goes to the logic and the gate stays shut; a stone opens the
	 * gate and fires none of the pipe's own clicks, which the tools and the sneaking empty hand do.
	 */
	@GameTest
	public void logisticsClickComesBeforeWiresAndGates(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		Probe logic = logistics(helper, pos);
		pipe(helper, pos).gate().setKind(GateKind.SINGLE);
		helper.startSequence().thenWaitUntil(() -> joined(helper, pos)).thenExecute(() -> {
			List<LogisticsClicks> fired = new ArrayList<>();
			List<LogisticsClicks.Handler> before = new ArrayList<>();
			for (LogisticsClicks click : LogisticsClicks.values()) {
				before.add(click.set((player, pipe) -> {
					check(helper, pipe == pipe(helper, pos), click + " got another pipe");
					fired.add(click);
					return InteractionResult.SUCCESS;
				}));
			}
			try {
				ServerPlayer player = helper.makeMockServerPlayerInLevel();
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
				helper.useBlock(pos, player);
				check(helper, logic.wrenches == 1, "one click reached the logic " + logic.wrenches + " times");
				check(helper, !(player.containerMenu instanceof GateMenu), "the wrench opened the gate");

				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
				helper.useBlock(pos, player);
				check(helper, player.containerMenu instanceof GateMenu, "the stone did not open the gate");
				check(helper, fired.isEmpty() && logic.wrenches == 1, "the stone fired " + fired);
				player.closeContainer();

				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(LogisticsItems.NETWORK_MONITOR));
				helper.useBlock(pos, player);
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(LogisticsItems.REMOTE_ORDERER));
				helper.useBlock(pos, player);
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				player.setShiftKeyDown(true);
				helper.useBlock(pos, player);
				check(helper, fired.equals(List.of(LogisticsClicks.MONITOR, LogisticsClicks.ORDERER, LogisticsClicks.DISPLAY)), "fired " + fired);
				check(helper, !(player.containerMenu instanceof GateMenu), "one of them opened the gate");
			} finally {
				for (LogisticsClicks click : LogisticsClicks.values()) {
					click.set(before.get(click.ordinal()));
				}
			}
		}).thenSucceed();
	}

	/** Five diamonds put in a logistics pipe go through three plain pipes to the one that wants them, and into its chest. */
	@GameTest(maxTicks = 200)
	public void itemTravelsToThePipeThatWantsIt(GameTestHelper helper) {
		Line line = new Line(helper);
		line.sink.reply = wants(SinkPriority.ITEM_SINK);
		helper.startSequence().thenWaitUntil(line::routed)
				.thenExecute(() -> insert(helper, FIRST, Direction.WEST, new ItemStack(Items.DIAMOND, 5)))
				.thenWaitUntil(() -> inChest(helper, LAST.east(), Items.DIAMOND, 5))
				.thenExecute(() -> {
					check(helper, line.sink.arrived.equals(List.of("5 diamond")), "arrived: " + line.sink.arrived);
					check(helper, line.sink.lost.isEmpty() && line.source.arrived.isEmpty(), "lost " + line.sink.lost + ", at the source " + line.source.arrived);
					check(helper, pipe(helper, LAST).session().received() == 5 && pipe(helper, LAST).lifetime().received() == 5,
							"received " + pipe(helper, LAST).session());
					check(helper, pipe(helper, FIRST).session().relayed() == 0, "the pipe that chose the way relayed " + pipe(helper, FIRST).session());
				})
				.thenSucceed();
	}

	/**
	 * The plain pipe in the middle of the line is saved and loaded with an item in it: the item keeps
	 * its whole tag and reaches its destination, though by then no pipe would be chosen for it.
	 */
	@GameTest(maxTicks = 200)
	public void destinationSurvivesSaveAndLoadInAPlainPipe(GameTestHelper helper) {
		Line line = new Line(helper);
		line.sink.reply = wants(SinkPriority.ITEM_SINK);
		BlockPos middle = FIRST.east(2);
		helper.startSequence().thenWaitUntil(line::routed)
				.thenExecute(() -> insert(helper, FIRST, Direction.WEST, new ItemStack(Items.DIAMOND, 5)))
				.thenWaitUntil(() -> check(helper, !plain(helper, middle).items().isEmpty(), "nothing in the middle pipe"))
				.thenExecute(() -> {
					line.sink.reply = null;
					ItemPipeBlockEntity loaded = reloaded(helper, plain(helper, middle));
					check(helper, loaded.items().size() == 1, "loaded " + loaded.items().size() + " items");
					check(helper, loaded.items().getFirst().tag() instanceof RoutedTag tag && pipe(helper, FIRST).routerId().equals(tag.source())
							&& pipe(helper, LAST).routerId().equals(tag.destination()) && tag.mode() == TransportMode.PASSIVE && !tag.doNotBuffer(),
							"the tag came back as " + loaded.items().getFirst().tag());
				})
				.thenWaitUntil(() -> inChest(helper, LAST.east(), Items.DIAMOND, 5))
				.thenSucceed();
	}

	/** A saved item whose mode nobody knows loads with no tag. */
	@GameTest
	public void unknownModeLoadsAsNoTag(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos.west(), Blocks.CHEST);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		insert(helper, pos, Direction.WEST, new ItemStack(Items.DIAMOND));
		ItemPipeBlockEntity pipe = plain(helper, pos);
		pipe.items().getFirst().setTag(new RoutedTag(null, UUID.randomUUID(), TransportMode.ACTIVE, true));
		CompoundTag saved = pipe.saveWithFullMetadata(helper.getLevel().registryAccess());
		CompoundTag routing = saved.getListOrEmpty("items").getCompoundOrEmpty(0).getCompoundOrEmpty("routing");
		check(helper, routing.getStringOr("mode", "").equals("ACTIVE"), "saved as " + routing);
		routing.putString("mode", "TELEPORT");
		ItemPipeBlockEntity loaded = loaded(helper, pipe, saved);
		check(helper, loaded.items().size() == 1 && loaded.items().getFirst().tag() == null, "loaded " + loaded.items());
		helper.succeed();
	}

	/**
	 * An item on its way to a pipe that cannot be reached gets another destination at the first
	 * logistics pipe; one that nobody else wants waits there. The old destination hears of both.
	 */
	@GameTest(maxTicks = 200)
	public void reassignedItemIsReportedLostToItsOldDestination(GameTestHelper helper) {
		Line line = new Line(helper);
		BlockPos apart = new BlockPos(3, 2, 6);
		Probe old = logistics(helper, apart);
		helper.startSequence().thenWaitUntil(() -> {
			line.routed();
			joined(helper, apart);
		}).thenExecute(() -> {
			line.sink.reply = wants(SinkPriority.TERMINUS);
			put(helper, FIRST, new ItemStack(Items.DIAMOND, 2), pipe(helper, apart).routerId());
		}).thenWaitUntil(() -> inChest(helper, LAST.east(), Items.DIAMOND, 2)).thenExecute(() -> {
			check(helper, old.lost.equals(List.of("2 diamond")), "lost: " + old.lost);
			check(helper, line.sink.lost.isEmpty(), "lost to the new destination: " + line.sink.lost);
			line.sink.reply = null;
			put(helper, FIRST, new ItemStack(Items.EMERALD, 3), pipe(helper, apart).routerId());
		}).thenWaitUntil(() -> check(helper, old.lost.size() > 1, "the second item is not lost yet"))
				.thenExecute(() -> check(helper, old.lost.equals(List.of("2 diamond", "3 emerald")), "lost: " + old.lost))
				.thenSucceed();
	}

	/**
	 * Five diamonds nobody wants disappear into the pipe for 40 ticks, come back just below the
	 * centre, going up, and drop there. The pipe is ticked by hand, so the count is exact.
	 */
	@GameTest
	public void itemWithoutADestinationWaitsFortyTicksThenDrops(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		waitingDiamonds(helper, pos, 5);
		LogisticsPipeBlockEntity pipe = pipe(helper, pos);
		check(helper, groundCount(helper, Items.DIAMOND) == 0, "the diamonds dropped without waiting");
		check(helper, waitsFor(pipe) == 40, "another wait than 40 ticks");
		check(helper, pipe.items().size() == 1 && text(pipe.items().getFirst().stack()).equals("5 diamond"), "released " + pipe.items());
		TravelingItem<ItemStack> item = pipe.items().getFirst();
		check(helper, item.entry() == MjSide.DOWN && Math.abs(item.progress() - 0.15) < 1.0E-9, "released at " + item.progress() + " from " + item.entry());
		int ticks = 0;
		while (!pipe.items().isEmpty() && ticks < 20) {
			pipe.serverTick();
			ticks++;
		}
		check(helper, ticks == 9 || ticks == 10, "at the centre after " + ticks + " ticks");
		check(helper, pipe.waiting().isEmpty() && groundCount(helper, Items.DIAMOND) == 5, groundCount(helper, Items.DIAMOND) + " diamonds dropped");
		check(helper, helper.getEntities(EntityTypes.ITEM).getFirst().getDeltaMovement().y > 0, "they were not thrown up");
		helper.succeed();
	}

	/** Stacks waiting in a pipe come back after a save and a load, and wait the 40 ticks whole again. */
	@GameTest
	public void bufferSurvivesSaveAndLoad(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		waitingDiamonds(helper, pos, 5);
		ticks(pipe(helper, pos), 15);
		LogisticsPipeBlockEntity loaded = (LogisticsPipeBlockEntity) reloaded(helper, pipe(helper, pos));
		check(helper, loaded.waiting().size() == 1 && text(loaded.waiting().getFirst()).equals("5 diamond"), "loaded " + loaded.waiting());
		// One tick more than a pipe that just took the stack: that one counted the tick it took it in.
		int waited = waitsFor(loaded);
		check(helper, waited == 41, "after the load it waited " + waited + " ticks");
		helper.succeed();
	}

	/** Broken, a pipe drops what waits in it, what it was about to send and what its logic holds, once each. */
	@GameTest
	public void brokenPipeDropsItsBuffer(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		Probe logic = waitingDiamonds(helper, pos, 5);
		logic.drops = List.of(new ItemStack(Items.BOOK, 2));
		logic.host().send(new ItemStack(Items.EMERALD, 3), Direction.WEST, null, TransportMode.UNKNOWN);
		logic.host().sendUnassigned(new ItemStack(Items.EMERALD, 4), Direction.WEST, TransportMode.PASSIVE);
		helper.destroyBlock(pos);
		check(helper, groundCount(helper, Items.DIAMOND) == 5, groundCount(helper, Items.DIAMOND) + " diamonds dropped");
		check(helper, groundCount(helper, Items.EMERALD) == 7, groundCount(helper, Items.EMERALD) + " emeralds dropped");
		check(helper, groundCount(helper, Items.BOOK) == 2, groundCount(helper, Items.BOOK) + " books dropped");
		helper.succeed();
	}

	/**
	 * A pipe that sent two stacks, received three items and passed one stack on keeps the three
	 * lifetime counters through a save and a load; the session's start again. The client gets none.
	 */
	@GameTest(maxTicks = 100)
	public void countersSurviveSaveAndLoad(GameTestHelper helper) {
		Line line = new Line(helper);
		helper.startSequence().thenWaitUntil(line::routed).thenExecute(() -> {
			LogisticsPipeBlockEntity pipe = pipe(helper, FIRST);
			put(helper, FIRST, new ItemStack(Items.DIAMOND, 3), pipe.routerId());
			put(helper, FIRST, new ItemStack(Items.DIAMOND, 8), pipe(helper, LAST).routerId());
			pipe.host().send(new ItemStack(Items.EMERALD, 2), Direction.UP, pipe(helper, LAST).routerId(), TransportMode.ACTIVE);
			pipe.host().sendUnassigned(new ItemStack(Items.EMERALD, 2), Direction.UP, TransportMode.PASSIVE);
			ticks(pipe, 60);
			LogisticsPipeBlockEntity.Counters counted = new LogisticsPipeBlockEntity.Counters(2, 3, 1);
			check(helper, pipe.session().equals(counted) && pipe.lifetime().equals(counted), "counted " + pipe.session() + ", in all " + pipe.lifetime());
			CompoundTag update = pipe.getUpdateTag(helper.getLevel().registryAccess());
			for (String key : List.of("buffer", "queue", "sent", "received", "relayed", "logic")) {
				check(helper, !update.contains(key), key + " is sent to the client");
			}
			LogisticsPipeBlockEntity loaded = (LogisticsPipeBlockEntity) reloaded(helper, pipe);
			check(helper, loaded.lifetime().equals(counted), "loaded " + loaded.lifetime());
			check(helper, loaded.session().equals(new LogisticsPipeBlockEntity.Counters(0, 0, 0)), "the session loaded as " + loaded.session());
		}).thenSucceed();
	}

	/**
	 * Three queued stacks come back in order, each with its face, destination, mode and whether it
	 * has a source, and enter so. An entry with no readable stack is skipped; a face and a mode that
	 * cannot be read become up and unknown.
	 */
	@GameTest(maxTicks = 100)
	public void queuedStacksSurviveSaveAndLoad(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		PipeHost host = logistics(helper, pos).host();
		UUID gone = UUID.randomUUID();
		host.send(new ItemStack(Items.DIAMOND, 2), Direction.EAST, gone, TransportMode.ACTIVE);
		host.sendUnassigned(new ItemStack(Items.EMERALD, 3), Direction.DOWN, TransportMode.PASSIVE);
		host.send(new ItemStack(Items.BUCKET), Direction.NORTH, null, TransportMode.DEFAULT);
		LogisticsPipeBlockEntity pipe = pipe(helper, pos);
		CompoundTag saved = pipe.saveWithFullMetadata(helper.getLevel().registryAccess());
		check(helper, saved.getListOrEmpty("queue").size() == 3, "saved " + saved.get("queue"));
		CompoundTag again = loaded(helper, pipe, saved).saveWithFullMetadata(helper.getLevel().registryAccess());
		check(helper, saved.get("queue").equals(again.get("queue")), "saved " + saved.get("queue") + ", then " + again.get("queue"));

		saved.getListOrEmpty("queue").getCompoundOrEmpty(1).remove("stack");
		saved.getListOrEmpty("queue").getCompoundOrEmpty(2).putString("from", "sideways");
		saved.getListOrEmpty("queue").getCompoundOrEmpty(2).putString("mode", "TELEPORT");
		CompoundTag mended = loaded(helper, pipe, saved).saveWithFullMetadata(helper.getLevel().registryAccess());
		check(helper, mended.getListOrEmpty("queue").size() == 2, "a stack that cannot be read stayed: " + mended.get("queue"));
		CompoundTag last = mended.getListOrEmpty("queue").getCompoundOrEmpty(1);
		check(helper, last.getStringOr("from", "").equals("up") && last.getStringOr("mode", "").equals("UNKNOWN"), "mended to " + last);

		LogisticsPipeBlockEntity loaded = (LogisticsPipeBlockEntity) reloaded(helper, pipe);
		List<String> entered = new ArrayList<>();
		for (int i = 0; i < 30 && entered.size() < 3; i++) {
			long before = loaded.session().sent();
			loaded.serverTick();
			if (loaded.session().sent() > before) {
				TravelingItem<ItemStack> item = loaded.items().getLast();
				RoutedTag tag = (RoutedTag) item.tag();
				entered.add(text(item.stack()) + " " + item.entry() + " " + (loaded.routerId().equals(tag.source()) ? "sent " : "unassigned ")
						+ (gone.equals(tag.destination()) ? "away" : tag.destination()) + " " + tag.mode());
			}
		}
		check(helper, entered.equals(List.of("2 diamond EAST sent away ACTIVE", "3 emerald DOWN unassigned null PASSIVE", "1 bucket NORTH sent null DEFAULT")),
				"entered: " + entered);
		helper.succeed();
	}

	/** A loaded pipe neither sends its queue nor ticks its logic in its first 20 ticks; a placed one does both at once. */
	@GameTest
	public void loadedPipeWaitsTwentyTicksBeforeSending(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		Probe placed = logistics(helper, pos);
		for (int i = 0; i < 2; i++) {
			placed.host().send(new ItemStack(Items.DIAMOND), Direction.UP, null, TransportMode.UNKNOWN);
		}
		pipe(helper, pos).serverTick();
		check(helper, placed.ticks == 1 && pipe(helper, pos).session().sent() == 1, "the placed pipe waited");
		LogisticsPipeBlockEntity loaded = (LogisticsPipeBlockEntity) reloaded(helper, pipe(helper, pos));
		Probe logic = new Probe(loaded.host());
		loaded.setLogicForTest(logic);
		ticks(loaded, 20);
		check(helper, logic.ticks == 0 && loaded.session().sent() == 0, "in 20 ticks it ticked " + logic.ticks + " times and sent " + loaded.session().sent());
		ticks(loaded, 1);
		check(helper, logic.ticks == 1 && loaded.session().sent() == 1, "on tick 21 it ticked " + logic.ticks + " times and sent " + loaded.session().sent());
		helper.succeed();
	}

	/**
	 * The pipe where an item enters and the nearest one that wants it are both off: the first still
	 * chooses for the item and sends its queue, the second is passed over, and both logics still tick.
	 */
	@GameTest(maxTicks = 300)
	public void disabledPipeIsNotChosenAsSink(GameTestHelper helper) {
		Line line = new Line(helper);
		Probe near = line.nearSink();
		near.reply = wants(SinkPriority.PASSIVE_SUPPLIER);
		line.sink.reply = wants(SinkPriority.ITEM_SINK);
		int[] ticks = new int[2];
		helper.startSequence().thenWaitUntil(line::routed).thenExecute(() -> {
			List<Statements.Action> disable = List.of(Statements.REDSTONE, new Statements.Action(LogisticsPipeBlockEntity.DISABLE_ACTION_ID));
			pipe(helper, FIRST).gateActions(disable);
			pipe(helper, NEAR).gateActions(disable);
			check(helper, !line.source.host().enabled() && !near.host().enabled(), "the pipes are still on");
			ticks[0] = line.source.ticks;
			ticks[1] = near.ticks;
			check(helper, line.source.host().hasDestination(ItemKey.of(new ItemStack(Items.DIAMOND)), false, true), "a disabled pipe finds no destination");
			insert(helper, FIRST, Direction.WEST, new ItemStack(Items.DIAMOND, 5));
			line.source.host().sendUnassigned(new ItemStack(Items.DIAMOND, 2), Direction.WEST, TransportMode.PASSIVE);
		}).thenWaitUntil(() -> inChest(helper, LAST.east(), Items.DIAMOND, 7)).thenExecute(() -> {
			check(helper, near.arrived.isEmpty(), "arrived at the disabled pipe: " + near.arrived);
			check(helper, line.source.ticks > ticks[0] && near.ticks > ticks[1], "a disabled logic stopped ticking");
			pipe(helper, NEAR).gateActions(List.of(Statements.REDSTONE));
			check(helper, near.host().enabled(), "the pipe stayed off");
			insert(helper, FIRST, Direction.WEST, new ItemStack(Items.EMERALD, 3));
		}).thenWaitUntil(() -> inChest(helper, NEAR.above(), Items.EMERALD, 3)).thenSucceed();
	}

	/** Two pipes want the item alike: it goes to the nearer one. */
	@GameTest(maxTicks = 200)
	public void nearestSinkWinsATie(GameTestHelper helper) {
		Line line = new Line(helper);
		line.nearSink().reply = wants(SinkPriority.ITEM_SINK);
		line.sink.reply = wants(SinkPriority.ITEM_SINK);
		helper.startSequence().thenWaitUntil(line::routed)
				.thenExecute(() -> insert(helper, FIRST, Direction.WEST, new ItemStack(Items.DIAMOND, 5)))
				.thenWaitUntil(() -> inChest(helper, NEAR.above(), Items.DIAMOND, 5))
				.thenSucceed();
	}

	/** The farther pipe wants the item more: it passes the nearer one, which counts it as relayed. */
	@GameTest(maxTicks = 200)
	public void higherPriorityBeatsTheNearest(GameTestHelper helper) {
		Line line = new Line(helper);
		line.nearSink().reply = wants(SinkPriority.ITEM_SINK);
		line.sink.reply = wants(SinkPriority.PASSIVE_SUPPLIER);
		helper.startSequence().thenWaitUntil(line::routed)
				.thenExecute(() -> insert(helper, FIRST, Direction.WEST, new ItemStack(Items.DIAMOND, 5)))
				.thenWaitUntil(() -> inChest(helper, LAST.east(), Items.DIAMOND, 5))
				.thenExecute(() -> check(helper, pipe(helper, NEAR).session().equals(new LogisticsPipeBlockEntity.Counters(0, 0, 1)),
						"the nearer pipe counted " + pipe(helper, NEAR).session()))
				.thenSucceed();
	}

	/**
	 * An item that crosses the pipe at 30 normal speeds and may not wait drops thrown as one of five:
	 * 0.2 blocks per tick to the east, give or take the scatter, where its own speed would give 0.7.
	 */
	@GameTest
	public void droppedItemIsNotFasterThanFiveNormalSpeeds(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		logistics(helper, pos);
		helper.setBlock(pos.west(), Blocks.CHEST);
		TravelingItem<ItemStack> item = put(helper, pos, new ItemStack(Items.DIAMOND), null);
		item.setTag(new RoutedTag(null, null, TransportMode.ACTIVE, true));
		item.setSpeed(0.3F);
		ticks(pipe(helper, pos), 2);
		check(helper, groundCount(helper, Items.DIAMOND) == 1, "the diamond did not drop");
		double east = helper.getEntities(EntityTypes.ITEM).getFirst().getDeltaMovement().x;
		check(helper, east > 0.05 && east < 0.4, "thrown east at " + east);
		helper.succeed();
	}

	/**
	 * An item sent on request leaves a stone pipe at normal speed and has 30 times that from the
	 * moment it enters the logistics pipe; one already faster than its mode keeps its speed.
	 */
	@GameTest(maxTicks = 200)
	public void itemIsNeverSlowerThanItsMode(GameTestHelper helper) {
		BlockPos stone = new BlockPos(2, 2, 3);
		BlockPos pos = stone.east();
		helper.setBlock(stone.west(), Blocks.CHEST);
		helper.setBlock(stone, BuildCraftTransport.block(PipeKind.STONE_TRANSPORT_PIPE));
		Probe logic = logistics(helper, pos);
		helper.setBlock(pos.east(), Blocks.CHEST);
		helper.startSequence().thenWaitUntil(() -> joined(helper, pos)).thenExecute(() -> {
			TravelingItem<ItemStack> item = put(helper, stone, new ItemStack(Items.DIAMOND), pipe(helper, pos).routerId());
			check(helper, item.speed() < 0.02F, "in the stone pipe at " + item.speed());
		}).thenWaitUntil(() -> check(helper, !pipe(helper, pos).items().isEmpty(), "the item is not in the logistics pipe")).thenExecute(() -> {
			float speed = pipe(helper, pos).items().getFirst().speed();
			check(helper, Math.abs(speed - 0.3F) < 1.0E-6F, "in the logistics pipe at " + speed);
			logic.host().sendUnrouted(new ItemStack(Items.EMERALD), Direction.WEST, 0.45F);
			check(helper, pipe(helper, pos).items().getLast().speed() == 0.45F, "the faster item got " + pipe(helper, pos).items().getLast().speed());
		}).thenWaitUntil(() -> inChest(helper, pos.east(), Items.DIAMOND, 1)).thenSucceed();
	}

	/**
	 * An item reaches its destination, which no longer wants it: though that pipe would still be the
	 * first choice for a new item, this one goes on to another pipe.
	 */
	@GameTest(maxTicks = 200)
	public void unwantedItemAtItsDestinationIsRoutedAgain(GameTestHelper helper) {
		Line line = new Line(helper);
		line.source.stillWants = false;
		line.source.reply = wants(SinkPriority.PASSIVE_SUPPLIER);
		line.sink.reply = wants(SinkPriority.ITEM_SINK);
		helper.startSequence().thenWaitUntil(line::routed)
				.thenExecute(() -> put(helper, FIRST, new ItemStack(Items.DIAMOND, 5), pipe(helper, FIRST).routerId()))
				.thenWaitUntil(() -> inChest(helper, LAST.east(), Items.DIAMOND, 5))
				.thenExecute(() -> {
					check(helper, line.source.arrived.isEmpty() && line.source.lost.equals(List.of("5 diamond")),
							"at the first pipe arrived " + line.source.arrived + ", lost " + line.source.lost);
					check(helper, line.sink.arrived.equals(List.of("5 diamond")), "at the last arrived " + line.sink.arrived);
				})
				.thenSucceed();
	}

	/** Three stacks queued at once enter the pipe one per tick, in order. */
	@GameTest
	public void oneQueuedStackLeavesPerTick(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		PipeHost host = logistics(helper, pos).host();
		LogisticsPipeBlockEntity pipe = pipe(helper, pos);
		for (int count = 1; count <= 3; count++) {
			host.send(new ItemStack(Items.DIAMOND, count), Direction.UP, null, TransportMode.UNKNOWN);
		}
		check(helper, pipe.items().isEmpty(), "a stack entered before any tick");
		for (int count = 1; count <= 3; count++) {
			pipe.serverTick();
			check(helper, pipe.items().size() == count && pipe.items().getLast().stack().getCount() == count,
					"after tick " + count + " the pipe holds " + pipe.items().size() + " items");
		}
		pipe.serverTick();
		check(helper, pipe.items().size() == 3 && pipe.session().sent() == 3, "sent " + pipe.session().sent());
		helper.succeed();
	}

	/**
	 * A chest with no room is still a face the item is delivered to: it drops there, and does not go
	 * back to the plain pipe beside.
	 */
	@GameTest
	public void deliveryToAFullChestDropsTheItem(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos.west(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		Probe logic = logistics(helper, pos);
		helper.setBlock(pos.east(), Blocks.CHEST);
		for (int slot = 0; slot < chest(helper, pos.east()).getContainerSize(); slot++) {
			chest(helper, pos.east()).setItem(slot, new ItemStack(Items.STONE, 64));
		}
		LogisticsPipeBlockEntity pipe = pipe(helper, pos);
		pipe.serverTick();
		put(helper, pos, new ItemStack(Items.DIAMOND, 5), pipe.routerId());
		ticks(pipe, 110);
		check(helper, logic.arrived.equals(List.of("5 diamond")) && logic.lost.isEmpty(), "arrived " + logic.arrived + ", lost " + logic.lost);
		check(helper, groundCount(helper, Items.DIAMOND) == 5, groundCount(helper, Items.DIAMOND) + " diamonds on the ground");
		helper.succeed();
	}

	/**
	 * A pipe is loaded with an item that goes to a pipe cut off from it, while another one beside it
	 * wants the item. The item stays at the centre with its destination, and the client draws it
	 * there, still; 30 ticks later the way is mended and it arrives where it was going.
	 */
	@GameTest(maxTicks = 250)
	public void savedDestinationIsKeptWhileALoadedPipeSettles(GameTestHelper helper) {
		Cut cut = new Cut(helper);
		helper.startSequence().thenWaitUntil(cut::ready).thenExecute(cut::reload).thenExecuteFor(30, () -> {
			cut.kept();
			LogisticsPipeBlockEntity pipe = pipe(helper, FIRST);
			if (pipe.items().getFirst().progress() == 0.5) {
				ItemPipeBlockEntity client = loaded(helper, pipe, pipe.getUpdateTag(helper.getLevel().registryAccess()));
				client.clientTick();
				check(helper, client.items().size() == 1 && client.items().getFirst().toCentre() && client.items().getFirst().progress() == 0.5,
						"the client moves the item");
			}
		}).thenExecute(() -> {
			check(helper, pipe(helper, FIRST).items().getFirst().progress() == 0.5, "the item is not at the centre");
			helper.setBlock(NEAR, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		}).thenWaitUntil(() -> inChest(helper, LAST.east(), Items.DIAMOND, 5)).thenExecute(() -> {
			check(helper, cut.line.sink.lost.isEmpty() && cut.beside.arrived.isEmpty(), "lost " + cut.line.sink.lost + ", beside " + cut.beside.arrived);
			check(helper, pipe(helper, FIRST).session().relayed() == 1, "counted " + pipe(helper, FIRST).session());
		}).thenSucceed();
	}

	/** The way is never mended: for 100 ticks the item keeps its destination, then it goes to the pipe that wants it. */
	@GameTest(maxTicks = 250)
	public void goneDestinationIsReassignedAfterTheSettling(GameTestHelper helper) {
		Cut cut = new Cut(helper);
		helper.startSequence().thenWaitUntil(cut::ready).thenExecute(() -> {
			cut.reload();
			ticks(pipe(helper, FIRST), 100);
			cut.kept();
			ticks(pipe(helper, FIRST), 1);
			check(helper, cut.line.sink.lost.equals(List.of("5 diamond")), "lost: " + cut.line.sink.lost);
		}).thenWaitUntil(() -> inChest(helper, BESIDE.above(), Items.DIAMOND, 5)).thenSucceed();
	}

	/** An item kept at the centre is there once after another save and load, and drops once when the pipe breaks. */
	@GameTest(maxTicks = 100)
	public void keptItemIsNeitherLostNorDoubled(GameTestHelper helper) {
		Cut cut = new Cut(helper);
		helper.startSequence().thenWaitUntil(cut::ready).thenExecute(() -> {
			cut.reload();
			ticks(pipe(helper, FIRST), 10);
			reloaded(helper, pipe(helper, FIRST));
			cut.kept();
			ticks(pipe(helper, FIRST), 10);
			cut.kept();
			helper.destroyBlock(FIRST);
			check(helper, groundCount(helper, Items.DIAMOND) == 5, groundCount(helper, Items.DIAMOND) + " diamonds dropped");
		}).thenSucceed();
	}

	/** A logic that takes an item about to go into the chest gets it with its face; nothing is inserted nor dropped. */
	@GameTest(maxTicks = 60)
	public void logicTakesTheItemBeforeTheChest(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		Probe logic = logistics(helper, pos);
		helper.setBlock(pos.west(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.east(), Blocks.CHEST);
		LogisticsPipeBlockEntity pipe = pipe(helper, pos);
		pipe.serverTick();
		for (boolean takes : new boolean[] {true, false}) {
			logic.takes = takes;
			put(helper, pos, new ItemStack(Items.DIAMOND, 5), pipe.routerId());
			ticks(pipe, 110);
			check(helper, pipe.items().isEmpty() && groundCount(helper, Items.DIAMOND) == 0, "the item did not leave by the chest's face");
			inChest(helper, pos.east(), Items.DIAMOND, takes ? 0 : 5);
		}
		check(helper, logic.offered.equals(List.of("5 diamond east", "5 diamond east")), "offered " + logic.offered);
		helper.succeed();
	}

	/** What the caller does with a stack after sending it does not reach the pipe. */
	@GameTest
	public void sentStackIsACopy(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		PipeHost host = logistics(helper, pos).host();
		ItemStack stack = new ItemStack(Items.DIAMOND, 5);
		host.sendUnrouted(stack, Direction.UP, 0.01F);
		host.send(stack, Direction.UP, null, TransportMode.UNKNOWN);
		host.sendUnassigned(stack, Direction.UP, TransportMode.UNKNOWN);
		stack.setCount(0);
		ticks(pipe(helper, pos), 2);
		List<String> inside = pipe(helper, pos).items().stream().map(item -> text(item.stack())).toList();
		check(helper, inside.equals(List.of("5 diamond", "5 diamond", "5 diamond")), "the pipe holds " + inside);
		helper.succeed();
	}

	/** An item sent to a chassis goes out by the face it points to and its logic hears of it, but it counts nothing received. */
	@GameTest
	public void chassisCountsNothingReceived(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos.west(), Blocks.CHEST);
		helper.setBlock(pos.east(), Blocks.CHEST);
		helper.setBlock(pos, LogisticsBlocks.block(LogisticsPipeKind.CHASSIS_MK1).defaultBlockState()
				.setValue(GenericPipeBlock.TARGET, GenericPipeBlock.Target.EAST));
		LogisticsPipeBlockEntity pipe = pipe(helper, pos);
		Probe logic = new Probe(pipe.host());
		pipe.setLogicForTest(logic);
		pipe.serverTick();
		put(helper, pos, new ItemStack(Items.DIAMOND, 5), pipe.routerId());
		ticks(pipe, 110);
		inChest(helper, pos.east(), Items.DIAMOND, 5);
		check(helper, logic.arrived.equals(List.of("5 diamond")), "arrived " + logic.arrived);
		check(helper, pipe.session().received() == 0 && pipe.lifetime().received() == 0, "received " + pipe.session());
		helper.succeed();
	}

	/**
	 * A pipe that keeps an item sends nothing to the clients for it, tick after tick. Another item
	 * that enters, picks its exit and leaves is sent each time, and so is the kept one when it goes.
	 */
	@GameTest(maxTicks = 100)
	public void keptItemIsNotSentEveryTick(GameTestHelper helper) {
		Cut cut = new Cut(helper);
		helper.startSequence().thenWaitUntil(cut::ready).thenExecute(() -> {
			cut.reload();
			LogisticsPipeBlockEntity pipe = pipe(helper, FIRST);
			ticks(pipe, 10);
			int before = pipe.syncsForTest();
			ticks(pipe, 20);
			check(helper, pipe.syncsForTest() == before, (pipe.syncsForTest() - before) + " syncs in 20 ticks with nothing new");
			pipe.host().sendUnrouted(new ItemStack(Items.EMERALD), Direction.WEST, 0.01F);
			ticks(pipe, 1);
			check(helper, pipe.syncsForTest() == before + 1, "the item that entered gave " + (pipe.syncsForTest() - before) + " syncs");
			ticks(pipe, 9);
			check(helper, pipe.syncsForTest() == before + 1, "the item on its way to the centre was sent again");
			ticks(pipe, 60);
			cut.kept();
			check(helper, pipe.syncsForTest() == before + 3, "entering, picking an exit and leaving gave " + (pipe.syncsForTest() - before) + " syncs");
			ticks(pipe, 1);
			check(helper, !pipe.items().getFirst().toCentre(), "the item is still kept");
			check(helper, pipe.syncsForTest() == before + 4, "the release was not sent");
		}).thenSucceed();
	}

	/**
	 * With more than 32 items in the pipe it joins equal ones each time an item enters, the kept one
	 * included: that one stays whole and apart from the same item beside it, and none is lost nor doubled.
	 */
	@GameTest(maxTicks = 100)
	public void keptItemIsNotJoinedInACrowdedPipe(GameTestHelper helper) {
		Cut cut = new Cut(helper);
		helper.startSequence().thenWaitUntil(cut::ready).thenExecute(() -> {
			cut.reload();
			LogisticsPipeBlockEntity pipe = pipe(helper, FIRST);
			ticks(pipe, 10);
			TravelingItem<ItemStack> kept = pipe.items().getFirst();
			// Full stacks never join, so the pipe stays crowded; the four single diamonds do.
			for (int i = 0; i < 40; i++) {
				insert(helper, FIRST, Direction.WEST, new ItemStack(Items.DIAMOND, i < 4 ? 1 : 64));
			}
			for (int tick = 0; tick < 30; tick++) {
				ticks(pipe, 1);
				int diamonds = pipe.items().stream().mapToInt(item -> item.stack().getCount()).sum();
				check(helper, diamonds == 5 + 4 + 36 * 64, diamonds + " diamonds in the pipe");
				check(helper, pipe.items().size() == 38, pipe.items().size() + " items in the pipe");
				check(helper, pipe.items().stream().filter(item -> item == kept).count() == 1 && kept.stack().getCount() == 5,
						"the kept item became " + kept.stack());
				check(helper, kept.tag() instanceof RoutedTag tag && pipe(helper, LAST).routerId().equals(tag.destination()), "it lost its destination");
			}
			helper.destroyBlock(FIRST);
			check(helper, groundCount(helper, Items.DIAMOND) == 5 + 4 + 36 * 64, groundCount(helper, Items.DIAMOND) + " diamonds dropped");
		}).thenSucceed();
	}

	/** A basic pipe takes the items of its list, whatever their wear, and leaves the others in the network. */
	@GameTest(maxTicks = 200)
	public void basicPipeTakesWhatItsFilterLists(GameTestHelper helper) {
		Line line = new Line(helper);
		BasicLogic sink = basic(helper, LAST);
		list(sink, 4, Items.DIAMOND_PICKAXE);
		ItemStack worn = new ItemStack(Items.DIAMOND_PICKAXE);
		worn.setDamageValue(100);
		helper.startSequence().thenWaitUntil(line::routed).thenExecute(() -> {
			insert(helper, FIRST, Direction.WEST, new ItemStack(Items.EMERALD, 3));
			insert(helper, FIRST, Direction.WEST, worn);
		}).thenWaitUntil(() -> inChest(helper, LAST.east(), Items.DIAMOND_PICKAXE, 1)).thenExecute(() -> {
			inChest(helper, LAST.east(), Items.EMERALD, 0);
			check(helper, pipe(helper, FIRST).waiting().stream().map(LogisticsTransportGameTests::text).toList().equals(List.of("3 emerald")),
					"waiting at the first pipe: " + pipe(helper, FIRST).waiting());
		}).thenSucceed();
	}

	/** A basic pipe with an empty list takes nothing, and everything once it is a default route. */
	@GameTest(maxTicks = 200)
	public void defaultRouteTakesTheRest(GameTestHelper helper) {
		Line line = new Line(helper);
		BasicLogic sink = basic(helper, LAST);
		ItemKey emerald = ItemKey.of(new ItemStack(Items.EMERALD));
		helper.startSequence().thenWaitUntil(line::routed).thenExecute(() -> {
			check(helper, !line.source.host().hasDestination(emerald, true, true), "an empty list takes emeralds");
			sink.setDefaultRoute(true);
			check(helper, line.source.host().hasDestination(emerald, true, true) && !line.source.host().hasDestination(emerald, false, true),
					"the default route does not answer as one");
			insert(helper, FIRST, Direction.WEST, new ItemStack(Items.EMERALD, 3));
		}).thenWaitUntil(() -> inChest(helper, LAST.east(), Items.EMERALD, 3)).thenSucceed();
	}

	/** A listed item passes the nearer pipe, a default route, on its way to the one that lists it; any other item stops there. */
	@GameTest(maxTicks = 200)
	public void filteredSinkBeatsADefaultRoute(GameTestHelper helper) {
		Line line = new Line(helper);
		line.nearSink();
		basic(helper, NEAR).setDefaultRoute(true);
		list(basic(helper, LAST), 0, Items.DIAMOND);
		helper.startSequence().thenWaitUntil(line::routed).thenExecute(() -> {
			insert(helper, FIRST, Direction.WEST, new ItemStack(Items.DIAMOND, 5));
			insert(helper, FIRST, Direction.WEST, new ItemStack(Items.EMERALD, 3));
		}).thenWaitUntil(() -> {
			inChest(helper, LAST.east(), Items.DIAMOND, 5);
			inChest(helper, NEAR.above(), Items.EMERALD, 3);
		}).thenSucceed();
	}

	/** The list, slot by slot, and the default route come back with a saved pipe; a change of either marks it to be saved. */
	@GameTest
	public void basicPipeSettingsSurviveSaveAndLoad(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		BasicLogic placed = basic(helper, pos);
		list(placed, 0, Items.DIAMOND);
		list(placed, 8, Items.EMERALD);
		placed.setDefaultRoute(true);
		BasicLogic loaded = ((LogisticsPipeBlockEntity) reloaded(helper, pipe(helper, pos))).logic(BasicLogic.class);
		check(helper, loaded != null && loaded != placed, "the loaded pipe has no logic of its own");
		check(helper, loaded.defaultRoute(), "the default route was lost");
		for (int slot = 0; slot < ItemSinkMenu.SLOTS; slot++) {
			check(helper, Objects.equals(loaded.items().get(slot), placed.items().get(slot)), "slot " + slot + " loaded as " + loaded.items().get(slot));
		}
		int[] changes = new int[1];
		BasicLogic counted = new BasicLogic(counting(pipe(helper, pos).host(), changes));
		list(counted, 1, Items.DIAMOND);
		counted.setDefaultRoute(true);
		counted.setDefaultRoute(true);
		check(helper, changes[0] == 2, "two changes were told " + changes[0] + " times");
		helper.succeed();
	}

	/**
	 * The wrench opens the list of a basic pipe, and the first menu button flips its default route
	 * there and back; another button, or the same one over the list of a terminus, does nothing.
	 */
	@GameTest
	public void menuButtonFlipsTheDefaultRoute(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		BasicLogic logic = basic(helper, pos);
		pipe(helper, pos).serverTick();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
		helper.useBlock(pos, player);
		check(helper, player.containerMenu instanceof ItemSinkMenu, "the wrench opened " + player.containerMenu);
		ItemSinkMenu menu = (ItemSinkMenu) player.containerMenu;
		check(helper, menu.variant() == ItemSinkMenu.Variant.WANTED && menu.module() == ItemSinkMenu.NO_MODULE, "opened as " + menu.variant() + " of " + menu.module());
		check(helper, !menu.clickMenuButton(player, 1) && !logic.defaultRoute(), "another button changed it");
		check(helper, menu.clickMenuButton(player, 0) && logic.defaultRoute() && menu.defaultRoute(), "the button did not turn it on");
		check(helper, menu.clickMenuButton(player, 0) && !logic.defaultRoute() && !menu.defaultRoute(), "the button did not turn it off");

		menu.setCarried(new ItemStack(Items.DIAMOND, 5));
		menu.clicked(3, 0, ContainerInput.PICKUP, player);
		check(helper, logic.items().get(3) != null && logic.items().get(3).count() == 1 && menu.getCarried().getCount() == 5,
				"a click with diamonds left " + logic.items().get(3));
		menu.setCarried(ItemStack.EMPTY);

		ItemSinkMenu.open(player, new ItemSinkMenu.Opening(helper.absolutePos(pos), 2, ItemSinkMenu.Variant.TERMINATED), logic);
		ItemSinkMenu terminus = (ItemSinkMenu) player.containerMenu;
		check(helper, terminus.module() == 2 && !terminus.clickMenuButton(player, 0) && !logic.defaultRoute(), "the list of a terminus has a default route");
		player.closeContainer();
		helper.succeed();
	}

	/**
	 * Sneaking with an empty hand on the first of three pipes in a line sends the player every hop of
	 * the network, the one beyond the middle pipe included. Asked only for the way to a pipe, the
	 * display has the hops up to it, marked as a satellite's.
	 */
	@GameTest(maxTicks = 60)
	public void sneakClickSendsTheRoutesToThePlayer(GameTestHelper helper) {
		Line line = new Line(helper);
		line.nearSink();
		helper.startSequence().thenWaitUntil(line::routed).thenExecute(() -> {
			ServerPlayer player = sneaking(helper);
			List<CustomPacketPayload> sent = LogisticsDisplay.recordForTest(player);
			check(helper, gameClick(helper, player, FIRST) == InteractionResult.SUCCESS, "the click was not used");
			check(helper, sent.equals(List.of(routes(helper, FIRST, hop(helper, 0, false), hop(helper, 2, false)))), "the click sent " + sent);

			LogisticsPipeBlockEntity pipe = pipe(helper, FIRST);
			UUID near = pipe(helper, NEAR).routerId();
			UUID last = pipe(helper, LAST).routerId();
			sent.clear();
			LogisticsDisplay.show(player, pipe, last::equals);
			LogisticsDisplay.show(player, pipe, last::equals);
			check(helper, sent.equals(List.of(routes(helper, FIRST), routes(helper, FIRST, hop(helper, 0, true), hop(helper, 2, true)))),
					"the way to the last pipe was sent as " + sent);
			sent.clear();
			LogisticsDisplay.show(player, pipe, last::equals);
			LogisticsDisplay.show(player, pipe, near::equals);
			check(helper, sent.equals(List.of(routes(helper, FIRST), routes(helper, FIRST, hop(helper, 0, true)))), "the way to the middle pipe was sent as " + sent);
			LogisticsDisplay.show(player, pipe, near::equals);
		}).thenSucceed();
	}

	/** The second click on the same pipe sends an empty list, the third the routes again; a click on another pipe replaces them. */
	@GameTest(maxTicks = 60)
	public void secondSneakClickSendsAnEmptyList(GameTestHelper helper) {
		Line line = new Line(helper);
		helper.startSequence().thenWaitUntil(line::routed).thenExecute(() -> {
			ServerPlayer player = sneaking(helper);
			List<CustomPacketPayload> sent = LogisticsDisplay.recordForTest(player);
			LogisticsDisplay.Route there = new LogisticsDisplay.Route(path(helper, FIRST, Direction.EAST, 5), false);
			LogisticsDisplay.Route back = new LogisticsDisplay.Route(path(helper, LAST, Direction.WEST, 5), false);
			for (BlockPos pos : List.of(FIRST, FIRST, FIRST, LAST, LAST)) {
				gameClick(helper, player, pos);
			}
			check(helper, sent.equals(List.of(routes(helper, FIRST, there), routes(helper, FIRST), routes(helper, FIRST, there),
					routes(helper, LAST, back), routes(helper, LAST))), "the clicks sent " + sent);
		}).thenSucceed();
	}

	/**
	 * With nothing new nothing is sent again. Once a plain pipe of the way goes, the routes are sent
	 * without it; when the pipe itself goes, an empty list, once.
	 */
	@GameTest(maxTicks = 200)
	public void displayedRoutesFollowTheNetwork(GameTestHelper helper) {
		Line line = new Line(helper);
		line.nearSink();
		List<List<CustomPacketPayload>> recorded = new ArrayList<>();
		helper.startSequence().thenWaitUntil(line::routed).thenExecute(() -> {
			ServerPlayer player = sneaking(helper);
			recorded.add(LogisticsDisplay.recordForTest(player));
			gameClick(helper, player, FIRST);
		}).thenExecuteAfter(45, () -> {
			check(helper, recorded.getFirst().size() == 1, "sent with nothing new: " + recorded.getFirst());
			helper.setBlock(LAST.west(), Blocks.AIR);
		}).thenWaitUntil(() -> check(helper, recorded.getFirst().size() == 2, "nothing sent yet")).thenExecute(() -> {
			check(helper, recorded.getFirst().getLast().equals(routes(helper, FIRST, hop(helper, 0, false))), "then sent " + recorded.getFirst().getLast());
			helper.setBlock(FIRST, Blocks.AIR);
		}).thenExecuteAfter(5, () -> check(helper, recorded.getFirst().size() == 3 && recorded.getFirst().getLast().equals(routes(helper, FIRST)),
				"without the pipe sent " + recorded.getFirst())).thenSucceed();
	}

	/** A player who goes to another dimension is sent an empty list, once. */
	@GameTest(maxTicks = 60)
	public void displayEndsInAnotherDimension(GameTestHelper helper) {
		Line line = new Line(helper);
		List<List<CustomPacketPayload>> recorded = new ArrayList<>();
		helper.startSequence().thenWaitUntil(line::routed).thenExecute(() -> {
			ServerPlayer player = sneaking(helper);
			recorded.add(LogisticsDisplay.recordForTest(player));
			gameClick(helper, player, FIRST);
			player.teleportTo(helper.getLevel().getServer().getLevel(Level.NETHER), 0.5, 100, 0.5, Set.of(), 0, 0, false);
		}).thenExecuteAfter(5, () -> check(helper, recorded.getFirst().size() == 2 && recorded.getFirst().getLast().equals(routes(helper, FIRST)),
				"in the other dimension sent " + recorded.getFirst())).thenSucceed();
	}

	/**
	 * The network monitor sends the pipe's name, its counters since it was loaded and since it was
	 * placed, and the two stacks it sent that are still in flight, not the two it has yet to send. What
	 * the server sends of both displays reads back as it was written.
	 */
	@GameTest(maxTicks = 100)
	public void monitorClickSendsTheCounters(GameTestHelper helper) {
		Line line = new Line(helper);
		helper.startSequence().thenWaitUntil(line::routed).thenExecute(() -> {
			LogisticsPipeBlockEntity pipe = pipe(helper, FIRST);
			UUID last = pipe(helper, LAST).routerId();
			put(helper, FIRST, new ItemStack(Items.DIAMOND, 3), pipe.routerId());
			put(helper, FIRST, new ItemStack(Items.DIAMOND, 8), last);
			pipe.host().send(new ItemStack(Items.EMERALD, 2), Direction.UP, last, TransportMode.ACTIVE);
			pipe.host().send(new ItemStack(Items.EMERALD, 2), Direction.UP, last, TransportMode.ACTIVE);
			ticks(pipe, 60);
			LogisticsPipeBlockEntity loaded = (LogisticsPipeBlockEntity) reloaded(helper, pipe);
			put(helper, FIRST, new ItemStack(Items.DIAMOND, 4), loaded.routerId()).setSpeed(0.3F);
			ticks(loaded, 5);
			loaded.host().send(new ItemStack(Items.EMERALD), Direction.UP, last, TransportMode.ACTIVE);
			loaded.host().send(new ItemStack(Items.EMERALD), Direction.UP, last, TransportMode.ACTIVE);

			ServerPlayer player = helper.makeMockServerPlayerInLevel();
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(LogisticsItems.NETWORK_MONITOR));
			List<CustomPacketPayload> sent = LogisticsDisplay.recordForTest(player);
			helper.useBlock(FIRST, player);
			LogisticsDisplay.StatsPayload stats = new LogisticsDisplay.StatsPayload("block.good-old-times.basic_logistics_pipe",
					new LogisticsPipeBlockEntity.Counters(0, 4, 0), new LogisticsPipeBlockEntity.Counters(2, 7, 1), 2);
			check(helper, sent.equals(List.of(stats)), "the monitor sent " + sent);

			ByteBuf buffer = Unpooled.buffer();
			LogisticsDisplay.RoutesPayload routes = routes(helper, FIRST, hop(helper, 0, false), hop(helper, 2, true));
			LogisticsDisplay.StatsPayload.CODEC.encode(buffer, stats);
			LogisticsDisplay.RoutesPayload.CODEC.encode(buffer, routes);
			check(helper, LogisticsDisplay.StatsPayload.CODEC.decode(buffer).equals(stats) && LogisticsDisplay.RoutesPayload.CODEC.decode(buffer).equals(routes)
					&& !buffer.isReadable(), "a payload read back as another");
		}).thenSucceed();
	}

	/**
	 * A stack the first pipe sent counts as its outbound one, not as the last pipe's, while it is in
	 * the first pipe, in the plain pipe in the middle and in the last pipe, and no more once it is in
	 * the chest.
	 */
	@GameTest(maxTicks = 200)
	public void outboundCountsTheStacksInFlight(GameTestHelper helper) {
		Line line = new Line(helper);
		helper.startSequence().thenWaitUntil(line::routed).thenExecute(() -> {
			check(helper, outbound(helper, FIRST) == 0, "with nothing sent " + outbound(helper, FIRST));
			LogisticsPipeBlockEntity pipe = pipe(helper, FIRST);
			pipe.host().send(new ItemStack(Items.DIAMOND, 5), Direction.UP, pipe(helper, LAST).routerId(), TransportMode.PASSIVE);
			ticks(pipe, 1);
			check(helper, outbound(helper, FIRST) == 1 && outbound(helper, LAST) == 0,
					"in the first pipe " + outbound(helper, FIRST) + ", at the last " + outbound(helper, LAST));
		}).thenWaitUntil(() -> check(helper, !plain(helper, NEAR).items().isEmpty(), "nothing in the middle pipe"))
				.thenExecute(() -> check(helper, outbound(helper, FIRST) == 1, "in a plain pipe " + outbound(helper, FIRST)))
				.thenWaitUntil(() -> check(helper, !plain(helper, LAST).items().isEmpty(), "nothing in the last pipe"))
				.thenExecute(() -> check(helper, outbound(helper, FIRST) == 1, "in the last pipe " + outbound(helper, FIRST)))
				.thenWaitUntil(() -> inChest(helper, LAST.east(), Items.DIAMOND, 5))
				.thenExecute(() -> check(helper, outbound(helper, FIRST) == 0, "after the delivery " + outbound(helper, FIRST)))
				.thenSucceed();
	}

	/** The display of a player who leaves the game is forgotten, and nothing more is sent to them. */
	@GameTest(maxTicks = 60)
	public void displayEndsWhenThePlayerLeaves(GameTestHelper helper) {
		Line line = new Line(helper);
		List<ServerPlayer> players = new ArrayList<>();
		helper.startSequence().thenWaitUntil(line::routed).thenExecute(() -> {
			ServerPlayer player = sneaking(helper);
			players.add(player);
			LogisticsDisplay.recordForTest(player);
			gameClick(helper, player, FIRST);
		}).thenExecuteAfter(3, () -> {
			check(helper, LogisticsDisplay.keptForTest(players.getFirst().getUUID()), "the display ended by itself");
			helper.getLevel().getServer().getPlayerList().remove(players.getFirst());
		}).thenExecuteAfter(3, () -> {
			check(helper, !LogisticsDisplay.keptForTest(players.getFirst().getUUID()), "the display is still kept");
			check(helper, LogisticsDisplay.recordForTest(players.getFirst()).size() == 1, "sent " + LogisticsDisplay.recordForTest(players.getFirst()));
		}).thenSucceed();
	}

	/** A logic a test steers and reads. */
	private static final class Probe extends PipeLogic {
		private int wrenches;
		private int ticks;
		/** What it answers for any item; null = it wants none. */
		private SinkReply reply;
		private boolean stillWants = true;
		/** Whether it takes what is about to go into an inventory. */
		private boolean takes;
		private final List<String> offered = new ArrayList<>();
		private final List<String> arrived = new ArrayList<>();
		private final List<String> lost = new ArrayList<>();

		private List<ItemStack> drops = List.of();

		Probe(PipeHost host) {
			super(host);
		}

		PipeHost host() {
			return host;
		}

		@Override
		public void tick() {
			ticks++;
		}

		@Override
		public List<ItemStack> drops() {
			return drops;
		}

		@Override
		public SinkReply sinks(ItemKey item, int count) {
			return reply;
		}

		@Override
		public boolean stillWants(ItemStack stack) {
			return stillWants;
		}

		@Override
		public void arrived(ItemStack stack) {
			arrived.add(text(stack));
		}

		@Override
		public void lost(ItemStack stack) {
			lost.add(text(stack));
		}

		@Override
		public boolean takes(TravelingItem<ItemStack> item, Direction face) {
			offered.add(text(item.stack()) + " " + face.getName());
			return takes;
		}

		@Override
		public InteractionResult wrenched(Player player) {
			wrenches++;
			return InteractionResult.SUCCESS;
		}
	}

	/** Where the first pipe of a {@link Line} stands, with a chest to its west, and where the last one does, with a chest to its east. */
	private static final BlockPos FIRST = new BlockPos(1, 2, 3);
	private static final BlockPos LAST = FIRST.east(4);
	/** Where {@link Line#nearSink} stands. */
	private static final BlockPos NEAR = FIRST.east(2);

	/** Two logistics pipes with three cobblestone pipes between, and a chest at each end. */
	private static final class Line {
		private final GameTestHelper helper;
		private final Probe source;
		private final Probe sink;
		private BlockPos middle;

		Line(GameTestHelper helper) {
			this.helper = helper;
			helper.setBlock(FIRST.west(), Blocks.CHEST);
			helper.setBlock(LAST.east(), Blocks.CHEST);
			for (int i = 1; i < 4; i++) {
				helper.setBlock(FIRST.east(i), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
			}
			source = logistics(helper, FIRST);
			sink = logistics(helper, LAST);
		}

		/** Puts a third logistics pipe in the middle of the line, with a chest above it. */
		Probe nearSink() {
			helper.setBlock(NEAR.above(), Blocks.CHEST);
			middle = NEAR;
			return logistics(helper, NEAR);
		}

		void routed() {
			if (middle != null) {
				route(helper, FIRST, middle);
				route(helper, middle, LAST);
			}
			route(helper, FIRST, LAST);
			route(helper, LAST, FIRST);
		}
	}

	/** Where the pipe of {@link Cut#beside} stands, with a chest above. */
	private static final BlockPos BESIDE = FIRST.above();

	/** A {@link Line} with its middle pipe missing, and beside its first pipe another one that wants any item. */
	private static final class Cut {
		private final GameTestHelper helper;
		private final Line line;
		private final Probe beside;

		Cut(GameTestHelper helper) {
			this.helper = helper;
			line = new Line(helper);
			helper.setBlock(NEAR, Blocks.AIR);
			beside = logistics(helper, BESIDE);
			beside.reply = wants(SinkPriority.PASSIVE_SUPPLIER);
			helper.setBlock(BESIDE.above(), Blocks.CHEST);
		}

		void ready() {
			route(helper, FIRST, BESIDE);
			joined(helper, LAST);
		}

		/** Puts in the first pipe a fast item on its way to the last one, and loads that pipe from its saved data. */
		void reload() {
			put(helper, FIRST, new ItemStack(Items.DIAMOND, 5), pipe(helper, LAST).routerId()).setSpeed(0.3F);
			reloaded(helper, pipe(helper, FIRST));
		}

		/** The item is in the first pipe, once, still on its way to the last one, and nobody was told otherwise. */
		void kept() {
			LogisticsPipeBlockEntity pipe = pipe(helper, FIRST);
			check(helper, pipe.items().size() == 1 && text(pipe.items().getFirst().stack()).equals("5 diamond"), "the pipe holds " + pipe.items().size() + " items");
			check(helper, pipe.items().getFirst().tag() instanceof RoutedTag tag && pipe(helper, LAST).routerId().equals(tag.destination()),
					"the item lost its destination");
			check(helper, pipe.waiting().isEmpty() && line.sink.lost.isEmpty() && beside.arrived.isEmpty(),
					"waiting " + pipe.waiting() + ", lost " + line.sink.lost + ", beside " + beside.arrived);
		}
	}

	private static void ticks(LogisticsPipeBlockEntity pipe, int ticks) {
		for (int i = 0; i < ticks; i++) {
			pipe.serverTick();
		}
	}

	/** Places a pipe alone, with a chest to its west, and ticks it until the diamonds nobody wants wait in it. */
	private static Probe waitingDiamonds(GameTestHelper helper, BlockPos pos, int count) {
		Probe logic = logistics(helper, pos);
		helper.setBlock(pos.west(), Blocks.CHEST);
		insert(helper, pos, Direction.WEST, new ItemStack(Items.DIAMOND, count));
		LogisticsPipeBlockEntity pipe = pipe(helper, pos);
		for (int i = 0; i < 60 && pipe.waiting().isEmpty(); i++) {
			pipe.serverTick();
		}
		check(helper, pipe.waiting().size() == 1 && pipe.items().isEmpty(), "the diamonds do not wait: " + pipe.waiting());
		return logic;
	}

	/** Ticks the pipe until nothing waits in it; the number of ticks that took. */
	private static int waitsFor(LogisticsPipeBlockEntity pipe) {
		int ticks = 0;
		while (!pipe.waiting().isEmpty() && ticks < 100) {
			pipe.serverTick();
			ticks++;
		}
		return ticks;
	}

	private static void route(GameTestHelper helper, BlockPos from, BlockPos to) {
		joined(helper, from);
		joined(helper, to);
		check(helper, pipe(helper, from).net().reachable(pipe(helper, from).routerId(), pipe(helper, to).routerId()), "no route from " + from + " to " + to);
	}

	private static SinkReply wants(SinkPriority priority) {
		return new SinkReply(priority, false, 0);
	}

	private static String text(ItemStack stack) {
		return stack.getCount() + " " + BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
	}

	private static void inChest(GameTestHelper helper, BlockPos pos, Item item, int count) {
		int there = chest(helper, pos).countItem(item);
		check(helper, there == count, there + " of " + item + " in the chest at " + pos + ", not " + count);
	}

	/** Puts a stack in the pipe by its west face as an item on its way to {@code destination}; null = with no tag. */
	private static TravelingItem<ItemStack> put(GameTestHelper helper, BlockPos pos, ItemStack stack, UUID destination) {
		insert(helper, pos, Direction.WEST, stack);
		TravelingItem<ItemStack> item = plain(helper, pos).items().getLast();
		if (destination != null) {
			item.setTag(new RoutedTag(UUID.randomUUID(), destination, TransportMode.ACTIVE, false));
		}
		return item;
	}

	private static ItemPipeBlockEntity plain(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, ItemPipeBlockEntity.class);
	}

	/** A pipe like {@code pipe} with the data of {@code saved}, out of the level. */
	private static ItemPipeBlockEntity loaded(GameTestHelper helper, ItemPipeBlockEntity pipe, CompoundTag saved) {
		ItemPipeBlockEntity loaded = (ItemPipeBlockEntity) pipe.getType().create(pipe.getBlockPos(), pipe.getBlockState());
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		return loaded;
	}

	/** Saves the pipe and puts a loaded copy in its place, as when its chunk goes and comes back. */
	private static ItemPipeBlockEntity reloaded(GameTestHelper helper, ItemPipeBlockEntity pipe) {
		ItemPipeBlockEntity loaded = loaded(helper, pipe, pipe.saveWithFullMetadata(helper.getLevel().registryAccess()));
		helper.getLevel().removeBlockEntity(pipe.getBlockPos());
		helper.getLevel().setBlockEntity(loaded);
		return loaded;
	}

	/** Places a basic logistics pipe whose logic the test steers. */
	private static Probe logistics(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		LogisticsPipeBlockEntity pipe = pipe(helper, pos);
		Probe logic = new Probe(pipe.host());
		pipe.setLogicForTest(logic);
		return logic;
	}

	private static void joined(GameTestHelper helper, BlockPos pos) {
		check(helper, pipe(helper, pos).host().joined(), "the pipe at " + pos + " is in no network");
	}

	/** A right click as the game starts it, which is all of it for a player who sneaks with an item. */
	private static InteractionResult gameClick(GameTestHelper helper, Player player, BlockPos pos) {
		BlockPos at = helper.absolutePos(pos);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false);
		return UseBlockCallback.EVENT.invoker().interact(player, helper.getLevel(), InteractionHand.MAIN_HAND, hit);
	}

	/** Places a basic logistics pipe with the logic the game gives it. */
	private static BasicLogic basic(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Blocks.AIR);
		helper.setBlock(pos, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		BasicLogic logic = pipe(helper, pos).logic(BasicLogic.class);
		check(helper, logic != null, "the basic pipe has the logic " + pipe(helper, pos).logic());
		return logic;
	}

	private static void list(BasicLogic logic, int slot, Item item) {
		logic.items().set(slot, ItemKey.of(new ItemStack(item)), 1);
	}

	/** A host that only counts what is told to {@link PipeHost#changed()}. */
	private static PipeHost counting(PipeHost host, int[] changes) {
		return (PipeHost) Proxy.newProxyInstance(PipeHost.class.getClassLoader(), new Class<?>[] {PipeHost.class}, (proxy, method, args) -> {
			if (method.getName().equals("changed")) {
				changes[0]++;
			}
			return method.invoke(host, args);
		});
	}

	/** The outbound stacks the network monitor shows for a pipe. */
	private static int outbound(GameTestHelper helper, BlockPos pos) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(LogisticsItems.NETWORK_MONITOR));
		List<CustomPacketPayload> sent = LogisticsDisplay.recordForTest(player);
		helper.useBlock(pos, player);
		helper.getLevel().getServer().getPlayerList().remove(player);
		return ((LogisticsDisplay.StatsPayload) sent.getFirst()).outbound();
	}

	private static ServerPlayer sneaking(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setShiftKeyDown(true);
		return player;
	}

	private static LogisticsDisplay.RoutesPayload routes(GameTestHelper helper, BlockPos pipe, LogisticsDisplay.Route... routes) {
		return new LogisticsDisplay.RoutesPayload(helper.absolutePos(pipe), List.of(routes));
	}

	/** The hop between two pipes of a {@link Line} with its middle one, starting {@code east} of the first. */
	private static LogisticsDisplay.Route hop(GameTestHelper helper, int east, boolean satellite) {
		return new LogisticsDisplay.Route(path(helper, FIRST.east(east), Direction.EAST, 3), satellite);
	}

	private static List<BlockPos> path(GameTestHelper helper, BlockPos from, Direction side, int pipes) {
		return IntStream.range(0, pipes).mapToObj(i -> helper.absolutePos(from.relative(side, i))).toList();
	}
}
