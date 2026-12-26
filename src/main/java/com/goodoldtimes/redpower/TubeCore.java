package com.goodoldtimes.redpower;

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

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A pneumatic tube, of any of its three kinds, in the middle of a block. Nothing needs to hold it.
 * Spec: {@code docs/modpack/redpower-2-tubos.md}.
 */
public final class TubeCore implements HostCore, TubePort {
	private static final String KIND = "kind";

	private static final int ALL_FACES = 0b111111;
	/** The connection class of a tube that is no wire: it joins nothing. */
	private static final int NO_CLASS = -1;
	/** Of the original's machine block, whose strength a tube has ({@code TileTube.java:231-234}, {@code BlockMachine.java:13}). */
	private static final float HARDNESS = 2.0F;
	private static final Box BOX = new Box(0.25F, 0.25F, 0.25F, 0.75F, 0.75F, 0.75F);

	private TubeKind kind;
	/** 0 for none, 1-16 as {@link TubePort#tubeClass}. */
	private int paint;
	private final TubeFlow<BlockPos, ItemStack> flow = new TubeFlow<>();
	private @Nullable MicroHostBlockEntity host;
	/** The joined sides, as last looked at. A side whose chunk is not there keeps its answer. */
	private int joined;
	/** Whether a side is still to be looked at. */
	private boolean unseen = true;

	/**
	 * What the client draws, besides the items on their way.
	 *
	 * @param paint 0 for none, or 1 more than the number of the dye
	 * @param joined the joined sides, as a mask of the faces 0 to 5
	 */
	public record View(TubeKind kind, int paint, int joined) {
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

	/** Looks at its sides again; on the server. */
	private void rejoin() {
		TubeLevel world = world();
		if (world == null) {
			return;
		}
		int away = away(world);
		unseen = away != 0;
		int now = TubeRouter.connections(world, host.getBlockPos()) & ~away | joined & away;
		if (now != joined) {
			joined = now;
			host.coreChanged();
		}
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
	}

	/**
	 * Its items stay as they are while the cell beyond an open face is not loaded: the flow would take it for a face with
	 * nothing, and turn them back or drop them.
	 */
	@Override
	public void tick() {
		TubeLevel world = world();
		if (world == null) {
			return;
		}
		if (unseen) {
			rejoin();
		}
		// The chunk of a neighbour leaves with no notice, so with items on their way it looks each time.
		if (flow.items().isEmpty() || away(world) != 0) {
			return;
		}
		flow.tick(world, host.getBlockPos());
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
		return new View(kind, paint, joined);
	}

	// ---- notices ----

	@Override
	public void coverChanged() {
		rejoin();
	}

	@Override
	public void neighbourChanged() {
		rejoin();
	}

	@Override
	public void placed() {
		rejoin();
	}

	/** What was saved holds until its first tick. */
	@Override
	public void loaded() {
		unseen = true;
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
	}

	@Override
	public void lifted() {
	}

	@Override
	public void landed() {
		rejoin();
	}

	// ---- state ----

	@Override
	public void save(ValueOutput output) {
		output.putString(KIND, kind.id());
	}

	/** A kind that this version does not know becomes the plain one, so that nothing in the tube is lost. */
	@Override
	public void load(ValueInput input) {
		String saved = input.getStringOr(KIND, "");
		TubeKind known = TubeKind.byId(saved);
		if (known == null) {
			GoodOldTimes.LOGGER.warn("RedPower tube at {}: the saved kind {} is not known", host == null ? BlockPos.ZERO : host.getBlockPos(), saved);
		}
		kind = known == null ? TubeKind.PNEUMATIC : known;
	}

	// ---- the signal ----

	@Override
	public int weakPower(Direction side, int edge) {
		return 0;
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
		return NO_CLASS;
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
