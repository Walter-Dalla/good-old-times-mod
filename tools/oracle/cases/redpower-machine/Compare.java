import com.goodoldtimes.redpower.machine.ItemMatch;
import com.goodoldtimes.redpower.machine.MachineBuffer;
import com.goodoldtimes.redpower.machine.MachineOutput;
import com.goodoldtimes.redpower.machine.MachineWorld;
import eloraam.core.ITubeConnectable;
import eloraam.core.MachineLib;
import eloraam.core.TubeItem;
import eloraam.core.WorldCoord;
import eloraam.machine.Drained;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * Runs the comparison of stacks, the patterns, the output and the buffer of RedPower 2's machines beside ours.
 * Usage: Compare [--sample | --bands]; exits 1 when a line has differences and 2 when a wrong rule planted here is
 * not caught. --bands prints which wears the original finds equal, for the table of ItemMatchTest.
 */
public final class Compare {
	private static final long SEED = 20261225L;
	private static final Item[] ITEMS = {
			new Item(1, 0, false, 64), new Item(2, 0, true, 64), new Item(3, 0, true, 16), new Item(4, 1, false, 1),
			new Item(5, 2, false, 1), new Item(6, 3, false, 1), new Item(7, 4, false, 1), new Item(8, 32, false, 1),
			new Item(9, 59, false, 1), new Item(10, 131, false, 1), new Item(11, 250, false, 1), new Item(12, 1561, false, 1)};
	/** Above this a wear is drawn at both ends of the range only. */
	private static final int EVERY_WEAR = 300;
	private static final int SUBTYPES = 16;
	private static final String PLAIN = "";
	private static final Stack NOTHING = new Stack(ITEMS[0], 0, 0, PLAIN);

	private static boolean failed;

	private Compare() {
	}

	/** A stack as our rules get it; it never changes. */
	private record Stack(Item item, int metadata, int count, String data) {
		static Stack of(ItemStack stack) {
			return stack == null || stack.size == 0 ? NOTHING : new Stack(stack.item, stack.metadata, stack.size, stack.data);
		}

		Stack counting(int other) {
			return other == 0 ? NOTHING : new Stack(item, metadata, other, data);
		}

		/** As the game compares two stacks today: the data counts. */
		boolean merges(Stack other) {
			return item == other.item && metadata == other.metadata && data.equals(other.data);
		}

		ItemStack original() {
			return count == 0 ? null : new ItemStack(item, count, metadata, data);
		}
	}

	/** What our comparison reads, with the wear moved by {@code shift}: 0 for the right one. */
	private record View(int shift) implements ItemMatch.View<Stack> {
		@Override
		public Object item(Stack stack) {
			return stack.item;
		}

		@Override
		public Object distinction(Stack stack) {
			return List.of(stack.item.subtypes ? stack.metadata : 0, stack.data);
		}

		@Override
		public int wear(Stack stack) {
			return stack.item.subtypes ? 0 : stack.metadata + shift;
		}

		@Override
		public int largestWear(Stack stack) {
			return stack.item.largest;
		}

		@Override
		public int count(Stack stack) {
			return stack.count;
		}
	}

	private static void report(String what, long cases, long differences) {
		System.out.println(what + ": cases=" + cases + " differences=" + differences);
		failed |= differences > 0;
	}

	/** A wrong rule planted here must differ from the original. */
	private static void caught(String fault, long differences) {
		System.out.println("planted, " + fault + ": " + (differences > 0 ? "caught" : "NOT CAUGHT"));
		if (differences == 0) {
			System.exit(2);
		}
	}

	private static void ours(String what, boolean holds) {
		System.out.println("ours, " + what + ": " + (holds ? "as decided" : "NOT AS DECIDED"));
		failed |= !holds;
	}

	// The comparison of two stacks.

	private static int[] wears(Item item) {
		int last = item.subtypes ? SUBTYPES - 1 : item.largest + 1;
		if (last <= EVERY_WEAR) {
			return java.util.stream.IntStream.rangeClosed(0, last).toArray();
		}
		return java.util.stream.IntStream.rangeClosed(0, last).filter(wear -> wear < 40 || wear > last - 40).toArray();
	}

	private static long[] compareStacks(int shift) {
		ItemMatch<Stack> match = new ItemMatch<>(new View(shift));
		long cases = 0;
		long differences = 0;
		for (Item one : ITEMS) {
			for (Item other : ITEMS) {
				for (int wear : wears(one)) {
					for (int otherWear : one == other ? wears(other) : new int[] {0, 1, wear}) {
						Stack a = new Stack(one, wear, 1, PLAIN);
						Stack b = new Stack(other, otherWear, 1, PLAIN);
						cases++;
						if (match.matches(a, b) != (MachineLib.compareItem(a.original(), b.original()) == 0)) {
							differences++;
						}
					}
				}
			}
		}
		return new long[] {cases, differences};
	}

	/** For each item that wears, the runs of wear the original finds equal to the first of the run. */
	private static void printBands() {
		for (Item item : ITEMS) {
			if (item.largest == 0) {
				continue;
			}
			StringBuilder line = new StringBuilder("largest " + item.largest + ":");
			for (int representative : new int[] {0, 2, item.largest - 1, item.largest}) {
				List<Integer> same = new ArrayList<>();
				for (int wear = 0; wear <= item.largest + 1; wear++) {
					if (MachineLib.compareItem(new ItemStack(item, 1, representative, PLAIN), new ItemStack(item, 1, wear, PLAIN)) == 0) {
						same.add(wear);
					}
				}
				line.append(" as ").append(representative).append(" = ")
						.append(same.size() > 6 ? same.subList(0, 2) + ".." + same.subList(same.size() - 3, same.size()) : same).append(';');
			}
			System.out.println(line);
		}
	}

	// The patterns.

	/** Slots of the original: what is taken out stays taken out. */
	private static class Slots extends BlockEntity implements Inventory {
		final ItemStack[] held;
		final int most;

		Slots(List<Stack> stacks, int most) {
			this.held = stacks.stream().map(Stack::original).toArray(ItemStack[]::new);
			this.most = most;
		}

		@Override
		public int getSize() {
			return held.length;
		}

		@Override
		public ItemStack getItem(int slot) {
			return held[slot];
		}

		@Override
		public void setItem(int slot, ItemStack item) {
			held[slot] = item;
		}

		@Override
		public int getMaxStackSize() {
			return most;
		}

		@Override
		public ItemStack removeItem(int slot, int amount) {
			ItemStack stack = held[slot];
			if (stack.size <= amount) {
				held[slot] = null;
				return stack;
			}
			return stack.split(amount);
		}

		List<Stack> stacks() {
			return Arrays.stream(held).map(Stack::of).toList();
		}
	}

	/** Few items and few wears, for stacks to meet; {@code most} is the largest count. */
	private static Stack draw(Random random, int most) {
		Item item = ITEMS[random.nextInt(6)];
		int metadata = item.subtypes ? random.nextInt(2) : random.nextInt(item.largest + 2);
		return new Stack(item, metadata, 1 + random.nextInt(Math.min(most, item.stack)), PLAIN);
	}

	private static List<Stack> draw(Random random, int slots, int empties, int most) {
		List<Stack> stacks = new ArrayList<>();
		for (int slot = 0; slot < slots; slot++) {
			stacks.add(random.nextInt(4) < empties ? NOTHING : draw(random, most));
		}
		return stacks;
	}

	private static long comparePatterns(int rounds) {
		Random random = new Random(SEED);
		ItemMatch<Stack> match = new ItemMatch<>(new View(0));
		long differences = 0;
		for (int round = 0; round < rounds; round++) {
			List<Stack> wanted = draw(random, 9, random.nextInt(5), 8);
			List<Stack> stock = draw(random, 9 + random.nextInt(19), random.nextInt(4), 8);
			ItemStack[] filter = wanted.stream().map(Stack::original).toArray(ItemStack[]::new);
			MachineLib.FilterMap map = MachineLib.makeFilterMap(filter);
			ItemMatch<Stack>.Pattern pattern = match.pattern(wanted);
			Slots slots = new Slots(stock, 64);
			Stack asked = draw(random, 8);

			boolean same = pattern.isEmpty() == (map.size() == 0);
			same &= pattern.firstMatch(asked) == map.firstMatch(asked.original());
			same &= pattern.accepts(asked) == (map.size() == 0 || map.containsKey(asked.original()));
			int[] missing = MachineLib.genMatchCounts(map);
			same &= Arrays.equals(missing, pattern.missing(List.of()));
			MachineLib.decMatchCounts(map, missing, slots, 0, slots.getSize());
			same &= Arrays.equals(missing, pattern.missing(stock));
			same &= MachineLib.isMatchEmpty(missing) == ItemMatch.isComplete(missing);
			same &= MachineLib.decMatchCount(map, missing, asked.original()) == pattern.wanted(asked, stock);
			int complete = MachineLib.matchAnyStack(map, slots, 0, slots.getSize());
			same &= complete == pattern.firstComplete(stock);

			Stack gathered = complete < 0 ? asked : wanted.get(complete);
			int[] taken = match.gather(gathered, gathered.count, stock);
			ItemStack collected = MachineLib.collectOneStack(slots, 0, slots.getSize(), gathered.original());
			List<Stack> left = new ArrayList<>();
			for (int slot = 0; slot < stock.size(); slot++) {
				left.add(stock.get(slot).counting(stock.get(slot).count - taken[slot]));
			}
			same &= left.equals(slots.stacks());
			same &= Arrays.stream(taken).sum() == (collected == null ? 0 : collected.size);
			differences += same ? 0 : 1;
		}
		return differences;
	}

	// The output.

	/** What a tube in front was given. */
	private record Entered(Stack stack, int side, int mode, int colour) {
	}

	private record Thrown(Stack stack, List<Double> at, List<Double> speed, int delay) {
	}

	private record Outcome(Stack left, Entered entered, List<Stack> held, Thrown thrown) {
	}

	/** What is in front, as drawn: a tube, an inventory, both or neither, in a cell that may be solid. */
	private record Front(boolean tube, boolean route, boolean accepts, List<Stack> held, int most, boolean solid) {
		boolean inventory() {
			return held != null;
		}
	}

	private static final class TubeFront extends BlockEntity implements ITubeConnectable {
		final Front front;
		Entered entered;

		TubeFront(Front front) {
			this.front = front;
		}

		@Override
		public boolean tubeItemEnter(int side, int state, TubeItem item) {
			if (front.accepts) {
				entered = new Entered(Stack.of(item.item), side, state, item.color);
			}
			return front.accepts;
		}
	}

	private static final class BothFront extends Slots implements ITubeConnectable {
		final TubeFront tube;

		BothFront(Front front) {
			super(front.held, front.most);
			this.tube = new TubeFront(front);
		}

		@Override
		public boolean tubeItemEnter(int side, int state, TubeItem item) {
			return tube.tubeItemEnter(side, state, item);
		}
	}

	private static Front drawFront(Random random) {
		boolean tube = random.nextInt(3) == 0;
		List<Stack> held = random.nextInt(5) < 3 ? draw(random, 1 + random.nextInt(4), random.nextInt(3), 64) : null;
		return new Front(tube, random.nextBoolean(), random.nextInt(4) > 0, held, random.nextInt(4) == 0 ? 16 : 64, random.nextInt(3) == 0);
	}

	private static Outcome original(Front front, WorldCoord cell, int side, Stack stack, int colour) {
		World world = new World();
		WorldCoord there = cell.copy();
		there.step(side);
		world.frontX = there.x;
		world.frontY = there.y;
		world.frontZ = there.z;
		world.route = front.route;
		world.solid = front.solid;
		if (front.tube) {
			world.front = front.inventory() ? new BothFront(front) : new TubeFront(front);
		} else {
			world.front = front.inventory() ? new Slots(front.held, front.most) : null;
		}
		TubeItem item = new TubeItem(0, new ItemStack(stack.item, stack.count, stack.metadata, stack.data));
		item.color = (byte) colour;
		boolean sent = MachineLib.handleItem(world, item, cell, side);
		Entered entered = world.front instanceof TubeFront tube ? tube.entered : world.front instanceof BothFront both ? both.tube.entered : null;
		Thrown thrown = world.thrown == null ? null : new Thrown(Stack.of(world.thrown.item),
				List.of(world.thrown.x, world.thrown.y, world.thrown.z),
				List.of(world.thrown.velocityX, world.thrown.velocityY, world.thrown.velocityZ), world.thrown.pickUpDelay);
		return new Outcome(sent ? NOTHING : Stack.of(item.item), entered, world.front instanceof Slots slots ? slots.stacks() : null, thrown);
	}

	/** The world our output asks: it only answers, and says what happened to it. */
	private static final class OurWorld implements MachineWorld<WorldCoord, Stack> {
		private final Front front;
		private final List<Stack> held;
		private Entered entered;
		private Thrown thrown;

		OurWorld(Front front) {
			this.front = front;
			this.held = front.inventory() ? new ArrayList<>(front.held) : null;
		}

		@Override
		public boolean isEmpty(Stack stack) {
			return stack.count == 0;
		}

		@Override
		public Stack nothing() {
			return NOTHING;
		}

		@Override
		public Stack enterTube(WorldCoord cell, int side, Stack stack, int colour) {
			if (!front.tube || !front.route || !front.accepts) {
				return stack;
			}
			entered = new Entered(stack, side ^ 1, 0, colour);
			return NOTHING;
		}

		@Override
		public Stack insert(WorldCoord cell, int side, Stack stack) {
			int left = stack.count;
			for (int slot = 0; held != null && slot < held.size() && left > 0; slot++) {
				Stack there = held.get(slot);
				int room = Math.min(stack.item.stack, front.most) - there.count;
				if (there.count > 0 && room > 0 && there.merges(stack)) {
					int moved = Math.min(room, left);
					held.set(slot, there.counting(there.count + moved));
					left -= moved;
				}
			}
			for (int slot = 0; held != null && slot < held.size() && left > 0; slot++) {
				if (held.get(slot).count == 0) {
					int moved = Math.min(front.most, left);
					held.set(slot, stack.counting(moved));
					left -= moved;
				}
			}
			return stack.counting(left);
		}

		@Override
		public boolean holdsItems(WorldCoord cell, int side) {
			return front.tube || front.inventory();
		}

		@Override
		public boolean isSolid(WorldCoord cell, int side) {
			return front.solid;
		}

		@Override
		public void throwOut(WorldCoord cell, int side, Stack stack, double speed, int pickupDelay) {
			WorldCoord there = cell.copy();
			there.step(side);
			List<Double> away = List.of((there.x - cell.x) * speed, (there.y - cell.y) * speed, (there.z - cell.z) * speed);
			thrown = new Thrown(stack, List.of(there.x + 0.5, there.y + 0.5, there.z + 0.5), away, pickupDelay);
		}
	}

	private static Outcome ours(Front front, WorldCoord cell, int side, Stack stack, int colour) {
		OurWorld world = new OurWorld(front);
		Stack left = MachineOutput.send(world, cell, side, stack, colour);
		return new Outcome(left, world.entered, world.held, world.thrown);
	}

	private static boolean same(Outcome one, Outcome other) {
		return one.left.equals(other.left) && Objects.equals(one.entered, other.entered) && Objects.equals(one.held, other.held)
				&& sameThrow(one.thrown, other.thrown);
	}

	/** Zero has two signs in a speed. */
	private static boolean sameThrow(Thrown one, Thrown other) {
		if (one == null || other == null) {
			return one == other;
		}
		for (int axis = 0; axis < 3; axis++) {
			if (one.speed.get(axis).doubleValue() != other.speed.get(axis).doubleValue()) {
				return false;
			}
		}
		return one.stack.equals(other.stack) && one.at.equals(other.at) && one.delay == other.delay;
	}

	private static long compareOutput(int rounds) {
		Random random = new Random(SEED);
		long differences = 0;
		int[] ways = new int[5];
		for (int round = 0; round < rounds; round++) {
			Front front = drawFront(random);
			WorldCoord cell = new WorldCoord(random.nextInt(100) - 50, random.nextInt(100), random.nextInt(100) - 50);
			int side = random.nextInt(6);
			Stack stack = random.nextInt(20) == 0 ? NOTHING : draw(random, 64);
			if (front.inventory() && random.nextBoolean()) {
				Stack there = front.held.get(random.nextInt(front.held.size()));
				stack = there.count == 0 ? stack : there.counting(1 + random.nextInt(there.item.stack));
			}
			int colour = random.nextInt(17);
			Outcome original = original(front, cell, side, stack, colour);
			differences += same(original, ours(front, cell, side, stack, colour)) ? 0 : 1;
			int way = original.entered != null ? 0 : original.thrown != null ? 1 : original.left.count == 0 ? 2 : original.left.equals(stack) ? 3 : 4;
			ways[way]++;
		}
		System.out.println("output, by way: tube=" + ways[0] + " thrown=" + ways[1] + " inventory=" + ways[2] + " refused=" + ways[3] + " part=" + ways[4]);
		if (Arrays.stream(ways).anyMatch(count -> count == 0)) {
			throw new IllegalStateException("a way the output can go was never drawn");
		}
		return differences;
	}

	// The buffer.

	private enum BufferFault {
		NONE, A_RETURNED_STACK_WAITS_ITS_TURN, THE_FIRST_DROP_LEAVES_FIRST, A_RETURNED_STACK_DOES_NOT_PLUG
	}

	/** How much of each offer is taken: all, none or a part, the same on both sides. */
	private static int left(int take, int count) {
		return switch (take) {
			case 0, 1, 2 -> 0;
			case 3 -> count;
			default -> count / 2;
		};
	}

	private static final class Original extends Drained {
		final List<Integer> takes;
		final List<Object> offered = new ArrayList<>();
		private int offers;

		Original(List<Integer> takes) {
			this.takes = takes;
		}

		@Override
		protected boolean handleItem(TubeItem item) {
			offered.add(List.of(Stack.of(item.item), (int) item.color));
			item.item.size = left(takes.get(offers++ % takes.size()), item.item.size);
			return item.item.size == 0;
		}

		/** The next one to leave first. */
		List<Object> waiting() {
			List<Object> waiting = new ArrayList<>();
			for (int index = buffer.size() - 1; index >= 0; index--) {
				TubeItem item = (TubeItem) buffer.buffer.get(index);
				waiting.add(List.of(Stack.of(item.item), (int) item.color));
			}
			return waiting;
		}
	}

	private static long compareBuffer(int rounds, BufferFault fault) {
		Random random = new Random(SEED);
		long differences = 0;
		for (int round = 0; round < rounds; round++) {
			List<Integer> takes = random.ints(40, 0, 5).boxed().toList();
			Original original = new Original(takes);
			MachineBuffer<Stack> ours = new MachineBuffer<>(stack -> stack.count == 0);
			List<Object> offered = new ArrayList<>();
			MachineBuffer.Sender<Stack> sender = (stack, colour) -> {
				offered.add(List.of(stack, colour));
				return stack.counting(left(takes.get((offered.size() - 1) % takes.size()), stack.count));
			};
			boolean same = true;
			for (int step = 0; step < 30; step++) {
				int colour = random.nextInt(17);
				Stack stack = draw(random, 64);
				switch (random.nextInt(7)) {
					case 0 -> {
						original.buffer.addNewColor(stack.original(), colour);
						ours.add(stack, colour);
					}
					case 1 -> {
						original.buffer.addNew(stack.original());
						ours.add(stack, 0);
					}
					case 2 -> {
						List<Stack> drops = draw(random, random.nextInt(4), 0, 8);
						original.buffer.addAll(drops.stream().map(Stack::original).toList());
						ours.addDrops(fault == BufferFault.THE_FIRST_DROP_LEAVES_FIRST ? drops.reversed() : drops);
					}
					case 3 -> {
						TubeItem returned = new TubeItem(0, stack.original());
						returned.color = (byte) colour;
						original.buffer.addBounce(returned);
						if (fault == BufferFault.A_RETURNED_STACK_WAITS_ITS_TURN) {
							ours.add(stack, colour);
							ours.restore(ours.waiting(), true);
						} else {
							boolean plugged = ours.plugged();
							ours.addReturned(stack, colour);
							if (fault == BufferFault.A_RETURNED_STACK_DOES_NOT_PLUG) {
								ours.restore(ours.waiting(), plugged);
							}
						}
					}
					case 4 -> {
						original.drainBuffer();
						ours.drain(sender);
					}
					case 5 -> {
						MachineBuffer<Stack> reloaded = new MachineBuffer<>(held -> held.count == 0);
						reloaded.restore(ours.waiting(), ours.plugged());
						ours = reloaded;
					}
					default -> {
						original.scheduled = MachineBuffer.REST;
						original.onTileTick();
						same &= original.scheduled == ours.cycle(sender);
					}
				}
				List<Object> waiting = new ArrayList<>();
				ours.waiting().forEach(one -> waiting.add(List.of(one.stack(), one.colour())));
				same &= original.waiting().equals(waiting) && original.offered.equals(offered) && original.buffer.plugged == ours.plugged()
						&& original.buffer.size() == ours.size() && original.buffer.isEmpty() == ours.isEmpty();
			}
			differences += same ? 0 : 1;
		}
		return differences;
	}

	// Stacks with data: what is ours.

	private static void compareData() {
		Item potion = ITEMS[2];
		Stack plain = new Stack(potion, 0, 10, PLAIN);
		Stack marked = new Stack(potion, 0, 4, "marked");
		ours("a stack is told apart by data the original does not see",
				MachineLib.compareItem(plain.original(), marked.original()) == 0 && !new ItemMatch<>(new View(0)).matches(plain, marked));
		Front chest = new Front(false, false, false, List.of(plain), 64, false);
		WorldCoord cell = new WorldCoord(0, 0, 0);
		Outcome original = original(chest, cell, 5, marked, 0);
		Outcome ours = ours(chest, cell, 5, marked, 0);
		ours("a stack with data is not merged into one without it, and waits whole",
				original.left.count == 0 && original.held.equals(List.of(plain.counting(14)))
						&& ours.left.equals(marked) && ours.held.equals(List.of(plain)) && ours.thrown == null);
	}

	public static void main(String[] args) {
		if (args.length > 0 && args[0].equals("--bands")) {
			printBands();
			return;
		}
		int rounds = args.length > 0 && args[0].equals("--sample") ? 20_000 : 1_000_000;
		long[] stacks = compareStacks(0);
		report("two stacks", stacks[0], stacks[1]);
		caught("the bands of wear moved by one", compareStacks(1)[1]);
		report("patterns", rounds, comparePatterns(rounds));
		report("output", rounds, compareOutput(rounds));
		int sequences = rounds / 10;
		report("buffer", sequences, compareBuffer(sequences, BufferFault.NONE));
		for (BufferFault fault : BufferFault.values()) {
			if (fault != BufferFault.NONE) {
				caught(fault.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' '), compareBuffer(1000, fault));
			}
		}
		compareData();
		System.exit(failed ? 1 : 0);
	}
}
