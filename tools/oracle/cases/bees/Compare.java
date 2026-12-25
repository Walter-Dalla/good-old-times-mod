import com.goodoldtimes.forestry.apiculture.BeeRule;
import com.goodoldtimes.forestry.apiculture.BeeRule.Status;
import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.BeeTables.Ee2Block;
import com.goodoldtimes.forestry.apiculture.BeeTables.Ee2Requirement;
import com.goodoldtimes.forestry.apiculture.BeeTables.Mutation;
import com.goodoldtimes.forestry.apiculture.BeeTables.Product;
import com.goodoldtimes.forestry.apiculture.BreedingRule;
import com.goodoldtimes.forestry.apiculture.BreedingRule.Conditions;
import com.goodoldtimes.forestry.apiculture.BreedingRule.Ee2Site;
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
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * Runs the bee rules beside the original's on random bees, places and dates, and counts the differences.
 *
 * <p>What a cycle makes is compared as a list, roll by roll. The original keeps the products of a species in a map
 * without an order, so the order of our table is given to both sides: compared are the order of the three groups
 * (active species, inactive species, specialties), the chance of each product and the rolls used, not which product
 * of one species is rolled first.
 *
 * <p>The place where a flower may grow is compared as the whole walk of tries. The flowering roll and the loop of
 * tries are of whoever calls {@link FlowerRule}, so here they are of this class.
 */
public class Compare {
	private static final int CASES = 300_000;
	/** The areas are few, so not every case walks one. */
	private static final int CASES_PER_SCAN = 100;
	private static final int LONGEST_SIDE = 15;
	private static final int FAULTS = 11;
	/** The answers a bee can give; the other statuses are of the apiary. */
	private static final int ANSWERS = 6;
	/** Metadata of 1.2.5 goes up to this. */
	private static final int HIGHEST_AGE = 15;
	/** Of a value that differs, the characters printed. */
	private static final int SHOWN = 200;

	private record Place(boolean raining, boolean rainExempt, boolean day, int light, boolean openSky, Temperature temperature,
			Humidity humidity) implements BeeRule.World {
	}

	/** A matter block below, by its metadata, and on each side the level of a relay, 0 for none, and its stock. */
	private record Around(int metaBelow, List<int[]> relays) implements Ee2Site {
		@Override
		public boolean below(Ee2Block block) {
			return block.meta() == metaBelow;
		}

		@Override
		public boolean take(int side, int relay, int scaled) {
			int[] there = relays.get(side);
			if (there[0] != relay || there[1] < scaled) {
				return false;
			}
			there[1] -= scaled;
			return true;
		}

		List<Integer> stocks() {
			return relays.stream().map(relay -> relay[1]).toList();
		}
	}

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
	private final List<Ee2Requirement> ee2 = registered.stream().map(Mutation::ee2).filter(Objects::nonNull).toList();
	private final List<String> biomes = List.copyOf(BeeTables.CLIMATE.keySet());
	private final Map<String, Integer> differences = new TreeMap<>();
	private final Set<String> happened = new TreeSet<>();
	private final Set<Status> answers = new TreeSet<>();
	private final int fault;

	private Compare(int fault) {
		this.fault = fault;
		for (Gene gene : Gene.values()) {
			alleles.put(gene, Stream.concat(BeeTables.SPECIES.keySet().stream(), BeeTables.ALLELES.keySet().stream()).filter(gene::accepts).toList());
		}
	}

	public static void main(String[] args) {
		int fault = args.length == 2 && args[0].equals("--fault") ? Integer.parseInt(args[1]) : 0;
		if (fault < 0 || fault > FAULTS || args.length > 0 && fault == 0) {
			throw new IllegalArgumentException("[--fault 1.." + FAULTS + "]");
		}
		System.exit(new Compare(fault).run() ? 0 : 1);
	}

	private boolean run() {
		compareGrowth();
		for (int n = 0; n < CASES; n++) {
			Mutation parents = pick(registered);
			Genome queen = bee(parents.a(), parents.b());
			Genome mate = bee(parents.b(), parents.a());
			compareActive(queen);
			compareOffspring(queen, mate);
			compareClimate(queen);
			compareWorking(queen);
			compareProducts(queen);
			comparePlanting(queen);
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
		if (answers.size() != ANSWERS) {
			System.out.println("only these answers were compared: " + answers);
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
		Around around = around();
		original.surround(around.metaBelow(), around.relays());
		Conditions at = new Conditions(Set.of(biome), day, month, fault == 10 ? Faults.aHigherRelayServes(around) : around);
		List<String> ourMutations = new ArrayList<>();
		Rolls rolls = new Seeded(ourRandom);
		Genome ours = switch (fault) {
			case 2 -> Faults.onlyTheSpeciesMutates(queen, mate, at, rolls, ourMutations::add);
			case 9 -> Faults.rolledBeforeTheRelayPays(queen, mate, at, rolls, ourMutations::add);
			case 11 -> Faults.onlyOneSidePays(queen, mate, at, rolls, ourMutations::add);
			default -> BreedingRule.offspring(queen, mate, at, rolls, ourMutations::add);
		};

		Random theirRandom = new Random(seed);
		List<String> theirMutations = new ArrayList<>();
		List<Pair> theirs = original.offspring(queen, mate, biome, day, month, theirRandom, theirMutations);

		String about = biome + " " + day + "/" + month + " " + queen.pair(Gene.SPECIES) + " x " + mate.pair(Gene.SPECIES);
		compare("mutation", about, ourMutations, theirMutations);
		compare("relays", about, around.stocks(), original.stocks());
		compare("offspring", about, ours.pairs(), theirs);
		compare("rolls used", about, ourRandom.nextLong(), theirRandom.nextLong());
		happened.addAll(theirMutations);
	}

	/** Relays of any level with the cost of one of the mutations, once or twice, or one short of it. */
	private Around around() {
		List<int[]> relays = new ArrayList<>();
		for (int side = 0; side < Ee2Site.SIDES; side++) {
			int level = random.nextInt(4);
			relays.add(new int[] {level, level == 0 ? 0 : pick(ee2).relayCharge() * (1 + random.nextInt(2)) - random.nextInt(2)});
		}
		return new Around(pick(List.of(0, 8, 9)), relays);
	}

	private void compareClimate(Genome bee) {
		for (Temperature temperature : Temperature.values()) {
			for (Humidity humidity : Humidity.values()) {
				compare("climate", bee, ClimateRule.accepts(bee, temperature, humidity), original.accepts(bee, temperature, humidity));
			}
		}
	}

	private void compareWorking(Genome bee) {
		// one more than the table: a biome without a level
		int at = random.nextInt(biomes.size() + 1);
		String biome = at < biomes.size() ? biomes.get(at) : "none";
		// the original spares only its two deserts from the rain; which biomes of today are spared is of the apiary
		Place place = new Place(random.nextBoolean(), biome.startsWith("desert"), random.nextBoolean(), random.nextInt(16), random.nextBoolean(),
				ClimateRule.temperature125(biome), ClimateRule.humidity125(biome));
		Status ours = fault == 4 ? Faults.nightBeforeRain(bee, place) : BeeRule.working(bee, place);
		answers.add(ours);
		compare("working", biome + " " + place, ours.name().replace("_", ""),
				original.working(bee, biome, place.raining(), place.day(), place.light(), place.openSky()));
	}

	private boolean jubilant(String species, Temperature temperature, Humidity humidity, Ee2Site site) {
		return fault == 6 ? Faults.jubilantWhereSheWorks(species, temperature, humidity) : BeeRule.jubilant(species, temperature, humidity, site);
	}

	private void compareProducts(Genome bee) {
		String species = bee.species();
		String other = bee.inactive(Gene.SPECIES);
		// half of the time her own climate, or the specialties would hardly be rolled
		boolean home = random.nextBoolean();
		Temperature temperature = home ? Temperature.of(BeeTables.SPECIES.get(species).temperature()) : pick(List.of(Temperature.values()));
		Humidity humidity = home ? Humidity.of(BeeTables.SPECIES.get(species).humidity()) : pick(List.of(Humidity.values()));
		Around around = around();
		original.surround(around.metaBelow(), around.relays());
		boolean first = jubilant(species, temperature, humidity, around);
		boolean second = jubilant(other, temperature, humidity, around);
		String about = bee.pair(Gene.SPECIES) + " " + bee.speed() + " " + temperature + " " + humidity + " on " + around.metaBelow();
		compare("jubilant", about, List.of(first, second),
				List.of(original.jubilant(species, temperature, humidity), original.jubilant(other, temperature, humidity)));

		long seed = random.nextLong();
		Random ourRandom = new Random(seed);
		Random theirRandom = new Random(seed);
		Rolls rolls = new Seeded(ourRandom);
		List<Product> ours = fault == 5 ? Faults.halfRoundedUp(bee, first, second, rolls) : BeeRule.produce(bee, first, second, rolls);
		compare("products", about, ours, original.produce(bee, temperature, humidity, theirRandom));
		compare("rolls used by products", about, ourRandom.nextLong(), theirRandom.nextLong());
	}

	private void comparePlanting(Genome bee) {
		// past the last try nothing grows
		int growsAt = 1 + random.nextInt(FlowerRule.TRIES + 1);
		long seed = random.nextLong();
		Random ourRandom = new Random(seed);
		Random theirRandom = new Random(seed);
		Rolls rolls = new Seeded(ourRandom);
		List<List<Integer>> ours = new ArrayList<>();
		if (rolls.below(100) < bee.flowering()) {
			while (ours.size() < FlowerRule.TRIES && ours.size() < growsAt) {
				int[] spot = fault == 7 ? Faults.spotDrawnBackwards(bee.territory(), rolls) : FlowerRule.randomSpot(bee.territory(), rolls);
				ours.add(List.of(spot[0], spot[1], spot[2]));
			}
		}
		compare("planting", bee.pair(Gene.TERRITORY), ours, original.plant(bee, growsAt, theirRandom));
		compare("rolls used by planting", bee.pair(Gene.TERRITORY), ourRandom.nextLong(), theirRandom.nextLong());
	}

	private void compareGrowth() {
		for (int age = 0; age <= HIGHEST_AGE; age++) {
			compare("wart", age, fault == 8 ? Faults.wartByOne(age) : FlowerRule.grownWart(age), original.grownWart(age));
			compare("wheat", age, FlowerRule.grownWheat(age), original.grownWheat(age));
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
