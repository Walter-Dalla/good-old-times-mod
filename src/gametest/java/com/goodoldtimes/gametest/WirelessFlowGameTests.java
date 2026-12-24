package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.WirelessTestKit.emits;
import static com.goodoldtimes.gametest.WirelessTestKit.frequencyIs;
import static com.goodoldtimes.gametest.WirelessTestKit.power;
import static com.goodoldtimes.gametest.WirelessTestKit.receiver;
import static com.goodoldtimes.gametest.WirelessTestKit.state;
import static com.goodoldtimes.gametest.WirelessTestKit.transmitter;
import static com.goodoldtimes.gametest.WirelessTestKit.unload;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.gametest.WirelessTestKit.ReceiverEntity;
import com.goodoldtimes.wirelessredstone.DevicePayloads.NeedlePayload;
import com.goodoldtimes.wirelessredstone.DevicePayloads.Reading;
import com.goodoldtimes.wirelessredstone.EtherState;
import com.goodoldtimes.wirelessredstone.FrequencyPayloads;
import com.goodoldtimes.wirelessredstone.JamServer;
import com.goodoldtimes.wirelessredstone.MapNodes;
import com.goodoldtimes.wirelessredstone.MapNodesPayload.Point;
import com.goodoldtimes.wirelessredstone.RemoteItem;
import com.goodoldtimes.wirelessredstone.SnifferPayloads;
import com.goodoldtimes.wirelessredstone.SnifferPayloads.Change;
import com.goodoldtimes.wirelessredstone.TrackerEntity;
import com.goodoldtimes.wirelessredstone.TriangulatorItem;
import com.goodoldtimes.wirelessredstone.WirelessDevices;
import com.goodoldtimes.wirelessredstone.WirelessEntities;
import com.goodoldtimes.wirelessredstone.WirelessFrequency;
import com.goodoldtimes.wirelessredstone.WirelessMaps;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.JamRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the wireless devices together, on the one ether of the server. Frequencies 4800 to 4999, and 3500 to 3799 for the crowd. */
public class WirelessFlowGameTests {
	private static final BlockPos TRANSMITTER = new BlockPos(1, 2, 1);
	private static final BlockPos RECEIVER = new BlockPos(1, 2, 5);
	private static final BlockPos OTHER_TRANSMITTER = new BlockPos(6, 2, 1);
	private static final BlockPos OTHER_RECEIVER = new BlockPos(6, 2, 5);
	private static final BlockPos PIG = new BlockPos(5, 2, 4);

	private static final int DEVICES = 4800;
	private static final int TRACKED = 4801;
	private static final int PULSED = 4802;
	private static final int SAVED_ON = 4803;
	private static final int SAVED_OFF = 4804;
	private static final int KEPT_REMOTE = 4805;
	private static final int KEPT_TRACKER = 4806;
	private static final int KEPT_TRANSMITTER = 4807;
	private static final int STUCK = 4808;

	/** More than the range of this lane's tests holds, so they have one of their own. */
	private static final int CROWD_FIRST = 3500;
	private static final int CROWD = 300;
	private static final int CROWD_SIDE = 8;
	/** A transmitter, its redstone block, the receiver and a free block: nobody else gives a transmitter a signal. */
	private static final int CROWD_STEP = 4;

	/** The longest jam of a bolt, and the flight before it. */
	private static final int JAM_TICKS = JamRule.TIMEOUT + JamRule.TERM_SPREAD + 200;
	/** Where the pulse goes off, far above the structures: its stray bolts go 10 blocks every way. */
	private static final int PULSE_HEIGHT = 220;

	static {
		WirelessTestKit.register();
	}

	/** One frequency, set by the request of the screen on two devices, seen by all of them. */
	@GameTest
	public void theDevicesMeetOnOneFrequency(GameTestHelper helper) {
		receiver(helper, RECEIVER, DEVICES);
		ServerPlayer operator = player(helper, new Vec3(1.5, 2.0, 6.5));
		ServerPlayer watcher = player(helper, new Vec3(5.5, 2.0, 3.5));
		operator.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WirelessDevices.REMOTE));
		tune(operator, InteractionHand.MAIN_HAND, DEVICES);
		watcher.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(WirelessDevices.TRIANGULATOR));
		tune(watcher, InteractionHand.OFF_HAND, DEVICES);
		ItemStack map = new ItemStack(WirelessMaps.WIRELESS_MAP);
		map.getItem().onCraftedBy(map, watcher);
		watcher.setItemInHand(InteractionHand.MAIN_HAND, map);
		List<CustomPacketPayload> sniffed = new ArrayList<>();
		SnifferPayloads.open(watcher, false, sniffed::add);
		check(helper, points(watcher, DEVICES).isEmpty(), "the map shows " + points(watcher, DEVICES) + " with nothing on");
		check(helper, TriangulatorItem.changes(watcher).isEmpty(), "a needle with nothing on");

		use(operator);
		emits(helper, RECEIVER, true);
		check(helper, points(watcher, DEVICES).size() == 1, "with the remote on the map shows " + points(watcher, DEVICES));
		pointsTo(helper, needle(helper, watcher), -4.0, 3.0);
		RemoteItem.release(operator);
		emits(helper, RECEIVER, false);
		check(helper, needle(helper, watcher).equals(Reading.OFF), "the needle is there after the release");

		transmitter(helper, TRANSMITTER, DEVICES);
		power(helper, TRANSMITTER, true);
		emits(helper, RECEIVER, true);
		pointsTo(helper, needle(helper, watcher), -4.0, -2.0);
		// 4 blocks west and 2 north of the centre, at 8 blocks a pixel.
		Point lit = new Point(63.5F, 63.75F, DEVICES);
		check(helper, points(watcher, DEVICES).equals(List.of(lit)), "the map shows " + points(watcher, DEVICES));
		List<Change> changes = sniffed.stream().filter(Change.class::isInstance).map(Change.class::cast)
				.filter(change -> change.frequency() == DEVICES).toList();
		check(helper, changes.equals(List.of(new Change(DEVICES, true), new Change(DEVICES, false), new Change(DEVICES, true))), "sniffed " + changes);
		leave(helper, operator);
		leave(helper, watcher);
		helper.succeed();
	}

	/** The pulse a player throws reaches the transmitter and not the pig, and the jam ends by itself. */
	@GameTest(maxTicks = JAM_TICKS + 100)
	public void aTrackerTransmitsWhileAPulseJamsATransmitter(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos node = new BlockPos(2, PULSE_HEIGHT, 6);
		for (BlockPos pos : BlockPos.betweenClosed(6, PULSE_HEIGHT - 2, 1, 6, PULSE_HEIGHT + 5, 7)) {
			helper.setBlock(pos.immutable(), Blocks.STONE);
		}
		transmitter(helper, node, PULSED);
		receiver(helper, RECEIVER, PULSED);
		power(helper, node, true);
		emits(helper, RECEIVER, true);
		ServerPlayer thrower = player(helper, new Vec3(2.0, PULSE_HEIGHT, 3.5));
		TrackerEntity tracker = trackerAtPig(helper, TRACKED);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, tracker.attachedTo() != null, "the tracker did not hold on to the pig"))
				.thenExecuteAfter(1, () -> {
					frequencyIs(helper, TRACKED, true);
					thrower.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WirelessEntities.REP));
					use(thrower);
				})
				.thenWaitUntil(() -> check(helper, JamServer.isJammed(level, helper.absolutePos(node)), "the pulse did not jam the transmitter"))
				.thenExecute(() -> {
					frequencyIs(helper, PULSED, false);
					emits(helper, RECEIVER, false);
					frequencyIs(helper, TRACKED, true);
				})
				.thenWaitUntil(() -> check(helper, !JamServer.isJammed(level, helper.absolutePos(node)), "the term is not over"))
				.thenExecute(() -> {
					emits(helper, RECEIVER, true);
					frequencyIs(helper, TRACKED, true);
					tracker.discard();
					leave(helper, thrower);
				}).thenSucceed();
	}

	/** All in one tick. Of each three neighbours one is on, then the other two, then none. */
	@GameTest
	public void aCrowdOfFrequenciesDoesNotCross(GameTestHelper helper) {
		List<ReceiverEntity> receivers = new ArrayList<>();
		for (int index = 0; index < CROWD; index++) {
			transmitter(helper, crowdPos(index), CROWD_FIRST + index);
			receivers.add(receiver(helper, crowdPos(index).above(2), CROWD_FIRST + index));
		}
		IntPredicate wasOn = index -> false;
		for (IntPredicate isOn : List.<IntPredicate>of(index -> index % 3 == 0, index -> index % 3 != 0, index -> false)) {
			int[] told = receivers.stream().mapToInt(receiver -> receiver.told).toArray();
			for (int index = 0; index < CROWD; index++) {
				power(helper, crowdPos(index), isOn.test(index));
			}
			for (int index = 0; index < CROWD; index++) {
				frequencyIs(helper, CROWD_FIRST + index, isOn.test(index));
				emits(helper, crowdPos(index).above(2), isOn.test(index));
				int times = receivers.get(index).told - told[index];
				check(helper, times == (isOn.test(index) == wasOn.test(index) ? 0 : 1), "receiver " + index + " was told " + times + " times");
			}
			wasOn = isOn;
		}
		helper.succeed();
	}

	private static BlockPos crowdPos(int index) {
		return new BlockPos(index % CROWD_SIDE, 1 + index / (CROWD_SIDE * CROWD_SIDE) * CROWD_STEP, index / CROWD_SIDE % CROWD_SIDE);
	}

	/** The receivers were saved showing the opposite of their frequencies: only the load puts them right. */
	@GameTest
	public void theEtherComesBackFromTheSave(GameTestHelper helper) {
		transmitter(helper, TRANSMITTER, SAVED_ON);
		transmitter(helper, OTHER_TRANSMITTER, SAVED_OFF);
		receiver(helper, RECEIVER, SAVED_ON);
		receiver(helper, OTHER_RECEIVER, SAVED_OFF);
		power(helper, TRANSMITTER, true);
		EtherState state = state(helper);
		check(helper, state.setName(SAVED_ON, "flow lighthouse"), "the name was refused");
		state.setColour(SAVED_ON, 5);
		state.setColour(SAVED_OFF, 9);
		RegistryOps<Tag> ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		Ether read = EtherState.CODEC.parse(ops, EtherState.CODEC.encodeStart(ops, state).getOrThrow()).getOrThrow().ether();
		check(helper, read.isOn(SAVED_ON) && !read.isOn(SAVED_OFF), "read on: " + read.isOn(SAVED_ON) + ", " + read.isOn(SAVED_OFF));
		check(helper, read.emitters(SAVED_ON).equals(state.ether().emitters(SAVED_ON)), "read the emitters " + read.emitters(SAVED_ON));
		check(helper, read.name(SAVED_ON).equals("flow lighthouse") && read.name(SAVED_OFF).isEmpty(),
				"read the names '" + read.name(SAVED_ON) + "', '" + read.name(SAVED_OFF) + "'");
		check(helper, read.colour(SAVED_ON) == 5 && read.colour(SAVED_OFF) == 9, "read the colours " + read.colour(SAVED_ON) + ", " + read.colour(SAVED_OFF));
		state.removeName(SAVED_ON);
		state.setColour(SAVED_ON, Ether.NO_COLOUR);
		state.setColour(SAVED_OFF, Ether.NO_COLOUR);

		show(helper, RECEIVER, false);
		show(helper, OTHER_RECEIVER, true);
		for (BlockPos pos : List.of(RECEIVER, OTHER_RECEIVER, TRANSMITTER, OTHER_TRANSMITTER)) {
			unload(helper, pos);
		}
		emits(helper, RECEIVER, false);
		emits(helper, OTHER_RECEIVER, true);
		helper.startSequence().thenIdle(3).thenExecute(() -> {
			emits(helper, RECEIVER, true);
			emits(helper, OTHER_RECEIVER, false);
			power(helper, TRANSMITTER, false);
			power(helper, OTHER_TRANSMITTER, true);
			emits(helper, RECEIVER, false);
			emits(helper, OTHER_RECEIVER, true);
		}).thenSucceed();
	}

	private static void show(GameTestHelper helper, BlockPos receiver, boolean on) {
		helper.setBlock(receiver, helper.getBlockState(receiver).setValue(BlockStateProperties.POWERED, on));
	}

	/** Unload is not removal: {@link WirelessTestKit#unload} is the only way a test may ask for it. */
	@GameTest(maxTicks = 60)
	public void unloadingATransmitterTurnsNothingOff(GameTestHelper helper) {
		ServerPlayer operator = player(helper, new Vec3(1.5, 2.0, 6.5));
		operator.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WirelessDevices.REMOTE));
		tune(operator, InteractionHand.MAIN_HAND, KEPT_REMOTE);
		use(operator);
		TrackerEntity tracker = trackerAtPig(helper, KEPT_TRACKER);
		transmitter(helper, TRANSMITTER, KEPT_TRANSMITTER);
		power(helper, TRANSMITTER, true);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, tracker.attachedTo() != null, "the tracker did not hold on to the pig"))
				.thenExecuteAfter(1, () -> {
					areKept(helper);
					unload(helper, TRANSMITTER);
					areKept(helper);
				})
				.thenExecuteAfter(3, () -> {
					areKept(helper);
					int entries = state(helper).ether().emitters(KEPT_TRANSMITTER).size();
					check(helper, entries == 1, "after the reload the transmitter has " + entries + " entries");
					power(helper, TRANSMITTER, false);
					frequencyIs(helper, KEPT_TRANSMITTER, false);
					tracker.discard();
					leave(helper, operator);
				}).thenSucceed();
	}

	private static void areKept(GameTestHelper helper) {
		for (int frequency : new int[] {KEPT_REMOTE, KEPT_TRACKER, KEPT_TRANSMITTER}) {
			frequencyIs(helper, frequency, true);
		}
	}

	@GameTest(maxTicks = 60)
	public void aTrackerOnThePlayerSpinsTheNeedle(GameTestHelper helper) {
		ServerPlayer player = player(helper, new Vec3(1.5, 2.0, 4.5));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WirelessDevices.TRIANGULATOR));
		tune(player, InteractionHand.MAIN_HAND, STUCK);
		TrackerEntity loose = TrackerEntity.launch(helper.getLevel(), helper.absoluteVec(new Vec3(5.5, 6.0, 4.5)), Vec3.ZERO, STUCK);
		TrackerEntity[] stuck = new TrackerEntity[1];
		helper.startSequence()
				.thenWaitUntil(() -> frequencyIs(helper, STUCK, true))
				.thenExecute(() -> {
					check(helper, needle(helper, player).direction().isPresent(), "a loose tracker makes the needle spin");
					stuck[0] = TrackerEntity.launch(helper.getLevel(), player.position().add(-1.2, 0.8, 0.0), new Vec3(0.3, 0.0, 0.0), STUCK);
				})
				.thenWaitUntil(() -> check(helper, player.getUUID().equals(stuck[0].attachedTo()), "it did not hold on to the player"))
				.thenExecuteAfter(1, () -> {
					check(helper, needle(helper, player).equals(Reading.SPINNING), "the needle reads " + TriangulatorItem.read(player, STUCK));
					stuck[0].discard();
					check(helper, needle(helper, player).direction().isPresent(), "it spins with the tracker gone");
					loose.discard();
					leave(helper, player);
				}).thenSucceed();
	}

	/** The recipe and what unlocks it load, and a tuned triangulator makes the map too. */
	@GameTest
	public void theMapRecipeLoadsWithTheTriangulator(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		check(helper, level.recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, GoodOldTimes.id("wireless_map"))).isPresent(), "no recipe");
		check(helper, level.getServer().getAdvancements().get(GoodOldTimes.id("recipes/misc/wireless_map")) != null, "nothing unlocks the recipe");
		ItemStack triangulator = new ItemStack(WirelessDevices.TRIANGULATOR);
		WirelessFrequency.set(triangulator, 7);
		for (ItemStack middle : List.of(new ItemStack(WirelessDevices.TRIANGULATOR), triangulator)) {
			List<ItemStack> cells = new ArrayList<>();
			for (int cell = 0; cell < 9; cell++) {
				cells.add(cell == 4 ? middle : new ItemStack(Items.PAPER));
			}
			CraftingInput input = CraftingInput.of(3, 3, cells);
			ItemStack made = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level).map(recipe -> recipe.value().assemble(input))
					.orElse(ItemStack.EMPTY);
			check(helper, made.is(WirelessMaps.WIRELESS_MAP) && made.getCount() == 1, "the grid gives " + made);
		}
		helper.succeed();
	}

	/** A tracker thrown at a pig that stays where it is; it holds on some ticks later. */
	private static TrackerEntity trackerAtPig(GameTestHelper helper, int frequency) {
		Mob pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, PIG);
		pig.setNoAi(true);
		pig.setNoGravity(true);
		return TrackerEntity.launch(helper.getLevel(), helper.absoluteVec(new Vec3(3.9, 2.6, 4.5)), new Vec3(0.3, 0.0, 0.0), frequency);
	}

	/** What the client of the player is told of the needle now, of the one frequency it carries. */
	private static Reading needle(GameTestHelper helper, ServerPlayer player) {
		List<NeedlePayload> told = TriangulatorItem.changes(player);
		check(helper, told.size() == 1, "told " + told);
		return told.getFirst().reading();
	}

	/** The direction is that of the vector: x grows to the east and z to the south. */
	private static void pointsTo(GameTestHelper helper, Reading reading, double x, double z) {
		check(helper, reading.isOn() && reading.direction().isPresent(), "read " + reading);
		double direction = reading.direction().get();
		double length = Math.hypot(x, z);
		check(helper, Math.abs(-Math.sin(direction) - x / length) < 1.0E-6 && Math.abs(Math.cos(direction) - z / length) < 1.0E-6,
				"direction " + direction + " is not that of " + x + ", " + z);
	}

	/** The points of one frequency on the maps in the player's hands: the tests beside light others. */
	private static List<Point> points(ServerPlayer player, int frequency) {
		return MapNodes.shownTo(player).layers().stream().flatMap(layer -> layer.points().stream()).filter(point -> point.frequency() == frequency)
				.toList();
	}

	private static void use(ServerPlayer player) {
		player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
	}

	/** The request of the frequency screen, as the server receives it. */
	private static void tune(ServerPlayer player, InteractionHand hand, int frequency) {
		FrequencyPayloads.setFrequency(new FrequencyPayloads.SetFrequency(hand, frequency), new ServerPlayNetworking.Context() {
			@Override
			public MinecraftServer server() {
				return player.level().getServer();
			}

			@Override
			public ServerPlayer player() {
				return player;
			}

			@Override
			public PacketSender responseSender() {
				// the receiver answers nothing
				return null;
			}
		});
	}

	/** A player that floats in place, looking east. The test ends with {@link #leave}: {@code runBeforeTestEnd} runs only when a test times out. */
	@SuppressWarnings("removal") // the only test player with a connection (docs/fabric-delta/26.4.md § Rede e teclas)
	private static ServerPlayer player(GameTestHelper helper, Vec3 at) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.setNoGravity(true);
		Vec3 place = helper.absoluteVec(at);
		player.snapTo(place.x, place.y, place.z, -90.0F, 0.0F);
		return player;
	}

	/** The player leaves the server, and with them the open screen of a sniffer. */
	private static void leave(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}
}
