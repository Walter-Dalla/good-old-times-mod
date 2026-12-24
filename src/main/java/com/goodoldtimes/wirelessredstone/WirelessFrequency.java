package com.goodoldtimes.wirelessredstone;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.mojang.serialization.Codec;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;

/**
 * Wireless Redstone: the frequency a device carries as an item, and where the names and the colours
 * of the frequencies are read and written. The requests of the players are in {@link FrequencyPayloads}.
 */
public final class WirelessFrequency {
	/**
	 * The frequency of a device, 1 to 5000, or 0 for none; saved with the stack and sent to the client.
	 * An item is a device when it holds this by default: only those can be set by a player.
	 */
	public static final DataComponentType<Integer> FREQUENCY = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("wireless_frequency"),
			DataComponentType.<Integer>builder()
					.persistent(Codec.intRange(Ether.NO_FREQUENCY, Ether.MAX_FREQUENCY))
					.networkSynchronized(ByteBufCodecs.VAR_INT)
					.build());

	/** Where a server keeps the names and the colours: in memory, until lane wdevices binds {@code EtherState} here. */
	private static final Function<MinecraftServer, Names> NAMES = Memory::of;

	private WirelessFrequency() {
	}

	/** The names and the colours of the frequencies of one server. */
	public interface Names {
		/** The name of the frequency, empty when it has none. */
		String name(int frequency);

		/** The colour of the frequency, 0 to 13, or {@link Ether#NO_COLOUR}. */
		int colour(int frequency);

		/** Names a frequency; false, changing nothing, for a name over 20 letters or that another frequency has. */
		boolean setName(int frequency, String name);

		void removeName(int frequency);

		/** Colours a frequency, 0 to 13; {@link Ether#NO_COLOUR} takes the colour away. */
		void setColour(int frequency, int colour);
	}

	/** The frequency the stack carries; 0 when it carries none. */
	public static int of(ItemStack stack) {
		return stack.getOrDefault(FREQUENCY, Ether.NO_FREQUENCY);
	}

	public static void set(ItemStack stack, int frequency) {
		stack.set(FREQUENCY, frequency);
	}

	/** Whether the item of the stack is one that carries a frequency. */
	public static boolean isDevice(ItemStack stack) {
		return stack.getPrototype().has(FREQUENCY);
	}

	/** The names and the colours of the frequencies of {@code server}. */
	public static Names names(MinecraftServer server) {
		return NAMES.apply(server);
	}

	static void register() {
		FrequencyPayloads.register();
	}

	/** Names and colours that last as long as the server runs. */
	private record Memory(Ether ether) implements Names {
		private static final Map<MinecraftServer, Memory> OF_SERVER = Collections.synchronizedMap(new WeakHashMap<>());

		static Memory of(MinecraftServer server) {
			return OF_SERVER.computeIfAbsent(server, key -> new Memory(new Ether()));
		}

		@Override
		public String name(int frequency) {
			return ether.name(frequency);
		}

		@Override
		public int colour(int frequency) {
			return ether.colour(frequency);
		}

		@Override
		public boolean setName(int frequency, String name) {
			int holder = ether.findByName(name);
			return (holder == Ether.NOT_FOUND || holder == frequency) && ether.setName(frequency, name);
		}

		@Override
		public void removeName(int frequency) {
			ether.setName(frequency, "");
		}

		@Override
		public void setColour(int frequency, int colour) {
			ether.setColour(frequency, colour);
		}
	}
}
