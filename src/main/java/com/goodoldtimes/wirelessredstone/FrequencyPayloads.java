package com.goodoldtimes.wirelessredstone;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.LoadedLevel;
import com.goodoldtimes.redpower.RedPowerMaterials;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.FrequencyRule;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What the frequency screen asks and what it shows. The client only asks: the server checks each
 * request and ignores, whole, one that is out of bounds or comes from a dead or spectating player.
 * The spec is the section "Tela da frequência" of {@code docs/modpack/wireless-redstone.md}.
 */
public final class FrequencyPayloads {
	/** The last names and colours broadcast, whatever the number of players they reached; read by the gametests. */
	private static volatile @Nullable Table lastBroadcast;

	private FrequencyPayloads() {
	}

	/**
	 * Open the frequency screen of the device in {@code hand}; id {@code good-old-times:wireless_frequency_open},
	 * server to client.
	 */
	public record Open(InteractionHand hand) implements CustomPacketPayload {
		public static final Type<Open> TYPE = new Type<>(GoodOldTimes.id("wireless_frequency_open"));
		public static final StreamCodec<ByteBuf, Open> CODEC = StreamCodec.composite(InteractionHand.STREAM_CODEC, Open::hand, Open::new);

		@Override
		public Type<Open> type() {
			return TYPE;
		}
	}

	/**
	 * Set the device in {@code hand} to {@code frequency}, 0 for none; id {@code good-old-times:wireless_frequency_set},
	 * client to server.
	 */
	public record SetFrequency(InteractionHand hand, int frequency) implements CustomPacketPayload {
		public static final Type<SetFrequency> TYPE = new Type<>(GoodOldTimes.id("wireless_frequency_set"));
		public static final StreamCodec<ByteBuf, SetFrequency> CODEC = StreamCodec.composite(
				InteractionHand.STREAM_CODEC, SetFrequency::hand, ByteBufCodecs.VAR_INT, SetFrequency::frequency, SetFrequency::new);

		@Override
		public Type<SetFrequency> type() {
			return TYPE;
		}
	}

	/** A block entity whose frequency the screen changes by position. */
	public interface Tunable {
		/** The frequency it is on, 0 for none. */
		int frequency();

		/** Puts it on {@code frequency}, 0 to {@link Ether#MAX_FREQUENCY}; called on the server only. */
		void tune(int frequency);
	}

	/**
	 * Open the frequency screen of the block at {@code pos}, which is on {@code frequency}; id
	 * {@code good-old-times:wireless_part_open}, server to client.
	 */
	public record OpenAt(BlockPos pos, int frequency) implements CustomPacketPayload {
		public static final Type<OpenAt> TYPE = new Type<>(GoodOldTimes.id("wireless_part_open"));
		public static final StreamCodec<ByteBuf, OpenAt> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, OpenAt::pos, ByteBufCodecs.VAR_INT, OpenAt::frequency, OpenAt::new);

		@Override
		public Type<OpenAt> type() {
			return TYPE;
		}
	}

	/**
	 * Set the block at {@code pos} to {@code frequency}, 0 for none; id {@code good-old-times:wireless_part_set},
	 * client to server.
	 */
	public record SetAt(BlockPos pos, int frequency) implements CustomPacketPayload {
		public static final Type<SetAt> TYPE = new Type<>(GoodOldTimes.id("wireless_part_set"));
		public static final StreamCodec<ByteBuf, SetAt> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, SetAt::pos, ByteBufCodecs.VAR_INT, SetAt::frequency, SetAt::new);

		@Override
		public Type<SetAt> type() {
			return TYPE;
		}
	}

	/**
	 * Name {@code frequency}; id {@code good-old-times:wireless_name_set}, client to server.
	 */
	public record SetName(int frequency, String name) implements CustomPacketPayload {
		public static final Type<SetName> TYPE = new Type<>(GoodOldTimes.id("wireless_name_set"));
		public static final StreamCodec<ByteBuf, SetName> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, SetName::frequency, ByteBufCodecs.stringUtf8(Ether.NAME_LENGTH), SetName::name, SetName::new);

		@Override
		public Type<SetName> type() {
			return TYPE;
		}
	}

	/**
	 * Take the name of {@code frequency} away; id {@code good-old-times:wireless_name_remove}, client to server.
	 */
	public record RemoveName(int frequency) implements CustomPacketPayload {
		public static final Type<RemoveName> TYPE = new Type<>(GoodOldTimes.id("wireless_name_remove"));
		public static final StreamCodec<ByteBuf, RemoveName> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, RemoveName::frequency, RemoveName::new);

		@Override
		public Type<RemoveName> type() {
			return TYPE;
		}
	}

	/**
	 * Colour {@code frequency} with the lumar in {@code slot}, 0 to 35, of the player's inventory; id
	 * {@code good-old-times:wireless_colour_set}, client to server.
	 */
	public record SetColour(int frequency, int slot) implements CustomPacketPayload {
		public static final Type<SetColour> TYPE = new Type<>(GoodOldTimes.id("wireless_colour_set"));
		public static final StreamCodec<ByteBuf, SetColour> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, SetColour::frequency, ByteBufCodecs.VAR_INT, SetColour::slot, SetColour::new);

		@Override
		public Type<SetColour> type() {
			return TYPE;
		}
	}

	/** A frequency that has a name, a colour or both; {@code name} is empty and {@code colour} {@link Ether#NO_COLOUR} for none. */
	public record Entry(int frequency, String name, int colour) {
		private static final StreamCodec<ByteBuf, Entry> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Entry::frequency, ByteBufCodecs.stringUtf8(Ether.NAME_LENGTH), Entry::name,
				ByteBufCodecs.VAR_INT, Entry::colour, Entry::new);
	}

	/**
	 * Every frequency that has a name or a colour, by number, in place of what the client knew; id
	 * {@code good-old-times:wireless_names}, server to client, on joining and on each change.
	 */
	public record Table(List<Entry> entries) implements CustomPacketPayload {
		public static final Type<Table> TYPE = new Type<>(GoodOldTimes.id("wireless_names"));
		public static final StreamCodec<ByteBuf, Table> CODEC = StreamCodec.composite(Entry.CODEC.apply(ByteBufCodecs.list(Ether.MAX_FREQUENCY)), Table::entries, Table::new);

		@Override
		public Type<Table> type() {
			return TYPE;
		}
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Open.TYPE, Open.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OpenAt.TYPE, OpenAt.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Table.TYPE, Table.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetFrequency.TYPE, SetFrequency.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetAt.TYPE, SetAt.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetName.TYPE, SetName.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RemoveName.TYPE, RemoveName.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetColour.TYPE, SetColour.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(SetFrequency.TYPE, FrequencyPayloads::setFrequency);
		ServerPlayNetworking.registerGlobalReceiver(SetAt.TYPE, FrequencyPayloads::setAt);
		ServerPlayNetworking.registerGlobalReceiver(SetName.TYPE, FrequencyPayloads::setName);
		ServerPlayNetworking.registerGlobalReceiver(RemoveName.TYPE, FrequencyPayloads::removeName);
		ServerPlayNetworking.registerGlobalReceiver(SetColour.TYPE, FrequencyPayloads::setColour);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> send(handler.getPlayer(), table(server)));
	}

	/** Opens the frequency screen of the device in {@code hand}, when the connection of {@code player} accepts it. */
	public static void open(ServerPlayer player, InteractionHand hand) {
		send(player, new Open(hand));
	}

	/**
	 * Opens the frequency screen of the block at {@code pos}, when the connection of {@code player} accepts it.
	 * False, sending nothing, when the block entity there is not {@link Tunable}.
	 */
	public static boolean openAt(ServerPlayer player, BlockPos pos) {
		Tunable block = tunable(player, pos);
		if (block == null) {
			return false;
		}
		send(player, new OpenAt(pos, block.frequency()));
		return true;
	}

	/** Receiver of {@link SetFrequency}: refused when the item in hand carries no frequency by default. */
	public static void setFrequency(SetFrequency payload, ServerPlayNetworking.Context context) {
		ItemStack device = context.player().getItemInHand(payload.hand());
		if (canAsk(context.player()) && FrequencyRule.isSettable(payload.frequency()) && WirelessFrequency.isDevice(device)) {
			WirelessFrequency.set(device, payload.frequency());
		}
	}

	/**
	 * Receiver of {@link SetAt}: refused for a block that is not {@link Tunable}, one in a chunk that is not
	 * loaded and one out of reach, with the slack the game gives to the screen of a chest. It costs nothing,
	 * as in the original ({@code codechicken/wirelessredstone/redpower/TileRPWireless.java:33-40}).
	 */
	public static void setAt(SetAt payload, ServerPlayNetworking.Context context) {
		ServerPlayer player = context.player();
		if (!canAsk(player) || !FrequencyRule.isSettable(payload.frequency())
				|| !player.isWithinBlockInteractionRange(payload.pos(), Container.DEFAULT_DISTANCE_BUFFER)) {
			return;
		}
		Tunable block = tunable(player, payload.pos());
		if (block != null) {
			block.tune(payload.frequency());
		}
	}

	/** Receiver of {@link SetName}: refused for an empty name, one over 20 letters or one another frequency has. */
	public static void setName(SetName payload, ServerPlayNetworking.Context context) {
		if (canAsk(context.player()) && Ether.isFrequency(payload.frequency()) && !payload.name().isEmpty()
				&& WirelessFrequency.names(context.server()).setName(payload.frequency(), payload.name())) {
			broadcast(context.server());
		}
	}

	/** Receiver of {@link RemoveName}: nothing is sent for a frequency without a name. */
	public static void removeName(RemoveName payload, ServerPlayNetworking.Context context) {
		if (canAsk(context.player()) && Ether.isFrequency(payload.frequency())
				&& !WirelessFrequency.names(context.server()).name(payload.frequency()).isEmpty()) {
			WirelessFrequency.names(context.server()).removeName(payload.frequency());
			broadcast(context.server());
		}
	}

	/**
	 * Receiver of {@link SetColour}: one lumar of the slot is spent, in creative too, as in the original.
	 * Refused, spending nothing, when the slot holds no lumar that pays or the frequency already has that colour.
	 */
	public static void setColour(SetColour payload, ServerPlayNetworking.Context context) {
		NonNullList<ItemStack> slots = context.player().getInventory().getNonEquipmentItems();
		if (!canAsk(context.player()) || !Ether.isFrequency(payload.frequency()) || payload.slot() < 0 || payload.slot() >= slots.size()) {
			return;
		}
		ItemStack lumar = slots.get(payload.slot());
		OptionalInt colour = paidWith(lumar);
		WirelessFrequency.Names names = WirelessFrequency.names(context.server());
		if (colour.isEmpty() || colour.getAsInt() == names.colour(payload.frequency())) {
			return;
		}
		lumar.shrink(1);
		context.player().getInventory().setChanged();
		names.setColour(payload.frequency(), colour.getAsInt());
		broadcast(context.server());
	}

	/**
	 * The colour number the stack pays for: 0 to 13, {@link Ether#NO_COLOUR} for the white lumar, which
	 * takes the colour away, or empty when it pays for nothing.
	 */
	public static OptionalInt paidWith(ItemStack stack) {
		for (Map.Entry<DyeColor, Item> lumar : RedPowerMaterials.lumar().entrySet()) {
			if (stack.is(lumar.getValue())) {
				return FrequencyRule.paidWith(lumar.getKey().getName());
			}
		}
		return OptionalInt.empty();
	}

	/** The names and the colours of {@code server} as they are now. */
	public static Table table(MinecraftServer server) {
		WirelessFrequency.Names names = WirelessFrequency.names(server);
		List<Entry> entries = new ArrayList<>();
		for (int frequency = 1; frequency <= Ether.MAX_FREQUENCY; frequency++) {
			String name = names.name(frequency);
			int colour = names.colour(frequency);
			if (!name.isEmpty() || colour != Ether.NO_COLOUR) {
				entries.add(new Entry(frequency, name, colour));
			}
		}
		return new Table(List.copyOf(entries));
	}

	/** Sends the names and the colours to every player: whoever changes them outside a request of this class calls it. */
	public static void broadcast(MinecraftServer server) {
		Table table = table(server);
		lastBroadcast = table;
		for (ServerPlayer player : PlayerLookup.all(server)) {
			send(player, table);
		}
	}

	/** The last table given to {@link #broadcast}, or null before the first. */
	public static @Nullable Table lastBroadcast() {
		return lastBroadcast;
	}

	/** Whether a request of the player counts: alive and not a spectator. */
	public static boolean canAsk(Player player) {
		return player.isAlive() && !player.isSpectator();
	}

	/** The block at {@code pos} in the level of the player, or null when it takes no frequency or its chunk is not loaded. */
	private static @Nullable Tunable tunable(ServerPlayer player, BlockPos pos) {
		return LoadedLevel.isThere(player.level(), pos) && player.level().getBlockEntity(pos) instanceof Tunable block ? block : null;
	}

	private static void send(ServerPlayer player, CustomPacketPayload payload) {
		if (ServerPlayNetworking.canSend(player, payload.type())) {
			ServerPlayNetworking.send(player, payload);
		}
	}
}
