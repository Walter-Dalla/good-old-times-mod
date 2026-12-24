package com.goodoldtimes.wirelessredstone.ether;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * The ether of Wireless Redstone, with no game class: which of the 5000 frequencies are on, who
 * transmits and who receives on each, and their names and colours. One object serves all
 * dimensions. The spec is the section "Éter" of {@code docs/modpack/wireless-redstone.md}.
 *
 * <p>An emitter leaves only through {@link #removeTransmitter} or {@link #verifyArea}. There is no
 * call for "its chunk was unloaded" on purpose: an unloaded emitter goes on transmitting.
 *
 * <p>Frequency 0 is "none": adding or removing something on it does nothing. A frequency outside 0
 * to 5000 is a fault of the caller and throws.
 */
public final class Ether {
	/** The highest frequency; the lowest is 1. */
	public static final int MAX_FREQUENCY = 5000;
	/** The frequency of something that is tuned to nothing. */
	public static final int NO_FREQUENCY = 0;
	/** Letters a frequency's name may have. */
	public static final int NAME_LENGTH = 20;
	/** Colours a frequency may have, numbered from 0; {@link FrequencyRule} says which they are. */
	public static final int COLOURS = 14;
	/** The colour of a frequency that has none. */
	public static final int NO_COLOUR = -1;
	/** What {@link #findByName} answers when no frequency has the name. */
	public static final int NOT_FOUND = -1;

	/** Ticks a jammer block waits after loading before it enters the ether. */
	public static final int JAMMER_LOAD_TICKS = 2;
	/** Ticks a transmitter block waits after loading. */
	public static final int TRANSMITTER_LOAD_TICKS = 4;
	/** Ticks a receiver block waits after loading: the last one, so it reads a settled ether. */
	public static final int RECEIVER_LOAD_TICKS = 6;

	/** The place of a wireless block. In a dimension the highest x comes first, then the highest y, then z: the original tells its receivers so. */
	public record Node(String dimension, int x, int y, int z) implements Comparable<Node> {
		private static final Comparator<Node> ORDER = Comparator.comparing(Node::dimension)
				.thenComparing(Comparator.comparingInt(Node::x).thenComparingInt(Node::y).thenComparingInt(Node::z).reversed());

		@Override
		public int compareTo(Node other) {
			return ORDER.compare(this, other);
		}
	}

	/** Told the state of its frequency for each registered receiver; it decides how to reach an unloaded one. */
	@FunctionalInterface
	public interface ReceiverListener {
		void onReceiver(Node node, boolean on);
	}

	/** Told once each time a frequency goes on or off, before its receivers. */
	@FunctionalInterface
	public interface FrequencyListener {
		void onFrequency(int frequency, boolean on);
	}

	/** Answers whether a wireless block tuned to the frequency stands at the node. */
	@FunctionalInterface
	public interface NodeCheck {
		boolean isThere(int frequency, Node node);
	}

	/** One saved emitter. */
	public record Emitter(int frequency, Node node, boolean on) {
	}

	/**
	 * What is saved: the emitters by frequency and place, and the names and colours by frequency.
	 * Receivers and mobile emitters are not saved.
	 */
	public record Snapshot(List<Emitter> emitters, SortedMap<Integer, String> names, SortedMap<Integer, Integer> colours) {
		public Snapshot {
			emitters = List.copyOf(emitters);
			names = Collections.unmodifiableSortedMap(new TreeMap<>(names));
			colours = Collections.unmodifiableSortedMap(new TreeMap<>(colours));
		}
	}

	/** One tuning of a device; compared by identity, so an old one never stands for a newer one. */
	private static final class Mobile {
		final Object key;
		final int frequency;

		Mobile(Object key, int frequency) {
			this.key = key;
			this.frequency = frequency;
		}
	}

	private static final class Frequency {
		final int number;
		final SortedMap<Node, Boolean> emitters = new TreeMap<>();
		final SortedSet<Node> receivers = new TreeSet<>();
		final Set<Mobile> mobiles = new LinkedHashSet<>();
		/** Changes asked for while the receivers were being told, in the order they came. */
		final Deque<Runnable> queued = new ArrayDeque<>();
		boolean notifying;
		boolean on;

		Frequency(int number) {
			this.number = number;
		}
	}

	private final Frequency[] frequencies = new Frequency[MAX_FREQUENCY + 1];
	private final Map<Object, Mobile> mobiles = new HashMap<>();
	private final SortedMap<Integer, String> names = new TreeMap<>();
	private final SortedMap<Integer, Integer> colours = new TreeMap<>();
	private final Set<FrequencyListener> frequencyListeners = new LinkedHashSet<>();
	private ReceiverListener receiverListener = (node, on) -> {
	};

	/** Whether the number is a frequency something can transmit on: 1 to 5000. */
	public static boolean isFrequency(int frequency) {
		return frequency > NO_FREQUENCY && frequency <= MAX_FREQUENCY;
	}

	/** Sets who reaches the receivers. There is one, for all of them. */
	public void setReceiverListener(ReceiverListener listener) {
		receiverListener = listener;
	}

	public void addFrequencyListener(FrequencyListener listener) {
		frequencyListeners.add(listener);
	}

	public void removeFrequencyListener(FrequencyListener listener) {
		frequencyListeners.remove(listener);
	}

	/** Whether anything, in any dimension, transmits on the frequency. */
	public boolean isOn(int frequency) {
		Frequency f = existing(frequency);
		return f != null && f.on;
	}

	/** Puts an emitter on the frequency, or changes the state of the one already there. */
	public void setTransmitter(int frequency, Node node, boolean on) {
		change(frequency, f -> f.emitters.put(node, on));
	}

	/** Takes an emitter out: its block was broken or tuned to another frequency. */
	public void removeTransmitter(int frequency, Node node) {
		change(frequency, f -> f.emitters.remove(node));
	}

	/** Registers a receiver and tells it the present state of the frequency. */
	public void addReceiver(int frequency, Node node) {
		change(frequency, f -> {
			f.receivers.add(node);
			receiverListener.onReceiver(node, f.on);
		});
	}

	/** Takes a receiver out: its block was broken, tuned to another frequency or jammed. */
	public void removeReceiver(int frequency, Node node) {
		change(frequency, f -> f.receivers.remove(node));
	}

	/**
	 * Makes a device transmit on the frequency until {@link #removeMobile}. A device transmits on one
	 * frequency at a time: the one it was on is left.
	 *
	 * @param key whatever identifies the device, by {@code equals}
	 */
	public void addMobile(Object key, int frequency) {
		existing(frequency);
		if (frequency == NO_FREQUENCY) {
			removeMobile(key);
			return;
		}
		// Known before the receivers are told: one of them may stop the device, or tune it once more.
		Mobile mobile = new Mobile(key, frequency);
		leave(mobiles.put(key, mobile));
		change(frequency, f -> {
			// Looked at only now: by the time a queued change runs, the device may have been tuned again or stopped.
			if (mobiles.get(key) == mobile) {
				f.mobiles.add(mobile);
			}
		});
	}

	/** Stops a device; nothing happens when it was not transmitting. */
	public void removeMobile(Object key) {
		leave(mobiles.remove(key));
	}

	private void leave(Mobile mobile) {
		if (mobile != null) {
			change(mobile.frequency, f -> f.mobiles.remove(mobile));
		}
	}

	/**
	 * Drops the emitters of a chunk that have no block any more, and returns them. The original looks
	 * at the chunk with x and z swapped; this looks at the chunk asked for.
	 */
	public List<Emitter> verifyArea(String dimension, int chunkX, int chunkZ, NodeCheck check) {
		List<Emitter> orphans = new ArrayList<>();
		for (Frequency f : frequencies) {
			if (f == null) {
				continue;
			}
			// A copy: taking one out tells receivers, and what they do may change the emitters still to be looked at.
			for (Node node : List.copyOf(f.emitters.keySet())) {
				Boolean on = f.emitters.get(node);
				if (on != null && node.dimension().equals(dimension) && node.x() >> 4 == chunkX && node.z() >> 4 == chunkZ && !check.isThere(f.number, node)) {
					orphans.add(new Emitter(f.number, node, on));
					removeTransmitter(f.number, node);
				}
			}
		}
		return orphans;
	}

	/** The emitters of the frequency and whether each is on. A copy. */
	public SortedMap<Node, Boolean> emitters(int frequency) {
		Frequency f = existing(frequency);
		return f == null ? Collections.emptySortedMap() : new TreeMap<>(f.emitters);
	}

	/** The registered receivers of the frequency. A copy. */
	public SortedSet<Node> receivers(int frequency) {
		Frequency f = existing(frequency);
		return f == null ? Collections.emptySortedSet() : new TreeSet<>(f.receivers);
	}

	/** The keys of the devices that transmit on the frequency. A copy. */
	public Set<Object> mobiles(int frequency) {
		Frequency f = existing(frequency);
		return f == null ? Set.of() : f.mobiles.stream().map(mobile -> mobile.key).collect(Collectors.toCollection(LinkedHashSet::new));
	}

	/** The name of the frequency, empty when it has none. */
	public String name(int frequency) {
		return names.getOrDefault(frequency, "");
	}

	/**
	 * Names a frequency; an empty name takes the name away. The ether itself accepts two frequencies
	 * with one name, as the original: who receives the request refuses it, with {@link #findByName}.
	 *
	 * @return false, changing nothing, when the name is over 20 letters or the frequency is not 1 to 5000
	 */
	public boolean setName(int frequency, String name) {
		if (!isFrequency(frequency) || name.length() > NAME_LENGTH) {
			return false;
		}
		if (name.isEmpty()) {
			names.remove(frequency);
		} else {
			names.put(frequency, name);
		}
		return true;
	}

	/** The lowest frequency with exactly this name, or {@link #NOT_FOUND}. */
	public int findByName(String name) {
		for (Map.Entry<Integer, String> entry : names.entrySet()) {
			if (entry.getValue().equals(name)) {
				return entry.getKey();
			}
		}
		return NOT_FOUND;
	}

	/** The colour of the frequency, 0 to 13, or {@link #NO_COLOUR}. */
	public int colour(int frequency) {
		return colours.getOrDefault(frequency, NO_COLOUR);
	}

	/**
	 * Colours a frequency; {@link #NO_COLOUR} takes the colour away.
	 *
	 * @return false, changing nothing, when there is no such colour or the frequency is not 1 to 5000
	 */
	public boolean setColour(int frequency, int colour) {
		if (!isFrequency(frequency) || colour < NO_COLOUR || colour >= COLOURS) {
			return false;
		}
		if (colour == NO_COLOUR) {
			colours.remove(frequency);
		} else {
			colours.put(frequency, colour);
		}
		return true;
	}

	/** What is to be saved now. */
	public Snapshot snapshot() {
		List<Emitter> emitters = new ArrayList<>();
		for (Frequency f : frequencies) {
			if (f != null) {
				f.emitters.forEach((node, on) -> emitters.add(new Emitter(f.number, node, on)));
			}
		}
		return new Snapshot(emitters, names, colours);
	}

	/**
	 * Replaces emitters, names and colours by saved ones. Receivers and mobile emitters stay, and a
	 * frequency whose state changes by this tells its listeners.
	 */
	public void restore(Snapshot snapshot) {
		for (Frequency f : frequencies) {
			if (f != null) {
				f.emitters.clear();
			}
		}
		names.clear();
		names.putAll(snapshot.names());
		colours.clear();
		colours.putAll(snapshot.colours());
		snapshot.emitters().stream().filter(emitter -> emitter.frequency() != NO_FREQUENCY)
				.forEach(emitter -> frequency(emitter.frequency()).emitters.put(emitter.node(), emitter.on()));
		for (Frequency f : frequencies) {
			if (f != null) {
				refresh(f);
			}
		}
	}

	@FunctionalInterface
	private interface Change {
		void apply(Frequency f);
	}

	/** Applies a change now, or right after the receivers of the frequency have been told, when that is going on. */
	private void change(int number, Change change) {
		if (number == NO_FREQUENCY) {
			return;
		}
		Frequency f = frequency(number);
		if (f.notifying) {
			f.queued.add(() -> change(number, change));
			return;
		}
		change.apply(f);
		refresh(f);
	}

	private void refresh(Frequency f) {
		boolean on = !f.mobiles.isEmpty() || f.emitters.containsValue(true);
		if (on != f.on) {
			f.on = on;
			tell(f);
		}
	}

	private void tell(Frequency f) {
		List.copyOf(frequencyListeners).forEach(listener -> listener.onFrequency(f.number, f.on));
		f.notifying = true;
		try {
			f.receivers.forEach(node -> receiverListener.onReceiver(node, f.on));
		} finally {
			f.notifying = false;
		}
		while (!f.queued.isEmpty()) {
			f.queued.removeFirst().run();
		}
	}

	private Frequency existing(int number) {
		if (number < NO_FREQUENCY || number > MAX_FREQUENCY) {
			throw new IllegalArgumentException("not a frequency: " + number);
		}
		return frequencies[number];
	}

	private Frequency frequency(int number) {
		Frequency f = existing(number);
		if (f == null) {
			f = new Frequency(number);
			frequencies[number] = f;
		}
		return f;
	}
}
