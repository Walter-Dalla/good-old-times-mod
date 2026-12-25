package com.goodoldtimes.ee2.device;

/**
 * How the mind stone takes and gives back experience
 * ({@code docs/modpack/equivalent-exchange-2-dispositivos.md}, Pedra da mente). A level is worth what the game asks for it
 * now, not what it asked in 1.2.5. Pure: no game class.
 */
public final class MindStoneRule {
	/**
	 * The experience of a player and of the stone.
	 *
	 * @param progress the part of the next level the player has; below 0 at level 0, what the player owes for the points
	 *                 the stone stored without there being any
	 * @param stored   the points in the stone
	 */
	public record State(int level, float progress, long stored) {
	}

	private MindStoneRule() {
	}

	/** The points that bring a player from {@code level} to the next, as the game counts them. */
	public static int cost(int level) {
		if (level >= 30) {
			return 112 + (level - 30) * 9;
		}
		return level >= 15 ? 37 + (level - 15) * 5 : 7 + level * 2;
	}

	/**
	 * One tick of a stone that is on: one point; or, with less than a point in the bar, the whole level below. At level 0
	 * it goes on storing, and the bar goes below empty.
	 */
	public static State store(State now) {
		float point = 1.0F / cost(now.level);
		if (now.level > 0 && now.progress < point) {
			int below = now.level - 1;
			return new State(below, now.progress, now.stored + cost(below));
		}
		return new State(now.level, now.progress - point, now.stored + 1);
	}

	/** One use: the points go back one by one until the player gains a level or the stone is empty. A debt is paid first. */
	public static State giveBack(State now) {
		float point = 1.0F / cost(now.level);
		float progress = now.progress;
		long stored = now.stored;
		while (stored > 0) {
			stored--;
			progress += point;
			if (progress >= 1.0F) {
				return new State(now.level + 1, progress - 1.0F, stored);
			}
		}
		return new State(now.level, progress, stored);
	}
}
