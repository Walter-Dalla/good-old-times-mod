package com.goodoldtimes.forestry.apiculture;

import com.goodoldtimes.forestry.apiculture.BeeTables.Mutation;
import com.goodoldtimes.forestry.apiculture.BreedingRule.Conditions;
import com.goodoldtimes.forestry.apiculture.BreedingRule.Rolls;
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

	/** The corner the scan starts from is looked at too. */
	public static Iterable<int[]> scanFromTheCorner(int[] territory) {
		List<int[]> spots = new ArrayList<>();
		spots.add(new int[] {-(territory[0] / 2), -(territory[1] / 2), -(territory[2] / 2)});
		FlowerRule.scan(territory).forEach(spots::add);
		return spots;
	}
}
