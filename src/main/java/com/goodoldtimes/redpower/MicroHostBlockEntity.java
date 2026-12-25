package com.goodoldtimes.redpower;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.micro.MicroAim;
import com.goodoldtimes.redpower.micro.MicroGeometry;
import com.goodoldtimes.redpower.micro.MicroMaterials;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The parts of one block, by place ({@link Micro#PLACES}), and the core that shares it with them, if any. Saved as
 * the list {@code parts} of {@code {place, shape, material}} and {@code core}: {@code docs/modpack/redpower-2-hospedeiro.md}.
 *
 * <p>The block of covers alone never has a core. A kind of core extends this class and makes its core in
 * {@link #newCore}: see {@link HostCore}.
 */
public class MicroHostBlockEntity extends BlockEntity implements Rotatable {
	private static final String PARTS = "parts";
	private static final String PLACE = "place";
	private static final String SHAPE = "shape";
	private static final String MATERIAL = "material";
	private static final String CORE = "core";
	private static final int NOTICE_STEPS = 3;

	private final SortedMap<Integer, MicroPart> parts = new TreeMap<>();
	private @Nullable HostCore core;
	/** Where the signal of the core came from; {@link WireWorld} alone fills it. */
	@Nullable Feeds feeds;
	/** The whole box of each part, by place, and the ones to aim at of the core. */
	private SortedMap<Integer, MicroGeometry.Box> boxes = Collections.emptySortedMap();
	private VoxelShape shape = Shapes.empty();
	private VoxelShape collision = Shapes.empty();
	private boolean fillsBlock;
	/** Made once for each change of what is drawn: every build of the section asks for it. */
	private @Nullable Object renderData;
	/** While it reads what was lifted, which is a landing and not a load. */
	private boolean landing;

	/** What the model draws: a copy, since the section is built on another thread. */
	public record RenderData(SortedMap<Integer, MicroPart> parts) {
	}

	/**
	 * What the model draws of a block with a core: the covers, as {@link RenderData}, and then the core.
	 *
	 * @param core {@link HostCore#renderData}
	 * @param closed the faces with a full cover, as a mask
	 * @param hollow the faces with a hollow cover, as a mask
	 */
	public record CoreRenderData(SortedMap<Integer, MicroPart> parts, Object core, int closed, int hollow) {
		/** The faces with no cover, as a mask. */
		public int free() {
			return MicroGeometry.ALL_FACES & ~(closed | hollow);
		}
	}

	/** What is on a face of the block. */
	public enum Cover { NONE, HOLLOW, FULL }

	/**
	 * A face as a core sees it: a hollow cover stops a wire on the face and lets a tube through, a full one stops both.
	 *
	 * @param eighths the thickness of the cover, 0 with none: for a frame, 1 is a cover and more is a panel
	 */
	public record FaceState(Cover cover, int eighths) {
	}

	public MicroHostBlockEntity(BlockPos pos, BlockState state) {
		this(RedPowerMicro.PARTS, pos, state);
	}

	/** For the block entity of a kind of core. */
	protected MicroHostBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** A new core to be read from saved data; null in the block of covers alone, which has none. */
	protected @Nullable HostCore newCore() {
		return null;
	}

	/** What shares the block with the covers; null when nothing does. */
	public @Nullable HostCore core() {
		return core;
	}

	/** Whether a number is of a part of the core, and not of a cover. */
	public boolean isCorePart(int part) {
		return core != null && !parts.containsKey(part) && boxes.containsKey(part);
	}

	/** The parts by place, in place order; a view that cannot be changed. */
	public SortedMap<Integer, MicroPart> parts() {
		return Collections.unmodifiableSortedMap(parts);
	}

	/** Whether it has neither a cover nor a core. */
	public boolean isEmpty() {
		return parts.isEmpty() && core == null;
	}

	/** The cover, or the smaller piece, of a place; null when there is none. */
	public @Nullable MicroPart coverAt(int place) {
		return parts.get(place);
	}

	/** The material of a place; null when there is none, or when this version does not know it. */
	public MicroMaterials.@Nullable Material materialAt(int place) {
		MicroPart part = parts.get(place);
		return part == null ? null : part.knownMaterial();
	}

	public FaceState faceState(Direction side) {
		MicroPart part = parts.get(side.get3DDataValue());
		return part == null ? new FaceState(Cover.NONE, 0)
				: new FaceState(part.shape().family() == Micro.Family.HOLLOW ? Cover.HOLLOW : Cover.FULL, part.shape().eighths());
	}

	/** Whether the cover of a face holds up what lies on it: a full one, and not of glass. */
	public boolean supports(Direction side) {
		MicroMaterials.Material material = materialAt(side.get3DDataValue());
		return faceState(side).cover() == Cover.FULL && (material == null || !material.transparent());
	}

	/** Whether a part of that shape fits at a place, with the parts and the core already here. */
	public boolean canAdd(int place, Micro.Shape shape) {
		if (parts.containsKey(place) || !belongs(place, shape)) {
			return false;
		}
		Micro.@Nullable Shape[] shapes = shapes();
		shapes[place] = shape;
		if (core == null) {
			return Micro.fits(shapes, 0, false);
		}
		return !takes(core, place) && Micro.fits(shapes, core.wires(), core.jacket()) && core.acceptsCover(place, shape);
	}

	/**
	 * Whether the covers leave room for a core, one to be placed or this block's own as it would be after it grows.
	 * Does not ask {@link HostCore#entersCoveredBlock}, which is only about placing.
	 */
	public boolean coversAccept(HostCore candidate) {
		for (Map.Entry<Integer, MicroPart> entry : parts.entrySet()) {
			if (takes(candidate, entry.getKey()) || !candidate.acceptsCover(entry.getKey(), entry.getValue().shape())) {
				return false;
			}
		}
		return Micro.fits(shapes(), candidate.wires(), candidate.jacket());
	}

	/**
	 * Whether a core is in the way of a place whatever the shape there. {@link Micro#fits} alone lets a thin cover on the
	 * face of a wire: the original refuses it before asking.
	 */
	private static boolean takes(HostCore core, int place) {
		boolean column = Micro.familyAt(place, false) == Micro.Family.COLUMN;
		return ((core.occupied() | core.wires()) & 1 << (column ? HostCore.CENTRE : place)) != 0;
	}

	private Micro.@Nullable Shape[] shapes() {
		Micro.@Nullable Shape[] shapes = new Micro.Shape[Micro.PLACES];
		parts.forEach((at, part) -> shapes[at] = part.shape());
		return shapes;
	}

	/** Puts a part at a place, if it fits there. */
	public boolean add(int place, MicroPart part) {
		if (!canAdd(place, part.shape())) {
			return false;
		}
		parts.put(place, part);
		changed();
		return true;
	}

	/** Takes the part of a place out, and the block when nothing is left in it; null when there is none. */
	public @Nullable MicroPart remove(int place) {
		MicroPart part = parts.remove(place);
		if (part != null) {
			changed();
		}
		return part;
	}

	/** What the player aims at: the whole box of each part, a hollow cover's included. */
	public VoxelShape aimShape() {
		return shape;
	}

	/** The first part on the way from one point of the level to another; null when there is none. */
	public MicroAim.@Nullable Hit aimed(Vec3 from, Vec3 to) {
		Vec3 start = from.subtract(Vec3.atLowerCornerOf(worldPosition));
		Vec3 way = to.subtract(from);
		return MicroAim.aim(boxes, start.x, start.y, start.z, way.x, way.y, way.z);
	}

	/** The part a player looks at, a step past the reach: the server may know the player a little late. */
	public MicroAim.@Nullable Hit aimedBy(Player player) {
		Vec3 eyes = player.getEyePosition();
		return aimed(eyes, eyes.add(player.getLookAngle().scale(player.blockInteractionRange() + 1.0)));
	}

	/** The part whose face was clicked at a point inside the block; -1 when there is none. */
	int clicked(int face, Vec3 at) {
		return MicroAim.clicked(boxes, face, at.x, at.y, at.z);
	}

	/** The box to aim at of a part, of the covers or of the core; null when there is no such part. */
	public MicroGeometry.@Nullable Box box(int part) {
		return boxes.get(part);
	}

	@Override
	public int aimedPart(Player player, BlockHitResult hit) {
		int part = clicked(hit.getDirection().get3DDataValue(), hit.getLocation().subtract(Vec3.atLowerCornerOf(worldPosition)));
		return part < 0 ? NO_PART : part;
	}

	/** Covers do not turn. */
	@Override
	public int maxRotation(int part, boolean sneaking) {
		return isCorePart(part) ? core.maxRotation(part, sneaking) : 0;
	}

	@Override
	public int rotation(int part, boolean sneaking) {
		return isCorePart(part) ? core.rotation(part, sneaking) : 0;
	}

	@Override
	public void rotate(int part, boolean sneaking, int rotation) {
		if (isCorePart(part)) {
			core.rotate(part, sneaking, rotation);
			coreChanged();
		}
	}

	/** What stops entities: the covers, as {@link #aimShape} has them, and what the core says. */
	public VoxelShape collisionShape() {
		return collision;
	}

	/** Whether {@link #collisionShape} is the whole block. */
	public boolean fillsBlock() {
		return fillsBlock;
	}

	private static boolean belongs(int place, Micro.Shape shape) {
		return place >= 0 && place < Micro.PLACES && shape.family() == Micro.familyAt(place, shape.family() == Micro.Family.HOLLOW);
	}

	private void changed() {
		measure();
		setChanged();
		redraw();
		if (level != null && !level.isClientSide()) {
			if (isEmpty()) {
				MicroHostSwap.remove(level, worldPosition);
			} else if (core != null) {
				core.coverChanged();
				if (leaveUnlessItStays()) {
					return;
				}
			}
		}
		notifyAround();
		if (core == null || core instanceof WireCore) {
			// Covers alone or on a wire give a second round, put or broken, and on a gate they do not, as in the original:
			// a cable told once that its stronger feed went stays dark.
			notifyAround();
		}
	}

	/**
	 * What a core calls when its boxes, its light, its drawing or its saved state changed. The neighbours are not
	 * told: a core whose rule says so calls {@link #notifyAround} after it. It does nothing once this block entity is
	 * removed: a core that goes on after its chunk was unloaded has nowhere to keep a change, and is read again from disk.
	 */
	public void coreChanged() {
		if (isRemoved()) {
			return;
		}
		measure();
		setChanged();
		relight();
		redraw();
	}

	/**
	 * Only marks the chunk to be saved. The game's own goes on to tell the comparators around, which these blocks give
	 * nothing to, and looks for one behind each solid block beside without asking whether that chunk is loaded.
	 */
	@Override
	public void setChanged() {
		if (level != null) {
			level.blockEntityChanged(worldPosition);
		}
	}

	/** Puts the light of the core in the state of the block, on the server. */
	private void relight() {
		if (level != null && !level.isClientSide()) {
			BlockState lit = MicroHostBlock.lit(getBlockState(), core);
			if (lit != getBlockState()) {
				level.setBlock(worldPosition, lit, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		}
	}

	/** The block heard of a change around it. */
	void neighbourChanged() {
		if (core != null) {
			core.neighbourChanged();
			leaveUnlessItStays();
		}
	}

	/** Takes a core that lost what holds it out, with its items on the ground; the covers stay. */
	private boolean leaveUnlessItStays() {
		HostCore leaving = core;
		if (level == null || isRemoved() || leaving == null || leaving.stays()) {
			return false;
		}
		Level at = level;
		List<ItemStack> items = leaving.drops();
		MicroHostSwap.removeCore(this);
		items.forEach(item -> Block.popResource(at, worldPosition, item));
		return true;
	}

	/** Breaks a part of the core, as a player does; returns its items. */
	List<ItemStack> breakCorePart(int part) {
		HostCore broken = core;
		if (broken == null) {
			return List.of();
		}
		List<ItemStack> items = broken.drops(part);
		if (broken.breakPart(part)) {
			MicroHostSwap.removeCore(this);
		} else {
			coreChanged();
			notifyAround();
		}
		return items;
	}

	/** Lets go of the core, which from here on belongs to nobody: what leaves with this block entity is not a core. */
	@Nullable HostCore releaseCore() {
		HostCore released = core;
		core = null;
		return released;
	}

	/** Takes the covers of another block entity, copied, and a core, before anyone is told of this block. */
	void receive(SortedMap<Integer, MicroPart> covers, @Nullable HostCore entering) {
		parts.clear();
		parts.putAll(covers);
		core = entering;
		if (entering != null) {
			entering.attach(this);
		}
		measure();
		setChanged();
		redraw();
	}

	/** Takes what was lifted, before anyone is told of this block. */
	void receive(CompoundTag lifted) {
		landing = true;
		read(lifted, level.registryAccess());
		landing = false;
		setChanged();
		redraw();
	}

	private void read(CompoundTag data, HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			loadCustomOnly(TagValueInput.create(reporter, registries, data));
		}
	}

	/** What the model draws of a block with that saved data, wherever it is. */
	static Object renderData(BlockState state, CompoundTag data, HolderGetter.Provider registries) {
		MicroHostBlockEntity host = (MicroHostBlockEntity) ((MicroHostBlock) state.getBlock()).newBlockEntity(BlockPos.ZERO, state);
		host.read(data, registries);
		return host.getRenderData();
	}

	/**
	 * Takes the whole block up, with its covers and its core, to land elsewhere: nothing drops, and the core is told that it
	 * was lifted, not removed. Only on the server. This block entity is over after it, and one that is over is not lifted:
	 * what it had may be somewhere else already.
	 */
	public MicroHostSwap.Lifted lift() {
		if (level == null || level.isClientSide()) {
			throw new IllegalStateException("lifted out of a server's level: " + worldPosition);
		}
		if (isRemoved()) {
			throw new IllegalStateException("lifted after it was removed: " + worldPosition);
		}
		return MicroHostSwap.lift(this, level);
	}

	/** A break of the whole block, by whatever it is. A swap and a lift do not come here, nor an unload. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		HostCore leaving = releaseCore();
		if (leaving != null) {
			leaving.removed();
		}
	}

	/** It entered the level: from disk it has its core already, and one just placed gets it later, with another notice. */
	void loadedInto() {
		if (core != null) {
			core.loaded();
		}
	}

	/**
	 * The event comes with an unload, with a break and with a swap. In the last two the core is no longer here, unless the
	 * block was replaced by something that skips every notice of a break; then this is no unload either.
	 */
	void unloadedFrom(ServerLevel from) {
		if (core == null || isRemoved()) {
			return;
		}
		LevelChunk chunk = from.getChunkSource().getChunkNow(worldPosition.getX() >> 4, worldPosition.getZ() >> 4);
		if (chunk == null || chunk.getBlockState(worldPosition).is(getBlockState().getBlock())) {
			core.unloaded();
		}
	}

	/**
	 * Tells the 63 blocks up to 3 steps away, this one among them, that the block changed: a wire diagonal to
	 * it connects or not by its covers. The host does it for its covers; a core, when its own rule says so.
	 */
	public void notifyAround() {
		if (level != null && !level.isClientSide()) {
			notifyAround(level, worldPosition, getBlockState().getBlock());
		}
	}

	static void notifyAround(Level level, BlockPos centre, Block source) {
		for (BlockPos pos : BlockPos.withinManhattan(centre, NOTICE_STEPS)) {
			WireWorld.of(level).tell(pos, source);
		}
	}

	private void measure() {
		SortedMap<Integer, MicroGeometry.Box> each = new TreeMap<>();
		VoxelShape all = Shapes.empty();
		for (Map.Entry<Integer, MicroPart> entry : parts.entrySet()) {
			MicroGeometry.Box box = MicroGeometry.bounds(entry.getKey(), entry.getValue().shape());
			each.put(entry.getKey(), box);
			all = Shapes.or(all, shapeOf(box));
		}
		VoxelShape solid = all;
		if (core != null) {
			for (Map.Entry<Integer, MicroGeometry.Box> entry : core.aimBoxes().entrySet()) {
				each.putIfAbsent(entry.getKey(), entry.getValue());
				all = Shapes.or(all, shapeOf(entry.getValue()));
			}
			solid = Shapes.or(solid, shapeOf(core.collisionBoxes()));
		}
		boxes = each;
		shape = all;
		collision = solid;
		fillsBlock = Block.isShapeFullBlock(collisionShape());
		renderData = null;
	}

	private static VoxelShape shapeOf(MicroGeometry.Box box) {
		return Shapes.box(box.x0(), box.y0(), box.z0(), box.x1(), box.y1(), box.z1());
	}

	static VoxelShape shapeOf(List<MicroGeometry.Box> boxes) {
		VoxelShape all = Shapes.empty();
		for (MicroGeometry.Box box : boxes) {
			all = Shapes.or(all, shapeOf(box));
		}
		return all;
	}

	/** On the server, sends the parts to the players who see the block; on the client, rebuilds its section. */
	private void redraw() {
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
		}
	}

	@Override
	public Object getRenderData() {
		if (renderData == null) {
			SortedMap<Integer, MicroPart> covers = Collections.unmodifiableSortedMap(new TreeMap<>(parts));
			renderData = core == null ? new RenderData(covers)
					: new CoreRenderData(covers, core.renderData(), faces(Cover.FULL), faces(Cover.HOLLOW));
		}
		return renderData;
	}

	/** The faces with that kind of cover, as a mask. */
	private int faces(Cover cover) {
		int mask = 0;
		for (Direction side : Direction.values()) {
			if (faceState(side).cover() == cover) {
				mask |= 1 << side.get3DDataValue();
			}
		}
		return mask;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ValueOutput.ValueOutputList list = output.childrenList(PARTS);
		parts.forEach((place, part) -> {
			ValueOutput entry = list.addChild();
			entry.putInt(PLACE, place);
			entry.putString(SHAPE, part.shape().name());
			entry.putString(MATERIAL, part.material());
		});
		if (core != null) {
			core.save(output.child(CORE));
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		Optional<ValueInput> saved = input.child(CORE);
		// A command writes over a block that is in the level.
		boolean live = level != null && !level.isClientSide() && !landing && !isRemoved();
		HostCore before = live ? core : null;
		boolean seen = level != null && level.isClientSide();
		Object drawn = seen ? getRenderData() : null;
		if (before != null && saved.isPresent()) {
			before.unloaded();
		}
		parts.clear();
		for (ValueInput entry : input.childrenListOrEmpty(PARTS)) {
			int place = entry.getIntOr(PLACE, -1);
			String text = entry.getStringOr(SHAPE, "");
			Optional<String> material = entry.getString(MATERIAL);
			Micro.Shape shape = Micro.Shape.parse(text);
			if (shape == null || material.isEmpty() || !belongs(place, shape) || parts.containsKey(place)) {
				GoodOldTimes.LOGGER.warn("Microblock at {}: skipped the saved part place={} shape={} material={}", worldPosition, place, text,
						material.orElse(""));
				continue;
			}
			parts.put(place, new MicroPart(shape, material.get()));
		}
		loadCore(saved.orElse(null));
		measure();
		// Most of what a cable or a lit wire sends changes nothing that is drawn, and a redraw builds the whole section.
		if (seen && !getRenderData().equals(drawn)) {
			redraw();
		}
		if (live) {
			relight();
			if (core != null) {
				core.loaded();
			} else if (before != null) {
				before.removed();
				notifyAround();
			}
		}
	}

	/** The core that is here reads the new state, so that what only the client keeps of it, as a movement, goes on. */
	private void loadCore(@Nullable ValueInput saved) {
		if (saved == null) {
			core = null;
			return;
		}
		if (core == null) {
			core = newCore();
			if (core == null) {
				return;
			}
			core.attach(this);
		}
		core.load(saved);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
