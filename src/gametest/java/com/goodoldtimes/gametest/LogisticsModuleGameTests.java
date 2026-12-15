package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.chest;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.LogisticsNetworkGameTests.pipe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.gate.Statements;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.logisticspipes.BasicLogic;
import com.goodoldtimes.logisticspipes.ChassisLogic;
import com.goodoldtimes.logisticspipes.ChassisMenu;
import com.goodoldtimes.logisticspipes.ExtractorMenu;
import com.goodoldtimes.logisticspipes.ExtractorModule;
import com.goodoldtimes.logisticspipes.ItemKey;
import com.goodoldtimes.logisticspipes.ItemSinkMenu;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsItems;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.ProviderModule;
import com.goodoldtimes.logisticspipes.RequestService;
import com.goodoldtimes.logisticspipes.StockMenu;
import com.goodoldtimes.logisticspipes.logic.ModuleKind;
import com.goodoldtimes.logisticspipes.logic.SneakySide;
import com.goodoldtimes.logisticspipes.request.ExtractionMode;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;

/** In-world checks of Logistics Pipes: the chassis modules. */
public class LogisticsModuleGameTests {
	/** A chassis with a chest above, a plain pipe, and another logistics pipe with its own chest above. */
	private static final BlockPos CHASSIS = new BlockPos(1, 2, 3);
	private static final BlockPos SOURCE = CHASSIS.above();
	private static final BlockPos OTHER = CHASSIS.east(2);
	private static final BlockPos TARGET = OTHER.above();
	private static final BlockPos SECOND_SOURCE = CHASSIS.west();
	/** The gate action that switches a logistics pipe off. */
	private static final Statements.Action DISABLE = new Statements.Action(LogisticsPipeBlockEntity.DISABLE_ACTION_ID);

	@GameTest(maxTicks = 400)
	public void extractorTakesOneItemEveryHundredTicks(GameTestHelper helper) {
		takesOneItemEvery(helper, ModuleKind.EXTRACTOR, 100);
	}

	@GameTest(maxTicks = 200)
	public void extractorMkTwoTakesOneEveryTwentyTicks(GameTestHelper helper) {
		takesOneItemEvery(helper, ModuleKind.EXTRACTOR_MK2, 20);
	}

	/** Between two items that leave pass exactly {@code period} ticks, and what left arrives. */
	private static void takesOneItemEvery(GameTestHelper helper, ModuleKind kind, int period) {
		put(line(helper, LogisticsPipeKind.BASIC), 0, kind);
		basic(helper).setDefaultRoute(true);
		chest(helper, SOURCE).setItem(4, new ItemStack(Items.DIAMOND, 10));
		List<Integer> left = new ArrayList<>(List.of(10));
		List<Long> times = new ArrayList<>();
		helper.startSequence().thenWaitUntil(() -> routed(helper)).thenExecuteFor(3 * period + 1, () -> follow(helper, Items.DIAMOND, left, times))
				.thenExecute(() -> {
					check(helper, left.size() >= 3 && left.subList(0, 3).equals(List.of(10, 9, 8)), "left " + left);
					for (int i = 1; i < times.size(); i++) {
						check(helper, times.get(i) - times.get(i - 1) == period, "taken at " + times);
					}
				}).thenWaitUntil(() -> check(helper, chest(helper, TARGET).countItem(Items.DIAMOND) >= 2, "they did not arrive")).thenSucceed();
	}

	/** Nothing leaves until a pipe wants the item; then it is taken past the one before it that nobody wants. */
	@GameTest(maxTicks = 300)
	public void extractorWaitsWhileNothingWantsTheItem(GameTestHelper helper) {
		put(line(helper, LogisticsPipeKind.BASIC), 0, ModuleKind.EXTRACTOR_MK2);
		chest(helper, SOURCE).setItem(0, new ItemStack(Items.STONE, 3));
		chest(helper, SOURCE).setItem(1, new ItemStack(Items.DIAMOND, 1));
		helper.startSequence().thenWaitUntil(() -> routed(helper)).thenExecuteFor(50, () -> holds(helper, SOURCE, Items.DIAMOND, 1))
				.thenExecute(() -> basic(helper).items().set(0, key(Items.DIAMOND), 1))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.DIAMOND, 1))
				.thenExecute(() -> holds(helper, SOURCE, Items.STONE, 3)).thenSucceed();
	}

	/** The chassis itself takes everything, by an item sink beside the extractor: that is no destination. */
	@GameTest(maxTicks = 200)
	public void extractorNeverSendsToItsOwnChassis(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.BASIC);
		put(logic, 0, ModuleKind.EXTRACTOR_MK2);
		put(logic, 1, ModuleKind.ITEM_SINK);
		((ItemSinkMenu.Holder) logic.module(1)).setDefaultRoute(true);
		chest(helper, SOURCE).setItem(0, new ItemStack(Items.DIAMOND, 5));
		helper.startSequence().thenWaitUntil(() -> routed(helper)).thenExecuteFor(50, () -> {
			check(helper, logic.sinks(key(Items.DIAMOND), 1) != null, "the chassis does not take diamonds");
			holds(helper, SOURCE, Items.DIAMOND, 5);
		}).thenSucceed();
	}

	/**
	 * A furnace above the chassis, which touches its lower face: by default the result leaves and
	 * the fuel, which that face shows but does not give, stays; from the top the input leaves, and
	 * from the side the fuel.
	 */
	@GameTest(maxTicks = 400)
	public void extractorTopSideTakesThroughTheTopFace(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.BASIC);
		put(logic, 0, ModuleKind.EXTRACTOR_MK2);
		basic(helper).setDefaultRoute(true);
		helper.setBlock(SOURCE, Blocks.FURNACE);
		FurnaceBlockEntity furnace = helper.getBlockEntity(SOURCE, FurnaceBlockEntity.class);
		furnace.setItem(0, new ItemStack(Items.DIRT, 1));
		furnace.setItem(1, new ItemStack(Items.COAL, 1));
		furnace.setItem(2, new ItemStack(Items.IRON_INGOT, 1));
		helper.startSequence().thenWaitUntil(() -> routed(helper))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 1)).thenIdle(25)
				.thenExecute(() -> {
					check(helper, furnace.getItem(0).getCount() == 1 && furnace.getItem(1).getCount() == 1, "the lower face gave the input or the fuel");
					extractor(logic).setSide(SneakySide.TOP);
				}).thenWaitUntil(() -> holds(helper, TARGET, Items.DIRT, 1)).thenIdle(25)
				.thenExecute(() -> {
					check(helper, furnace.getItem(1).getCount() == 1, "the top face gave the fuel");
					extractor(logic).setSide(SneakySide.SIDE);
				}).thenWaitUntil(() -> holds(helper, TARGET, Items.COAL, 1)).thenSucceed();
	}

	/** The side comes back by its name; an unknown one is the default. */
	@GameTest
	public void extractorSideSurvivesSaveAndLoad(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.BASIC);
		put(logic, 1, ModuleKind.EXTRACTOR);
		extractor(logic, 1).setSide(SneakySide.BOTTOM);
		CompoundTag saved = saved(helper);
		CompoundTag settings = saved.getCompoundOrEmpty("logic").getCompoundOrEmpty("slot1");
		check(helper, settings.getStringOr("side", "").equals("BOTTOM"), "saved " + settings);
		check(helper, extractor(reload(helper, saved), 1).side() == SneakySide.BOTTOM, "the side was lost");
		settings.putString("side", "INSIDE");
		check(helper, extractor(reload(helper, saved), 1).side() == SneakySide.DEFAULT, "an unknown side did not load as the default");
		helper.succeed();
	}

	/** Each button picks its side, other numbers none; a menu closed gives the chassis back, and the module taken out closes it. */
	@GameTest
	public void extractorMenuButtonsPickTheSide(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.BASIC);
		put(logic, 1, ModuleKind.EXTRACTOR_MK2);
		ServerPlayer player = wrenchHolder(helper);
		ExtractorMenu menu = openModule(helper, player, 1, ExtractorMenu.class);
		check(helper, menu.module() == 1 && menu.side() == SneakySide.DEFAULT && menu.slots.isEmpty(), "opened with the side " + menu.side());
		SneakySide[] sides = {SneakySide.DEFAULT, SneakySide.TOP, SneakySide.SIDE, SneakySide.BOTTOM};
		for (int button = 3; button >= 0; button--) {
			check(helper, menu.clickMenuButton(player, button) && extractor(logic, 1).side() == sides[button] && menu.side() == sides[button],
					"the button " + button + " picked " + extractor(logic, 1).side());
		}
		menu.clickMenuButton(player, 2);
		check(helper, !menu.clickMenuButton(player, -1) && !menu.clickMenuButton(player, 4) && extractor(logic, 1).side() == SneakySide.SIDE,
				"an unknown button picked " + extractor(logic, 1).side());

		ExtractorMenu client = ExtractorMenu.client(1, player.getInventory(), new ExtractorMenu.Opening(helper.absolutePos(CHASSIS), 1));
		client.setData(0, 3);
		check(helper, client.side() == SneakySide.BOTTOM && !client.clickMenuButton(player, 0), "the client shows " + client.side());

		player.closeContainer();
		pipe(helper, CHASSIS).serverTick();
		check(helper, player.containerMenu instanceof ChassisMenu, "closing it gave " + player.containerMenu);
		openModule(helper, player, 1, ExtractorMenu.class);
		logic.moduleItems().setItem(1, ItemStack.EMPTY);
		check(helper, player.containerMenu == player.inventoryMenu, "without the module the player has " + player.containerMenu);
		helper.succeed();
	}

	/** The Mk2 in place of the extractor starts with the default side, and so does the extractor in place of the Mk2. */
	@GameTest
	public void extractorSideIsLostWhenSwappedForTheMkTwo(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.BASIC);
		put(logic, 0, ModuleKind.EXTRACTOR);
		for (ModuleKind next : new ModuleKind[] {ModuleKind.EXTRACTOR_MK2, ModuleKind.EXTRACTOR}) {
			extractor(logic).setSide(SneakySide.TOP);
			put(logic, 0, next);
			check(helper, extractor(logic).side() == SneakySide.DEFAULT, next + " started with the side " + extractor(logic).side());
		}
		helper.succeed();
	}

	/**
	 * A button does nothing before the chassis is in the network, nor for a player who went away; and
	 * the menu closes, changing neither module, when one of another kind takes the slot.
	 */
	@GameTest
	public void extractorMenuIsRefusedOutOfTheNetworkOutOfReachAndWithoutItsModule(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.BASIC);
		put(logic, 0, ModuleKind.EXTRACTOR);
		ServerPlayer player = wrenchHolder(helper);
		check(helper, !pipe(helper, CHASSIS).host().joined(), "the chassis joined as it was placed");
		extractor(logic).open(player);
		check(helper, player.containerMenu instanceof ExtractorMenu && !player.containerMenu.clickMenuButton(player, 1)
				&& extractor(logic).side() == SneakySide.DEFAULT, "out of the network the button picked " + extractor(logic).side());
		player.closeContainer();

		openModule(helper, player, 0, ExtractorMenu.class);
		press(player, 1);
		check(helper, extractor(logic).side() == SneakySide.TOP, "beside the chassis the button picked " + extractor(logic).side());
		player.snapTo(player.getX(), player.getY() + 100, player.getZ());
		press(player, 2);
		check(helper, extractor(logic).side() == SneakySide.TOP, "from far away the button picked " + extractor(logic).side());
		player.snapTo(player.getX(), player.getY() - 100, player.getZ());

		ExtractorModule replaced = extractor(logic);
		int containerId = player.containerMenu.containerId;
		put(logic, 0, ModuleKind.EXTRACTOR_MK2);
		check(helper, player.containerMenu == player.inventoryMenu, "with another kind in the slot the player has " + player.containerMenu);
		player.connection.handleContainerButtonClick(new ServerboundContainerButtonClickPacket(containerId, 3));
		check(helper, replaced.side() == SneakySide.TOP && extractor(logic).side() == SneakySide.DEFAULT,
				"the closed menu picked " + replaced.side() + " and " + extractor(logic).side());
		helper.succeed();
	}

	/** A hopper has too few slots, whatever it holds; a chest in its place is sorted. */
	@GameTest(maxTicks = 500)
	public void quickSortIgnoresASmallInventory(GameTestHelper helper) {
		put(line(helper, LogisticsPipeKind.BASIC), 0, ModuleKind.QUICK_SORT);
		basic(helper).items().set(0, key(Items.DIAMOND), 1);
		// Turned away from the chassis, which it would feed by itself.
		helper.setBlock(SOURCE, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.NORTH));
		HopperBlockEntity hopper = helper.getBlockEntity(SOURCE, HopperBlockEntity.class);
		hopper.setItem(0, new ItemStack(Items.DIAMOND, 8));
		helper.startSequence().thenWaitUntil(() -> routed(helper))
				.thenExecuteFor(120, () -> check(helper, hopper.getItem(0).getCount() == 8, "the hopper keeps " + hopper.getItem(0)))
				.thenExecute(() -> {
					hopper.clearContent();
					helper.setBlock(SOURCE, Blocks.CHEST);
					chest(helper, SOURCE).setItem(0, new ItemStack(Items.DIAMOND, 8));
				}).thenWaitUntil(() -> holds(helper, TARGET, Items.DIAMOND, 8)).thenSucceed();
	}

	/** The first stack wanted leaves whole, the next one six ticks later, and the stone nobody wants stays. */
	@GameTest(maxTicks = 400)
	public void quickSortSendsAWholeStackToItsSink(GameTestHelper helper) {
		put(line(helper, LogisticsPipeKind.BASIC), 0, ModuleKind.QUICK_SORT);
		basic(helper).items().set(0, key(Items.DIAMOND), 1);
		chest(helper, SOURCE).setItem(0, new ItemStack(Items.STONE, 9));
		chest(helper, SOURCE).setItem(5, new ItemStack(Items.DIAMOND, 40));
		chest(helper, SOURCE).setItem(26, new ItemStack(Items.DIAMOND, 7));
		List<Integer> left = new ArrayList<>(List.of(47));
		List<Long> times = new ArrayList<>();
		helper.startSequence().thenWaitUntil(() -> routed(helper)).thenExecuteFor(115, () -> follow(helper, Items.DIAMOND, left, times))
				.thenExecute(() -> {
					check(helper, left.equals(List.of(47, 7, 0)), "left " + left);
					check(helper, times.get(1) - times.get(0) == 6, "sent at " + times);
				}).thenWaitUntil(() -> holds(helper, TARGET, Items.DIAMOND, 47))
				.thenExecute(() -> holds(helper, SOURCE, Items.STONE, 9)).thenSucceed();
	}

	/** A default route is no reason to sort; an item list is. */
	@GameTest(maxTicks = 500)
	public void quickSortIgnoresADefaultRouteOnly(GameTestHelper helper) {
		put(line(helper, LogisticsPipeKind.BASIC), 0, ModuleKind.QUICK_SORT);
		basic(helper).setDefaultRoute(true);
		chest(helper, SOURCE).setItem(0, new ItemStack(Items.DIAMOND, 8));
		helper.startSequence().thenWaitUntil(() -> routed(helper)).thenExecuteFor(120, () -> holds(helper, SOURCE, Items.DIAMOND, 8))
				.thenExecute(() -> basic(helper).items().set(0, key(Items.DIAMOND), 1))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.DIAMOND, 8)).thenSucceed();
	}

	/** The chassis is in the list of what can be ordered, and sends the five ingots ordered. */
	@GameTest(maxTicks = 300)
	public void chassisWithAProviderModuleServesARequest(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.REQUEST);
		put(logic, 1, ModuleKind.PROVIDER);
		chest(helper, SOURCE).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		helper.startSequence().thenWaitUntil(() -> routed(helper)).thenExecute(() -> {
			Map<ItemKey, Integer> stock = RequestService.available(helper.getLevel(), pipe(helper, OTHER).routerId()).stock();
			check(helper, stock.equals(Map.of(key(Items.IRON_INGOT), 20)), "the list shows " + stock);
			check(helper, request(helper, Items.IRON_INGOT, 5), "refused");
			offers(helper, logic, Map.of(Items.IRON_INGOT, 15));
		}).thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 5)).thenIdle(30).thenExecute(() -> {
			holds(helper, TARGET, Items.IRON_INGOT, 5);
			holds(helper, SOURCE, Items.IRON_INGOT, 15);
		}).thenSucceed();
	}

	/** Of two chests beside the chassis only the pointed one counts; with that one gone, the chassis turns and offers the other. */
	@GameTest(maxTicks = 100)
	public void providerModuleOffersOnlyThePointedChest(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.REQUEST);
		put(logic, 0, ModuleKind.PROVIDER);
		helper.setBlock(SECOND_SOURCE, Blocks.CHEST);
		chest(helper, SOURCE).setItem(0, new ItemStack(Items.IRON_INGOT, 3));
		chest(helper, SECOND_SOURCE).setItem(0, new ItemStack(Items.GOLD_INGOT, 4));
		helper.startSequence().thenWaitUntil(() -> routed(helper)).thenExecute(() -> {
			offers(helper, logic, Map.of(Items.IRON_INGOT, 3));
			check(helper, !request(helper, Items.GOLD_INGOT, 1), "the other chest was promised");
			chest(helper, SOURCE).clearContent();
			helper.setBlock(SOURCE, Blocks.AIR);
		}).thenWaitUntil(() -> {
			check(helper, pipe(helper, CHASSIS).host().target() == Direction.WEST, "it did not turn");
			offers(helper, logic, Map.of(Items.GOLD_INGOT, 4));
		}).thenSucceed();
	}

	/** The menu of the module changes its filter, its switch and its mode, which come back from a save. */
	@GameTest
	public void providerModuleSettingsSurviveSaveAndLoad(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.REQUEST);
		put(logic, 1, ModuleKind.PROVIDER);
		ServerPlayer player = wrenchHolder(helper);
		StockMenu menu = openModule(helper, player, 1, StockMenu.class);
		check(helper, menu.variant() == StockMenu.Variant.PROVIDER && menu.moduleSlot() == 1, "opened as " + menu.variant() + " of the slot " + menu.moduleSlot());
		menu.setCarried(new ItemStack(Items.IRON_INGOT, 9));
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		menu.setCarried(ItemStack.EMPTY);
		menu.clickMenuButton(player, StockMenu.BUTTON_FLAG);
		menu.clickMenuButton(player, StockMenu.BUTTON_MODE);
		player.closeContainer();
		StockMenu.Holder before = provider(logic, 1).settings();
		check(helper, before.flag() && before.mode() == ExtractionMode.NORMAL.next() && before.items().count(key(Items.IRON_INGOT)) == 1, "the menu did not change the module");

		StockMenu.Holder loaded = provider(reload(helper, saved(helper)), 1).settings();
		check(helper, loaded != before && loaded.flag() && loaded.mode() == before.mode()
				&& List.copyOf(loaded.items().keys()).equals(List.of(key(Items.IRON_INGOT))), "loaded " + loaded.flag() + ", " + loaded.mode() + ", " + loaded.items().keys());
		helper.succeed();
	}

	/** Saved and loaded with two of five sent, the module sends the other three: five arrive, none twice. */
	@GameTest(maxTicks = 400)
	public void providerModuleOrdersSurviveSaveAndLoad(GameTestHelper helper) {
		put(line(helper, LogisticsPipeKind.REQUEST), 0, ModuleKind.PROVIDER);
		chest(helper, SOURCE).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		helper.startSequence().thenWaitUntil(() -> routed(helper))
				.thenExecute(() -> check(helper, request(helper, Items.IRON_INGOT, 5), "refused"))
				.thenWaitUntil(() -> holds(helper, SOURCE, Items.IRON_INGOT, 18))
				.thenExecute(() -> offers(helper, reload(helper, saved(helper)), Map.of(Items.IRON_INGOT, 15)))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 5)).thenIdle(40)
				.thenExecute(() -> {
					holds(helper, TARGET, Items.IRON_INGOT, 5);
					holds(helper, SOURCE, Items.IRON_INGOT, 15);
				}).thenSucceed();
	}

	/**
	 * The second provider module offers nothing and sends nothing of an order; once the first is
	 * taken out it provides, with its own filter and without the orders of the other.
	 */
	@GameTest(maxTicks = 300)
	public void secondProviderModuleDoesNothing(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.REQUEST);
		put(logic, 0, ModuleKind.PROVIDER);
		put(logic, 1, ModuleKind.PROVIDER);
		provider(logic, 0).settings().items().set(0, key(Items.IRON_INGOT), 1);
		provider(logic, 1).settings().items().set(0, key(Items.GOLD_INGOT), 1);
		chest(helper, SOURCE).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		chest(helper, SOURCE).setItem(1, new ItemStack(Items.GOLD_INGOT, 4));
		helper.startSequence().thenWaitUntil(() -> routed(helper)).thenExecute(() -> {
			offers(helper, logic, Map.of(Items.IRON_INGOT, 20));
			check(helper, request(helper, Items.IRON_INGOT, 3), "refused");
		}).thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 3)).thenIdle(20).thenExecute(() -> {
			holds(helper, SOURCE, Items.IRON_INGOT, 17);
			check(helper, request(helper, Items.IRON_INGOT, 5), "refused");
			logic.moduleItems().setItem(0, ItemStack.EMPTY);
			offers(helper, logic, Map.of(Items.GOLD_INGOT, 4));
		}).thenIdle(20).thenExecute(() -> holds(helper, SOURCE, Items.IRON_INGOT, 17)).thenSucceed();
	}

	/** Out of its slot and back, the module owes nothing more. */
	@GameTest(maxTicks = 200)
	public void takingTheProviderModuleOutDropsItsOrders(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.REQUEST);
		put(logic, 0, ModuleKind.PROVIDER);
		chest(helper, SOURCE).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		helper.startSequence().thenWaitUntil(() -> routed(helper))
				.thenExecute(() -> check(helper, request(helper, Items.IRON_INGOT, 5), "refused"))
				.thenWaitUntil(() -> holds(helper, SOURCE, Items.IRON_INGOT, 19)).thenExecute(() -> {
					ItemStack module = logic.moduleItems().removeItem(0, 1);
					offers(helper, logic, Map.of());
					logic.moduleItems().setItem(0, module);
					offers(helper, logic, Map.of(Items.IRON_INGOT, 19));
				}).thenIdle(30).thenExecute(() -> holds(helper, SOURCE, Items.IRON_INGOT, 19)).thenSucceed();
	}

	/** Switched off after the first of three, the chassis sends no more, and sends the other two once on again. */
	@GameTest(maxTicks = 300)
	public void providerModuleKeepsItsOrdersWhileTheChassisIsDisabled(GameTestHelper helper) {
		put(line(helper, LogisticsPipeKind.REQUEST), 0, ModuleKind.PROVIDER);
		chest(helper, SOURCE).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		helper.startSequence().thenWaitUntil(() -> routed(helper))
				.thenExecute(() -> check(helper, request(helper, Items.IRON_INGOT, 3), "refused"))
				.thenWaitUntil(() -> holds(helper, SOURCE, Items.IRON_INGOT, 19))
				.thenExecute(() -> pipe(helper, CHASSIS).gateActions(List.of(DISABLE)))
				.thenExecuteFor(30, () -> holds(helper, SOURCE, Items.IRON_INGOT, 19))
				.thenExecute(() -> pipe(helper, CHASSIS).gateActions(List.of()))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 3)).thenIdle(20)
				.thenExecute(() -> holds(helper, SOURCE, Items.IRON_INGOT, 17)).thenSucceed();
	}

	/** With the ingots gone from the chest the order is dropped, and is not served when they come back; the next one is. */
	@GameTest(maxTicks = 300)
	public void providerModuleGivesUpAnOrderItsChestCannotServe(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.REQUEST);
		put(logic, 0, ModuleKind.PROVIDER);
		chest(helper, SOURCE).setItem(0, new ItemStack(Items.IRON_INGOT, 5));
		helper.startSequence().thenWaitUntil(() -> routed(helper)).thenExecute(() -> {
			check(helper, request(helper, Items.IRON_INGOT, 5), "refused");
			offers(helper, logic, Map.of());
			chest(helper, SOURCE).clearContent();
		}).thenIdle(12).thenExecute(() -> {
			chest(helper, SOURCE).setItem(0, new ItemStack(Items.IRON_INGOT, 5));
			offers(helper, logic, Map.of(Items.IRON_INGOT, 5));
		}).thenIdle(12).thenExecute(() -> {
			holds(helper, SOURCE, Items.IRON_INGOT, 5);
			check(helper, request(helper, Items.IRON_INGOT, 2), "refused");
		}).thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 2)).thenSucceed();
	}

	/** Turned to another chest after the first of five, the module sends the other four from there, and no more from the first. */
	@GameTest(maxTicks = 300)
	public void providerModuleServesItsOrdersFromTheChestTurnedTo(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.REQUEST);
		put(logic, 0, ModuleKind.PROVIDER);
		helper.setBlock(SECOND_SOURCE, Blocks.CHEST);
		chest(helper, SOURCE).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		chest(helper, SECOND_SOURCE).setItem(0, new ItemStack(Items.IRON_INGOT, 10));
		helper.startSequence().thenWaitUntil(() -> routed(helper))
				.thenExecute(() -> check(helper, request(helper, Items.IRON_INGOT, 5), "refused"))
				.thenWaitUntil(() -> holds(helper, SOURCE, Items.IRON_INGOT, 19)).thenExecute(() -> {
					turn(helper, logic, Direction.WEST);
					offers(helper, logic, Map.of(Items.IRON_INGOT, 6));
				}).thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 5)).thenIdle(20).thenExecute(() -> {
					holds(helper, TARGET, Items.IRON_INGOT, 5);
					holds(helper, SOURCE, Items.IRON_INGOT, 19);
					holds(helper, SECOND_SOURCE, Items.IRON_INGOT, 6);
				}).thenSucceed();
	}

	/** Turned to a plain pipe, where there is no inventory, the module gives its order up: turned back, it owes nothing. */
	@GameTest(maxTicks = 200)
	public void providerModuleGivesUpItsOrdersWhenTurnedToNoInventory(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.REQUEST);
		put(logic, 0, ModuleKind.PROVIDER);
		chest(helper, SOURCE).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		helper.startSequence().thenWaitUntil(() -> routed(helper)).thenExecute(() -> {
			helper.setBlock(SECOND_SOURCE, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
			check(helper, request(helper, Items.IRON_INGOT, 5), "refused");
		}).thenWaitUntil(() -> holds(helper, SOURCE, Items.IRON_INGOT, 19)).thenExecute(() -> {
			turn(helper, logic, Direction.WEST);
			offers(helper, logic, Map.of());
		}).thenIdle(12).thenExecute(() -> {
			turn(helper, logic, Direction.UP);
			offers(helper, logic, Map.of(Items.IRON_INGOT, 19));
		}).thenIdle(20).thenExecute(() -> holds(helper, SOURCE, Items.IRON_INGOT, 19)).thenSucceed();
	}

	/** Switched off, the chassis takes nothing out; on again, it does. */
	@GameTest(maxTicks = 200)
	public void extractorDoesNothingWhileTheChassisIsDisabled(GameTestHelper helper) {
		put(line(helper, LogisticsPipeKind.BASIC), 0, ModuleKind.EXTRACTOR_MK2);
		basic(helper).setDefaultRoute(true);
		chest(helper, SOURCE).setItem(0, new ItemStack(Items.DIAMOND, 1));
		pipe(helper, CHASSIS).gateActions(List.of(DISABLE));
		helper.startSequence().thenWaitUntil(() -> routed(helper)).thenExecuteFor(50, () -> holds(helper, SOURCE, Items.DIAMOND, 1))
				.thenExecute(() -> pipe(helper, CHASSIS).gateActions(List.of()))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.DIAMOND, 1)).thenSucceed();
	}

	/** An extractor and a quick sort empty the same chest: at every tick the chests and the pipes hold what there was. */
	@GameTest(maxTicks = 600)
	public void extractedItemsAreNeitherLostNorDoubled(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.BASIC);
		put(logic, 0, ModuleKind.EXTRACTOR_MK2);
		put(logic, 1, ModuleKind.QUICK_SORT);
		basic(helper).items().set(0, key(Items.DIAMOND), 1);
		int[] counts = {3, 64, 1, 20};
		for (int slot = 0; slot < counts.length; slot++) {
			chest(helper, SOURCE).setItem(slot, new ItemStack(Items.DIAMOND, counts[slot]));
		}
		Runnable all = () -> {
			int total = chest(helper, SOURCE).countItem(Items.DIAMOND) + chest(helper, TARGET).countItem(Items.DIAMOND) + moving(helper);
			check(helper, total == 88, total + " diamonds, not 88");
		};
		helper.startSequence().thenWaitUntil(() -> routed(helper)).thenExecuteFor(200, all)
				.thenWaitUntil(() -> holds(helper, TARGET, Items.DIAMOND, 88)).thenIdle(20)
				.thenExecute(() -> holds(helper, TARGET, Items.DIAMOND, 88)).thenSucceed();
	}

	/** With an extractor in the slot before it, the item sink still brings its item to the chest, where it stays. */
	@GameTest(maxTicks = 300)
	public void extractorBesideAnItemSinkKeepsTheSinkWorking(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.BASIC);
		put(logic, 0, ModuleKind.EXTRACTOR_MK2);
		put(logic, 1, ModuleKind.ITEM_SINK);
		((ItemSinkMenu.Holder) logic.module(1)).items().set(0, key(Items.EMERALD), 1);
		helper.startSequence().thenWaitUntil(() -> routed(helper)).thenExecute(() -> {
			check(helper, logic.sinks(key(Items.DIAMOND), 1) == null, "the extractor takes diamonds in");
			BuildCraftItemPipeGameTests.insert(helper, OTHER, Direction.UP, new ItemStack(Items.EMERALD, 4));
		}).thenWaitUntil(() -> holds(helper, SOURCE, Items.EMERALD, 4)).thenIdle(45)
				.thenExecute(() -> holds(helper, SOURCE, Items.EMERALD, 4)).thenSucceed();
	}

	/** Only the blank module is the one that does nothing. */
	@GameTest
	public void everyModuleKindButBlankHasItsModule(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.BASIC);
		put(logic, 0, ModuleKind.BLANK);
		Class<?> inert = logic.module(0).getClass();
		for (ModuleKind kind : ModuleKind.values()) {
			put(logic, 1, kind);
			check(helper, (logic.module(1).getClass() == inert) == (kind == ModuleKind.BLANK), kind + " is " + logic.module(1).getClass());
		}
		helper.succeed();
	}

	/** Builds the pipes of the test, with a chassis Mk2, and {@code other} at the far end. */
	private static ChassisLogic line(GameTestHelper helper, LogisticsPipeKind other) {
		helper.setBlock(SOURCE, Blocks.CHEST);
		helper.setBlock(TARGET, Blocks.CHEST);
		helper.setBlock(CHASSIS.east(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(CHASSIS, LogisticsBlocks.block(LogisticsPipeKind.CHASSIS_MK2));
		helper.setBlock(OTHER, LogisticsBlocks.block(other));
		return pipe(helper, CHASSIS).logic(ChassisLogic.class);
	}

	/** The two logistics pipes reach each other, and the chassis points up. */
	private static void routed(GameTestHelper helper) {
		LogisticsPipeBlockEntity chassis = pipe(helper, CHASSIS);
		LogisticsPipeBlockEntity other = pipe(helper, OTHER);
		check(helper, chassis.host().joined() && other.host().joined(), "a pipe is in no network");
		check(helper, chassis.net().reachable(chassis.routerId(), other.routerId())
				&& chassis.net().reachable(other.routerId(), chassis.routerId()), "no route between the pipes");
		check(helper, chassis.host().target() == Direction.UP, "the chassis points at " + chassis.host().target());
	}

	private static void put(ChassisLogic logic, int slot, ModuleKind kind) {
		logic.moduleItems().setItem(slot, new ItemStack(LogisticsItems.module(kind)));
	}

	private static ExtractorModule extractor(ChassisLogic logic) {
		return extractor(logic, 0);
	}

	private static ExtractorModule extractor(ChassisLogic logic, int slot) {
		return (ExtractorModule) logic.module(slot);
	}

	private static BasicLogic basic(GameTestHelper helper) {
		return pipe(helper, OTHER).logic(BasicLogic.class);
	}

	private static ItemKey key(Item item) {
		return ItemKey.of(new ItemStack(item));
	}

	private static void holds(GameTestHelper helper, BlockPos pos, Item item, int count) {
		int there = chest(helper, pos).countItem(item);
		check(helper, there == count, there + " of " + item + " in the chest at " + pos + ", not " + count);
	}

	/** Notes the count of an item in the source chest, and the time, when it is another than the last noted. */
	private static void follow(GameTestHelper helper, Item item, List<Integer> left, List<Long> times) {
		int now = chest(helper, SOURCE).countItem(item);
		if (now != left.getLast()) {
			left.add(now);
			times.add(helper.getLevel().getGameTime());
		}
	}

	/** Presses a button of the open menu as the player's client does. */
	private static void press(ServerPlayer player, int button) {
		player.connection.handleContainerButtonClick(new ServerboundContainerButtonClickPacket(player.containerMenu.containerId, button));
	}

	private static CompoundTag saved(GameTestHelper helper) {
		return pipe(helper, CHASSIS).saveWithFullMetadata(helper.getLevel().registryAccess());
	}

	/** Puts a chassis loaded from {@code saved} in the place of the one there. */
	private static ChassisLogic reload(GameTestHelper helper, CompoundTag saved) {
		LogisticsPipeBlockEntity loaded = new LogisticsPipeBlockEntity(helper.absolutePos(CHASSIS), helper.getBlockState(CHASSIS));
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		helper.getLevel().removeBlockEntity(loaded.getBlockPos());
		helper.getLevel().setBlockEntity(loaded);
		return loaded.logic(ChassisLogic.class);
	}

	/** A player beside the chassis with the wrench in hand. */
	private static ServerPlayer wrenchHolder(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos beside = helper.absolutePos(CHASSIS.south());
		player.snapTo(beside.getX() + 0.5, beside.getY(), beside.getZ() + 0.5);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
		return player;
	}

	/** Opens the chassis with the wrench, and from there the module in a slot. */
	private static <T extends AbstractContainerMenu> T openModule(GameTestHelper helper, ServerPlayer player, int slot, Class<T> menu) {
		pipe(helper, CHASSIS).serverTick();
		helper.useBlock(CHASSIS, player);
		check(helper, player.containerMenu instanceof ChassisMenu, "the wrench opened " + player.containerMenu);
		check(helper, player.containerMenu.clickMenuButton(player, slot) && menu.isInstance(player.containerMenu), "the button opened " + player.containerMenu);
		return menu.cast(player.containerMenu);
	}

	/** Turns the chassis with a sneaking click of the wrench, and checks where it points then. */
	private static void turn(GameTestHelper helper, ChassisLogic logic, Direction expected) {
		ServerPlayer player = wrenchHolder(helper);
		player.setShiftKeyDown(true);
		logic.wrenched(player);
		check(helper, pipe(helper, CHASSIS).host().target() == expected, "the chassis points at " + pipe(helper, CHASSIS).host().target());
	}

	private static ProviderModule provider(ChassisLogic logic, int slot) {
		return (ProviderModule) logic.module(slot);
	}

	/** The pipe at the far end asks for an item. */
	private static boolean request(GameTestHelper helper, Item item, int count) {
		return RequestService.request(helper.getLevel(), pipe(helper, OTHER).routerId(), key(item), count, null);
	}

	private static void offers(GameTestHelper helper, ChassisLogic logic, Map<Item, Integer> expected) {
		Map<ItemKey, Integer> wanted = new HashMap<>();
		expected.forEach((item, count) -> wanted.put(key(item), count));
		check(helper, logic.available().equals(wanted), "offered " + logic.available() + ", not " + expected);
	}

	/** The diamonds in the three pipes: moving, waiting, and queued to leave. */
	private static int moving(GameTestHelper helper) {
		int count = BuildCraftItemPipeGameTests.pipe(helper, CHASSIS.east()).items().stream().mapToInt(item -> item.stack().getCount()).sum();
		for (BlockPos pos : List.of(CHASSIS, OTHER)) {
			LogisticsPipeBlockEntity pipe = pipe(helper, pos);
			count += pipe.items().stream().mapToInt(item -> item.stack().getCount()).sum();
			count += pipe.waiting().stream().mapToInt(ItemStack::getCount).sum();
			for (Tag entry : pipe.saveWithFullMetadata(helper.getLevel().registryAccess()).getListOrEmpty("queue")) {
				count += ((CompoundTag) entry).getCompoundOrEmpty("stack").getIntOr("count", 1);
			}
		}
		return count;
	}
}
