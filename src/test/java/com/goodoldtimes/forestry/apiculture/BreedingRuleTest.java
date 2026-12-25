package com.goodoldtimes.forestry.apiculture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.apiculture.BeeTables.Ee2Block;
import com.goodoldtimes.forestry.apiculture.BeeTables.Mutation;
import com.goodoldtimes.forestry.apiculture.BreedingRule.Conditions;
import com.goodoldtimes.forestry.apiculture.BreedingRule.Ee2Site;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;
import com.goodoldtimes.forestry.apiculture.Genome.Pair;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class BreedingRuleTest {
	private static final Conditions NOWHERE = new Conditions(Set.of(), 1, 1);
	/** Too high for every chance of the tables. */
	private static final int MISS = 99;

	private final List<String> mutated = new ArrayList<>();

	/** Rolls written in advance. When a script runs out, a coin is true and a number is the highest one. */
	static final class ScriptedRolls implements BreedingRule.Rolls {
		private final Deque<Boolean> coins = new ArrayDeque<>();
		private final Deque<Integer> numbers = new ArrayDeque<>();
		private final List<Integer> bounds = new ArrayList<>();
		private String first = "";
		private int coinsUsed;

		/** T for true, F for false. */
		ScriptedRolls coins(String script) {
			script.chars().forEach(coin -> coins.add(coin == 'T'));
			return this;
		}

		ScriptedRolls numbers(int... script) {
			IntStream.of(script).forEach(numbers::add);
			return this;
		}

		/** The shuffle keeps the order, but for this mutation, which goes to the front. */
		ScriptedRolls first(String mutation) {
			first = mutation;
			return this;
		}

		int coinsUsed() {
			return coinsUsed;
		}

		/** The bound of each number asked for, in order. */
		List<Integer> bounds() {
			return bounds;
		}

		@Override
		public boolean coin() {
			coinsUsed++;
			return coins.isEmpty() || coins.remove();
		}

		@Override
		public int below(int bound) {
			bounds.add(bound);
			return numbers.isEmpty() ? bound - 1 : numbers.remove();
		}

		@Override
		public void shuffle(List<?> list) {
			for (int i = 0; i < list.size(); i++) {
				if (((Mutation) list.get(i)).id().equals(first)) {
					Collections.rotate(list.subList(0, i + 1), 1);
				}
			}
		}
	}

	/** A genome whose sides are the pure templates of two species. */
	private static Genome hybrid(String primary, String secondary) {
		List<Pair> pairs = new ArrayList<>();
		for (Gene gene : Gene.values()) {
			pairs.add(new Pair(Genome.template(primary).pair(gene).primary(), Genome.template(secondary).pair(gene).primary()));
		}
		return new Genome(pairs);
	}

	private Genome offspring(Genome queen, Genome mate, Conditions at, ScriptedRolls rolls) {
		return BreedingRule.offspring(queen, mate, at, rolls, mutated::add);
	}

	/** An apiary on a matter block, by its metadata, with a relay on each side: its level, 0 for none, and its stock. */
	private record Around(int metaBelow, int[]... relays) implements Ee2Site {
		@Override
		public boolean below(Ee2Block block) {
			return block.equals(new Ee2Block("ee_stone", metaBelow));
		}

		@Override
		public boolean take(int side, int relay, int scaled) {
			if (relays[side][0] != relay || relays[side][1] < scaled) {
				return false;
			}
			relays[side][1] -= scaled;
			return true;
		}

		List<Integer> stocks() {
			return Stream.of(relays).map(relay -> relay[1]).toList();
		}
	}

	/** Every block and relay a mutation may ask for, with stock to spare. */
	private static Around plenty(Mutation mutation) {
		return new Around(mutation.ee2() == null ? 0 : mutation.ee2().blockBelow().meta(), new int[] {2, Integer.MAX_VALUE},
				new int[] {3, Integer.MAX_VALUE}, new int[2], new int[2]);
	}

	/** The ids of the mutations that happened to one of the young of two pure parents. */
	private List<String> tried(String queen, String mate, Conditions at, ScriptedRolls rolls) {
		mutated.clear();
		offspring(Genome.template(queen), Genome.template(mate), at, rolls);
		return List.copyOf(mutated);
	}

	@Test
	void withoutAMutationEachGeneComesFromTheScriptedSidesInTheScriptedOrder() {
		Genome queen = hybrid("noble", "steadfast");
		Genome mate = hybrid("wintry", "ended");
		// two coins for the parents of each mutation, then three for each gene
		ScriptedRolls rolls = new ScriptedRolls().coins("TT").coins("TTT").coins("TFT").coins("FTF").coins("FFF").coins("TTF");
		Genome young = offspring(queen, mate, NOWHERE, rolls);
		assertEquals(List.of(), mutated);
		assertEquals(new Pair("noble", "wintry"), young.pair(Gene.SPECIES));
		assertEquals(new Pair(queen.pair(Gene.SPEED).primary(), mate.pair(Gene.SPEED).secondary()), young.pair(Gene.SPEED));
		assertEquals(new Pair("lifespan_short", "lifespan_normal"), young.pair(Gene.LIFESPAN));
		assertEquals(new Pair("fertility_normal", "fertility_normal"), young.pair(Gene.FERTILITY));
		assertEquals(new Pair("tolerance_up_1", "tolerance_none"), young.pair(Gene.TEMPERATURE_TOLERANCE));
		assertEquals(2 + 3 * Gene.values().length, rolls.coinsUsed());
	}

	@Test
	void theThirdCoinOrdersThePair() {
		Genome queen = Genome.template("noble");
		Genome mate = Genome.template("ended");
		assertEquals(new Pair("noble", "ended"), offspring(queen, mate, NOWHERE, new ScriptedRolls().coins("TT" + "FFT")).pair(Gene.SPECIES));
		assertEquals(new Pair("ended", "noble"), offspring(queen, mate, NOWHERE, new ScriptedRolls().coins("TT" + "TTF")).pair(Gene.SPECIES));
	}

	@Test
	void aSideThatMutatesIsThePureTemplateOnThatSideOnly() {
		Genome queen = hybrid("diligent", "steadfast");
		Genome mate = hybrid("wintry", "cultivated");
		// the queen's side pairs diligent (her first) with cultivated (his second); his pairs wintry with steadfast: nothing
		ScriptedRolls rolls = new ScriptedRolls().coins("TT").numbers(0);
		Genome young = offspring(queen, mate, NOWHERE, rolls);
		assertEquals(List.of("unweary_a"), mutated);
		Genome unweary = Genome.template("unweary");
		for (Gene gene : Gene.values()) {
			assertEquals(new Pair(unweary.pair(gene).primary(), mate.pair(gene).primary()), young.pair(gene), gene.key());
		}
	}

	@Test
	void theMatesSideMutatesOnItsOwnRoll() {
		Genome young = offspring(Genome.template("forest"), Genome.template("meadows"), NOWHERE, new ScriptedRolls().numbers(MISS, 0));
		assertEquals(List.of("common_a"), mutated);
		Genome common = Genome.template("common");
		for (Gene gene : Gene.values()) {
			assertEquals(new Pair(Genome.template("forest").pair(gene).primary(), common.pair(gene).primary()), young.pair(gene), gene.key());
		}
	}

	@Test
	void theFirstOfOneAndTheSecondOfTheOtherAreRolledWhateverIsActive() {
		// noble is recessive and first, majestic dominant and second: majestic is active
		Genome queen = hybrid("noble", "majestic");
		assertEquals("majestic", queen.species());
		Genome mate = hybrid("ended", "cultivated");
		// a coin of true takes her first and his second: noble with cultivated
		assertEquals("majestic_a", BreedingRule.mutation(queen, mate, NOWHERE, new ScriptedRolls().coins("T").numbers(0)).id());
		// a coin of false takes his first and her second: ended with majestic, which gives nothing
		assertNull(BreedingRule.mutation(queen, mate, NOWHERE, new ScriptedRolls().coins("F").numbers(0)));
	}

	@Test
	void theChanceIsBeatenOnlyBelowIt() {
		assertEquals(List.of("common_a"), tried("forest", "meadows", NOWHERE, new ScriptedRolls().numbers(14, MISS)));
		assertEquals(List.of(), tried("forest", "meadows", NOWHERE, new ScriptedRolls().numbers(15, MISS)));
		assertEquals(List.of("common_a"), tried("meadows", "forest", NOWHERE, new ScriptedRolls().numbers(14, MISS)), "the order of the parents");
	}

	@Test
	void theShuffleDecidesBetweenTwoResults() {
		Conditions april = new Conditions(Set.of(), 10, 4);
		assertEquals(List.of("common_a"), tried("forest", "meadows", april, new ScriptedRolls().numbers(0, MISS, MISS)));
		assertEquals(List.of("leporine_a"),
				tried("forest", "meadows", april, new ScriptedRolls().first("leporine_a").numbers(0, MISS, MISS)));
		assertEquals(List.of("common_a"),
				tried("forest", "meadows", april, new ScriptedRolls().first("leporine_a").numbers(10, 0, MISS, MISS)), "the second gets its own roll");
	}

	/** Leporine is tried first; when it cannot happen, the winning roll goes to common. */
	@Test
	void leporineOnlyInsideTheDates() {
		assertEquals("common_a", bredOn(5, 4));
		assertEquals("leporine_a", bredOn(6, 4));
		assertEquals("leporine_a", bredOn(10, 4));
		assertEquals("leporine_a", bredOn(15, 4));
		assertEquals("common_a", bredOn(16, 4));
		assertEquals("common_a", bredOn(31, 3));
		assertEquals("common_a", bredOn(10, 5));
	}

	private static String bredOn(int day, int month) {
		return BreedingRule.mutation(Genome.template("forest"), Genome.template("meadows"), new Conditions(Set.of(), day, month),
				new ScriptedRolls().first("leporine_a").numbers(0)).id();
	}

	@Test
	void aMutationBoundToABiomeHappensOnlyThere() {
		for (Mutation mutation : BeeTables.MUTATIONS) {
			if (mutation.registered() && !mutation.biomes().isEmpty()) {
				for (String biome : BeeTables.CLIMATE.keySet()) {
					ScriptedRolls rolls = new ScriptedRolls().first(mutation.id()).numbers(0);
					Mutation found = BreedingRule.mutation(Genome.template(mutation.a()), Genome.template(mutation.b()),
							new Conditions(Set.of(biome), 1, 1, plenty(mutation)), rolls);
					assertEquals(mutation.biomes().contains(biome), mutation.equals(found), mutation.id() + " in " + biome);
				}
			}
		}
	}

	@Test
	void anUnregisteredMutationNeverHappens() {
		for (Mutation row : BeeTables.MUTATIONS) {
			Conditions everywhere = new Conditions(BeeTables.CLIMATE.keySet(), 10, 4, plenty(row));
			if (!row.registered()) {
				Mutation found = BreedingRule.mutation(Genome.template(row.a()), Genome.template(row.b()), everywhere, new ScriptedRolls().numbers(0));
				assertTrue(found == null || found.registered() && !found.result().equals(row.result()), row.id());
			}
		}
	}

	private static final int DARKENED_COST = 11141120;

	/** One of the young of modest and wintry there, darkened tried first; every roll that is asked for misses. */
	private List<String> darkened(Around around) {
		return tried("modest", "wintry", new Conditions(Set.of(), 1, 1, around), new ScriptedRolls().first("darkened_a").numbers(MISS, MISS));
	}

	@Test
	void eachSideThatMutatesTakesTheCostFromTheFirstRelayThatHasIt() {
		Around around = new Around(8, new int[] {3, DARKENED_COST}, new int[] {2, DARKENED_COST - 1}, new int[] {2, DARKENED_COST + 7},
				new int[] {2, DARKENED_COST});
		assertEquals(List.of("darkened_a", "darkened_a"), darkened(around), "a roll of 99 is below its chance");
		assertEquals(List.of(DARKENED_COST, DARKENED_COST - 1, 7, 0), around.stocks());
		assertEquals(List.of(), darkened(around), "no relay of level 2 has the cost any more");
		assertEquals(List.of(DARKENED_COST, DARKENED_COST - 1, 7, 0), around.stocks());
	}

	@Test
	void withoutItsBlockNoRelayPays() {
		for (int meta : new int[] {0, 9}) {
			Around around = new Around(meta, new int[] {2, DARKENED_COST}, new int[2], new int[2], new int[2]);
			assertEquals(List.of(), darkened(around));
			assertEquals(DARKENED_COST, around.stocks().getFirst());
		}
	}

	/** The common of the same parents is rolled only after the relay was found short: one number a side, not two. */
	@Test
	void aShortRelayUsesNoRoll() {
		ScriptedRolls rolls = new ScriptedRolls().first("darkened_a");
		Around around = new Around(8, new int[] {2, DARKENED_COST - 1}, new int[2], new int[2], new int[2]);
		assertEquals(List.of(), tried("modest", "wintry", new Conditions(Set.of(), 1, 1, around), rolls));
		assertEquals(List.of(100, 100), rolls.bounds());
	}

	@Test
	void theBiomesTheMutationsAskFor() {
		assertEquals(Set.of("hell", "forest", "forest_hills", "desert", "desert_hills", "plains"), Set.copyOf(BreedingRule.BIOMES_125));
		assertEquals(6, BreedingRule.BIOMES_125.size());
	}

	@Test
	void asManyDronesAsTheActiveFertilityAndOnePrincess() {
		Genome mate = Genome.template("ended");
		assertEquals(4, BreedingRule.drones(Genome.template("majestic"), mate, NOWHERE, new ScriptedRolls(), mutated::add).size());
		// high (3) is recessive, normal (2) dominant
		assertEquals(2, BreedingRule.drones(hybrid("forest", "meadows"), mate, NOWHERE, new ScriptedRolls(), mutated::add).size());
		ScriptedRolls rolls = new ScriptedRolls();
		BreedingRule.princess(Genome.template("majestic"), mate, NOWHERE, rolls, mutated::add);
		assertEquals(2 + 3 * Gene.values().length, rolls.coinsUsed(), "a princess is one of the young");
	}

	@Test
	void eachDroneRollsItsOwnMutation() {
		List<Genome> drones = BreedingRule.drones(Genome.template("forest"), Genome.template("meadows"), NOWHERE,
				new ScriptedRolls().numbers(MISS, MISS, 0, MISS, MISS, MISS), mutated::add);
		assertEquals(List.of("forest", "common", "forest"), drones.stream().map(drone -> drone.pair(Gene.SPECIES).primary()).toList());
		assertEquals(List.of("common_a"), mutated);
	}

	@Test
	void aQueenAlwaysLeavesADrone() {
		assertEquals(1, BreedingRule.brood(0));
		assertEquals(1, BreedingRule.brood(1));
		assertEquals(4, BreedingRule.brood(4));
	}
}
