package com.goodoldtimes.wirelessredstone.ether;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.wirelessredstone.ether.Ether.Emitter;
import com.goodoldtimes.wirelessredstone.ether.Ether.Node;
import com.goodoldtimes.wirelessredstone.ether.Ether.Snapshot;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The ether: who turns a frequency on, who is told and when, what is saved. */
class EtherTest {
	private static final String OVERWORLD = "minecraft:overworld";
	private static final String NETHER = "minecraft:the_nether";
	private static final int FREQUENCY = 7;

	private final Ether ether = new Ether();
	private final List<String> told = new ArrayList<>();

	private static Node node(int x, int z) {
		return new Node(OVERWORLD, x, 64, z);
	}

	private static String line(Node node, boolean on) {
		return node.x() + (on ? " on" : " off");
	}

	@BeforeEach
	void listen() {
		ether.setReceiverListener((node, on) -> told.add(line(node, on)));
	}

	@Test
	void aFrequencyIsOnWhileAnyEmitterIs() {
		ether.setTransmitter(FREQUENCY, node(0, 0), true);
		ether.setTransmitter(FREQUENCY, node(1, 0), true);
		ether.setTransmitter(FREQUENCY, node(0, 0), false);
		assertTrue(ether.isOn(FREQUENCY));
		assertFalse(ether.isOn(FREQUENCY + 1));
		ether.setTransmitter(FREQUENCY, node(1, 0), false);
		assertFalse(ether.isOn(FREQUENCY));
		assertEquals(2, ether.emitters(FREQUENCY).size(), "an emitter that is off is still there");
	}

	@Test
	void theCountIsSummedOverTheDimensions() {
		Node here = new Node(OVERWORLD, 5, 64, 5);
		Node there = new Node(NETHER, 5, 64, 5);
		ether.setTransmitter(FREQUENCY, here, true);
		ether.setTransmitter(FREQUENCY, there, true);
		ether.removeTransmitter(FREQUENCY, here);
		assertTrue(ether.isOn(FREQUENCY), "the same place in the Nether is another emitter");
		ether.removeTransmitter(FREQUENCY, there);
		assertFalse(ether.isOn(FREQUENCY));
	}

	@Test
	void receiversAreToldOnlyWhenTheStateChanges() {
		ether.addReceiver(FREQUENCY, node(9, 0));
		assertEquals(List.of("9 off"), told, "a new receiver is told the present state");
		told.clear();
		ether.setTransmitter(FREQUENCY, node(0, 0), true);
		ether.setTransmitter(FREQUENCY, node(0, 0), true);
		ether.setTransmitter(FREQUENCY, node(1, 0), true);
		ether.removeTransmitter(FREQUENCY, node(1, 0));
		ether.setTransmitter(FREQUENCY + 1, node(2, 0), true);
		assertEquals(List.of("9 on"), told);
		ether.setTransmitter(FREQUENCY, node(0, 0), false);
		assertEquals(List.of("9 on", "9 off"), told);
	}

	@Test
	void aRemovedReceiverIsNotTold() {
		ether.addReceiver(FREQUENCY, node(9, 0));
		ether.removeReceiver(FREQUENCY, node(9, 0));
		told.clear();
		ether.setTransmitter(FREQUENCY, node(0, 0), true);
		assertEquals(List.of(), told);
	}

	@Test
	void receiversAreToldFromTheHighestPlaceDown() {
		List<Node> places = List.of(new Node(OVERWORLD, 3, 60, 0), new Node(OVERWORLD, 2, 70, 0), new Node(OVERWORLD, 2, 64, 5),
				new Node(OVERWORLD, 2, 64, -5), new Node(OVERWORLD, -9, 99, 9));
		for (int i : new int[] {2, 0, 4, 1, 3}) {
			ether.addReceiver(FREQUENCY, places.get(i));
		}
		List<Node> order = new ArrayList<>();
		ether.setReceiverListener((node, on) -> order.add(node));
		ether.setTransmitter(FREQUENCY, node(0, 0), true);
		assertEquals(places, order);
	}

	@Test
	void aChangeQueuedDuringANotificationIsAppliedBeforeTheCallReturns() {
		// Receiver 1 drives transmitter 11 of the same frequency; receiver 2 adds a receiver and leaves.
		ether.addReceiver(FREQUENCY, node(1, 0));
		ether.addReceiver(FREQUENCY, node(2, 0));
		ether.addReceiver(FREQUENCY, node(3, 0));
		told.clear();
		ether.setReceiverListener((node, on) -> {
			told.add(line(node, on));
			if (node.x() == 1) {
				ether.setTransmitter(FREQUENCY, node(11, 0), on);
				assertFalse(ether.emitters(FREQUENCY).containsKey(node(11, 0)), "queued while the receivers are being told");
			}
			if (node.x() == 2 && on) {
				ether.addReceiver(FREQUENCY, node(4, 0));
				ether.removeReceiver(FREQUENCY, node(2, 0));
			}
		});
		ether.setTransmitter(FREQUENCY, node(0, 0), true);
		assertEquals(List.of("3 on", "2 on", "1 on", "4 on"), told);
		assertEquals(Set.of(node(1, 0), node(3, 0), node(4, 0)), ether.receivers(FREQUENCY));
		assertTrue(ether.emitters(FREQUENCY).get(node(11, 0)));

		// The loop now holds itself on.
		told.clear();
		ether.setTransmitter(FREQUENCY, node(0, 0), false);
		assertTrue(ether.isOn(FREQUENCY));
		assertEquals(List.of(), told);
	}

	@Test
	void queuedChangesRunInTheOrderTheyCame() {
		ether.addReceiver(FREQUENCY, node(1, 0));
		told.clear();
		ether.setReceiverListener((node, on) -> {
			told.add(line(node, on));
			if (told.size() == 1) {
				ether.removeTransmitter(FREQUENCY, node(0, 0));
				ether.setTransmitter(FREQUENCY, node(0, 0), true);
				ether.setTransmitter(FREQUENCY, node(0, 0), false);
			}
		});
		ether.setTransmitter(FREQUENCY, node(0, 0), true);
		assertEquals(List.of("1 on", "1 off", "1 on", "1 off"), told);
		assertFalse(ether.isOn(FREQUENCY));
	}

	@Test
	void aReceiverMayDriveAnotherFrequency() {
		ether.addReceiver(FREQUENCY, node(1, 0));
		ether.addReceiver(FREQUENCY + 1, node(2, 0));
		told.clear();
		ether.setReceiverListener((node, on) -> {
			told.add(line(node, on));
			ether.setTransmitter(node.x() == 1 ? FREQUENCY + 1 : FREQUENCY, node(10 + node.x(), 0), on);
		});
		ether.setTransmitter(FREQUENCY, node(0, 0), true);
		assertEquals(List.of("1 on", "2 on"), told);
		assertTrue(ether.emitters(FREQUENCY).get(node(12, 0)));
	}

	@Test
	void aFailingListenerDoesNotLeaveTheFrequencyStuck() {
		ether.addReceiver(FREQUENCY, node(1, 0));
		ether.setReceiverListener((node, on) -> {
			throw new IllegalStateException();
		});
		assertThrows(IllegalStateException.class, () -> ether.setTransmitter(FREQUENCY, node(0, 0), true));
		ether.setReceiverListener((node, on) -> {
		});
		ether.setTransmitter(FREQUENCY, node(0, 0), false);
		assertFalse(ether.isOn(FREQUENCY));
	}

	@Test
	void anEmitterOfAnUnloadedAreaStaysOnAndOnlyRemovalTakesItOut() {
		ether.setTransmitter(FREQUENCY, node(1000, 1000), true);
		// Other areas come and go; nothing says "unloaded" to the ether.
		ether.verifyArea(OVERWORLD, 0, 0, (frequency, node) -> false);
		assertTrue(ether.isOn(FREQUENCY));
		assertEquals(List.of(new Emitter(FREQUENCY, node(1000, 1000), true)), ether.snapshot().emitters());
		ether.removeTransmitter(FREQUENCY, node(1000, 1000));
		assertFalse(ether.isOn(FREQUENCY));
		assertEquals(List.of(), ether.snapshot().emitters());
	}

	@Test
	void orphansAreDroppedInTheChunkAskedForNotInTheMirroredOne() {
		Node orphan = node(-1, 40);
		Node standing = node(-16, 47);
		Node mirrored = node(40, -1);
		Node nether = new Node(NETHER, -1, 64, 40);
		for (Node node : List.of(orphan, standing, mirrored, nether)) {
			ether.setTransmitter(FREQUENCY, node, true);
		}
		assertEquals(List.of(new Emitter(FREQUENCY, orphan, true)),
				ether.verifyArea(OVERWORLD, -1, 2, (frequency, node) -> frequency == FREQUENCY && node.equals(standing)));
		assertEquals(Set.of(standing, mirrored, nether), ether.emitters(FREQUENCY).keySet());
	}

	@Test
	void theLastOrphanTurnsItsFrequencyOff() {
		ether.addReceiver(FREQUENCY, node(9, 0));
		ether.setTransmitter(FREQUENCY, node(0, 0), true);
		told.clear();
		ether.verifyArea(OVERWORLD, 0, 0, (frequency, node) -> false);
		assertEquals(List.of("9 off"), told);
	}

	@Test
	void anOrphanTakenUpAgainByWhatTheFirstOneCausesStays() {
		Node node = node(0, 0);
		ether.addReceiver(FREQUENCY, node(9, 0));
		ether.setTransmitter(FREQUENCY, node, true);
		ether.setTransmitter(FREQUENCY + 1, node, true);
		List<Integer> standing = new ArrayList<>();
		ether.setReceiverListener((receiver, on) -> standing.add(FREQUENCY + 1));
		assertEquals(List.of(new Emitter(FREQUENCY, node, true)), ether.verifyArea(OVERWORLD, 0, 0, (frequency, at) -> standing.contains(frequency)));
		assertTrue(ether.isOn(FREQUENCY + 1));
	}

	@Test
	void aMobileEmitterTunedAgainByAReceiverStaysOnThatFrequencyOnly() {
		ether.addReceiver(FREQUENCY, node(9, 0));
		ether.addMobile("player", FREQUENCY);
		ether.setReceiverListener((node, on) -> ether.addMobile("player", 30));
		ether.addMobile("player", 40);
		assertTrue(ether.isOn(30));
		assertFalse(ether.isOn(40));
		ether.removeMobile("player");
		assertFalse(ether.isOn(30), "nothing is left behind");
	}

	@Test
	void aMobileEmitterStoppedBeforeItsQueuedEntryRunsDoesNotEnter() {
		ether.addReceiver(FREQUENCY, node(9, 0));
		ether.setReceiverListener((node, on) -> {
			if (node.x() == 9 && on) {
				ether.addReceiver(FREQUENCY, node(1, 0));
				ether.addMobile("player", FREQUENCY);
			} else if (node.x() == 1) {
				ether.removeMobile("player");
			}
		});
		ether.setTransmitter(FREQUENCY, node(0, 0), true);
		assertEquals(Set.of(), ether.mobiles(FREQUENCY));
		ether.setTransmitter(FREQUENCY, node(0, 0), false);
		assertFalse(ether.isOn(FREQUENCY));
	}

	@Test
	void aMobileEmitterCountsAsOne() {
		ether.addMobile("player", FREQUENCY);
		ether.addMobile("player", FREQUENCY);
		assertTrue(ether.isOn(FREQUENCY));
		ether.addMobile("player", FREQUENCY + 1);
		assertFalse(ether.isOn(FREQUENCY), "one device, one frequency");
		assertEquals(Set.of("player"), ether.mobiles(FREQUENCY + 1));
		ether.removeMobile("player");
		ether.removeMobile("player");
		assertFalse(ether.isOn(FREQUENCY + 1));
	}

	@Test
	void aMobileEmitterStoppedDuringANotificationIsQueuedToo() {
		ether.addReceiver(FREQUENCY, node(1, 0));
		told.clear();
		ether.setReceiverListener((node, on) -> {
			told.add(line(node, on));
			if (on) {
				ether.removeMobile("player");
			}
		});
		ether.addMobile("player", FREQUENCY);
		assertEquals(List.of("1 on", "1 off"), told);
		assertFalse(ether.isOn(FREQUENCY));
		assertEquals(Set.of(), ether.mobiles(FREQUENCY));
	}

	@Test
	void frequencyListenersHearEachChangeOnce() {
		List<String> heard = new ArrayList<>();
		Ether.FrequencyListener listener = (frequency, on) -> heard.add(frequency + " " + on);
		ether.addFrequencyListener(listener);
		ether.addMobile("a", 12);
		ether.addMobile("b", 12);
		ether.removeMobile("a");
		ether.removeMobile("b");
		ether.removeFrequencyListener(listener);
		ether.addMobile("a", 12);
		assertEquals(List.of("12 true", "12 false"), heard);
	}

	@Test
	void frequencyZeroIsNone() {
		ether.setTransmitter(0, node(0, 0), true);
		ether.addReceiver(0, node(1, 0));
		ether.addMobile("player", 0);
		assertFalse(ether.isOn(0));
		assertEquals(List.of(), told);
		assertEquals(List.of(), ether.snapshot().emitters());
		assertThrows(IllegalArgumentException.class, () -> ether.setTransmitter(5001, node(0, 0), true));
		assertThrows(IllegalArgumentException.class, () -> ether.isOn(-1));
	}

	@Test
	void namesHaveTwentyLettersAndTheLowestFrequencyAnswers() {
		assertTrue(ether.setName(30, "a".repeat(20)));
		assertFalse(ether.setName(30, "a".repeat(21)));
		assertFalse(ether.setName(0, "none"));
		assertEquals("a".repeat(20), ether.name(30));
		ether.setName(40, "door");
		ether.setName(20, "door");
		assertEquals(20, ether.findByName("door"));
		assertEquals(Ether.NOT_FOUND, ether.findByName("Door"));
		ether.setName(20, "");
		assertEquals("", ether.name(20));
		assertEquals(40, ether.findByName("door"));
	}

	@Test
	void thereAreFourteenColours() {
		assertEquals(Ether.NO_COLOUR, ether.colour(5));
		assertTrue(ether.setColour(5, 0));
		assertTrue(ether.setColour(5, 13));
		assertFalse(ether.setColour(5, 14));
		assertFalse(ether.setColour(0, 3));
		assertEquals(13, ether.colour(5));
		assertTrue(ether.setColour(5, Ether.NO_COLOUR));
		assertEquals(Ether.NO_COLOUR, ether.colour(5));
	}

	@Test
	void restoreEqualsSnapshot() {
		ether.setTransmitter(FREQUENCY, node(0, 0), true);
		ether.setTransmitter(FREQUENCY, new Node(NETHER, 3, 4, 5), false);
		ether.setTransmitter(5000, node(-9, 2), true);
		ether.setName(FREQUENCY, "door");
		ether.setColour(5000, 4);
		ether.addReceiver(FREQUENCY, node(8, 8));
		ether.addMobile("player", 99);
		Snapshot saved = ether.snapshot();

		Ether loaded = new Ether();
		loaded.setTransmitter(1, node(0, 0), true);
		loaded.setName(1, "gone");
		loaded.addReceiver(FREQUENCY, node(9, 0));
		loaded.setReceiverListener((node, on) -> told.add(line(node, on)));
		told.clear();
		loaded.restore(saved);
		assertEquals(saved, loaded.snapshot());
		assertTrue(loaded.isOn(FREQUENCY));
		assertTrue(loaded.isOn(5000));
		assertFalse(loaded.isOn(1));
		assertFalse(loaded.isOn(99), "a mobile emitter is not saved");
		assertEquals(List.of("9 on"), told, "the receivers registered before are kept and told");
	}

	@Test
	void blocksLoadInTheOrderJammerTransmitterReceiver() {
		assertEquals(List.of(2, 4, 6), List.of(Ether.JAMMER_LOAD_TICKS, Ether.TRANSMITTER_LOAD_TICKS, Ether.RECEIVER_LOAD_TICKS));
	}
}
