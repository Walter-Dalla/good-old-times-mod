package com.goodoldtimes.buildcraft;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.builders.Box;
import com.goodoldtimes.buildcraft.builders.MarkerLinks;
import com.goodoldtimes.buildcraft.builders.PathLinks;
import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The path mark's state: its two links and the search a click starts ({@link PathLinks}), advanced
 * {@link PathLinks#CELLS_PER_TICK} cells per server tick. Both links are saved and linked again on the
 * first tick after loading; the client gets them to draw the lines. As a land mark that never joins a
 * group, it shows the signal lines of every axis while powered (the land mark's {@code signals} tag) and
 * offers its own block as an area; the block is {@link PathMarkBlock#ACTIVE} while the search runs.
 */
public class PathMarkBlockEntity extends BlockEntity implements AreaProvider {
	/** The first and second link, saved and sent to the client; each only when taken. */
	static final String[] LINK_TAGS = { "link0", "link1" };

	private final PathLinks links;
	/** The links read from the last tag: restored on the next server tick; what the client draws. */
	private Cell @Nullable [] read;
	private boolean restored = true;
	private boolean initialized;
	private boolean powered;
	private int drawnSignals;

	public PathMarkBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftBuilders.PATH_MARK_BLOCK_ENTITY, pos, state);
		links = new PathLinks(new Cell(pos.getX(), pos.getY(), pos.getZ()));
	}

	/** The links and the search of the mark (server). */
	public PathLinks links() {
		return links;
	}

	/** The path from this mark, through the links not yet visited (server). */
	public List<Cell> path() {
		return level instanceof ServerLevel serverLevel ? links.path(new WorldPathMarks(serverLevel)) : List.of(links.self());
	}

	/** Client: the first (0) or second (1) linked mark, or null. */
	public @Nullable Cell drawnLink(int index) {
		return read == null ? null : read[index];
	}

	/** Whether redstone powers the mark (read on the server at its first tick and on neighbour changes). */
	public boolean powered() {
		return powered;
	}

	/** Client: whether the mark shows a signal line along the axis (0 x, 1 y, 2 z). */
	public boolean drawsSignal(int axis) {
		return (drawnSignals & (1 << axis)) != 0;
	}

	/** The area the mark offers: its own block, as a land mark in no group. */
	@Override
	public Box box() {
		return Box.of(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
	}

	/** A path mark is never in a land mark group: like a land mark in none, it stays. */
	@Override
	public void removeFromWorld() {
	}

	/**
	 * Reads the power on the first tick, restores the loaded links, then runs one tick of the search;
	 * the block's {@link PathMarkBlock#ACTIVE} follows whether a search runs.
	 */
	public static void serverTick(Level level, BlockPos pos, BlockState state, PathMarkBlockEntity mark) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		if (!mark.initialized) {
			mark.initialized = true;
			mark.powered = serverLevel.hasNeighborSignal(pos);
			if (mark.powered) {
				mark.sync();
			}
		}
		WorldPathMarks marks = new WorldPathMarks(serverLevel);
		if (!mark.restored) {
			mark.restored = true;
			Cell[] saved = mark.read;
			if (saved != null) {
				mark.links.restore(marks, saved[0], saved[1]);
				mark.syncWithLinks(marks);
			}
		}
		if (mark.links.searching()) {
			Cell found = mark.links.tick(marks);
			if (found != null) {
				mark.sync();
				if (marks.mark(found) instanceof PathMarkBlockEntity other) {
					other.sync();
				}
			}
		}
		mark.showSearch();
	}

	/** A click: starts a search when the mark is not fully linked and none runs. */
	public void tryConnection() {
		if (links.tryConnection()) {
			showSearch();
		}
	}

	/** Sets the block's {@link PathMarkBlock#ACTIVE} to whether the search runs, when it differs. */
	private void showSearch() {
		if (level == null) {
			return;
		}
		BlockState state = level.getBlockState(worldPosition);
		boolean searching = links.searching();
		if (state.hasProperty(PathMarkBlock.ACTIVE) && state.getValue(PathMarkBlock.ACTIVE) != searching) {
			level.setBlock(worldPosition, state.setValue(PathMarkBlock.ACTIVE, searching), Block.UPDATE_ALL);
		}
	}

	/** A neighbour changed: the power is read again; the signal lines follow it. */
	void readPower() {
		if (level == null) {
			return;
		}
		boolean now = level.hasNeighborSignal(worldPosition);
		if (now != powered) {
			powered = now;
			sync();
		}
	}

	/** The mark leaves the world: the marks it was linked to lose their link to it. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		WorldPathMarks marks = new WorldPathMarks(serverLevel);
		Cell first = links.link(0);
		Cell second = links.link(1);
		links.remove(marks);
		for (Cell cell : new Cell[] { first, second }) {
			if (cell != null && marks.mark(cell) instanceof PathMarkBlockEntity other) {
				other.sync();
			}
		}
	}

	private void syncWithLinks(WorldPathMarks marks) {
		sync();
		for (int i = 0; i < 2; i++) {
			Cell link = links.link(i);
			if (link != null && marks.mark(link) instanceof PathMarkBlockEntity other) {
				other.sync();
			}
		}
	}

	/** Saves the block entity and sends its links to the clients. */
	void sync() {
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		Cell[] cells = new Cell[2];
		for (int i = 0; i < 2; i++) {
			cells[i] = LandMarkBlockEntity.cell(input.getIntArray(LINK_TAGS[i]).orElse(null));
		}
		read = cells;
		restored = false;
		drawnSignals = input.getIntOr(LandMarkBlockEntity.SIGNALS_TAG, 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		writeLinks(output);
	}

	/** The current links; before the first tick after loading, the ones read. */
	private void writeLinks(ValueOutput output) {
		for (int i = 0; i < 2; i++) {
			Cell link = restored || read == null ? links.link(i) : read[i];
			if (link != null) {
				output.putIntArray(LINK_TAGS[i], LandMarkBlockEntity.values(link));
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
			writeLinks(output);
			// every axis is free: a path mark never joins a land mark group
			output.putInt(LandMarkBlockEntity.SIGNALS_TAG, powered ? (1 << MarkerLinks.AXES) - 1 : 0);
			return output.buildResult();
		}
	}

	/** The path marks of a server level. */
	static final class WorldPathMarks implements PathLinks.PathMarks {
		private final ServerLevel level;

		WorldPathMarks(ServerLevel level) {
			this.level = level;
		}

		@Nullable BlockEntity mark(Cell cell) {
			return level.getBlockEntity(LandMarkBlockEntity.pos(cell));
		}

		@Override
		public @Nullable PathLinks at(Cell cell) {
			return mark(cell) instanceof PathMarkBlockEntity other ? other.links : null;
		}
	}
}
