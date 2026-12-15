package com.goodoldtimes.buildcraft.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class ItemPipeSpeedTest {
	private static final int CEILING = 1000;

	private static final ItemPipeRule.Stacks<String> ONE_EACH = new ItemPipeRule.Stacks<>() {
		@Override
		public boolean same(String a, String b) {
			return a.equals(b);
		}

		@Override
		public int count(String stack) {
			return 1;
		}

		@Override
		public int maxCount(String stack) {
			return 64;
		}

		@Override
		public String withCount(String stack, int count) {
			return stack;
		}
	};

	private static ItemPipeRule.Exits<String> exits(Predicate<MjSide> open, BiPredicate<MjSide, String> accepts) {
		return new ItemPipeRule.Exits<>() {
			@Override
			public boolean open(MjSide face) {
				return open.test(face);
			}

			@Override
			public boolean accepts(MjSide face, String stack) {
				return accepts.test(face, stack);
			}
		};
	}

	private static ItemPipeRule.Event<String> firstEvent(ItemPipeRule<String> rule, ItemPipeRule.Exits<String> exits) {
		for (int t = 1; t <= CEILING; t++) {
			List<ItemPipeRule.Event<String>> events = rule.tick(exits, bound -> 0);
			if (!events.isEmpty()) {
				return events.get(0);
			}
		}
		throw new AssertionError("no event within " + CEILING + " ticks");
	}

	@Test
	void stoneSlowsAFastItemByHalfANormalSpeed() {
		TravelingItem<String> item = new TravelingItem<>("cobble", 0.2F, 0);
		// Stepped in jshell from the stone pipe's speed rule, pipe after pipe from 0.2.
		float[] expected = {0.19500001F, 0.19000001F, 0.18500002F, 0.18000002F, 0.17500003F};
		for (float speed : expected) {
			new ItemPipeRule<>(PipeMaterial.STONE, ONE_EACH).enter(item, MjSide.WEST);
			assertEquals(speed, item.speed());
		}
		// 38 stone pipes bring it to 0.010000052; the 39th to normal.
		for (int i = expected.length; i < 38; i++) {
			new ItemPipeRule<>(PipeMaterial.STONE, ONE_EACH).enter(item, MjSide.WEST);
		}
		assertEquals(0.010000052F, item.speed());
		new ItemPipeRule<>(PipeMaterial.STONE, ONE_EACH).enter(item, MjSide.WEST);
		assertEquals(0.01F, item.speed());
	}

	@Test
	void stoneNeverSlowsAnItemBelowNormal() {
		TravelingItem<String> item = new TravelingItem<>("cobble", 0.01F, 0);
		new ItemPipeRule<>(PipeMaterial.STONE, ONE_EACH).enter(item, MjSide.WEST);
		assertEquals(0.01F, item.speed());
	}

	@Test
	void aPoweredGoldenPipeSetsTwentyNormalSpeeds() {
		TravelingItem<String> item = new TravelingItem<>("cobble", 0.01F, 0);
		ItemPipeRule<String> rule = new ItemPipeRule<>(PipeMaterial.GOLD, ONE_EACH);
		rule.enter(item, MjSide.WEST, true);
		// Stepped in jshell: 0.01F * 20F.
		assertEquals(0.19999999F, item.speed());

		ItemPipeRule.Event<String> event = firstEvent(rule, exits(f -> true, (f, s) -> f == MjSide.EAST));
		assertInstanceOf(ItemPipeRule.Event.Out.class, event);
		// The next ordinary pipe slows it by one normal speed.
		new ItemPipeRule<>(ONE_EACH).enter(item, MjSide.WEST);
		assertEquals(0.18999998F, item.speed());
	}

	@Test
	void aPoweredGoldenPipeIsCrossedInFiveTicks() {
		TravelingItem<String> item = new TravelingItem<>("cobble", 0.01F, 0);
		ItemPipeRule<String> rule = new ItemPipeRule<>(PipeMaterial.GOLD, ONE_EACH);
		rule.enter(item, MjSide.WEST, true);
		ItemPipeRule.Exits<String> east = exits(f -> true, (f, s) -> f == MjSide.EAST);
		int ticks = 0;
		List<ItemPipeRule.Event<String>> events = List.of();
		while (events.isEmpty() && ticks < CEILING) {
			events = rule.tick(east, bound -> 0);
			ticks++;
		}
		// Stepped in jshell: centre at tick 2, edge passed at tick 5.
		assertEquals(5, ticks);
	}

	@Test
	void aGoldenPipeWithoutSignalIsAnOrdinaryPipe() {
		TravelingItem<String> fast = new TravelingItem<>("cobble", 0.2F, 0);
		new ItemPipeRule<>(PipeMaterial.GOLD, ONE_EACH).enter(fast, MjSide.WEST, false);
		assertEquals(0.19F, fast.speed());

		TravelingItem<String> slow = new TravelingItem<>("cobble", 0.01F, 0);
		new ItemPipeRule<>(PipeMaterial.GOLD, ONE_EACH).enter(slow, MjSide.WEST, false);
		assertEquals(0.01F, slow.speed());
	}

	@Test
	void anIronPipeWithItsExitClosedSendsTheItemBack() {
		ItemPipeRule<String> rule = new ItemPipeRule<>(PipeMaterial.IRON, ONE_EACH);
		rule.enter(new TravelingItem<>("cobble", 0.01F, 0), MjSide.WEST);
		// The only open face (north) cannot take the item; the face it came by can.
		ItemPipeRule.Exits<String> closed = exits(f -> f == MjSide.NORTH, (f, s) -> f != MjSide.NORTH);

		ItemPipeRule.Event.Out<?> out = assertInstanceOf(ItemPipeRule.Event.Out.class, firstEvent(rule, closed));
		assertEquals(MjSide.WEST, out.face());
	}

	@Test
	void anIronPipeDropsTheItemWhenTheWayBackRefusesItToo() {
		ItemPipeRule<String> rule = new ItemPipeRule<>(PipeMaterial.IRON, ONE_EACH);
		rule.enter(new TravelingItem<>("cobble", 0.01F, 0), MjSide.WEST);
		ItemPipeRule.Exits<String> nothing = exits(f -> f == MjSide.NORTH, (f, s) -> false);

		assertInstanceOf(ItemPipeRule.Event.Dropped.class, firstEvent(rule, nothing));
	}

	@Test
	void anOrdinaryPipeNeverSendsAnItemBack() {
		ItemPipeRule<String> rule = new ItemPipeRule<>(ONE_EACH);
		rule.enter(new TravelingItem<>("cobble", 0.01F, 0), MjSide.WEST);
		ItemPipeRule.Exits<String> onlyBack = exits(f -> true, (f, s) -> f == MjSide.WEST);

		assertInstanceOf(ItemPipeRule.Event.Dropped.class, firstEvent(rule, onlyBack));
	}

	@Test
	void routingDecidesTheEnteringSpeed() {
		List<Object> asked = new ArrayList<>();
		ItemPipeRule.Routing<String> routing = new ItemPipeRule.Routing<>() {
			@Override
			public ItemPipeRule.Decision route(TravelingItem<String> item, List<MjSide> open) {
				return null;
			}

			@Override
			public float enteringSpeed(TravelingItem<String> item, float speed, boolean powered) {
				asked.add(List.of(item.stack(), speed, powered));
				return 0.05F;
			}
		};
		TravelingItem<String> item = new TravelingItem<>("cobble", 0.2F, 0);
		new ItemPipeRule<>(PipeMaterial.GOLD, ONE_EACH, routing).enter(item, MjSide.WEST, true);

		// The routing is given the speed the item came with, not the one gold would give it.
		assertEquals(List.of(List.of("cobble", 0.2F, true)), asked);
		assertEquals(0.05F, item.speed());
	}

	@Test
	void withoutRoutingTheMaterialDecides() {
		ItemPipeRule.Routing<String> onlyExits = (item, open) -> null;
		for (PipeMaterial material : new PipeMaterial[] {PipeMaterial.COBBLESTONE, PipeMaterial.STONE, PipeMaterial.GOLD}) {
			for (boolean powered : new boolean[] {false, true}) {
				float expected = ItemPipeRule.enteringSpeed(material, 0.15F, powered);
				TravelingItem<String> noRouting = new TravelingItem<>("cobble", 0.15F, 0);
				new ItemPipeRule<>(material, ONE_EACH, null).enter(noRouting, MjSide.WEST, powered);
				assertEquals(expected, noRouting.speed());
				TravelingItem<String> defaultBody = new TravelingItem<>("cobble", 0.15F, 0);
				new ItemPipeRule<>(material, ONE_EACH, onlyExits).enter(defaultBody, MjSide.WEST, powered);
				assertEquals(expected, defaultBody.speed());
			}
		}
	}
}
