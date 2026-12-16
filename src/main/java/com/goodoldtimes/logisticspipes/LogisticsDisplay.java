package com.goodoldtimes.logisticspipes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.transport.TravelingItem;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity.Counters;
import com.goodoldtimes.logisticspipes.routing.PathSearch;
import com.goodoldtimes.logisticspipes.routing.RoutedTag;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

/**
 * What a player sees of a pipe without opening it: its counters, with the network monitor, and the
 * ways from it through the network, drawn in the world. Sneaking with an empty hand shows the ways,
 * and hides them again.
 * <p>
 * A player sees the ways from one pipe at a time. The server works them out again every
 * {@link PathSearch#DETECTION_FREQUENCY} ticks, the period in which the pipes search, and sends
 * them when they changed.
 */
public final class LogisticsDisplay {
	/**
	 * One hop of a way: from a logistics pipe to the next one.
	 *
	 * @param path      the pipes from one to the other, both included, each beside the one before
	 * @param satellite whether only the way to some pipes was asked for, a crafting pipe's to its satellite
	 */
	public record Route(List<BlockPos> path, boolean satellite) {
		static final StreamCodec<ByteBuf, Route> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), Route::path,
				ByteBufCodecs.BOOL, Route::satellite,
				Route::new);

		public Route {
			path = List.copyOf(path);
		}
	}

	/**
	 * The ways to draw from a pipe, in place of any sent before; none = nothing is drawn. Id
	 * {@code good-old-times:logistics_routes}, server to client.
	 */
	public record RoutesPayload(BlockPos pipe, List<Route> routes) implements CustomPacketPayload {
		public static final Type<RoutesPayload> TYPE = new Type<>(GoodOldTimes.id("logistics_routes"));
		public static final StreamCodec<ByteBuf, RoutesPayload> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, RoutesPayload::pipe,
				Route.CODEC.apply(ByteBufCodecs.list()), RoutesPayload::routes,
				RoutesPayload::new);

		public RoutesPayload {
			routes = List.copyOf(routes);
		}

		@Override
		public Type<RoutesPayload> type() {
			return TYPE;
		}
	}

	/**
	 * What went through a pipe, read when the network monitor was used on it. Id
	 * {@code good-old-times:logistics_stats}, server to client.
	 *
	 * @param name     the translation key of the pipe's name
	 * @param outbound how many stacks that started at this pipe are in flight ({@link #outbound})
	 */
	public record StatsPayload(String name, Counters session, Counters lifetime, int outbound) implements CustomPacketPayload {
		public static final Type<StatsPayload> TYPE = new Type<>(GoodOldTimes.id("logistics_stats"));
		private static final StreamCodec<ByteBuf, Counters> COUNTERS_CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_LONG, Counters::sent,
				ByteBufCodecs.VAR_LONG, Counters::received,
				ByteBufCodecs.VAR_LONG, Counters::relayed,
				Counters::new);
		public static final StreamCodec<ByteBuf, StatsPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, StatsPayload::name,
				COUNTERS_CODEC, StatsPayload::session,
				COUNTERS_CODEC, StatsPayload::lifetime,
				ByteBufCodecs.VAR_INT, StatsPayload::outbound,
				StatsPayload::new);

		@Override
		public Type<StatsPayload> type() {
			return TYPE;
		}
	}

	/** The pipe whose ways a player sees. */
	private static final class Shown {
		private final LogisticsPipeBlockEntity pipe;
		/** The routers whose ways are shown; null = all. */
		private final @Nullable Predicate<UUID> destinations;
		private List<Route> sent = List.of();
		private int ticks;

		Shown(LogisticsPipeBlockEntity pipe, @Nullable Predicate<UUID> destinations) {
			this.pipe = pipe;
			this.destinations = destinations;
		}
	}

	/** A hop and the router it starts from. */
	private record Hop(UUID from, List<BlockPos> path) {
	}

	/** The largest list of routes sent, in bytes: a big network passes the limit of a common payload. */
	private static final int MAX_ROUTES_BYTES = 16 * 1024 * 1024;

	private static final Map<UUID, Shown> SHOWN = new HashMap<>();
	private static final Map<UUID, List<CustomPacketPayload>> RECORDED = new HashMap<>();

	private LogisticsDisplay() {
	}

	/** Called once from {@link LogisticsBlocks#register()}. */
	static void register() {
		PayloadTypeRegistry.clientboundPlay().registerLarge(RoutesPayload.TYPE, RoutesPayload.CODEC, MAX_ROUTES_BYTES);
		PayloadTypeRegistry.clientboundPlay().register(StatsPayload.TYPE, StatsPayload.CODEC);
		LogisticsClicks.MONITOR.set((player, pipe) -> {
			send(player, new StatsPayload(pipe.getBlockState().getBlock().getDescriptionId(), pipe.session(), pipe.lifetime(),
					outbound(pipe)));
			return InteractionResult.SUCCESS;
		});
		LogisticsClicks.DISPLAY.set((player, pipe) -> {
			toggle(player, pipe, null);
			return InteractionResult.SUCCESS;
		});
		ServerTickEvents.END_SERVER_TICK.register(LogisticsDisplay::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			SHOWN.clear();
			RECORDED.clear();
		});
	}

	/**
	 * Shows a player only the ways from a pipe to some routers, in the colour of a satellite's way. As
	 * with the click, the ways from another pipe go, and when the player already sees any from this
	 * one they are only hidden. Nothing happens on a pipe that is not in the network.
	 */
	public static void show(ServerPlayer player, LogisticsPipeBlockEntity pipe, Predicate<UUID> destinations) {
		toggle(player, pipe, destinations);
	}

	private static void toggle(ServerPlayer player, LogisticsPipeBlockEntity pipe, @Nullable Predicate<UUID> destinations) {
		if (!pipe.host().joined()) {
			return;
		}
		Shown before = SHOWN.remove(player.getUUID());
		if (before != null && before.pipe == pipe) {
			send(player, new RoutesPayload(pipe.getBlockPos(), List.of()));
			return;
		}
		Shown shown = new Shown(pipe, destinations);
		shown.sent = routes(shown);
		SHOWN.put(player.getUUID(), shown);
		send(player, new RoutesPayload(pipe.getBlockPos(), shown.sent));
	}

	private static void tick(MinecraftServer server) {
		SHOWN.entrySet().removeIf(entry -> {
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			return player == null || !refresh(player, entry.getValue());
		});
	}

	/** Sends the ways again if they changed; false, with the player told, when there is nothing to show any more. */
	private static boolean refresh(ServerPlayer player, Shown shown) {
		BlockPos pos = shown.pipe.getBlockPos();
		if (!shown.pipe.host().joined() || player.level() != shown.pipe.getLevel()) {
			send(player, new RoutesPayload(pos, List.of()));
			return false;
		}
		if (++shown.ticks % PathSearch.DETECTION_FREQUENCY == 0) {
			List<Route> routes = routes(shown);
			if (!routes.equals(shown.sent)) {
				shown.sent = routes;
				send(player, new RoutesPayload(pos, routes));
			}
		}
		return true;
	}

	/**
	 * The hops of the cheapest ways from a pipe to the routers asked for, each hop once, the nearest
	 * router first. The network's order by cost puts every router after the ones on its way, so one
	 * pass over what each pipe found gives the hop that leads to each. What lies beyond a pipe that
	 * is not loaded is left out.
	 */
	private static List<Route> routes(Shown shown) {
		PipeHost host = shown.pipe.host();
		ServerLevel level = host.level();
		UUID start = host.routerId();
		List<UUID> routers = host.net().byCost(start);
		Set<UUID> reached = new HashSet<>(routers);
		reached.remove(start);
		Map<UUID, Integer> costs = new HashMap<>(Map.of(start, 0));
		Map<UUID, Hop> hops = new HashMap<>();
		for (UUID from : routers) {
			Integer cost = costs.get(from);
			LogisticsPipeBlockEntity pipe = cost == null ? null : LogisticsLevel.pipe(level, from);
			if (pipe == null) {
				continue;
			}
			pipe.found().forEach((to, way) -> {
				int next = cost + way.metric();
				if (reached.contains(to) && next < costs.getOrDefault(to, Integer.MAX_VALUE)) {
					costs.put(to, next);
					hops.put(to, new Hop(from, way.path()));
				}
			});
		}
		Set<UUID> kept = new HashSet<>();
		for (UUID router : reached) {
			if (shown.destinations == null || shown.destinations.test(router)) {
				for (Hop hop = hops.get(router); hop != null && kept.add(router); hop = hops.get(router)) {
					router = hop.from();
				}
			}
		}
		List<Route> routes = new ArrayList<>();
		for (UUID router : routers) {
			if (kept.contains(router)) {
				routes.add(new Route(hops.get(router).path(), shown.destinations != null));
			}
		}
		return routes;
	}

	/**
	 * The stacks in flight whose source is {@code pipe}: in the loaded logistics pipes it reaches and
	 * in the plain pipes on the ways between them, each pipe looked at once. One whose destination was
	 * chosen here counts too, whatever brought it; one that another pipe sent elsewhere is of that one.
	 */
	private static int outbound(LogisticsPipeBlockEntity pipe) {
		PipeHost host = pipe.host();
		ServerLevel level = host.level();
		UUID source = host.routerId();
		Set<BlockPos> network = new HashSet<>();
		for (UUID router : host.net().byCost(source)) {
			LogisticsPipeBlockEntity reached = LogisticsLevel.pipe(level, router);
			if (reached != null) {
				network.add(reached.getBlockPos());
				reached.found().values().forEach(way -> network.addAll(way.path()));
			}
		}
		int stacks = 0;
		for (BlockPos pos : network) {
			if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof ItemPipeBlockEntity carrying) {
				for (TravelingItem<ItemStack> item : carrying.items()) {
					if (item.tag() instanceof RoutedTag tag && source.equals(tag.source())) {
						stacks++;
					}
				}
			}
		}
		return stacks;
	}

	private static void send(ServerPlayer player, CustomPacketPayload payload) {
		List<CustomPacketPayload> recorded = RECORDED.get(player.getUUID());
		if (recorded != null) {
			recorded.add(payload);
		}
		if (ServerPlayNetworking.canSend(player, payload.type())) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	/** Test only: whether the server still keeps a display for a player, in the game or not. */
	public static boolean keptForTest(UUID player) {
		return SHOWN.containsKey(player);
	}

	/** Test only: the list that gets what this class sends to a player from now on; a mock player accepts no payload. */
	public static List<CustomPacketPayload> recordForTest(ServerPlayer player) {
		return RECORDED.computeIfAbsent(player.getUUID(), id -> new ArrayList<>());
	}
}
