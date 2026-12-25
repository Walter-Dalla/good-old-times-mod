import com.goodoldtimes.redpower.wiring.SignalEngine;
import com.goodoldtimes.redpower.wiring.SignalNode;
import com.goodoldtimes.redpower.wiring.SignalWorld;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.redpower.wiring.WireMask;
import eloraam.core.Classes;
import eloraam.core.IRedPowerConnectable;
import eloraam.core.IRedPowerWiring;
import eloraam.core.RedPowerLib;
import eloraam.core.TileCovered;
import eloraam.core.TileExtended;
import eloraam.wiring.TileBluewire;
import eloraam.wiring.TileCable;
import eloraam.wiring.TileInsulatedWire;
import eloraam.wiring.TileRedwire;
import eloraam.wiring.TileWiring;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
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

	/** Our wire in the cell of one of the original's: the same faces and covers, its own strengths. */
	private static final class OurWire implements SignalNode.Wire {
		final TileWiring original;
		final WireKind kind;
		final int[] strengths = new int[17];

		OurWire(TileWiring original) {
			this.original = original;
			this.kind = original instanceof TileRedwire ? WireKind.RED_ALLOY : original instanceof TileInsulatedWire ? WireKind.INSULATED
					: original instanceof TileCable ? WireKind.CABLE : WireKind.BLUE_ALLOY;
		}

		int faces() {
			return original.ConSides & FACE_COVERS;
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
				around(cell);
			}
		}

		void around(Cell cell) {
			for (int x = -3; x <= 3; x++) {
				for (int y = -3; y <= 3; y++) {
					for (int z = -3; z <= 3; z++) {
						if (Math.abs(x) + Math.abs(y) + Math.abs(z) <= 3) {
							tell(new Cell(cell.x() + x, cell.y() + y, cell.z() + z));
						}
					}
				}
			}
		}

		void tell(Cell cell) {
			if (nodes.containsKey(cell)) {
				SignalEngine.changed(this, cell);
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
			ours.around(cell);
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
			for (TileWiring wire : new TileWiring[] {new TileRedwire(), new TileInsulatedWire(), new TileCable(), new TileBluewire()}) {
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
		places(20_000 * size);
		corners(4_800 * size);
		unheardCables();
		chainAndLamp();
		dustLoops();
		worlds("floors", 150 * size, true, false);
		worlds("floors with covers", 150 * size, true, true);
		worlds("wires on every face", 250 * size, false, false);
		worlds("wires on every face with covers", 250 * size, false, true);
		System.exit(failed ? 1 : 0);
	}
}
