package com.goodoldtimes.wirelessredstone;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.Ether.Emitter;
import com.goodoldtimes.wirelessredstone.ether.Ether.Node;
import com.goodoldtimes.wirelessredstone.ether.Ether.NodeCheck;
import com.goodoldtimes.wirelessredstone.ether.Ether.Snapshot;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The {@link Ether} of a world, one for all its dimensions, kept with the overworld's saved data
 * ({@code <world>/data/good-old-times/wireless_ether.dat}).
 *
 * <p>What is saved (emitters and whether each is on, names, colours) changes only through the methods
 * here, which also mark the save; {@link #ether()} is for reading. Receivers and devices in the hand
 * are not saved: the first register again when their chunk loads.
 *
 * <p>Saved form: {@code {emitters: [{frequency, dimension, x, y, z, on}], names: [{frequency, name}],
 * colours: [{frequency, colour}]}}. An entry that cannot be read or is out of range is skipped, with
 * one log line.
 */
public final class EtherState extends SavedData {
	private record SavedName(int frequency, String name) {
	}

	private record SavedColour(int frequency, int colour) {
	}

	private static final Codec<Integer> FREQUENCY_CODEC = Codec.intRange(1, Ether.MAX_FREQUENCY);
	private static final Codec<Emitter> EMITTER_CODEC = RecordCodecBuilder.create(instance -> instance.group(
			FREQUENCY_CODEC.fieldOf("frequency").forGetter(Emitter::frequency),
			Identifier.CODEC.fieldOf("dimension").forGetter(emitter -> Identifier.parse(emitter.node().dimension())),
			Codec.INT.fieldOf("x").forGetter(emitter -> emitter.node().x()),
			Codec.INT.fieldOf("y").forGetter(emitter -> emitter.node().y()),
			Codec.INT.fieldOf("z").forGetter(emitter -> emitter.node().z()),
			Codec.BOOL.fieldOf("on").forGetter(Emitter::on)).apply(instance,
					(frequency, dimension, x, y, z, on) -> new Emitter(frequency, new Node(dimension.toString(), x, y, z), on)));
	private static final Codec<SavedName> NAME_CODEC = RecordCodecBuilder.create(instance -> instance.group(
			FREQUENCY_CODEC.fieldOf("frequency").forGetter(SavedName::frequency),
			Codec.string(1, Ether.NAME_LENGTH).fieldOf("name").forGetter(SavedName::name)).apply(instance, SavedName::new));
	private static final Codec<SavedColour> COLOUR_CODEC = RecordCodecBuilder.create(instance -> instance.group(
			FREQUENCY_CODEC.fieldOf("frequency").forGetter(SavedColour::frequency),
			Codec.intRange(0, Ether.COLOURS - 1).fieldOf("colour").forGetter(SavedColour::colour)).apply(instance, SavedColour::new));
	/** The saved form of the whole ether. */
	public static final Codec<EtherState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			skippingBad(EMITTER_CODEC, "emitter").optionalFieldOf("emitters", List.of()).forGetter(state -> state.ether.snapshot().emitters()),
			skippingBad(NAME_CODEC, "name").optionalFieldOf("names", List.of()).forGetter(EtherState::savedNames),
			skippingBad(COLOUR_CODEC, "colour").optionalFieldOf("colours", List.of()).forGetter(EtherState::savedColours))
			.apply(instance, EtherState::new));

	/** The saved type, {@code good-old-times:wireless_ether}. No data fixer, as {@code EnderStorageState}. */
	public static final SavedDataType<EtherState> TYPE = new SavedDataType<>(GoodOldTimes.id("wireless_ether"), EtherState::new, CODEC, null);

	private final Ether ether = new Ether();
	/** The server whose receivers the ether tells; null until the first {@link #get}. */
	private @Nullable MinecraftServer server;

	public EtherState() {
	}

	private EtherState(List<Emitter> emitters, List<SavedName> names, List<SavedColour> colours) {
		SortedMap<Integer, String> nameOf = new TreeMap<>();
		names.forEach(saved -> nameOf.put(saved.frequency(), saved.name()));
		SortedMap<Integer, Integer> colourOf = new TreeMap<>();
		colours.forEach(saved -> colourOf.put(saved.frequency(), saved.colour()));
		ether.restore(new Snapshot(emitters, nameOf, colourOf));
	}

	/** The ether of the world {@code server} runs. Never called while a chunk loads: see {@link WirelessNode}. */
	public static EtherState get(MinecraftServer server) {
		EtherState state = server.overworld().getDataStorage().computeIfAbsent(TYPE);
		if (state.server != server) {
			state.server = server;
			state.ether.setReceiverListener((node, on) -> WirelessWorld.tell(server, node, on));
			state.dropUnknownDimensions(server);
		}
		return state;
	}

	/** The node of a position, by which the ether knows a wireless block. */
	static Node node(ServerLevel level, BlockPos pos) {
		return new Node(level.dimension().identifier().toString(), pos.getX(), pos.getY(), pos.getZ());
	}

	/** The level of a node, or null when the world has none by that name. */
	static @Nullable ServerLevel level(MinecraftServer server, Node node) {
		Identifier dimension = Identifier.tryParse(node.dimension());
		return dimension == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
	}

	/** The ether, for reading: what is saved changes only through this class. */
	public Ether ether() {
		return ether;
	}

	/** Puts an emitter, off, on a frequency. */
	public void addTransmitter(int frequency, Node node) {
		setTransmitter(frequency, node, false);
	}

	/** Turns an emitter on or off; one that is not there enters. */
	public void setTransmitter(int frequency, Node node, boolean on) {
		ether.setTransmitter(frequency, node, on);
		setDirty();
	}

	/** Takes an emitter out. */
	public void removeTransmitter(int frequency, Node node) {
		ether.removeTransmitter(frequency, node);
		setDirty();
	}

	/** Drops the emitters of a chunk that have no block any more, and returns them. */
	public List<Emitter> dropOrphans(String dimension, int chunkX, int chunkZ, NodeCheck check) {
		List<Emitter> dropped = ether.verifyArea(dimension, chunkX, chunkZ, check);
		if (!dropped.isEmpty()) {
			setDirty();
		}
		return dropped;
	}

	/**
	 * Names a frequency; an empty name takes the name away.
	 *
	 * @return false, changing nothing, when the name is over 20 characters or another frequency has it
	 */
	public boolean setName(int frequency, String name) {
		int owner = ether.findByName(name);
		if (owner != Ether.NOT_FOUND && owner != frequency || !ether.setName(frequency, name)) {
			return false;
		}
		setDirty();
		return true;
	}

	/** Takes the name of a frequency away. */
	public void removeName(int frequency) {
		ether.setName(frequency, "");
		setDirty();
	}

	/** Colours a frequency, 0 to 13; -1 takes the colour away. Another number changes nothing. */
	public void setColour(int frequency, int colour) {
		if (ether.setColour(frequency, colour)) {
			setDirty();
		}
	}

	/**
	 * Makes a device in the hand transmit on a frequency, and only on it, until {@link #removeMobile}.
	 * Never saved.
	 *
	 * @param key whatever identifies the device, by {@code equals}
	 */
	public void addMobile(Object key, int frequency) {
		ether.addMobile(key, frequency);
	}

	/** Stops a device; nothing happens when it was not transmitting. */
	public void removeMobile(Object key) {
		ether.removeMobile(key);
	}

	private void dropUnknownDimensions(MinecraftServer server) {
		for (Emitter emitter : ether.snapshot().emitters()) {
			if (level(server, emitter.node()) == null) {
				GoodOldTimes.LOGGER.warn("Wireless ether: skipped the saved emitter {}, of an unknown dimension", emitter);
				removeTransmitter(emitter.frequency(), emitter.node());
			}
		}
	}

	private List<SavedName> savedNames() {
		List<SavedName> saved = new ArrayList<>();
		for (Map.Entry<Integer, String> entry : ether.snapshot().names().entrySet()) {
			saved.add(new SavedName(entry.getKey(), entry.getValue()));
		}
		return saved;
	}

	private List<SavedColour> savedColours() {
		List<SavedColour> saved = new ArrayList<>();
		for (Map.Entry<Integer, Integer> entry : ether.snapshot().colours().entrySet()) {
			saved.add(new SavedColour(entry.getKey(), entry.getValue()));
		}
		return saved;
	}

	/** A list in which an entry that cannot be read is skipped instead of losing the whole save. */
	private static <T> Codec<List<T>> skippingBad(Codec<T> entry, String what) {
		return Codec.of(entry.listOf(), Codec.PASSTHROUGH.listOf().map(list -> list.stream()
				.flatMap(saved -> entry.parse(saved)
						.ifError(error -> GoodOldTimes.LOGGER.warn("Wireless ether: skipped a saved {}: {}", what, error.message()))
						.result().stream())
				.toList()));
	}
}
