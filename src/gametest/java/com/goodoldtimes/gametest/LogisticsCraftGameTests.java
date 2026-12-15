package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.chest;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.LogisticsNetworkGameTests.pipe;

import java.util.UUID;

import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsLevel;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.SatelliteLogic;
import com.goodoldtimes.logisticspipes.SatelliteMenu;
import com.goodoldtimes.logisticspipes.routing.RouterNet;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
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
