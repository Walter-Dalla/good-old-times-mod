package com.goodoldtimes.forestry.apiculture;

import com.goodoldtimes.forestry.apiculture.BeeRule.Status;
import com.goodoldtimes.forestry.apiculture.BeeTables.Ee2Block;
import com.goodoldtimes.forestry.apiculture.BeeTables.Mutation;
import com.goodoldtimes.forestry.apiculture.BeeTables.Product;
import com.goodoldtimes.forestry.apiculture.BeeTables.Species;
import com.goodoldtimes.forestry.apiculture.BreedingRule.Conditions;
import com.goodoldtimes.forestry.apiculture.BreedingRule.Ee2Site;
import com.goodoldtimes.forestry.apiculture.BreedingRule.Rolls;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Humidity;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;
import com.goodoldtimes.forestry.apiculture.Genome.Pair;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Wrong bee rules, planted to show that the comparison catches them. In the package of the rules, to reach their steps. */
public final class Faults {
	private Faults() {
	}

	/** The first of the pair always counts, whichever is dominant. */
	public static Pair primaryIsActive(Genome genome, Gene gene) {
		return genome.pair(gene);
	}

	/** A side that mutates changes its species and keeps the other genes of the parent. */
	public static Genome onlyTheSpeciesMutates(Genome queen, Genome mate, Conditions at, Rolls rolls, Consumer<String> mutated) {
		Genome queenSide = side(queen, BreedingRule.mutation(queen, mate, at, rolls), mutated);
		Genome mateSide = side(mate, BreedingRule.mutation(mate, queen, at, rolls), mutated);
		return BreedingRule.cross(queenSide, mateSide, rolls);
	}

	private static Genome side(Genome parent, Mutation mutation, Consumer<String> mutated) {
		if (mutation == null) {
			return parent;
		}
		mutated.accept(mutation.id());
		List<Pair> pairs = new ArrayList<>(parent.pairs());
		pairs.set(Gene.SPECIES.ordinal(), new Pair(mutation.result(), mutation.result()));
		return new Genome(pairs);
	}

	/** The chance is drawn before the block and the relay are looked at. */
	public static Genome rolledBeforeTheRelayPays(Genome queen, Genome mate, Conditions at, Rolls rolls, Consumer<String> mutated) {
		Genome queenSide = pure(queen, rolledFirst(queen, mate, at, rolls), mutated);
		Genome mateSide = pure(mate, rolledFirst(mate, queen, at, rolls), mutated);
		return BreedingRule.cross(queenSide, mateSide, rolls);
	}

	private static Mutation rolledFirst(Genome own, Genome other, Conditions at, Rolls rolls) {
		boolean ownFirst = rolls.coin();
		String a = (ownFirst ? own : other).pair(Gene.SPECIES).primary();
		String b = (ownFirst ? other : own).pair(Gene.SPECIES).secondary();
		List<Mutation> order = new ArrayList<>(BeeTables.MUTATIONS.stream().filter(Mutation::registered).toList());
		rolls.shuffle(order);
		for (Mutation mutation : order) {
			if (BreedingRule.applies(mutation, a, b, at) && rolls.below(100) < mutation.chance() && BreedingRule.paid(mutation.ee2(), at.ee2())) {
				return mutation;
			}
		}
		return null;
	}

	private static Genome pure(Genome parent, Mutation mutation, Consumer<String> mutated) {
		if (mutation == null) {
			return parent;
		}
		mutated.accept(mutation.id());
		return Genome.template(mutation.result());
	}

	/** When both sides mutate, the relay pays for the first alone. */
	public static Genome onlyOneSidePays(Genome queen, Genome mate, Conditions at, Rolls rolls, Consumer<String> mutated) {
		boolean[] paid = new boolean[1];
		Ee2Site once = new Ee2Site() {
			@Override
			public boolean below(Ee2Block block) {
				return at.ee2().below(block);
			}

			@Override
			public boolean take(int side, int relay, int scaled) {
				paid[0] = paid[0] || at.ee2().take(side, relay, scaled);
				return paid[0];
			}
		};
		return BreedingRule.offspring(queen, mate, new Conditions(at.biomes125(), at.day(), at.month(), once), rolls, mutated);
	}

	/** A relay of level 3 also serves where one of level 2 is asked for. */
	public static Ee2Site aHigherRelayServes(Ee2Site site) {
		return new Ee2Site() {
			@Override
			public boolean below(Ee2Block block) {
				return site.below(block);
			}

			@Override
			public boolean take(int side, int relay, int scaled) {
				return site.take(side, relay, scaled) || relay < 3 && site.take(side, 3, scaled);
			}
		};
	}

	/** The corner the scan starts from is looked at too. */
	public static Iterable<int[]> scanFromTheCorner(int[] territory) {
		List<int[]> spots = new ArrayList<>();
		spots.add(new int[] {-(territory[0] / 2), -(territory[1] / 2), -(territory[2] / 2)});
		FlowerRule.scan(territory).forEach(spots::add);
		return spots;
	}

	/** The night is noticed before the rain. */
	public static Status nightBeforeRain(Genome genome, BeeRule.World at) {
		return !at.day() && !genome.nocturnal() ? Status.NOT_DAY : BeeRule.working(genome, at);
	}

	/** The half of an odd chance is rounded up. */
	public static List<Product> halfRoundedUp(Genome genome, boolean jubilantPrimary, boolean jubilantSecondary, Rolls rolls) {
		Species primary = BeeTables.SPECIES.get(genome.species());
		List<Product> made = new ArrayList<>();
		primary.products().forEach(product -> roll(product, product.chance(), genome, rolls, made));
		BeeTables.SPECIES.get(genome.inactive(Gene.SPECIES)).products()
				.forEach(product -> roll(product, Math.round(product.chance() / 2F), genome, rolls, made));
		if (jubilantPrimary && jubilantSecondary) {
			primary.specialties().forEach(product -> roll(product, product.chance(), genome, rolls, made));
		}
		return made;
	}

	private static void roll(Product product, int chance, Genome genome, Rolls rolls, List<Product> made) {
		if (rolls.below(100) < chance * genome.speed()) {
			made.add(product);
		}
	}

	/** A species is jubilant wherever a pure bee of hers works: her tolerances count. */
	public static boolean jubilantWhereSheWorks(String species, Temperature at, Humidity atHumidity) {
		return ClimateRule.accepts(Genome.template(species), at, atHumidity);
	}

	/** The spot is drawn z first. */
	public static int[] spotDrawnBackwards(int[] territory, Rolls rolls) {
		int[] spot = FlowerRule.randomSpot(new int[] {territory[2], territory[1], territory[0]}, rolls);
		return new int[] {spot[2], spot[1], spot[0]};
	}

	/** One stage at a time. */
	public static int wartByOne(int age) {
		return age >= 3 ? -1 : age + 1;
	}
}
