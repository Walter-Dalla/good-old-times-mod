package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.chest;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.LogisticsNetworkGameTests.pipe;
import static com.goodoldtimes.gametest.LogisticsTestKit.holds;
import static com.goodoldtimes.gametest.LogisticsTestKit.joined;
import static com.goodoldtimes.gametest.LogisticsTestKit.key;
import static com.goodoldtimes.gametest.LogisticsTestKit.request;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import com.goodoldtimes.buildcraft.AutoWorkbenchBlockEntity;
import com.goodoldtimes.buildcraft.BuildCraftFactoryMachines;
import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.TravelingItem;
import com.goodoldtimes.logisticspipes.CraftingLogic;
import com.goodoldtimes.logisticspipes.CraftingPipeMenu;
import com.goodoldtimes.logisticspipes.GhostContainer;
import com.goodoldtimes.logisticspipes.GhostMenu;
import com.goodoldtimes.logisticspipes.ItemKey;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsDisplay;
import com.goodoldtimes.logisticspipes.LogisticsLevel;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.PipeHost;
import com.goodoldtimes.logisticspipes.PipeLogic;
import com.goodoldtimes.logisticspipes.ProviderLogic;
import com.goodoldtimes.logisticspipes.RequestService;
import com.goodoldtimes.logisticspipes.SatelliteLogic;
import com.goodoldtimes.logisticspipes.SatelliteMenu;
import com.goodoldtimes.logisticspipes.logic.GhostSlots.Ghost;
import com.goodoldtimes.logisticspipes.request.CraftTemplate;
import com.goodoldtimes.logisticspipes.routing.RouterNet;
import com.goodoldtimes.logisticspipes.routing.TransportMode;

import com.mojang.authlib.GameProfile;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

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

	/** A stack of three lost while there is none: all three are asked for, once, as the provider has some again. */
	@GameTest(maxTicks = 400)
	public void satelliteAsksAgainForWhatWasLost(GameTestHelper helper) {
		line(helper, LogisticsPipeKind.SATELLITE);
		lostStackComesBackWhole(helper, TARGET, REQUEST);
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

	/** Four sticks: two planks top up the table, which keeps its pattern and gives one craft. */
	@GameTest(maxTicks = 400)
	public void requestOfACraftedItemSendsTheInputsToTheCrafter(GameTestHelper helper) {
		line(helper, LogisticsPipeKind.REQUEST);
		Container grid = crafterWithTable(helper).grid();
		grid.setItem(0, new ItemStack(Items.OAK_PLANKS));
		grid.setItem(3, new ItemStack(Items.OAK_PLANKS));
		chest(helper, STOCK).setItem(0, new ItemStack(Items.OAK_PLANKS, 10));
		recipe(helper, CRAFTER, Map.of(0, Items.OAK_PLANKS), 2, Items.STICK, 4);
		helper.startSequence().thenWaitUntil(() -> allRouted(helper, CRAFTER))
				.thenExecute(() -> check(helper, request(helper, REQUEST, Items.STICK, 4, null), "refused"))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.STICK, 4)).thenIdle(30).thenExecute(() -> {
					holds(helper, TARGET, Items.STICK, 4);
					holds(helper, STOCK, Items.OAK_PLANKS, 8);
					check(helper, grid.getItem(0).getCount() == 1 && grid.getItem(3).getCount() == 1, "the table holds " + grid.countItem(Items.OAK_PLANKS));
				}).thenSucceed();
	}

	/** Inputs 1 and 6 go to the crafter, 7 and 9 to the satellite. */
	@GameTest(maxTicks = 400)
	public void lastThreeInputsGoToTheSatellite(GameTestHelper helper) {
		crafterWithSatellite(helper, SATELLITE, 7031);
		helper.startSequence().thenWaitUntil(() -> {
			allRouted(helper, CRAFTER);
			allRouted(helper, SATELLITE);
			heldBy(helper, 7031, SATELLITE);
		}).thenExecute(() -> check(helper, request(helper, REQUEST, Items.EMERALD, 1, null), "refused"))
				.thenWaitUntil(() -> inputsAreSplit(helper)).thenSucceed();
	}

	/** Both loaded again, and asked as soon as there are routes: the satellite's inputs still go to it. */
	@GameTest(maxTicks = 400)
	public void loadedCrafterAndSatelliteStillShareTheInputs(GameTestHelper helper) {
		crafterWithSatellite(helper, SATELLITE, 7041);
		helper.startSequence().thenWaitUntil(() -> {
			allRouted(helper, CRAFTER);
			allRouted(helper, SATELLITE);
			heldBy(helper, 7041, SATELLITE);
		}).thenExecute(() -> {
			reload(helper, SATELLITE, saved(helper, SATELLITE));
			reload(helper, CRAFTER, saved(helper, CRAFTER));
		}).thenWaitUntil(() -> {
			allRouted(helper, CRAFTER);
			allRouted(helper, SATELLITE);
			route(helper, CRAFTER, SATELLITE);
		}).thenExecute(() -> {
			check(helper, request(helper, REQUEST, Items.EMERALD, 1, null), "refused");
			heldBy(helper, 7041, SATELLITE);
		}).thenWaitUntil(() -> inputsAreSplit(helper)).thenSucceed();
	}

	/**
	 * The crafter looked for its satellite while that was away, and will not look again for a second:
	 * the satellite that comes back has its number from the moment it is in the network, so an order
	 * placed as soon as there is a route still sends its inputs to it.
	 */
	@GameTest(maxTicks = 500)
	public void satelliteThatComesBackHasItsNumberAtOnce(GameTestHelper helper) {
		crafterWithSatellite(helper, SATELLITE, 7111);
		CompoundTag[] away = new CompoundTag[1];
		helper.startSequence().thenWaitUntil(() -> {
			allRouted(helper, CRAFTER);
			allRouted(helper, SATELLITE);
			heldBy(helper, 7111, SATELLITE);
		}).thenExecute(() -> {
			away[0] = saved(helper, SATELLITE);
			helper.setBlock(SATELLITE, Blocks.AIR);
		}).thenIdle(25).thenExecute(() -> {
			check(helper, crafter(helper).template().satellite() == null, "there is a satellite");
			helper.setBlock(SATELLITE, LogisticsBlocks.block(LogisticsPipeKind.SATELLITE));
			reload(helper, SATELLITE, away[0]);
		}).thenWaitUntil(() -> joined(helper, SATELLITE)).thenExecute(() -> heldBy(helper, 7111, SATELLITE)).thenWaitUntil(() -> {
			allRouted(helper, CRAFTER);
			allRouted(helper, SATELLITE);
			route(helper, CRAFTER, SATELLITE);
		}).thenExecute(() -> check(helper, request(helper, REQUEST, Items.EMERALD, 1, null), "refused"))
				.thenWaitUntil(() -> inputsAreSplit(helper)).thenSucceed();
	}

	/**
	 * Two satellites with one number, saved and loaded again, the one that only waited for it first:
	 * the one that held it holds it again, and the crafter sends to it.
	 */
	@GameTest(maxTicks = 500)
	public void satelliteNumberKeepsItsOwnerAcrossAReload(GameTestHelper helper) {
		BlockPos other = CRAFTER.below();
		crafterWithSatellite(helper, SATELLITE, 7091);
		helper.setBlock(other, LogisticsBlocks.block(LogisticsPipeKind.SATELLITE));
		helper.startSequence().thenWaitUntil(() -> {
			allRouted(helper, CRAFTER);
			allRouted(helper, SATELLITE);
			route(helper, CRAFTER, other);
			heldBy(helper, 7091, SATELLITE);
		}).thenExecute(() -> reloadWithId(helper, other, 7091)).thenIdle(30).thenExecute(() -> {
			heldBy(helper, 7091, SATELLITE);
			for (BlockPos pos : List.of(other, SATELLITE, CRAFTER)) {
				reload(helper, pos, saved(helper, pos));
			}
			check(helper, net(helper).satellite(7091) == null, "a pipe that went still holds the number");
		}).thenIdle(30).thenExecute(() -> {
			heldBy(helper, 7091, SATELLITE);
			check(helper, satellite(helper, other).satelliteId() == 7091, "the other one has " + satellite(helper, other).satelliteId());
		}).thenWaitUntil(() -> {
			allRouted(helper, CRAFTER);
			allRouted(helper, SATELLITE);
		}).thenExecute(() -> check(helper, request(helper, REQUEST, Items.EMERALD, 1, null), "refused"))
				.thenWaitUntil(() -> inputsAreSplit(helper)).thenSucceed();
	}

	/** Of two satellites saved as holders of one number, at different times, the later one holds it, though loaded last. */
	@GameTest(maxTicks = 100)
	public void laterHolderOfASatelliteNumberKeepsIt(GameTestHelper helper) {
		helper.setBlock(PROVIDER, LogisticsBlocks.block(LogisticsPipeKind.SATELLITE));
		helper.setBlock(REQUEST, LogisticsBlocks.block(LogisticsPipeKind.SATELLITE));
		reloadHeldSince(helper, PROVIDER, 7101, 1);
		reloadHeldSince(helper, REQUEST, 7101, 2);
		helper.startSequence().thenIdle(30).thenExecute(() -> {
			heldBy(helper, 7101, REQUEST);
			CompoundTag waits = saved(helper, PROVIDER).getCompoundOrEmpty("logic");
			check(helper, waits.getIntOr("satelliteId", 0) == 7101 && waits.getLongOr("heldSince", 0) == 1, "the first one saves " + waits);
			helper.setBlock(REQUEST, Blocks.AIR);
		}).thenWaitUntil(() -> heldBy(helper, 7101, PROVIDER)).thenExecute(() -> {
			long since = saved(helper, PROVIDER).getCompoundOrEmpty("logic").getLongOr("heldSince", 0);
			check(helper, since > 2, "it took the number over and saves " + since);
		}).thenSucceed();
	}

	/**
	 * Asked for its template in every tick, a crafter with no satellite sweeps the network once in
	 * twenty; the satellite that joins is found in 21 ticks at most.
	 */
	@GameTest(maxTicks = 200)
	public void missingSatelliteIsSweptOncePerSecond(GameTestHelper helper) {
		crafterWithChest(helper);
		reloadWithId(helper, CRAFTER, 7081);
		List<Long> sweeps = new ArrayList<>();
		PipeHost real = pipe(helper, CRAFTER).host();
		CraftingLogic crafter = new CraftingLogic(noting(real, "routerId", () -> sweeps.add(helper.getLevel().getGameTime())));
		crafter.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
				saved(helper, CRAFTER).getCompoundOrEmpty("logic")));
		check(helper, crafter.satelliteId() == 7081, "loaded satellite " + crafter.satelliteId());
		pipe(helper, CRAFTER).setLogicForTest(crafter);
		recipe(helper, CRAFTER, Map.of(6, Items.IRON_INGOT), 1, Items.EMERALD, 1);
		long[] joined = new long[1];
		helper.startSequence().thenWaitUntil(() -> joined(helper, CRAFTER)).thenExecuteFor(50, () -> {
			// With no satellite, a sweep is all that asks the crafter's host for its router.
			check(helper, crafter.template().satellite() == null && crafter.template().satellite() == null, "there is a satellite");
		}).thenExecute(() -> {
			check(helper, sweeps.size() >= 2, "swept at " + sweeps);
			for (int sweep = 1; sweep < sweeps.size(); sweep++) {
				check(helper, sweeps.get(sweep) - sweeps.get(sweep - 1) == 20, "swept at " + sweeps);
			}
			helper.setBlock(SATELLITE, LogisticsBlocks.block(LogisticsPipeKind.SATELLITE));
			reloadWithId(helper, SATELLITE, 7081);
		}).thenWaitUntil(() -> route(helper, CRAFTER, SATELLITE)).thenExecute(() -> joined[0] = helper.getLevel().getGameTime())
				.thenWaitUntil(() -> check(helper, pipe(helper, SATELLITE).routerId().equals(crafter.template().satellite()), "not found"))
				.thenExecute(() -> {
					long ticks = helper.getLevel().getGameTime() - joined[0];
					check(helper, ticks <= 21, "found after " + ticks + " ticks");
				}).thenSucceed();
	}

	/** The satellite stands apart from the network of the crafter. */
	@GameTest(maxTicks = 400)
	public void withoutAReachableSatelliteAllInputsGoToTheCrafter(GameTestHelper helper) {
		BlockPos apart = SATELLITE.south(2);
		crafterWithSatellite(helper, apart, 7051);
		helper.startSequence().thenWaitUntil(() -> {
			allRouted(helper, CRAFTER);
			heldBy(helper, 7051, apart);
		}).thenExecute(() -> check(helper, request(helper, REQUEST, Items.EMERALD, 1, null), "refused")).thenWaitUntil(() -> {
			for (Item item : List.of(Items.IRON_INGOT, Items.DIRT, Items.GOLD_INGOT, Items.DIAMOND)) {
				holds(helper, MACHINE, item, 1);
			}
		}).thenSucceed();
	}

	/** One of four sticks is ordered, three are extra: the next two come from those, and for two more a craft is missing its input. */
	@GameTest(maxTicks = 100)
	public void extraResultsServeTheNextRequest(GameTestHelper helper) {
		line(helper, LogisticsPipeKind.REQUEST);
		crafterWithChest(helper);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT));
		recipe(helper, CRAFTER, Map.of(0, Items.IRON_INGOT), 1, Items.STICK, 4);
		helper.startSequence().thenWaitUntil(() -> allRouted(helper, CRAFTER)).thenExecute(() -> {
			int[] counts = {1, 2, 2};
			int[] extras = {3, 1, 1};
			for (int i = 0; i < counts.length; i++) {
				check(helper, request(helper, REQUEST, Items.STICK, counts[i], null) == i < 2, "request " + i + " went the other way");
				check(helper, crafter(helper).extras(key(Items.STICK)) == extras[i], "after request " + i + " extras are " + crafter(helper).extras(key(Items.STICK)));
			}
			check(helper, crafter(helper).extras(key(Items.IRON_INGOT)) == 0, "another item has extras");
		}).thenSucceed();
	}

	/** The nearer crafter sends its diamond to who asked, the other one lets its own out with no destination. */
	@GameTest(maxTicks = 400)
	public void twoCraftersBothCraftForOneItem(GameTestHelper helper) {
		BlockPos far = PROVIDER.east();
		line(helper, LogisticsPipeKind.REQUEST);
		crafterWithChest(helper);
		helper.setBlock(far, LogisticsBlocks.block(LogisticsPipeKind.CRAFTING));
		helper.setBlock(far.above(), Blocks.CHEST);
		for (BlockPos pos : List.of(far, CRAFTER)) {
			recipe(helper, pos, Map.of(), 0, Items.DIAMOND, 1);
			chest(helper, pos.above()).setItem(0, new ItemStack(Items.DIAMOND, 3));
		}
		helper.startSequence().thenWaitUntil(() -> {
			allRouted(helper, CRAFTER);
			route(helper, REQUEST, far);
		}).thenExecute(() -> check(helper, request(helper, REQUEST, Items.DIAMOND, 1, null), "refused"))
				.thenWaitUntil(() -> {
					holds(helper, TARGET, Items.DIAMOND, 1);
					int dropped = BuildCraftItemPipeGameTests.groundCount(helper, Items.DIAMOND);
					check(helper, dropped == 1, dropped + " on the ground");
				}).thenExecute(() -> {
					holds(helper, MACHINE, Items.DIAMOND, 2);
					holds(helper, far.above(), Items.DIAMOND, 2);
				}).thenSucceed();
	}

	/** One ordered item every six ticks, and nothing else. */
	@GameTest(maxTicks = 300)
	public void craftingPipeTakesResultsFromAPlainChest(GameTestHelper helper) {
		line(helper, LogisticsPipeKind.REQUEST);
		crafterWithChest(helper);
		chest(helper, MACHINE).setItem(0, new ItemStack(Items.DIRT, 5));
		chest(helper, MACHINE).setItem(1, new ItemStack(Items.STICK, 5));
		recipe(helper, CRAFTER, Map.of(), 0, Items.STICK, 4);
		Steps left = new Steps(helper, () -> chest(helper, MACHINE).countItem(Items.STICK));
		helper.startSequence().thenWaitUntil(() -> route(helper, CRAFTER, REQUEST))
				.thenExecute(() -> crafter(helper).orderCraft(key(Items.STICK), 2, pipe(helper, REQUEST).routerId()))
				.thenExecuteFor(30, left::look)
				.thenExecute(() -> left.sixTicksApart(List.of(5, 4, 3)))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.STICK, 2))
				.thenExecute(() -> holds(helper, MACHINE, Items.DIRT, 5)).thenSucceed();
	}

	/** One extra of two: it leaves from the side of the chest, ten times as fast as usual and with no mark of the network. */
	@GameTest(maxTicks = 60)
	public void resultsWithoutAnOrderLeaveUnrouted(GameTestHelper helper) {
		crafterWithChest(helper);
		chest(helper, MACHINE).setItem(0, new ItemStack(Items.STICK, 2));
		recipe(helper, CRAFTER, Map.of(), 0, Items.STICK, 1);
		helper.startSequence().thenWaitUntil(() -> joined(helper, CRAFTER))
				.thenExecute(() -> crafter(helper).addExtras(key(Items.STICK), 1))
				.thenWaitUntil(() -> check(helper, !pipe(helper, CRAFTER).items().isEmpty(), "nothing left")).thenExecute(() -> {
					TravelingItem<ItemStack> item = pipe(helper, CRAFTER).items().iterator().next();
					check(helper, item.tag() == null && item.stack().getCount() == 1 && item.entry() == MjSide.UP, "it left as " + item.stack() + " by " + item.entry());
					check(helper, Math.abs(item.speed() - 0.1F) < 1.0E-4F, "its speed is " + item.speed());
					check(helper, crafter(helper).extras(key(Items.STICK)) == 0, "the extra is still counted");
				}).thenIdle(15).thenExecute(() -> holds(helper, MACHINE, Items.STICK, 1)).thenSucceed();
	}

	@GameTest
	public void templateAndSatelliteSurviveSaveAndLoad(GameTestHelper helper) {
		crafterWithChest(helper);
		crafter(helper).slots().set(0, key(Items.IRON_INGOT), 127);
		crafter(helper).slots().set(8, key(Items.DIRT), 1);
		crafter(helper).slots().set(CraftingLogic.RESULT_SLOT, key(Items.STICK), 4);
		reloadWithId(helper, CRAFTER, 7061);
		shows(helper, crafter(helper), Map.of(0, new Ghost<>(key(Items.IRON_INGOT), 127), 8, new Ghost<>(key(Items.DIRT), 1),
				CraftingLogic.RESULT_SLOT, new Ghost<>(key(Items.STICK), 4)));
		check(helper, crafter(helper).satelliteId() == 7061, "loaded satellite " + crafter(helper).satelliteId());
		check(helper, saved(helper, CRAFTER).getCompoundOrEmpty("logic").getIntOr("satelliteId", 0) == 7061, "the number is not saved");
		helper.succeed();
	}

	/** With no satellite set the button sends nothing; with one, its way, and then none. */
	@GameTest(maxTicks = 100)
	public void showButtonShowsTheRouteToTheSatelliteAndHidesItAgain(GameTestHelper helper) {
		crafterWithSatellite(helper, SATELLITE, 7071);
		helper.startSequence().thenWaitUntil(() -> {
			route(helper, CRAFTER, SATELLITE);
			heldBy(helper, 7071, SATELLITE);
		}).thenExecute(() -> {
			ServerPlayer player = wrench(helper, CRAFTER);
			List<CustomPacketPayload> sent = LogisticsDisplay.recordForTest(player);
			CraftingPipeMenu menu = (CraftingPipeMenu) player.containerMenu;
			menu.clickMenuButton(player, CraftingPipeMenu.BUTTON_SHOW);
			menu.clickMenuButton(player, CraftingPipeMenu.BUTTON_SHOW);
			BlockPos at = helper.absolutePos(CRAFTER);
			LogisticsDisplay.Route way = new LogisticsDisplay.Route(List.of(at, helper.absolutePos(SATELLITE)), true);
			check(helper, sent.equals(List.of(new LogisticsDisplay.RoutesPayload(at, List.of(way)), new LogisticsDisplay.RoutesPayload(at, List.of()))),
					"sent " + sent);
			sent.clear();
			menu.clickMenuButton(player, CraftingPipeMenu.BUTTON_PREVIOUS_SATELLITE);
			menu.clickMenuButton(player, CraftingPipeMenu.BUTTON_SHOW);
			check(helper, menu.satelliteId() == 0 && sent.isEmpty(), "with satellite " + menu.satelliteId() + " sent " + sent);
			player.closeContainer();
		}).thenSucceed();
	}

	/** A craft of four sticks is four stacks of one in the queue, all from the side of the table. */
	@GameTest(maxTicks = 300)
	public void craftedItemsLeaveOneByOne(GameTestHelper helper) {
		line(helper, LogisticsPipeKind.REQUEST);
		Container grid = crafterWithTable(helper).grid();
		grid.setItem(0, new ItemStack(Items.OAK_PLANKS, 2));
		grid.setItem(3, new ItemStack(Items.OAK_PLANKS, 2));
		helper.startSequence().thenWaitUntil(() -> route(helper, CRAFTER, REQUEST))
				.thenExecute(() -> crafter(helper).orderCraft(key(Items.STICK), 4, pipe(helper, REQUEST).routerId()))
				.thenWaitUntil(() -> {
					ListTag queue = saved(helper, CRAFTER).getListOrEmpty("queue");
					check(helper, queue.size() == 4, queue.size() + " in the queue");
					for (int i = 0; i < queue.size(); i++) {
						CompoundTag entry = queue.getCompoundOrEmpty(i);
						check(helper, entry.getCompoundOrEmpty("stack").getIntOr("count", 1) == 1 && entry.getStringOr("from", "").equals("up"), "queued " + entry);
					}
				}).thenWaitUntil(() -> holds(helper, TARGET, Items.STICK, 4)).thenSucceed();
	}

	/** Two orders and no machine: both are thrown away, the first one first, six ticks apart. */
	@GameTest(maxTicks = 60)
	public void withoutAnInventoryTheFirstOrderIsDropped(GameTestHelper helper) {
		helper.setBlock(CRAFTER, LogisticsBlocks.block(LogisticsPipeKind.CRAFTING));
		Steps counts = new Steps(helper, () -> {
			ListTag orders = saved(helper, CRAFTER).getCompoundOrEmpty("logic").getListOrEmpty("orders");
			int sum = 0;
			for (int i = 0; i < orders.size(); i++) {
				sum += orders.getCompoundOrEmpty(i).getIntOr("count", 0);
			}
			return sum;
		});
		helper.startSequence().thenWaitUntil(() -> joined(helper, CRAFTER)).thenExecute(() -> {
			crafter(helper).orderCraft(key(Items.STICK), 5, UUID.randomUUID());
			crafter(helper).orderCraft(key(Items.STICK), 2, UUID.randomUUID());
		}).thenExecuteFor(20, counts::look).thenExecute(() -> counts.sixTicksApart(List.of(7, 2, 0))).thenSucceed();
	}

	/** Ten lost and seven in stock: after one period the seven are on their way, and three stay in the list. */
	@GameTest(maxTicks = 400)
	public void lostStackComesBackWhenStockIsShort(GameTestHelper helper) {
		line(helper, LogisticsPipeKind.SATELLITE);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 7));
		helper.startSequence().thenWaitUntil(() -> {
			route(helper, REQUEST, PROVIDER);
			route(helper, PROVIDER, REQUEST);
		}).thenExecute(() -> satellite(helper, REQUEST).lost(new ItemStack(Items.IRON_INGOT, 10))).thenIdle(41).thenExecute(() -> {
			check(helper, missing(helper, REQUEST) == 3, missing(helper, REQUEST) + " are still missing");
			Map<ItemKey, Integer> offered = pipe(helper, PROVIDER).logic(ProviderLogic.class).available();
			check(helper, offered.isEmpty(), "still offered: " + offered);
		}).thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 7)).thenIdle(45)
				.thenExecute(() -> {
					holds(helper, TARGET, Items.IRON_INGOT, 7);
					check(helper, missing(helper, REQUEST) == 3, "with no more in stock " + missing(helper, REQUEST) + " are missing");
				}).thenSucceed();
	}

	/** A lost stack that the network has is one order, not one for each item. */
	@GameTest(maxTicks = 150)
	public void lostStackIsAskedForInOneRequest(GameTestHelper helper) {
		line(helper, LogisticsPipeKind.SATELLITE);
		Depot depot = new Depot(pipe(helper, PROVIDER).host());
		pipe(helper, PROVIDER).setLogicForTest(depot);
		helper.startSequence().thenWaitUntil(() -> route(helper, REQUEST, PROVIDER))
				.thenExecute(() -> satellite(helper, REQUEST).lost(new ItemStack(Items.IRON_INGOT, 64))).thenIdle(41)
				.thenExecute(() -> {
					check(helper, depot.orders.equals(List.of(64)), "ordered " + depot.orders);
					check(helper, missing(helper, REQUEST) == 0, missing(helper, REQUEST) + " are still missing");
				}).thenSucceed();
	}

	/** A provider with more iron than anybody asks for, which notes the count of each order and sends nothing. */
	private static final class Depot extends PipeLogic implements RequestService.Provides {
		private final List<Integer> orders = new ArrayList<>();

		Depot(PipeHost host) {
			super(host);
		}

		@Override
		public Map<ItemKey, Integer> available() {
			return Map.of(key(Items.IRON_INGOT), 1000);
		}

		@Override
		public void order(ItemKey item, int count, UUID destination) {
			orders.add(count);
		}
	}

	/** How many of the first item in its list a pipe has to ask for again. */
	private static int missing(GameTestHelper helper, BlockPos pos) {
		return saved(helper, pos).getCompoundOrEmpty("logic").getListOrEmpty("lost").getCompoundOrEmpty(0).getIntOr("count", 0);
	}

	/** A stack of three lost while there is none: all three are asked for, once, as the provider has some again. */
	@GameTest(maxTicks = 400)
	public void lostInputIsAskedAgainAfterFortyTicks(GameTestHelper helper) {
		line(helper, LogisticsPipeKind.REQUEST);
		crafterWithChest(helper);
		lostStackComesBackWhole(helper, MACHINE, CRAFTER);
	}

	/**
	 * The only ingot of an accepted craft falls on its way to the crafter, and nobody has another when
	 * the pipes are saved and loaded: with ingots in stock again the craft goes on to its end.
	 */
	@GameTest(maxTicks = 1200)
	public void craftWithALostInputGoesOnAfterALoad(GameTestHelper helper) {
		BlockPos cut = CRAFTER.west();
		line(helper, LogisticsPipeKind.REQUEST);
		helper.setBlock(PROVIDER.east(), LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		crafterWithChest(helper);
		recipe(helper, CRAFTER, Map.of(0, Items.IRON_INGOT), 1, Items.EMERALD, 1);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT));
		helper.startSequence().thenWaitUntil(() -> allRouted(helper, CRAFTER))
				.thenExecute(() -> check(helper, request(helper, REQUEST, Items.EMERALD, 1, null), "refused"))
				.thenWaitUntil(() -> holds(helper, STOCK, Items.IRON_INGOT, 0))
				.thenExecute(() -> helper.setBlock(cut, Blocks.AIR))
				.thenWaitUntil(() -> check(helper, BuildCraftItemPipeGameTests.groundCount(helper, Items.IRON_INGOT) == 1, "the ingot did not fall"))
				.thenExecute(() -> helper.setBlock(cut, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE)))
				.thenIdle(45)
				.thenExecute(() -> {
					for (BlockPos pos : List.of(PROVIDER, PROVIDER.east(), CRAFTER, REQUEST)) {
						reload(helper, pos, saved(helper, pos));
					}
					chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 10));
				})
				.thenWaitUntil(() -> holds(helper, MACHINE, Items.IRON_INGOT, 1))
				// Stands for the machine.
				.thenExecute(() -> chest(helper, MACHINE).setItem(0, new ItemStack(Items.EMERALD)))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.EMERALD, 1))
				.thenExecute(() -> holds(helper, STOCK, Items.IRON_INGOT, 9)).thenSucceed();
	}

	/** What a satellite and a crafter have to ask for again is saved with its count; an entry with no item or no count is left out. */
	@GameTest
	public void lostItemsSurviveSaveAndLoad(GameTestHelper helper) {
		helper.setBlock(SATELLITE, LogisticsBlocks.block(LogisticsPipeKind.SATELLITE));
		crafterWithChest(helper);
		for (BlockPos pos : List.of(SATELLITE, CRAFTER)) {
			pipe(helper, pos).logic().lost(new ItemStack(Items.IRON_INGOT, 3));
			pipe(helper, pos).logic().lost(new ItemStack(Items.DIRT, 2));
			pipe(helper, pos).logic().lost(new ItemStack(Items.IRON_INGOT, 40));
			CompoundTag saved = saved(helper, pos);
			ListTag before = saved.getCompoundOrEmpty("logic").getListOrEmpty("lost");
			check(helper, before.size() == 2 && before.getCompoundOrEmpty(0).getIntOr("count", 0) == 43
					&& before.getCompoundOrEmpty(1).getIntOr("count", 0) == 2, "saved " + before);
			ListTag expected = before.copy();
			CompoundTag none = before.getCompoundOrEmpty(0).copy();
			none.putInt("count", 0);
			before.add(none);
			CompoundTag unknown = new CompoundTag();
			unknown.putInt("count", 5);
			before.add(unknown);
			reload(helper, pos, saved);
			ListTag after = saved(helper, pos).getCompoundOrEmpty("logic").getListOrEmpty("lost");
			check(helper, after.equals(expected), "loaded " + after);
			saved.getCompoundOrEmpty("logic").remove("lost");
			reload(helper, pos, saved);
			after = saved(helper, pos).getCompoundOrEmpty("logic").getListOrEmpty("lost");
			check(helper, after.isEmpty(), "with no key it loaded " + after);
		}
		helper.succeed();
	}

	/**
	 * A stack of forty, as a crowded pipe makes of single items, is on its way to the crafter when the
	 * line breaks, and falls: once the line is mended the crafter gets forty others.
	 */
	@GameTest(maxTicks = 900)
	public void joinedStackLostOnTheWayToTheCrafterComesBackWhole(GameTestHelper helper) {
		BlockPos cut = CRAFTER.west();
		line(helper, LogisticsPipeKind.REQUEST);
		crafterWithChest(helper);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 64));
		UUID[] crafter = new UUID[1];
		helper.startSequence().thenWaitUntil(() -> allRouted(helper, CRAFTER)).thenExecute(() -> {
			crafter[0] = pipe(helper, CRAFTER).routerId();
			helper.setBlock(cut, Blocks.AIR);
		}).thenWaitUntil(() -> check(helper, !net(helper).reachable(pipe(helper, PROVIDER).routerId(), crafter[0]), "still a route"))
				.thenExecute(() -> pipe(helper, PROVIDER).host().send(new ItemStack(Items.IRON_INGOT, 40), Direction.WEST, crafter[0], TransportMode.ACTIVE))
				.thenWaitUntil(() -> check(helper, BuildCraftItemPipeGameTests.groundCount(helper, Items.IRON_INGOT) == 40, "the stack did not fall"))
				.thenExecute(() -> {
					holds(helper, STOCK, Items.IRON_INGOT, 64);
					helper.setBlock(cut, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
				})
				.thenWaitUntil(() -> holds(helper, MACHINE, Items.IRON_INGOT, 40)).thenIdle(90)
				.thenExecute(() -> {
					holds(helper, MACHINE, Items.IRON_INGOT, 40);
					holds(helper, STOCK, Items.IRON_INGOT, 24);
				}).thenSucceed();
	}

	@GameTest(maxTicks = 100)
	public void aRecipeNeedingItselfIsRefusedWithTheLoopMessage(GameTestHelper helper) {
		line(helper, LogisticsPipeKind.REQUEST);
		crafterWithChest(helper);
		recipe(helper, CRAFTER, Map.of(0, Items.STICK), 1, Items.STICK, 1);
		helper.startSequence().thenWaitUntil(() -> allRouted(helper, CRAFTER)).thenExecute(() -> {
			List<String> told = new ArrayList<>();
			ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "listener"),
					ClientInformation.createDefault()) {
				@Override
				public void sendSystemMessage(Component message) {
					told.add(((TranslatableContents) message.getContents()).getKey());
				}
			};
			check(helper, !request(helper, REQUEST, Items.STICK, 1, player), "it was ordered");
			check(helper, told.equals(List.of("message.good-old-times.logistics.request_loop")), "told " + told);
			ListTag orders = saved(helper, CRAFTER).getCompoundOrEmpty("logic").getListOrEmpty("orders");
			check(helper, orders.isEmpty(), "ordered " + orders);
		}).thenSucceed();
	}

	/** With nothing loaded around it the crafter keeps its order; with its chest there again it serves it. */
	@GameTest(maxTicks = 60)
	public void crafterKeepsItsOrdersWhileItsSurroundingsAreNotLoaded(GameTestHelper helper) {
		crafterWithChest(helper);
		ordersOutliveUnloadedSurroundings(helper, LogisticsCraftGameTests::crafterWithAnOrder);
	}

	@GameTest(maxTicks = 60)
	public void providerKeepsItsOrdersWhileItsSurroundingsAreNotLoaded(GameTestHelper helper) {
		crafterWithChest(helper);
		ordersOutliveUnloadedSurroundings(helper, LogisticsCraftGameTests::providerWithAnOrder);
	}

	/**
	 * In the highest and in the lowest block of the world, whose neighbour beyond it is never there,
	 * the crafter and the provider work: with no inventory beside them they give their order up.
	 */
	@GameTest(maxTicks = 60)
	public void pipesAtTheHeightLimitsWork(GameTestHelper helper) {
		BlockPos here = helper.absolutePos(CRAFTER);
		List<BlockPos> limits = List.of(here.atY(helper.getLevel().getMaxY()), here.atY(helper.getLevel().getMinY()));
		List<BlockPos> pipes = List.of(CRAFTER, REQUEST, PROVIDER, SATELLITE.south());
		for (int i = 0; i < pipes.size(); i++) {
			helper.setBlock(pipes.get(i), LogisticsBlocks.block(LogisticsPipeKind.BASIC));
			LogisticsPipeBlockEntity pipe = pipe(helper, pipes.get(i));
			BlockPos limit = limits.get(i % 2);
			PipeHost moved = at(pipe.host(), () -> limit);
			pipe.setLogicForTest(i < 2 ? crafterWithAnOrder(moved) : providerWithAnOrder(moved));
		}
		helper.startSequence().thenExecute(() -> pipes.forEach(pos -> check(helper, orders(helper, pos) == 1, "no order at " + pos)))
				.thenWaitUntil(() -> pipes.forEach(pos -> joined(helper, pos))).thenIdle(14)
				.thenExecute(() -> pipes.forEach(pos -> check(helper, orders(helper, pos) == 0, "the pipe at " + pos + " still waits")))
				.thenSucceed();
	}

	private static CraftingLogic crafterWithAnOrder(PipeHost host) {
		CraftingLogic crafter = new CraftingLogic(host);
		crafter.slots().set(CraftingLogic.RESULT_SLOT, key(Items.STICK), 1);
		crafter.orderCraft(key(Items.STICK), 1, UUID.randomUUID());
		return crafter;
	}

	private static ProviderLogic providerWithAnOrder(PipeHost host) {
		ProviderLogic provider = new ProviderLogic(host);
		provider.order(key(Items.STICK), 1, UUID.randomUUID());
		return provider;
	}

	/** The host of a pipe that says it stands elsewhere. */
	private static PipeHost at(PipeHost real, Supplier<BlockPos> pos) {
		return (PipeHost) Proxy.newProxyInstance(PipeHost.class.getClassLoader(), new Class<?>[] {PipeHost.class},
				(proxy, method, args) -> method.getName().equals("pos") ? pos.get() : method.invoke(real, args));
	}

	/** The host of a pipe that tells of each call of one of its methods. */
	private static PipeHost noting(PipeHost real, String name, Runnable called) {
		return (PipeHost) Proxy.newProxyInstance(PipeHost.class.getClassLoader(), new Class<?>[] {PipeHost.class}, (proxy, method, args) -> {
			if (method.getName().equals(name)) {
				called.run();
			}
			return method.invoke(real, args);
		});
	}

	/** How many orders a pipe has to send. */
	private static int orders(GameTestHelper helper, BlockPos pos) {
		return saved(helper, pos).getCompoundOrEmpty("logic").getListOrEmpty("orders").size();
	}

	/**
	 * Runs a logic with an order of one stick, in the pipe at {@link #CRAFTER} beside a chest with
	 * two, as if the pipe stood where no chunk is loaded, and then where it is.
	 */
	private static void ordersOutliveUnloadedSurroundings(GameTestHelper helper, Function<PipeHost, PipeLogic> logic) {
		chest(helper, MACHINE).setItem(0, new ItemStack(Items.STICK, 2));
		BlockPos here = helper.absolutePos(CRAFTER);
		BlockPos[] pos = {here.east(100_000)};
		check(helper, !helper.getLevel().isLoaded(pos[0]), pos[0] + " is loaded");
		pipe(helper, CRAFTER).setLogicForTest(logic.apply(at(pipe(helper, CRAFTER).host(), () -> pos[0])));
		helper.startSequence().thenWaitUntil(() -> joined(helper, CRAFTER)).thenIdle(14).thenExecute(() -> {
			holds(helper, MACHINE, Items.STICK, 2);
			check(helper, orders(helper, CRAFTER) == 1, "the order is gone");
			pos[0] = here;
		}).thenIdle(14).thenExecute(() -> {
			holds(helper, MACHINE, Items.STICK, 1);
			check(helper, orders(helper, CRAFTER) == 0, "the order is still there");
		}).thenSucceed();
	}

	/** Clicks on the server: the counts stay from 1 to 127, what does not fit is refused, and the cursor keeps its stack. */
	@GameTest
	public void templateClicksKeepTheCountInBounds(GameTestHelper helper) {
		crafterWithChest(helper);
		CraftingLogic crafter = crafter(helper);
		helper.startSequence().thenWaitUntil(() -> joined(helper, CRAFTER)).thenExecute(() -> {
			ServerPlayer player = wrench(helper, CRAFTER);
			CraftingPipeMenu menu = (CraftingPipeMenu) player.containerMenu;
			ItemStack planks = new ItemStack(Items.OAK_PLANKS, 64);
			for (int slot : new int[] {0, CraftTemplate.INPUTS - 1, CraftingLogic.RESULT_SLOT}) {
				menu.setCarried(planks);
				click(helper, menu, player, slot, false, false, 64);
				menu.setCarried(ItemStack.EMPTY);
				click(helper, menu, player, slot, true, true, 127);
				menu.setCarried(planks);
				click(helper, menu, player, slot, true, false, 127);
				click(helper, menu, player, slot, false, false, 126);
				click(helper, menu, player, slot, true, true, 126);
				click(helper, menu, player, slot, false, true, 116);
				check(helper, planks.getCount() == 64 && menu.getCarried() == planks, "the cursor holds " + menu.getCarried());
				crafter.slots().set(slot, key(Items.OAK_PLANKS), 1);
				click(helper, menu, player, slot, false, false, 0);
			}
			menu.setCarried(ItemStack.EMPTY);
			player.closeContainer();
		}).thenSucceed();
	}

	/** Clicks a slot of the template, which then has that count. */
	private static void click(GameTestHelper helper, CraftingPipeMenu menu, ServerPlayer player, int slot, boolean right, boolean shift, int count) {
		menu.clicked(slot, right ? 1 : 0, shift ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP, player);
		Ghost<ItemKey> ghost = crafter(helper).slots().get(slot);
		int now = ghost == null ? 0 : ghost.count();
		check(helper, now == count && GhostMenu.ghostCount(menu.getSlot(slot)) == count, "slot " + slot + " has " + now + ", not " + count);
	}

	@GameTest
	public void craftingMenuEndsWithItsPipe(GameTestHelper helper) {
		crafterWithTable(helper).grid().setItem(0, new ItemStack(Items.OAK_LOG));
		menuEndsWithItsPipe(helper, CRAFTER, 4);
	}

	@GameTest
	public void satelliteMenuEndsWithItsPipe(GameTestHelper helper) {
		helper.setBlock(SATELLITE, LogisticsBlocks.block(LogisticsPipeKind.SATELLITE));
		menuEndsWithItsPipe(helper, SATELLITE, 2);
	}

	/** The pipe is broken under its open menu, and so in no network: the buttons do nothing, and the game closes the menu. */
	private static void menuEndsWithItsPipe(GameTestHelper helper, BlockPos pos, int buttons) {
		helper.startSequence().thenWaitUntil(() -> joined(helper, pos)).thenExecute(() -> {
			ServerPlayer player = wrench(helper, pos);
			player.setPos(Vec3.atCenterOf(helper.absolutePos(pos).above()));
			AbstractContainerMenu menu = player.containerMenu;
			check(helper, menu != player.inventoryMenu && menu.stillValid(player), "the menu is not open");
			PipeLogic logic = pipe(helper, pos).logic();
			String before = saved(logic, helper);
			helper.setBlock(pos, Blocks.AIR);
			for (int button = 0; button < buttons; button++) {
				check(helper, !menu.clickMenuButton(player, button), "button " + button + " still works");
			}
			check(helper, saved(logic, helper).equals(before), "a button changed " + before + " to " + saved(logic, helper));
			check(helper, !menu.stillValid(player), "the menu is still valid");
			player.tick();
			check(helper, player.containerMenu == player.inventoryMenu, "the menu is still open");
		}).thenSucceed();
	}

	private static String saved(PipeLogic logic, GameTestHelper helper) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		logic.save(output);
		return output.buildResult().toString();
	}

	/** A stack of three iron ingots sent to the pipe at {@code to} is lost: its chest gets two, all there is, and then the third. */
	private static void lostStackComesBackWhole(GameTestHelper helper, BlockPos chest, BlockPos to) {
		helper.startSequence().thenWaitUntil(() -> {
			route(helper, to, PROVIDER);
			route(helper, PROVIDER, to);
		}).thenExecute(() -> pipe(helper, to).logic().lost(new ItemStack(Items.IRON_INGOT, 3))).thenIdle(45).thenExecute(() -> {
			holds(helper, chest, Items.IRON_INGOT, 0);
			chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 2));
		}).thenWaitUntil(() -> holds(helper, chest, Items.IRON_INGOT, 2))
				.thenExecute(() -> chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 5)))
				.thenWaitUntil(() -> holds(helper, chest, Items.IRON_INGOT, 3)).thenIdle(90)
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

	/** The values a count goes through, and when it changed. */
	private static final class Steps {
		private final GameTestHelper helper;
		private final IntSupplier count;
		private final List<Integer> values = new ArrayList<>();
		private final List<Long> times = new ArrayList<>();

		Steps(GameTestHelper helper, IntSupplier count) {
			this.helper = helper;
			this.count = count;
		}

		void look() {
			int now = count.getAsInt();
			if (values.isEmpty() || values.getLast() != now) {
				values.add(now);
				times.add(helper.getLevel().getGameTime());
			}
		}

		/** It went through these three and changed the second time six ticks after the first. */
		void sixTicksApart(List<Integer> expected) {
			check(helper, values.equals(expected), "it went through " + values);
			check(helper, times.get(2) - times.get(1) == 6, "it changed at " + times);
		}
	}

	/**
	 * A {@link #line} with a crafter over a chest, which makes an emerald of inputs 1, 6, 7 and 9,
	 * all in stock, and a satellite with its chest south of it, under the number given.
	 */
	private static void crafterWithSatellite(GameTestHelper helper, BlockPos satellite, int id) {
		line(helper, LogisticsPipeKind.REQUEST);
		crafterWithChest(helper);
		recipe(helper, CRAFTER, Map.of(0, Items.IRON_INGOT, 5, Items.DIRT, 6, Items.GOLD_INGOT, 8, Items.DIAMOND), 1, Items.EMERALD, 1);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 2));
		chest(helper, STOCK).setItem(1, new ItemStack(Items.DIRT, 2));
		chest(helper, STOCK).setItem(2, new ItemStack(Items.GOLD_INGOT, 2));
		chest(helper, STOCK).setItem(3, new ItemStack(Items.DIAMOND, 2));
		helper.setBlock(satellite, LogisticsBlocks.block(LogisticsPipeKind.SATELLITE));
		helper.setBlock(satellite.south(), Blocks.CHEST);
		reloadWithId(helper, satellite, id);
		reloadWithId(helper, CRAFTER, id);
	}

	/** The inputs of one emerald are in the chests of the crafter and of the satellite at {@link #SATELLITE}. */
	private static void inputsAreSplit(GameTestHelper helper) {
		holds(helper, MACHINE, Items.IRON_INGOT, 1);
		holds(helper, MACHINE, Items.DIRT, 1);
		holds(helper, SATELLITE_CHEST, Items.GOLD_INGOT, 1);
		holds(helper, SATELLITE_CHEST, Items.DIAMOND, 1);
	}

	/** Sets the template of a crafting pipe, with the same count in each input. */
	private static void recipe(GameTestHelper helper, BlockPos pos, Map<Integer, Item> inputs, int inputCount, Item result, int count) {
		GhostContainer slots = pipe(helper, pos).logic(CraftingLogic.class).slots();
		inputs.forEach((slot, item) -> slots.set(slot, key(item), inputCount));
		slots.set(CraftingLogic.RESULT_SLOT, key(result), count);
	}

	/** The request pipe reaches the provider and the pipe at {@code pos}, the provider reaches it, and it reaches the request pipe. */
	private static void allRouted(GameTestHelper helper, BlockPos pos) {
		route(helper, REQUEST, PROVIDER);
		route(helper, REQUEST, pos);
		route(helper, PROVIDER, pos);
		route(helper, pos, REQUEST);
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

	/** Loads a satellite again with a number and the time it was taken at in its saved data. */
	private static void reloadHeldSince(GameTestHelper helper, BlockPos pos, int satelliteId, long heldSince) {
		CompoundTag saved = saved(helper, pos);
		saved.getCompoundOrEmpty("logic").putInt("satelliteId", satelliteId);
		saved.getCompoundOrEmpty("logic").putLong("heldSince", heldSince);
		reload(helper, pos, saved);
	}

	/** Loads a pipe again with another satellite number in its saved data. */
	private static void reloadWithId(GameTestHelper helper, BlockPos pos, int satelliteId) {
		CompoundTag saved = saved(helper, pos);
		saved.getCompoundOrEmpty("logic").putInt("satelliteId", satelliteId);
		reload(helper, pos, saved);
	}
}
