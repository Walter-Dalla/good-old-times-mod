package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntPredicate;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.builders.Box;
import com.goodoldtimes.buildcraft.builders.MarkerLinks;
import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The land mark's state: the group it holds ({@link MarkerLinks}, shared by every mark of the
 * group) and whether redstone powers it. Only the origin saves the group; it links its axis marks
 * again on its first tick after loading. The client gets the box (from the origin) and the axes that
 * show a signal line.
 */
public class LandMarkBlockEntity extends BlockEntity implements AreaProvider, LandMarkBlock.PoweredMark {
	/** The origin's own position: present only in the tag of a group's origin. */
	static final String ORIGIN_TAG = "origin";
	/** The axis marks of the origin's group, x, y and z; each only when the axis has a mark. */
	static final String[] AXIS_TAGS = { "axisX", "axisY", "axisZ" };
	/** Client: the group's box, sent by the origin only. */
	static final String BOX_TAG = "box";
	/** Client: one bit per axis (1 x, 2 y, 4 z) that shows a signal line. */
	static final String SIGNALS_TAG = "signals";

	private MarkerLinks group = new MarkerLinks();
	private final Signals signals = new Signals();
	/** Set after loading an origin: its saved axis marks (null where none), linked on the first tick. */
	private Cell @Nullable [] savedAxes;
	private boolean initialized;
	private @Nullable Box drawnBox;

	public LandMarkBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftBuilders.LAND_MARK_BLOCK_ENTITY, pos, state);
	}

	/** The mark's cell. */
	public Cell cell() {
		return new Cell(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
	}

	/** The group the mark holds; an empty one when the mark is in no group. */
	public MarkerLinks group() {
		return group;
	}

	/** Whether redstone powers the mark (read on the server at its first tick and on neighbour changes). */
	public boolean powered() {
		return signals.powered();
	}

	/** The area the mark offers: its group's box, or its own block when it is in no group. */
	@Override
	public Box box() {
		return group.isSet() ? group.box() : Box.of(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
	}

	/**
	 * Every mark of the group, the axis marks first and the origin last, is taken out of the world
	 * and dropped as a land mark item, once each. A mark in no group stays.
	 */
	@Override
	public void removeFromWorld() {
		if (level == null || !group.isSet()) {
			return;
		}
		List<Cell> cells = new ArrayList<>();
		for (int n = 0; n < MarkerLinks.AXES; n++) {
			if (group.hasAxis(n)) {
				cells.add(group.axis(n));
			}
		}
		cells.add(group.origin());
		for (Cell cell : cells) {
			BlockPos pos = pos(cell);
			if (level.getBlockState(pos).is(BuildCraftBuilders.LAND_MARK)) {
				level.removeBlock(pos, false);
				Block.popResource(level, pos, new ItemStack(BuildCraftBuilders.LAND_MARK_ITEM));
			}
		}
	}

	/** Client: the box drawn around the group, held by its origin only; null for other marks. */
	public @Nullable Box drawnBox() {
		return drawnBox;
	}

	/** Client: whether the mark shows a signal line along the axis (0 x, 1 y, 2 z). */
	public boolean drawsSignal(int axis) {
		return signals.draws(axis);
	}

	/** First tick: reads the power and, for a loaded origin, links its saved axis marks again. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, LandMarkBlockEntity mark) {
		if (mark.initialized || !(level instanceof ServerLevel serverLevel)) {
			return;
		}
		mark.initialized = true;
		mark.signals.read(serverLevel, pos);
		WorldMarks marks = new WorldMarks(serverLevel);
		if (mark.savedAxes != null) {
			Cell[] axes = mark.savedAxes;
			mark.savedAxes = null;
			MarkerLinks.relink(marks, mark.cell(), axes);
		}
		marks.touched.add(mark.cell());
		marks.syncGroupOf(mark.cell());
	}

	/** A click: looks for partners on the three axes and updates every mark whose state changed. */
	public void tryConnection() {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		WorldMarks marks = new WorldMarks(serverLevel);
		MarkerLinks.tryConnection(marks, cell());
		marks.touched.add(cell());
		marks.syncGroupOf(cell());
	}

	/** A neighbour changed: the power is read again; the signal lines follow it. */
	@Override
	public void readPower() {
		if (level != null && signals.read(level, worldPosition)) {
			sync();
		}
	}

	/** The mark leaves the world: its group dissolves and the marks freed redraw their lines. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		WorldMarks marks = new WorldMarks(serverLevel);
		// the block is already gone from the level: the mark answers for its own cell
		marks.leaving = this;
		List<Cell> freed = MarkerLinks.destroy(marks, cell());
		group = new MarkerLinks();
		for (Cell cell : freed) {
			if (marks.at(cell) instanceof LandMarkBlockEntity mark) {
				mark.sync();
			}
		}
	}

	/** Saves the block entity and sends its drawn state to the clients. */
	void sync() {
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		if (input.getIntArray(ORIGIN_TAG).isPresent()) {
			Cell[] axes = new Cell[MarkerLinks.AXES];
			for (int n = 0; n < MarkerLinks.AXES; n++) {
				axes[n] = cell(input.getIntArray(AXIS_TAGS[n]).orElse(null));
			}
			savedAxes = axes;
		}
		drawnBox = input.getIntArray(BOX_TAG).filter(v -> v.length == 6).map(v -> new Box(v[0], v[1], v[2], v[3], v[4], v[5]))
				.orElse(null);
		signals.load(input);
	}

	/** Only the origin saves: its position and each axis mark its group has. */
	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		Cell self = cell();
		if (group.savesAt(self)) {
			output.putIntArray(ORIGIN_TAG, values(self));
			for (int n = 0; n < MarkerLinks.AXES; n++) {
				if (group.hasAxis(n)) {
					output.putIntArray(AXIS_TAGS[n], values(group.axis(n)));
				}
			}
		} else if (savedAxes != null) {
			// loaded but not ticked yet: the saved group is kept as it was read
			output.putIntArray(ORIGIN_TAG, values(self));
			for (int n = 0; n < MarkerLinks.AXES; n++) {
				if (savedAxes[n] != null) {
					output.putIntArray(AXIS_TAGS[n], values(savedAxes[n]));
				}
			}
		}
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			if (group.savesAt(cell())) {
				Box box = group.box();
				output.putIntArray(BOX_TAG, new int[] { box.xMin(), box.yMin(), box.zMin(), box.xMax(), box.yMax(), box.zMax() });
			}
			signals.write(output, group::showsSignal);
			return output.buildResult();
		}
	}

	/**
	 * The redstone power of a mark and the signal lines it shows, shared by the land mark and the path
	 * mark: the server reads the power, and the update tag carries one bit per axis (1 x, 2 y, 4 z)
	 * that shows a line, set while powered on each axis the mark leaves free.
	 */
	static final class Signals {
		private boolean powered;
		/** Client: the bits read from the update tag. */
		private int drawn;

		boolean powered() {
			return powered;
		}

		/** Reads the power at {@code pos}; whether it changed. */
		boolean read(Level level, BlockPos pos) {
			boolean now = level.hasNeighborSignal(pos);
			if (now == powered) {
				return false;
			}
			powered = now;
			return true;
		}

		/** Client: whether a line shows along the axis (0 x, 1 y, 2 z). */
		boolean draws(int axis) {
			return (drawn & (1 << axis)) != 0;
		}

		void load(ValueInput input) {
			drawn = input.getIntOr(SIGNALS_TAG, 0);
		}

		/** Writes the axes that show a line: powered, and free for the mark. */
		void write(ValueOutput output, IntPredicate free) {
			int bits = 0;
			for (int n = 0; n < MarkerLinks.AXES; n++) {
				if (powered && free.test(n)) {
					bits |= 1 << n;
				}
			}
			output.putInt(SIGNALS_TAG, bits);
		}
	}

	static int[] values(Cell cell) {
		return new int[] { cell.x(), cell.y(), cell.z() };
	}

	static @Nullable Cell cell(int @Nullable [] values) {
		return values == null || values.length != 3 ? null : new Cell(values[0], values[1], values[2]);
	}

	static BlockPos pos(Cell cell) {
		return new BlockPos(cell.x(), cell.y(), cell.z());
	}

	/** The land marks of a server level, remembering every mark whose group was set. */
	static final class WorldMarks implements MarkerLinks.Marks {
		private final ServerLevel level;
		final Set<Cell> touched = new LinkedHashSet<>();
		/** A mark being removed, which answers for its cell. */
		@Nullable LandMarkBlockEntity leaving;

		WorldMarks(ServerLevel level) {
			this.level = level;
		}

		@Nullable BlockEntity at(Cell cell) {
			if (leaving != null && leaving.cell().equals(cell)) {
				return leaving;
			}
			return level.getBlockEntity(pos(cell));
		}

		@Override
		public boolean isMark(Cell cell) {
			return at(cell) instanceof LandMarkBlockEntity;
		}

		@Override
		public MarkerLinks group(Cell cell) {
			return at(cell) instanceof LandMarkBlockEntity mark ? mark.group : new MarkerLinks();
		}

		@Override
		public void setGroup(Cell cell, MarkerLinks group) {
			if (at(cell) instanceof LandMarkBlockEntity mark) {
				mark.group = group;
				touched.add(cell);
			}
		}

		/** Updates every mark touched and every member of the group of the mark at {@code cell}. */
		void syncGroupOf(Cell cell) {
			Set<Cell> cells = new LinkedHashSet<>(touched);
			MarkerLinks group = group(cell);
			if (group.isSet()) {
				cells.add(group.origin());
				for (int n = 0; n < MarkerLinks.AXES; n++) {
					if (group.hasAxis(n)) {
						cells.add(group.axis(n));
					}
				}
			}
			for (Cell each : cells) {
				if (at(each) instanceof LandMarkBlockEntity mark) {
					mark.sync();
				}
			}
		}
	}
}
