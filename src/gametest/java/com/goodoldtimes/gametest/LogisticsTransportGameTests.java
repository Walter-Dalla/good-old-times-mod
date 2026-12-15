package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.chest;
import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.insert;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.LogisticsNetworkGameTests.pipe;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.GateMenu;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.gate.GateKind;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.TravelingItem;
import com.goodoldtimes.logisticspipes.ItemKey;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsClicks;
import com.goodoldtimes.logisticspipes.LogisticsItems;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.PipeHost;
import com.goodoldtimes.logisticspipes.PipeLogic;
import com.goodoldtimes.logisticspipes.routing.RoutedTag;
import com.goodoldtimes.logisticspipes.routing.SinkPriority;
import com.goodoldtimes.logisticspipes.routing.SinkReply;
import com.goodoldtimes.logisticspipes.routing.TransportMode;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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

	/** A logic a test steers and reads. */
	private static final class Probe extends PipeLogic {
		private int wrenches;
		/** What it answers for any item; null = it wants none. */
		private SinkReply reply;
		private boolean stillWants = true;
		private final List<String> arrived = new ArrayList<>();
		private final List<String> lost = new ArrayList<>();

		Probe(PipeHost host) {
			super(host);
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
		public InteractionResult wrenched(Player player) {
			wrenches++;
			return InteractionResult.SUCCESS;
		}
	}

	/** Where the first pipe of a {@link Line} stands, with a chest to its west, and where the last one does, with a chest to its east. */
	private static final BlockPos FIRST = new BlockPos(1, 2, 3);
	private static final BlockPos LAST = FIRST.east(4);

	/** Two logistics pipes with three cobblestone pipes between, and a chest at each end. */
	private static final class Line {
		private final GameTestHelper helper;
		private final Probe source;
		private final Probe sink;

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

		void routed() {
			route(helper, FIRST, LAST);
			route(helper, LAST, FIRST);
		}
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
}
