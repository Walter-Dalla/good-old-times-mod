package com.goodoldtimes.buildcraft;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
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
 * first tick after loading; the client gets them to draw the lines.
 */
public class PathMarkBlockEntity extends BlockEntity {
	/** The first and second link, saved and sent to the client; each only when taken. */
	static final String[] LINK_TAGS = { "link0", "link1" };

	private final PathLinks links;
	/** The links read from the last tag: restored on the next server tick; what the client draws. */
	private Cell @Nullable [] read;
	private boolean restored = true;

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

	/** Restores the loaded links, then runs one tick of the search. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, PathMarkBlockEntity mark) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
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
	}

	/** A click: starts a search when the mark is not fully linked and none runs. */
	public void tryConnection() {
		links.tryConnection();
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
