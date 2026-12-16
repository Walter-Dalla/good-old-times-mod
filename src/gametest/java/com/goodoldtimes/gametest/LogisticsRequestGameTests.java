package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.chest;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.LogisticsNetworkGameTests.pipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.gate.Statements;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.logisticspipes.GhostContainer;
import com.goodoldtimes.logisticspipes.ItemKey;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsItems;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.LogisticsRequesting;
import com.goodoldtimes.logisticspipes.OrderPayloads;
import com.goodoldtimes.logisticspipes.PipeHost;
import com.goodoldtimes.logisticspipes.PipeLogic;
import com.goodoldtimes.logisticspipes.ProviderLogic;
import com.goodoldtimes.logisticspipes.RequestService;
import com.goodoldtimes.logisticspipes.StockMenu;
import com.goodoldtimes.logisticspipes.logic.OrderList;
import com.goodoldtimes.logisticspipes.request.CraftTemplate;
import com.goodoldtimes.logisticspipes.request.ExtractionMode;

import com.mojang.authlib.GameProfile;

import io.netty.buffer.Unpooled;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/** In-world checks of Logistics Pipes: requests and their delivery. */
public class LogisticsRequestGameTests {
	/** A line of pipes: the provider at one end, the pipe that asks at the other, plain pipes or {@link #NEAR} between. */
	private static final BlockPos PROVIDER = new BlockPos(1, 2, 3);
	private static final BlockPos STOCK = PROVIDER.west();
	private static final BlockPos SECOND_STOCK = PROVIDER.above();
	private static final BlockPos NEAR = PROVIDER.east(3);
	private static final BlockPos NEAR_STOCK = NEAR.above();
	private static final BlockPos REQUEST = PROVIDER.east(5);
	private static final BlockPos TARGET = REQUEST.east();

	/** Five of twenty iron ingots are ordered: five arrive at the request pipe's chest, fifteen stay, and the player is told. */
	@GameTest(maxTicks = 300)
	public void requestBringsTheItemsFromTheProvider(GameTestHelper helper) {
		line(helper);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		helper.startSequence().thenWaitUntil(() -> route(helper, PROVIDER, REQUEST)).thenExecute(() -> {
			Listener player = new Listener(helper);
			check(helper, request(helper, Items.IRON_INGOT, 5, player), "refused: " + player.told);
			check(helper, player.told.equals(List.of("request_done")), "told " + player.told);
		}).thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 5)).thenIdle(30).thenExecute(() -> {
			holds(helper, TARGET, Items.IRON_INGOT, 5);
			holds(helper, STOCK, Items.IRON_INGOT, 15);
		}).thenSucceed();
	}

	/** More than there is, and an item nobody has: nothing is ordered, and the player reads what is missing. */
	@GameTest(maxTicks = 100)
	public void missingItemsAreReportedAndNothingMoves(GameTestHelper helper) {
		line(helper);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		helper.startSequence().thenWaitUntil(() -> route(helper, PROVIDER, REQUEST)).thenExecute(() -> {
			Listener player = new Listener(helper);
			check(helper, !request(helper, Items.IRON_INGOT, 25, player), "25 of 20 were ordered");
			check(helper, !request(helper, Items.DIAMOND, 2, player), "diamonds were ordered");
			check(helper, player.told.equals(List.of("request_missing 5 Iron Ingot", "request_missing 2 Diamond")), "told " + player.told);
			check(helper, !request(helper, Items.DIAMOND, 2, null), "diamonds were ordered by a pipe");
			offers(helper, PROVIDER, Map.of(Items.IRON_INGOT, 20));
		}).thenIdle(20).thenExecute(() -> {
			holds(helper, STOCK, Items.IRON_INGOT, 20);
			holds(helper, TARGET, Items.IRON_INGOT, 0);
		}).thenSucceed();
	}

	/**
	 * Six sticks from a crafter with one spare, which makes four out of two planks: the spare goes
	 * first, two crafts follow, three sticks are left over, and the provider owes the planks to the
	 * crafter. A disabled crafter is left out.
	 */
	@GameTest(maxTicks = 100)
	public void eachPromiseGoesToItsPipeByItsKind(GameTestHelper helper) {
		line(helper);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.OAK_PLANKS, 20));
		Workshop workshop = workshop(helper, new CraftTemplate.Input<>(key(Items.OAK_PLANKS), 2), Items.STICK, 4);
		workshop.spare = 1;
		helper.startSequence().thenWaitUntil(() -> {
			route(helper, REQUEST, NEAR);
			route(helper, REQUEST, PROVIDER);
		}).thenExecute(() -> {
			check(helper, request(helper, Items.STICK, 6, null), "refused");
			UUID requester = pipe(helper, REQUEST).routerId();
			check(helper, workshop.orders.equals(List.of("spare 1 " + requester, "craft 4 " + requester, "craft 1 " + requester, "left over 3")),
					"ordered " + workshop.orders);
			CompoundTag order = saved(helper, PROVIDER).getCompoundOrEmpty("logic").getListOrEmpty("orders").getCompoundOrEmpty(0);
			check(helper, order.getIntArray("destination").map(UUIDUtil::uuidFromIntArray)
					.filter(pipe(helper, NEAR).routerId()::equals).isPresent(), "the planks go elsewhere: " + order);
			offers(helper, PROVIDER, Map.of(Items.OAK_PLANKS, 16));

			Listener player = new Listener(helper);
			pipe(helper, NEAR).gateActions(List.of(disable()));
			check(helper, !request(helper, Items.STICK, 1, player), "a disabled pipe crafts");
			check(helper, player.told.equals(List.of("request_missing 1 Stick")), "told " + player.told);
		}).thenSucceed();
	}

	/** A crafter asked for 802 single items is taken for a loop. */
	@GameTest(maxTicks = 100)
	public void loopIsReportedAndNothingIsOrdered(GameTestHelper helper) {
		line(helper);
		Workshop workshop = workshop(helper, CraftTemplate.Input.empty(), Items.STICK, 1);
		helper.startSequence().thenWaitUntil(() -> route(helper, REQUEST, NEAR)).thenExecute(() -> {
			Listener player = new Listener(helper);
			check(helper, !request(helper, Items.STICK, 802, player), "the loop was ordered");
			check(helper, player.told.equals(List.of("request_loop")) && workshop.orders.isEmpty(), "told " + player.told + ", ordered " + workshop.orders);
		}).thenSucceed();
	}

	/** Four at the near provider and five at the far one: an order of six takes all four and two more. */
	@GameTest(maxTicks = 300)
	public void twoProvidersShareAnOrder(GameTestHelper helper) {
		twoProviders(helper, 5, 4);
		helper.startSequence().thenWaitUntil(() -> bothRouted(helper))
				.thenExecute(() -> check(helper, request(helper, Items.IRON_INGOT, 6, null), "refused"))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 6))
				.thenExecute(() -> {
					holds(helper, NEAR_STOCK, Items.IRON_INGOT, 0);
					holds(helper, STOCK, Items.IRON_INGOT, 3);
				}).thenSucceed();
	}

	@GameTest(maxTicks = 300)
	public void nearestProviderIsUsedFirst(GameTestHelper helper) {
		twoProviders(helper, 10, 10);
		helper.startSequence().thenWaitUntil(() -> bothRouted(helper))
				.thenExecute(() -> check(helper, request(helper, Items.IRON_INGOT, 4, null), "refused"))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 4))
				.thenExecute(() -> {
					holds(helper, NEAR_STOCK, Items.IRON_INGOT, 6);
					holds(helper, STOCK, Items.IRON_INGOT, 10);
				}).thenSucceed();
	}

	/** Fifteen of twenty are ordered and still in the chest: only five are left to promise. */
	@GameTest(maxTicks = 100)
	public void reservedItemsAreNotPromisedTwice(GameTestHelper helper) {
		line(helper);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		helper.startSequence().thenWaitUntil(() -> route(helper, REQUEST, PROVIDER)).thenExecute(() -> {
			Listener player = new Listener(helper);
			check(helper, request(helper, Items.IRON_INGOT, 15, player), "15 refused");
			holds(helper, STOCK, Items.IRON_INGOT, 20);
			offers(helper, PROVIDER, Map.of(Items.IRON_INGOT, 5));
			check(helper, !request(helper, Items.IRON_INGOT, 10, player), "10 more were promised");
			check(helper, player.told.getLast().equals("request_missing 5 Iron Ingot"), "told " + player.told);
			check(helper, request(helper, Items.IRON_INGOT, 5, player), "the last 5 refused");
			offers(helper, PROVIDER, Map.of());
		}).thenSucceed();
	}

	/** The first slot is never touched, whatever it holds: another chest with nothing there offers everything. */
	@GameTest(maxTicks = 400)
	public void providerLeavesTheFirstSlot(GameTestHelper helper) {
		line(helper);
		helper.setBlock(SECOND_STOCK, Blocks.CHEST);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 10));
		chest(helper, STOCK).setItem(3, new ItemStack(Items.IRON_INGOT, 10));
		chest(helper, SECOND_STOCK).setItem(3, new ItemStack(Items.GOLD_INGOT, 7));
		chest(helper, SECOND_STOCK).setItem(4, new ItemStack(Items.GOLD_INGOT, 8));
		provider(helper).setMode(ExtractionMode.LEAVE_FIRST);
		helper.startSequence().thenWaitUntil(() -> route(helper, PROVIDER, REQUEST)).thenExecute(() -> {
			offers(helper, PROVIDER, Map.of(Items.IRON_INGOT, 10, Items.GOLD_INGOT, 15));
			check(helper, request(helper, Items.IRON_INGOT, 10, null), "refused");
		}).thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 10)).thenExecute(() -> {
			check(helper, chest(helper, STOCK).getItem(0).getCount() == 10, "slot 0 keeps " + chest(helper, STOCK).getItem(0));
			check(helper, chest(helper, STOCK).getItem(3).isEmpty(), "slot 3 keeps " + chest(helper, STOCK).getItem(3));
		}).thenSucceed();
	}

	/** Stacks of 10, 1 and 5: nine and four are offered, and one of each is left. */
	@GameTest(maxTicks = 400)
	public void providerLeavesOneItemPerStack(GameTestHelper helper) {
		line(helper);
		int[] counts = {10, 1, 5};
		for (int slot = 0; slot < counts.length; slot++) {
			chest(helper, STOCK).setItem(slot, new ItemStack(Items.IRON_INGOT, counts[slot]));
		}
		provider(helper).setMode(ExtractionMode.LEAVE_ONE);
		helper.startSequence().thenWaitUntil(() -> route(helper, PROVIDER, REQUEST)).thenExecute(() -> {
			offers(helper, PROVIDER, Map.of(Items.IRON_INGOT, 13));
			check(helper, request(helper, Items.IRON_INGOT, 13, null), "refused");
		}).thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 13)).thenExecute(() -> {
			for (int slot = 0; slot < counts.length; slot++) {
				check(helper, chest(helper, STOCK).getItem(slot).getCount() == 1, "slot " + slot + " keeps " + chest(helper, STOCK).getItem(slot));
			}
		}).thenSucceed();
	}

	@GameTest
	public void excludeFilterHidesTheItem(GameTestHelper helper) {
		ProviderLogic provider = filtered(helper);
		provider.setFlag(true);
		offers(helper, PROVIDER, Map.of(Items.GOLD_INGOT, 4));
		provider.items().set(0, null, 0);
		offers(helper, PROVIDER, Map.of(Items.IRON_INGOT, 3, Items.GOLD_INGOT, 4));
		helper.succeed();
	}

	@GameTest
	public void includeFilterOffersOnlyTheItem(GameTestHelper helper) {
		filtered(helper);
		offers(helper, PROVIDER, Map.of(Items.IRON_INGOT, 3));
		helper.succeed();
	}

	/** The filter, its switch and the mode come back; an unknown mode is the normal one. */
	@GameTest
	public void providerSettingsSurviveSaveAndLoad(GameTestHelper helper) {
		ProviderLogic provider = filtered(helper);
		provider.setFlag(true);
		provider.setMode(ExtractionMode.LEAVE_FIRST_AND_LAST);
		CompoundTag saved = saved(helper, PROVIDER);
		ProviderLogic loaded = loaded(helper, PROVIDER, saved).logic(ProviderLogic.class);
		check(helper, loaded.flag() && loaded.mode() == ExtractionMode.LEAVE_FIRST_AND_LAST, "loaded " + loaded.flag() + ", " + loaded.mode());
		check(helper, List.copyOf(loaded.items().keys()).equals(List.of(key(Items.IRON_INGOT))), "loaded " + loaded.items().keys());

		saved.getCompoundOrEmpty("logic").putString("mode", "LEAVE_TWO");
		loaded = loaded(helper, PROVIDER, saved).logic(ProviderLogic.class);
		check(helper, loaded.mode() == ExtractionMode.NORMAL && loaded.flag(), "an unknown mode loaded as " + loaded.mode());
		helper.succeed();
	}

	/** Saved and loaded with two of five sent, the provider sends the other three: five arrive, none twice. */
	@GameTest(maxTicks = 400)
	public void providerOrdersSurviveSaveAndLoad(GameTestHelper helper) {
		line(helper);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		helper.startSequence().thenWaitUntil(() -> route(helper, PROVIDER, REQUEST))
				.thenExecute(() -> check(helper, request(helper, Items.IRON_INGOT, 5, null), "refused"))
				.thenWaitUntil(() -> holds(helper, STOCK, Items.IRON_INGOT, 18))
				.thenExecute(() -> {
					LogisticsPipeBlockEntity loaded = loaded(helper, PROVIDER, saved(helper, PROVIDER));
					helper.getLevel().removeBlockEntity(loaded.getBlockPos());
					helper.getLevel().setBlockEntity(loaded);
					offers(helper, PROVIDER, Map.of(Items.IRON_INGOT, 15));
				})
				.thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 5)).thenIdle(40)
				.thenExecute(() -> {
					holds(helper, TARGET, Items.IRON_INGOT, 5);
					holds(helper, STOCK, Items.IRON_INGOT, 15);
				}).thenSucceed();
	}

	/** Orders with no item, no destination or a count of 0 are left out of a load; the others stay, in order. */
	@GameTest
	public void unreadableOrdersAreLeftOut(GameTestHelper helper) {
		ProviderLogic provider = filtered(helper);
		for (int count = 1; count <= 5; count++) {
			provider.order(key(Items.IRON_INGOT), count, UUID.randomUUID());
		}
		CompoundTag saved = saved(helper, PROVIDER);
		var orders = saved.getCompoundOrEmpty("logic").getListOrEmpty("orders");
		check(helper, orders.size() == 5, "saved " + orders);
		orders.getCompoundOrEmpty(0).remove("item");
		orders.getCompoundOrEmpty(2).putInt("count", 0);
		orders.getCompoundOrEmpty(3).remove("destination");
		var kept = saved(helper, loaded(helper, PROVIDER, saved)).getCompoundOrEmpty("logic").getListOrEmpty("orders");
		check(helper, kept.size() == 2 && kept.get(0).equals(orders.get(1)) && kept.get(1).equals(orders.get(4)), "kept " + kept);
		helper.succeed();
	}

	/** Two chests and an order of five: two, two and one leave, six ticks apart, each from the side of its chest. */
	@GameTest(maxTicks = 100)
	public void providerSendsOneItemPerInventoryEverySixTicks(GameTestHelper helper) {
		line(helper);
		helper.setBlock(SECOND_STOCK, Blocks.CHEST);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 10));
		chest(helper, SECOND_STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 10));
		List<Long> times = new ArrayList<>();
		List<Integer> left = new ArrayList<>(List.of(20));
		helper.startSequence().thenWaitUntil(() -> route(helper, PROVIDER, REQUEST))
				.thenExecute(() -> check(helper, request(helper, Items.IRON_INGOT, 5, null), "refused"))
				.thenExecuteFor(30, () -> {
					int now = chest(helper, STOCK).countItem(Items.IRON_INGOT) + chest(helper, SECOND_STOCK).countItem(Items.IRON_INGOT);
					if (now != left.getLast()) {
						if (times.isEmpty()) {
							var queue = saved(helper, PROVIDER).getListOrEmpty("queue");
							List<String> from = queue.stream().map(entry -> ((CompoundTag) entry).getStringOr("from", "")).toList();
							check(helper, from.equals(List.of("up", "west")), "sent from " + from);
						}
						left.add(now);
						times.add(helper.getLevel().getGameTime());
					}
				})
				.thenExecute(() -> {
					check(helper, left.equals(List.of(20, 18, 16, 15)), "left " + left);
					check(helper, times.get(1) - times.get(0) == 6 && times.get(2) - times.get(1) == 6, "sent at " + times);
				}).thenSucceed();
	}

	/** An order whose item is gone from the chest is given up, and the next one is served. */
	@GameTest(maxTicks = 300)
	public void orderNothingCanServeIsGivenUp(GameTestHelper helper) {
		line(helper);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 5));
		chest(helper, STOCK).setItem(1, new ItemStack(Items.GOLD_INGOT, 2));
		helper.startSequence().thenWaitUntil(() -> route(helper, PROVIDER, REQUEST)).thenExecute(() -> {
			check(helper, request(helper, Items.IRON_INGOT, 5, null) && request(helper, Items.GOLD_INGOT, 2, null), "refused");
			chest(helper, STOCK).setItem(0, ItemStack.EMPTY);
		}).thenWaitUntil(() -> holds(helper, TARGET, Items.GOLD_INGOT, 2)).thenExecute(() -> {
			chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 5));
			offers(helper, PROVIDER, Map.of(Items.IRON_INGOT, 5));
		}).thenSucceed();
	}

	/** The wrench opens the provider's menu; its buttons flip the filter and go round the five modes. */
	@GameTest
	public void stockMenuButtonsFlipTheSettings(GameTestHelper helper) {
		line(helper);
		ProviderLogic provider = provider(helper);
		helper.startSequence().thenWaitUntil(() -> check(helper, pipe(helper, PROVIDER).host().joined(), "in no network")).thenExecute(() -> {
			ServerPlayer player = helper.makeMockServerPlayerInLevel();
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
			helper.useBlock(PROVIDER, player);
			check(helper, player.containerMenu instanceof StockMenu, "the wrench opened " + player.containerMenu);
			StockMenu menu = (StockMenu) player.containerMenu;
			check(helper, menu.variant() == StockMenu.Variant.PROVIDER && menu.moduleSlot() == StockMenu.NO_MODULE, "opened as " + menu.variant());
			check(helper, menu.clickMenuButton(player, StockMenu.BUTTON_FLAG) && provider.flag() && menu.flag(), "the filter stayed");
			menu.clickMenuButton(player, StockMenu.BUTTON_FLAG);
			check(helper, !provider.flag(), "the filter did not flip back");
			for (int click = 1; click <= 5; click++) {
				menu.clickMenuButton(player, StockMenu.BUTTON_MODE);
				check(helper, provider.mode().ordinal() == click % 5 && menu.mode() == provider.mode(), "click " + click + " gave " + provider.mode());
			}
			check(helper, !menu.clickMenuButton(player, 2), "there is a third button");
			player.closeContainer();

			StockMenu supplier = StockMenu.server(LogisticsRequesting.PROVIDER_MENU, 1, player.getInventory(),
					new StockMenu.Opening(helper.absolutePos(PROVIDER), 3, StockMenu.Variant.SUPPLIER), provider);
			check(helper, !supplier.clickMenuButton(player, StockMenu.BUTTON_MODE) && provider.mode() == ExtractionMode.NORMAL, "a supplier has modes");
			check(helper, supplier.clickMenuButton(player, StockMenu.BUTTON_FLAG) && provider.flag(), "a supplier has no switch");
		}).thenSucceed();
	}

	/** The client's menu shows the flag and the mode the server sends, after the nine counts; its slots hold the variant's limit. */
	@GameTest
	public void clientStockMenuShowsWhatTheServerSends(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		StockMenu menu = StockMenu.client(LogisticsRequesting.PROVIDER_MENU, 1, player.getInventory(),
				new StockMenu.Opening(helper.absolutePos(PROVIDER), 3, StockMenu.Variant.PROVIDER));
		check(helper, menu.moduleSlot() == 3 && !menu.flag() && menu.mode() == ExtractionMode.NORMAL, "it starts with other settings");
		menu.setData(9, 1);
		check(helper, menu.flag() && menu.mode() == ExtractionMode.NORMAL, "the flag is " + menu.flag());
		for (ExtractionMode mode : ExtractionMode.values()) {
			menu.setData(10, mode.ordinal());
			check(helper, menu.mode() == mode, mode + " arrived as " + menu.mode());
		}
		int[] limits = {1, 127, 127};
		for (StockMenu.Variant variant : StockMenu.Variant.values()) {
			GhostContainer items = variant.newItems();
			check(helper, items.size() == 9 && items.limit() == limits[variant.ordinal()], variant + " holds up to " + items.limit());
		}
		helper.succeed();
	}

	/** Near the pipe the order goes through; from far away, by a spectator, for no item or for no pipe, nothing happens. */
	@GameTest(maxTicks = 100)
	public void orderFromFarAwayIsIgnored(GameTestHelper helper) {
		line(helper);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		helper.startSequence().thenWaitUntil(() -> route(helper, REQUEST, PROVIDER)).thenExecute(() -> {
			BlockPos at = helper.absolutePos(REQUEST);
			ItemStack iron = new ItemStack(Items.IRON_INGOT);
			Listener player = new Listener(helper);
			open(helper, player, REQUEST);
			player.setPos(Vec3.atCenterOf(at.above(20)));
			OrderPayloads.receiveOrder(player, new OrderPayloads.Order(at, iron, 5));
			List<CustomPacketPayload> sent = sent(() -> OrderPayloads.receiveListRequest(player, new OrderPayloads.ListRequest(at)));
			check(helper, sent.isEmpty(), "the list was sent far away");
			player.setPos(Vec3.atCenterOf(at.above()));
			OrderPayloads.receiveOrder(player, new OrderPayloads.Order(at, ItemStack.EMPTY, 5));
			open(helper, player, TARGET);
			OrderPayloads.receiveOrder(player, new OrderPayloads.Order(helper.absolutePos(TARGET), iron, 5));
			open(helper, player, REQUEST);
			player.spectates = true;
			OrderPayloads.receiveOrder(player, new OrderPayloads.Order(at, iron, 5));
			player.spectates = false;
			check(helper, player.told.isEmpty(), "told " + player.told);
			offers(helper, PROVIDER, Map.of(Items.IRON_INGOT, 20));
			OrderPayloads.receiveOrder(player, new OrderPayloads.Order(at, iron, 5));
			check(helper, player.told.equals(List.of("request_done")), "told " + player.told);
			offers(helper, PROVIDER, Map.of(Items.IRON_INGOT, 15));
		}).thenSucceed();
	}

	/** A dead player lists nothing, orders nothing and sees no history; alive again, all three are answered. */
	@GameTest(maxTicks = 100)
	public void deadPlayerIsIgnored(GameTestHelper helper) {
		line(helper);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		helper.startSequence().thenWaitUntil(() -> route(helper, REQUEST, PROVIDER)).thenExecute(() -> {
			Listener player = new Listener(helper);
			open(helper, player, REQUEST);
			float health = player.getHealth();
			player.setHealth(0);
			check(helper, askAll(helper, player, REQUEST).isEmpty(), "a dead player was answered");
			check(helper, player.told.isEmpty(), "told " + player.told);
			offers(helper, PROVIDER, Map.of(Items.IRON_INGOT, 20));
			player.setHealth(health);
			check(helper, askAll(helper, player, REQUEST).size() == 2 && player.told.equals(List.of("request_done")), "alive, told " + player.told);
		}).thenSucceed();
	}

	/** A request pipe that has not ticked yet, so in no network, answers nothing; once it joined, it does. */
	@GameTest
	public void pipeOutOfTheNetworkIsIgnored(GameTestHelper helper) {
		helper.setBlock(REQUEST, LogisticsBlocks.block(LogisticsPipeKind.REQUEST));
		Listener player = new Listener(helper);
		open(helper, player, REQUEST);
		check(helper, !pipe(helper, REQUEST).host().joined(), "the pipe joined as it was placed");
		check(helper, askAll(helper, player, REQUEST).isEmpty() && player.told.isEmpty(), "answered, told " + player.told);
		helper.startSequence().thenWaitUntil(() -> check(helper, pipe(helper, REQUEST).host().joined(), "in no network")).thenExecute(() -> {
			check(helper, askAll(helper, player, REQUEST).size() == 2, "a pipe of the network does not answer");
			check(helper, player.told.equals(List.of("request_missing 1 Iron Ingot")), "told " + player.told);
		}).thenSucceed();
	}

	/** A pipe of another kind has no history to answer with, though it lists what it can ask for. */
	@GameTest
	public void historyOfAnotherKindOfPipeIsIgnored(GameTestHelper helper) {
		helper.setBlock(REQUEST, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		helper.startSequence().thenWaitUntil(() -> check(helper, pipe(helper, REQUEST).host().joined(), "in no network")).thenExecute(() -> {
			Listener player = new Listener(helper);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(LogisticsItems.REMOTE_ORDERER));
			open(helper, player, REQUEST);
			List<CustomPacketPayload> sent = askAll(helper, player, REQUEST);
			check(helper, sent.size() == 1 && sent.getFirst() instanceof OrderPayloads.ListReply, "sent " + sent);
		}).thenSucceed();
	}

	/** Beside the pipe but with no screen opened, and again once the player has left: nothing is answered or ordered. */
	@GameTest(maxTicks = 100)
	public void orderWithoutAnOpenScreenIsIgnored(GameTestHelper helper) {
		line(helper);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		helper.startSequence().thenWaitUntil(() -> route(helper, REQUEST, PROVIDER)).thenExecute(() -> {
			Listener player = new Listener(helper);
			check(helper, askAll(helper, player, REQUEST).isEmpty() && player.told.isEmpty(), "answered, told " + player.told);
			offers(helper, PROVIDER, Map.of(Items.IRON_INGOT, 20));
			open(helper, player, REQUEST);
			check(helper, askAll(helper, player, REQUEST).size() == 2 && player.told.equals(List.of("request_done")), "opened, told " + player.told);

			ServerPlayer leaving = helper.makeMockServerPlayerInLevel();
			leaving.setPos(Vec3.atCenterOf(helper.absolutePos(REQUEST).above()));
			open(helper, leaving, REQUEST);
			check(helper, askAll(helper, leaving, REQUEST).size() == 2, "opened for a player of the level, not answered");
			ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(leaving.connection, helper.getLevel().getServer());
			check(helper, askAll(helper, leaving, REQUEST).isEmpty(), "a player who left was answered");
			offers(helper, PROVIDER, Map.of(Items.IRON_INGOT, 18));
			helper.getLevel().getServer().getPlayerList().remove(leaving);
		}).thenSucceed();
	}

	/** Two request pipes in reach: only the one whose screen was opened last answers. */
	@GameTest(maxTicks = 100)
	public void orderAtAnotherPipeIsIgnored(GameTestHelper helper) {
		line(helper);
		helper.setBlock(NEAR, LogisticsBlocks.block(LogisticsPipeKind.REQUEST));
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		helper.startSequence().thenWaitUntil(() -> {
			route(helper, REQUEST, PROVIDER);
			route(helper, NEAR, PROVIDER);
		}).thenExecute(() -> {
			Listener player = new Listener(helper);
			open(helper, player, REQUEST);
			check(helper, askAll(helper, player, NEAR).isEmpty() && player.told.isEmpty(), "the other pipe answered, told " + player.told);
			offers(helper, PROVIDER, Map.of(Items.IRON_INGOT, 20));
			open(helper, player, NEAR);
			check(helper, askAll(helper, player, NEAR).size() == 2 && player.told.equals(List.of("request_done")), "opened, told " + player.told);
			check(helper, askAll(helper, player, REQUEST).isEmpty() && player.told.size() == 1, "the first pipe still answers, told " + player.told);
		}).thenSucceed();
	}

	/**
	 * A basic pipe answers only while the orderer is in a hand, either one; a request pipe answers
	 * empty hands too, until it is a basic pipe.
	 */
	@GameTest(maxTicks = 100)
	public void orderWithoutTheOrdererIsIgnored(GameTestHelper helper) {
		line(helper);
		helper.setBlock(NEAR, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		Listener wrencher = new Listener(helper);
		helper.startSequence().thenWaitUntil(() -> {
			route(helper, REQUEST, PROVIDER);
			route(helper, NEAR, PROVIDER);
		}).thenExecute(() -> {
			for (InteractionHand hand : InteractionHand.values()) {
				Listener player = new Listener(helper);
				player.setItemInHand(hand, new ItemStack(LogisticsItems.REMOTE_ORDERER));
				open(helper, player, NEAR);
				check(helper, askAll(helper, player, NEAR).size() == 1 && player.told.equals(List.of("request_done")), hand + " told " + player.told);
				player.setItemInHand(hand, ItemStack.EMPTY);
				check(helper, askAll(helper, player, NEAR).isEmpty() && player.told.size() == 1, hand + " emptied, told " + player.told);
			}
			offers(helper, PROVIDER, Map.of(Items.IRON_INGOT, 18));
			open(helper, wrencher, REQUEST);
			check(helper, askAll(helper, wrencher, REQUEST).size() == 2 && wrencher.told.equals(List.of("request_done")), "empty hands, told " + wrencher.told);
			helper.setBlock(REQUEST, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		}).thenWaitUntil(() -> route(helper, REQUEST, PROVIDER)).thenExecute(() ->
				check(helper, askAll(helper, wrencher, REQUEST).isEmpty() && wrencher.told.size() == 1, "now a basic pipe, told " + wrencher.told)
		).thenSucceed();
	}

	/** Of twelve orders in one tick ten are served, and no list is sent; opening the screen again changes nothing, four ticks give one more. */
	@GameTest(maxTicks = 100)
	public void ordersBeyondTheBudgetAreDropped(GameTestHelper helper) {
		line(helper);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		Listener player = new Listener(helper);
		Runnable twelveOrders = () -> {
			for (int order = 0; order < 12; order++) {
				OrderPayloads.receiveOrder(player, new OrderPayloads.Order(helper.absolutePos(REQUEST), new ItemStack(Items.IRON_INGOT), 1));
			}
		};
		helper.startSequence().thenWaitUntil(() -> route(helper, REQUEST, PROVIDER)).thenExecute(() -> {
			open(helper, player, REQUEST);
			twelveOrders.run();
			check(helper, player.told.equals(Collections.nCopies(10, "request_done")), "told " + player.told);
			offers(helper, PROVIDER, Map.of(Items.IRON_INGOT, 10));
			open(helper, player, REQUEST);
			check(helper, askAll(helper, player, REQUEST).isEmpty() && player.told.size() == 10, "opened again, told " + player.told);
		}).thenIdle(4).thenExecute(() -> {
			twelveOrders.run();
			check(helper, player.told.equals(Collections.nCopies(11, "request_done")), "four ticks later told " + player.told);
		}).thenSucceed();
	}

	/** Fewer than one is one, more than 9999 is 9999. */
	@GameTest(maxTicks = 100)
	public void orderCountIsClamped(GameTestHelper helper) {
		line(helper);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		helper.startSequence().thenWaitUntil(() -> route(helper, REQUEST, PROVIDER)).thenExecute(() -> {
			BlockPos at = helper.absolutePos(REQUEST);
			Listener player = new Listener(helper);
			open(helper, player, REQUEST);
			OrderPayloads.receiveOrder(player, new OrderPayloads.Order(at, new ItemStack(Items.IRON_INGOT), -5));
			offers(helper, PROVIDER, Map.of(Items.IRON_INGOT, 19));
			OrderPayloads.receiveOrder(player, new OrderPayloads.Order(at, new ItemStack(Items.IRON_INGOT), Integer.MAX_VALUE));
			check(helper, player.told.equals(List.of("request_done", "request_missing 9980 Iron Ingot")), "told " + player.told);
		}).thenSucceed();
	}

	/** Two providers and a crafter: the counts are summed, and what can be made is marked, in stock or not. */
	@GameTest(maxTicks = 100)
	public void listReplyCountsEveryProvider(GameTestHelper helper) {
		twoProviders(helper, 20, 4);
		chest(helper, STOCK).setItem(1, new ItemStack(Items.STICK, 2));
		BlockPos crafter = REQUEST.above();
		workshop(helper, crafter, CraftTemplate.Input.empty(), Items.STICK, 1);
		BlockPos other = REQUEST.below();
		workshop(helper, other, CraftTemplate.Input.empty(), Items.TORCH, 1);
		helper.startSequence().thenWaitUntil(() -> {
			bothRouted(helper);
			route(helper, REQUEST, crafter);
			route(helper, REQUEST, other);
		}).thenExecute(() -> {
			BlockPos at = helper.absolutePos(REQUEST);
			Listener player = new Listener(helper);
			open(helper, player, REQUEST);
			List<CustomPacketPayload> sent = sent(() -> OrderPayloads.receiveListRequest(player, new OrderPayloads.ListRequest(at)));
			check(helper, sent.size() == 1 && sent.getFirst() instanceof OrderPayloads.ListReply, "sent " + sent);
			OrderPayloads.ListReply reply = (OrderPayloads.ListReply) sent.getFirst();
			List<OrderList.Entry<ItemKey>> entries = new ArrayList<>(reply.entries());
			entries.sort((a, b) -> ItemKey.ORDER.compare(a.item(), b.item()));
			check(helper, reply.pos().equals(at) && entries.equals(List.of(new OrderList.Entry<>(key(Items.IRON_INGOT), 24, false),
					new OrderList.Entry<>(key(Items.STICK), 2, true), new OrderList.Entry<>(key(Items.TORCH), 0, true))), "replied " + entries);
		}).thenSucceed();
	}

	/** The orderer opens the order screen of any pipe; only a request pipe's has a history, with the orderer and with the wrench. */
	@GameTest
	public void remoteOrdererOpensTheOrderScreenOnABasicPipe(GameTestHelper helper) {
		line(helper);
		BlockPos basic = new BlockPos(3, 2, 6);
		helper.setBlock(basic, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		helper.startSequence().thenWaitUntil(() -> {
			for (BlockPos pos : List.of(basic, PROVIDER, REQUEST)) {
				check(helper, pipe(helper, pos).host().joined(), pos + " is in no network");
			}
		}).thenExecute(() -> {
			ServerPlayer player = helper.makeMockServerPlayerInLevel();
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(LogisticsItems.REMOTE_ORDERER));
			for (BlockPos pos : List.of(basic, PROVIDER, REQUEST)) {
				List<CustomPacketPayload> sent = sent(() -> helper.useBlock(pos, player));
				check(helper, sent.equals(List.of(new OrderPayloads.OpenOrder(helper.absolutePos(pos), pos.equals(REQUEST)))), "at " + pos + " sent " + sent);
			}
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
			List<CustomPacketPayload> sent = sent(() -> helper.useBlock(REQUEST, player));
			check(helper, sent.equals(List.of(new OrderPayloads.OpenOrder(helper.absolutePos(REQUEST), true))), "the wrench sent " + sent);
		}).thenSucceed();
	}

	/** In any 1200 ticks one sample more is taken, with what the network has then; another kind of pipe answers nothing. */
	@GameTest(maxTicks = 1400)
	public void historyHasOneSampleAfterTwelveHundredTicks(GameTestHelper helper) {
		line(helper);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 20));
		int[] before = new int[1];
		helper.startSequence().thenWaitUntil(() -> route(helper, REQUEST, PROVIDER))
				.thenExecute(() -> before[0] = history(helper, REQUEST).getFirst().size())
				.thenIdle(1200)
				.thenExecute(() -> {
					List<Integer> counts = history(helper, REQUEST).getFirst();
					check(helper, counts.size() == before[0] + 1 && counts.getLast() == 20, "from " + before[0] + " samples to " + counts);
					check(helper, history(helper, PROVIDER).isEmpty(), "the provider has a history");
				}).thenSucceed();
	}

	/** Each payload comes out of its codec as it went in, an empty stack included. */
	@GameTest
	public void payloadsSurviveTheirCodecs(GameTestHelper helper) {
		BlockPos pos = helper.absolutePos(REQUEST);
		ItemKey iron = key(Items.IRON_INGOT);
		same(helper, OrderPayloads.OpenOrder.CODEC, new OrderPayloads.OpenOrder(pos, true));
		same(helper, OrderPayloads.ListRequest.CODEC, new OrderPayloads.ListRequest(pos));
		same(helper, OrderPayloads.ListReply.CODEC, new OrderPayloads.ListReply(pos,
				List.of(new OrderList.Entry<>(iron, 70_000, false), new OrderList.Entry<>(key(Items.STICK), 0, true))));
		same(helper, OrderPayloads.HistoryReply.CODEC, new OrderPayloads.HistoryReply(pos, iron, Collections.nCopies(20, 70_000)));
		same(helper, StockMenu.Opening.STREAM_CODEC, new StockMenu.Opening(pos, StockMenu.NO_MODULE, StockMenu.Variant.LIQUID_SUPPLIER));
		for (ItemStack stack : List.of(ItemStack.EMPTY, new ItemStack(Items.IRON_INGOT))) {
			OrderPayloads.Order order = sentAndRead(helper, OrderPayloads.Order.CODEC, new OrderPayloads.Order(pos, stack, -3));
			check(helper, order.pos().equals(pos) && ItemStack.matches(order.stack(), stack) && order.count() == -3, "read " + order);
			OrderPayloads.HistoryRequest request = sentAndRead(helper, OrderPayloads.HistoryRequest.CODEC, new OrderPayloads.HistoryRequest(pos, stack));
			check(helper, request.pos().equals(pos) && ItemStack.matches(request.stack(), stack), "read " + request);
		}
		helper.succeed();
	}

	private static <T> void same(GameTestHelper helper, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, T value) {
		T read = sentAndRead(helper, codec, value);
		check(helper, read.equals(value), "wrote " + value + ", read " + read);
	}

	private static <T> T sentAndRead(GameTestHelper helper, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, T value) {
		RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
		codec.encode(buffer, value);
		T read = codec.decode(buffer);
		check(helper, buffer.readableBytes() == 0, buffer.readableBytes() + " bytes left of " + value);
		return read;
	}

	/** The counts of iron a pipe answers a history request with, one list for each answer. */
	private static List<List<Integer>> history(GameTestHelper helper, BlockPos pos) {
		Listener player = new Listener(helper, pos);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(LogisticsItems.REMOTE_ORDERER));
		open(helper, player, pos);
		return sent(() -> OrderPayloads.receiveHistoryRequest(player,
				new OrderPayloads.HistoryRequest(helper.absolutePos(pos), new ItemStack(Items.IRON_INGOT))))
				.stream().map(payload -> ((OrderPayloads.HistoryReply) payload).counts()).toList();
	}

	/** Asks a pipe for the list, for one iron ingot and for the history of iron; what the server sent back. */
	private static List<CustomPacketPayload> askAll(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		BlockPos at = helper.absolutePos(pos);
		ItemStack iron = new ItemStack(Items.IRON_INGOT);
		return sent(() -> {
			OrderPayloads.receiveListRequest(player, new OrderPayloads.ListRequest(at));
			OrderPayloads.receiveOrder(player, new OrderPayloads.Order(at, iron, 1));
			OrderPayloads.receiveHistoryRequest(player, new OrderPayloads.HistoryRequest(at, iron));
		});
	}

	/** Opens the order screen of a pipe for a player; a {@link Listener} has no connection to be told through. */
	private static void open(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		sent(() -> OrderPayloads.open(player, helper.absolutePos(pos), true));
	}

	/** What the server sends to players while {@code action} runs. */
	private static List<CustomPacketPayload> sent(Runnable action) {
		List<CustomPacketPayload> sent = new ArrayList<>();
		BiConsumer<ServerPlayer, CustomPacketPayload> before = OrderPayloads.setSenderForTest((player, payload) -> sent.add(payload));
		try {
			action.run();
		} finally {
			OrderPayloads.setSenderForTest(before);
		}
		return sent;
	}

	/** A player, out of the level but beside a pipe, who notes the messages it gets: the last part of the key, and the list in it. */
	private static final class Listener extends ServerPlayer {
		private final List<String> told = new ArrayList<>();
		private boolean spectates;

		Listener(GameTestHelper helper) {
			this(helper, REQUEST);
		}

		Listener(GameTestHelper helper, BlockPos pipe) {
			super(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "listener"), ClientInformation.createDefault());
			setPos(Vec3.atCenterOf(helper.absolutePos(pipe).above()));
		}

		@Override
		public boolean isSpectator() {
			return spectates;
		}

		@Override
		public void sendSystemMessage(Component message) {
			TranslatableContents contents = (TranslatableContents) message.getContents();
			String text = contents.getKey().substring(contents.getKey().lastIndexOf('.') + 1);
			for (Object value : contents.getArgs()) {
				text += " " + ((Component) value).getString();
			}
			told.add(text);
		}
	}

	/** A pipe that makes one item and notes its orders. */
	private static final class Workshop extends PipeLogic implements RequestService.Crafts {
		private final CraftTemplate<ItemKey> template;
		private final List<String> orders = new ArrayList<>();
		private int spare;

		Workshop(PipeHost host, CraftTemplate<ItemKey> template) {
			super(host);
			this.template = template;
		}

		@Override
		public CraftTemplate<ItemKey> template() {
			return template;
		}

		@Override
		public int extras(ItemKey item) {
			return item.equals(template.result()) ? spare : 0;
		}

		@Override
		public void orderCraft(ItemKey item, int count, UUID destination) {
			orders.add("craft " + count + " " + destination);
		}

		@Override
		public void orderExtra(ItemKey item, int count, UUID destination) {
			orders.add("spare " + count + " " + destination);
			spare -= count;
		}

		@Override
		public void addExtras(ItemKey item, int count) {
			orders.add("left over " + count);
			spare += count;
		}
	}

	private static Workshop workshop(GameTestHelper helper, CraftTemplate.Input<ItemKey> input, Item result, int count) {
		return workshop(helper, NEAR, input, result, count);
	}

	/** Places a pipe that makes {@code result}, in crafts of {@code count}, out of one input. */
	private static Workshop workshop(GameTestHelper helper, BlockPos pos, CraftTemplate.Input<ItemKey> input, Item result, int count) {
		List<CraftTemplate.Input<ItemKey>> inputs = new ArrayList<>(Collections.nCopies(CraftTemplate.INPUTS, CraftTemplate.Input.empty()));
		inputs.set(0, input);
		helper.setBlock(pos, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		LogisticsPipeBlockEntity pipe = pipe(helper, pos);
		Workshop workshop = new Workshop(pipe.host(), new CraftTemplate<>(inputs, key(result), count, null));
		pipe.setLogicForTest(workshop);
		return workshop;
	}

	/** The provider with its chest, plain pipes, and the request pipe with its chest. */
	private static void line(GameTestHelper helper) {
		helper.setBlock(STOCK, Blocks.CHEST);
		helper.setBlock(TARGET, Blocks.CHEST);
		for (BlockPos pos = PROVIDER.east(); !pos.equals(REQUEST); pos = pos.east()) {
			helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		}
		helper.setBlock(PROVIDER, LogisticsBlocks.block(LogisticsPipeKind.PROVIDER));
		helper.setBlock(REQUEST, LogisticsBlocks.block(LogisticsPipeKind.REQUEST));
	}

	/** A {@link #line} with a second provider nearer to the request pipe, each with that much iron. */
	private static void twoProviders(GameTestHelper helper, int far, int near) {
		line(helper);
		helper.setBlock(NEAR_STOCK, Blocks.CHEST);
		helper.setBlock(NEAR, LogisticsBlocks.block(LogisticsPipeKind.PROVIDER));
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, far));
		chest(helper, NEAR_STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, near));
	}

	private static void bothRouted(GameTestHelper helper) {
		route(helper, REQUEST, PROVIDER);
		route(helper, PROVIDER, REQUEST);
		route(helper, NEAR, REQUEST);
	}

	/** A provider with 3 iron and 4 gold ingots in its chest, and iron in its filter. */
	private static ProviderLogic filtered(GameTestHelper helper) {
		line(helper);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 3));
		chest(helper, STOCK).setItem(1, new ItemStack(Items.GOLD_INGOT, 4));
		ProviderLogic provider = provider(helper);
		provider.items().set(0, key(Items.IRON_INGOT), 1);
		return provider;
	}

	private static ProviderLogic provider(GameTestHelper helper) {
		return pipe(helper, PROVIDER).logic(ProviderLogic.class);
	}

	private static ItemKey key(Item item) {
		return ItemKey.of(new ItemStack(item));
	}

	/** The request pipe asks for an item. */
	private static boolean request(GameTestHelper helper, Item item, int count, ServerPlayer player) {
		return RequestService.request(helper.getLevel(), pipe(helper, REQUEST).routerId(), key(item), count, player);
	}

	private static void offers(GameTestHelper helper, BlockPos pos, Map<Item, Integer> expected) {
		Map<ItemKey, Integer> offered = pipe(helper, pos).logic(ProviderLogic.class).available();
		check(helper, offered.size() == expected.size() && expected.entrySet().stream()
				.allMatch(entry -> entry.getValue().equals(offered.get(key(entry.getKey())))), "offered " + offered + ", not " + expected);
	}

	private static void holds(GameTestHelper helper, BlockPos pos, Item item, int count) {
		int there = chest(helper, pos).countItem(item);
		check(helper, there == count, there + " of " + item + " in the chest at " + pos + ", not " + count);
	}

	private static void route(GameTestHelper helper, BlockPos from, BlockPos to) {
		for (BlockPos pos : List.of(from, to)) {
			check(helper, pipe(helper, pos).host().joined(), "the pipe at " + pos + " is in no network");
		}
		check(helper, pipe(helper, from).net().reachable(pipe(helper, from).routerId(), pipe(helper, to).routerId()), "no route from " + from + " to " + to);
	}

	private static Statements.Action disable() {
		return new Statements.Action(LogisticsPipeBlockEntity.DISABLE_ACTION_ID);
	}

	private static CompoundTag saved(GameTestHelper helper, BlockPos pos) {
		return saved(helper, pipe(helper, pos));
	}

	private static CompoundTag saved(GameTestHelper helper, LogisticsPipeBlockEntity pipe) {
		return pipe.saveWithFullMetadata(helper.getLevel().registryAccess());
	}

	/** A pipe like the one at {@code pos} with the data of {@code saved}, out of the level. */
	private static LogisticsPipeBlockEntity loaded(GameTestHelper helper, BlockPos pos, CompoundTag saved) {
		LogisticsPipeBlockEntity loaded = new LogisticsPipeBlockEntity(helper.absolutePos(pos), helper.getBlockState(pos));
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		return loaded;
	}
}
