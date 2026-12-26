import com.goodoldtimes.redpower.machine.TubeFlow;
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
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * The tubes of the original beside TubeRouter and TubeFlow: the joined sides of every cell and the side a search chooses,
 * then whole networks stepped tick by tick, both over random networks. Named scenes follow, stepped in many orders. The
 * numbers in TubeRouterTest and TubeFlowTest are what the original did, printed here.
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
					cover(tube);
					yield tube;
				}
				case STORE -> faces == null ? new Store(this) : new SidedStore(this);
				case PORT -> new Port(this);
				case BOTH -> faces == null ? new PortStore(this) : new SidedPortStore(this);
			};
		}

		/** A cover closes its face; a hollow one, put on the face above a closed one, does not. */
		void cover(TileTube tube) {
			tube.CoverSides = closed | closed << 1 & 63;
			for (int side = 0; side < SIDES; side++) {
				tube.Covers[side] = (short) ((closed >> side & 1) != 0 ? 2 << 8 : 3 << 8);
			}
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
	private static final class Ours implements TubeWorld<WorldCoord, ItemStack> {
		final Net net;
		final World world;
		final Map<WorldCoord, TubeFlow<WorldCoord, ItemStack>> flows = new HashMap<>();

		Ours(Net net) {
			this.net = net;
			this.world = net.build();
			net.cells.forEach((at, spec) -> {
				if (spec.tube()) {
					flows.put(at, new TubeFlow<>());
				}
			});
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
			flows.get(cell).add(item);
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

	// ---- the flow, tick by tick ----

	private interface Step {
		boolean tick(TubeFlow<WorldCoord, ItemStack> flow, Ours world, WorldCoord cell);
	}

	/** Wrong: an item whose side is not joined leaves at once by the lowest joined side. */
	private static boolean leavesByTheLowestSide(TubeFlow<WorldCoord, ItemStack> flow, Ours world, WorldCoord cell) {
		boolean changed = flow.tick(world, cell);
		for (TubeItem<ItemStack> item : flow.items()) {
			if (!item.scheduled && item.progress == TubeItem.HALF) {
				item.scheduled = true;
			}
		}
		return changed;
	}

	/** Wrong: each item is delivered before the next one moves. */
	private static boolean deliversInTheLoop(TubeFlow<WorldCoord, ItemStack> flow, Ours world, WorldCoord cell) {
		List<TubeItem<ItemStack>> stay = new ArrayList<>();
		List<TubeItem<ItemStack>> refused = new ArrayList<>();
		boolean changed = false;
		for (TubeItem<ItemStack> item : List.copyOf(flow.items())) {
			boolean leaving = item.scheduled;
			flow.restore(List.of(item), flow.lastDir());
			changed |= flow.tick(world, cell);
			(leaving && !item.scheduled ? refused : stay).addAll(flow.items());
		}
		stay.addAll(refused);
		flow.restore(stay, flow.lastDir());
		return changed;
	}

	/** One network, the original's and ours, whose tubes tick in the same order. */
	private static final class Twins {
		final Net net;
		final World world;
		final Ours ours;
		final List<WorldCoord> order;
		final Step step;
		String apart;
		/** What the original was seen doing. */
		int thrown;
		int comeBackIn;
		int refused;
		int sentBack;
		int calledGaveUp;
		int lostWay;

		Twins(Net net, List<WorldCoord> order, Step step) {
			this.net = net;
			this.world = net.build();
			this.ours = new Ours(net);
			this.order = order;
			this.step = step;
		}

		eloraam.core.TubeFlow theirs(WorldCoord at) {
			return ((TileTube) world.getBlockEntity(at.x, at.y, at.z)).getTubeFlow();
		}

		void enter(WorldCoord at, int side, ItemStack stack, int mode, int colour, int power) {
			eloraam.core.TubeItem original = new eloraam.core.TubeItem(side, stack);
			original.mode = (byte) mode;
			original.color = (byte) colour;
			original.power = (short) power;
			theirs(at).add(original);
			TubeItem<ItemStack> item = new TubeItem<>(stack.copy());
			item.side = side;
			item.mode = mode;
			item.colour = colour;
			item.power = power;
			ours.flows.get(at).add(item);
		}

		void remove(WorldCoord at) {
			if (net.cells.get(at).tube()) {
				theirs(at).onRemove();
				ours.flows.remove(at).removed().stream().map(item -> item.stack).filter(stack -> stack.size > 0).forEach(ours.world.dropped::add);
			}
			net.cells.remove(at);
			world.cells.remove(List.of(at.x, at.y, at.z));
			ours.world.cells.remove(List.of(at.x, at.y, at.z));
		}

		/** Closes a face of a tube or opens it again. */
		void turnCover(WorldCoord at, int side) {
			Spec spec = net.cells.get(at);
			spec.closed ^= 1 << side;
			spec.cover((TileTube) world.getBlockEntity(at.x, at.y, at.z));
		}

		/** Empties a slot, or fills it. */
		void setSlot(WorldCoord at, int slot, int id, int count) {
			for (World each : List.of(world, ours.world)) {
				((Inventory) each.getBlockEntity(at.x, at.y, at.z)).setItem(slot, count == 0 ? null : new ItemStack(id, count));
			}
		}

		void tick() {
			for (WorldCoord at : order) {
				if (!net.cells.containsKey(at)) {
					continue;
				}
				boolean theirs = watched(at);
				if (theirs != step.tick(ours.flows.get(at), ours, at)) {
					apart = "whether something changed at " + name(at);
				}
			}
			compare();
		}

		private boolean watched(WorldCoord at) {
			eloraam.core.TubeFlow flow = theirs(at);
			List<eloraam.core.TubeItem> before = List.copyOf(flow.contents);
			boolean[] scheduled = new boolean[before.size()];
			int[] mode = new int[before.size()];
			for (int n = 0; n < before.size(); n++) {
				scheduled[n] = before.get(n).scheduled;
				mode[n] = before.get(n).mode;
			}
			int inTheAir = world.thrown.size();
			int joined = before.isEmpty() ? 0 : TubeLib.getConnections(world, at.x, at.y, at.z);
			boolean changed = flow.update();
			thrown += world.thrown.size() - inTheAir;
			for (int n = 0; n < before.size(); n++) {
				eloraam.core.TubeItem item = before.get(n);
				if (scheduled[n] == item.scheduled || flow.contents.stream().noneMatch(here -> here == item)) {
					continue;
				}
				if (scheduled[n]) {
					comeBackIn += item.progress == TubeItem.HALF ? 1 : 0;
					refused += item.progress == 0 ? 1 : 0;
				} else {
					sentBack += mode[n] != TubeItem.RETURNING && item.mode == TubeItem.RETURNING ? 1 : 0;
					calledGaveUp += mode[n] == TubeItem.CALLED && item.mode == TubeItem.SEEKING ? 1 : 0;
					lostWay += joined != 0 && (joined >> item.side & 1) == 0 ? 1 : 0;
				}
			}
			return changed;
		}

		private void compare() {
			for (WorldCoord at : net.cells.keySet()) {
				if (net.cells.get(at).tube()) {
					TileTube tube = (TileTube) world.getBlockEntity(at.x, at.y, at.z);
					TubeFlow<WorldCoord, ItemStack> flow = ours.flows.get(at);
					if (tube.lastDir != flow.lastDir()) {
						apart = "the counter at " + name(at) + ": original " + tube.lastDir + " ours " + flow.lastDir();
					}
					List<eloraam.core.TubeItem> theirs = tube.getTubeFlow().contents;
					if (theirs.size() != flow.items().size()) {
						apart = "the items at " + name(at) + ": original " + theirs.size() + " ours " + flow.items().size();
						return;
					}
					for (int n = 0; n < theirs.size(); n++) {
						eloraam.core.TubeItem item = theirs.get(n);
						TubeItem<ItemStack> mine = flow.items().get(n);
						if (item.side != mine.side || item.progress != mine.progress || item.mode != mine.mode || item.power != mine.power
								|| item.color != mine.colour || item.scheduled != mine.scheduled || item.item.id != mine.stack.id
								|| item.item.size != mine.stack.size) {
							apart = "item " + n + " at " + name(at) + ": original " + text(item) + " ours side " + mine.side + " progress "
									+ mine.progress + " scheduled " + mine.scheduled + " mode " + mine.mode + " " + mine.stack;
						}
					}
				} else if (!same(world.getBlockEntity(at.x, at.y, at.z), ours.world.getBlockEntity(at.x, at.y, at.z))) {
					apart = "what " + name(at) + " holds: original " + world.getBlockEntity(at.x, at.y, at.z) + " ours "
							+ ours.world.getBlockEntity(at.x, at.y, at.z);
				}
			}
			if (world.thrown.size() != ours.world.thrown.size() || !world.thrown.isEmpty() && !world.thrown.toString().equals(ours.world.thrown.toString())) {
				apart = "what was thrown out: original " + world.thrown + " ours " + ours.world.thrown;
			}
			if (world.dropped.size() != ours.world.dropped.size()
					|| !world.dropped.isEmpty() && !world.dropped.toString().equals(ours.world.dropped.toString())) {
				apart = "what a removed tube dropped: original " + world.dropped + " ours " + ours.world.dropped;
			}
		}

		private static boolean same(BlockEntity theirs, BlockEntity ours) {
			if (theirs instanceof Port port && !port.taken.equals(((Port) ours).taken)) {
				return false;
			}
			if (theirs instanceof Inventory inventory) {
				for (int slot = 0; slot < inventory.getSize(); slot++) {
					ItemStack a = inventory.getItem(slot);
					ItemStack b = ((Inventory) ours).getItem(slot);
					if (a == null ? b != null : b == null || a.id != b.id || a.size != b.size) {
						return false;
					}
				}
			}
			return true;
		}

		private static String text(eloraam.core.TubeItem item) {
			return "side " + item.side + " progress " + item.progress + " scheduled " + item.scheduled + " mode " + item.mode + " " + item.item;
		}
	}

	/** Steps random networks; returns how many went apart, and says the first two when it is to speak. */
	private static long flow(int nets, Step step, boolean speaks) {
		long apart = 0;
		long ticks = 0;
		long entered = 0;
		int[] seen = new int[6];
		for (int seed = 0; seed < nets; seed++) {
			Draw draw = new Draw(1_000_000_000L + seed);
			Net net = draw.net();
			List<WorldCoord> tubes = new ArrayList<>(net.cells.keySet().stream().filter(at -> net.cells.get(at).tube()).toList());
			if (tubes.isEmpty()) {
				continue;
			}
			String drawn = net.toString();
			List<WorldCoord> order = new ArrayList<>(tubes);
			Collections.shuffle(order, draw.random);
			Twins twins = new Twins(net, order, step);
			WorldCoord[] sources = new WorldCoord[1 + draw.below(3)];
			for (int n = 0; n < sources.length; n++) {
				sources[n] = tubes.get(draw.below(tubes.size()));
			}
			int every = 1 + draw.below(12);
			boolean oneKind = draw.chance(0.4);
			double called = draw.chance(0.5) ? 0 : 0.4;
			double changes = draw.chance(0.5) ? 0 : 0.03;
			for (int tick = 0; tick < 160 && twins.apart == null; tick++) {
				if (tick < 90 && tick % every == 0) {
					WorldCoord at = sources[draw.below(sources.length)];
					if (net.cells.containsKey(at)) {
						int mode = draw.chance(called) ? TubeItem.CALLED : draw.chance(0.2) ? TubeItem.RETURNING : TubeItem.SEEKING;
						ItemStack stack = new ItemStack(oneKind ? 1 : 1 + draw.below(3), draw.chance(0.5) ? 1 : 1 + draw.below(6));
						twins.enter(at, draw.below(SIDES), stack, mode, draw.chance(0.6) ? 0 : 1 + draw.below(2), draw.chance(0.7) ? 0 : draw.below(130));
						entered++;
					}
				}
				if (draw.chance(changes) && !net.cells.isEmpty()) {
					change(twins, draw);
				}
				twins.tick();
				ticks++;
			}
			int[] did = {twins.thrown, twins.comeBackIn, twins.refused, twins.sentBack, twins.calledGaveUp, twins.lostWay};
			for (int n = 0; n < did.length; n++) {
				seen[n] += did[n];
			}
			if (twins.apart != null && apart++ < 2 && speaks) {
				System.out.println("  network " + seed + ", " + twins.apart + "; the network as drawn:" + drawn);
			}
		}
		if (speaks) {
			report("flow: networks=" + nets + " ticks=" + ticks + " items=" + entered + " thrown=" + seen[0] + " back at the centre=" + seen[1]
					+ " refused=" + seen[2] + " sent back=" + seen[3] + " called gave up=" + seen[4] + " sent to a side not joined=" + seen[5], apart);
			for (int n = 0; n < seen.length; n++) {
				if (seen[n] == 0) {
					report("flow: nothing of kind " + n + " was drawn", 1);
				}
			}
		}
		return apart;
	}

	/** Something in the world changes while items fly. */
	private static void change(Twins twins, Draw draw) {
		List<WorldCoord> places = List.copyOf(twins.net.cells.keySet());
		WorldCoord at = places.get(draw.below(places.size()));
		Spec spec = twins.net.cells.get(at);
		if (draw.chance(0.3)) {
			twins.remove(at);
		} else if (spec.tube()) {
			twins.turnCover(at, draw.below(SIDES));
		} else if (spec.slots.length > 0) {
			twins.setSlot(at, draw.below(spec.slots.length), 1 + draw.below(3), draw.chance(0.5) ? 0 : spec.limit);
		}
	}

	private static void planted(String what, Step wrong) {
		long caught = flow(2_000, wrong, false);
		failed |= caught == 0;
		System.out.println("  planted, " + what + ": " + (caught == 0 ? "NOT CAUGHT" : "caught in " + caught + " networks"));
	}

	// ---- the scenes: maps of the kind the unit tests draw, stepped in many orders ----

	/** Items that enter the tube at x, z by a side: the first at a tick, then more of the same. */
	private record Entry(int tick, int x, int z, int side, int count, int mode, int every, int times) {
	}

	private static Entry one(int x, int z, int side) {
		return new Entry(0, x, z, side, 1, TubeItem.SEEKING, 1, 1);
	}

	private static Entry many(int x, int z, int side, int every, int times) {
		return new Entry(0, x, z, side, 1, TubeItem.SEEKING, every, times);
	}

	private static final int NORTH = 2;
	private static final int SOUTH = 3;
	private static final int WEST = 4;

	private static void scenes() {
		scene("two chests as far", 600, false, List.of(many(2, 1, SOUTH, 4, 64)), -1, "C+@+C", "  +  ");
		scene("two chests as far and a branch that leads nowhere", 600, false, List.of(many(2, 2, SOUTH, 4, 64)), -1, "  +  ", "C+@+C", "  +  ");
		scene("the chest fills while three items fly to it", 400, false, List.of(many(0, 0, WEST, 2, 3)), -1,
				"+@+++o", " +    ", " +    ", " +    ", " +    ", " C    ");
		scene("one arrives, one is at the centre", 120, true, List.of(many(1, 0, NORTH, 8, 2)), -1, "o@+C");
		scene("a tube with nothing joined", 40, true, List.of(one(0, 0, NORTH)), -1, "@");
		scene("network A", 40, true, List.of(one(1, 1, NORTH)), -1, " + ", "+@+");
		scene("network B", 40, true, List.of(new Entry(0, 1, 0, SOUTH, 2, TubeItem.SEEKING, 1, 1)), -1, "+@o", " + ");
		scene("two dead exits, a chest behind the entry", 40, true, List.of(one(1, 1, WEST)), -1, " + ", "C@+");
		scene("a returning item crosses a tube, then a junction", 200, true, List.of(many(4, 1, SOUTH, 4, 2)), -1, "C+++@+o", "    +  ");
		scene("a called item, a chest and nobody else", 60, true, List.of(new Entry(0, 1, 0, NORTH, 1, TubeItem.CALLED, 1, 1)), -1, "C@+");
		scene("a called item, a machine that takes any", 60, true, List.of(new Entry(0, 1, 0, NORTH, 1, TubeItem.CALLED, 1, 1)), -1, "M@+");
		scene("the line is cut in flight", 200, false, List.of(many(0, 0, WEST, 3, 12)), 30, "+@+-C", " +   ");
		scene("a restriction tube on the short way", 100, true, List.of(one(0, 1, WEST)), -1, "+++C", "@RC ");
	}

	/** At the tick of the cut the cell '-', a tube until then, goes away. */
	private static void scene(String name, int ticks, boolean told, List<Entry> entries, int cut, String... rows) {
		long apart = 0;
		String did = "";
		for (int turn = 0; turn < 50; turn++) {
			Drawn drawn = new Drawn(rows);
			List<WorldCoord> order = new ArrayList<>(drawn.net.cells.keySet().stream().filter(at -> drawn.net.cells.get(at).tube()).toList());
			if (turn > 0) {
				Collections.shuffle(order, new Random(turn));
			}
			Twins twins = new Twins(drawn.net, order, TubeFlow::tick);
			StringBuilder story = new StringBuilder();
			String before = "";
			for (int tick = 0; tick < ticks && twins.apart == null; tick++) {
				for (Entry entry : entries) {
					if (tick >= entry.tick && (tick - entry.tick) % entry.every == 0 && (tick - entry.tick) / entry.every < entry.times) {
						twins.enter(new WorldCoord(entry.x, 0, entry.z), entry.side, new ItemStack(1, entry.count), entry.mode, 0, 0);
					}
				}
				if (tick == cut) {
					twins.remove(drawn.cut);
				}
				twins.tick();
				String now = now(twins, order);
				if (told && turn == 0 && !now.equals(before)) {
					story.append("\n    after tick ").append(tick + 1).append(":").append(now);
				}
				before = now;
			}
			if (twins.apart != null && apart++ == 0) {
				System.out.println("  scene " + name + ", order " + turn + ": " + twins.apart);
			}
			if (turn == 0) {
				StringBuilder held = new StringBuilder();
				drawn.net.cells.forEach((at, spec) -> {
					if (!spec.tube()) {
						int count = 0;
						for (int[] slot : spec.slots) {
							count -= slot[1];
						}
						BlockEntity store = twins.world.getBlockEntity(at.x, at.y, at.z);
						for (int slot = 0; slot < spec.slots.length; slot++) {
							ItemStack stack = ((Inventory) store).getItem(slot);
							count += stack == null ? 0 : stack.size;
						}
						held.append(" ").append(at.x).append(",").append(at.z).append(" got ").append(spec.slots.length > 0 ? count : store);
					}
				});
				did = story + "\n    at the end:" + held + (twins.world.thrown.isEmpty() ? "" : " thrown " + twins.world.thrown);
			}
		}
		report("scene, " + name + ": orders=50", apart);
		System.out.println("    the original, tubes ticking row by row:" + did);
	}

	private static String now(Twins twins, List<WorldCoord> order) {
		StringBuilder text = new StringBuilder();
		for (WorldCoord at : order) {
			if (twins.net.cells.containsKey(at)) {
				for (eloraam.core.TubeItem item : twins.theirs(at).contents) {
					text.append(" [").append(at.x).append(",").append(at.z).append(" side ").append(item.side).append(item.scheduled ? " leaving" : " coming")
							.append(item.progress == TubeItem.HALF ? " at 128" : "").append(" mode ").append(item.mode).append(" x").append(item.item.size)
							.append(" counter ").append(((TileTube) twins.world.getBlockEntity(at.x, at.y, at.z)).lastDir).append("]");
				}
			}
		}
		return text.toString();
	}

	// ---- the maps of the unit tests ----

	/**
	 * A map seen from above, north up; one letter a cell. '+' tube, 'R' restriction tube, 'a' tube painted with colour 1, 'C' empty
	 * chest, 'F' full chest, 'o' chest with room for one item, a digit = a machine that takes an item back in mode 2, with as many
	 * waiting, 'M' a machine that takes one in mode 1. '@' is a tube too: the one the test speaks of. TubeRouterTest reads the
	 * same letters.
	 */
	private static final class Drawn {
		final Net net = new Net();
		WorldCoord centre;
		WorldCoord cut;

		Drawn(String... rows) {
			for (int z = 0; z < rows.length; z++) {
				for (int x = 0; x < rows[z].length(); x++) {
					char letter = rows[z].charAt(x);
					if (letter != ' ') {
						WorldCoord at = new WorldCoord(x, 0, z);
						net.cells.put(at, spec(letter));
						centre = letter == '@' ? at : centre;
						cut = letter == '-' ? at : cut;
					}
				}
			}
		}

		private static Spec spec(char letter) {
			Spec spec = new Spec("+R@a-".indexOf(letter) >= 0 ? Type.TUBE : Character.isDigit(letter) || letter == 'M' ? Type.PORT : Type.STORE);
			spec.kind = letter == 'R' ? TubeKind.RESTRICTION : TubeKind.PNEUMATIC;
			spec.paint = letter == 'a' ? 1 : 0;
			switch (letter) {
				case 'C' -> spec.slots = new int[27][2];
				case 'F' -> spec.slots = new int[][] {{1, ItemStack.MAX}};
				case 'o' -> spec.slots = new int[][] {{1, ItemStack.MAX - 1}};
				case 'M' -> {
					spec.capacity = 100;
					for (int side = 0; side < SIDES; side++) {
						spec.accepted[side][TubeItem.SEEKING] = true;
					}
				}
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
		search(sample ? 4_000 : 60_000);
		flow(sample ? 4_000 : 20_000, TubeFlow::tick, true);
		if (!sample) {
			planted("an item whose side is not joined leaves by the lowest joined side", Compare::leavesByTheLowestSide);
			planted("each item is delivered before the next one moves", Compare::deliversInTheLoop);
			scenes();
			drawnSearches();
		}
		System.exit(failed ? 1 : 0);
	}
}
