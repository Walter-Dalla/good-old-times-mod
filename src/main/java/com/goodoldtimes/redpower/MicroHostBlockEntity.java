package com.goodoldtimes.redpower;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.micro.MicroAim;
import com.goodoldtimes.redpower.micro.MicroGeometry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The parts of one block, by place ({@link Micro#PLACES}). Saved as the list {@code parts} of
 * {@code {place, shape, material}}: {@code docs/modpack/redpower-2-hospedeiro.md}.
 */
public class MicroHostBlockEntity extends BlockEntity {
	private static final String PARTS = "parts";
	private static final String PLACE = "place";
	private static final String SHAPE = "shape";
	private static final String MATERIAL = "material";
	private static final int NOTICE_STEPS = 3;

	private final SortedMap<Integer, MicroPart> parts = new TreeMap<>();
	/** The whole box of each part, by place. */
	private SortedMap<Integer, MicroGeometry.Box> boxes = Collections.emptySortedMap();
	private VoxelShape shape = Shapes.empty();
	private boolean fillsBlock;
	/** Made once for each change of the parts: every build of the section asks for it. */
	private @Nullable RenderData renderData;

	/** What the model draws: a copy, since the section is built on another thread. */
	public record RenderData(SortedMap<Integer, MicroPart> parts) {
	}

	public MicroHostBlockEntity(BlockPos pos, BlockState state) {
		super(RedPowerMicro.PARTS, pos, state);
	}

	/** The parts by place, in place order; a view that cannot be changed. */
	public SortedMap<Integer, MicroPart> parts() {
		return Collections.unmodifiableSortedMap(parts);
	}

	public boolean isEmpty() {
		return parts.isEmpty();
	}

	/** Whether a part of that shape fits at a place, with the parts already here. */
	public boolean canAdd(int place, Micro.Shape shape) {
		if (parts.containsKey(place) || !belongs(place, shape)) {
			return false;
		}
		Micro.@Nullable Shape[] shapes = new Micro.Shape[Micro.PLACES];
		parts.forEach((at, part) -> shapes[at] = part.shape());
		shapes[place] = shape;
		return Micro.fits(shapes, 0, false);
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

	/** Takes the part of a place out, and the block with its last part; null when there is none. */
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

	/** What stops entities: today the same as {@link #aimShape}. */
	public VoxelShape collisionShape() {
		return shape;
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
		if (parts.isEmpty() && level != null && !level.isClientSide()) {
			level.removeBlock(worldPosition, false);
		}
		notifyAround();
	}

	/**
	 * Tells the 63 blocks up to 3 steps away, this one among them, that the parts changed: a wire diagonal to
	 * the block connects or not by its covers.
	 */
	private void notifyAround() {
		if (level == null || level.isClientSide()) {
			return;
		}
		for (BlockPos pos : BlockPos.withinManhattan(worldPosition, NOTICE_STEPS)) {
			if (level.hasChunkAt(pos)) {
				level.neighborChanged(pos.immutable(), getBlockState().getBlock(), null);
			}
		}
	}

	private void measure() {
		SortedMap<Integer, MicroGeometry.Box> each = new TreeMap<>();
		VoxelShape all = Shapes.empty();
		for (Map.Entry<Integer, MicroPart> entry : parts.entrySet()) {
			MicroGeometry.Box box = MicroGeometry.bounds(entry.getKey(), entry.getValue().shape());
			each.put(entry.getKey(), box);
			all = Shapes.or(all, Shapes.box(box.x0(), box.y0(), box.z0(), box.x1(), box.y1(), box.z1()));
		}
		boxes = each;
		shape = all;
		fillsBlock = Block.isShapeFullBlock(collisionShape());
		renderData = null;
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
			renderData = new RenderData(Collections.unmodifiableSortedMap(new TreeMap<>(parts)));
		}
		return renderData;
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
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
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
		measure();
		if (level != null && level.isClientSide()) {
			redraw();
		}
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
