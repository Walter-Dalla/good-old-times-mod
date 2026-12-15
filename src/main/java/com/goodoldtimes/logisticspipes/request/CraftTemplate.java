package com.goodoldtimes.logisticspipes.request;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * What a crafting pipe asks for and what one craft gives.
 * Spec: {@code docs/modpack/logistics-pipes-pedidos.md}.
 *
 * @param inputs      the {@link #INPUTS} slots in order, empty ones too
 * @param resultCount results of one craft, at least 1
 * @param satellite   the router the last inputs go to; null when they go to the crafter
 */
public record CraftTemplate<K>(List<Input<K>> inputs, K result, int resultCount, @Nullable UUID satellite) {
	/** Input slots of a template. */
	public static final int INPUTS = 9;
	/** The first slot whose input goes to the satellite, when there is one. */
	private static final int FIRST_SATELLITE_INPUT = 6;

	/**
	 * One input slot.
	 *
	 * @param item  what one craft takes; null when the slot is empty
	 * @param count how many; 0 when empty
	 */
	public record Input<K>(@Nullable K item, int count) {
		/** An empty slot. */
		public static <K> Input<K> empty() {
			return new Input<>(null, 0);
		}

		boolean isEmpty() {
			return item == null || count < 1;
		}
	}

	public CraftTemplate {
		inputs = List.copyOf(inputs);
		if (inputs.size() != INPUTS) {
			throw new IllegalArgumentException("inputs: " + inputs.size());
		}
		if (resultCount < 1) {
			throw new IllegalArgumentException("resultCount below 1: " + resultCount);
		}
	}

	/** The router an input slot's items are delivered to. */
	UUID destination(int slot, UUID crafter) {
		return satellite != null && slot >= FIRST_SATELLITE_INPUT ? satellite : crafter;
	}

	/**
	 * The same inputs with equal items summed in the first slot that holds them and the empty
	 * slots moved to the end. The list keeps its size.
	 */
	public static <K> List<Input<K>> compact(List<Input<K>> inputs) {
		Map<K, Integer> totals = new LinkedHashMap<>();
		for (Input<K> input : inputs) {
			if (!input.isEmpty()) {
				totals.merge(input.item(), input.count(), Integer::sum);
			}
		}
		List<Input<K>> compacted = new ArrayList<>(inputs.size());
		totals.forEach((item, count) -> compacted.add(new Input<>(item, count)));
		while (compacted.size() < inputs.size()) {
			compacted.add(Input.empty());
		}
		return compacted;
	}
}
