package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.IntStream;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.builders.Blueprint;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The templates and blueprints of a world, kept in the overworld's saved data
 * ({@code docs/modpack/buildcraft-plantas.md}). Templates and blueprints
 * share one numbering, from 1; each entry has a name unique in the store. Each player has a
 * library, listed by name: every number stored before the player's list was first asked for,
 * then the numbers the library block put in it.
 *
 * <p>A template or blueprint above {@value #MAX_SIZE} cells on an axis is refused on store and
 * dropped on load.
 */
public final class BlueprintStore extends SavedData {
	/** The most cells a stored template or blueprint has on an axis. */
	public static final int MAX_SIZE = 64;
	/** The name of an entry stored without one. */
	public static final String UNNAMED = "unnamed";

	/** A stored template or blueprint: its number, its unique name and the content. */
	public static final class Entry {
		private final int number;
		private final String name;
		private final Blueprint<?> content;

		private Entry(int number, String name, Blueprint<?> content) {
			this.number = number;
			this.name = name;
			this.content = content;
		}

		public int number() {
			return number;
		}

		public String name() {
			return name;
		}

		public Blueprint.Kind kind() {
			return content.kind();
		}

		/** A copy of the template; throws when the entry is a blueprint. */
		@SuppressWarnings("unchecked")
		public Blueprint<Boolean> template() {
			if (kind() != Blueprint.Kind.TEMPLATE) {
				throw new IllegalStateException("entry " + number + " is a blueprint");
			}
			return ((Blueprint<Boolean>) content).copy();
		}

		/** A copy of the blueprint; throws when the entry is a template. */
		@SuppressWarnings("unchecked")
		public Blueprint<BlueprintCell> blueprint() {
			if (kind() != Blueprint.Kind.BLUEPRINT) {
				throw new IllegalStateException("entry " + number + " is a template");
			}
			return ((Blueprint<BlueprintCell>) content).copy();
		}
	}

	/** The saved form of an entry: cells in x, then y, then z order. */
	private record SavedEntry(int number, String kind, List<Integer> size, List<Integer> anchor, String name,
			List<BlueprintCell> palette, int[] cells) {
		/**
		 * A template saves 1 for "block" and 0 for "no block"; a blueprint saves the index of the
		 * cell in the palette, or -1 for nothing.
		 */
		static final Codec<SavedEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.INT.fieldOf("number").forGetter(SavedEntry::number),
				Codec.STRING.fieldOf("kind").forGetter(SavedEntry::kind),
				Codec.INT.listOf(3, 3).fieldOf("size").forGetter(SavedEntry::size),
				Codec.INT.listOf(3, 3).fieldOf("anchor").forGetter(SavedEntry::anchor),
				Codec.STRING.fieldOf("name").forGetter(SavedEntry::name),
				BlueprintCell.lenientList(BlueprintCell.CODEC, BlueprintCell.of(Blocks.AIR.defaultBlockState())).optionalFieldOf("palette", List.of()).forGetter(SavedEntry::palette),
				Codec.INT_STREAM.xmap(IntStream::toArray, IntStream::of).fieldOf("cells").forGetter(SavedEntry::cells))
				.apply(instance, SavedEntry::new));

		static SavedEntry of(Entry entry) {
			Blueprint<?> content = entry.content;
			int[] cells = new int[content.sizeX() * content.sizeY() * content.sizeZ()];
			List<BlueprintCell> palette = new ArrayList<>();
			Map<BlueprintCell, Integer> indices = new LinkedHashMap<>();
			int i = 0;
			for (int x = 0; x < content.sizeX(); x++) {
				for (int y = 0; y < content.sizeY(); y++) {
					for (int z = 0; z < content.sizeZ(); z++) {
						Object cell = content.get(x, y, z);
						if (content.kind() == Blueprint.Kind.TEMPLATE) {
							cells[i++] = Boolean.TRUE.equals(cell) ? 1 : 0;
						} else if (cell == null) {
							cells[i++] = -1;
						} else {
							BlueprintCell blueprintCell = (BlueprintCell) cell;
							cells[i++] = indices.computeIfAbsent(blueprintCell, key -> {
								palette.add(key);
								return palette.size() - 1;
							});
						}
					}
				}
			}
			return new SavedEntry(entry.number, content.kind().name().toLowerCase(Locale.ROOT),
					List.of(content.sizeX(), content.sizeY(), content.sizeZ()),
					List.of(content.anchorX(), content.anchorY(), content.anchorZ()), entry.name, palette, cells);
		}

		/** The entry, or null when it is too large or malformed. */
		Entry toEntry() {
			int sizeX = size.get(0);
			int sizeY = size.get(1);
			int sizeZ = size.get(2);
			if (!fits(sizeX, sizeY, sizeZ) || cells.length != sizeX * sizeY * sizeZ) {
				return null;
			}
			Blueprint<?> content;
			if (kind.equals("template")) {
				Blueprint<Boolean> template = new Blueprint<>(Blueprint.Kind.TEMPLATE, sizeX, sizeY, sizeZ);
				int i = 0;
				for (int x = 0; x < sizeX; x++) {
					for (int y = 0; y < sizeY; y++) {
						for (int z = 0; z < sizeZ; z++) {
							template.set(x, y, z, cells[i++] != 0);
						}
					}
				}
				content = template;
			} else if (kind.equals("blueprint")) {
				Blueprint<BlueprintCell> blueprint = new Blueprint<>(Blueprint.Kind.BLUEPRINT, sizeX, sizeY, sizeZ);
				int i = 0;
				for (int x = 0; x < sizeX; x++) {
					for (int y = 0; y < sizeY; y++) {
						for (int z = 0; z < sizeZ; z++) {
							int index = cells[i++];
							BlueprintCell cell = index >= 0 && index < palette.size() ? palette.get(index) : null;
							blueprint.set(x, y, z, cell == null || cell.state().isAir() ? null : cell);
						}
					}
				}
				content = blueprint;
			} else {
				return null;
			}
			content.setAnchor(anchor.get(0), anchor.get(1), anchor.get(2));
			content.setName(name);
			return new Entry(number, name, content);
		}
	}

	/** The saved form of a player's library. */
	private record SavedLibrary(UUID player, int[] numbers) {
		static final Codec<SavedLibrary> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				UUIDUtil.CODEC.fieldOf("player").forGetter(SavedLibrary::player),
				Codec.INT_STREAM.xmap(IntStream::toArray, IntStream::of).fieldOf("numbers").forGetter(SavedLibrary::numbers))
				.apply(instance, SavedLibrary::new));
	}

	/** The saved form of the store. */
	public static final Codec<BlueprintStore> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.INT.optionalFieldOf("last_number", 0).forGetter(store -> store.lastNumber),
			BlueprintCell.lenientList(SavedEntry.CODEC, null).optionalFieldOf("entries", List.of()).forGetter(BlueprintStore::savedEntries),
			BlueprintCell.lenientList(SavedLibrary.CODEC, null).optionalFieldOf("libraries", List.of()).forGetter(BlueprintStore::savedLibraries))
			.apply(instance, BlueprintStore::new));

	/** The store's place in the overworld's saved data. */
	public static final SavedDataType<BlueprintStore> TYPE = new SavedDataType<>(GoodOldTimes.id("blueprints"), BlueprintStore::new,
			CODEC, null);

	private int lastNumber;
	private final Map<Integer, Entry> entries = new TreeMap<>();
	private final Map<UUID, Set<Integer>> libraries = new HashMap<>();

	/** An empty store. */
	public BlueprintStore() {
	}

	private BlueprintStore(int lastNumber, List<SavedEntry> saved, List<SavedLibrary> savedLibraries) {
		this.lastNumber = lastNumber;
		for (SavedEntry savedEntry : saved) {
			Entry entry = savedEntry.toEntry();
			if (entry == null) {
				GoodOldTimes.LOGGER.warn("Dropped blueprint {} ({}): too large or malformed", savedEntry.number(), savedEntry.name());
			} else {
				entries.put(entry.number, entry);
				this.lastNumber = Math.max(this.lastNumber, entry.number);
			}
		}
		for (SavedLibrary library : savedLibraries) {
			Set<Integer> numbers = libraries.computeIfAbsent(library.player(), player -> new TreeSet<>());
			for (int number : library.numbers()) {
				numbers.add(number);
			}
		}
	}

	/** The world's store, in the overworld's saved data. */
	public static BlueprintStore get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	/** Whether a box of these sizes may be stored. */
	public static boolean fits(int sizeX, int sizeY, int sizeZ) {
		return sizeX > 0 && sizeY > 0 && sizeZ > 0 && sizeX <= MAX_SIZE && sizeY <= MAX_SIZE && sizeZ <= MAX_SIZE;
	}

	/**
	 * Stores a copy of a template ({@link Boolean} cells) or a blueprint ({@link BlueprintCell}
	 * cells) under the next number, with a name unique in the store: its own name, or
	 * {@value #UNNAMED} when it has none; on a taken name, the first free of name_0, name_1… The
	 * copy carries the unique name. Empty when the box is above {@value #MAX_SIZE} on an axis.
	 */
	public OptionalInt store(Blueprint<?> blueprint) {
		if (!fits(blueprint.sizeX(), blueprint.sizeY(), blueprint.sizeZ())) {
			return OptionalInt.empty();
		}
		String name = uniqueName(blueprint.name());
		Blueprint<?> copy = blueprint.copy();
		copy.setName(name);
		int number = ++lastNumber;
		entries.put(number, new Entry(number, name, copy));
		setDirty();
		return OptionalInt.of(number);
	}

	private String uniqueName(String wanted) {
		String name = wanted == null || wanted.isEmpty() ? UNNAMED : wanted;
		Set<String> taken = new HashSet<>();
		entries.values().forEach(entry -> taken.add(entry.name));
		if (!taken.contains(name)) {
			return name;
		}
		int n = 0;
		while (taken.contains(name + "_" + n)) {
			n++;
		}
		return name + "_" + n;
	}

	/** The entry of a number, if the store has it. */
	public Optional<Entry> get(int number) {
		return Optional.ofNullable(entries.get(number));
	}

	/** The entries of a player's library that the store still has, sorted by name. */
	public List<Entry> library(UUID player) {
		return playerLibrary(player).stream()
				.map(entries::get)
				.filter(entry -> entry != null)
				.sorted(Comparator.comparing(Entry::name))
				.toList();
	}

	/** Puts a stored number in a player's library; false when the store has no such number. */
	public boolean addToLibrary(UUID player, int number) {
		if (!entries.containsKey(number)) {
			return false;
		}
		if (playerLibrary(player).add(number)) {
			setDirty();
		}
		return true;
	}

	/** Takes a number out of a player's library; false when it was not there. */
	public boolean removeFromLibrary(UUID player, int number) {
		if (!playerLibrary(player).remove(number)) {
			return false;
		}
		setDirty();
		return true;
	}

	/**
	 * A player's library numbers. The first time a player is asked for, the list is created
	 * holding every number stored so far, as the original's player list started; later entries
	 * join only through {@link #addToLibrary}.
	 */
	private Set<Integer> playerLibrary(UUID player) {
		Set<Integer> numbers = libraries.get(player);
		if (numbers == null) {
			numbers = new TreeSet<>(entries.keySet());
			libraries.put(player, numbers);
			setDirty();
		}
		return numbers;
	}

	private List<SavedEntry> savedEntries() {
		return entries.values().stream().map(SavedEntry::of).toList();
	}

	private List<SavedLibrary> savedLibraries() {
		// An empty list is saved too: a player who emptied it must not start again with every entry.
		return libraries.entrySet().stream()
				.map(library -> new SavedLibrary(library.getKey(), library.getValue().stream().mapToInt(Integer::intValue).toArray()))
				.toList();
	}
}
