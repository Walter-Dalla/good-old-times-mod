package com.goodoldtimes.redpower;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.machine.TubeFlow;
import com.goodoldtimes.redpower.machine.TubeItem;
import com.goodoldtimes.redpower.machine.TubeKind;
import com.goodoldtimes.redpower.machine.TubeRouter;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A pneumatic tube, of any of its three kinds, in the middle of a block. Nothing needs to hold it.
 *
 * <p>The redstone tube is also a wire: red alloy that leaves only by its middle, as a jacketed one, through the faces that
 * let a tube through. The other kinds offer the signal network no place, so nothing of it joins them.
 * Spec: {@code docs/modpack/redpower-2-tubos.md}.
 */
public final class TubeCore implements HostCore, TubePort, SignalNode.Wire {
	private static final String KIND = "kind";
	private static final String PAINT = "paint";
	private static final String JOINED = "joined";
	private static final String STRENGTH = "strength";
	private static final String CONNECTED = "connected";
	private static final String NEXT_EXIT = "next_exit";
	private static final String ITEMS = "items";
	private static final String STACK = "stack";
	private static final String SIDE = "side";
	private static final String PROGRESS = "progress";
	private static final String MODE = "mode";
	private static final String ITEM_COLOUR = "colour";
	private static final String POWER = "power";
	private static final String LEAVING = "leaving";

	private static final int ALL_FACES = 0b111111;
	private static final int NEVER_LOOKED = -1;
	private static final int REDSTONE_SIGNAL = 15;
	private static final int DUST_MAX = 15;
	/** The strength in each of the three steps in which the original draws a lit tube ({@code RenderRedstoneTube.java:38}). */
	private static final int GLOW_STEP = 85;
	/** One network, of every place, for a tube that carries a signal. The engine only reads it. */
	private static final int[] ONE_NET = {WireMask.ALL_EDGES | WireMask.ALL_CENTRES};
	private static final int[] NO_NET = {};
	/** Of the original's machine block, whose strength a tube has ({@code TileTube.java:231-234}, {@code BlockMachine.java:13}). */
	private static final float HARDNESS = 2.0F;
	private static final int COLOURS = 16;
	private static final int LAST_SIDE = 5;
	private static final Box BOX = new Box(0.25F, 0.25F, 0.25F, 0.75F, 0.75F, 0.75F);

	private TubeKind kind;
	/** 0 for none, 1-16 as {@link TubePort#tubeClass}. */
	private int paint;
	private final TubeFlow<BlockPos, ItemStack> flow = new TubeFlow<>();
	private @Nullable MicroHostBlockEntity host;
	/** The joined sides, as last looked at. A side whose chunk is not there keeps its answer. */
	private int joined;
	/** The open sides whose chunk was not there at the last look, as a mask; {@link #NEVER_LOOKED} before the first. */
	private int unseen = NEVER_LOOKED;
	/** Of the signal it carries, 0-255. */
	private int strength;
	/** The places on which it is joined to a wire, a gate or a block of redstone, as {@link SignalNode} numbers them. */
	private int connected;

	/**
	 * What the client draws, besides the items on their way.
	 *
	 * @param paint 0 for none, or 1 more than the number of the dye
	 * @param joined the sides with an arm, as a mask of the faces 0 to 5: joined for items, or for the signal
	 * @param glow of a redstone tube, from 0 with no signal to 3
	 */
	public record View(TubeKind kind, int paint, int joined, int glow) {
	}

	public TubeCore(TubeKind kind) {
		this.kind = kind;
	}

	/** What {@link #load} fills. */
	static TubeCore empty() {
		return new TubeCore(TubeKind.PNEUMATIC);
	}

	@Override
	public void attach(MicroHostBlockEntity host) {
		this.host = host;
	}

	public TubeKind kindOfTube() {
		return kind;
	}

	/** The items on their way through it, in the order in which they are moved; not to be changed. */
	public List<TubeItem<ItemStack>> items() {
		return flow.items();
	}

	// ---- what a tube or a machine beside it asks ----

	/** The faces that no cover closes, joined or not. */
	@Override
	public int sides() {
		int open = ALL_FACES;
		if (host.parts().isEmpty()) {
			return open;
		}
		for (Direction side : Direction.values()) {
			if (closes(host.faceState(side))) {
				open &= ~(1 << side.get3DDataValue());
			}
		}
		return open;
	}

	/**
	 * Only a full cover of 1, 2 or 4 eighths closes a face: of the kinds of cover, which it numbers, the original looks at
	 * the first three, and the full ones of 3, 5, 6 and 7 eighths came after the hollow ones.
	 */
	private static boolean closes(MicroHostBlockEntity.FaceState face) {
		return face.cover() == MicroHostBlockEntity.Cover.FULL && Integer.bitCount(face.eighths()) == 1;
	}

	@Override
	public int tubeClass() {
		return paint;
	}

	@Override
	public boolean routes() {
		return true;
	}

	@Override
	public boolean canEnter(int side, int mode, Travel item) {
		return TubeRouter.accepts(paint, item.colour, mode);
	}

	@Override
	public boolean enter(int side, int mode, Travel item) {
		if (!canEnter(side, mode, item)) {
			return false;
		}
		TubeItem<ItemStack> entering = new TubeItem<>(item.stack);
		entering.side = side;
		entering.mode = item.mode;
		entering.colour = item.colour;
		entering.power = item.power;
		add(entering);
		return true;
	}

	@Override
	public int weight(int side, int mode) {
		return kind.weight();
	}

	/** The sides on which it is joined to a tube, a machine or an inventory, as a mask. */
	public int joined() {
		return joined;
	}

	/** After anything that may change a connection or a source; on the server. */
	private void rejoin() {
		look();
		if (kind.carriesRedstone() && host.getLevel() instanceof ServerLevel level) {
			SignalEngine.changed(WireWorld.of(level), cell());
		}
	}

	/** Works out what it is joined to, on the server; what leads into a chunk that is not loaded stays as it was. */
	private void look() {
		TubeLevel world = world();
		if (world == null) {
			return;
		}
		int away = away(world);
		unseen = away;
		int now = TubeRouter.connections(world, host.getBlockPos()) & ~away | joined & away;
		int wired = wired();
		if (now != joined || wired != connected) {
			joined = now;
			connected = wired;
			host.coreChanged();
		}
	}

	private int wired() {
		if (!kind.carriesRedstone() || !(host.getLevel() instanceof ServerLevel level)) {
			return 0;
		}
		WireWorld world = WireWorld.of(level);
		return SignalEngine.joined(world, cell()) | world.joinedToTheGame(cell(), this) | connected & world.unseen(cell(), offered());
	}

	private Cell cell() {
		return WireWorld.cell(host.getBlockPos());
	}

	/** The open sides whose cell beyond is not loaded, as a mask. */
	private int away(TubeLevel world) {
		int away = 0;
		int open = sides();
		for (int side = 0; side < 6; side++) {
			if ((open >> side & 1) != 0 && !world.isThere(world.beyond(host.getBlockPos(), side))) {
				away |= 1 << side;
			}
		}
		return away;
	}

	/** Null in the moment in which the tube is in no level. */
	private @Nullable TubeLevel world() {
		Level level = host.getLevel();
		return level == null ? null : new TubeLevel(level);
	}

	/** Asked at the machine's own cell, from which this tube is the only way out. */
	@Override
	public boolean hasRoute(int side, Travel item) {
		TubeLevel world = world();
		if (world == null) {
			return false;
		}
		TubeItem<ItemStack> asked = new TubeItem<>(item.stack);
		asked.colour = item.colour;
		asked.power = item.power;
		return TubeRouter.find(world, world.beyond(host.getBlockPos(), side), 1 << (side ^ 1), asked, TubeItem.SEEKING, 0) >= 0;
	}

	/** Paints it, 1-16; false when it has that paint already. */
	public boolean paint(int colour) {
		if (colour == paint) {
			return false;
		}
		paint = colour;
		host.coreChanged();
		rejoin();
		host.notifyAround();
		return true;
	}

	// ---- the items ----

	/** Takes an item in with no test, at the face of this tube that its side names; on the server. */
	public void add(TubeItem<ItemStack> item) {
		flow.add(item);
		host.setChanged();
		sendItems();
	}

	/** To who sees the block. The items are not part of {@link #renderData}, so the client does not build its section again. */
	private void sendItems() {
		Level level = host.getLevel();
		if (level != null) {
			level.sendBlockUpdated(host.getBlockPos(), host.getBlockState(), host.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/**
	 * Moves the items on the client by the same rule, each as far as the end of its half: what happens there the server
	 * says, and it sends all of them again.
	 */
	public void clientTick() {
		for (TubeItem<ItemStack> item : flow.items()) {
			if (item.progress < TubeItem.HALF && item.advance()) {
				item.progress = TubeItem.HALF;
			}
		}
	}

	/**
	 * Its items stay as they are while the cell beyond a joined face is not loaded: the flow would take it for a face with
	 * nothing, and turn them back or drop them. An open face that is joined to nothing is not waited for.
	 */
	@Override
	public void tick() {
		TubeLevel world = world();
		if (world == null) {
			return;
		}
		// The chunk of a neighbour comes and leaves with no notice. What leaves matters only with items on their way.
		if (unseen == 0 && flow.items().isEmpty()) {
			return;
		}
		int away = away(world);
		if (away != unseen) {
			rejoin();
		}
		if (flow.items().isEmpty() || (away & joined) != 0) {
			return;
		}
		if (flow.tick(world, host.getBlockPos())) {
			sendItems();
		}
		host.setChanged();
	}

	// ---- what fits with it ----

	/** The middle alone: covers, corners and strips share the block whatever their thickness, as in the original. */
	@Override
	public int occupied() {
		return 1 << CENTRE;
	}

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
		return 0;
	}

	@Override
	public boolean jacket() {
		return false;
	}

	@Override
	public boolean stays() {
		return true;
	}

	// ---- shape ----

	/** The middle alone, whatever it is joined to. */
	@Override
	public Map<Integer, Box> aimBoxes() {
		return Map.of(CENTRE, BOX);
	}

	@Override
	public List<Box> collisionBoxes() {
		return List.of(BOX);
	}

	@Override
	public int light() {
		return 0;
	}

	@Override
	public View renderData() {
		return new View(kind, paint, joined | connected >> WireMask.CENTRES, (strength + GLOW_STEP - 1) / GLOW_STEP);
	}

	// ---- notices ----

	@Override
	public void coverChanged() {
		rejoin();
	}

	@Override
	public void neighbourChanged() {
		look();
		if (kind.carriesRedstone() && host.getLevel() instanceof ServerLevel level) {
			WireWorld world = WireWorld.of(level);
			if (world.unseen(cell(), offered()) == 0) {
				SignalEngine.noticed(world, cell());
			} else {
				// What lies in a chunk that is not loaded is no feed that went away: it takes what is left at once.
				SignalEngine.changed(world, cell());
			}
		}
	}

	@Override
	public void placed() {
		rejoin();
	}

	/** What was saved holds until its first tick. */
	@Override
	public void loaded() {
		unseen = NEVER_LOOKED;
		if (kind.carriesRedstone() && host.getLevel() instanceof ServerLevel level) {
			WireWorld.of(level).noteLoaded(host.getBlockPos());
		}
	}

	@Override
	public void unloaded() {
	}

	/** Whatever took the tube, what was on its way falls there: it is not of the tube's own items, which an explosion may destroy. */
	@Override
	public void removed() {
		Level level = host.getLevel();
		for (TubeItem<ItemStack> item : flow.removed()) {
			if (!item.stack.isEmpty()) {
				Block.popResource(level, host.getBlockPos(), item.stack);
			}
		}
		if (kind.carriesRedstone() && level instanceof ServerLevel server) {
			SignalEngine.parted(WireWorld.of(server), cell());
		}
	}

	@Override
	public void lifted() {
		if (kind.carriesRedstone() && host.getLevel() instanceof ServerLevel level) {
			SignalEngine.changed(WireWorld.of(level), cell());
		}
	}

	@Override
	public void landed() {
		rejoin();
	}

	// ---- state ----

	@Override
	public void save(ValueOutput output) {
		output.putString(KIND, kind.id());
		output.putInt(PAINT, paint);
		output.putInt(JOINED, joined);
		if (kind.carriesRedstone()) {
			output.putInt(STRENGTH, strength);
			output.putInt(CONNECTED, connected);
		}
		output.putInt(NEXT_EXIT, flow.lastDir());
		ValueOutput.ValueOutputList items = output.childrenList(ITEMS);
		for (TubeItem<ItemStack> item : flow.items()) {
			if (item.stack.isEmpty()) {
				continue;
			}
			ValueOutput entry = items.addChild();
			entry.store(STACK, ItemStack.CODEC, item.stack);
			entry.putInt(SIDE, item.side);
			entry.putInt(PROGRESS, item.progress);
			entry.putInt(MODE, item.mode);
			entry.putInt(ITEM_COLOUR, item.colour);
			entry.putInt(POWER, item.power);
			entry.putBoolean(LEAVING, item.scheduled);
		}
	}

	/**
	 * A kind that this version does not know becomes the plain one, so that nothing in the tube is lost. Numbers out of
	 * their range, which only a command can write, are brought into it: the rule does not test them.
	 */
	@Override
	public void load(ValueInput input) {
		String saved = input.getStringOr(KIND, "");
		TubeKind known = TubeKind.byId(saved);
		if (known == null) {
			GoodOldTimes.LOGGER.warn("RedPower tube at {}: the saved kind {} is not known", host == null ? BlockPos.ZERO : host.getBlockPos(), saved);
		}
		kind = known == null ? TubeKind.PNEUMATIC : known;
		paint = Math.clamp(input.getIntOr(PAINT, 0), 0, COLOURS);
		joined = input.getIntOr(JOINED, 0) & ALL_FACES;
		strength = kind.carriesRedstone() ? Math.clamp(input.getIntOr(STRENGTH, 0), 0, SignalEngine.FULL) : 0;
		connected = kind.carriesRedstone() ? input.getIntOr(CONNECTED, 0) & WireMask.ALL_CENTRES : 0;
		List<TubeItem<ItemStack>> items = new ArrayList<>();
		for (ValueInput entry : input.childrenListOrEmpty(ITEMS)) {
			ItemStack stack = entry.read(STACK, ItemStack.CODEC).orElse(ItemStack.EMPTY);
			if (stack.isEmpty()) {
				GoodOldTimes.LOGGER.warn("RedPower tube at {}: skipped a saved item that is not known", host == null ? BlockPos.ZERO : host.getBlockPos());
				continue;
			}
			TubeItem<ItemStack> item = new TubeItem<>(stack);
			item.side = Math.clamp(entry.getIntOr(SIDE, 0), 0, LAST_SIDE);
			item.progress = Math.clamp(entry.getIntOr(PROGRESS, 0), 0, TubeItem.HALF);
			item.mode = Math.clamp(entry.getIntOr(MODE, TubeItem.SEEKING), TubeItem.SEEKING, TubeItem.CALLED);
			item.colour = Math.clamp(entry.getIntOr(ITEM_COLOUR, 0), 0, COLOURS);
			item.power = Math.max(0, entry.getIntOr(POWER, 0));
			item.scheduled = entry.getBooleanOr(LEAVING, false);
			items.add(item);
		}
		flow.restore(items, Math.clamp(input.getIntOr(NEXT_EXIT, 0), 0, LAST_SIDE));
	}

	// ---- the signal, as the engine sees it ----

	@Override
	public WireKind kind() {
		return WireKind.RED_ALLOY;
	}

	/** The middle toward every face that is open for a tube: no cover but those closes it for the signal. */
	@Override
	public int offered() {
		return kind.carriesRedstone() ? sides() << WireMask.CENTRES : 0;
	}

	@Override
	public int connectClass(int face) {
		return WireClass.RED_ALLOY;
	}

	@Override
	public int cornerMode() {
		return 0;
	}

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
		return kind.carriesRedstone() ? ONE_NET : NO_NET;
	}

	@Override
	public int strength(int net, int channel) {
		return kind.carriesRedstone() && channel == 0 ? strength : -1;
	}

	/** Only keeps it: {@link WireWorld#changed} saves and sends it once the engine is done. */
	@Override
	public void strength(int net, int channel, int value) {
		if (kind.carriesRedstone() && channel == 0) {
			strength = value;
		}
	}

	// ---- the signal, as the game sees it ----

	/**
	 * Full, but only to what it is joined to: a lamp or a door, which join no wire, get nothing, though red alloy wire
	 * lights them. Dust gets nothing of a tube at {@link #DUST_MAX} or less, which dust alone may be feeding
	 * ({@code TileRedstoneTube.java:108-116}).
	 */
	@Override
	public int weakPower(Direction side, int edge) {
		if (edge != ANY_EDGE || strength == 0 || SignalEngine.searching()
				|| (connected >> WireMask.CENTRES + side.get3DDataValue() & 1) == 0 || !(host.getLevel() instanceof ServerLevel level)) {
			return 0;
		}
		WireWorld world = WireWorld.of(level);
		if (strength < DUST_MAX) {
			// If it is dust that asks, the two may be holding each other up.
			world.noteAsked(host.getBlockPos());
		}
		return strength > DUST_MAX || !world.isDust(host.getBlockPos().relative(side)) ? REDSTONE_SIGNAL : 0;
	}

	@Override
	public int strongPower(Direction side, int edge) {
		return 0;
	}

	/** Not even to a redstone tube, which it feeds and reads all the same ({@code BlockMicro.java:21-28}). */
	@Override
	public boolean connectsRedstone(Direction side) {
		return false;
	}

	@Override
	public int connectClass(Direction side) {
		return connectClass(side.get3DDataValue());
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
		return drops();
	}

	/** The tube with no paint. What is on its way falls in {@link #removed}. */
	@Override
	public List<ItemStack> drops() {
		return List.of(new ItemStack(switch (kind) {
			case PNEUMATIC -> RedPowerTubes.PNEUMATIC_TUBE;
			case REDSTONE -> RedPowerTubes.REDSTONE_TUBE;
			case RESTRICTION -> RedPowerTubes.RESTRICTION_TUBE;
		}));
	}
}
