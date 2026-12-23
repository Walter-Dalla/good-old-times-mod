package com.goodoldtimes.buildcraft.factory;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import java.util.ArrayDeque;
import java.util.List;

/**
 * The quarry's first phase, free of any game class: empties its box and stands the frame on its
 * edges, one action at a time through a queue of at most {@link #MAX_QUEUED}.
 *
 * <p>Two lists of the box's cells are walked once each. The clear list goes from the top layer
 * down, x then z inside a layer, and takes every cell whose block is wrong for the plan (a frame
 * cell that holds no frame, any other cell that is not air) unless the block is
 * {@link DigKind#SOFT}. The build list then goes from the bottom layer up, in the same x then z
 * order: a frame cell without the frame gets one, and any other cell that is not air is emptied
 * (this is where the soft blocks the clear list passed over go). A block that comes back after its
 * cell was walked stays.
 *
 * <p>Each working tick of the owner's store costs exactly {@link #ACTION_ENERGY} MJ; then, when
 * the queue has room, the next cell that needs work joins it (cells that need none are passed in
 * the same call, for free). Every tick, the queue's wait runs and the first action is done when it
 * runs out.
 */
public final class QuarryFrameBuild {
	/** MJ every working tick of the frame phase takes. */
	public static final int ACTION_ENERGY = 25;
	/** The longest the queue gets. */
	public static final int MAX_QUEUED = 20;
	/** Added to the free room of the queue to make the next wait. */
	public static final int WAIT_EXTRA = 2;

	/** What the world says about a cell. */
	public interface Cells {
		DigKind kind(int x, int y, int z);

		/** Whether the cell holds the frame block. */
		boolean isFrame(int x, int y, int z);

		/** Whether the cell holds nothing. */
		boolean isAir(int x, int y, int z);
	}

	public enum Kind {
		/** Remove the block, with no drops. */
		CLEAR,
		/** Put the frame block. */
		PLACE_FRAME,
		/** Remove the block, with no drops (a cell the plan wants empty). */
		EMPTY
	}

	/** One queued action on one cell. */
	public record Action(Kind kind, int x, int y, int z) {
	}

	private final QuarryArea box;
	private final int cellCount;
	private final ArrayDeque<Action> queue = new ArrayDeque<>();
	private int clearIndex;
	private int buildIndex;
	private int wait;

	/** A new build, nothing walked yet. */
	public QuarryFrameBuild(QuarryArea box) {
		this(box, 0, 0, List.of(), 0);
	}

	/**
	 * A build loaded from a save.
	 *
	 * @param clearIndex cells of the clear list already walked
	 * @param buildIndex cells of the build list already walked
	 * @param queued     the queue, first action first
	 */
	public QuarryFrameBuild(QuarryArea box, int clearIndex, int buildIndex, List<Action> queued, int wait) {
		this.box = box;
		this.cellCount = box.sizeX() * box.sizeY() * box.sizeZ();
		this.clearIndex = Math.max(0, Math.min(clearIndex, cellCount));
		this.buildIndex = Math.max(0, Math.min(buildIndex, cellCount));
		this.queue.addAll(queued);
		this.wait = wait;
	}

	/**
	 * The work of one working tick: takes {@link #ACTION_ENERGY} MJ, or does nothing when the
	 * store cannot give them; then queues the next cell that needs work when the queue has room.
	 * Once both lists are walked it takes nothing.
	 *
	 * @return whether the energy was taken
	 */
	public boolean work(MjBuffer store, Cells cells) {
		if (listsWalked()) {
			return false;
		}
		if (store.use(ACTION_ENERGY, ACTION_ENERGY, true) != ACTION_ENERGY) {
			return false;
		}
		if (queue.size() < MAX_QUEUED) {
			Action next = clearIndex < cellCount ? nextClear(cells) : nextBuild(cells);
			if (next != null) {
				queue.add(next);
			}
		}
		return true;
	}

	/**
	 * The queue's tick, run on every game tick after the work: the wait runs and, when it runs
	 * out, the first action leaves the queue. A clearing whose block became right meanwhile is
	 * dropped.
	 *
	 * @return the action to carry out now, or null
	 */
	public Action tick(Cells cells) {
		if (queue.isEmpty()) {
			return null;
		}
		if (wait == 0) {
			wait = MAX_QUEUED - queue.size() + WAIT_EXTRA;
		} else {
			wait--;
		}
		if (wait > 0) {
			return null;
		}
		Action action = queue.poll();
		if (action.kind() == Kind.CLEAR && !isWrong(cells, action.x(), action.y(), action.z())) {
			return null;
		}
		return action;
	}

	/** Whether any frame cell of {@code box} holds no frame block. */
	public static boolean pieceMissing(QuarryArea box, Cells cells) {
		return box.frameCells().stream().anyMatch(cell -> !cells.isFrame(cell.x(), cell.y(), cell.z()));
	}

	/** Whether both lists are walked and the queue is empty. */
	public boolean done() {
		return listsWalked() && queue.isEmpty();
	}

	private boolean listsWalked() {
		return clearIndex >= cellCount && buildIndex >= cellCount;
	}

	private Action nextClear(Cells cells) {
		int layer = box.sizeX() * box.sizeZ();
		while (clearIndex < cellCount) {
			int i = clearIndex++;
			int y = box.yMax() - i / layer;
			int x = box.xMin() + (i % layer) / box.sizeZ();
			int z = box.zMin() + i % box.sizeZ();
			if (isWrong(cells, x, y, z) && cells.kind(x, y, z) != DigKind.SOFT) {
				return new Action(Kind.CLEAR, x, y, z);
			}
		}
		return null;
	}

	private Action nextBuild(Cells cells) {
		int layer = box.sizeX() * box.sizeZ();
		while (buildIndex < cellCount) {
			int i = buildIndex++;
			int y = box.yMin() + i / layer;
			int x = box.xMin() + (i % layer) / box.sizeZ();
			int z = box.zMin() + i % box.sizeZ();
			if (box.isFrame(x, y, z)) {
				if (!cells.isFrame(x, y, z)) {
					return new Action(Kind.PLACE_FRAME, x, y, z);
				}
			} else if (!cells.isAir(x, y, z)) {
				return new Action(Kind.EMPTY, x, y, z);
			}
		}
		return null;
	}

	private boolean isWrong(Cells cells, int x, int y, int z) {
		return box.isFrame(x, y, z) ? !cells.isFrame(x, y, z) : !cells.isAir(x, y, z);
	}

	public QuarryArea box() {
		return box;
	}

	/** Cells of the clear list already walked, for saving. */
	public int clearIndex() {
		return clearIndex;
	}

	/** Cells of the build list already walked, for saving. */
	public int buildIndex() {
		return buildIndex;
	}

	/** The queue, first action first, for saving. */
	public List<Action> queued() {
		return List.copyOf(queue);
	}

	/** The action the queue will carry out next, or null. */
	public Action head() {
		return queue.peek();
	}

	/** Ticks left before the next action, for saving. */
	public int waitTicks() {
		return wait;
	}
}
