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

	/** The part began or stopped to light a side, or its sides moved: the signal network first, then the 63 blocks around. */
	protected final void outputsChanged() {
		SignalEngine.changed(world(), cell());
		host.notifyAround();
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

	/** The light it gives: 9 for all but the light sensor ({@code TileLogic.java:240-242}). */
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

	/** The sides of a set that have signal on a channel. */
	protected final int input(int locals, int channel) {
		return 0;
	}

	@Override
	public int offered() {
		return 0;
	}

	@Override
	public int connectClass(int side) {
		return -1;
	}

	/** Never joined around a corner ({@code TileLogic.java:66-68}). */
	@Override
	public int cornerMode() {
		return 0;
	}

	@Override
	public int powering(int channel) {
		return 0;
	}

	@Override
	public int weakPower(Direction side, int edge) {
		return 0;
	}

	@Override
	public int strongPower(Direction side, int edge) {
		return 0;
	}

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
		saveKind(output);
	}

	@Override
	public void load(ValueInput input) {
		loadKind(input);
	}
}
