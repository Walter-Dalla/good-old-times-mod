package com.goodoldtimes.musicbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;

import org.junit.jupiter.api.Test;

/** The redstone edge and the list wrapping of {@link MusicBoxRule} (storage-music-6). */
class MusicBoxRuleTest {
	@Test
	void risingEdgePlaysAndPowers() {
		assertEquals(new MusicBoxRule.Step(true, true), MusicBoxRule.step(false, true));
	}

	@Test
	void heldSignalDoesNotPlayAgain() {
		assertEquals(new MusicBoxRule.Step(true, false), MusicBoxRule.step(true, true));
	}

	@Test
	void lostSignalUnpowersWithoutPlaying() {
		assertEquals(new MusicBoxRule.Step(false, false), MusicBoxRule.step(true, false));
	}

	@Test
	void noSignalStaysIdle() {
		assertEquals(new MusicBoxRule.Step(false, false), MusicBoxRule.step(false, false));
	}

	@Test
	void newBoxHasNoSongAndIsNotPowered() {
		assertEquals("", MusicBoxRule.NO_SONG);
		assertFalse(MusicBoxRule.START_POWERED);
	}

	@Test
	void previousWrapsBelowTheFirst() {
		assertEquals(2, MusicBoxRule.previous(0, 3));
		assertEquals(0, MusicBoxRule.previous(1, 3));
	}

	@Test
	void nextWrapsPastTheLast() {
		assertEquals(0, MusicBoxRule.next(2, 3));
		assertEquals(2, MusicBoxRule.next(1, 3));
	}

	@Test
	void emptyListKeepsTheIndex() {
		assertEquals(0, MusicBoxRule.previous(0, 0));
		assertEquals(0, MusicBoxRule.next(0, 0));
		assertEquals(4, MusicBoxRule.next(4, 0));
	}

	@Test
	void indexOfFindsTheSongOrGivesZero() {
		List<String> ids = List.of("minecraft:11", "minecraft:cat", "minecraft:wait");
		assertEquals(1, MusicBoxRule.indexOf(ids, "minecraft:cat"));
		assertEquals(0, MusicBoxRule.indexOf(ids, "minecraft:nope"));
		assertEquals(0, MusicBoxRule.indexOf(ids, ""));
		assertEquals(0, MusicBoxRule.indexOf(List.of(), "minecraft:cat"));
	}
}
