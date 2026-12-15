package com.goodoldtimes.musicbox;

import java.util.List;

/**
 * The music box's rules, with no game class ({@code docs/modpack/musicbox.md} § Redstone and § Tela):
 * the redstone edge that plays the song, and the wrapping of the song list on the screen. A new box
 * starts with no song ({@link #NO_SONG}) and not powered.
 */
public final class MusicBoxRule {
	/** The song of a new box: none. */
	public static final String NO_SONG = "";
	/** The powered flag of a new box. */
	public static final boolean START_POWERED = false;

	/** The powered flag after a tick, and whether the tick plays the song. */
	public record Step(boolean powered, boolean play) {
	}

	private MusicBoxRule() {
	}

	/**
	 * One tick: a powered box with no signal is no longer powered; then a box not powered that
	 * receives a signal plays and becomes powered. Only the rising edge plays.
	 */
	public static Step step(boolean powered, boolean signal) {
		boolean now = powered;
		if (now && !signal) {
			now = false;
		}
		boolean play = false;
		if (!now && signal) {
			play = true;
			now = true;
		}
		return new Step(now, play);
	}

	/** The song before {@code index}; below the first wraps to the last. {@code index} unchanged when the list is empty. */
	public static int previous(int index, int size) {
		if (size == 0) {
			return index;
		}
		int before = index - 1;
		return before < 0 ? size - 1 : before;
	}

	/** The song after {@code index}; past the last wraps to the first. {@code index} unchanged when the list is empty. */
	public static int next(int index, int size) {
		if (size == 0) {
			return index;
		}
		int after = index + 1;
		return after >= size ? 0 : after;
	}

	/** Position of {@code song} in {@code ids}; 0 when it is not there. */
	public static int indexOf(List<String> ids, String song) {
		int index = ids.indexOf(song);
		return index < 0 ? 0 : index;
	}
}
