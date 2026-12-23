import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.BeeTables.Mutation;
import com.goodoldtimes.forestry.apiculture.BreedingRule;
import com.goodoldtimes.forestry.apiculture.BreedingRule.Conditions;
import com.goodoldtimes.forestry.apiculture.BreedingRule.Rolls;
import com.goodoldtimes.forestry.apiculture.ClimateRule;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Humidity;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.Faults;
import com.goodoldtimes.forestry.apiculture.FlowerRule;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;
import com.goodoldtimes.forestry.apiculture.Genome.Pair;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

/** Runs the bee rules beside the original's on random bees, places and dates, and counts the differences. */
public class Compare {
	private static final int CASES = 300_000;
	/** The areas are few, so not every case walks one. */
	private static final int CASES_PER_SCAN = 100;
	private static final int LONGEST_SIDE = 15;
	/** Of a value that differs, the characters printed. */
	private static final int SHOWN = 200;

	/** Draws as the original does from the random source of its world. */
	private record Seeded(Random random) implements Rolls {
		@Override
		public boolean coin() {
			return random.nextBoolean();
		}

		@Override
		public int below(int bound) {
			return random.nextInt(bound);
		}

		@Override
		public void shuffle(List<?> list) {
			Collections.shuffle(list, random);
		}
	}

	private final Original original = new Original();
	private final Random random = new Random(18);
	private final Map<Gene, List<String>> alleles = new EnumMap<>(Gene.class);
	private final List<Mutation> registered = BeeTables.MUTATIONS.stream().filter(Mutation::registered).toList();
	private final List<String> biomes = List.copyOf(BeeTables.CLIMATE.keySet());
	private final Map<String, Integer> differences = new TreeMap<>();
	private final Set<String> happened = new TreeSet<>();
	private final int fault;

	private Compare(int fault) {
		this.fault = fault;
		for (Gene gene : Gene.values()) {
			alleles.put(gene, Stream.concat(BeeTables.SPECIES.keySet().stream(), BeeTables.ALLELES.keySet().stream()).filter(gene::accepts).toList());
		}
	}

	public static void main(String[] args) {
		int fault = args.length == 2 && args[0].equals("--fault") ? Integer.parseInt(args[1]) : 0;
		if (fault < 0 || fault > 3 || args.length > 0 && fault == 0) {
			throw new IllegalArgumentException("[--fault 1..3]");
		}
		System.exit(new Compare(fault).run() ? 0 : 1);
	}

	private boolean run() {
		for (int n = 0; n < CASES; n++) {
			Mutation parents = pick(registered);
			Genome queen = bee(parents.a(), parents.b());
			Genome mate = bee(parents.b(), parents.a());
			compareActive(queen);
			compareOffspring(queen, mate);
			compareClimate(queen);
			if (n % CASES_PER_SCAN == 0) {
				compareScan(new int[] {side(), side(), side()});
			}
		}
		int total = differences.values().stream().mapToInt(Integer::intValue).sum();
		System.out.println("mutations that happened: " + happened.size() + " of " + registered.size() + "; differences by rule: " + differences);
		System.out.println("cases=" + CASES + " differences=" + total);
		if (happened.size() != registered.size()) {
			System.out.println("a mutation that never happened was not compared");
			return false;
		}
		return total == 0;
	}

	private int side() {
		return 1 + random.nextInt(LONGEST_SIDE);
	}

	private <T> T pick(List<T> from) {
		return from.get(random.nextInt(from.size()));
	}

	/** Random alleles in every gene; half of the places of the species get one of a pair that can mutate. */
	private Genome bee(String primary, String secondary) {
		List<Pair> pairs = new ArrayList<>();
		for (Gene gene : Gene.values()) {
			pairs.add(new Pair(pick(alleles.get(gene)), pick(alleles.get(gene))));
		}
		Pair species = pairs.getFirst();
		pairs.set(0, new Pair(random.nextBoolean() ? primary : species.primary(), random.nextBoolean() ? secondary : species.secondary()));
		return new Genome(pairs);
	}

	private void compare(String rule, Object about, Object ours, Object theirs) {
		if (!ours.equals(theirs) && differences.merge(rule, 1, Integer::sum) <= 3) {
			System.out.println("  DIFF " + rule + " " + about + " ours=" + start(ours) + " original=" + start(theirs));
		}
	}

	private static String start(Object value) {
		String text = value.toString();
		return text.length() > SHOWN ? text.substring(0, SHOWN) + "..." : text;
	}

	private void compareActive(Genome bee) {
		for (Gene gene : Gene.values()) {
			Pair ours = fault == 1 ? Faults.primaryIsActive(bee, gene) : new Pair(bee.active(gene), bee.inactive(gene));
			compare("active", bee.pair(gene), ours, original.activeAndInactive(bee, gene));
		}
	}

	private void compareOffspring(Genome queen, Genome mate) {
		String biome = pick(biomes);
		// half of the dates around the days of the one mutation that has a season
		int day = 1 + random.nextInt(28);
		int month = random.nextBoolean() ? 4 : 1 + random.nextInt(12);
		long seed = random.nextLong();

		Random ourRandom = new Random(seed);
		Conditions at = new Conditions(Set.of(biome), day, month);
		List<String> ourMutations = new ArrayList<>();
		Genome ours = fault == 2 ? Faults.onlyTheSpeciesMutates(queen, mate, at, new Seeded(ourRandom), ourMutations::add)
				: BreedingRule.offspring(queen, mate, at, new Seeded(ourRandom), ourMutations::add);

		Random theirRandom = new Random(seed);
		List<String> theirMutations = new ArrayList<>();
		List<Pair> theirs = original.offspring(queen, mate, biome, day, month, theirRandom, theirMutations);

		String about = biome + " " + day + "/" + month + " " + queen.pair(Gene.SPECIES) + " x " + mate.pair(Gene.SPECIES);
		compare("mutation", about, ourMutations, theirMutations);
		compare("offspring", about, ours.pairs(), theirs);
		compare("rolls used", about, ourRandom.nextLong(), theirRandom.nextLong());
		happened.addAll(theirMutations);
	}

	private void compareClimate(Genome bee) {
		for (Temperature temperature : Temperature.values()) {
			for (Humidity humidity : Humidity.values()) {
				compare("climate", bee, ClimateRule.accepts(bee, temperature, humidity), original.accepts(bee, temperature, humidity));
			}
		}
	}

	private void compareScan(int[] territory) {
		List<List<Integer>> ours = new ArrayList<>();
		for (int[] spot : fault == 3 ? Faults.scanFromTheCorner(territory) : FlowerRule.scan(territory)) {
			ours.add(List.of(spot[0], spot[1], spot[2]));
		}
		compare("scan", territory[0] + "x" + territory[1] + "x" + territory[2], ours, original.scan(territory));
	}
}
