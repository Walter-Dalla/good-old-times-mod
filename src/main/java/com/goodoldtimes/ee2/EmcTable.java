package com.goodoldtimes.ee2;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.MalformedJsonException;

/**
 * The value (EMC) of each item, by id. The shipped file is written by {@code tools/ee2-emc-table.py}; an
 * error in it stops the game at start, naming the entry.
 */
public final class EmcTable {
	private static final String PATH = "/data/good-old-times/ee2/emc.json";
	/** Durability of a Klein star in the original, which showed its charge as damage. */
	private static final int KLEIN_MAX_DAMAGE = 1001;

	private final Map<String, Entry> entries;
	private final List<Entry> listed;

	/**
	 * One item with a value. {@code legacyId} and {@code legacyMeta} are its place in the original's scan of
	 * results; {@code listed} is false when that scan never reaches it.
	 */
	public record Entry(String id, int emc, int legacyId, int legacyMeta, boolean listed) {
	}

	private EmcTable(Map<String, Entry> entries) {
		this.entries = Map.copyOf(entries);
		this.listed = entries.values().stream()
				.filter(Entry::listed)
				.sorted(Comparator.comparingInt(Entry::legacyId).thenComparingInt(Entry::legacyMeta).thenComparing(Entry::id))
				.toList();
	}

	/** The shipped table, read once. */
	public static EmcTable get() {
		return Shipped.TABLE;
	}

	/** Reads a table; throws {@link IllegalStateException} when an entry is not what the format asks. */
	public static EmcTable parse(Reader json) {
		Map<String, Entry> entries = new HashMap<>();
		try (JsonReader reader = new JsonReader(json)) {
			reader.beginObject();
			while (reader.hasNext()) {
				String id = reader.nextName();
				Entry entry;
				try {
					entry = entry(id, reader);
				} catch (IllegalStateException | MalformedJsonException e) {
					throw new IllegalStateException("EMC table, " + id + ": " + e.getMessage(), e);
				}
				if (entries.put(id, entry) != null) {
					throw new IllegalStateException("EMC table, " + id + ": given twice");
				}
			}
			reader.endObject();
		} catch (IOException e) {
			throw new IllegalStateException("EMC table: " + e.getMessage(), e);
		}
		return new EmcTable(entries);
	}

	/** Value of an undamaged item; 0 = it has none. */
	public int base(String id) {
		Entry entry = entries.get(id);
		return entry == null ? 0 : entry.emc();
	}

	/** Value of a damaged item. The arithmetic is the original's, in float: another order of operations rounds differently. */
	public static int worn(int base, int damage, int maxDamage) {
		if (damage == 0 || maxDamage == 0) {
			return base;
		}
		return (int) (base * ((float) (maxDamage - damage) / maxDamage));
	}

	/**
	 * Value of a Klein star. The original valued it by the damage that showed its charge, and an empty star
	 * had damage 0: empty it is worth the whole base, and with points only the fraction they fill.
	 */
	public static int klein(int base, long points, long capacity) {
		if (points == 0) {
			return base;
		}
		int damage = points > capacity ? 1 : (int) (KLEIN_MAX_DAMAGE - points / (capacity / 1000));
		return worn(base, damage, KLEIN_MAX_DAMAGE);
	}

	/** The entries the scan of results reaches, in its order: ascending (legacyId, legacyMeta). */
	public List<Entry> listed() {
		return listed;
	}

	private static Entry entry(String id, JsonReader reader) throws IOException {
		Integer emc = null;
		int[] order = null;
		Boolean listed = null;
		reader.beginObject();
		while (reader.hasNext()) {
			String field = reader.nextName();
			switch (field) {
				case "emc" -> {
					refuseRepeat(emc, field);
					emc = integer(reader, field);
				}
				case "order" -> {
					refuseRepeat(order, field);
					reader.beginArray();
					order = new int[] {integer(reader, field), integer(reader, field)};
					reader.endArray();
				}
				case "listed" -> {
					refuseRepeat(listed, field);
					listed = reader.nextBoolean();
				}
				default -> throw new IllegalStateException("unknown field " + field);
			}
		}
		reader.endObject();
		if (emc == null || order == null || listed == null) {
			throw new IllegalStateException("needs emc, order and listed");
		}
		if (emc <= 0) {
			throw new IllegalStateException("emc must be above 0, not " + emc);
		}
		return new Entry(id, emc, order[0], order[1], listed);
	}

	private static void refuseRepeat(Object value, String field) {
		if (value != null) {
			throw new IllegalStateException(field + " given twice");
		}
	}

	/** An integer written as a number: {@link JsonReader#nextInt} would also take "8" and 8.0. */
	private static int integer(JsonReader reader, String field) throws IOException {
		if (reader.peek() != JsonToken.NUMBER) {
			throw new IllegalStateException(field + " must be an integer");
		}
		String text = reader.nextString();
		try {
			return Integer.parseInt(text);
		} catch (NumberFormatException e) {
			throw new IllegalStateException(field + " must be an integer, not " + text, e);
		}
	}

	/** Holds the shipped table: read at the first {@link #get()}, so a test of {@link #parse} does not need it. */
	private static final class Shipped {
		private static final EmcTable TABLE = read();

		private static EmcTable read() {
			try (InputStream stream = EmcTable.class.getResourceAsStream(PATH)) {
				if (stream == null) {
					throw new IllegalStateException("EMC table: " + PATH + " is not in the jar");
				}
				return parse(new InputStreamReader(stream, StandardCharsets.UTF_8));
			} catch (IOException e) {
				throw new IllegalStateException("EMC table: " + e.getMessage(), e);
			}
		}
	}
}
