package com.goodoldtimes.forestry.apiculture;

import com.goodoldtimes.forestry.apiculture.BeeTables.Ee2Block;
import com.goodoldtimes.forestry.apiculture.BeeTables.Ee2Requirement;
import com.goodoldtimes.forestry.apiculture.BeeTables.Mutation;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;
import com.goodoldtimes.forestry.apiculture.Genome.Pair;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** What the young of a queen inherit from her and from her mate, and when a side of them mutates. */
public final class BreedingRule {
	/** The chance the bee rules draw from. */
	public interface Rolls {
		boolean coin();

		/** A whole number from 0 to {@code bound} - 1. */
		int below(int bound);

		void shuffle(List<?> list);
	}

	/** What Equivalent Exchange 2 has around the apiary. */
	public interface Ee2Site {
		/** The sides of the apiary where a relay counts, in the order they are tried: east, west, south, north. */
		int SIDES = 4;

		/** Whether the apiary stands on this block. */
		boolean below(Ee2Block block);

		/**
		 * Takes this much scaled EMC, all or nothing, from the relay on {@code side}, 0 to 3. False when it is short, or
		 * when there is no relay of exactly this level there.
		 */
		boolean take(int side, int relay, int scaled);
	}

	/** A place with nothing of Equivalent Exchange 2 around. */
	private static final Ee2Site NO_EE2 = new Ee2Site() {
		@Override
		public boolean below(Ee2Block block) {
			return false;
		}

		@Override
		public boolean take(int side, int relay, int scaled) {
			return false;
		}
	};

	/**
	 * Where and when the young are born: which biomes of 1.2.5 the one here stands for ({@link #BIOMES_125}),
	 * the day of the month and the month, both from 1, of the computer's date, and what Equivalent Exchange 2 has there.
	 */
	public record Conditions(Set<String> biomes125, int day, int month, Ee2Site ee2) {
		public Conditions {
			biomes125 = Set.copyOf(biomes125);
		}

		/** With nothing of Equivalent Exchange 2 around. */
		public Conditions(Set<String> biomes125, int day, int month) {
			this(biomes125, day, month, NO_EE2);
		}
	}

	/** The names of 1.2.5 that the mutations ask for: the only ones worth answering in {@link Conditions}. */
	public static final List<String> BIOMES_125 = BeeTables.MUTATIONS.stream().flatMap(row -> row.biomes().stream()).distinct().toList();

	private static final List<Mutation> REGISTERED = BeeTables.MUTATIONS.stream().filter(Mutation::registered).toList();

	private BreedingRule() {
	}

	/** The one princess a queen leaves. {@code mutated} gets the id of each mutation that happens. */
	public static Genome princess(Genome queen, Genome mate, Conditions at, Rolls rolls, Consumer<String> mutated) {
		return offspring(queen, mate, at, rolls, mutated);
	}

	/** The drones a queen leaves: as many as her active fertility, at least one. */
	public static List<Genome> drones(Genome queen, Genome mate, Conditions at, Rolls rolls, Consumer<String> mutated) {
		List<Genome> drones = new ArrayList<>();
		for (int i = brood(queen.fertility()); i > 0; i--) {
			drones.add(offspring(queen, mate, at, rolls, mutated));
		}
		return List.copyOf(drones);
	}

	static int brood(int fertility) {
		return Math.max(1, fertility);
	}

	/** One of the young. Each rolls its own mutations, one for the queen's side and one for the mate's. */
	public static Genome offspring(Genome queen, Genome mate, Conditions at, Rolls rolls, Consumer<String> mutated) {
		Genome queenSide = side(queen, mutation(queen, mate, at, rolls), mutated);
		Genome mateSide = side(mate, mutation(mate, queen, at, rolls), mutated);
		return cross(queenSide, mateSide, rolls);
	}

	/** A side that mutates gives nothing of the parent: it becomes the pure template of the result. */
	private static Genome side(Genome parent, Mutation mutation, Consumer<String> mutated) {
		if (mutation == null) {
			return parent;
		}
		mutated.accept(mutation.id());
		return Genome.template(mutation.result());
	}

	/** The mutation of the side of {@code own}, or null. The places in the pair count here, not which allele is active. */
	static Mutation mutation(Genome own, Genome other, Conditions at, Rolls rolls) {
		boolean ownFirst = rolls.coin();
		String a = (ownFirst ? own : other).pair(Gene.SPECIES).primary();
		String b = (ownFirst ? other : own).pair(Gene.SPECIES).secondary();
		List<Mutation> order = new ArrayList<>(REGISTERED);
		rolls.shuffle(order);
		for (Mutation mutation : order) {
			// a relay pays before the roll, so a roll that failed would not give the cost back
			if (applies(mutation, a, b, at) && paid(mutation.ee2(), at.ee2()) && rolls.below(100) < mutation.chance()) {
				return mutation;
			}
		}
		return null;
	}

	static boolean applies(Mutation mutation, String a, String b, Conditions at) {
		boolean parents = mutation.a().equals(a) && mutation.b().equals(b) || mutation.a().equals(b) && mutation.b().equals(a);
		return parents && inBiome(mutation.biomes(), at) && inSeason(mutation.fromToDayMonth(), at);
	}

	/** The block is looked at first; then the first relay that has the whole cost loses it. */
	static boolean paid(Ee2Requirement asked, Ee2Site site) {
		if (asked == null) {
			return true;
		}
		if (!site.below(asked.blockBelow())) {
			return false;
		}
		for (int side = 0; side < Ee2Site.SIDES; side++) {
			if (site.take(side, asked.relay(), asked.relayCharge())) {
				return true;
			}
		}
		return false;
	}

	private static boolean inBiome(List<String> biomes, Conditions at) {
		return biomes.isEmpty() || !Collections.disjoint(biomes, at.biomes125());
	}

	/** Both the first and the last day count. */
	private static boolean inSeason(int[] fromToDayMonth, Conditions at) {
		if (fromToDayMonth.length == 0) {
			return true;
		}
		int today = dayOfYear(at.day(), at.month());
		return today >= dayOfYear(fromToDayMonth[0], fromToDayMonth[1]) && today <= dayOfYear(fromToDayMonth[2], fromToDayMonth[3]);
	}

	/** Grows with the date; good only to compare. */
	private static int dayOfYear(int day, int month) {
		return month * 31 + day;
	}

	/** Gene by gene, one allele of each side, and which of the two comes first in the pair. */
	static Genome cross(Genome queenSide, Genome mateSide, Rolls rolls) {
		List<Pair> pairs = new ArrayList<>();
		for (Gene gene : Gene.values()) {
			String fromQueen = either(queenSide.pair(gene), rolls);
			String fromMate = either(mateSide.pair(gene), rolls);
			pairs.add(rolls.coin() ? new Pair(fromQueen, fromMate) : new Pair(fromMate, fromQueen));
		}
		return new Genome(pairs);
	}

	private static String either(Pair pair, Rolls rolls) {
		return rolls.coin() ? pair.primary() : pair.secondary();
	}
}
