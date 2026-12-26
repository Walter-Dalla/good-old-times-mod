import com.goodoldtimes.redpower.machine.TubeItem;
import com.goodoldtimes.redpower.machine.TubeKind;
import com.goodoldtimes.redpower.machine.TubeRouter;
import com.goodoldtimes.redpower.machine.TubeWorld;
import eloraam.core.ITubeConnectable;
import eloraam.core.MachineLib;
import eloraam.core.TubeLib;
import eloraam.core.WorldCoord;
import eloraam.machine.TileRestrictTube;
import eloraam.machine.TileTube;
import forge.ISidedInventory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * The tubes of the original beside TubeRouter: the joined sides of every cell and the side a search chooses, over random
 * networks. The last part prints what the original does with the maps drawn in TubeRouterTest.
 * Usage: Compare [--sample]
 */
final class Compare {
	private static final int CELLS = 40;
	private static final int SIDES = 6;

	private static boolean failed;

	private Compare() {
	}

	private static void report(String line, long differences) {
		failed |= differences != 0;
		System.out.println(line + " differences=" + differences);
	}

	// ---- what a cell is, from which each side builds its own ----

	private enum Type {
		TUBE, STORE, PORT, BOTH
	}

	/** A cell of a network. Faces are masks; accepted and weights are by face and mode; slots are ids and counts, 0 for empty. */
	private static final class Spec {
		final Type type;
		TubeKind kind = TubeKind.PNEUMATIC;
		int paint;
		int closed;
		int portClass;
		final boolean[][] accepted = new boolean[SIDES][4];
		final int[][] weights = new int[SIDES][4];
		/** How many items the port takes before it says no; each one waiting weighs 1 more in mode 2. */
		int capacity;
		int[][] slots = {};
		int limit = ItemStack.MAX;
		/** First slot and number of slots of each face; null for an inventory that knows no faces. */
		int[][] faces;

		Spec(Type type) {
			this.type = type;
		}

		boolean tube() {
			return type == Type.TUBE;
		}

		BlockEntity make() {
			return switch (type) {
				case TUBE -> {
					TileTube tube = kind == TubeKind.RESTRICTION ? new TileRestrictTube() : new TileTube();
					tube.paintColor = (byte) paint;
					// A cover closes its face; a hollow one, drawn on the face above a closed one, does not.
					tube.CoverSides = closed | closed << 1 & 63;
					for (int side = 0; side < SIDES; side++) {
						tube.Covers[side] = (short) ((closed >> side & 1) != 0 ? 2 << 8 : 3 << 8);
					}
					yield tube;
				}
				case STORE -> faces == null ? new Store(this) : new SidedStore(this);
				case PORT -> new Port(this);
				case BOTH -> faces == null ? new PortStore(this) : new SidedPortStore(this);
			};
		}

		@Override
		public String toString() {
			return type + (tube() ? " " + kind + " paint=" + paint : "") + " closed=" + closed
					+ (type == Type.PORT || type == Type.BOTH ? " class=" + portClass + " accepted=" + Arrays.deepToString(accepted)
							+ " weights=" + Arrays.deepToString(weights) + " capacity=" + capacity : "")
					+ (type == Type.STORE || type == Type.BOTH ? " slots=" + Arrays.deepToString(slots) + " limit=" + limit
							+ " faces=" + Arrays.deepToString(faces) : "");
		}
	}

	private static final class Slots {
		final ItemStack[] stacks;

		Slots(Spec spec) {
			stacks = new ItemStack[spec.slots.length];
			for (int n = 0; n < stacks.length; n++) {
				stacks[n] = spec.slots[n][1] == 0 ? null : new ItemStack(spec.slots[n][0], spec.slots[n][1]);
			}
		}
	}

	private static class Store extends BlockEntity implements Inventory {
		final Spec spec;
		final Slots slots;

		Store(Spec spec) {
			this.spec = spec;
			slots = new Slots(spec);
		}

		public int getSize() {
			return slots.stacks.length;
		}

		public ItemStack getItem(int slot) {
			return slots.stacks[slot];
		}

		public void setItem(int slot, ItemStack stack) {
			slots.stacks[slot] = stack;
		}

		public int getMaxStackSize() {
			return spec.limit;
		}

		@Override
		public String toString() {
			return Arrays.toString(slots.stacks);
		}
	}

	private static final class SidedStore extends Store implements ISidedInventory {
		SidedStore(Spec spec) {
			super(spec);
		}

		public int getStartInventorySide(int side) {
			return spec.faces[side][0];
		}

		public int getSizeInventorySide(int side) {
			return spec.faces[side][1];
		}
	}

	private static class Port extends BlockEntity implements ITubeConnectable {
		final Spec spec;
		/** What it took, in order. */
		final List<String> taken = new ArrayList<>();

		Port(Spec spec) {
			this.spec = spec;
		}

		public int getTubeConnectableSides() {
			return 63 & ~spec.closed;
		}

		public int getTubeConClass() {
			return spec.portClass;
		}

		public boolean canRouteItems() {
			return false;
		}

		boolean takes(int side, int mode) {
			return spec.accepted[side][mode] && taken.size() < spec.capacity;
		}

		boolean take(int side, int mode, String item) {
			return takes(side, mode) && taken.add(side + "/" + mode + ":" + item);
		}

		public boolean tubeItemEnter(int side, int mode, eloraam.core.TubeItem item) {
			return take(side, mode, item.item + " colour " + item.color + " mode " + item.mode + " power " + item.power);
		}

		public boolean tubeItemCanEnter(int side, int mode, eloraam.core.TubeItem item) {
			return takes(side, mode);
		}

		public int tubeWeight(int side, int mode) {
			return spec.weights[side][mode] + (mode == TubeItem.RETURNING ? taken.size() : 0);
		}

		@Override
		public String toString() {
			return taken.toString();
		}
	}

	private static class PortStore extends Port implements Inventory {
		final Slots slots;

		PortStore(Spec spec) {
			super(spec);
			slots = new Slots(spec);
		}

		public int getSize() {
			return slots.stacks.length;
		}

		public ItemStack getItem(int slot) {
			return slots.stacks[slot];
		}

		public void setItem(int slot, ItemStack stack) {
			slots.stacks[slot] = stack;
		}

		public int getMaxStackSize() {
			return spec.limit;
		}

		@Override
		public String toString() {
			return taken + Arrays.toString(slots.stacks);
		}
	}

	private static final class SidedPortStore extends PortStore implements ISidedInventory {
		SidedPortStore(Spec spec) {
			super(spec);
		}

		public int getStartInventorySide(int side) {
			return spec.faces[side][0];
		}

		public int getSizeInventorySide(int side) {
			return spec.faces[side][1];
		}
	}

	// ---- a network, both sides of it ----

	private static final class Net {
		final Map<WorldCoord, Spec> cells = new LinkedHashMap<>();

		World build() {
			World world = new World();
			cells.forEach((at, spec) -> world.put(at.x, at.y, at.z, spec.make()));
			return world;
		}

		@Override
		public String toString() {
			StringBuilder text = new StringBuilder();
			cells.forEach((at, spec) -> text.append("\n    ").append(name(at)).append(' ').append(spec));
			return text.toString();
		}
	}

	private static String name(WorldCoord at) {
		return at.x + "," + at.y + "," + at.z;
	}

	/** The network as our rule sees it: its tubes are ours, its inventories and machines the stubs of a world of its own. */
	private static class Ours implements TubeWorld<WorldCoord, ItemStack> {
		final Net net;
		final World world;

		Ours(Net net) {
			this.net = net;
			this.world = net.build();
		}

		private BlockEntity at(WorldCoord cell) {
			return world.getBlockEntity(cell.x, cell.y, cell.z);
		}

		private Spec tube(WorldCoord cell) {
			Spec spec = net.cells.get(cell);
			return spec != null && spec.tube() ? spec : null;
		}

		public WorldCoord beyond(WorldCoord cell, int side) {
			return cell.coordStep(side);
		}

		public int sides(WorldCoord cell) {
			return tube(cell) != null || at(cell) instanceof Port ? 63 & ~net.cells.get(cell).closed : 0;
		}

		public int tubeClass(WorldCoord cell) {
			Spec spec = net.cells.get(cell);
			return spec.tube() ? spec.paint : spec.portClass;
		}

		public boolean routes(WorldCoord cell) {
			return tube(cell) != null;
		}

		public boolean canEnter(WorldCoord cell, int side, int mode, TubeItem<ItemStack> item) {
			Spec tube = tube(cell);
			return tube != null ? TubeRouter.accepts(tube.paint, item.colour, mode) : at(cell) instanceof Port port && port.takes(side, mode);
		}

		public boolean enter(WorldCoord cell, int side, int mode, TubeItem<ItemStack> item) {
			return at(cell) instanceof Port port
					&& port.take(side, mode, item.stack + " colour " + item.colour + " mode " + item.mode + " power " + item.power);
		}

		public int weight(WorldCoord cell, int side, int mode) {
			Spec tube = tube(cell);
			return tube != null ? tube.kind.weight() : ((Port) at(cell)).tubeWeight(side, mode);
		}

		public boolean showsSlot(WorldCoord cell, int side) {
			BlockEntity here = at(cell);
			return here instanceof ISidedInventory sided ? sided.getSizeInventorySide(side) > 0 : here instanceof Inventory;
		}

		public boolean hasRoom(WorldCoord cell, int side, ItemStack stack) {
			return MachineLib.canAddToInventory(world, stack, cell, side);
		}

		public boolean fill(WorldCoord cell, int side, ItemStack stack) {
			return MachineLib.addToInventory(world, stack, cell, side);
		}

		public void hand(WorldCoord cell, TubeItem<ItemStack> item) {
			throw new AssertionError("a search hands nothing");
		}

		public void throwUp(WorldCoord cell, ItemStack stack) {
			MachineLib.ejectItem(world, cell, stack, 1);
		}
	}

	// ---- random networks ----

	private static final class Draw {
		final Random random;

		Draw(long seed) {
			random = new Random(seed);
		}

		boolean chance(double chance) {
			return random.nextDouble() < chance;
		}

		int below(int bound) {
			return random.nextInt(bound);
		}

		/** Boxes filled with cells, full of loops, and trees grown cell by cell, full of dead branches. */
		Net net() {
			Net net = new Net();
			double tubes = 0.5 + 0.45 * random.nextDouble();
			double painted = chance(0.5) ? 0 : 0.4;
			double closed = chance(0.5) ? 0 : 0.15;
			double restricted = chance(0.5) ? 0 : 0.25;
			if (chance(0.5)) {
				int[] size = {1 + below(5), 1 + below(3), 1 + below(4)};
				double filled = 0.6 + 0.4 * random.nextDouble();
				for (int x = 0; x < size[0]; x++) {
					for (int y = 0; y < size[1]; y++) {
						for (int z = 0; z < size[2]; z++) {
							if (chance(filled) && net.cells.size() < CELLS) {
								net.cells.put(new WorldCoord(x, y, z), cell(tubes, painted, closed, restricted));
							}
						}
					}
				}
			} else {
				List<WorldCoord> grown = new ArrayList<>(List.of(new WorldCoord(0, 0, 0)));
				net.cells.put(grown.get(0), cell(1, painted, closed, restricted));
				int wanted = 2 + below(CELLS - 1);
				for (int tries = 0; grown.size() < wanted && tries < 200; tries++) {
					WorldCoord at = grown.get(chance(0.5) ? grown.size() - 1 : below(grown.size()));
					WorldCoord next = at.coordStep(below(SIDES));
					if (net.cells.get(at).tube() && !net.cells.containsKey(next)) {
						net.cells.put(next, cell(tubes, painted, closed, restricted));
						grown.add(next);
					}
				}
			}
			if (net.cells.isEmpty()) {
				net.cells.put(new WorldCoord(0, 0, 0), cell(1, 0, 0, 0));
			}
			return net;
		}

		private int mask(double chance) {
			int mask = 0;
			for (int side = 0; side < SIDES; side++) {
				mask |= chance(chance) ? 1 << side : 0;
			}
			return mask;
		}

		Spec cell(double tubes, double painted, double closed, double restricted) {
			Type type = chance(tubes) ? Type.TUBE : chance(0.5) ? Type.STORE : chance(0.5) ? Type.PORT : Type.BOTH;
			Spec spec = new Spec(type);
			spec.closed = type == Type.STORE ? 0 : mask(closed);
			if (type == Type.TUBE) {
				spec.paint = chance(painted) ? 1 + below(2) : 0;
				spec.kind = chance(restricted) ? TubeKind.RESTRICTION : chance(0.2) ? TubeKind.REDSTONE : TubeKind.PNEUMATIC;
			}
			if (type == Type.PORT || type == Type.BOTH) {
				port(spec);
			}
			if (type == Type.STORE || type == Type.BOTH) {
				store(spec);
			}
			return spec;
		}

		private void port(Spec spec) {
			// Machines have class 0; the others are there for the table of classes.
			spec.portClass = chance(0.85) ? 0 : List.of(1, 2, 17, 18, 19, 20).get(below(6));
			spec.capacity = chance(0.3) ? 1 : 1 + below(6);
			double accepts = 0.3 + 0.5 * random.nextDouble();
			for (int side = 0; side < SIDES; side++) {
				for (int mode = 0; mode < 4; mode++) {
					spec.accepted[side][mode] = chance(accepts);
					spec.weights[side][mode] = chance(0.4) ? 0 : below(6);
				}
			}
		}

		private void store(Spec spec) {
			spec.slots = new int[1 + below(4)][];
			spec.limit = chance(0.8) ? ItemStack.MAX : 1 + below(4);
			boolean full = chance(0.3);
			for (int n = 0; n < spec.slots.length; n++) {
				int count = full || chance(0.4) ? spec.limit : chance(0.5) ? 0 : Math.max(0, spec.limit - below(4));
				spec.slots[n] = new int[] {1 + below(3), count};
			}
			if (chance(0.4)) {
				spec.faces = new int[SIDES][];
				for (int side = 0; side < SIDES; side++) {
					int first = below(spec.slots.length);
					spec.faces[side] = new int[] {first, chance(0.3) ? 0 : 1 + below(spec.slots.length - first)};
				}
			}
		}
	}

	// ---- the joined sides and the search ----

	private static void search(int nets) {
		long cells = 0;
		long joinedApart = 0;
		long searches = 0;
		long found = 0;
		long apart = 0;
		for (int seed = 0; seed < nets; seed++) {
			Draw draw = new Draw(seed);
			Net net = draw.net();
			World world = net.build();
			Ours ours = new Ours(net);
			List<WorldCoord> places = new ArrayList<>(net.cells.keySet());
			for (WorldCoord at : places) {
				int theirs = TubeLib.getConnections(world, at.x, at.y, at.z);
				int mine = TubeRouter.connections(ours, at);
				cells++;
				if (theirs != mine && joinedApart++ < 2) {
					System.out.println("  joined sides at " + name(at) + ": original " + theirs + " ours " + mine + net);
				}
			}
			for (int n = 0; n < 24; n++) {
				WorldCoord at = places.get(draw.below(places.size()));
				int joined = TubeLib.getConnections(world, at.x, at.y, at.z);
				// The exits of a junction, all its joined sides, or any sides at all, as a machine or a cut line asks.
				int sides = draw.chance(0.4) ? joined & ~(1 << draw.below(SIDES)) : draw.chance(0.7) ? joined : draw.below(64);
				int mode = 1 + draw.below(3);
				int start = draw.below(SIDES);
				int colour = draw.chance(0.5) ? 0 : 1 + draw.below(3);
				ItemStack stack = new ItemStack(1 + draw.below(3), 1 + draw.below(5));
				eloraam.core.TubeItem original = new eloraam.core.TubeItem(0, stack);
				original.color = (byte) colour;
				TubeItem<ItemStack> item = new TubeItem<>(stack);
				item.colour = colour;
				int theirs = TubeLib.findRoute(world, at.copy(), original, sides, mode, start);
				int mine = TubeRouter.find(ours, at, sides, item, mode, start);
				searches++;
				found += theirs >= 0 ? 1 : 0;
				if (theirs != mine && apart++ < 2) {
					System.out.println("  search from " + name(at) + " sides " + sides + " mode " + mode + " start " + start + " colour " + colour
							+ " " + stack + ": original " + theirs + " ours " + mine + net);
				}
			}
		}
		report("joined sides: networks=" + nets + " cells=" + cells, joinedApart);
		report("search: searches=" + searches + " found=" + found, apart);
	}

	// ---- the maps of the unit tests ----

	/**
	 * A map seen from above, north up; one letter a cell. '+' tube, 'R' restriction tube, 'a' tube painted with colour 1, 'C' empty
	 * chest, 'F' full chest, 'o' chest with room for one item, a digit = a machine that takes an item back in mode 2, with as many
	 * waiting. '@' is a tube too: the one the test speaks of. TubeRouterTest reads the same letters.
	 */
	private static final class Drawn {
		final Net net = new Net();
		WorldCoord centre;

		Drawn(String... rows) {
			for (int z = 0; z < rows.length; z++) {
				for (int x = 0; x < rows[z].length(); x++) {
					char letter = rows[z].charAt(x);
					if (letter != ' ') {
						WorldCoord at = new WorldCoord(x, 0, z);
						net.cells.put(at, spec(letter));
						centre = letter == '@' ? at : centre;
					}
				}
			}
		}

		private static Spec spec(char letter) {
			Spec spec = new Spec("+R@a".indexOf(letter) >= 0 ? Type.TUBE : Character.isDigit(letter) ? Type.PORT : Type.STORE);
			spec.kind = letter == 'R' ? TubeKind.RESTRICTION : TubeKind.PNEUMATIC;
			spec.paint = letter == 'a' ? 1 : 0;
			switch (letter) {
				case 'C' -> spec.slots = new int[27][2];
				case 'F' -> spec.slots = new int[][] {{1, ItemStack.MAX}};
				case 'o' -> spec.slots = new int[][] {{1, ItemStack.MAX - 1}};
				default -> {
					spec.capacity = 100;
					for (int side = 0; side < SIDES; side++) {
						spec.accepted[side][TubeItem.RETURNING] = true;
						spec.weights[side][TubeItem.RETURNING] = letter - '0';
					}
				}
			}
			return spec;
		}
	}

	/** What the original answers to a search in each map of TubeRouterTest; the numbers there are these. */
	private static void drawnSearches() {
		drawn("restrictionTubeIsTheLastChoice, a long way round", 1, 5, "+++C", "@RC ");
		drawn("restrictionTubeIsTheLastChoice, no other way", 1, 0, "+  ", "@RC");
		drawn("fullChestIsSkipped", 1, 4, "F@++C");
		drawn("tieIsWonAsTheOriginalHasIt, start south", 1, 3, " C ", "C@C", " + ");
		drawn("tieIsWonAsTheOriginalHasIt, start north, its chest full", 1, 2, " F ", "C@C", " C ");
		drawn("tieIsWonAsTheOriginalHasIt, four chests one tube away", 1, 0, "  C  ", "  +  ", "C+@+C", "  +  ", "  C  ");
		drawn("lighterOfTwoReturnPortsWins", 2, 0, "5@+2");
		drawn("lighterOfTwoReturnPortsWins, equal in all", 2, 0, "4@+2");
		drawn("calledItemPassesAChest", 3, 0, "C@+C");
		drawn("calledItemPassesAChest, looking", 1, 0, "C@+C");
	}

	private static void drawn(String test, int mode, int start, String... rows) {
		Drawn drawn = new Drawn(rows);
		World world = drawn.net.build();
		int sides = TubeLib.getConnections(world, drawn.centre.x, 0, drawn.centre.z);
		eloraam.core.TubeItem item = new eloraam.core.TubeItem(0, new ItemStack(1, 1));
		System.out.println("  " + test + ": the original leaves by " + TubeLib.findRoute(world, drawn.centre, item, sides, mode, start));
	}

	public static void main(String[] args) {
		boolean sample = args.length == 1 && args[0].equals("--sample");
		if (args.length > 0 && !sample) {
			throw new IllegalArgumentException(String.join(" ", args));
		}
		search(sample ? 4_000 : 100_000);
		if (!sample) {
			drawnSearches();
		}
		System.exit(failed ? 1 : 0);
	}
}
