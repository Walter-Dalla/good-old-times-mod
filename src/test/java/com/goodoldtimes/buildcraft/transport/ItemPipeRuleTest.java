package com.goodoldtimes.buildcraft.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ItemPipeRuleTest {
	private static final int CEILING = 1000;
	private static final double EPS = 1e-9;

	/** Stacks of one item each, never joined in these tests (fewer than 33 items). */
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

	/** Faces open and taking every item. */
	private static ItemPipeRule.Exits<String> openOn(Set<MjSide> faces) {
		return new ItemPipeRule.Exits<>() {
			@Override
			public boolean open(MjSide face) {
				return faces.contains(face);
			}

			@Override
			public boolean accepts(MjSide face, String stack) {
				return true;
			}
		};
	}

	private static final ItemPipeRule.Chooser FIRST = bound -> 0;

	/** Ticks until the first event; the events of that tick in {@code out}. */
	private static int ticksUntilEvent(ItemPipeRule<String> rule, ItemPipeRule.Exits<String> exits,
			ItemPipeRule.Chooser chooser, List<ItemPipeRule.Event<String>>[] out) {
		for (int t = 1; t <= CEILING; t++) {
			List<ItemPipeRule.Event<String>> events = rule.tick(exits, chooser);
			if (!events.isEmpty()) {
				out[0] = events;
				return t;
			}
		}
		throw new AssertionError("no event within " + CEILING + " ticks");
	}

	@Test
	@SuppressWarnings("unchecked")
	void aStraightPipeAtNormalSpeedTakesOneHundredTicks() {
		ItemPipeRule<String> rule = new ItemPipeRule<>(ONE_EACH);
		TravelingItem<String> item = new TravelingItem<>("cobble", ItemPipeRule.NORMAL_SPEED, 0);
		rule.enter(item, MjSide.WEST);
		List<ItemPipeRule.Event<String>>[] out = new List[1];

		int ticks = ticksUntilEvent(rule, openOn(EnumSet.of(MjSide.EAST)), FIRST, out);

		// Stepped in jshell from the reference tick: centre at tick 49, edge passed at tick 100.
		assertEquals(100, ticks);
		ItemPipeRule.Event.Out<String> leaving = assertInstanceOf(ItemPipeRule.Event.Out.class, out[0].get(0));
		assertEquals(MjSide.EAST, leaving.face());
		assertSame(item, leaving.item());
		assertEquals(0.01F, leaving.item().speed());
		// The distance past the face goes with the item (jshell: 0.009999988600611687).
		assertEquals(0.009999988600611687, item.progress(), EPS);
		assertTrue(rule.items().isEmpty());
	}

	@Test
	void aFastItemSlowsDownPipeAfterPipeAndNeverBelowNormal() {
		TravelingItem<String> item = new TravelingItem<>("cobble", 0.2F, 0);
		// Stepped in jshell: the speed after each of the first 19 pipes, then 0.01 for good.
		float[] expected = {0.19F, 0.17999999F, 0.16999999F, 0.15999998F, 0.14999998F, 0.13999997F,
				0.12999997F, 0.11999997F, 0.10999997F, 0.09999997F, 0.089999974F, 0.079999976F, 0.06999998F,
				0.05999998F, 0.049999982F, 0.039999984F, 0.029999984F, 0.019999985F, 0.01F, 0.01F, 0.01F};
		for (float speed : expected) {
			new ItemPipeRule<>(ONE_EACH).enter(item, MjSide.WEST);
			assertEquals(speed, item.speed());
		}
	}

	@Test
	@SuppressWarnings("unchecked")
	void anItemTurnsWhenTheOnlyExitIsToTheSide() {
		ItemPipeRule<String> rule = new ItemPipeRule<>(ONE_EACH);
		TravelingItem<String> item = new TravelingItem<>("cobble", ItemPipeRule.NORMAL_SPEED, 0);
		rule.enter(item, MjSide.WEST);
		List<ItemPipeRule.Event<String>>[] out = new List[1];

		ticksUntilEvent(rule, openOn(EnumSet.of(MjSide.NORTH)), FIRST, out);

		ItemPipeRule.Event.Out<String> leaving = assertInstanceOf(ItemPipeRule.Event.Out.class, out[0].get(0));
		assertEquals(MjSide.NORTH, leaving.face());
	}

	@Test
	@SuppressWarnings("unchecked")
	void noExitDropsTheItemAtTheCentre() {
		ItemPipeRule<String> rule = new ItemPipeRule<>(ONE_EACH);
		TravelingItem<String> item = new TravelingItem<>("cobble", ItemPipeRule.NORMAL_SPEED, 0);
		rule.enter(item, MjSide.WEST);
		List<ItemPipeRule.Event<String>>[] out = new List[1];

		// The way back is never an exit for an ordinary pipe.
		int ticks = ticksUntilEvent(rule, openOn(EnumSet.of(MjSide.WEST)), FIRST, out);

		assertEquals(49, ticks);
		assertInstanceOf(ItemPipeRule.Event.Dropped.class, out[0].get(0));
		assertEquals(new TravelingItem.Place(0.5, 0.25, 0.5), item.place());
		assertTrue(rule.items().isEmpty());
	}

	@Test
	void aFaceThatCannotTakeTheItemIsNoExit() {
		ItemPipeRule<String> rule = new ItemPipeRule<>(ONE_EACH);
		TravelingItem<String> item = new TravelingItem<>("cobble", ItemPipeRule.NORMAL_SPEED, 0);
		rule.enter(item, MjSide.WEST);
		ItemPipeRule.Exits<String> refusingEast = new ItemPipeRule.Exits<>() {
			@Override
			public boolean open(MjSide face) {
				return true;
			}

			@Override
			public boolean accepts(MjSide face, String stack) {
				return face != MjSide.EAST;
			}
		};

		assertEquals(List.of(MjSide.DOWN, MjSide.UP, MjSide.NORTH, MjSide.SOUTH),
				rule.possibleExits(item, refusingEast));
	}

	@Test
	void theChoiceAmongExitsComesFromTheRandomSource() {
		ItemPipeRule<String> rule = new ItemPipeRule<>(ONE_EACH);
		TravelingItem<String> item = new TravelingItem<>("cobble", ItemPipeRule.NORMAL_SPEED, 0);
		rule.enter(item, MjSide.WEST);
		int[] bound = new int[1];
		ItemPipeRule.Chooser third = b -> {
			bound[0] = b;
			return 2;
		};

		for (int t = 0; t < CEILING && item.toCentre(); t++) {
			rule.tick(openOn(EnumSet.allOf(MjSide.class)), third);
		}

		// Five exits in face order (down, up, north, south, east); index 2 is north.
		assertEquals(5, bound[0]);
		assertEquals(MjSide.NORTH, item.exit());
	}

	@Test
	void thePlaceOfAnItemAtTheEntryTheCentreAndTheExit() {
		TravelingItem<String> entering = new TravelingItem<>("cobble", MjSide.WEST, null, 0, 0.01F);
		assertEquals(new TravelingItem.Place(0, 0.25, 0.5), entering.place());

		TravelingItem<String> fromBelow = new TravelingItem<>("cobble", MjSide.DOWN, null, 0, 0.01F);
		assertEquals(new TravelingItem.Place(0.5, 0, 0.5), fromBelow.place());

		TravelingItem<String> atCentre = new TravelingItem<>("cobble", MjSide.WEST, null, 0.5, 0.01F);
		assertEquals(new TravelingItem.Place(0.5, 0.25, 0.5), atCentre.place());

		TravelingItem<String> leaving = new TravelingItem<>("cobble", MjSide.WEST, MjSide.EAST, 1.0, 0.01F);
		assertEquals(new TravelingItem.Place(1, 0.25, 0.5), leaving.place());

		TravelingItem<String> goingUp = new TravelingItem<>("cobble", MjSide.WEST, MjSide.UP, 1.25, 0.01F);
		assertEquals(new TravelingItem.Place(0.5, 1, 0.5), goingUp.place());

		TravelingItem<String> halfway = new TravelingItem<>("cobble", MjSide.NORTH, MjSide.SOUTH, 0.75, 0.01F);
		TravelingItem.Place p = halfway.place();
		assertEquals(0.5, p.x(), EPS);
		assertEquals(0.25, p.y(), EPS);
		assertEquals(0.75, p.z(), EPS);
	}

	/** A loaded item still heading to the centre but already past it is put at the centre and picks its exit. */
	@Test
	void anItemPastTheCentreWithNoExitReachesTheCentre() {
		ItemPipeRule<String> rule = new ItemPipeRule<>(ONE_EACH);
		TravelingItem<String> item = new TravelingItem<>("cobble", MjSide.WEST, null, 0.8, 0.01F);
		rule.load(item);

		List<ItemPipeRule.Event<String>> events = rule.tick(openOn(EnumSet.of(MjSide.EAST)), FIRST);

		assertTrue(events.isEmpty());
		assertSame(MjSide.EAST, item.exit());
		assertEquals(0.5, item.progress(), EPS);
	}

	@Test
	void anItemOutOfAPipeHasNoEntryUntilItEntersTheNext() {
		TravelingItem<String> item = new TravelingItem<>("cobble", 0.01F, 0);
		assertNull(item.entry());
		assertTrue(item.toCentre());
	}

	@Test
	@SuppressWarnings("unchecked")
	void tagStaysOnTheItemThroughThePipe() {
		ItemPipeRule<String> rule = new ItemPipeRule<>(ONE_EACH);
		TravelingItem<String> item = new TravelingItem<>("cobble", ItemPipeRule.NORMAL_SPEED, 0);
		assertNull(item.tag());
		Object tag = new Object();
		item.setTag(tag);
		rule.enter(item, MjSide.WEST);
		List<ItemPipeRule.Event<String>>[] out = new List[1];

		ticksUntilEvent(rule, openOn(EnumSet.of(MjSide.EAST)), FIRST, out);

		assertSame(tag, out[0].get(0).item().tag());
		assertNull(new TravelingItem<>("cobble", MjSide.WEST, null, 0, 0.01F).tag());
	}

	/** A pipe whose routing always answers {@code decision}, with one item entering from the west. */
	private static ItemPipeRule<String> routed(ItemPipeRule.Decision decision, TravelingItem<String> item) {
		ItemPipeRule<String> rule = new ItemPipeRule<>(PipeMaterial.COBBLESTONE, ONE_EACH, (routed, open) -> decision);
		rule.enter(item, MjSide.WEST);
		return rule;
	}

	/** The random source of a pipe that must not ask for one. */
	private static final ItemPipeRule.Chooser NEVER = bound -> {
		throw new AssertionError("the random source was asked");
	};

	@Test
	@SuppressWarnings("unchecked")
	void routingPicksTheExit() {
		TravelingItem<String> item = new TravelingItem<>("cobble", ItemPipeRule.NORMAL_SPEED, 0);
		ItemPipeRule<String> rule = routed(new ItemPipeRule.Decision.Exit(MjSide.SOUTH), item);
		List<ItemPipeRule.Event<String>>[] out = new List[1];

		int ticks = ticksUntilEvent(rule, openOn(EnumSet.allOf(MjSide.class)), NEVER, out);

		assertEquals(100, ticks);
		assertEquals(List.of(new ItemPipeRule.Event.Out<>(item, MjSide.SOUTH)), out[0]);
	}

	@Test
	@SuppressWarnings("unchecked")
	void routingMaySendTheItemBack() {
		TravelingItem<String> item = new TravelingItem<>("cobble", ItemPipeRule.NORMAL_SPEED, 0);
		ItemPipeRule<String> rule = routed(new ItemPipeRule.Decision.Exit(MjSide.WEST), item);
		List<ItemPipeRule.Event<String>>[] out = new List[1];

		int ticks = ticksUntilEvent(rule, openOn(EnumSet.allOf(MjSide.class)), NEVER, out);

		// To the centre and back is as long as a straight pipe.
		assertEquals(100, ticks);
		assertEquals(List.of(new ItemPipeRule.Event.Out<>(item, MjSide.WEST)), out[0]);
	}

	@Test
	@SuppressWarnings("unchecked")
	void routingDropEmitsDropped() {
		TravelingItem<String> item = new TravelingItem<>("cobble", ItemPipeRule.NORMAL_SPEED, 0);
		ItemPipeRule<String> rule = routed(new ItemPipeRule.Decision.Drop(), item);
		List<ItemPipeRule.Event<String>>[] out = new List[1];

		int ticks = ticksUntilEvent(rule, openOn(EnumSet.allOf(MjSide.class)), NEVER, out);

		assertEquals(49, ticks);
		assertEquals(List.of(new ItemPipeRule.Event.Dropped<>(item)), out[0]);
		assertTrue(rule.items().isEmpty());
	}

	@Test
	@SuppressWarnings("unchecked")
	void routingHoldEmitsHeldAndRemovesTheItem() {
		TravelingItem<String> item = new TravelingItem<>("cobble", ItemPipeRule.NORMAL_SPEED, 0);
		ItemPipeRule<String> rule = routed(new ItemPipeRule.Decision.Hold(), item);
		List<ItemPipeRule.Event<String>>[] out = new List[1];

		int ticks = ticksUntilEvent(rule, openOn(EnumSet.allOf(MjSide.class)), NEVER, out);

		assertEquals(49, ticks);
		assertEquals(List.of(new ItemPipeRule.Event.Held<>(item)), out[0]);
		assertTrue(rule.items().isEmpty());
	}

	@Test
	void nullDecisionKeepsTheRandomChoice() {
		TravelingItem<String> item = new TravelingItem<>("cobble", ItemPipeRule.NORMAL_SPEED, 0);
		ItemPipeRule<String> rule = routed(null, item);
		int[] bound = new int[1];

		for (int t = 0; t < CEILING && item.toCentre(); t++) {
			rule.tick(openOn(EnumSet.allOf(MjSide.class)), b -> {
				bound[0] = b;
				return 2;
			});
		}

		// The five exits of an ordinary pipe, the entry face left out; index 2 is north.
		assertEquals(5, bound[0]);
		assertEquals(MjSide.NORTH, item.exit());
	}

	@Test
	void openFacesListTheEntryFace() {
		List<List<MjSide>> asked = new ArrayList<>();
		ItemPipeRule<String> rule = new ItemPipeRule<>(PipeMaterial.COBBLESTONE, ONE_EACH, (item, open) -> {
			asked.add(open);
			return new ItemPipeRule.Decision.Drop();
		});
		// North is closed; up is open and refuses the item.
		ItemPipeRule.Exits<String> exits = new ItemPipeRule.Exits<>() {
			@Override
			public boolean open(MjSide face) {
				return face != MjSide.NORTH;
			}

			@Override
			public boolean accepts(MjSide face, String stack) {
				return face != MjSide.UP;
			}
		};
		rule.enter(new TravelingItem<>("cobble", ItemPipeRule.NORMAL_SPEED, 0), MjSide.WEST);

		for (int t = 0; t < CEILING && asked.isEmpty(); t++) {
			rule.tick(exits, NEVER);
		}

		assertEquals(List.of(List.of(MjSide.DOWN, MjSide.SOUTH, MjSide.WEST, MjSide.EAST)), asked);
	}
}
