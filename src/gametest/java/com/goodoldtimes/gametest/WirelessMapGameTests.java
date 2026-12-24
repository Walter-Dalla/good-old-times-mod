package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.WirelessTestKit.power;
import static com.goodoldtimes.gametest.WirelessTestKit.receiver;
import static com.goodoldtimes.gametest.WirelessTestKit.state;
import static com.goodoldtimes.gametest.WirelessTestKit.transmitter;

import java.util.List;

import com.goodoldtimes.wirelessredstone.EtherState;
import com.goodoldtimes.wirelessredstone.JamServer;
import com.goodoldtimes.wirelessredstone.MapNodes;
import com.goodoldtimes.wirelessredstone.MapNodesPayload;
import com.goodoldtimes.wirelessredstone.MapNodesPayload.Layer;
import com.goodoldtimes.wirelessredstone.MapNodesPayload.Point;
import com.goodoldtimes.wirelessredstone.WirelessMaps;
import com.goodoldtimes.wirelessredstone.ether.Ether.Node;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the wireless map. Frequencies 4500 to 4599. */
public class WirelessMapGameTests {
	private static final int SCALE = 3;
	/** Blocks between the centres of the game's own maps of this scale. */
	private static final int GRID = 128 << SCALE;
	/** Blocks from the centre of the map to its edge. */
	private static final int REACH = 64 << SCALE;
	private static final BlockPos TRANSMITTER = new BlockPos(1, 2, 1);
	private static final BlockPos RECEIVER = new BlockPos(1, 2, 5);

	static {
		WirelessTestKit.register();
	}

	@GameTest
	public void theMapIsCentredOnItsMaker(GameTestHelper helper) {
		Player player = playerAt(helper, new Vec3(2.7, 2.0, 5.2));
		ItemStack map = new ItemStack(WirelessMaps.WIRELESS_MAP);
		map.getItem().onCraftedBy(map, player);
		BlockPos maker = helper.absolutePos(new BlockPos(2, 2, 5));
		assertCentre(helper, data(helper, map), maker);

		MapId made = map.get(DataComponents.MAP_ID);
		player.snapTo(helper.absoluteVec(new Vec3(6.5, 2.0, 1.5)));
		map.getItem().onCraftedBy(map, player);
		check(helper, made.equals(map.get(DataComponents.MAP_ID)), "a craft told twice made another map");
		map.getItem().inventoryTick(map, helper.getLevel(), player, null);
		check(helper, made.equals(map.get(DataComponents.MAP_ID)), "carrying the map made another one");

		ItemStack other = new ItemStack(WirelessMaps.WIRELESS_MAP);
		other.getItem().onCraftedBy(other, player);
		assertCentre(helper, data(helper, other), helper.absolutePos(new BlockPos(6, 2, 1)));
		check(helper, !made.equals(other.get(DataComponents.MAP_ID)), "two maps share one drawing");
		helper.succeed();
	}

	@GameTest
	public void aMapNobodyCraftedIsCentredOnTheWorldSpawn(GameTestHelper helper) {
		BlockPos spawn = helper.getLevel().getRespawnData().pos();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.snapTo(Vec3.atCenterOf(spawn.offset(3 * GRID, 0, 2 * GRID)));
		ItemStack map = new ItemStack(WirelessMaps.WIRELESS_MAP);
		map.getItem().inventoryTick(map, helper.getLevel(), player, null);
		assertCentre(helper, data(helper, map), spawn);
		helper.succeed();
	}

	@GameTest
	public void thePointListFollowsTheEmitters(GameTestHelper helper) {
		int frequency = 4500;
		Player player = playerAt(helper, new Vec3(5.5, 2.0, 3.5));
		ItemStack map = holdMap(player, InteractionHand.MAIN_HAND);
		transmitter(helper, TRANSMITTER, frequency);
		receiver(helper, RECEIVER, frequency);
		assertPoints(helper, player, map, frequency, "a transmitter that is off");
		power(helper, TRANSMITTER, true);
		// 4 blocks west and 2 north of the centre, at 8 blocks a pixel; the receiver is not a point.
		Point lit = new Point(63.5F, 63.75F, frequency);
		assertPoints(helper, player, map, frequency, "a transmitter that is on", lit);

		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		check(helper, MapNodes.shownTo(player).layers().isEmpty(), "empty hands show points");
		player.setItemInHand(InteractionHand.OFF_HAND, map);
		assertPoints(helper, player, map, frequency, "the map in the other hand", lit);

		JamServer.jamEntity(player, 100);
		assertPoints(helper, player, map, frequency, "a jammed player");
		power(helper, TRANSMITTER, false);
		assertPoints(helper, playerWith(helper, map), map, frequency, "a transmitter turned off");
		helper.succeed();
	}

	@GameTest
	public void theMapShowsItsAreaAndItsDimension(GameTestHelper helper) {
		int frequency = 4501;
		Player player = playerAt(helper, new Vec3(5.5, 2.0, 3.5));
		ItemStack map = holdMap(player, InteractionHand.MAIN_HAND);
		BlockPos centre = player.blockPosition();
		String here = helper.getLevel().dimension().identifier().toString();
		Node corner = new Node(here, centre.getX() - REACH, 70, centre.getZ() + REACH);
		Node east = new Node(here, centre.getX() + REACH + 1, 70, centre.getZ());
		Node north = new Node(here, centre.getX(), 70, centre.getZ() - REACH - 1);
		Node nether = new Node("minecraft:the_nether", centre.getX(), 70, centre.getZ());
		EtherState state = state(helper);
		List<Node> nodes = List.of(corner, east, north, nether);
		try {
			nodes.forEach(node -> state.setTransmitter(frequency, node, true));
			assertPoints(helper, player, map, frequency, "a point on the edge and three off the map", new Point(0.0F, 128.0F, frequency));
		} finally {
			nodes.forEach(node -> state.removeTransmitter(frequency, node));
		}
		helper.succeed();
	}

	/** The same place is lit in both dimensions, so only the dimension of the map can empty the list. */
	@GameTest
	public void aPlayerInAnotherDimensionSeesNoPoint(GameTestHelper helper) {
		int frequency = 4504;
		ServerLevel home = helper.getLevel();
		ServerLevel nether = home.getServer().getLevel(Level.NETHER);
		check(helper, nether != null, "the test server has no Nether");
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.snapTo(helper.absoluteVec(new Vec3(5.5, 2.0, 3.5)));
		ItemStack map = holdMap(player, InteractionHand.MAIN_HAND);
		EtherState state = state(helper);
		List<Node> nodes = List.of(WirelessTestKit.node(home, player.blockPosition()), WirelessTestKit.node(nether, player.blockPosition()));
		try {
			nodes.forEach(node -> state.setTransmitter(frequency, node, true));
			assertPoints(helper, player, map, frequency, "the map in its dimension", new Point(64.0F, 64.0F, frequency));
			player.setServerLevel(nether);
			assertPoints(helper, player, map, frequency, "a player in another dimension");
			player.setServerLevel(home);
			assertPoints(helper, player, map, frequency, "the player back", new Point(64.0F, 64.0F, frequency));
		} finally {
			player.setServerLevel(home);
			home.getServer().getPlayerList().remove(player);
			nodes.forEach(node -> state.removeTransmitter(frequency, node));
		}
		helper.succeed();
	}

	@GameTest
	public void aDeviceIsAPointWhereItsCarrierIs(GameTestHelper helper) {
		int frequency = 4502;
		Player player = playerAt(helper, new Vec3(5.0, 2.0, 5.0));
		ItemStack map = holdMap(player, InteractionHand.MAIN_HAND);
		LivingEntity carrier = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(2, 2, 2));
		carrier.snapTo(helper.absoluteVec(new Vec3(3.0, 2.0, 1.0)));
		EtherState state = state(helper);
		try {
			state.addMobile(carrier.getUUID(), frequency);
			assertPoints(helper, player, map, frequency, "a device that transmits", new Point(63.75F, 63.5F, frequency));
		} finally {
			state.removeMobile(carrier.getUUID());
		}
		assertPoints(helper, player, map, frequency, "a device that stopped");
		helper.succeed();
	}

	/** The look of each tick, with a player of the server. */
	@GameTest
	public void theServerLooksEveryTick(GameTestHelper helper) {
		int frequency = 4503;
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.snapTo(helper.absoluteVec(new Vec3(5.5, 2.0, 3.5)));
		ItemStack map = holdMap(player, InteractionHand.MAIN_HAND);
		transmitter(helper, TRANSMITTER, frequency);
		power(helper, TRANSMITTER, true);
		Point lit = new Point(63.5F, 63.75F, frequency);
		helper.startSequence().thenIdle(2).thenExecute(() -> {
			assertPoints(helper, MapNodes.lastShownTo(player), map, frequency, "the look of the tick", lit);
			power(helper, TRANSMITTER, false);
		}).thenIdle(2).thenExecute(() -> {
			assertPoints(helper, MapNodes.lastShownTo(player), map, frequency, "the look after it was turned off");
			helper.getLevel().getServer().getPlayerList().remove(player);
		}).thenSucceed();
	}

	/** Gives the player a new map, centred where the player stands. */
	private static ItemStack holdMap(Player player, InteractionHand hand) {
		ItemStack map = new ItemStack(WirelessMaps.WIRELESS_MAP);
		map.getItem().onCraftedBy(map, player);
		player.setItemInHand(hand, map);
		return map;
	}

	private static Player playerWith(GameTestHelper helper, ItemStack map) {
		Player player = playerAt(helper, new Vec3(5.5, 2.0, 3.5));
		player.setItemInHand(InteractionHand.MAIN_HAND, map);
		return player;
	}

	private static void assertPoints(GameTestHelper helper, Player player, ItemStack map, int frequency, String when, Point... expected) {
		assertPoints(helper, MapNodes.shownTo(player), map, frequency, when, expected);
	}

	/** The points of one frequency: the tests beside this one light others on the same map. */
	private static void assertPoints(GameTestHelper helper, MapNodesPayload shown, ItemStack map, int frequency, String when, Point... expected) {
		List<Point> points = shown.layers().stream().filter(layer -> layer.map().equals(map.get(DataComponents.MAP_ID)))
				.map(Layer::points).flatMap(List::stream).filter(point -> point.frequency() == frequency).toList();
		check(helper, points.equals(List.of(expected)), when + " shows " + points + ", not " + List.of(expected));
	}

	private static void assertCentre(GameTestHelper helper, MapItemSavedData map, BlockPos centre) {
		check(helper, Math.floorMod(centre.getX() + 64, GRID) != GRID / 2 || Math.floorMod(centre.getZ() + 64, GRID) != GRID / 2,
				"the test stands on a centre of the grid and proves nothing");
		check(helper, map.centerX == centre.getX() && map.centerZ == centre.getZ(),
				"the centre is " + map.centerX + ", " + map.centerZ + ", not " + centre.getX() + ", " + centre.getZ());
		check(helper, map.scale == SCALE, "the scale is " + map.scale);
		check(helper, map.dimension.equals(helper.getLevel().dimension()), "the map is of " + map.dimension);
	}

	private static MapItemSavedData data(GameTestHelper helper, ItemStack map) {
		MapItemSavedData data = MapItem.getSavedData(map, helper.getLevel());
		check(helper, data != null, "the stack has no map");
		return data;
	}

	private static Player playerAt(GameTestHelper helper, Vec3 at) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(at));
		return player;
	}
}
