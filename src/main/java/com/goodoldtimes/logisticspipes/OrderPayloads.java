package com.goodoldtimes.logisticspipes;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.logisticspipes.logic.OrderList;
import com.goodoldtimes.logisticspipes.logic.StatsHistory;

import io.netty.buffer.ByteBuf;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * The order screen's talk with the server. The server opens it ({@link OpenOrder}); the client asks
 * for the list ({@link ListRequest}, answered by {@link ListReply}), orders ({@link Order}, answered
 * in the chat) and asks for an item's history ({@link HistoryRequest}, answered by
 * {@link HistoryReply}). Whatever a client asks about a pipe that is not there, is in no network or
 * is out of the player's reach is ignored, silently.
 */
public final class OrderPayloads {
	/** The most of an item one order asks for. */
	public static final int MAX_COUNT = 9999;
	/** The largest list sent, in bytes: a network may hold thousands of items, each with its components. */
	private static final int MAX_LIST_BYTES = 16 * 1024 * 1024;

	private static final StreamCodec<RegistryFriendlyByteBuf, OrderList.Entry<ItemKey>> ENTRY_CODEC = StreamCodec.composite(
			ItemKey.STREAM_CODEC, OrderList.Entry::item,
			ByteBufCodecs.VAR_INT, OrderList.Entry::available,
			ByteBufCodecs.BOOL, OrderList.Entry::craftable,
			OrderList.Entry::new);

	private static volatile BiConsumer<ServerPlayer, CustomPacketPayload> sender = OrderPayloads::sendIfAccepted;

	private OrderPayloads() {
	}

	/**
	 * Open the order screen of the pipe at {@code pos}; id {@code good-old-times:logistics_open_order},
	 * server to client.
	 *
	 * @param history whether the pipe keeps a history to ask for
	 */
	public record OpenOrder(BlockPos pos, boolean history) implements CustomPacketPayload {
		public static final Type<OpenOrder> TYPE = new Type<>(GoodOldTimes.id("logistics_open_order"));
		public static final StreamCodec<ByteBuf, OpenOrder> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, OpenOrder::pos, ByteBufCodecs.BOOL, OpenOrder::history, OpenOrder::new);

		@Override
		public Type<OpenOrder> type() {
			return TYPE;
		}
	}

	/** What can the pipe at {@code pos} ask for; id {@code good-old-times:logistics_order_list}, client to server. */
	public record ListRequest(BlockPos pos) implements CustomPacketPayload {
		public static final Type<ListRequest> TYPE = new Type<>(GoodOldTimes.id("logistics_order_list"));
		public static final StreamCodec<ByteBuf, ListRequest> CODEC = BlockPos.STREAM_CODEC.map(ListRequest::new, ListRequest::pos);

		@Override
		public Type<ListRequest> type() {
			return TYPE;
		}
	}

	/**
	 * What the pipe at {@code pos} can ask for; id {@code good-old-times:logistics_order_reply},
	 * server to client.
	 *
	 * @param entries each item once, in no order the player should see
	 */
	public record ListReply(BlockPos pos, List<OrderList.Entry<ItemKey>> entries) implements CustomPacketPayload {
		public static final Type<ListReply> TYPE = new Type<>(GoodOldTimes.id("logistics_order_reply"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ListReply> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, ListReply::pos, ENTRY_CODEC.apply(ByteBufCodecs.list()), ListReply::entries, ListReply::new);

		@Override
		public Type<ListReply> type() {
			return TYPE;
		}
	}

	/**
	 * Send items to the pipe at {@code pos}; id {@code good-old-times:logistics_order}, client to server.
	 *
	 * @param stack the item; its own count says nothing
	 * @param count how many, brought by the server to 1 to {@link #MAX_COUNT}
	 */
	public record Order(BlockPos pos, ItemStack stack, int count) implements CustomPacketPayload {
		public static final Type<Order> TYPE = new Type<>(GoodOldTimes.id("logistics_order"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Order> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, Order::pos, ItemStack.OPTIONAL_UNTRUSTED_STREAM_CODEC, Order::stack,
				ByteBufCodecs.VAR_INT, Order::count, Order::new);

		@Override
		public Type<Order> type() {
			return TYPE;
		}
	}

	/**
	 * How many of an item there were lately; id {@code good-old-times:logistics_history}, client to
	 * server. Answered only for a request pipe.
	 */
	public record HistoryRequest(BlockPos pos, ItemStack stack) implements CustomPacketPayload {
		public static final Type<HistoryRequest> TYPE = new Type<>(GoodOldTimes.id("logistics_history"));
		public static final StreamCodec<RegistryFriendlyByteBuf, HistoryRequest> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, HistoryRequest::pos, ItemStack.OPTIONAL_UNTRUSTED_STREAM_CODEC, HistoryRequest::stack, HistoryRequest::new);

		@Override
		public Type<HistoryRequest> type() {
			return TYPE;
		}
	}

	/**
	 * The history of an item; id {@code good-old-times:logistics_history_reply}, server to client.
	 *
	 * @param counts one for each sample there is, up to {@link StatsHistory#SAMPLES}, the oldest first
	 */
	public record HistoryReply(BlockPos pos, ItemKey item, List<Integer> counts) implements CustomPacketPayload {
		public static final Type<HistoryReply> TYPE = new Type<>(GoodOldTimes.id("logistics_history_reply"));
		public static final StreamCodec<RegistryFriendlyByteBuf, HistoryReply> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, HistoryReply::pos, ItemKey.STREAM_CODEC, HistoryReply::item,
				ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(StatsHistory.SAMPLES)), HistoryReply::counts, HistoryReply::new);

		@Override
		public Type<HistoryReply> type() {
			return TYPE;
		}
	}

	/** Called once from {@link LogisticsRequesting#register()}. */
	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(OpenOrder.TYPE, OpenOrder.CODEC);
		PayloadTypeRegistry.clientboundPlay().registerLarge(ListReply.TYPE, ListReply.CODEC, MAX_LIST_BYTES);
		PayloadTypeRegistry.clientboundPlay().register(HistoryReply.TYPE, HistoryReply.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ListRequest.TYPE, ListRequest.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Order.TYPE, Order.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(HistoryRequest.TYPE, HistoryRequest.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ListRequest.TYPE, (payload, context) -> receiveListRequest(context.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(Order.TYPE, (payload, context) -> receiveOrder(context.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(HistoryRequest.TYPE, (payload, context) -> receiveHistoryRequest(context.player(), payload));
	}

	/** Opens the order screen of a pipe for a player. */
	static void open(ServerPlayer player, BlockPos pos, boolean history) {
		sender.accept(player, new OpenOrder(pos, history));
	}

	/** The receiver of {@link ListRequest}. Public for the gametests. */
	public static void receiveListRequest(ServerPlayer player, ListRequest payload) {
		LogisticsPipeBlockEntity pipe = reachedPipe(player, payload.pos());
		if (pipe == null) {
			return;
		}
		RequestService.Available available = RequestService.available(player.level(), pipe.host().routerId());
		List<OrderList.Entry<ItemKey>> entries = new ArrayList<>();
		available.stock().forEach((item, count) -> entries.add(new OrderList.Entry<>(item, count, available.craftable().contains(item))));
		for (ItemKey item : available.craftable()) {
			if (!available.stock().containsKey(item)) {
				entries.add(new OrderList.Entry<>(item, 0, true));
			}
		}
		sender.accept(player, new ListReply(payload.pos(), entries));
	}

	/** The receiver of {@link Order}. Public for the gametests. */
	public static void receiveOrder(ServerPlayer player, Order payload) {
		LogisticsPipeBlockEntity pipe = reachedPipe(player, payload.pos());
		ItemKey item = ItemKey.of(payload.stack());
		if (pipe != null && item != null) {
			RequestService.request(player.level(), pipe.host().routerId(), item, Math.clamp(payload.count(), 1, MAX_COUNT), player);
		}
	}

	/** The receiver of {@link HistoryRequest}. Public for the gametests. */
	public static void receiveHistoryRequest(ServerPlayer player, HistoryRequest payload) {
		LogisticsPipeBlockEntity pipe = reachedPipe(player, payload.pos());
		RequestLogic logic = pipe == null ? null : pipe.logic(RequestLogic.class);
		ItemKey item = ItemKey.of(payload.stack());
		if (logic != null && item != null) {
			sender.accept(player, new HistoryReply(payload.pos(), item, logic.history().series(item)));
		}
	}

	/** The pipe in the network at {@code pos}, if a living player, no spectator, reaches it; null otherwise. */
	private static @Nullable LogisticsPipeBlockEntity reachedPipe(ServerPlayer player, BlockPos pos) {
		if (!player.isAlive() || player.isSpectator() || !player.isWithinBlockInteractionRange(pos, Container.DEFAULT_DISTANCE_BUFFER)
				|| !player.level().isLoaded(pos) || !(player.level().getBlockEntity(pos) instanceof LogisticsPipeBlockEntity pipe)) {
			return null;
		}
		return pipe.host().joined() ? pipe : null;
	}

	/** The mock player of a gametest accepts no channel. */
	private static void sendIfAccepted(ServerPlayer player, CustomPacketPayload payload) {
		if (ServerPlayNetworking.canSend(player, payload.type())) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	/** Test only: takes what would be sent to the players; returns what took it before, to be put back. */
	public static BiConsumer<ServerPlayer, CustomPacketPayload> setSenderForTest(BiConsumer<ServerPlayer, CustomPacketPayload> taker) {
		BiConsumer<ServerPlayer, CustomPacketPayload> before = sender;
		sender = taker;
		return before;
	}
}
