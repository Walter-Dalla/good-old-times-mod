package com.goodoldtimes.forestry.apiculture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.BeeData;
import com.goodoldtimes.forestry.apiculture.ApiaryRule.Kind;
import com.goodoldtimes.forestry.apiculture.ApiaryRule.Young;
import com.goodoldtimes.forestry.apiculture.BeeRule.Status;
import com.goodoldtimes.forestry.apiculture.BreedingRuleTest.ScriptedRolls;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Humidity;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;
import com.goodoldtimes.forestry.apiculture.Genome.Pair;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ApiaryRuleTest {
	private static final Genome FOREST = Genome.template("forest");
	private static final Genome MEADOWS = Genome.template("meadows");
	private static final String COMB = "good-old-times:honey_comb";
	private static final String STONE = "minecraft:stone";
	private static final int STACK = 64;

	/** What a slot holds: a bee, or items. */
	private record Held(String item, int count, Kind kind, BeeData bee) {
	}

	/** Slots and answers written by the test; it decides nothing. */
	private static final class FakeHost implements ApiaryRule.Host, BeeRule.World {
		private final Held[] slots = new Held[ApiaryRule.SLOTS];
		private final List<String> events = new ArrayList<>();
		private ScriptedRolls rolls = new ScriptedRolls();
		private boolean raining;
		private boolean flower = true;
		private int effects;

		private void items(int slot, String item, int count) {
			slots[slot] = new Held(item, count, null, null);
		}

		private void fillProducts() {
			for (int slot = ApiaryRule.PRODUCT_SLOT; slot < ApiaryRule.SLOTS; slot++) {
				items(slot, STONE, STACK);
			}
		}

		@Override
		public String itemAt(int slot) {
			return slots[slot] == null ? null : slots[slot].item();
		}

		@Override
		public int countAt(int slot) {
			return slots[slot] == null ? 0 : slots[slot].count();
		}

		@Override
		public int maxAt(int slot) {
			return slots[slot].kind() == null ? STACK : 1;
		}

		@Override
		public Kind kindAt(int slot) {
			return slots[slot] == null ? null : slots[slot].kind();
		}

		@Override
		public BeeData beeAt(int slot) {
			return slots[slot].bee();
		}

		@Override
		public void set(int slot, Kind kind, BeeData bee) {
			slots[slot] = new Held(kind.name(), 1, kind, bee);
		}

		@Override
		public void remove(int slot, int count) {
			Held held = slots[slot];
			slots[slot] = held.count() <= count ? null : new Held(held.item(), held.count() - count, held.kind(), held.bee());
		}

		@Override
		public void add(int slot, String item, int count) {
			items(slot, item, countAt(slot) + count);
		}

		@Override
		public BeeRule.World world() {
			return this;
		}

		@Override
		public boolean hasFlower(Genome queen) {
			events.add("look");
			return flower;
		}

		@Override
		public void growFlower(Genome queen) {
			events.add("grow");
		}

		@Override
		public void effect(Genome queen) {
			effects++;
		}

		@Override
		public BreedingRule.Conditions conditions() {
			return new BreedingRule.Conditions(Set.of(), 1, 1);
		}

		@Override
		public BreedingRule.Rolls rolls() {
			return rolls;
		}

		@Override
		public void registerQueen(Genome bee) {
			events.add("queen " + bee.species());
		}

		@Override
		public void registerPrincess(Genome bee) {
			events.add("princess " + bee.species());
		}

		@Override
		public void registerDrone(Genome bee) {
			events.add("drone " + bee.species());
		}

		@Override
		public void registerMutation(String id) {
			events.add("mutation " + id);
		}

		@Override
		public boolean raining() {
			return raining;
		}

		@Override
		public boolean rainExempt() {
			return false;
		}

		@Override
		public boolean day() {
			return true;
		}

		@Override
		public int light() {
			return 15;
		}

		@Override
		public boolean openSky() {
			return true;
		}

		@Override
		public Temperature temperature() {
			return Temperature.NORMAL;
		}

		@Override
		public Humidity humidity() {
			return Humidity.NORMAL;
		}
	}

	private final FakeHost host = new FakeHost();
	private final ApiaryRule rule = new ApiaryRule(host);

	private static BeeData queen(int health) {
		return new BeeData(FOREST, Optional.of(MEADOWS), health, false);
	}

	private void tick(int times) {
		for (int i = 0; i < times; i++) {
			rule.tick();
		}
	}

	private void couple() {
		host.set(ApiaryRule.QUEEN_SLOT, Kind.PRINCESS, BeeData.fresh(FOREST));
		host.set(ApiaryRule.DRONE_SLOT, Kind.DRONE, BeeData.fresh(MEADOWS));
	}

	@Test
	void anEmptyApiaryOrAnythingButABeeAsksForAQueen() {
		tick(1);
		assertEquals(Status.NO_QUEEN, rule.status());
		host.items(ApiaryRule.QUEEN_SLOT, STONE, 1);
		tick(1);
		assertEquals(Status.NO_QUEEN, rule.status());
		host.set(ApiaryRule.QUEEN_SLOT, Kind.DRONE, BeeData.fresh(FOREST));
		tick(1);
		assertEquals(Status.NO_QUEEN, rule.status());
		assertEquals(0, rule.barFull());
		assertEquals(0, host.effects);
	}

	@Test
	void aPrincessAloneAsksForADrone() {
		host.set(ApiaryRule.QUEEN_SLOT, Kind.PRINCESS, BeeData.fresh(FOREST));
		tick(1);
		assertEquals(Status.NO_DRONE, rule.status());
		host.set(ApiaryRule.DRONE_SLOT, Kind.PRINCESS, BeeData.fresh(FOREST));
		tick(1);
		assertEquals(Status.NO_DRONE, rule.status());
		assertEquals(0, rule.breedingTime());
	}

	@Test
	void matingTakesOneHundredTicks() {
		host.set(ApiaryRule.QUEEN_SLOT, Kind.PRINCESS, new BeeData(FOREST, Optional.empty(), 20, true));
		host.set(ApiaryRule.DRONE_SLOT, Kind.DRONE, BeeData.fresh(MEADOWS));
		tick(99);
		assertEquals(Status.OK, rule.status());
		assertEquals(Kind.PRINCESS, host.kindAt(ApiaryRule.QUEEN_SLOT));
		assertEquals(99, rule.barValue());
		assertEquals(100, rule.barFull());
		assertEquals(List.of(), host.events);
		tick(1);
		assertEquals(Kind.QUEEN, host.kindAt(ApiaryRule.QUEEN_SLOT));
		assertEquals(new BeeData(FOREST, Optional.of(MEADOWS), 20, true), host.beeAt(ApiaryRule.QUEEN_SLOT));
		assertNull(host.itemAt(ApiaryRule.DRONE_SLOT));
		assertEquals(0, rule.breedingTime());
		assertEquals(List.of("queen forest"), host.events);
		assertEquals(0, host.effects, "the queen works from the next tick on");
	}

	@Test
	void takingTheDroneStartsTheMatingAgain() {
		couple();
		tick(60);
		host.remove(ApiaryRule.DRONE_SLOT, 1);
		tick(1);
		assertEquals(Status.NO_DRONE, rule.status());
		assertEquals(0, rule.breedingTime());
		host.set(ApiaryRule.DRONE_SLOT, Kind.DRONE, BeeData.fresh(MEADOWS));
		tick(99);
		assertEquals(Kind.PRINCESS, host.kindAt(ApiaryRule.QUEEN_SLOT));
		tick(1);
		assertEquals(Kind.QUEEN, host.kindAt(ApiaryRule.QUEEN_SLOT));
	}

	/** Only a princess without a drone sets the time back: an empty slot keeps it. */
	@Test
	void takingThePrincessKeepsTheTime() {
		couple();
		tick(60);
		host.remove(ApiaryRule.QUEEN_SLOT, 1);
		tick(5);
		assertEquals(60, rule.breedingTime());
		assertEquals(0, rule.barValue());
	}

	@Test
	void aCycleMakesProductsGrowsAFlowerAndAgesTheQueen() {
		host.set(ApiaryRule.QUEEN_SLOT, Kind.QUEEN, queen(20));
		host.rolls.numbers(0);
		tick(549);
		assertEquals(549, rule.throttle());
		assertEquals(List.of(), host.events);
		assertEquals(20, rule.barValue());
		tick(1);
		assertEquals(0, rule.throttle());
		assertEquals(List.of("look", "grow"), host.events);
		assertEquals(COMB, host.itemAt(2));
		assertEquals(1, host.countAt(2));
		assertNull(host.itemAt(3));
		assertEquals(queen(19), host.beeAt(ApiaryRule.QUEEN_SLOT));
		assertEquals(19, rule.barValue());
		assertEquals(20, rule.barFull());
		assertEquals(550, host.effects);
		assertEquals(Status.OK, rule.status());
	}

	/** Specialties need both species jubilant where the apiary stands. */
	@Test
	void theClimateOfTheApiaryDecidesTheSpecialties() {
		assertEquals(2, rollsOfACycle("austere"), "hot and arid: only the products, as active and as inactive species");
		assertEquals(3, rollsOfACycle("valiant"), "at home: the specialty too");
	}

	/** How many numbers the products of one cycle of a pure bee ask for, in a climate she stands in any case. */
	private static int rollsOfACycle(String species) {
		FakeHost host = new FakeHost();
		List<Pair> pairs = new ArrayList<>(Genome.template(species).pairs());
		pairs.set(Gene.TEMPERATURE_TOLERANCE.ordinal(), new Pair("tolerance_both_2", "tolerance_both_2"));
		pairs.set(Gene.HUMIDITY_TOLERANCE.ordinal(), new Pair("tolerance_both_1", "tolerance_both_1"));
		host.set(ApiaryRule.QUEEN_SLOT, Kind.QUEEN, BeeData.fresh(new Genome(pairs)));
		ApiaryRule rule = new ApiaryRule(host);
		rule.restore(0, 549, Status.OK, List.of());
		rule.tick();
		assertEquals(Status.OK, rule.status());
		assertEquals(List.of("look", "grow"), host.events);
		return host.rolls.bounds().size();
	}

	@Test
	void withoutAFlowerTheCycleIsLostButTheEffectGoesOn() {
		host.set(ApiaryRule.QUEEN_SLOT, Kind.QUEEN, queen(20));
		host.flower = false;
		host.rolls.numbers(0);
		tick(550);
		assertEquals(Status.NO_FLOWER, rule.status());
		assertEquals(List.of("look"), host.events);
		assertEquals(20, rule.barValue());
		assertNull(host.itemAt(2));
		host.flower = true;
		tick(549);
		assertEquals(Status.NO_FLOWER, rule.status(), "looked at only at the end of the cycle");
		assertTrue(rule.worked());
		assertEquals(1099, host.effects);
		tick(1);
		assertEquals(Status.OK, rule.status());
		assertEquals(19, rule.barValue());
		assertEquals(COMB, host.itemAt(2));
	}

	@Test
	void whatStopsTheQueenStopsTheCycleAndTheEffect() {
		host.set(ApiaryRule.QUEEN_SLOT, Kind.QUEEN, queen(20));
		tick(10);
		host.raining = true;
		tick(10);
		assertEquals(Status.IS_RAINING, rule.status());
		assertEquals(10, rule.throttle());
		assertEquals(10, host.effects);
		assertFalse(rule.worked());
		host.raining = false;
		tick(1);
		assertEquals(Status.OK, rule.status());
		assertEquals(11, rule.throttle());
	}

	@Test
	void productsJoinTheirStackAndWhatDoesNotFitIsLost() {
		host.fillProducts();
		host.items(4, COMB, 63);
		cycleWithAComb();
		assertEquals(64, host.countAt(4));
		cycleWithAComb();
		assertEquals(64, host.countAt(4));
		assertEquals(18, rule.barValue(), "she ages all the same");
		assertEquals(Status.OK, rule.status());
		assertEquals(List.of(), rule.pending());
	}

	private void cycleWithAComb() {
		if (host.itemAt(ApiaryRule.QUEEN_SLOT) == null) {
			host.set(ApiaryRule.QUEEN_SLOT, Kind.QUEEN, queen(20));
		}
		host.rolls = new ScriptedRolls().numbers(0);
		tick(550);
	}

	@Test
	void aFreeSlotBeforeTheStackIsTakenFirst() {
		host.items(3, COMB, 1);
		cycleWithAComb();
		assertEquals(1, host.countAt(2));
		assertEquals(1, host.countAt(3));
	}

	@Test
	void theDeadQueenLeavesHerYoungAtOnceTheLastBornFirst() {
		host.set(ApiaryRule.QUEEN_SLOT, Kind.QUEEN, queen(0));
		tick(1);
		assertEquals(Status.OK, rule.status());
		assertNull(host.itemAt(ApiaryRule.QUEEN_SLOT));
		// the forest bee has three drones
		assertEquals(4, host.events.size());
		assertTrue(host.events.getFirst().startsWith("princess "), host.events.toString());
		assertTrue(host.events.stream().skip(1).allMatch(event -> event.startsWith("drone ")), host.events.toString());
		for (int slot = 2; slot <= 4; slot++) {
			assertEquals(Kind.DRONE, host.kindAt(slot));
			assertEquals(BeeData.fresh(host.beeAt(slot).genome()), host.beeAt(slot));
		}
		assertEquals(Kind.PRINCESS, host.kindAt(5));
		assertEquals(List.of(), rule.pending());
		tick(1);
		assertEquals(Status.NO_QUEEN, rule.status());
	}

	@Test
	void aMutationOfTheYoungIsRecorded() {
		host.set(ApiaryRule.QUEEN_SLOT, Kind.QUEEN, queen(0));
		host.rolls.numbers(0);
		tick(1);
		assertTrue(host.events.getFirst().startsWith("mutation "), host.events.toString());
	}

	@Test
	void youngWithoutRoomWaitAndStopTheApiary() {
		host.fillProducts();
		host.remove(10, STACK);
		host.set(ApiaryRule.QUEEN_SLOT, Kind.QUEEN, queen(0));
		tick(1);
		assertEquals(Kind.DRONE, host.kindAt(10));
		assertEquals(List.of(Kind.DRONE, Kind.DRONE, Kind.PRINCESS), rule.pending().stream().map(Young::kind).toList());
		host.set(ApiaryRule.QUEEN_SLOT, Kind.QUEEN, queen(20));
		tick(3);
		assertEquals(Status.NO_SPACE, rule.status());
		assertEquals(0, host.effects);
		assertEquals(0, rule.throttle());
		host.remove(6, STACK);
		host.remove(7, STACK);
		tick(1);
		assertEquals(Status.OK, rule.status());
		assertEquals(Kind.PRINCESS, host.kindAt(6), "one a tick, the last of the list first");
		assertNull(host.itemAt(7));
		tick(1);
		assertEquals(Kind.DRONE, host.kindAt(7));
		tick(1);
		assertEquals(Status.NO_SPACE, rule.status());
		assertEquals(1, rule.pending().size());
	}

	@Test
	void aDeadQueenWithoutAMateIsAPrincessAgain() {
		BeeData widow = new BeeData(FOREST, Optional.empty(), 0, true);
		host.set(ApiaryRule.QUEEN_SLOT, Kind.QUEEN, widow);
		tick(1);
		assertEquals(Status.OK, rule.status());
		assertNull(host.itemAt(ApiaryRule.QUEEN_SLOT));
		assertEquals(List.of(new Young(Kind.PRINCESS, widow)), rule.pending());
		tick(1);
		assertEquals(Kind.PRINCESS, host.kindAt(2));
		assertEquals(widow, host.beeAt(2));
		assertEquals(List.of(), host.events);
	}

	@Test
	void theLifeOfAQueenIsItsLifeSpanInCycles() {
		couple();
		tick(100 + 20 * 550);
		assertEquals(Kind.QUEEN, host.kindAt(ApiaryRule.QUEEN_SLOT));
		assertEquals(0, rule.barValue());
		tick(1);
		assertNull(host.itemAt(ApiaryRule.QUEEN_SLOT));
		assertEquals(Kind.PRINCESS, host.kindAt(5));
	}

	@Test
	void aRestoredApiaryGoesOn() {
		couple();
		tick(60);
		ApiaryRule mating = new ApiaryRule(host);
		mating.restore(rule.breedingTime(), rule.throttle(), rule.status(), rule.pending());
		for (int i = 0; i < 39; i++) {
			mating.tick();
		}
		assertEquals(Kind.PRINCESS, host.kindAt(ApiaryRule.QUEEN_SLOT));
		mating.tick();
		assertEquals(Kind.QUEEN, host.kindAt(ApiaryRule.QUEEN_SLOT));

		List<Young> waiting = List.of(new Young(Kind.PRINCESS, BeeData.fresh(FOREST)));
		ApiaryRule working = new ApiaryRule(host);
		working.restore(0, 300, Status.NO_FLOWER, waiting);
		assertEquals(waiting, working.pending());
		working.tick();
		assertEquals(Kind.PRINCESS, host.kindAt(2));
		working.restore(0, 300, Status.NO_FLOWER, List.of());
		for (int i = 0; i < 249; i++) {
			working.tick();
		}
		assertEquals(Status.NO_FLOWER, working.status());
		assertEquals(20, working.barValue());
		working.tick();
		assertEquals(Status.OK, working.status());
		assertEquals(19, working.barValue());
	}

	@Test
	void theInactiveEffectRunsOnlyBesideAnotherThatCombines() {
		assertEquals(List.of("none"), ApiaryRule.effectKinds(FOREST));
		assertEquals(List.of("ignition", "ignition"), ApiaryRule.effectKinds(effects("effect_ignition", "effect_ignition")));
		assertEquals(List.of("creeper", "ignition"), ApiaryRule.effectKinds(effects("effect_ignition", "effect_creeper")));
		assertEquals(List.of("miasmic"), ApiaryRule.effectKinds(effects("effect_miasmic", "effect_ignition")));
	}

	private static Genome effects(String primary, String secondary) {
		List<Pair> pairs = new ArrayList<>(FOREST.pairs());
		pairs.set(Gene.EFFECT.ordinal(), new Pair(primary, secondary));
		return new Genome(pairs);
	}
}
