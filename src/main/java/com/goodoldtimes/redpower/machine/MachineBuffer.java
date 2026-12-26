package com.goodoldtimes.redpower.machine;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Predicate;

/**
 * The stacks a machine still has to send out. While nothing was refused the whole queue leaves at
 * once; a refusal, or a stack that came back, plugs it, and then one stack leaves per cycle until
 * the queue is empty.
 *
 * @param <S> a stack
 */
public final class MachineBuffer<S> {
	/** Ticks to the next cycle while stacks still wait. */
	public static final int PLUGGED_DELAY = 10;
	/** Ticks to the next cycle after the one that emptied the queue. */
	public static final int EMPTIED_DELAY = 5;
	/** What {@link #cycle} answers when nothing was waiting: the machine may rest. */
	public static final int REST = 0;

	/** A stack that waits, with its colour: 0 for none, 1-16 for painted. */
	public record Waiting<S>(S stack, int colour) {
	}

	/** Sends one stack out and answers what is left of it, as {@link MachineOutput#send} does. It must not add to this buffer. */
	@FunctionalInterface
	public interface Sender<S> {
		S send(S stack, int colour);
	}

	private final Predicate<S> empty;
	/** The next one to leave first. */
	private final Deque<Waiting<S>> queue = new ArrayDeque<>();
	private boolean plugged;

	/** @param empty whether a stack is empty */
	public MachineBuffer(Predicate<S> empty) {
		this.empty = empty;
	}

	/** Goes on from what was saved: {@link #waiting} and {@link #plugged}. */
	public void restore(List<Waiting<S>> waiting, boolean wasPlugged) {
		queue.clear();
		queue.addAll(waiting);
		plugged = wasPlugged;
	}

	/** Queues what the machine produced; it leaves after all that waits. */
	public void add(S stack, int colour) {
		queue.addLast(new Waiting<>(stack, colour));
	}

	/** Queues the drops of one block, before all that waits; the last of the list leaves first. */
	public void addDrops(List<S> drops) {
		for (S drop : drops) {
			queue.addFirst(new Waiting<>(drop, 0));
		}
	}

	/** Takes a stack that came back by the output face: it leaves first, and the machine is plugged. */
	public void addReturned(S stack, int colour) {
		queue.addFirst(new Waiting<>(stack, colour));
		plugged = true;
	}

	/** All that waits, the next one to leave first. */
	public List<Waiting<S>> waiting() {
		return List.copyOf(queue);
	}

	/** The stacks that wait; also the weight the machine declares to a search for a place to return to. */
	public int size() {
		return queue.size();
	}

	public boolean isEmpty() {
		return queue.isEmpty();
	}

	public boolean plugged() {
		return plugged;
	}

	/**
	 * Sends out what can leave now: everything, or one stack when plugged. What a refusal leaves keeps
	 * its place. A stack still waits while it is being sent: so a machine that only takes items with
	 * nothing waiting is never the destination of its own output.
	 */
	public void drain(Sender<S> sender) {
		while (!queue.isEmpty()) {
			Waiting<S> next = queue.getFirst();
			S left = sender.send(next.stack(), next.colour());
			queue.removeFirst();
			if (!empty.test(left)) {
				queue.addFirst(new Waiting<>(left, next.colour()));
				plugged = true;
				return;
			}
			if (queue.isEmpty()) {
				plugged = false;
			}
			if (plugged) {
				return;
			}
		}
	}

	/**
	 * One cycle of the machine's clock.
	 *
	 * @return the ticks to the next cycle, or {@link #REST} when nothing was waiting
	 */
	public int cycle(Sender<S> sender) {
		if (queue.isEmpty()) {
			return REST;
		}
		drain(sender);
		return queue.isEmpty() ? EMPTIED_DELAY : PLUGGED_DELAY;
	}
}
