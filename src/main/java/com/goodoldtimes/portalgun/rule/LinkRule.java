package com.goodoldtimes.portalgun.rule;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * The open portals and their links, with no game class: at most one portal per key and colour, and
 * the blue and the orange of one key are linked to each other. The spec is the section "Ligação"
 * of {@code docs/modpack/portal-gun-portais.md}.
 *
 * @param <P> whatever identifies an open portal for the caller
 */
public final class LinkRule<P> {
	private final Map<ChannelKey, EnumMap<PortalColour, P>> open = new LinkedHashMap<>();

	/**
	 * What opening a portal changed.
	 *
	 * @param replaced the previous portal of the same key and colour, to be closed
	 * @param linked   the portal of the other colour the new one is now linked to
	 */
	public record Opened<P>(Optional<P> replaced, Optional<P> linked) {
	}

	/** One open portal, as saved. */
	public record Entry<P>(ChannelKey key, PortalColour colour, P portal) {
	}

	/** Records {@code portal} as the open portal of {@code key} and {@code colour}. */
	public Opened<P> open(ChannelKey key, PortalColour colour, P portal) {
		Objects.requireNonNull(portal, "portal");
		EnumMap<PortalColour, P> pair = open.computeIfAbsent(key, k -> new EnumMap<>(PortalColour.class));
		P previous = pair.put(colour, portal);
		if (portal.equals(previous)) {
			previous = null;
		}
		return new Opened<>(Optional.ofNullable(previous), Optional.ofNullable(pair.get(colour.other())));
	}

	/** Forgets the portal of {@code key} and {@code colour}; returns it, if one was open. */
	public Optional<P> close(ChannelKey key, PortalColour colour) {
		EnumMap<PortalColour, P> pair = open.get(key);
		if (pair == null) {
			return Optional.empty();
		}
		P removed = pair.remove(colour);
		if (pair.isEmpty()) {
			open.remove(key);
		}
		return Optional.ofNullable(removed);
	}

	/** Forgets both portals of {@code key} (the gun's reset); returns them, blue first. */
	public List<P> closeKey(ChannelKey key) {
		EnumMap<PortalColour, P> pair = open.remove(key);
		return pair == null ? List.of() : List.copyOf(pair.values());
	}

	/** The portal of the other colour of {@code key}, if one is open. */
	public Optional<P> linked(ChannelKey key, PortalColour colour) {
		return portal(key, colour.other());
	}

	/** The open portal of {@code key} and {@code colour}, if any. */
	public Optional<P> portal(ChannelKey key, PortalColour colour) {
		EnumMap<PortalColour, P> pair = open.get(key);
		return pair == null ? Optional.empty() : Optional.ofNullable(pair.get(colour));
	}

	/** Bit 1 when the blue portal of {@code key} is open, bit 2 when the orange one is. */
	public int mask(ChannelKey key) {
		EnumMap<PortalColour, P> pair = open.get(key);
		int mask = 0;
		if (pair != null) {
			for (PortalColour colour : pair.keySet()) {
				mask |= colour.bit();
			}
		}
		return mask;
	}

	/** Every open portal, keys in the order they were first opened, blue before orange. */
	public List<Entry<P>> entries() {
		List<Entry<P>> entries = new ArrayList<>();
		open.forEach((key, pair) -> pair.forEach((colour, portal) -> entries.add(new Entry<>(key, colour, portal))));
		return List.copyOf(entries);
	}
}
