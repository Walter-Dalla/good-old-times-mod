package com.goodoldtimes.ic2.energy;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Hand-written nodes and a map-backed topology for the network tests. The fakes hold no rule of
 * their own: they only answer what they were configured with and record what they received.
 */
final class EuFakes {
	private EuFakes() {
	}

	/** A topology that is a plain map; removing an entry does not tell the network. */
	static final class Grid implements EuTopology {
		final Map<EuPos, EuNode> nodes = new HashMap<>();

		@Override
		public EuNode at(EuPos pos) {
			return nodes.get(pos);
		}

		<N extends EuNode> N put(EuPos pos, N node) {
			nodes.put(pos, node);
			return node;
		}
	}

	/** Records every shock call. */
	static final class Shocks implements EuListener {
		final List<Map<EuPos, Integer>> calls = new ArrayList<>();

		@Override
		public void shock(Map<EuPos, Integer> excess) {
			calls.add(Map.copyOf(excess));
		}
	}

	/** Emits through the configured faces only, accepts nothing. */
	static final class Source implements EuSource {
		final int maxOutput;
		final Set<EuSide> emitting;

		Source(int maxOutput, EuSide... emitting) {
			this.maxOutput = maxOutput;
			this.emitting = emitting.length == 0 ? EnumSet.allOf(EuSide.class) : EnumSet.of(emitting[0], emitting);
		}

		@Override
		public int maxOutput() {
			return maxOutput;
		}

		@Override
		public boolean emitsTo(EuSide side, EuNode receiver) {
			return emitting.contains(side);
		}

		@Override
		public boolean acceptsFrom(EuSide side, EuNode emitter) {
			return false;
		}
	}

	/** Accepts on every face; records each packet and returns a configured remainder. */
	static final class Sink implements EuSink {
		boolean demands = true;
		int remainder;
		final List<Integer> received = new ArrayList<>();
		final List<EuSide> faces = new ArrayList<>();
		/** Run inside {@code inject}, to act as the world would (a sink blowing up). */
		Runnable onInject = () -> {
		};

		@Override
		public boolean demands() {
			return demands;
		}

		@Override
		public int inject(EuSide from, int amount) {
			received.add(amount);
			faces.add(from);
			onInject.run();
			return remainder;
		}

		int total() {
			return received.stream().mapToInt(Integer::intValue).sum();
		}

		@Override
		public boolean emitsTo(EuSide side, EuNode receiver) {
			return false;
		}

		@Override
		public boolean acceptsFrom(EuSide side, EuNode emitter) {
			return true;
		}
	}

	/** A cable with the numbers of a {@link CableType}, linked on every face. */
	static final class Cable implements EuConductor {
		final CableType type;
		int insulationRemovals;
		int conductorRemovals;

		Cable(CableType type) {
			this.type = type;
		}

		@Override
		public double loss() {
			return type.loss();
		}

		@Override
		public int insulationAbsorption() {
			return type.insulationAbsorption();
		}

		@Override
		public int insulationBreakdown() {
			return CableType.INSULATION_BREAKDOWN;
		}

		@Override
		public int conductorBreakdown() {
			return type.conductorBreakdown();
		}

		@Override
		public void removeInsulation() {
			insulationRemovals++;
		}

		@Override
		public void removeConductor() {
			conductorRemovals++;
		}

		@Override
		public boolean emitsTo(EuSide side, EuNode receiver) {
			return true;
		}

		@Override
		public boolean acceptsFrom(EuSide side, EuNode emitter) {
			return true;
		}
	}

	static EuPos at(int x) {
		return new EuPos(x, 0, 0);
	}

	/** Cables at x = 1 … count, all of {@code type}; returns them in that order. */
	static List<Cable> line(Grid grid, CableType type, int count) {
		List<Cable> cables = new ArrayList<>();
		for (int x = 1; x <= count; x++) {
			cables.add(grid.put(at(x), new Cable(type)));
		}
		return cables;
	}
}
