package com.goodoldtimes.redpower;

import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.micro.MicroGeometry.Box;
import com.goodoldtimes.redpower.wiring.SignalEngine;
import com.goodoldtimes.redpower.wiring.SignalNode;
import com.goodoldtimes.redpower.wiring.SignalWorld;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Redstone;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A thin part lying on one face of its block: a gate, a wireless part. One per block; it shares the block with covers
 * only, and of those takes a single one, the thin cover on the face opposite to its own. It is a node of the signal
 * network with one place per side; the sides are those of {@link FaceFrame}. A kind adds its rule.
 *
 * <p>Spec: {@code RedPowerLogic-2.0pr5b2/eloraam/logic/TileLogic.java}.
 */
public abstract class FacePartCore implements HostCore, SignalNode {
	/** The thickness of the plate. */
	private static final float PLATE = 2 / 16.0F;
	private static final int THIN = 1;
	private static final int ROTATIONS = 4;
	private static final String FACE = "face";
	private static final String ROTATION = "rotation";

	private int face;
	private int rotation;
	private @Nullable MicroHostBlockEntity host;

	/**
	 * @param face the face, 0 to 5, it lies on
	 * @param rotation 0 to 3, as {@link FaceFrame} has them
	 */
	protected FacePartCore(int face, int rotation) {
		this.face = face;
		this.rotation = rotation;
	}

	public final int face() {
		return face;
	}

	public final int rotation() {
		return rotation;
	}

	/** Null before {@link #attach}. */
	protected final @Nullable MicroHostBlockEntity host() {
		return host;
	}

	/** Where one local side points to in the world, 0 to 5. */
	protected final int worldFace(int local) {
		return FaceFrame.worldFace(face, rotation, local);
	}

	/** The places, in the signal network, of a set of local sides. */
	protected final int places(int locals) {
		return FaceFrame.places(face, rotation, locals);
	}

	/** This block, for the signal network. */
	protected final SignalWorld.Cell cell() {
		BlockPos pos = host.getBlockPos();
		return new SignalWorld.Cell(pos.getX(), pos.getY(), pos.getZ());
	}

	/**
	 * The part began or stopped to light a side: the signal network first, then the 63 blocks around. For a side that
	 * moved, opened or closed, {@link #sidesChanged}.
	 */
	protected final void outputsChanged() {
		SignalEngine.changed(world(), cell());
		host.notifyAround();
	}

	/**
	 * Its sides point elsewhere, or a configuration opened or closed one ({@link #sideClass}): the dust beside it turns to
	 * it or away, which the game does for a change of shape alone, and then all that {@link #outputsChanged} tells.
	 */
	protected final void sidesChanged() {
		host.getBlockState().updateNeighbourShapes(host.getLevel(), host.getBlockPos(), Block.UPDATE_ALL);
		outputsChanged();
	}

	// ---- what each kind supplies ----

	/** The world of its level; two calls for one level give equal ones. */
	protected abstract SignalWorld world();

	/** The local sides lit now: weak and strong power to the game there. */
	protected abstract int outputs();

	/** The connection class of a local side; -1 when nothing joins it. */
	protected abstract int sideClass(int local);

	/** Writes the state of the kind, beside the keys {@code face} and {@code rotation}, which are taken. */
	protected abstract void saveKind(ValueOutput output);

	/** Reads what {@link #saveKind} wrote, over any state it had. */
	protected abstract void loadKind(ValueInput input);

	/** What it drops. */
	protected abstract ItemStack item();

	/** {@link HostCore#renderData}. */
	protected abstract Object view();

	/**
	 * The light it gives: 9 for all but the light sensor ({@code TileLogic.java:240-242}). It counts only when the block
	 * of the kind has {@link MicroHostBlock#LIGHT} in its states and {@code lightLevel(state -> state.getValue(LIGHT))}
	 * in its properties. Asked before the part is placed, so it does not use {@link #host}, which is null then.
	 */
	protected int partLight() {
		return 9;
	}

	// ---- shape ----

	@Override
	public void attach(MicroHostBlockEntity host) {
		this.host = host;
	}

	@Override
	public int occupied() {
		return 1 << face;
	}

	@Override
	public boolean acceptsCover(int place, Micro.Shape shape) {
		return place == (face ^ 1) && shape.family() == Micro.Family.COVER && shape.eighths() == THIN;
	}

	@Override
	public boolean entersCoveredBlock() {
		return false;
	}

	@Override
	public int wires() {
		return 0;
	}

	@Override
	public boolean jacket() {
		return false;
	}

	/** Asks less than {@link FacePlace#place}: whatever holds a wire holds it ({@code TileLogic.java:144-151}). */
	@Override
	public boolean stays() {
		return WireSupport.holds(host.getLevel(), host.getBlockPos(), Direction.from3DDataValue(face));
	}

	/** The plate, 2/16 high. A higher kind gives its own, by {@link #plate(int, float)}. */
	@Override
	public Map<Integer, Box> aimBoxes() {
		return Map.of(face, plate(face, PLATE));
	}

	/** The same box as {@link #aimBoxes}. */
	@Override
	public List<Box> collisionBoxes() {
		return List.copyOf(aimBoxes().values());
	}

	/** A box over a whole face, {@code height} thick. */
	protected static Box plate(int face, float height) {
		return switch (face) {
			case 0 -> new Box(0, 0, 0, 1, height, 1);
			case 1 -> new Box(0, 1 - height, 0, 1, 1, 1);
			case 2 -> new Box(0, 0, 0, 1, 1, height);
			case 3 -> new Box(0, 0, 1 - height, 1, 1, 1);
			case 4 -> new Box(0, 0, 0, height, 1, 1);
			case 5 -> new Box(1 - height, 0, 0, 1, 1, 1);
			default -> throw new IllegalArgumentException("face " + face);
		};
	}

	@Override
	public int light() {
		return partLight();
	}

	@Override
	public Object renderData() {
		return view();
	}

	// ---- notices: a kind overrides those it needs ----

	@Override
	public void coverChanged() {
	}

	@Override
	public void placed() {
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
	}

	@Override
	public void lifted() {
	}

	@Override
	public void landed() {
	}

	/**
	 * Once per game tick, as the original's in single player, so its durations are kept as they are: the client's tick
	 * calls {@code World.tickEntities} once ({@code net/minecraft/client/Minecraft.java:1347}, in
	 * {@code minecraft-1.2.5-forge}), which updates each block entity of its one list once
	 * ({@code net/minecraft/world/World.java:1318-1324}); the method it calls is the {@code tick} of
	 * {@code TileExtended.java:95-109}, which skips only the world of a client connected to a server
	 * ({@code CoreProxy.java:23-25}).
	 */
	@Override
	public void tick() {
	}

	// ---- signal ----

	/**
	 * The sides of a set that have signal, whatever its strength: a mask, part of {@code locals}. For wires of a channel
	 * other than 0 only the signal network counts.
	 *
	 * <p>Beside a node of the network only what reaches the places of that side counts
	 * ({@link SignalEngine#powered}, so nothing on a side whose {@link #sideClass} is -1), and the game is not asked: a
	 * lit gate on another face of that block gives nothing, though its power to the game reaches this one. Beside any
	 * other block, the game's signal: see {@link #gameSignal}. A side lit from a chunk that is not loaded stays lit until
	 * that chunk comes ({@link WireWorld#holds}).
	 *
	 * <p>The original asks each side on its own, in the order down, up, north, south, west, east, and only the sides in
	 * the set ({@code RedPowerLib.java:263-290}, through {@code getRotPowerState}, 292-296, which turns the set to the
	 * part's face and back); for each it takes the neighbour's lit places when that is a device of its own, and the
	 * game's signal when it is not (247-261). Since each side is a bit of its own, the order changes nothing.
	 */
	protected final int input(int locals, int channel) {
		SignalWorld world = world();
		int powered = 0;
		for (int local = FaceFrame.RIGHT; local <= FaceFrame.FRONT; local <<= 1) {
			if ((locals & local) == 0) {
				continue;
			}
			int side = worldFace(local);
			boolean on = world.node(cell().at(side)) != null ? SignalEngine.powered(world, cell(), places(local), channel) > 0
					: channel == 0 && gameSignal(host.getLevel(), host.getBlockPos().relative(Direction.from3DDataValue(side)), Direction.from3DDataValue(side));
			if (on || channel == 0 && WireWorld.of(host.getLevel()).holds(host.getBlockPos(), side)) {
				powered |= local;
			}
		}
		return powered;
	}

	/** The local sides that had signal when the part last read them, as it saves them; what is lit from beyond a missing chunk is held by it. */
	protected int litInputs() {
		return 0;
	}

	/** The sides, as a mask of directions, that were lit at the last reading and that nothing lights now. */
	final int unexplainedInputs() {
		int lit = litInputs();
		int sides = 0;
		for (int left = lit == 0 ? 0 : lit & ~input(lit, 0); left != 0; left &= left - 1) {
			sides |= 1 << worldFace(Integer.lowestOneBit(left));
		}
		return sides;
	}

	/**
	 * Whether a block of the game gives signal to the part: its own weak power; or, for a solid block, strong power from
	 * one of its other five sides ({@code RedPowerLib.java:169-181}), never from the part's, or the part would read its
	 * own output back; or, for dust beside the part, any level, pointing at it or not (190).
	 *
	 * @param towards from the part to that block
	 */
	private static boolean gameSignal(Level level, BlockPos pos, Direction towards) {
		if (!level.hasChunkAt(pos)) {
			return false;
		}
		BlockState state = level.getBlockState(pos);
		if (state.getSignal(level, pos, towards) > 0) {
			return true;
		}
		if (state.is(Blocks.REDSTONE_WIRE)) {
			return towards.getAxis().isHorizontal() && state.getValue(RedstoneWireBlock.POWER) > 0;
		}
		// Covers that fill their block still let no signal through: 1.2.5 has them for no solid block.
		if (!state.isRedstoneConductor(level, pos) || state.getBlock() instanceof MicroHostBlock) {
			return false;
		}
		for (Direction side : Direction.values()) {
			BlockPos beside = pos.relative(side);
			if (side != towards.getOpposite() && level.hasChunkAt(beside) && level.getDirectSignal(beside, side) > 0) {
				return true;
			}
		}
		return false;
	}

	/**
	 * The part, or a chunk beside it, came back from disk, and what it reads there may not be what it saved: it looks as
	 * at any notice. A kind that keeps what it saved overrides this.
	 */
	protected void besideArrived() {
		neighbourChanged();
	}

	/** The game told of a change around: the inputs may be others. A part that lost its support reads nothing, and falls. */
	@Override
	public void neighbourChanged() {
		if (stays()) {
			inputChanged();
		}
	}

	@Override
	public int offered() {
		int joined = 0;
		for (int local = FaceFrame.RIGHT; local <= FaceFrame.FRONT; local <<= 1) {
			if (sideClass(local) != -1) {
				joined |= local;
			}
		}
		return places(joined);
	}

	/** The class of the side that points there; -1 for the face it lies on and the opposite one. */
	@Override
	public int connectClass(int side) {
		int local = localTo(side);
		return local == 0 ? -1 : sideClass(local);
	}

	/** Never joined around a corner ({@code TileLogic.java:66-68}). */
	@Override
	public int cornerMode() {
		return 0;
	}

	@Override
	public int powering(int channel) {
		return channel == 0 ? places(outputs()) : 0;
	}

	/** Full on the lit sides, weak and strong alike ({@code TileLogic.java:205-211}). */
	@Override
	public int weakPower(Direction side, int edge) {
		// What carries signal must not feed back, through the game, the flood that is measuring it; a plain gate is a source.
		if (this instanceof SignalNode.Wire && SignalEngine.searching()) {
			return 0;
		}
		return (outputs() & localTo(side.get3DDataValue())) != 0 ? Redstone.SIGNAL_MAX : 0;
	}

	@Override
	public int strongPower(Direction side, int edge) {
		return weakPower(side, edge);
	}

	/** Dust turns only to a part on the floor, on each side that takes a connection ({@code BlockLogic.java:18-30}). */
	@Override
	public boolean connectsRedstone(Direction side) {
		return face == 0 && connectClass(side) != -1;
	}

	@Override
	public int connectClass(Direction side) {
		return connectClass(side.get3DDataValue());
	}

	/** The local side that points to a face of the block; 0 when none does. */
	private int localTo(int side) {
		for (int local = FaceFrame.RIGHT; local <= FaceFrame.FRONT; local <<= 1) {
			if (worldFace(local) == side) {
				return local;
			}
		}
		return 0;
	}

	// ---- the player ----

	/**
	 * Standing, the plate has four rotations. Sneaking does what the kind says, and nothing here
	 * ({@code TileLogic.java:33-57}).
	 */
	@Override
	public int maxRotation(int part, boolean sneaking) {
		return sneaking || part != face ? 0 : ROTATIONS - 1;
	}

	@Override
	public int rotation(int part, boolean sneaking) {
		return sneaking || part != face ? 0 : rotation;
	}

	/** The sides moved, so both the signal network and the game are told. */
	@Override
	public void rotate(int part, boolean sneaking, int rotation) {
		if (sneaking || part != face) {
			return;
		}
		this.rotation = Math.floorMod(rotation, ROTATIONS);
		sidesChanged();
	}

	@Override
	public boolean use(Player player, int part) {
		return false;
	}

	/** {@code BlockLogic.java:14}, whose tile takes it for the plate ({@code TileLogic.java:161-164}). */
	@Override
	public float destroyTime(int part) {
		return 0.1F;
	}

	@Override
	public List<ItemStack> drops(int part) {
		return drops();
	}

	@Override
	public List<ItemStack> drops() {
		return List.of(item());
	}

	// ---- state ----

	@Override
	public void save(ValueOutput output) {
		output.putInt(FACE, face);
		output.putInt(ROTATION, rotation);
		saveKind(output);
	}

	@Override
	public void load(ValueInput input) {
		face = Math.clamp(input.getIntOr(FACE, 0), 0, 5);
		rotation = Math.floorMod(input.getIntOr(ROTATION, 0), ROTATIONS);
		loadKind(input);
	}
}
