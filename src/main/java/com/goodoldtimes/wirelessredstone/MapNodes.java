package com.goodoldtimes.wirelessredstone;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.goodoldtimes.wirelessredstone.MapNodesPayload.Layer;
import com.goodoldtimes.wirelessredstone.MapNodesPayload.Point;
import com.goodoldtimes.wirelessredstone.ether.Ether;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/**
 * The emitters a wireless map shows: looked up every tick for each player with one in a hand, and sent
 * to that player when they change.
 */
public final class MapNodes {
	/** Pixels from an edge of a map to its centre. */
	private static final int HALF = MapItem.IMAGE_WIDTH / 2;

	/** The last look at a player's maps; {@code sent} is false while the connection takes no payload of ours. */
	private record Look(MapNodesPayload nodes, boolean sent) {
		static final Look FIRST = new Look(MapNodesPayload.NONE, true);
	}

	private static final Map<UUID, Look> LOOKS = new HashMap<>();

	private MapNodes() {
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(MapNodesPayload.TYPE, MapNodesPayload.CODEC);
		ServerTickEvents.END_SERVER_TICK.register(MapNodes::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((listener, server) -> LOOKS.remove(listener.getPlayer().getUUID()));
	}

	private static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			Look last = LOOKS.getOrDefault(player.getUUID(), Look.FIRST);
			MapNodesPayload now = shownTo(player);
			if (last.sent() && now.equals(last.nodes())) {
				continue;
			}
			boolean canSend = ServerPlayNetworking.canSend(player, MapNodesPayload.TYPE);
			if (canSend) {
				ServerPlayNetworking.send(player, now);
			}
			LOOKS.put(player.getUUID(), new Look(now, canSend));
		}
	}

	/** What the server last found for a player, sent or not; read by the gametests. */
	public static MapNodesPayload lastShownTo(Player player) {
		return LOOKS.getOrDefault(player.getUUID(), Look.FIRST).nodes();
	}

	/** What the maps in the hands of {@code player} show now: nothing while the player is jammed. */
	public static MapNodesPayload shownTo(Player player) {
		if (!(player.level() instanceof ServerLevel level)) {
			return MapNodesPayload.NONE;
		}
		// Two copies of one map share an id and show the same.
		Map<MapId, Layer> layers = new LinkedHashMap<>();
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack held = player.getItemInHand(hand);
			MapId id = held.is(WirelessMaps.WIRELESS_MAP) ? held.get(DataComponents.MAP_ID) : null;
			MapItemSavedData map = MapItem.getSavedData(id, level);
			if (map == null || layers.containsKey(id) || !map.dimension.equals(level.dimension()) || JamServer.isJammed(player)) {
				continue;
			}
			List<Point> points = points(level, map);
			if (!points.isEmpty()) {
				layers.put(id, new Layer(id, points));
			}
		}
		return layers.isEmpty() ? MapNodesPayload.NONE : new MapNodesPayload(List.copyOf(layers.values()));
	}

	private static List<Point> points(ServerLevel level, MapItemSavedData map) {
		Ether ether = EtherState.get(level.getServer()).ether();
		String dimension = level.dimension().identifier().toString();
		List<Point> points = new ArrayList<>();
		for (int frequency = 1; frequency <= Ether.MAX_FREQUENCY; frequency++) {
			if (!ether.isOn(frequency)) {
				continue;
			}
			int number = frequency;
			ether.emitters(frequency).forEach((node, on) -> {
				if (on && node.dimension().equals(dimension)) {
					add(points, map, node.x(), node.z(), number);
				}
			});
			for (Object key : ether.mobiles(frequency)) {
				// A device is known by the entity that carries it.
				Entity carrier = key instanceof UUID uuid ? level.getEntityInAnyDimension(uuid) : null;
				if (carrier != null && carrier.level() == level) {
					add(points, map, carrier.getX(), carrier.getZ(), number);
				}
			}
		}
		return List.copyOf(points);
	}

	/** Adds a place of the world, unless it is off the map; the four edges are on it. */
	private static void add(List<Point> points, MapItemSavedData map, double x, double z, int frequency) {
		double blocksPerPixel = 1 << map.scale;
		double pixelX = (x - map.centerX) / blocksPerPixel + HALF;
		double pixelZ = (z - map.centerZ) / blocksPerPixel + HALF;
		if (pixelX >= 0 && pixelX <= MapItem.IMAGE_WIDTH && pixelZ >= 0 && pixelZ <= MapItem.IMAGE_HEIGHT) {
			points.add(new Point((float) pixelX, (float) pixelZ, frequency));
		}
	}
}
