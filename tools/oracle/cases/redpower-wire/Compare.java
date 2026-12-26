import com.goodoldtimes.redpower.wiring.SignalEngine;
import com.goodoldtimes.redpower.wiring.SignalNode;
import com.goodoldtimes.redpower.wiring.SignalWorld;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.redpower.wiring.WireMask;
import eloraam.control.TileRibbon;
import eloraam.core.Classes;
import eloraam.core.ICoverable;
import eloraam.core.IRedPowerConnectable;
import eloraam.core.IRedPowerWiring;
import eloraam.core.RedPowerLib;
import eloraam.core.TileCovered;
import eloraam.core.TileExtended;
import eloraam.core.TileMultipart;
import eloraam.logic.TileLogicSimple;
import eloraam.wiring.TileBluewire;
import eloraam.wiring.TileCable;
import eloraam.wiring.TileInsulatedWire;
import eloraam.wiring.TileRedwire;
import eloraam.wiring.TileWiring;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import net.minecraft.block.Block;
import net.minecraft.world.World;

/**
 * Our wires beside the original's in one fake world: the class table, the places a wire offers, the corners, and the
 * strength of every wire after every event. Usage: Compare [--sample]; exits 1 when a line has differences.
 */
public final class Compare {
	private static final int STONE = 1;
	private static final int WATER = 9;
	private static final int LAVA = 10;
	private static final int DUST = 55;
	private static final int LEVER = 69;
	private static final int FACE_COVERS = 0b111111;
	private static final int WIRE = 900;
	private static final int DEVICE = 902;
	/** The types of cover the original keeps on a face, by number: full 1/8, 2/8, 4/8, hollow 1/8, 2/8, 4/8, 3/8 ... */
	private static final int FIRST_HOLLOW = 3;
	private static final int HALF_HOLLOW = 5;
	private static final int[] HOLLOW = {3, 4, 5, 10, 11, 12, 13};
	private static final int[] FULL = {0, 1, 2, 6, 7, 8, 9};
	private static final int[] FULL_WITH_JACKET = {0, 1, 2};
	private static final int[] COLOURS = {2, 9};
	private static final long SEED = 20261225;

	private static boolean failed;

	private Compare() {
	}

	/** A machine that feeds one colour and is no wire. */
	public static final class Device extends TileExtended implements IRedPowerConnectable {
		boolean on;

		public int getBlockID() {
			return DEVICE;
		}

		public int getConnectableMask() {
			return 0b1111;
		}

		public int getConnectClass(int side) {
			return WireClass.CABLE;
		}

		public int getCornerPowerMode() {
			return 0;
		}

		public int getPoweringMask(int channel) {
			return on && channel == COLOURS[0] + 1 ? 0b1111 : 0;
		}
	}

	/** A gate on one face that remembers whether a wire fed it when it last heard anything. */
	public static final class Gate extends TileExtended implements IRedPowerConnectable {
		final int face;
		boolean fed;

		Gate(int face) {
			this.face = face;
		}

		public int getBlockID() {
			return DEVICE;
		}

		public int getConnectableMask() {
			return WireMask.edgesOn(face);
		}

		public int getConnectClass(int side) {
			return WireClass.REDSTONE;
		}

		public int getCornerPowerMode() {
			return 0;
		}

		public int getPoweringMask(int channel) {
			return 0;
		}

		public void onBlockNeighborChange(int block) {
			int wires = 0;
			for (int side = 0; side < 6; side++) {
				SignalWorld.Cell beside = cell(x, y, z).at(side);
				if (world.getBlockEntity(beside.x(), beside.y(), beside.z()) instanceof TileWiring) {
					wires |= WireMask.toward(side);
				}
			}
			fed = RedPowerLib.getPowerState(world, x, y, z, WireMask.edgesOn(face) & wires, 0) != 0;
		}
	}

	private static final class OurGate implements SignalNode {
		final Ours ours;
		final SignalWorld.Cell cell;
		final Gate original;
		boolean fed;

		OurGate(Ours ours, SignalWorld.Cell cell, Gate original) {
			this.ours = ours;
			this.cell = cell;
			this.original = original;
		}

		public int offered() {
			return WireMask.edgesOn(original.face);
		}

		public int connectClass(int face) {
			return WireClass.REDSTONE;
		}

		public int cornerMode() {
			return 0;
		}

		public int powering(int channel) {
			return 0;
		}

		public void inputChanged() {
			fed = SignalEngine.powered(ours, cell, SignalEngine.joined(ours, cell), 0) > 0;
		}
	}

	private record OurDevice(Device device) implements SignalNode {
		public int offered() {
			return 0b1111;
		}

		public int connectClass(int face) {
			return WireClass.CABLE;
		}

		public int cornerMode() {
			return 0;
		}

		public int powering(int channel) {
			return device.getPoweringMask(channel);
		}

		public void inputChanged() {
		}
	}

	/** The sides of a block in the order in which the game tells them, then and now. */
	private static final int[] TOLD_IN_ORDER = {4, 5, 0, 1, 2, 3};

	/** Our wire in the cell of one of the original's: the same faces and covers, its own strengths. */
	private static final class OurWire implements SignalNode.Wire {
		final TileWiring original;
		final WireKind kind;
		final int[] strengths = new int[17];
		/** Its own: a stone holds wires of several cells, and each falls at its own notice. */
		int faces;

		OurWire(TileWiring original) {
			this.original = original;
			this.faces = original.ConSides & FACE_COVERS;
			this.kind = original instanceof TileRedwire ? WireKind.RED_ALLOY : original instanceof TileInsulatedWire ? WireKind.INSULATED
					: original instanceof TileCable ? WireKind.CABLE : original instanceof TileRibbon ? WireKind.RIBBON : WireKind.BLUE_ALLOY;
		}

		int faces() {
			return faces;
		}

		public WireKind kind() {
			return kind;
		}

		public int offered() {
			int hollow = 0;
			int half = 0;
			for (int face = 0; face < 6; face++) {
				int type = original.Covers[face] >> 8;
				if ((original.CoverSides >> face & 1) != 0 && type >= FIRST_HOLLOW && (type <= HALF_HOLLOW || type >= 10)) {
					hollow |= 1 << face;
					half |= type == HALF_HOLLOW ? 1 << face : 0;
				}
			}
			return WireMask.offered(kind, faces(), (original.ConSides & 64) != 0, original.CoverSides, hollow, half);
		}

		public int connectClass(int face) {
			return WireClass.of(kind, kind == WireKind.CABLE ? original.Metadata - 1 : original.Metadata);
		}

		public int cornerMode() {
			return 1;
		}

		public int powering(int channel) {
			return 0;
		}

		public void inputChanged() {
		}

		public int[] nets() {
			return new int[] {offered()};
		}

		private int slot(int channel) {
			return switch (kind) {
				case RED_ALLOY -> channel == 0 ? 0 : -1;
				case INSULATED -> channel == 0 || channel == original.Metadata + 1 ? 0 : -1;
				case CABLE -> channel;
				default -> -1;
			};
		}

		public int strength(int net, int channel) {
			return slot(channel) < 0 ? -1 : strengths[slot(channel)];
		}

		public void strength(int net, int channel, int value) {
			strengths[slot(channel)] = value;
		}
	}

	/** The fake world of the original as our engine reads it. */
	private static final class Ours implements SignalWorld {
		final World world;
		final Map<Cell, SignalNode> nodes = new LinkedHashMap<>();
		/** Levels of the dust that answers to our wires, when the world has that kind. */
		final Map<Cell, Integer> live = new HashMap<>();
		/** Who is to be told once the engine is done, as the mod does it. */
		private final Set<Cell> untold = new LinkedHashSet<>();
		private final Runnable tellUntold = this::tellUntold;

		Ours(World world) {
			this.world = world;
		}

		int id(Cell cell) {
			return world.getBlock(cell.x(), cell.y(), cell.z());
		}

		int level(Cell cell) {
			return live.getOrDefault(cell, world.getBlockMetadata(cell.x(), cell.y(), cell.z()));
		}

		public SignalNode node(Cell cell) {
			return nodes.get(cell);
		}

		public int outside(Cell cell, int place) {
			int side = WireMask.towards(place);
			Cell beside = cell.at(side);
			int block = id(beside);
			if (block == LEVER) {
				return level(beside) > 0 ? SignalEngine.FULL : 0;
			}
			if (block == DUST) {
				return level(beside);
			}
			boolean support = place >= WireMask.CENTRES && (((OurWire) nodes.get(cell)).faces() >> side & 1) != 0;
			Cell above = beside.at(1);
			return support && block == STONE && id(above) == LEVER && level(above) > 0 ? SignalEngine.FULL : 0;
		}

		public boolean cornerOpen(Cell cell, int face, int towards) {
			if (id(cell) == WIRE && world.getBlockEntity(cell.x(), cell.y(), cell.z()) instanceof TileCovered covers && !(covers instanceof TileWiring)) {
				return !WireMask.closesCorner(covers.CoverSides, face, towards);
			}
			return id(cell) == 0 || id(cell) == WATER;
		}

		public void changed(Cell cell) {
			if (((OurWire) nodes.get(cell)).kind.tellsAround()) {
				untold.addAll(near(cell));
				SignalEngine.whenSettled(tellUntold);
			}
		}

		private void tellUntold() {
			List<Cell> told = new ArrayList<>(untold);
			untold.clear();
			told.forEach(this::tell);
		}

		void around(Cell cell) {
			near(cell).forEach(this::tell);
		}

		/** The 63 positions up to three steps away. */
		private static List<Cell> near(Cell cell) {
			List<Cell> near = new ArrayList<>();
			for (int x = -3; x <= 3; x++) {
				for (int y = -3; y <= 3; y++) {
					for (int z = -3; z <= 3; z++) {
						if (Math.abs(x) + Math.abs(y) + Math.abs(z) <= 3) {
							near.add(new Cell(cell.x() + x, cell.y() + y, cell.z() + z));
						}
					}
				}
			}
			return near;
		}

		void tell(Cell cell) {
			if (nodes.get(cell) instanceof OurGate gate) {
				gate.inputChanged();
			} else if (nodes.containsKey(cell)) {
				if (world.falls && nodes.get(cell) instanceof OurWire wire) {
					for (int face = 0; face < 6; face++) {
						Cell holder = cell.at(face);
						if (!world.isSolidBlock(holder.x(), holder.y(), holder.z())) {
							wire.faces &= ~(1 << face);
						}
					}
					if (wire.faces == 0) {
						nodes.remove(cell);
						SignalEngine.parted(this, cell);
						around(cell);
						return;
					}
				}
				SignalEngine.noticed(this, cell);
			} else if (live.containsKey(cell) && settle(cell)) {
				beside(cell);
			}
		}

		/** What the game tells of a lever or dust: the cells beside it and beside the block under it. */
		void beside(Cell cell) {
			for (int side = 0; side < 6; side++) {
				tell(cell.at(side));
				tell(cell.at(0).at(side));
			}
		}

		public void settleDust(Cell cell) {
			for (Cell dust : live.keySet()) {
				if (Math.abs(dust.x() - cell.x()) + Math.abs(dust.y() - cell.y()) + Math.abs(dust.z() - cell.z()) <= 3) {
					settle(dust);
				}
			}
		}

		private boolean settle(Cell dust) {
			int level = 0;
			for (int side = 0; side < 6; side++) {
				Cell block = dust.at(side);
				for (int next = 0; next < 6 && id(block) == STONE; next++) {
					Cell wire = block.at(next);
					if (nodes.get(wire) instanceof OurWire lit && lit.strengths[0] > 0
							&& WireMask.strongTo(lit.kind, lit.faces(), lit.offered(), next ^ 1)
							|| next == 1 && id(wire) == LEVER && level(wire) > 0) {
						level = 15;
					}
				}
			}
			return live.put(dust, level) != level;
		}
	}

	private static void report(String line, long differences) {
		failed |= differences != 0;
		System.out.println(line + " differences=" + differences);
	}

	// ---- the world, both sides of it ----
	private static final class Both {
		final World world = new World();
		final Ours ours = new Ours(world);
		final List<SignalWorld.Cell> levers = new ArrayList<>();
		final List<SignalWorld.Cell> dust = new ArrayList<>();
		final List<SignalWorld.Cell> devices = new ArrayList<>();
		final List<SignalWorld.Cell> covers = new ArrayList<>();
		final List<SignalWorld.Cell> open = new ArrayList<>();

		TileWiring wire(SignalWorld.Cell cell, TileWiring wire, int sides, int metadata) {
			wire.ConSides = sides;
			wire.Metadata = metadata;
			world.put(cell.x(), cell.y(), cell.z(), WIRE, wire.getExtendedID(), wire);
			ours.nodes.put(cell, new OurWire(wire));
			return wire;
		}

		void block(SignalWorld.Cell cell, int id) {
			world.put(cell.x(), cell.y(), cell.z(), id, 0, null);
			if (id == LEVER) {
				levers.add(cell);
			} else if (id == DUST) {
				dust.add(cell);
			}
		}

		void device(SignalWorld.Cell cell) {
			Device device = new Device();
			world.put(cell.x(), cell.y(), cell.z(), DEVICE, 0, device);
			ours.nodes.put(cell, new OurDevice(device));
			devices.add(cell);
		}

		/** Puts a cover in an empty block, as its item does: the block tells the 63 positions, and then the item. */
		void putCover(SignalWorld.Cell cell, int place) {
			if (!covers(cell).tryAddCover(place, 0)) {
				throw new IllegalStateException("the cover was refused");
			}
			RedPowerLib.updateIndirectNeighbors(world, cell.x(), cell.y(), cell.z(), WIRE);
			coversTold(cell);
		}

		/** Breaks a cover of a block with no wire, as a player does. */
		void breakCover(SignalWorld.Cell cell, int place) {
			TileCovered tile = (TileCovered) world.getBlockEntity(cell.x(), cell.y(), cell.z());
			tile.onHarvestPart(null, place);
			if (tile.CoverSides == 0) {
				covers.remove(cell);
				for (int side : TOLD_IN_ORDER) {
					ours.tell(cell.at(side));
				}
			}
			coversTold(cell);
		}

		/** What the mod tells when the covers of a block changed: everyone around, twice unless it has a gate. */
		private void coversTold(SignalWorld.Cell cell) {
			boolean wire = ours.nodes.get(cell) instanceof OurWire;
			if (wire) {
				SignalEngine.changed(ours, cell);
			}
			ours.around(cell);
			if (wire || covers.contains(cell) || world.getBlockEntity(cell.x(), cell.y(), cell.z()) == null) {
				ours.around(cell);
			}
		}

		/** A wire with a stone behind each of its faces. */
		void held(SignalWorld.Cell cell, TileWiring wire, int faces, int metadata) {
			for (int face = 0; face < 6; face++) {
				if ((faces >> face & 1) != 0) {
					block(cell.at(face), STONE);
				}
			}
			wire(cell, wire, faces, metadata);
		}

		void gate(SignalWorld.Cell cell, int face) {
			Gate gate = new Gate(face);
			world.put(cell.x(), cell.y(), cell.z(), DEVICE, 0, gate);
			ours.nodes.put(cell, new OurGate(ours, cell, gate));
		}

		/** Whether every wire that a stone holds keeps other faces, and not just an opposite pair. */
		boolean canGo(SignalWorld.Cell stone) {
			boolean holds = false;
			for (int side = 0; side < 6; side++) {
				if (ours.nodes.get(stone.at(side)) instanceof OurWire wire && (wire.faces() >> (side ^ 1) & 1) != 0) {
					int left = wire.faces() & ~(1 << (side ^ 1));
					if (left == 0 || onlyOpposite(left)) {
						return false;
					}
					holds = true;
				}
			}
			return holds;
		}

		TileCovered covers(SignalWorld.Cell cell) {
			TileCovered tile = new TileCovered();
			world.put(cell.x(), cell.y(), cell.z(), WIRE, 0, tile);
			covers.add(cell);
			return tile;
		}

		void start() {
			for (int round = 0; round < 2; round++) {
				for (Object tile : new ArrayList<Object>(world.te.values())) {
					((TileExtended) tile).onBlockNeighborChange(0);
				}
				List.copyOf(ours.nodes.keySet()).forEach(ours::tell);
			}
		}

		void level(SignalWorld.Cell cell, int level) {
			int id = world.getBlock(cell.x(), cell.y(), cell.z());
			world.level(cell.x(), cell.y(), cell.z(), id, level);
			ours.beside(cell);
		}

		void near(SignalWorld.Cell cell) {
			RedPowerLib.updateIndirectNeighbors(world, cell.x(), cell.y(), cell.z(), WIRE);
			SignalEngine.changed(ours, cell);
			ours.around(cell);
		}

		/** Takes the block of a cell away and tells the six cells beside it, as the game does. */
		void takeStone(SignalWorld.Cell cell) {
			world.setBlock(cell.x(), cell.y(), cell.z(), 0);
			world.around(cell.x(), cell.y(), cell.z(), 0);
			for (int side : TOLD_IN_ORDER) {
				ours.tell(cell.at(side));
			}
		}

		/** Breaks the wire of one face, as a player does. */
		void breakFace(SignalWorld.Cell cell, int face) {
			OurWire wire = (OurWire) ours.nodes.get(cell);
			wire.original.onHarvestPart(null, face);
			wire.faces &= ~(1 << face);
			if (wire.faces == 0) {
				ours.nodes.remove(cell);
			}
			SignalEngine.parted(ours, cell);
			if (wire.faces == 0) {
				for (int side : TOLD_IN_ORDER) {
					if (ours.nodes.get(cell.at(side)) instanceof OurWire) {
						SignalEngine.noticed(ours, cell.at(side));
					}
				}
			}
			ours.around(cell);
		}

		/** What every wire holds and every gate last read, on one side of the comparison. */
		Map<SignalWorld.Cell, String> state(boolean original) {
			Map<SignalWorld.Cell, String> state = new LinkedHashMap<>();
			ours.nodes.forEach((cell, node) -> {
				if (node instanceof OurWire wire) {
					int[] strengths = new int[17];
					for (int channel = 0; channel < strengths.length; channel++) {
						strengths[channel] = original ? strength(wire.original, channel) : wire.strength(0, channel);
					}
					state.put(cell, java.util.Arrays.toString(strengths));
				} else if (node instanceof OurGate gate) {
					state.put(cell, "gate fed " + (original ? gate.original.fed : gate.fed));
				}
			});
			return state;
		}

		/** The cells that hold other things on the two sides. */
		long unlike() {
			return unlike(state(true), state(false));
		}

		static long unlike(Map<SignalWorld.Cell, String> a, Map<SignalWorld.Cell, String> b) {
			return a.entrySet().stream().filter(entry -> !entry.getValue().equals(b.get(entry.getKey()))).count();
		}

		/** Of every wire: its places, what it is joined to, its strengths and what it gives to the blocks around it. */
		long differences() {
			long differences = 0;
			for (Map.Entry<SignalWorld.Cell, SignalNode> entry : ours.nodes.entrySet()) {
				if (entry.getValue() instanceof OurWire wire) {
					differences += differs(entry.getKey(), wire) ? 1 : 0;
				}
			}
			return differences;
		}

		private boolean differs(SignalWorld.Cell cell, OurWire wire) {
			TileWiring original = wire.original;
			int offered = wire.offered();
			if (offered != original.getConnectableMask()) {
				return true;
			}
			int toNodes = 0;
			for (int side = 0; side < 6; side++) {
				toNodes |= ours.nodes.containsKey(cell.at(side)) ? WireMask.toward(side) : 0;
			}
			if (SignalEngine.joined(ours, cell) != (original.getConnectionMask() & toNodes)
					|| SignalEngine.joinedAround(ours, cell) != original.getExtConnectionMask()) {
				return true;
			}
			if (!(original instanceof IRedPowerWiring)) {
				return false;
			}
			for (int channel = 0; channel <= 16; channel++) {
				if (strength(original, channel) != wire.strength(0, channel)) {
					return true;
				}
			}
			for (int side = 0; side < 6; side++) {
				boolean lit = wire.strengths[0] > 0;
				if (original.isBlockStrongPoweringTo(side ^ 1) != (lit && WireMask.strongTo(wire.kind, wire.faces(), offered, side))) {
					return true;
				}
				// What dust takes from a wire is a rule of the border with the game.
				if (ours.id(cell.at(side)) != DUST
						&& original.isBlockWeakPoweringTo(side ^ 1) != (lit && WireMask.weakTo(wire.kind, wire.faces(), offered, side))) {
					return true;
				}
			}
			return false;
		}

		static int strength(TileWiring original, int channel) {
			return switch (original) {
				case TileRedwire red -> channel == 0 ? red.PowerState : -1;
				case TileInsulatedWire insulated -> channel == 0 || channel == insulated.Metadata + 1 ? insulated.PowerState : -1;
				case TileCable cable -> channel == 0 ? 0 : cable.PowerState[channel - 1];
				default -> -1;
			};
		}
	}

	private static SignalWorld.Cell cell(int x, int y, int z) {
		return new SignalWorld.Cell(x, y, z);
	}

	private static int pick(Random random, int[] from) {
		return from[random.nextInt(from.length)];
	}

	private static TileWiring randomKind(Random random) {
		return switch (random.nextInt(8)) {
			case 0, 1, 2 -> new TileRedwire();
			case 3, 4 -> new TileInsulatedWire();
			case 5, 6 -> new TileCable();
			default -> new TileBluewire();
		};
	}

	private static int randomMetadata(Random random, TileWiring wire) {
		return wire instanceof TileInsulatedWire ? pick(random, COLOURS)
				: wire instanceof TileCable && random.nextInt(3) == 0 ? 1 + pick(random, COLOURS) : 0;
	}

	/** Covers, strips and corners of a cell, none on a face with a wire; full covers over 4/8 do not fit a jacket. */
	private static void randomCovers(Random random, TileCovered tile, int faces, boolean jacket, boolean strips) {
		tile.CoverSides = 0;
		for (int face = 0; face < 6; face++) {
			if ((faces >> face & 1) == 0 && random.nextInt(4) == 0) {
				tile.CoverSides |= 1 << face;
				int type = random.nextBoolean() ? pick(random, HOLLOW) : pick(random, jacket ? FULL_WITH_JACKET : FULL);
				tile.Covers[face] = (short) (type << 8);
			}
		}
		for (int place = 6; strips && place < 26; place++) {
			if (random.nextInt(8) == 0) {
				tile.CoverSides |= 1 << place;
			}
		}
	}

	/** The pieces of a cell with no wire: at least one, or the cell would go away. */
	private static void somePieces(Random random, TileCovered tile) {
		do {
			randomCovers(random, tile, 0, false, true);
		} while (tile.CoverSides == 0);
	}

	private static boolean onlyOpposite(int faces) {
		return faces == 0b11 || faces == 0b1100 || faces == 0b110000;
	}

	private static int randomFaces(Random random) {
		int faces;
		do {
			faces = 1 << random.nextInt(6) | (random.nextInt(3) == 0 ? 1 << random.nextInt(6) : 0) | (random.nextInt(6) == 0 ? 1 << random.nextInt(6) : 0);
		} while (onlyOpposite(faces));
		return faces;
	}

	// ---- the parts ----
	private static void classes() {
		long differences = 0;
		for (int a = 0; a <= 70; a++) {
			for (int b = 0; b <= 70; b++) {
				differences += RedPowerLib.isCompatible(a, b) == WireClass.joins(a, b) ? 0 : 1;
			}
		}
		for (int metadata = 0; metadata < 16; metadata++) {
			for (TileWiring wire : new TileWiring[] {new TileRedwire(), new TileInsulatedWire(), new TileCable(), new TileBluewire(), new TileRibbon()}) {
				wire.Metadata = metadata;
				differences += wire.getConnectClass(0) == new OurWire(wire).connectClass(0) ? 0 : 1;
			}
		}
		report("classes: pairs=" + 71 * 71, differences);
	}

	/** One wire alone, every set of faces and covers drawn at random. */
	private static void places(int draws) {
		Random random = new Random(SEED);
		long differences = 0;
		for (int i = 0; i < draws; i++) {
			TileWiring wire = randomKind(random);
			boolean jacket = !(wire instanceof TileInsulatedWire) && random.nextInt(3) == 0;
			Both both = new Both();
			both.wire(cell(0, 5, 0), wire, random.nextInt(64) | (jacket ? 64 : 0), 0);
			randomCovers(random, wire, wire.ConSides, jacket, true);
			both.ours.nodes.values().forEach(node -> {
				if (wire instanceof TileRedwire red) {
					red.PowerState = 20;
					((OurWire) node).strengths[0] = 20;
				} else if (wire instanceof TileInsulatedWire insulated) {
					insulated.PowerState = 20;
					((OurWire) node).strengths[0] = 20;
				} else if (wire instanceof TileCable cable) {
					cable.PowerState[0] = 20;
					((OurWire) node).strengths[1] = 20;
				}
			});
			differences += both.differences();
		}
		report("places offered and power given: wires=" + draws, differences);
	}

	/** Two wires around one corner, every edge, with every kind of thing in the cell between them. */
	private static void corners(int draws) {
		Random random = new Random(SEED);
		long differences = 0;
		long joined = 0;
		long oneEnd = 0;
		long pivot = 0;
		for (int i = 0; i < draws; i++) {
			Both both = new Both();
			int edge = i % WireMask.CENTRES;
			int face = edge / 4;
			int met = WireMask.around(edge);
			SignalWorld.Cell first = cell(0, 5, 0);
			SignalWorld.Cell between = first.at(WireMask.towards(edge));
			SignalWorld.Cell second = between.at(face);
			TileWiring a = both.wire(first, new TileRedwire(), 1 << face, 0);
			TileWiring b = both.wire(second, new TileRedwire(), 1 << met / 4, 0);
			switch (random.nextInt(12)) {
				case 0 -> { }
				case 1 -> both.block(between, WATER);
				case 2 -> both.block(between, LAVA);
				case 3 -> both.block(between, STONE);
				case 4 -> both.block(between, LEVER);
				case 5, 6 -> {
					// Only the strip on the edge both wires turn around.
					int strip = strip(face, met / 4);
					both.covers(between).CoverSides = 1 << strip;
					pivot++;
				}
				default -> {
					TileCovered covers = both.covers(between);
					randomCovers(random, covers, 0, false, random.nextBoolean());
					covers.CoverSides |= random.nextInt(6) == 0 ? 1 << 26 : 0;
				}
			}
			differences += both.differences();
			boolean fromA = a.getExtConnectionMask() != 0;
			boolean fromB = b.getExtConnectionMask() != 0;
			joined += fromA && fromB ? 1 : 0;
			oneEnd += fromA != fromB ? 1 : 0;
		}
		report("corners: pairs=" + draws + " joined=" + joined + " seen from one end only=" + oneEnd + " with a strip on the turn=" + pivot, differences);
	}

	/**
	 * A cable that reads the end of another around a corner closed from the other's side. The original does not tell it
	 * when the other changes: it follows at the next notice, here one given by hand.
	 */
	private static void unheardCables() {
		long differences = 0;
		int pairs = 0;
		int stale = 0;
		for (int edge = 0; edge < WireMask.CENTRES; edge++) {
			for (int piece = 6; piece < 26; piece++) {
				Both both = new Both();
				int face = edge / 4;
				int back = WireMask.towards(edge) ^ 1;
				SignalWorld.Cell end = cell(0, 15, 0);
				SignalWorld.Cell between = end.at(back ^ 1);
				SignalWorld.Cell reader = between.at(face);
				TileWiring last = both.wire(end, new TileCable(), 1 << face, 0);
				TileCable reads = (TileCable) both.wire(reader, new TileCable(), 1 << WireMask.around(edge) / 4, 0);
				both.covers(between).CoverSides = 1 << piece;
				SignalWorld.Cell next = end;
				for (int i = 0; i < 4; i++) {
					next = next.at(back);
					both.wire(next, new TileCable(), 1 << face, 0);
				}
				next = next.at(back);
				both.wire(next, new TileInsulatedWire(), 1 << face, COLOURS[0]);
				SignalWorld.Cell lever = next.at(back);
				both.block(lever, LEVER);
				both.start();
				if (last.getExtConnectionMask() != 0 || reads.getExtConnectionMask() == 0) {
					continue;
				}
				pairs++;
				for (int level = 1; level >= 0; level--) {
					both.level(lever, level);
					differences += both.differences();
					stale += Both.strength(reads, COLOURS[0] + 1) > 0 == (level == 0) ? 1 : 0;
					reads.onBlockNeighborChange(0);
					both.ours.tell(reader);
					differences += both.differences();
				}
			}
		}
		report("cables read from one end only: pairs=" + pairs + " left behind by the original=" + stale + " of " + 2 * pairs, differences);
	}

	private static int strip(int a, int b) {
		int[][] strips = {{0, 2}, {0, 3}, {0, 4}, {0, 5}, {2, 4}, {3, 4}, {2, 5}, {3, 5}, {1, 2}, {1, 3}, {1, 4}, {1, 5}};
		for (int i = 0; i < strips.length; i++) {
			if (strips[i][0] == Math.min(a, b) && strips[i][1] == Math.max(a, b) || strips[i][0] == Math.max(a, b) && strips[i][1] == Math.min(a, b)) {
				return 14 + i;
			}
		}
		throw new IllegalArgumentException(a + " " + b);
	}

	private static Both randomWorld(Random random, boolean flat, boolean pieces) {
		Both both = new Both();
		int side = 3 + random.nextInt(flat ? 5 : 3);
		int height = flat ? 1 : 3;
		for (int x = 0; x < side; x++) {
			for (int y = 1; y <= height; y++) {
				for (int z = 0; z < side; z++) {
					SignalWorld.Cell cell = cell(x, y, z);
					int what = random.nextInt(100);
					if (what < 60) {
						TileWiring wire = randomKind(random);
						boolean jacket = pieces && !(wire instanceof TileInsulatedWire) && random.nextInt(5) == 0;
						int faces = flat ? 1 : randomFaces(random);
						both.wire(cell, wire, faces | (jacket ? 64 : 0), randomMetadata(random, wire));
						if (pieces && random.nextInt(3) == 0) {
							randomCovers(random, wire, faces, jacket, !jacket);
							both.covers.add(cell);
						}
					} else if (what < 68) {
						both.block(cell, LEVER);
					} else if (what < 75) {
						both.block(cell, DUST);
					} else if (what < 78) {
						both.device(cell);
					} else if (what < 81) {
						both.block(cell, pick(random, new int[] {STONE, WATER, LAVA}));
					} else if (pieces && what < 90) {
						somePieces(random, both.covers(cell));
					} else {
						both.open.add(cell);
					}
				}
			}
		}
		// No wire lies on dust in the game, and the original would take it for a source there.
		both.dust.removeIf(cell -> {
			boolean support = false;
			for (int face = 0; face < 6; face++) {
				support |= both.ours.nodes.get(cell.at(face)) instanceof OurWire wire && (wire.faces() >> (face ^ 1) & 1) != 0;
			}
			if (support) {
				both.world.put(cell.x(), cell.y(), cell.z(), STONE, 0, null);
			}
			return support;
		});
		return both;
	}

	/** At how many other places a world is built again, and how far apart: not a power of two, for the hash to change. */
	private static final int PLACES = 32;
	private static final int PLACE_APART = 37;
	/**
	 * World, event and cell of what is unlike ours here and as ours at another of those places: there is no one behaviour
	 * to copy. By name, so that a new one is a difference.
	 */
	private static final List<String> SET_APART = List.of("6:0:0,3,1", "549:6:2,2,1", "549:6:3,2,2", "549:6:3,3,2");

	/** What a cell holds on the two sides. */
	private record Held(String original, String ours) {
	}

	/** Counts of the falling and breaking faces. */
	private static final class Faces {
		long events;
		long after;
		long afterNotice;
		long behind;

		/** Compares after the event, and again when every wire has had a notice. */
		void compare(Both both) {
			events++;
			after += both.unlike();
			Map<SignalWorld.Cell, String> before = both.state(true);
			both.start();
			behind += Both.unlike(before, both.state(true));
			afterNotice += both.unlike() + both.differences();
		}

		void report(String name) {
			Compare.report(name + ": events=" + events + " cells the original leaves as they were until a notice=" + behind
					+ " unlike ours after the event=" + after + " after the notice=" + afterNotice, after + afterNotice);
		}
	}

	/**
	 * A cell with a wire on the floor and one on the wall, lit through the wall; the floor one feeds a neighbour, which is
	 * a line of wire or a gate, and then falls or is broken.
	 */
	private static void oneFaceGoes() {
		Faces falls = new Faces();
		Faces broken = new Faces();
		for (int kind = 0; kind < 3; kind++) {
			for (boolean gate : new boolean[] {false, true}) {
				for (boolean fall : new boolean[] {true, false}) {
					if (kind == 2 && gate) {
						continue;
					}
					Both both = new Both();
					both.world.falls = true;
					SignalWorld.Cell cell = cell(0, 5, 0);
					both.block(cell.at(0), STONE);
					both.block(cell.at(2), STONE);
					both.wire(cell, kind(kind), 1 | 1 << 2, kind == 1 ? COLOURS[0] : 0);
					// Above it, on the same wall, what lights it: a lever, or for a cable an insulated wire with one.
					SignalWorld.Cell above = cell.at(1);
					if (kind == 2) {
						both.block(above.at(2), STONE);
						both.wire(above, new TileInsulatedWire(), 1 << 2, COLOURS[0]);
						above = above.at(1);
					}
					both.block(above, LEVER);
					// To the south, which only the wire on the floor reaches.
					SignalWorld.Cell next = cell;
					for (int i = 0; i < 6; i++) {
						next = next.at(3);
						both.block(next.at(0), STONE);
						if (gate) {
							both.gate(next, 0);
							break;
						}
						both.wire(next, kind(kind), 1, kind == 1 ? COLOURS[0] : 0);
					}
					both.start();
					both.level(above, 1);
					if (fall) {
						both.takeStone(cell.at(0));
					} else {
						both.breakFace(cell, 0);
					}
					(fall ? falls : broken).compare(both);
				}
			}
		}
		falls.report("one face falls, the cell stays lit");
		broken.report("one face is broken, the cell stays lit");
	}

	/** Ways in which a cable loses its stronger feed, and what the original leaves it with: 0 when it is told just once. */
	private enum Loss {
		BLOCK_GONE("the cable beside it set to air", 0),
		BLOCK_BROKEN("the cable beside it broken by hand", 252),
		BLOCK_FELL("the cable beside it falls", 0),
		FACE_FELL("the face beside it falls, its cell stays", 253),
		FACE_BROKEN("the face beside it broken, its cell stays", 0),
		OWN_FACE_BROKEN("its own face broken", 0),
		OWN_FACE_FELL("its own face falls", 0),
		CORNER_BROKEN("the cable around the corner broken by hand", 0),
		COVER("a cover on the edge between them", 252),
		CORNER_COVER("a cover put in the empty corner it turns around", 252),
		COVER_PUT("the face beside it falls, and then a cover is put in an empty block near it", 252),
		COVER_TAKEN("the face beside it falls, and then a cover near it, alone in its block, is broken", 252),
		COVER_OF_TWO("the face beside it falls, and then one of two covers in a block near it is broken", 252),
		COVER_PUT_ON_WIRE("the face beside it falls, and then a cover is put on a wire near it", 252),
		COVER_TAKEN_FROM_WIRE("the face beside it falls, and then a cover is broken off a wire near it", 252),
		COVER_PUT_ON_GATE("the face beside it falls, and then a cover is put on a gate near it", 0),
		COVER_TAKEN_FROM_GATE("the face beside it falls, and then a cover is broken off a gate near it", 0),
		WIRE_DARK("the insulated wire that feeds it goes dark", 252),
		WIRE_GONE("the insulated wire that feeds it set to air", 0),
		LINE_DARK("the cable that feeds it goes dark", 252),
		WITH_A_LINE("the cable beside it set to air, another cable behind", 252);

		final String what;
		final int left;

		Loss(String what, int left) {
			this.what = what;
			this.left = left;
		}
	}

	/** A cable with 253 from one side, which goes, and 252 left from the other; then its next two notices. */
	private static void weakerFeed() {
		for (Loss loss : Loss.values()) {
			StringBuilder seen = new StringBuilder();
			long differences = 0;
			for (int axis = 2; axis < 6; axis++) {
				boolean own = loss == Loss.OWN_FACE_BROKEN || loss == Loss.OWN_FACE_FELL;
				boolean insulated = loss == Loss.WIRE_DARK || loss == Loss.WIRE_GONE;
				boolean corner = loss == Loss.CORNER_BROKEN || loss == Loss.CORNER_COVER;
				boolean coverNear = loss.name().startsWith("COVER_");
				int wall = axis < 4 ? 4 : 2;
				Both both = new Both();
				both.world.falls = true;
				SignalWorld.Cell cable = cell(0, 5, 0);
				// The weaker feed, on the floor or, when the cable is to lose its own floor, on the wall.
				int weakFace = own ? wall : 0;
				both.held(cable, new TileCable(), own ? 1 | 1 << wall : 1, 0);
				SignalWorld.Cell next = cable;
				for (int i = 0; i < 2; i++) {
					next = next.at(axis ^ 1);
					both.held(next, new TileCable(), 1 << weakFace, 0);
				}
				next = next.at(axis ^ 1);
				both.held(next, new TileInsulatedWire(), 1 << weakFace, COLOURS[0]);
				both.block(next.at(axis ^ 1), LEVER);
				// The stronger one; around the corner it lies on the side of the stone under the cable.
				int face = corner ? axis ^ 1 : 0;
				int on = corner ? 0 : axis;
				SignalWorld.Cell beside = corner ? cable.at(axis).at(0) : cable.at(axis);
				boolean stays = loss == Loss.FACE_FELL || loss == Loss.FACE_BROKEN || coverNear;
				both.held(beside, insulated ? new TileInsulatedWire() : new TileCable(), stays ? 1 | 1 << wall : 1 << face, insulated ? COLOURS[0] : 0);
				SignalWorld.Cell source = insulated ? beside : beside.at(on);
				if (!insulated) {
					both.held(source, new TileInsulatedWire(), 1 << face, COLOURS[0]);
				}
				SignalWorld.Cell lever = source.at(on);
				both.block(lever, LEVER);
				if (loss == Loss.WITH_A_LINE) {
					both.held(cable.at(wall ^ 1), new TileCable(), 1, 0);
				}
				// Two blocks over the cable, where a cover parts nothing.
				SignalWorld.Cell above = cable.at(1).at(1);
				if (loss == Loss.COVER_TAKEN || loss == Loss.COVER_OF_TWO) {
					both.covers(above).tryAddCover(0, 0);
					if (loss == Loss.COVER_OF_TWO) {
						((TileCovered) both.world.getBlockEntity(above.x(), above.y(), above.z())).tryAddCover(1, 0);
					}
				}
				boolean onWire = loss == Loss.COVER_PUT_ON_WIRE || loss == Loss.COVER_TAKEN_FROM_WIRE;
				boolean onGate = loss == Loss.COVER_PUT_ON_GATE || loss == Loss.COVER_TAKEN_FROM_GATE;
				if (onWire) {
					// Lit, so that a notice that went on for ever would show.
					both.held(above, new TileRedwire(), 1, 0);
					both.block(above.at(axis), LEVER);
				} else if (onGate) {
					both.block(above.at(0), STONE);
					both.world.put(above.x(), above.y(), above.z(), DEVICE, 0, new TileLogicSimple());
				}
				if (loss == Loss.COVER_TAKEN_FROM_WIRE || loss == Loss.COVER_TAKEN_FROM_GATE) {
					if (!((ICoverable) both.world.getBlockEntity(above.x(), above.y(), above.z())).tryAddCover(1, 0)) {
						throw new IllegalStateException("the cover was refused");
					}
				}
				both.start();
				both.levers.forEach(each -> both.level(each, 1));
				both.start();
				differences += both.unlike();
				switch (loss) {
					case BLOCK_GONE, WIRE_GONE, WITH_A_LINE -> {
						both.ours.nodes.remove(beside);
						both.world.setBlock(beside.x(), beside.y(), beside.z(), 0);
						both.world.around(beside.x(), beside.y(), beside.z(), 0);
						SignalEngine.parted(both.ours, beside);
						for (int side : TOLD_IN_ORDER) {
							both.ours.tell(beside.at(side));
						}
					}
					case BLOCK_BROKEN, FACE_BROKEN, CORNER_BROKEN -> both.breakFace(beside, face);
					case BLOCK_FELL, FACE_FELL -> both.takeStone(beside.at(0));
					case OWN_FACE_BROKEN -> both.breakFace(cable, 0);
					case OWN_FACE_FELL -> both.takeStone(cable.at(0));
					case COVER -> {
						if (!((OurWire) both.ours.nodes.get(cable)).original.tryAddCover(axis, 0)) {
							throw new IllegalStateException("the cover was refused");
						}
						// The item tells the 63 positions after the block did.
						RedPowerLib.updateIndirectNeighbors(both.world, cable.x(), cable.y(), cable.z(), WIRE);
						both.coversTold(cable);
					}
					case CORNER_COVER -> both.putCover(cable.at(axis), axis ^ 1);
					case COVER_PUT -> {
						both.takeStone(beside.at(0));
						both.putCover(above, 0);
					}
					case COVER_TAKEN, COVER_OF_TWO -> {
						both.takeStone(beside.at(0));
						both.breakCover(above, 0);
					}
					case COVER_PUT_ON_WIRE, COVER_PUT_ON_GATE -> {
						both.takeStone(beside.at(0));
						if (!((ICoverable) both.world.getBlockEntity(above.x(), above.y(), above.z())).tryAddCover(1, 0)) {
							throw new IllegalStateException("the cover was refused");
						}
						RedPowerLib.updateIndirectNeighbors(both.world, above.x(), above.y(), above.z(), WIRE);
						both.coversTold(above);
					}
					case COVER_TAKEN_FROM_WIRE, COVER_TAKEN_FROM_GATE -> {
						both.takeStone(beside.at(0));
						((TileMultipart) both.world.getBlockEntity(above.x(), above.y(), above.z())).onHarvestPart(null, 1);
						both.coversTold(above);
					}
					case WIRE_DARK, LINE_DARK -> both.level(lever, 0);
				}
				TileWiring original = ((OurWire) both.ours.nodes.get(cable)).original;
				int channel = COLOURS[0] + 1;
				differences += both.unlike() + (Both.strength(original, channel) == loss.left ? 0 : 1);
				seen.append(' ').append(Both.strength(original, channel));
				for (int notice = 0; notice < 2; notice++) {
					original.onBlockNeighborChange(0);
					both.ours.tell(cable);
					differences += both.unlike();
					seen.append('-').append(Both.strength(original, channel));
				}
				differences += Both.strength(original, channel) == 252 ? 0 : 1;
			}
			report("a cable loses its stronger feed, " + loss.what + ": after it and at the next two notices" + seen, differences);
		}
	}

	private static TileWiring kind(int kind) {
		return kind == 0 ? new TileRedwire() : kind == 1 ? new TileInsulatedWire() : new TileCable();
	}

	/** Random blocks of stone with wires on them: levers go on and off, stones go away, faces are broken. */
	private static void facesGo(int worlds) {
		Faces falls = new Faces();
		Faces broken = new Faces();
		long[] differences = new long[1];
		SortedSet<String> set = new TreeSet<>();
		for (int i = 0; i < worlds; i++) {
			long seed = SEED + i * 0x9E3779B97F4A7C15L;
			List<Map<SignalWorld.Cell, Held>> here = facesGo(seed, 0, falls, broken, differences);
			// What the two sides have unlike, event by event; empty for nearly every world.
			if (here.stream().allMatch(Map::isEmpty)) {
				continue;
			}
			// The original tells the 63 positions in the order of a hash of their coordinates: elsewhere it may end otherwise,
			// and a cell is set apart only when somewhere it ends as ours.
			List<Set<SignalWorld.Cell>> apart = new ArrayList<>();
			here.forEach(event -> apart.add(new LinkedHashSet<>()));
			for (int place = 1; place <= PLACES; place++) {
				List<Map<SignalWorld.Cell, Held>> there = facesGo(seed, place * PLACE_APART, null, null, null);
				for (int event = 0; event < here.size(); event++) {
					int at = event;
					here.get(event).forEach((cell, held) -> {
						Held other = there.get(at).get(cell);
						if (other != null && held.ours.equals(other.original)) {
							apart.get(at).add(cell);
						}
					});
				}
			}
			for (int event = 0; event < here.size(); event++) {
				(event % 2 == 0 ? falls : broken).after -= apart.get(event).size();
				for (SignalWorld.Cell cell : apart.get(event)) {
					set.add(i + ":" + event + ":" + cell.x() + "," + cell.y() + "," + cell.z());
				}
			}
		}
		falls.report("random walls, a stone goes and faces fall");
		broken.report("random walls, a face is broken");
		report("random walls, levers:", differences[0]);
		SortedSet<String> pinned = new TreeSet<>(SET_APART.stream()
				.filter(name -> Integer.parseInt(name.substring(0, name.indexOf(':'))) < worlds).toList());
		if (!set.equals(pinned)) {
			System.out.println("  NOT THE PINNED CELLS, now: " + set);
		}
		pinned.removeIf(set::remove);
		report("random walls, cells that in the original hang on where the world stands, not as pinned:", set.size() + pinned.size());
	}

	/**
	 * One world, so many blocks to the east. With counts to fill, what the two sides hold after each event in the cells
	 * where they are unlike; without them, in all the cells. Nothing for an event that did not happen.
	 */
	private static List<Map<SignalWorld.Cell, Held>> facesGo(long seed, int east, Faces falls, Faces broken, long[] differences) {
		Random random = new Random(seed);
		List<Map<SignalWorld.Cell, Held>> events = new ArrayList<>();
		Both both = new Both();
		both.world.falls = true;
		List<SignalWorld.Cell> stones = new ArrayList<>();
		List<SignalWorld.Cell> free = new ArrayList<>();
		for (int x = 0; x < 5; x++) {
			for (int y = 1; y <= 4; y++) {
				for (int z = 0; z < 5; z++) {
					SignalWorld.Cell cell = cell(east + x, y, z);
					if (random.nextInt(100) < 35) {
						both.block(cell, STONE);
						stones.add(cell);
					} else {
						free.add(cell);
					}
				}
			}
		}
		for (SignalWorld.Cell cell : free) {
			int held = 0;
			for (int side = 0; side < 6; side++) {
				held |= both.ours.id(cell.at(side)) == STONE ? 1 << side : 0;
			}
			int faces = held & (random.nextInt(64) | random.nextInt(64));
			int what = random.nextInt(10);
			if (what < 7 && faces != 0 && !onlyOpposite(faces)) {
				TileWiring wire = kind(random.nextInt(3));
				both.wire(cell, wire, faces, randomMetadata(random, wire));
			} else if (what == 7 && held != 0) {
				both.gate(cell, Integer.numberOfTrailingZeros(held));
			} else if (what > 7) {
				both.block(cell, LEVER);
			}
		}
		both.start();
		for (int event = 0; event < 12; event++) {
			both.levers.forEach(lever -> {
				if (random.nextInt(3) == 0) {
					both.level(lever, 1 - both.ours.level(lever));
				}
			});
			if (differences != null) {
				differences[0] += both.unlike();
			}
			boolean went = false;
			if (event % 2 == 0) {
				List<SignalWorld.Cell> may = stones.stream().filter(both::canGo).toList();
				if (!may.isEmpty()) {
					SignalWorld.Cell stone = may.get(random.nextInt(may.size()));
					stones.remove(stone);
					both.takeStone(stone);
					went = true;
				}
			} else {
				List<SignalWorld.Cell> may = both.ours.nodes.keySet().stream()
						.filter(cell -> both.ours.nodes.get(cell) instanceof OurWire wire && Integer.bitCount(wire.faces()) > 1).toList();
				if (!may.isEmpty()) {
					SignalWorld.Cell cell = may.get(random.nextInt(may.size()));
					int faces = ((OurWire) both.ours.nodes.get(cell)).faces();
					int face = Integer.numberOfTrailingZeros(faces);
					if (!onlyOpposite(faces & ~(1 << face))) {
						both.breakFace(cell, face);
						went = true;
					}
				}
			}
			Map<SignalWorld.Cell, Held> holds = new HashMap<>();
			Map<SignalWorld.Cell, String> ours = both.state(false);
			if (went) {
				both.state(true).forEach((cell, original) -> {
					if (differences == null || !original.equals(ours.get(cell))) {
						holds.put(cell(cell.x() - east, cell.y(), cell.z()), new Held(original, ours.get(cell)));
					}
				});
			}
			events.add(holds);
			if (went && differences != null) {
				(event % 2 == 0 ? falls : broken).compare(both);
			} else if (went) {
				both.start();
			}
		}
		return events;
	}

	private static void event(Both both, Random random) {
		int what = random.nextInt(10);
		if (what < 2 && !both.dust.isEmpty()) {
			both.level(both.dust.get(random.nextInt(both.dust.size())), random.nextInt(16));
		} else if (what == 2 && !both.devices.isEmpty()) {
			SignalWorld.Cell cell = both.devices.get(random.nextInt(both.devices.size()));
			Device device = ((OurDevice) both.ours.nodes.get(cell)).device;
			device.on = !device.on;
			both.near(cell);
		} else if (what == 3 && !both.covers.isEmpty()) {
			SignalWorld.Cell cell = both.covers.get(random.nextInt(both.covers.size()));
			TileCovered tile = (TileCovered) both.world.getBlockEntity(cell.x(), cell.y(), cell.z());
			if (tile instanceof TileWiring wire) {
				boolean jacket = (wire.ConSides & 64) != 0;
				randomCovers(random, wire, wire.ConSides, jacket, !jacket);
				wire.uncache();
			} else {
				somePieces(random, tile);
			}
			both.near(cell);
		} else if (what == 4 && !both.open.isEmpty()) {
			SignalWorld.Cell cell = both.open.get(random.nextInt(both.open.size()));
			if (both.ours.id(cell) == 0) {
				both.world.put(cell.x(), cell.y(), cell.z(), STONE, 0, null);
			} else {
				both.world.setBlock(cell.x(), cell.y(), cell.z(), 0);
			}
			both.near(cell);
		} else if (!both.levers.isEmpty()) {
			SignalWorld.Cell cell = both.levers.get(random.nextInt(both.levers.size()));
			both.level(cell, 1 - both.ours.level(cell));
		}
	}

	private static void worlds(String name, int worlds, boolean flat, boolean pieces) {
		Random random = new Random(SEED);
		long differences = 0;
		long events = 0;
		long wires = 0;
		long lit = 0;
		for (int i = 0; i < worlds; i++) {
			Both both = randomWorld(random, flat, pieces);
			both.start();
			for (int event = 0; event < 12; event++) {
				event(both, random);
				events++;
				differences += both.differences();
				for (SignalNode node : both.ours.nodes.values()) {
					if (node instanceof OurWire wire) {
						wires++;
						for (int strength : wire.strengths) {
							lit += strength > 0 ? 1 : 0;
						}
					}
				}
			}
		}
		report(name + ": events=" + events + " wires compared=" + wires + " lit=" + lit, differences);
	}

	/**
	 * Ribbon cables among the other wires, with covers, levers, stone, water and lava: what each offers and is joined to,
	 * straight and around corners, and the strength of the others while the levers go on and off. Worlds of their own, so
	 * that the ones above stay as they are drawn.
	 */
	private static void ribbons(int worlds) {
		Random random = new Random(SEED);
		long differences = 0;
		long cables = 0;
		long joined = 0;
		long around = 0;
		for (int i = 0; i < worlds; i++) {
			Both both = new Both();
			for (int at = 0; at < 48; at++) {
				SignalWorld.Cell cell = cell(at % 4, 1 + at / 16, at / 4 % 4);
				int what = random.nextInt(100);
				if (what < 65) {
					TileWiring wire = what < 45 ? new TileRibbon() : randomKind(random);
					int faces = randomFaces(random);
					both.wire(cell, wire, faces, randomMetadata(random, wire));
					if (random.nextInt(4) == 0) {
						randomCovers(random, wire, faces, false, true);
					}
				} else if (what < 73) {
					both.block(cell, LEVER);
				} else if (what < 80) {
					both.block(cell, pick(random, new int[] {STONE, WATER, LAVA}));
				} else if (what < 85) {
					somePieces(random, both.covers(cell));
				}
			}
			both.start();
			for (int event = 0; event < 4; event++) {
				differences += both.differences();
				if (!both.levers.isEmpty()) {
					SignalWorld.Cell lever = both.levers.get(random.nextInt(both.levers.size()));
					both.level(lever, 1 - both.ours.level(lever));
				}
			}
			for (SignalNode node : both.ours.nodes.values()) {
				if (node instanceof OurWire wire && wire.kind == WireKind.RIBBON) {
					cables++;
					joined += Integer.bitCount(wire.original.getConnectionMask());
					around += Integer.bitCount(wire.original.getExtConnectionMask());
				}
			}
		}
		report("ribbon cables among wires: cables=" + cables + " places joined=" + joined + " around a corner=" + around, differences);
	}

	/** Red alloy, insulated, cable, insulated, red alloy in a line; and a lit wire beside a block it does not join. */
	private static void chainAndLamp() {
		Both both = new Both();
		both.block(cell(-1, 1, 0), LEVER);
		both.wire(cell(0, 1, 0), new TileRedwire(), 1, 0);
		both.wire(cell(1, 1, 0), new TileInsulatedWire(), 1, 2);
		both.wire(cell(2, 1, 0), new TileCable(), 1, 0);
		both.wire(cell(3, 1, 0), new TileInsulatedWire(), 1, 2);
		both.wire(cell(4, 1, 0), new TileRedwire(), 1, 0);
		both.world.put(5, 1, 0, 700, 0, null);
		new Block(700);
		both.start();
		long differences = 0;
		StringBuilder strengths = new StringBuilder();
		for (int level = 1; level >= 0; level--) {
			both.level(cell(-1, 1, 0), level);
			differences += both.differences();
			strengths.append(" ").append(((OurWire) both.ours.nodes.get(cell(4, 1, 0))).strengths[0]);
		}
		report("chain through insulated and cable, with a lamp at the end: strength of the last wire, on and off:" + strengths, differences);
	}

	/**
	 * A wire on the side of a block and on the floor, dust beside that block and a second wire that reads the dust. In
	 * the original the end depends on the position; ours is held to the rule: dark, unless the dust has its own source.
	 */
	private static void dustLoops() {
		long differences = 0;
		int lit = 0;
		int dark = 0;
		for (int position = 0; position < 64; position++) {
			for (boolean ownSource : new boolean[] {false, true}) {
				Both both = new Both();
				int x = position % 8 * 5 - 13;
				int y = 1 + position / 32 * 7;
				int z = position / 8 % 4 * 9 - 11;
				SignalWorld.Cell block = cell(x, y, z);
				SignalWorld.Cell wire = cell(x + 1, y, z);
				SignalWorld.Cell second = cell(x + 1, y, z + 1);
				SignalWorld.Cell dust = cell(x, y, z + 1);
				SignalWorld.Cell lever = cell(x + 2, y, z);
				// A block on the far side of the dust, with a lever on it.
				SignalWorld.Cell other = cell(x - 1, y, z + 1);
				both.block(block, STONE);
				both.wire(wire, new TileRedwire(), 1 << 4 | 1, 0);
				both.wire(second, new TileRedwire(), 1, 0);
				both.block(dust, DUST);
				both.block(lever, LEVER);
				if (ownSource) {
					both.block(other, STONE);
					both.block(other.at(1), LEVER);
				}
				both.world.liveDust = true;
				both.ours.live.put(dust, 0);
				both.start();
				if (ownSource) {
					both.level(other.at(1), 1);
				}
				both.level(lever, 1);
				differences += both.differences();
				both.level(lever, 0);
				if (ownSource) {
					differences += both.differences();
					differences += ((OurWire) both.ours.nodes.get(second)).strengths[0] == 14 ? 0 : 1;
				} else {
					if (((TileRedwire) both.world.getBlockEntity(second.x(), second.y(), second.z())).PowerState > 0) {
						lit++;
					} else {
						dark++;
					}
					for (SignalNode node : both.ours.nodes.values()) {
						differences += ((OurWire) node).strengths[0] == 0 ? 0 : 1;
					}
					differences += both.ours.live.get(dust) == 0 ? 0 : 1;
				}
			}
		}
		report("dust loop at 64 positions: the original ends lit=" + lit + " dark=" + dark + "; ours always dark", differences);
	}

	public static void main(String[] args) {
		Object registered = eloraam.RedPowerBase.blockMicro;
		new Block(DEVICE);
		new Block(LAVA);
		Classes.add();
		boolean sample = args.length > 0 && args[0].equals("--sample");
		int size = sample ? 1 : 10;
		classes();
		ribbons(500 * size);
		places(20_000 * size);
		corners(4_800 * size);
		unheardCables();
		chainAndLamp();
		dustLoops();
		oneFaceGoes();
		weakerFeed();
		facesGo(60 * size);
		worlds("floors", 150 * size, true, false);
		worlds("floors with covers", 150 * size, true, true);
		worlds("wires on every face", 250 * size, false, false);
		worlds("wires on every face with covers", 250 * size, false, true);
		System.exit(failed ? 1 : 0);
	}
}
