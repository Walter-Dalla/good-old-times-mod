import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.Ether.Node;
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import wether.Side;
import wether.Side.Place;

/**
 * Runs random sequences of calls on the original's ether and on Ether, and compares after each step every notice, in
 * order, with the frequencies that were on at that moment, and the state of every frequency. Receivers and the
 * listener of all frequencies answer some notices with more changes, on their own frequency or on another.
 *
 * <p>Ours differs from the original, on purpose, in what a change made during a notice does. The original has a queue
 * for each dimension, emptied after the receivers of that dimension; a change for a dimension already passed waits for
 * the next change of the frequency; a device is not queued; and a change made while a chunk is checked breaks the
 * check. Ours has one queue, emptied after all receivers. So each step runs three times: ours must always equal the
 * original with that corrected, and must equal the original as it is in every step where nothing of that happened.
 * The other steps are counted apart, by what happened.
 *
 * <p>Not here: private frequencies, which our ether does not have, because the original never uses them in single
 * player; and the order of the dimensions, which in the original is that of a hash and in ours that of the name. The
 * two dimensions used here come in the same order in both.
 *
 * <p>With --sample, fewer sequences: enough for a planted fault.
 */
public class Compare {
	private static final int[] USED = {1, 2, 5000};
	private static final String[] DIMENSIONS = {"minecraft:overworld", "minecraft:the_end"};
	private static final int[][] EMITTERS = {{0, 64, 0}, {5, 64, 0}, {5, 70, 0}, {5, 64, 9}, {-1, 64, 40}, {40, 64, -1}};
	private static final int[][] RECEIVERS = {{1, 64, 1}, {8, 64, 8}, {8, 60, 8}, {-20, 64, 3}};
	private static final int[][] CHUNKS = {{0, 0}, {0, 0}, {-1, 2}, {2, -1}};
	private static final String[] NAMES = {"", "door", "Door", "gate"};
	/** Changes the answers to notices may make in one step: two receivers may drive each other for ever. */
	private static final int ANSWERS = 8;

	private enum Kind { TRANSMITTER, REMOVE_TRANSMITTER, RETUNE, RECEIVER, REMOVE_RECEIVER, DEVICE, STOP_DEVICE, JAM, UNJAM, BLOCK_IS_LOST, CHUNK_COMES_BACK, NAME, COLOUR, GAME_RESTARTS }

	private record Change(Kind kind, int frequency, Place at, boolean on, int number) {
	}

	/** What a receiver, or the listener of a frequency, does when told on or off. */
	private record Answer(boolean when, Change change) {
	}

	/** One of the three ethers with a world of its own around it. */
	private static final class Run implements Side.Around {
		final Side side;
		final Map<Object, List<Answer>> answers;
		final Map<Place, Integer> tuned = new HashMap<>();
		final Map<Place, Boolean> powered = new HashMap<>();
		final List<String> trace = new ArrayList<>();
		final Set<Integer> queuedDimensions = new HashSet<>();
		Kind last = Kind.NAME;
		int depth;
		int answered;
		boolean across;
		boolean device;
		boolean duringCheck;

		Run(java.util.function.Function<Side.Around, Side> side, Map<Object, List<Answer>> answers) {
			this.answers = answers;
			this.side = side.apply(this);
		}

		void step(Change change) {
			last = change.kind();
			trace.clear();
			queuedDimensions.clear();
			answered = 0;
			depth = 0;
			across = false;
			device = false;
			duringCheck = false;
			apply(change);
		}

		String state() {
			StringBuilder text = new StringBuilder();
			for (int frequency : USED) {
				text.append(frequency).append(' ').append(side.state(frequency)).append('\n');
			}
			// The original looks through its 5000 frequencies for a name: only when one may have changed.
			for (String name : last == Kind.NAME || last == Kind.GAME_RESTARTS ? NAMES : new String[0]) {
				text.append(name.isEmpty() ? "" : name + "=" + side.findByName(name) + " ");
			}
			return text.toString();
		}

		private void apply(Change change) {
			Place at = change.at();
			int frequency = change.frequency();
			if (depth > 0 && side instanceof asis.Original original) {
				note(original, change);
			}
			switch (change.kind()) {
				case TRANSMITTER -> {
					// A block has one frequency: it leaves the one it was on.
					if (tuned(at) != frequency) {
						side.removeTransmitter(tuned(at), at);
					}
					tuned.put(at, frequency);
					powered.put(at, change.on());
					side.transmitter(frequency, at, change.on());
				}
				case REMOVE_TRANSMITTER -> {
					int left = tuned.getOrDefault(at, frequency);
					tuned.remove(at);
					side.removeTransmitter(left, at);
				}
				case RETUNE -> {
					side.removeTransmitter(tuned.getOrDefault(at, 0), at);
					tuned.put(at, frequency);
					side.transmitter(frequency, at, powered.getOrDefault(at, false));
				}
				case RECEIVER -> {
					if (tuned(at) != frequency) {
						side.removeReceiver(tuned(at), at);
					}
					tuned.put(at, frequency);
					side.receiver(frequency, at);
				}
				case REMOVE_RECEIVER -> {
					int left = tuned.getOrDefault(at, frequency);
					tuned.remove(at);
					side.removeReceiver(left, at);
				}
				case DEVICE -> side.device("device" + change.number() % 3, frequency, at.dimension());
				case STOP_DEVICE -> side.stopDevice("device" + change.number() % 3);
				case JAM -> side.jam(tuned.getOrDefault(at, frequency), at);
				case UNJAM -> {
					if (tuned(at) != 0) {
						side.unjam(at);
					}
				}
				case BLOCK_IS_LOST -> tuned.remove(at);
				// A chunk that goes out says nothing to the ether; when it comes back, its emitters are checked.
				case CHUNK_COMES_BACK -> side.verify(at.dimension(), CHUNKS[change.number() % 4][0], CHUNKS[change.number() % 4][1]);
				case NAME -> side.name(frequency, NAMES[change.number() % 4]);
				case COLOUR -> side.colour(frequency, change.number() % 15 - 1);
				case GAME_RESTARTS -> {
					side.reload();
					// The blocks come back to the ether by themselves: here the emitters that are off, which the original does not save.
					for (int dimension = 0; dimension < 2; dimension++) {
						for (int[] place : EMITTERS) {
							Place emitter = new Place(dimension, place[0], place[1], place[2]);
							if (tuned(emitter) != 0) {
								side.transmitter(tuned(emitter), emitter, powered.getOrDefault(emitter, false));
							}
						}
						for (int[] place : RECEIVERS) {
							Place receiver = new Place(dimension, place[0], place[1], place[2]);
							side.receiver(tuned(receiver), receiver);
						}
					}
				}
			}
		}

		/** Writes down what the original does differently with a change made during a notice. */
		private void note(asis.Original original, Change change) {
			int frequency = switch (change.kind()) {
				case JAM -> tuned.getOrDefault(change.at(), change.frequency());
				case UNJAM -> tuned(change.at());
				default -> change.frequency();
			};
			duringCheck |= original.isVerifying();
			boolean isDevice = change.kind() == Kind.DEVICE || change.kind() == Kind.STOP_DEVICE;
			for (int told : USED) {
				if (!original.isTelling(told)) {
					continue;
				}
				// A device, and a block that is tuned again, also change the frequency they leave.
				device |= isDevice;
				if (told == frequency || told == tuned(change.at())) {
					queuedDimensions.add(told * 2 + change.at().dimension());
					across |= original.hasReceivers(told, 1 - change.at().dimension()) || queuedDimensions.contains(told * 2 + 1 - change.at().dimension());
				}
			}
		}

		private void answer(Object who, boolean on) {
			depth++;
			for (Answer answer : answers.getOrDefault(who, List.of())) {
				if (answer.when() == on && answered < ANSWERS) {
					answered++;
					apply(answer.change());
				}
			}
			depth--;
		}

		private void hear(String who, boolean on) {
			StringBuilder line = new StringBuilder(who).append(on ? " on, now on:" : " off, now on:");
			for (int frequency : USED) {
				line.append(side.isOn(frequency) ? " " + frequency : "");
			}
			trace.add(line.toString());
		}

		@Override
		public void receiver(Place at, boolean on) {
			// A receiver taken away while the others are told is still told, and there is no block to hear it.
			if (tuned(at) != 0) {
				hear(at.toString(), on);
				answer(at, on);
			}
		}

		@Override
		public void frequency(int frequency, boolean on) {
			hear("frequency " + frequency, on);
			answer(frequency, on);
		}

		@Override
		public void freed(Place at) {
			trace.add(at + " freed");
			if (at.y() == 64 && at.x() % 5 == 0 && at.x() != -20 || at.y() == 70 || at.x() == -1) {
				side.transmitter(tuned(at), at, powered.getOrDefault(at, false));
			} else {
				side.receiver(tuned(at), at);
			}
		}

		@Override
		public int tuned(Place at) {
			return tuned.getOrDefault(at, 0);
		}
	}

	/** Our ether, called as the game will call it. */
	private static final class Ours implements Side {
		private final Side.Around around;
		private final Set<Place> jammed = new HashSet<>();
		/** Emitters that are off and whose block is gone, which the original does not save and ours does, until the check of the chunk. */
		private static long savedOff;
		private Ether ether;

		Ours(Side.Around around) {
			this.around = around;
			start();
			ether.addFrequencyListener(around::frequency);
		}

		private void start() {
			ether = new Ether();
			ether.setReceiverListener((node, on) -> around.receiver(place(node), on));
		}

		private static Node node(Place at) {
			return new Node(DIMENSIONS[at.dimension()], at.x(), at.y(), at.z());
		}

		private static Place place(Node node) {
			return new Place(node.dimension().equals(DIMENSIONS[0]) ? 0 : 1, node.x(), node.y(), node.z());
		}

		@Override
		public void transmitter(int frequency, Place at, boolean on) {
			ether.setTransmitter(frequency, node(at), on);
		}

		@Override
		public void removeTransmitter(int frequency, Place at) {
			if (frequency != 0) {
				jammed.remove(at);
			}
			ether.removeTransmitter(frequency, node(at));
		}

		@Override
		public void receiver(int frequency, Place at) {
			ether.addReceiver(frequency, node(at));
		}

		@Override
		public void removeReceiver(int frequency, Place at) {
			if (frequency != 0) {
				jammed.remove(at);
			}
			ether.removeReceiver(frequency, node(at));
		}

		@Override
		public void device(String key, int frequency, int dimension) {
			ether.addMobile(key, frequency);
		}

		@Override
		public void stopDevice(String key) {
			ether.removeMobile(key);
		}

		@Override
		public void verify(int dimension, int chunkX, int chunkZ) {
			ether.verifyArea(DIMENSIONS[dimension], chunkX, chunkZ, (frequency, node) -> around.tuned(place(node)) == frequency);
		}

		@Override
		public void jam(int frequency, Place at) {
			if (frequency != 0) {
				jammed.add(at);
			}
			ether.removeTransmitter(frequency, node(at));
			ether.removeReceiver(frequency, node(at));
		}

		@Override
		public void unjam(Place at) {
			if (jammed.remove(at)) {
				around.freed(at);
			}
		}

		@Override
		public void name(int frequency, String name) {
			ether.setName(frequency, name);
		}

		@Override
		public void colour(int frequency, int colour) {
			ether.setColour(frequency, colour);
		}

		@Override
		public int findByName(String name) {
			return ether.findByName(name);
		}

		@Override
		public boolean isOn(int frequency) {
			return ether.isOn(frequency);
		}

		@Override
		public String state(int frequency) {
			StringBuilder text = new StringBuilder(ether.isOn(frequency) ? "on" : "off").append(" emitters");
			ether.emitters(frequency).forEach((node, on) -> text.append(' ').append(text(node)).append(on));
			text.append(" receivers");
			ether.receivers(frequency).forEach(node -> text.append(' ').append(text(node)));
			text.append(" devices");
			ether.mobiles(frequency).forEach(key -> text.append(' ').append(key));
			return text.append(" name ").append(ether.name(frequency)).append(" colour ").append(ether.colour(frequency)).toString();
		}

		private static String text(Node node) {
			return place(node).dimension() + "," + node.x() + "," + node.y() + "," + node.z() + ";";
		}

		@Override
		public void reload() {
			Ether.Snapshot saved = ether.snapshot();
			start();
			jammed.clear();
			ether.restore(saved);
			for (Ether.Emitter emitter : saved.emitters()) {
				if (!emitter.on() && around.tuned(place(emitter.node())) != emitter.frequency()) {
					savedOff++;
					ether.removeTransmitter(emitter.frequency(), emitter.node());
				}
			}
			ether.addFrequencyListener(around::frequency);
		}
	}

	private static Change change(Random random, boolean answer) {
		int pick = random.nextInt(answer ? 84 : 100);
		Kind kind = pick < 32 ? Kind.TRANSMITTER : pick < 42 ? Kind.REMOVE_TRANSMITTER : pick < 47 ? Kind.RETUNE
				: pick < 60 ? Kind.RECEIVER : pick < 66 ? Kind.REMOVE_RECEIVER : pick < 71 ? Kind.DEVICE : pick < 75 ? Kind.STOP_DEVICE
				: pick < 80 ? Kind.JAM : pick < 84 ? Kind.UNJAM : pick < 88 ? Kind.BLOCK_IS_LOST : pick < 94 ? Kind.CHUNK_COMES_BACK
				: pick < 96 ? Kind.NAME : pick < 98 ? Kind.COLOUR : Kind.GAME_RESTARTS;
		boolean receiver = kind == Kind.RECEIVER || kind == Kind.REMOVE_RECEIVER || (kind == Kind.JAM || kind == Kind.UNJAM) && random.nextBoolean();
		int[] place = receiver ? RECEIVERS[random.nextInt(RECEIVERS.length)] : EMITTERS[random.nextInt(EMITTERS.length)];
		boolean mayBeNone = kind.ordinal() < Kind.DEVICE.ordinal();
		int frequency = mayBeNone && random.nextInt(20) == 0 ? 0 : USED[Math.min(random.nextInt(5) / 2, 2)];
		return new Change(kind, frequency, new Place(random.nextInt(3) / 2, place[0], place[1], place[2]), random.nextInt(5) < 3, random.nextInt(1 << 20));
	}

	private static Map<Object, List<Answer>> answers(Random random) {
		Map<Object, List<Answer>> answers = new HashMap<>();
		for (int left = random.nextInt(6); left > 0; left--) {
			int[] place = RECEIVERS[random.nextInt(RECEIVERS.length)];
			Object who = random.nextInt(6) == 0 ? (Object) USED[random.nextInt(2)] : new Place(random.nextInt(3) / 2, place[0], place[1], place[2]);
			answers.computeIfAbsent(who, key -> new ArrayList<>()).add(new Answer(random.nextBoolean(), change(random, true)));
		}
		return answers;
	}

	private static int shown;

	private static void show(String what, List<Change> changes, Map<Object, List<Answer>> answers, Run theirs, Run ours) {
		if (shown++ < 3) {
			System.out.println("  DIFF " + what + " after " + changes.size() + " changes, the last " + changes.getLast() + "\n  answers " + answers
					+ "\n  original " + theirs.trace + "\n" + theirs.state() + "\n  ours     " + ours.trace + "\n" + ours.state());
		}
	}

	public static void main(String[] args) {
		boolean sample = args.length == 1 && args[0].equals("--sample");
		if (args.length > 0 && !sample) {
			throw new IllegalArgumentException(String.join(" ", args));
		}
		Random random = new Random(12);
		long cases = 0;
		long differences = 0;
		long plain = 0;
		long plainDifferences = 0;
		long notices = 0;
		long answered = 0;
		long twoDimensions = 0;
		long device = 0;
		long duringCheck = 0;
		for (int sequence = sample ? 4_000 : 30_000; sequence > 0; sequence--) {
			Map<Object, List<Answer>> answers = answers(random);
			Run ours = new Run(Ours::new, answers);
			Run corrected = new Run(around -> new corrected.Original(around, USED), answers);
			Run asis = new Run(around -> new asis.Original(around, USED), answers);
			boolean follows = true;
			List<Change> changes = new ArrayList<>();
			for (int step = 0; step < 60; step++) {
				Change change = change(random, false);
				changes.add(change);
				ours.step(change);
				cases++;
				notices += ours.trace.size();
				answered += ours.answered;
				String state = ours.state();
				boolean broke = false;
				try {
					corrected.step(change);
				} catch (ConcurrentModificationException e) {
					broke = true;
				}
				if (broke || !corrected.trace.equals(ours.trace) || !corrected.state().equals(state)) {
					differences++;
					show("from the corrected original", changes, answers, corrected, ours);
					break;
				}
				if (!follows) {
					continue;
				}
				try {
					asis.step(change);
				} catch (ConcurrentModificationException e) {
					broke = true;
				}
				plain++;
				if (!broke && asis.trace.equals(ours.trace) && Objects.equals(asis.state(), state) && !((asis.Original) asis.side).isStuck()) {
					continue;
				}
				// From here on the original has another state: the rest of the sequence is only for the corrected one.
				follows = false;
				if (asis.device) {
					device++;
				} else if (asis.across) {
					twoDimensions++;
				} else if (asis.duringCheck) {
					duringCheck++;
				} else {
					plainDifferences++;
					show("from the original as it is", changes, answers, asis, ours);
				}
			}
		}
		System.out.println("against the original with one queue: cases=" + cases + " differences=" + differences + " (" + notices + " notices, " + answered + " answered with a change)");
		System.out.println("against the original as it is: cases=" + plain + " differences=" + plainDifferences);
		System.out.println("known, not in the line above: " + twoDimensions + " with changes queued for a frequency with two dimensions, "
				+ device + " with a device changed while receivers were told, " + duringCheck + " with a change made while a chunk was checked");
		System.out.println("known, taken out before comparing: " + Ours.savedOff + " emitters off and with no block, which only ours saves");
		boolean good = differences + plainDifferences == 0 && twoDimensions > 0 && device > 0 && duringCheck > 0;
		System.exit(good ? 0 : 1);
	}
}
