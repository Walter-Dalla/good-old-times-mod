package com.goodoldtimes.redpower;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.micro.MicroGeometry.Box;
import com.goodoldtimes.redpower.wiring.SignalEngine;
import com.goodoldtimes.redpower.wiring.SignalNode;
import com.goodoldtimes.redpower.wiring.SignalWorld.Cell;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.redpower.wiring.WireMask;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The wires of one block: one kind and one colour, on any of its faces and, inside a jacket, through its middle. All of
 * them are one node of the signal, also those on faces that do not touch.
 *
 * <p>A wire on a face is held by the neighbour there ({@link WireSupport}) and falls alone; two opposite faces with
 * nothing between them fall at the first notice that finds them so. A jacketed wire needs nothing to hold it.
 */
public final class WireCore implements HostCore, SignalNode.Wire {
	private static final String KIND = "kind";
	private static final String COLOUR = "colour";
	private static final String FACES = "faces";
	private static final String JACKET = "jacket";
	private static final String STRENGTH = "strength";
	private static final String CONNECTED = "connected";
	private static final String CONNECTED_OUTSIDE = "connected_outside";

	private static final int NO_COLOUR = -1;
	private static final int COLOURS = 16;
	private static final int ALL_FACES = 0b111111;
	private static final float HARDNESS = 0.1F;
	private static final int REDSTONE_SIGNAL = 15;
	private static final int DUST_MAX = 15;
	private static final Box JACKET_BOX = new Box(0.25F, 0.25F, 0.25F, 0.75F, 0.75F, 0.75F);
	private static final Micro.Shape JACKET_SHAPE = new Micro.Shape(Micro.Family.COVER, 1);
	/** One network, of every place. The engine only reads it. */
	private static final int[] ONE_NET = {WireMask.ALL_EDGES | WireMask.ALL_CENTRES};

	private WireKind kind;
	private int colour;
	private int faces;
	private String jacket;
	/** One value per lane of the kind. */
	private int[] strengths;
	private int connected;
	private int connectedOutside;
	/** Its last part was: it is on its way out. */
	private boolean brokenByHand;
	private @Nullable MicroHostBlockEntity host;

	/**
	 * What the client draws.
	 *
	 * @param colour 0-15; -1 for none
	 * @param faces the faces it lies on, as a mask
	 * @param jacket the id of the material of the jacket; "" for none
	 * @param connected the places of {@link SignalNode} joined to a node or a block beside this one
	 * @param connectedOutside the edges joined around an outer corner
	 * @param strength of channel 0: 0-255 for red alloy, which is tinted by it; only 0 or 1 for an insulated wire
	 */
	public record View(WireKind kind, int colour, int faces, String jacket, int connected, int connectedOutside, int strength) {
	}

	/**
	 * @param colour 0-15, which an insulated wire always has and a cable may have; -1 for none
	 * @param faces the faces it lies on, as a mask
	 * @param jacket the id of the material of the jacket, "" for none; only what has no colour goes in one
	 */
	public WireCore(WireKind kind, int colour, int faces, String jacket) {
		if (!exists(kind, colour)) {
			throw new IllegalArgumentException("no wire " + kind + " of colour " + colour);
		}
		this.kind = kind;
		this.colour = colour;
		this.faces = faces & ALL_FACES;
		this.jacket = jacket;
		this.strengths = new int[kind.lanes(colour).length];
	}

	/** What {@link #load} fills. */
	static WireCore empty() {
		return new WireCore(WireKind.RED_ALLOY, NO_COLOUR, 0, "");
	}

	private static boolean exists(WireKind kind, int colour) {
		return switch (kind) {
			case RED_ALLOY, BLUE_ALLOY, RIBBON -> colour == NO_COLOUR;
			case INSULATED -> colour >= 0 && colour < COLOURS;
			case CABLE -> colour >= NO_COLOUR && colour < COLOURS;
			case ARRAY, BUS -> false;
		};
	}

	@Override
	public void attach(MicroHostBlockEntity host) {
		this.host = host;
	}

	// ---- growing ----

	/** Whether a wire like this one may go on another face: held there, with room, and not the only one opposite. */
	public boolean canAdd(WireKind kind, int colour, int face) {
		int grown = faces | 1 << face;
		return kind == this.kind && colour == this.colour && grown != faces && !isOppositePair(grown)
				&& WireSupport.holds(host.getLevel(), host.getBlockPos(), Direction.from3DDataValue(face))
				&& host.coversAccept(new WireCore(kind, colour, grown, jacket));
	}

	/** Puts a wire on a face that {@link #canAdd} accepts; on the server. */
	public void addFace(int face) {
		faces |= 1 << face;
		grown();
	}

	/** Whether a jacket of a material may go around the middle: the kind has one, there is none yet, and the covers leave room. */
	public boolean canAddJacket(WireKind kind, String material) {
		return kind == this.kind && kind.jacketable() && colour == NO_COLOUR && !jacket()
				&& host.coversAccept(new WireCore(kind, colour, faces, material));
	}

	/** Puts a jacketed wire in the middle, which {@link #canAddJacket} accepts; on the server. */
	public void addJacket(String material) {
		jacket = material;
		grown();
	}

	private void grown() {
		host.coreChanged();
		rejoin();
		host.notifyAround();
	}

	private static boolean isOppositePair(int faces) {
		return faces == 0b11 || faces == 0b1100 || faces == 0b110000;
	}

	// ---- what fits with it ----

	@Override
	public int occupied() {
		return faces | (jacket() ? 1 << CENTRE : 0);
	}

	/** What {@link Micro#fits} says of the wires and of the jacket is the whole rule. */
	@Override
	public boolean acceptsCover(int place, Micro.Shape shape) {
		return true;
	}

	@Override
	public boolean entersCoveredBlock() {
		return true;
	}

	@Override
	public int wires() {
		return faces;
	}

	@Override
	public boolean jacket() {
		return !jacket.isEmpty();
	}

	/** Each face falls by itself, in the notices: the whole core leaves only when nothing is left of it. */
	@Override
	public boolean stays() {
		return faces != 0 || jacket();
	}

	// ---- shape ----

	/** A wire on a face is aimed at over the whole face. */
	@Override
	public Map<Integer, Box> aimBoxes() {
		Map<Integer, Box> boxes = new TreeMap<>();
		float height = kind.aimHeight() / 16.0F;
		for (int face = 0; face < 6; face++) {
			if ((faces >> face & 1) != 0) {
				boxes.put(face, onFace(face, height));
			}
		}
		if (jacket()) {
			boxes.put(CENTRE, JACKET_BOX);
		}
		return boxes;
	}

	private static Box onFace(int face, float height) {
		float low = 1 - height;
		return switch (face) {
			case 0 -> new Box(0, 0, 0, 1, height, 1);
			case 1 -> new Box(0, low, 0, 1, 1, 1);
			case 2 -> new Box(0, 0, 0, 1, 1, height);
			case 3 -> new Box(0, 0, low, 1, 1, 1);
			case 4 -> new Box(0, 0, 0, height, 1, 1);
			default -> new Box(low, 0, 0, 1, 1, 1);
		};
	}

	/** Only a jacket stops an entity. */
	@Override
	public List<Box> collisionBoxes() {
		return jacket() ? List.of(JACKET_BOX) : List.of();
	}

	@Override
	public int light() {
		return 0;
	}

	@Override
	public View renderData() {
		int strength = Math.max(0, strength(0, 0));
		return new View(kind, colour, faces, jacket, connected, connectedOutside, kind == WireKind.INSULATED ? Math.min(strength, 1) : strength);
	}

	// ---- notices ----

	@Override
	public void placed() {
		rejoin();
	}

	@Override
	public void landed() {
		rejoin();
	}

	@Override
	public void coverChanged() {
		fall();
		if (stays()) {
			rejoin();
		}
	}

	@Override
	public void neighbourChanged() {
		fall();
		if (stays()) {
			rejoinMasks();
			WireWorld world = WireWorld.of(host.getLevel());
			if (world.unseen(cell(), offered()) == 0) {
				SignalEngine.noticed(world, cell());
			} else {
				// What lies in a chunk that is not loaded is no feed that went away: the wire takes what is left at once.
				SignalEngine.changed(world, cell());
			}
		}
	}

	@Override
	public void loaded() {
		WireWorld.of(host.getLevel()).noteLoaded(host.getBlockPos());
	}

	@Override
	public void unloaded() {
	}

	@Override
	public void removed() {
		left();
	}

	@Override
	public void lifted() {
		if (host.getLevel() instanceof ServerLevel level) {
			SignalEngine.changed(WireWorld.of(level), cell());
		}
	}

	/**
	 * The block is gone already: what was joined to it works its strength out again. One notice follows, whatever took the
	 * block; in the original a hand gives two, to all around when covers stay and else to the six blocks beside, which
	 * decides what a cable is left with ({@link SignalEngine#noticed}).
	 */
	private void left() {
		if (host.getLevel() instanceof ServerLevel level) {
			WireWorld world = WireWorld.of(level);
			if (brokenByHand && !host.parts().isEmpty()) {
				SignalEngine.changed(world, cell());
				return;
			}
			SignalEngine.parted(world, cell());
			if (brokenByHand) {
				for (int side = 0; side < 6; side++) {
					if (world.node(cell().at(side)) instanceof SignalNode.Wire) {
						SignalEngine.noticed(world, cell().at(side));
					}
				}
			}
		}
	}

	/**
	 * The wires that nothing holds fall. A face that falls while others stay is not told around: the neighbours hear only
	 * if the strength changes, as in the original, so the one it fed may stay lit until something else tells it. When
	 * nothing stays, the host asks next, takes the core out and tells everyone.
	 */
	private void fall() {
		int falling = unheld();
		if (falling != 0) {
			List<ItemStack> items = faceItems(falling);
			faces &= ~falling;
			Level level = host.getLevel();
			items.forEach(item -> Block.popResource(level, host.getBlockPos(), item));
			if (stays()) {
				host.coreChanged();
			}
		}
	}

	/** An opposite pair falls whole; one that this very notice leaves over waits for the next, a quirk of the original. */
	private int unheld() {
		if (isOppositePair(faces)) {
			return faces;
		}
		int unheld = 0;
		for (int face = 0; face < 6; face++) {
			if ((faces >> face & 1) != 0 && !WireSupport.holds(host.getLevel(), host.getBlockPos(), Direction.from3DDataValue(face))) {
				unheld |= 1 << face;
			}
		}
		return unheld;
	}

	/** After anything that may change a connection or a source. */
	void rejoin() {
		rejoinMasks();
		SignalEngine.changed(WireWorld.of(host.getLevel()), cell());
	}

	/** Works the two masks out, on the server; what leads into a chunk that is not loaded stays as it was. */
	void rejoinMasks() {
		WireWorld world = WireWorld.of(host.getLevel());
		Cell cell = cell();
		int offered = offered();
		int unseen = world.unseen(cell, offered);
		int beside = SignalEngine.joined(world, cell) | world.joinedToTheGame(cell, this) | connected & unseen;
		int around = SignalEngine.joinedAround(world, cell) | connectedOutside & unseen;
		if (beside != connected || around != connectedOutside) {
			connected = beside;
			connectedOutside = around;
			host.coreChanged();
		}
	}

	private Cell cell() {
		return WireWorld.cell(host.getBlockPos());
	}

	/** The places on which it was joined straight when it last looked: beside a chunk that is not there, as when that left. */
	int connected() {
		return connected;
	}

	/** The same around outer corners. */
	int connectedOutside() {
		return connectedOutside;
	}

	// ---- state ----

	@Override
	public void save(ValueOutput output) {
		output.putString(KIND, kind.id());
		output.putInt(COLOUR, colour);
		output.putInt(FACES, faces);
		output.putString(JACKET, jacket);
		output.putIntArray(STRENGTH, strengths);
		output.putInt(CONNECTED, connected);
		output.putInt(CONNECTED_OUTSIDE, connectedOutside);
	}

	/** A kind or a colour that this version does not know leaves the core empty, and the next notice takes it out. */
	@Override
	public void load(ValueInput input) {
		String savedKind = input.getStringOr(KIND, "");
		int savedColour = input.getIntOr(COLOUR, NO_COLOUR);
		WireKind known = WireKind.byId(savedKind);
		if (known == null || !exists(known, savedColour)) {
			GoodOldTimes.LOGGER.warn("RedPower wire at {}: skipped the saved kind={} colour={}", host == null ? BlockPos.ZERO : host.getBlockPos(),
					savedKind, savedColour);
			faces = 0;
			jacket = "";
			connected = 0;
			connectedOutside = 0;
			return;
		}
		kind = known;
		colour = savedColour;
		faces = input.getIntOr(FACES, 0) & ALL_FACES;
		jacket = input.getStringOr(JACKET, "");
		connected = input.getIntOr(CONNECTED, 0);
		connectedOutside = input.getIntOr(CONNECTED_OUTSIDE, 0);
		int[] saved = input.getIntArray(STRENGTH).orElse(new int[0]);
		strengths = new int[kind.lanes(colour).length];
		for (int lane = 0; lane < Math.min(saved.length, strengths.length); lane++) {
			strengths[lane] = Math.clamp(saved[lane], 0, SignalEngine.FULL);
		}
	}

	// ---- the signal, as the engine sees it ----

	@Override
	public WireKind kind() {
		return kind;
	}

	@Override
	public int offered() {
		int hollow = 0;
		int half = 0;
		for (Direction side : Direction.values()) {
			MicroHostBlockEntity.FaceState state = host.faceState(side);
			if (state.cover() == MicroHostBlockEntity.Cover.HOLLOW) {
				hollow |= 1 << side.get3DDataValue();
				half |= state.eighths() == 4 ? 1 << side.get3DDataValue() : 0;
			}
		}
		return WireMask.offered(kind, faces, jacket(), WireWorld.covers(host), hollow, half);
	}

	@Override
	public int connectClass(int face) {
		return WireClass.of(kind, colour);
	}

	@Override
	public int cornerMode() {
		return 1;
	}

	/** A wire is no source, however strong: what it holds it was given. */
	@Override
	public int powering(int channel) {
		return 0;
	}

	/** A change of strength is told by {@link WireWorld#changed}. */
	@Override
	public void inputChanged() {
	}

	@Override
	public int[] nets() {
		return ONE_NET;
	}

	@Override
	public int strength(int net, int channel) {
		int lane = lane(channel);
		return lane < 0 ? -1 : strengths[lane];
	}

	/** Only keeps it: {@link WireWorld#changed} saves and sends it once the engine is done. */
	@Override
	public void strength(int net, int channel, int value) {
		int lane = lane(channel);
		if (lane >= 0) {
			strengths[lane] = value;
		}
	}

	private int lane(int channel) {
		int[] lanes = kind.lanes(colour);
		for (int lane = 0; lane < lanes.length; lane++) {
			if ((lanes[lane] >> channel & 1) != 0) {
				return lane;
			}
		}
		return -1;
	}

	// ---- the signal, as the game sees it ----

	/**
	 * Full to every side on which a place is offered, joined or not: a lamp is never joined. Dust gets nothing of a wire
	 * at {@link #DUST_MAX} or less, which dust alone may be feeding ({@code TileRedwire.java:37}).
	 */
	@Override
	public int weakPower(Direction side, int edge) {
		if (!isLit() || !WireMask.weakTo(kind, faces, offered(edge), side.get3DDataValue())) {
			return 0;
		}
		noteDust();
		return strength(0, 0) > DUST_MAX || !WireWorld.of(host.getLevel()).isDust(host.getBlockPos().relative(side)) ? REDSTONE_SIGNAL : 0;
	}

	@Override
	public int strongPower(Direction side, int edge) {
		if (!isLit() || !WireMask.strongTo(kind, faces, offered(edge), side.get3DDataValue())) {
			return 0;
		}
		noteDust();
		return REDSTONE_SIGNAL;
	}

	/** A wire as weak as dust leaves it, asked: if it is dust that asks, the two may be holding each other up. */
	private void noteDust() {
		if (strength(0, 0) < DUST_MAX) {
			WireWorld.of(host.getLevel()).noteAsked(host.getBlockPos());
		}
	}

	/** While the engine reads the world a wire is no source: it would hold itself up. */
	private boolean isLit() {
		return !SignalEngine.searching() && strength(0, 0) > 0;
	}

	private int offered(int edge) {
		return edge == ANY_EDGE ? offered() : offered() & WireMask.edgesOn(edge);
	}

	@Override
	public boolean connectsRedstone(Direction side) {
		return joinsRedstone();
	}

	/** Red alloy and insulated wire do, from every side; a cable, blue alloy and a ribbon cable never. */
	boolean joinsRedstone() {
		return WireClass.joins(WireClass.of(kind, colour), WireClass.REDSTONE);
	}

	@Override
	public int connectClass(Direction side) {
		return WireClass.of(kind, colour);
	}

	// ---- the player ----

	@Override
	public int maxRotation(int part, boolean sneaking) {
		return 0;
	}

	@Override
	public int rotation(int part, boolean sneaking) {
		return 0;
	}

	@Override
	public void rotate(int part, boolean sneaking, int rotation) {
	}

	@Override
	public boolean use(Player player, int part) {
		return false;
	}

	@Override
	public float destroyTime(int part) {
		return HARDNESS;
	}

	@Override
	public List<ItemStack> drops(int part) {
		return part == CENTRE ? jacketItem() : faceItems(1 << part);
	}

	@Override
	public List<ItemStack> drops() {
		List<ItemStack> items = new ArrayList<>(faceItems(faces));
		items.addAll(jacketItem());
		return items;
	}

	/** One item for each of the faces of a mask that have a wire. */
	private List<ItemStack> faceItems(int mask) {
		String name = switch (kind) {
			case RED_ALLOY -> "red_alloy_wire";
			case INSULATED -> DyeColor.byId(colour).getName() + "_insulated_wire";
			case CABLE -> colour == NO_COLOUR ? "bundled_cable" : DyeColor.byId(colour).getName() + "_bundled_cable";
			case RIBBON -> "ribbon_cable";
			default -> "blue_alloy_wire";
		};
		List<ItemStack> items = new ArrayList<>();
		for (int left = Integer.bitCount(faces & mask); left > 0; left--) {
			items.addAll(item(name));
		}
		return items;
	}

	/** The jacketed wire carries its material as the thin cover it is made of. */
	private List<ItemStack> jacketItem() {
		if (!jacket()) {
			return List.of();
		}
		List<ItemStack> items = item(switch (kind) {
			case CABLE -> "jacketed_cable";
			case BLUE_ALLOY -> "jacketed_blue_alloy_wire";
			default -> "jacketed_wire";
		});
		items.forEach(item -> item.set(RedPowerMicro.PART, new MicroPart(JACKET_SHAPE, jacket)));
		return items;
	}

	/** Nothing while no item has that id. */
	private static List<ItemStack> item(String name) {
		return BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(name)).map(ItemStack::new).stream().toList();
	}

	@Override
	public boolean breakPart(int part) {
		if (part == CENTRE) {
			jacket = "";
		} else {
			faces &= ~(1 << part);
		}
		if (!stays()) {
			brokenByHand = true;
			return true;
		}
		rejoinMasks();
		SignalEngine.parted(WireWorld.of(host.getLevel()), cell());
		return false;
	}
}
