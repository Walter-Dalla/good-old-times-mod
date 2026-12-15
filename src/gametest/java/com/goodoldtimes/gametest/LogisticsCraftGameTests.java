package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.chest;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.LogisticsNetworkGameTests.pipe;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.goodoldtimes.buildcraft.AutoWorkbenchBlockEntity;
import com.goodoldtimes.buildcraft.BuildCraftFactoryMachines;
import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.logisticspipes.CraftingLogic;
import com.goodoldtimes.logisticspipes.CraftingPipeMenu;
import com.goodoldtimes.logisticspipes.GhostMenu;
import com.goodoldtimes.logisticspipes.ItemKey;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsLevel;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.SatelliteLogic;
import com.goodoldtimes.logisticspipes.SatelliteMenu;
import com.goodoldtimes.logisticspipes.logic.GhostSlots.Ghost;
import com.goodoldtimes.logisticspipes.routing.RouterNet;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * In-world checks of Logistics Pipes: crafting pipes and satellites. The tests of a batch share one
 * network: a test that needs a number for longer than one tick loads one of its own, far above those
 * the buttons reach.
 */
public class LogisticsCraftGameTests {
	/** A line of pipes: the provider at one end, the pipe that asks at the other, {@link #CRAFTER} between. */
	private static final BlockPos PROVIDER = new BlockPos(1, 2, 3);
	private static final BlockPos STOCK = PROVIDER.west();
	private static final BlockPos CRAFTER = PROVIDER.east(3);
	private static final BlockPos MACHINE = CRAFTER.above();
	private static final BlockPos REQUEST = PROVIDER.east(5);
	private static final BlockPos TARGET = REQUEST.east();
	/** Beside the crafter, with its chest. */
	private static final BlockPos SATELLITE = CRAFTER.south();
	private static final BlockPos SATELLITE_CHEST = SATELLITE.south();

	/** Two satellites that go up from off get different numbers, each held by its own router. */
	@GameTest
	public void satelliteIdIsUniqueInTheNetwork(GameTestHelper helper) {
		twoSatellites(helper, (first, second) -> {
			first.nextId();
			second.nextId();
			check(helper, first.satelliteId() > 0 && second.satelliteId() > 0 && first.satelliteId() != second.satelliteId(),
					"the numbers are " + first.satelliteId() + " and " + second.satelliteId());
			heldBy(helper, first.satelliteId(), PROVIDER);
			heldBy(helper, second.satelliteId(), REQUEST);
		});
	}

	/** Through the menu: the second satellite goes over the first one's number both ways. */
	@GameTest
	public void plusSkipsAnIdInUse(GameTestHelper helper) {
		twoSatellites(helper, (first, second) -> {
			first.nextId();
			int taken = first.satelliteId();
			int above = LogisticsLevel.of(helper.getLevel()).nextFree(taken, 1);
			ServerPlayer player = wrench(helper, REQUEST);
			SatelliteMenu menu = (SatelliteMenu) player.containerMenu;
			check(helper, menu.satelliteId() == 0, "it opens with " + menu.satelliteId());
			check(helper, menu.clickMenuButton(player, SatelliteMenu.BUTTON_NEXT) && menu.satelliteId() == above,
					"above " + taken + " comes " + menu.satelliteId() + ", not " + above);
			check(helper, menu.clickMenuButton(player, SatelliteMenu.BUTTON_PREVIOUS) && second.satelliteId() == 0,
					"below " + above + " comes " + second.satelliteId());
			check(helper, !menu.clickMenuButton(player, 2), "there is a third button");
			SatelliteMenu client = SatelliteMenu.client(1, player.getInventory(), helper.absolutePos(REQUEST));
			client.setData(0, 70_000);
			check(helper, client.satelliteId() == 70_000, "the client shows " + client.satelliteId());
			player.closeContainer();
		});
	}

	/** Down from the lowest number is off, the number is free again, and further down stays off. */
	@GameTest
	public void minusFromOneTurnsItOff(GameTestHelper helper) {
		twoSatellites(helper, (first, second) -> {
			first.nextId();
			int lowest = first.satelliteId();
			first.previousId();
			check(helper, first.satelliteId() == 0, "down from " + lowest + " is " + first.satelliteId());
			check(helper, net(helper).satellite(lowest) == null, lowest + " is still held");
			first.previousId();
			check(helper, first.satelliteId() == 0, "down from off is " + first.satelliteId());
		});
	}

	@GameTest(maxTicks = 100)
	public void satelliteIdSurvivesSaveAndLoad(GameTestHelper helper) {
		helper.setBlock(PROVIDER, LogisticsBlocks.block(LogisticsPipeKind.SATELLITE));
		reloadWithId(helper, PROVIDER, 7001);
		helper.startSequence().thenWaitUntil(() -> heldBy(helper, 7001, PROVIDER)).thenExecute(() -> {
			reload(helper, PROVIDER, saved(helper, PROVIDER));
			check(helper, satellite(helper, PROVIDER).satelliteId() == 7001, "loaded " + satellite(helper, PROVIDER).satelliteId());
			check(helper, net(helper).satellite(7001) == null, "the pipe that went still holds its number");
		}).thenWaitUntil(() -> heldBy(helper, 7001, PROVIDER)).thenSucceed();
	}

	/** Loaded with a number another satellite has, it keeps it without holding it, and holds it once the other is gone. */
	@GameTest(maxTicks = 150)
	public void loadedSatelliteWaitsForItsIdWhileAnotherHasIt(GameTestHelper helper) {
		helper.setBlock(PROVIDER, LogisticsBlocks.block(LogisticsPipeKind.SATELLITE));
		helper.setBlock(REQUEST, LogisticsBlocks.block(LogisticsPipeKind.SATELLITE));
		reloadWithId(helper, PROVIDER, 7011);
		helper.startSequence().thenWaitUntil(() -> heldBy(helper, 7011, PROVIDER))
				.thenExecute(() -> reloadWithId(helper, REQUEST, 7011)).thenIdle(30)
				.thenExecute(() -> {
					heldBy(helper, 7011, PROVIDER);
					check(helper, satellite(helper, REQUEST).satelliteId() == 7011, "the second one has " + satellite(helper, REQUEST).satelliteId());
					helper.setBlock(PROVIDER, Blocks.AIR);
				})
				.thenWaitUntil(() -> heldBy(helper, 7011, REQUEST)).thenSucceed();
	}

	@GameTest
	public void brokenSatelliteFreesItsId(GameTestHelper helper) {
		twoSatellites(helper, (first, second) -> {
			first.nextId();
			int id = first.satelliteId();
			helper.getLevel().destroyBlock(helper.absolutePos(PROVIDER), true);
			check(helper, net(helper).satellite(id) == null, id + " is still held");
			second.nextId();
			check(helper, second.satelliteId() == id, "the next satellite gets " + second.satelliteId() + ", not " + id);
		});
	}

	/** A stack of three lost while there is none: one is asked for, once, when the provider has some again. */
	@GameTest(maxTicks = 400)
	public void satelliteAsksAgainForWhatWasLost(GameTestHelper helper) {
		line(helper, LogisticsPipeKind.SATELLITE);
		lostStackIsAskedForOnce(helper, TARGET, REQUEST);
	}

	/** The pattern of an iron pickaxe, four ingots and two sticks in five slots: each item once, from the first slot on. */
	@GameTest
	public void importCopiesTheTableGridCompacted(GameTestHelper helper) {
		Container grid = crafterWithTable(helper).grid();
		grid.setItem(0, new ItemStack(Items.IRON_INGOT, 2));
		grid.setItem(1, new ItemStack(Items.IRON_INGOT));
		grid.setItem(2, new ItemStack(Items.IRON_INGOT));
		grid.setItem(4, new ItemStack(Items.STICK));
		grid.setItem(7, new ItemStack(Items.STICK));
		CraftingLogic crafter = crafter(helper);
		crafter.slots().set(5, key(Items.DIRT), 9);
		helper.startSequence().thenWaitUntil(() -> joined(helper, CRAFTER)).thenExecute(() -> {
			press(helper, CraftingPipeMenu.BUTTON_IMPORT);
			shows(helper, crafter, Map.of(0, new Ghost<>(key(Items.IRON_INGOT), 4), 1, new Ghost<>(key(Items.STICK), 2),
					CraftingLogic.RESULT_SLOT, new Ghost<>(key(Items.IRON_PICKAXE), 1)));
			check(helper, grid.countItem(Items.IRON_INGOT) == 4 && grid.countItem(Items.STICK) == 2, "the table lost its pattern");

			grid.clearContent();
			press(helper, CraftingPipeMenu.BUTTON_IMPORT);
			shows(helper, crafter, Map.of());
		}).thenSucceed();
	}

	@GameTest
	public void importWithoutATableChangesNothing(GameTestHelper helper) {
		crafterWithChest(helper);
		CraftingLogic crafter = crafter(helper);
		crafter.slots().set(2, key(Items.DIRT), 9);
		chest(helper, MACHINE).setItem(0, new ItemStack(Items.OAK_LOG));
		helper.startSequence().thenWaitUntil(() -> joined(helper, CRAFTER)).thenExecute(() -> {
			press(helper, CraftingPipeMenu.BUTTON_IMPORT);
			shows(helper, crafter, Map.of(2, new Ghost<>(key(Items.DIRT), 9)));
		}).thenSucceed();
	}

	/** Two satellites in reach: up to the last one, which stays, and down to none. Without its satellite the number stays, unlinked. */
	@GameTest(maxTicks = 100)
	public void satelliteButtonsStepThroughReachableIds(GameTestHelper helper) {
		BlockPos other = CRAFTER.below();
		for (BlockPos pos : List.of(SATELLITE, other)) {
			helper.setBlock(pos, LogisticsBlocks.block(LogisticsPipeKind.SATELLITE));
		}
		reloadWithId(helper, SATELLITE, 7022);
		reloadWithId(helper, other, 7021);
		helper.setBlock(CRAFTER, LogisticsBlocks.block(LogisticsPipeKind.CRAFTING));
		helper.startSequence().thenWaitUntil(() -> {
			route(helper, CRAFTER, SATELLITE);
			route(helper, CRAFTER, other);
		}).thenExecute(() -> {
			ServerPlayer player = wrench(helper, CRAFTER);
			CraftingPipeMenu menu = (CraftingPipeMenu) player.containerMenu;
			check(helper, menu.satelliteId() == 0 && !menu.satelliteLinked(), "it opens with satellite " + menu.satelliteId());
			for (int id : new int[] {7021, 7022, 7022}) {
				menu.clickMenuButton(player, CraftingPipeMenu.BUTTON_NEXT_SATELLITE);
				check(helper, menu.satelliteId() == id && menu.satelliteLinked(), "up is " + menu.satelliteId() + ", not " + id);
			}
			for (int id : new int[] {7021, 0, 0}) {
				menu.clickMenuButton(player, CraftingPipeMenu.BUTTON_PREVIOUS_SATELLITE);
				check(helper, menu.satelliteId() == id && menu.satelliteLinked() == (id != 0), "down is " + menu.satelliteId() + ", not " + id);
			}
			menu.clickMenuButton(player, CraftingPipeMenu.BUTTON_NEXT_SATELLITE);
			helper.setBlock(other, Blocks.AIR);
			check(helper, menu.satelliteId() == 7021 && !menu.satelliteLinked(), "the satellite is gone, the menu has " + menu.satelliteId());
			check(helper, !menu.clickMenuButton(player, 4), "there is a fifth button");
			player.closeContainer();
		}).thenSucceed();
	}

	/** The client's menu shows the satellite and the link the server sends, after the ten counts. */
	@GameTest
	public void clientCraftingMenuShowsWhatTheServerSends(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		CraftingPipeMenu menu = CraftingPipeMenu.client(1, player.getInventory(), helper.absolutePos(CRAFTER));
		check(helper, menu.satelliteId() == 0 && !menu.satelliteLinked(), "it starts with satellite " + menu.satelliteId());
		menu.setData(10, 70_000);
		check(helper, menu.satelliteId() == 70_000 && !menu.satelliteLinked(), "70000 arrived as " + menu.satelliteId());
		menu.setData(11, 1);
		check(helper, menu.satelliteId() == 70_000 && menu.satelliteLinked(), "the link did not arrive");
		menu.getSlot(CraftingLogic.RESULT_SLOT).set(new ItemStack(Items.STICK));
		menu.setData(9, 127);
		check(helper, GhostMenu.ghostCount(menu.getSlot(CraftingLogic.RESULT_SLOT)) == 127, "the result shows "
				+ GhostMenu.ghostCount(menu.getSlot(CraftingLogic.RESULT_SLOT)));
		helper.succeed();
	}

	/** Two ordered and one extra, loaded again: two arrive and one leaves. Orders that cannot be read are left out. */
	@GameTest(maxTicks = 300)
	public void craftOrdersAndExtrasSurviveSaveAndLoad(GameTestHelper helper) {
		line(helper, LogisticsPipeKind.REQUEST);
		crafterWithChest(helper);
		crafter(helper).slots().set(CraftingLogic.RESULT_SLOT, key(Items.DIAMOND), 1);
		helper.startSequence().thenWaitUntil(() -> route(helper, CRAFTER, REQUEST)).thenExecute(() -> {
			crafter(helper).orderCraft(key(Items.DIAMOND), 2, pipe(helper, REQUEST).routerId());
			crafter(helper).addExtras(key(Items.DIAMOND), 1);
			CompoundTag saved = saved(helper, CRAFTER);
			CompoundTag logic = saved.getCompoundOrEmpty("logic").copy();
			ListTag orders = saved.getCompoundOrEmpty("logic").getListOrEmpty("orders");
			CompoundTag whole = orders.getCompoundOrEmpty(0);
			for (String key : List.of("item", "count", "destination")) {
				CompoundTag broken = whole.copy();
				broken.remove(key);
				orders.add(broken);
			}
			reload(helper, CRAFTER, saved);
			CompoundTag loaded = saved(helper, CRAFTER).getCompoundOrEmpty("logic");
			check(helper, loaded.equals(logic), "saved " + logic + ", loaded " + loaded);
			chest(helper, MACHINE).setItem(0, new ItemStack(Items.DIAMOND, 5));
		}).thenWaitUntil(() -> holds(helper, TARGET, Items.DIAMOND, 2)).thenIdle(20).thenExecute(() -> {
			holds(helper, MACHINE, Items.DIAMOND, 2);
			check(helper, crafter(helper).extras(key(Items.DIAMOND)) == 0, "extras left: " + crafter(helper).extras(key(Items.DIAMOND)));
		}).thenSucceed();
	}

	/** A stack of three iron ingots sent to the pipe at {@code to} is lost: its chest gets one. */
	private static void lostStackIsAskedForOnce(GameTestHelper helper, BlockPos chest, BlockPos to) {
		helper.startSequence().thenWaitUntil(() -> {
			route(helper, to, PROVIDER);
			route(helper, PROVIDER, to);
		}).thenExecute(() -> pipe(helper, to).logic().lost(new ItemStack(Items.IRON_INGOT, 3))).thenIdle(45).thenExecute(() -> {
			holds(helper, chest, Items.IRON_INGOT, 0);
			chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 5));
		}).thenWaitUntil(() -> holds(helper, STOCK, Items.IRON_INGOT, 4))
				.thenWaitUntil(() -> holds(helper, chest, Items.IRON_INGOT, 1)).thenIdle(90)
				.thenExecute(() -> holds(helper, STOCK, Items.IRON_INGOT, 4)).thenSucceed();
	}

	private interface TwoSatellites {
		void run(SatelliteLogic first, SatelliteLogic second);
	}

	/**
	 * Runs a test on two satellites, off and in the network, at {@link #PROVIDER} and
	 * {@link #REQUEST}, whole in one tick: no other test takes or frees a number meanwhile.
	 */
	private static void twoSatellites(GameTestHelper helper, TwoSatellites test) {
		helper.setBlock(PROVIDER, LogisticsBlocks.block(LogisticsPipeKind.SATELLITE));
		helper.setBlock(REQUEST, LogisticsBlocks.block(LogisticsPipeKind.SATELLITE));
		helper.startSequence().thenWaitUntil(() -> {
			joined(helper, PROVIDER);
			joined(helper, REQUEST);
		}).thenExecute(() -> test.run(satellite(helper, PROVIDER), satellite(helper, REQUEST))).thenSucceed();
	}

	/** A crafting pipe at {@link #CRAFTER} with an automatic crafting table above it. */
	private static AutoWorkbenchBlockEntity crafterWithTable(GameTestHelper helper) {
		helper.setBlock(MACHINE, BuildCraftFactoryMachines.AUTO_WORKBENCH);
		helper.setBlock(CRAFTER, LogisticsBlocks.block(LogisticsPipeKind.CRAFTING));
		return helper.getBlockEntity(MACHINE, AutoWorkbenchBlockEntity.class);
	}

	/** A crafting pipe at {@link #CRAFTER} with a chest above it, in the place of a machine. */
	private static void crafterWithChest(GameTestHelper helper) {
		helper.setBlock(MACHINE, Blocks.CHEST);
		helper.setBlock(CRAFTER, LogisticsBlocks.block(LogisticsPipeKind.CRAFTING));
	}

	private static CraftingLogic crafter(GameTestHelper helper) {
		return pipe(helper, CRAFTER).logic(CraftingLogic.class);
	}

	private static ItemKey key(Item item) {
		return ItemKey.of(new ItemStack(item));
	}

	/** Opens the menu of the crafting pipe and presses one of its buttons. */
	private static void press(GameTestHelper helper, int button) {
		ServerPlayer player = wrench(helper, CRAFTER);
		check(helper, ((CraftingPipeMenu) player.containerMenu).clickMenuButton(player, button), "button " + button + " did nothing");
		player.closeContainer();
	}

	/** The template has these slots and no other. */
	private static void shows(GameTestHelper helper, CraftingLogic crafter, Map<Integer, Ghost<ItemKey>> expected) {
		for (int slot = 0; slot < crafter.slots().size(); slot++) {
			check(helper, Objects.equals(crafter.slots().get(slot), expected.get(slot)), "slot " + slot + " shows " + crafter.slots().get(slot));
		}
	}

	private static SatelliteLogic satellite(GameTestHelper helper, BlockPos pos) {
		return pipe(helper, pos).logic(SatelliteLogic.class);
	}

	private static RouterNet net(GameTestHelper helper) {
		return LogisticsLevel.of(helper.getLevel());
	}

	private static void heldBy(GameTestHelper helper, int id, BlockPos pos) {
		joined(helper, pos);
		UUID holder = net(helper).satellite(id);
		check(helper, pipe(helper, pos).routerId().equals(holder), "satellite " + id + " is " + holder + ", not the pipe at " + pos);
	}

	/** A player who used the wrench on a pipe. */
	private static ServerPlayer wrench(GameTestHelper helper, BlockPos pos) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
		helper.useBlock(pos, player);
		return player;
	}

	/** The provider with its chest, plain pipes, and a pipe of some kind with its chest at {@link #REQUEST}. */
	private static void line(GameTestHelper helper, LogisticsPipeKind end) {
		helper.setBlock(STOCK, Blocks.CHEST);
		helper.setBlock(TARGET, Blocks.CHEST);
		for (BlockPos pos = PROVIDER.east(); !pos.equals(REQUEST); pos = pos.east()) {
			helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		}
		helper.setBlock(PROVIDER, LogisticsBlocks.block(LogisticsPipeKind.PROVIDER));
		helper.setBlock(REQUEST, LogisticsBlocks.block(end));
	}

	private static void holds(GameTestHelper helper, BlockPos pos, Item item, int count) {
		int there = chest(helper, pos).countItem(item);
		check(helper, there == count, there + " of " + item + " in the chest at " + pos + ", not " + count);
	}

	private static void joined(GameTestHelper helper, BlockPos pos) {
		check(helper, pipe(helper, pos).host().joined(), "the pipe at " + pos + " is in no network");
	}

	private static void route(GameTestHelper helper, BlockPos from, BlockPos to) {
		joined(helper, from);
		joined(helper, to);
		check(helper, net(helper).reachable(pipe(helper, from).routerId(), pipe(helper, to).routerId()), "no route from " + from + " to " + to);
	}

	private static CompoundTag saved(GameTestHelper helper, BlockPos pos) {
		return pipe(helper, pos).saveWithFullMetadata(helper.getLevel().registryAccess());
	}

	/** Puts in the place of a pipe one loaded from {@code saved}, as when its chunk is loaded. */
	private static void reload(GameTestHelper helper, BlockPos pos, CompoundTag saved) {
		LogisticsPipeBlockEntity loaded = new LogisticsPipeBlockEntity(helper.absolutePos(pos), helper.getBlockState(pos));
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		helper.getLevel().removeBlockEntity(loaded.getBlockPos());
		helper.getLevel().setBlockEntity(loaded);
	}

	/** Loads a pipe again with another satellite number in its saved data. */
	private static void reloadWithId(GameTestHelper helper, BlockPos pos, int satelliteId) {
		CompoundTag saved = saved(helper, pos);
		saved.getCompoundOrEmpty("logic").putInt("satelliteId", satelliteId);
		reload(helper, pos, saved);
	}
}
