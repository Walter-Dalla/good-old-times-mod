package com.goodoldtimes.buildcraft.builders;

import com.goodoldtimes.buildcraft.builders.BlueprintBuild.Mode;
import com.goodoldtimes.buildcraft.builders.BlueprintBuild.Slot;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * The builder's robot, free of any game class: a queue of actions done one at a time at a pace
 * that quickens as the queue fills. What an action does to the world is the caller's.
 *
 * <p>The builder queues a slot while the queue holds fewer than {@link #MAX_QUEUED}. Every tick
 * with a queued action, the wait runs: at 0 it is loaded with {@link #MAX_QUEUED} minus the queue
 * size plus {@link #WAIT_EXTRA}, otherwise it goes down by one; then, when it is 0, the head slot
 * is carried out. The end of a blueprint (its post-processing) runs as soon as it is at the head,
 * whatever the wait.
 *
 * @param <C> the cell type of the blueprint
 */
public final class BuildRobot<C> {
	/** The longest the queue gets before the builder stops handing out slots. */
	public static final int MAX_QUEUED = 20;
	/** Added to the free room of the queue to make the next wait. */
	public static final int WAIT_EXTRA = 2;

	/** What the robot's actions do to the world. */
	public interface Hands<C> {
		/** Whether the world cell already holds what the slot asks for. */
		boolean valid(Slot<C> slot);

		/** Empties the cell. */
		void clear(Slot<C> slot);

		/** Empties the cell, then uses the slot's item on the top of the block below (template mode). */
		void useItem(Slot<C> slot);

		/** Builds the slot's cell (blueprint mode; an air cell empties the world cell). */
		void build(Slot<C> slot);

		/** Runs the post-processing of a finished build. */
		void postProcess(BlueprintBuild<C> build);
	}

	/** A queued slot, or the end of a build (slot null). */
	private record Action<C>(Slot<C> slot, BlueprintBuild<C> build) {
	}

	private final Deque<Action<C>> queue = new ArrayDeque<>();
	private int wait;

	/** Queues a slot handed out by the build; a null slot (nothing handed out) is ignored. */
	public void schedule(Slot<C> slot) {
		if (slot != null) {
			queue.add(new Action<>(slot, null));
		}
	}

	/** Queues the end of a build: its post-processing runs when it reaches the head. */
	public void markEndOfBlueprint(BlueprintBuild<C> build) {
		queue.add(new Action<>(null, build));
	}

	/** Whether the builder may hand out another slot. */
	public boolean readyToBuild() {
		return queue.size() < MAX_QUEUED;
	}

	/** Whether the queue is empty. */
	public boolean done() {
		return queue.isEmpty();
	}

	/** Actions in the queue (the beam's strength follows it). */
	public int queued() {
		return queue.size();
	}

	/** Ticks left before the head slot is carried out. */
	public int waitTicks() {
		return wait;
	}

	/** The slot the robot is working on (where its beam points), or null. */
	public Slot<C> target() {
		Action<C> head = queue.peekFirst();
		return head == null ? null : head.slot();
	}

	/**
	 * One tick: the wait runs, then the head action is carried out when it may. A slot to clear
	 * empties its cell only if the cell is not valid by then; a slot with an item uses it; any
	 * other slot builds its cell.
	 */
	public void tick(Hands<C> hands) {
		if (!queue.isEmpty()) {
			if (wait == 0) {
				wait = MAX_QUEUED - queue.size() + WAIT_EXTRA;
			} else {
				wait--;
			}
		}
		Action<C> head = queue.peekFirst();
		if (head == null) {
			return;
		}
		if (head.slot() == null) {
			queue.removeFirst();
			hands.postProcess(head.build());
			return;
		}
		if (wait > 0) {
			return;
		}
		queue.removeFirst();
		Slot<C> slot = head.slot();
		if (slot.mode() == Mode.CLEAR_IF_INVALID) {
			if (!hands.valid(slot)) {
				hands.clear(slot);
			}
		} else if (slot.stackToUse() != null) {
			hands.useItem(slot);
		} else {
			hands.build(slot);
		}
	}
}
