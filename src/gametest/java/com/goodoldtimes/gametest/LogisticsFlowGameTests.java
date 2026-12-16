package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.chest;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.LogisticsNetworkGameTests.pipe;
import static com.goodoldtimes.gametest.LogisticsTestKit.holds;
import static com.goodoldtimes.gametest.LogisticsTestKit.key;
import static com.goodoldtimes.gametest.LogisticsTestKit.request;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.TravelingItem;
import com.goodoldtimes.logisticspipes.ChassisLogic;
import com.goodoldtimes.logisticspipes.CraftingLogic;
import com.goodoldtimes.logisticspipes.ItemSinkMenu;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsItems;
import com.goodoldtimes.logisticspipes.LogisticsLevel;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.RequestService;
import com.goodoldtimes.logisticspipes.SupplierLogic;
import com.goodoldtimes.logisticspipes.logic.ModuleKind;
import com.goodoldtimes.logisticspipes.routing.RouterNet;
import com.goodoldtimes.logisticspipes.routing.TransportMode;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * In-world checks of Logistics Pipes: whole flows through pipes of several kinds, with every pipe of
 * the test saved and loaded while they run. Nothing is lost, doubled or asked for twice.
 */
public class LogisticsFlowGameTests {
	/** A line of pipes from the one that has the items to the one that wants them, with another in the middle. */
	private static final BlockPos FIRST = new BlockPos(1, 2, 3);
	private static final BlockPos STOCK = FIRST.west();
	private static final BlockPos MIDDLE = FIRST.east(3);
	private static final BlockPos MIDDLE_CHEST = MIDDLE.above();
	private static final BlockPos LAST = FIRST.east(5);
	private static final BlockPos TARGET = LAST.east();
	private static final BlockPos SATELLITE = MIDDLE.south();
	private static final BlockPos SATELLITE_CHEST = SATELLITE.south();

	/** Ticks after the start at which every pipe is saved and loaded: orders, items in flight and results are all caught by one. */
	private static final List<Integer> LOADS = List.of(8, 55, 110, 160);
	/** Longer than a round of a supplier: time for whatever would come too much. */
	private static final int QUIET = 120;

	@GameTest(maxTicks = 600)
	public void requestedCraftWithASatelliteOutlivesLoads(GameTestHelper helper) {
		craft(helper, LogisticsPipeKind.REQUEST, 7201);
	}

	@GameTest(maxTicks = 600)
	public void supplierServedByACrafterOutlivesLoads(GameTestHelper helper) {
		craft(helper, LogisticsPipeKind.SUPPLIER, 7202);
	}

	/** Two emeralds for the pipe at the end, each made of two items sent to the crafter and two sent to its satellite. */
	private static void craft(GameTestHelper helper, LogisticsPipeKind end, int satelliteId) {
		int wanted = 2;
		int perCraft = 2;
		line(helper, LogisticsPipeKind.PROVIDER, LogisticsPipeKind.CRAFTING, end);
		helper.setBlock(SATELLITE, LogisticsBlocks.block(LogisticsPipeKind.SATELLITE));
		helper.setBlock(SATELLITE_CHEST, Blocks.CHEST);
		CraftingLogic crafter = pipe(helper, MIDDLE).logic(CraftingLogic.class);
		// The inputs from the seventh on go to the satellite.
		Map<Integer, Item> inputs = Map.of(0, Items.IRON_INGOT, 5, Items.DIRT, 6, Items.GOLD_INGOT, 8, Items.DIAMOND);
		inputs.forEach((slot, item) -> {
			crafter.slots().set(slot, key(item), perCraft);
			chest(helper, STOCK).setItem(slot, new ItemStack(item, 10));
		});
		crafter.slots().set(CraftingLogic.RESULT_SLOT, key(Items.EMERALD), 1);
		load(helper, Map.of(SATELLITE, satelliteId, MIDDLE, satelliteId));
		Map<Item, BlockPos> takenFrom = Map.of(Items.IRON_INGOT, MIDDLE_CHEST, Items.DIRT, MIDDLE_CHEST,
				Items.GOLD_INGOT, SATELLITE_CHEST, Items.DIAMOND, SATELLITE_CHEST);
		helper.onEachTick(() -> machine(helper, takenFrom, perCraft));
		helper.startSequence().thenWaitUntil(() -> routed(helper, FIRST, MIDDLE, LAST, SATELLITE))
				.thenExecute(() -> {
					if (end == LogisticsPipeKind.SUPPLIER) {
						pipe(helper, LAST).logic(SupplierLogic.class).items().set(0, key(Items.EMERALD), wanted);
					} else {
						check(helper, RequestService.request(helper.getLevel(), pipe(helper, LAST).routerId(), key(Items.EMERALD), wanted, null), "refused");
					}
					loadLater(helper);
				})
				.thenWaitUntil(() -> holds(helper, TARGET, Items.EMERALD, wanted)).thenIdle(QUIET)
				.thenExecute(() -> {
					holds(helper, TARGET, Items.EMERALD, wanted);
					for (Item input : inputs.values()) {
						holds(helper, STOCK, input, 10 - perCraft * wanted);
						holds(helper, takenFrom.get(input), input, 0);
					}
					nothingLeft(helper);
					if (end == LogisticsPipeKind.SUPPLIER) {
						int coming = pipe(helper, LAST).logic(SupplierLogic.class).onTheWay(key(Items.EMERALD));
						check(helper, coming == 0, coming + " still on the way");
					}
				}).thenSucceed();
	}

	/**
	 * A chassis with a provider module serves a request, and one with a passive supplier module gets
	 * what is sent with no destination, until it has enough.
	 */
	@GameTest(maxTicks = 600)
	public void chassisWithProviderAndPassiveSupplierOutliveLoads(GameTestHelper helper) {
		line(helper, LogisticsPipeKind.CHASSIS_MK1, LogisticsPipeKind.CHASSIS_MK1, LogisticsPipeKind.REQUEST);
		put(helper, FIRST, ModuleKind.PROVIDER);
		put(helper, MIDDLE, ModuleKind.PASSIVE_SUPPLIER);
		((ItemSinkMenu.Holder) pipe(helper, MIDDLE).logic(ChassisLogic.class).module(0)).items().set(0, key(Items.IRON_INGOT), 8);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.GOLD_INGOT, 20));
		helper.startSequence().thenWaitUntil(() -> {
			routed(helper, FIRST, MIDDLE, LAST);
			check(helper, pipe(helper, FIRST).host().target() == Direction.WEST && pipe(helper, MIDDLE).host().target() == Direction.UP,
					"a chassis does not point at its chest");
		})
				.thenExecute(() -> {
					check(helper, RequestService.request(helper.getLevel(), pipe(helper, LAST).routerId(), key(Items.GOLD_INGOT), 12, null), "refused");
					for (int i = 0; i < 8; i++) {
						pipe(helper, LAST).host().sendUnassigned(new ItemStack(Items.IRON_INGOT), Direction.EAST, TransportMode.PASSIVE);
					}
					loadLater(helper);
				})
				.thenWaitUntil(() -> holds(helper, TARGET, Items.GOLD_INGOT, 12))
				.thenWaitUntil(() -> holds(helper, MIDDLE_CHEST, Items.IRON_INGOT, 8)).thenIdle(QUIET)
				.thenExecute(() -> {
					holds(helper, TARGET, Items.GOLD_INGOT, 12);
					holds(helper, STOCK, Items.GOLD_INGOT, 8);
					holds(helper, MIDDLE_CHEST, Items.IRON_INGOT, 8);
					check(helper, !pipe(helper, LAST).host().hasDestination(key(Items.IRON_INGOT), true, true), "more iron is wanted");
					nothingLeft(helper);
				}).thenSucceed();
	}

	/**
	 * The far half of the line unloads with items in both halves, and then the near half, the provider
	 * in it. What the game does when a chunk goes is done to the pipes of the half: they are saved,
	 * told that they unload and removed. The network forgets them at once; loaded from what was saved,
	 * they bring every item to the chest, once. A gametest cannot let a chunk go, so the half is away
	 * for less than a tick.
	 */
	@GameTest(maxTicks = 600)
	public void itemsInTransitSurviveAnUnloadedPipe(GameTestHelper helper) {
		int wanted = 24;
		line(helper, LogisticsPipeKind.PROVIDER, LogisticsPipeKind.BASIC, LogisticsPipeKind.REQUEST);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.DIAMOND, 64));
		List<BlockPos> near = List.of(FIRST, FIRST.east(), FIRST.east(2));
		List<BlockPos> far = List.of(MIDDLE, MIDDLE.east(), LAST);
		helper.startSequence().thenWaitUntil(() -> routed(helper, FIRST, MIDDLE, LAST))
				.thenExecute(() -> check(helper, request(helper, LAST, Items.DIAMOND, wanted, null), "refused"))
				.thenWaitUntil(() -> {
					inTransit(helper, near);
					inTransit(helper, far);
					// With the far half away the first pipe has no route, and would let go an item it decides for.
					check(helper, helper.getBlockEntity(FIRST, ItemPipeBlockEntity.class).items().stream().noneMatch(TravelingItem::toCentre),
							"an item is about to be sent on by the first pipe");
				})
				.thenExecute(() -> unloadAndLoad(helper, far, FIRST))
				.thenWaitUntil(() -> routed(helper, FIRST, MIDDLE, LAST))
				.thenWaitUntil(() -> {
					inTransit(helper, near);
					inTransit(helper, far);
				})
				.thenExecute(() -> unloadAndLoad(helper, near, LAST))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.DIAMOND, wanted)).thenIdle(QUIET)
				.thenExecute(() -> {
					holds(helper, TARGET, Items.DIAMOND, wanted);
					holds(helper, STOCK, Items.DIAMOND, 64 - wanted);
					nothingLeft(helper);
					LogisticsPipeBlockEntity first = pipe(helper, FIRST);
					List<UUID> routers = first.net().byCost(first.routerId());
					check(helper, routers.size() == 3, "the first pipe reaches " + routers);
				}).thenSucceed();
	}

	private static void inTransit(GameTestHelper helper, List<BlockPos> pipes) {
		check(helper, pipes.stream().anyMatch(pos -> !helper.getBlockEntity(pos, ItemPipeBlockEntity.class).items().isEmpty()), "nothing travels in " + pipes);
	}

	/**
	 * Takes some pipes away as when their chunk unloads, and loads them from what was saved. While they
	 * are away no router of theirs is in the network; back, each has the id it had.
	 *
	 * @param staying a logistics pipe that is not one of them
	 */
	private static void unloadAndLoad(GameTestHelper helper, List<BlockPos> pipes, BlockPos staying) {
		ServerLevel level = helper.getLevel();
		LogisticsPipeBlockEntity other = pipe(helper, staying);
		RouterNet net = other.net();
		Map<BlockPos, CompoundTag> saved = new LinkedHashMap<>();
		Map<BlockPos, UUID> routers = new LinkedHashMap<>();
		List<ItemPipeBlockEntity> old = new ArrayList<>();
		for (BlockPos pos : pipes) {
			ItemPipeBlockEntity pipe = helper.getBlockEntity(pos, ItemPipeBlockEntity.class);
			saved.put(pipe.getBlockPos(), pipe.saveWithFullMetadata(level.registryAccess()));
			old.add(pipe);
			if (pipe instanceof LogisticsPipeBlockEntity routed) {
				routers.put(pipe.getBlockPos(), routed.routerId());
			}
		}
		for (ItemPipeBlockEntity pipe : old) {
			ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.invoker().onUnload(pipe, level);
			pipe.setRemoved();
		}
		for (UUID router : routers.values()) {
			check(helper, !net.reachable(router, router) && !net.reachable(other.routerId(), router), "a pipe that unloaded is still in the network");
			check(helper, LogisticsLevel.pipe(level, router) == null, "the network still finds a pipe that unloaded");
		}
		saved.forEach((at, tag) -> level.setBlockEntity(BlockEntity.loadStatic(at, level.getBlockState(at), tag, level.registryAccess())));
		routers.forEach((at, router) -> check(helper, level.getBlockEntity(at) instanceof LogisticsPipeBlockEntity pipe && !old.contains(pipe)
				&& router.equals(pipe.routerId()), "the pipe at " + at + " came back as another"));
	}

	/** Three logistics pipes of these kinds in a line, plain pipes between and a chest at each. */
	private static void line(GameTestHelper helper, LogisticsPipeKind first, LogisticsPipeKind middle, LogisticsPipeKind last) {
		for (BlockPos pos : List.of(STOCK, MIDDLE_CHEST, TARGET)) {
			helper.setBlock(pos, Blocks.CHEST);
		}
		for (BlockPos pos = FIRST; !pos.equals(LAST); pos = pos.east()) {
			helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		}
		helper.setBlock(FIRST, LogisticsBlocks.block(first));
		helper.setBlock(MIDDLE, LogisticsBlocks.block(middle));
		helper.setBlock(LAST, LogisticsBlocks.block(last));
	}

	private static void put(GameTestHelper helper, BlockPos chassis, ModuleKind kind) {
		pipe(helper, chassis).logic(ChassisLogic.class).moduleItems().setItem(0, new ItemStack(LogisticsItems.module(kind)));
	}

	/** Stands for the machine: takes {@code count} of each input from where it is and leaves an emerald beside the crafter. */
	private static void machine(GameTestHelper helper, Map<Item, BlockPos> inputs, int count) {
		if (inputs.entrySet().stream().anyMatch(input -> chest(helper, input.getValue()).countItem(input.getKey()) < count)) {
			return;
		}
		inputs.forEach((item, pos) -> {
			int left = count;
			for (int slot = 0; slot < chest(helper, pos).getContainerSize() && left > 0; slot++) {
				if (chest(helper, pos).getItem(slot).is(item)) {
					left -= chest(helper, pos).removeItem(slot, left).getCount();
				}
			}
		});
		int slot = chest(helper, MIDDLE_CHEST).getContainerSize() - 1;
		while (!chest(helper, MIDDLE_CHEST).getItem(slot).isEmpty()) {
			slot--;
		}
		chest(helper, MIDDLE_CHEST).setItem(slot, new ItemStack(Items.EMERALD));
	}

	private static void loadLater(GameTestHelper helper) {
		for (int ticks : LOADS) {
			helper.runAfterDelay(ticks, () -> load(helper, Map.of()));
		}
	}

	/**
	 * Every item pipe of the test is saved, taken away and loaded, all in one tick, as when their
	 * chunks go and come back.
	 *
	 * @param satelliteIds numbers to load some of them with, in place of their own
	 */
	private static void load(GameTestHelper helper, Map<BlockPos, Integer> satelliteIds) {
		ServerLevel level = helper.getLevel();
		Map<BlockPos, CompoundTag> saved = new LinkedHashMap<>();
		for (BlockPos pos : pipes(helper)) {
			CompoundTag tag = helper.getBlockEntity(pos, ItemPipeBlockEntity.class).saveWithFullMetadata(level.registryAccess());
			if (satelliteIds.containsKey(pos)) {
				tag.getCompoundOrEmpty("logic").putInt("satelliteId", satelliteIds.get(pos));
			}
			saved.put(helper.absolutePos(pos), tag);
		}
		saved.keySet().forEach(level::removeBlockEntity);
		saved.forEach((at, tag) -> level.setBlockEntity(BlockEntity.loadStatic(at, level.getBlockState(at), tag, level.registryAccess())));
	}

	private static List<BlockPos> pipes(GameTestHelper helper) {
		return BlockPos.betweenClosedStream(STOCK, TARGET.south(2).above()).map(BlockPos::immutable)
				.filter(pos -> helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ItemPipeBlockEntity).toList();
	}

	/** Nothing moves, waits, is queued, owed, kept as an extra, to be asked for again or on the ground. */
	private static void nothingLeft(GameTestHelper helper) {
		for (BlockPos pos : pipes(helper)) {
			CompoundTag saved = helper.getBlockEntity(pos, ItemPipeBlockEntity.class).saveWithFullMetadata(helper.getLevel().registryAccess());
			for (String list : List.of("items", "buffer", "queue")) {
				check(helper, saved.getListOrEmpty(list).isEmpty(), list + " of the pipe at " + pos + ": " + saved.getListOrEmpty(list));
			}
			CompoundTag logic = saved.getCompoundOrEmpty("logic");
			for (CompoundTag owing : List.of(logic, logic.getCompoundOrEmpty("slot0"))) {
				check(helper, owing.getListOrEmpty("orders").isEmpty() && owing.getListOrEmpty("lost").isEmpty() && owing.getIntOr("extras", 0) == 0,
						"the pipe at " + pos + " still has work: " + owing);
			}
		}
		check(helper, helper.getEntities(EntityTypes.ITEM).isEmpty(), "on the ground: " + helper.getEntities(EntityTypes.ITEM));
	}

	/** Each of these pipes reaches all the others. */
	private static void routed(GameTestHelper helper, BlockPos... pipes) {
		for (BlockPos pos : pipes) {
			check(helper, pipe(helper, pos).host().joined(), "the pipe at " + pos + " is in no network");
		}
		for (BlockPos from : pipes) {
			LogisticsPipeBlockEntity pipe = pipe(helper, from);
			for (BlockPos to : pipes) {
				check(helper, pipe.net().reachable(pipe.routerId(), pipe(helper, to).routerId()), "no route from " + from + " to " + to);
			}
		}
	}
}
