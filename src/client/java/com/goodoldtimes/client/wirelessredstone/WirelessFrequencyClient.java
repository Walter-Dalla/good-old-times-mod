package com.goodoldtimes.client.wirelessredstone;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.wirelessredstone.FrequencyPayloads;
import com.goodoldtimes.wirelessredstone.WirelessFrequency;
import com.goodoldtimes.wirelessredstone.ether.Ether;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;

/**
 * Client side of the frequencies: the names and the colours as the server last told them, the opening
 * of {@link FrequencyScreen}, and the mode of that screen, kept in a file between openings.
 */
public final class WirelessFrequencyClient {
	/** Named as the entry of the original's configuration. */
	private static final String ADVANCED = "AdvancedGui";

	/** By frequency; replaced whole by each table that arrives. */
	private static volatile Map<Integer, FrequencyPayloads.Entry> entries = Map.of();
	/** Null until it is first asked for. */
	private static @Nullable Boolean advanced;

	private WirelessFrequencyClient() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(FrequencyPayloads.Open.TYPE, (payload, context) -> open(payload.hand()));
		ClientPlayNetworking.registerGlobalReceiver(FrequencyPayloads.OpenAt.TYPE, (payload, context) -> openAt(payload.pos(), payload.frequency()));
		ClientPlayNetworking.registerGlobalReceiver(FrequencyPayloads.Table.TYPE, (payload, context) -> receive(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> entries = Map.of());
	}

	/** Opens the frequency screen of the device in {@code hand}; does nothing when the item there carries no frequency. */
	public static void open(InteractionHand hand) {
		Minecraft client = Minecraft.getInstance();
		if (client.player != null && WirelessFrequency.isDevice(client.player.getItemInHand(hand))) {
			client.setScreenAndShow(new FrequencyScreen(hand, client.player.getItemInHand(hand)));
		}
	}

	/** Opens the frequency screen of the block at {@code pos}; does nothing when the block there takes no frequency. */
	private static void openAt(BlockPos pos, int frequency) {
		Minecraft client = Minecraft.getInstance();
		if (client.level != null && client.level.getBlockEntity(pos) instanceof FrequencyPayloads.Tunable) {
			client.setScreenAndShow(new FrequencyScreen(pos, frequency));
		}
	}

	private static void receive(FrequencyPayloads.Table table) {
		Map<Integer, FrequencyPayloads.Entry> received = new LinkedHashMap<>();
		table.entries().forEach(entry -> received.put(entry.frequency(), entry));
		entries = received;
	}

	/** The name of the frequency, empty when it has none. */
	public static String name(int frequency) {
		FrequencyPayloads.Entry entry = entries.get(frequency);
		return entry == null ? "" : entry.name();
	}

	/** The colour of the frequency, 0 to 13, or {@link Ether#NO_COLOUR}. */
	public static int colour(int frequency) {
		FrequencyPayloads.Entry entry = entries.get(frequency);
		return entry == null ? Ether.NO_COLOUR : entry.colour();
	}

	/** The colour the frequency tints with, alpha first: white when it has none. */
	public static int argb(int frequency) {
		return FrequencyScreenGeometry.argb(colour(frequency));
	}

	/** Every name in use, by number of frequency. */
	static List<String> names() {
		return entries.values().stream().map(FrequencyPayloads.Entry::name).filter(name -> !name.isEmpty()).toList();
	}

	/** The frequency with exactly this name, or {@link Ether#NOT_FOUND}. */
	static int findByName(String name) {
		return entries.values().stream().filter(entry -> entry.name().equals(name)).mapToInt(FrequencyPayloads.Entry::frequency)
				.findFirst().orElse(Ether.NOT_FOUND);
	}

	/** Whether the screen opens in the advanced mode; it starts simple, as in the pack. */
	static boolean isAdvanced() {
		if (advanced == null) {
			advanced = readAdvanced();
		}
		return advanced;
	}

	static void setAdvanced(boolean chosen) {
		advanced = chosen;
		Properties settings = new Properties();
		settings.setProperty(ADVANCED, Boolean.toString(chosen));
		try {
			Files.createDirectories(file().getParent());
			try (Writer writer = Files.newBufferedWriter(file())) {
				settings.store(writer, null);
			}
		} catch (IOException e) {
			GoodOldTimes.LOGGER.warn("The mode of the frequency screen was not saved in {}", file(), e);
		}
	}

	private static boolean readAdvanced() {
		if (!Files.isRegularFile(file())) {
			return false;
		}
		Properties settings = new Properties();
		try (Reader reader = Files.newBufferedReader(file())) {
			settings.load(reader);
		} catch (IOException | IllegalArgumentException e) {
			GoodOldTimes.LOGGER.warn("The mode of the frequency screen was not read from {}", file(), e);
		}
		return Boolean.parseBoolean(settings.getProperty(ADVANCED));
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("good-old-times-wireless.properties");
	}
}
