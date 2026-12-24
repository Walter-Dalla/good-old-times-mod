package com.goodoldtimes.client.wirelessredstone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.client.wirelessredstone.RemoteGesture.View;

import org.junit.jupiter.api.Test;

/** When the client tells the server of a release of the remote, and which clicks in the frequency screen are a press. */
class RemoteGestureTest {
	private static final boolean DOWN = true;
	private static final boolean UP = false;
	private static final boolean LIT = true;
	private static final boolean DARK = false;

	private static RemoteGesture held(View view) {
		return RemoteGesture.IDLE.tick(view, DOWN, true, LIT);
	}

	@Test
	void theReleaseIsToldOnce() {
		RemoteGesture gesture = held(View.WORLD);
		assertFalse(gesture.tellsRelease());
		gesture = gesture.tick(View.WORLD, UP, true, LIT);
		assertTrue(gesture.tellsRelease());
		// Still lit until the server answers.
		gesture = gesture.tick(View.WORLD, UP, true, LIT);
		assertFalse(gesture.tellsRelease());
		assertFalse(gesture.tick(View.WORLD, UP, true, DARK).tellsRelease());
	}

	/** The server may not have answered the press yet. */
	@Test
	void theReleaseIsToldOfARemoteThatIsNotLitYet() {
		assertTrue(RemoteGesture.IDLE.tick(View.WORLD, DOWN, true, DARK).tick(View.WORLD, UP, true, DARK).tellsRelease());
	}

	@Test
	void withoutARemoteNothingIsTold() {
		assertFalse(RemoteGesture.IDLE.tick(View.WORLD, DOWN, false, DARK).tick(View.WORLD, UP, false, DARK).tellsRelease());
	}

	@Test
	void anotherScreenIsAReleaseWithTheButtonDown() {
		RemoteGesture gesture = held(View.WORLD).tick(View.OTHER_SCREEN, DOWN, true, LIT);
		assertTrue(gesture.tellsRelease());
		assertFalse(gesture.tick(View.OTHER_SCREEN, DOWN, true, LIT).tellsRelease());
	}

	@Test
	void closingTheFrequencyScreenWithTheButtonDownKeepsItOn() {
		RemoteGesture gesture = held(View.FREQUENCY_SCREEN).tick(View.WORLD, DOWN, true, LIT);
		assertFalse(gesture.tellsRelease());
		assertTrue(gesture.tick(View.WORLD, UP, true, LIT).tellsRelease());
	}

	@Test
	void aReleaseInTheFrequencyScreenIsTold() {
		assertTrue(held(View.FREQUENCY_SCREEN).tick(View.FREQUENCY_SCREEN, UP, true, LIT).tellsRelease());
	}

	/** The press and the release fell between two ticks, or the first message met a server that had not turned it on. */
	@Test
	void aRemoteLitWithNothingHoldingItIsToldAndToldAgain() {
		RemoteGesture gesture = RemoteGesture.IDLE.tick(View.WORLD, UP, true, LIT);
		assertTrue(gesture.tellsRelease());
		int ticks = 0;
		do {
			gesture = gesture.tick(View.WORLD, UP, true, LIT);
			ticks++;
		} while (!gesture.tellsRelease() && ticks < 100);
		assertEquals(RemoteGesture.TELL_AGAIN, ticks);
	}

	/** With the use toggled, the finger leaves the button and the remote stays on; the next press turns it off at once. */
	@Test
	void aToggledUseHoldsUntilTheNextPress() {
		assertTrue(RemoteGesture.isHeld(View.WORLD, true, true, UP, UP), "let go after the first press");
		assertFalse(RemoteGesture.isHeld(View.WORLD, true, false, DOWN, DOWN), "the second press");
		assertFalse(RemoteGesture.isHeld(View.FREQUENCY_SCREEN, true, true, UP, UP), "the screen asks the button");
	}

	@Test
	void theRightButtonHoldsOnlyInTheFrequencyScreen() {
		assertTrue(RemoteGesture.isHeld(View.FREQUENCY_SCREEN, false, false, UP, DOWN));
		assertFalse(RemoteGesture.isHeld(View.WORLD, false, true, UP, DOWN));
		assertTrue(RemoteGesture.isHeld(View.WORLD, false, false, DOWN, UP));
	}

	@Test
	void theClickThatOpenedTheScreenIsNoPress() {
		assertFalse(RemoteGesture.IDLE.pressesInScreen(false, false));
		RemoteGesture open = RemoteGesture.IDLE.tick(View.FREQUENCY_SCREEN, UP, true, DARK);
		assertTrue(open.pressesInScreen(false, false));
		assertFalse(open.pressesInScreen(true, false), "already on");
		assertFalse(open.pressesInScreen(false, true), "sneaking");
		assertFalse(open.tick(View.WORLD, UP, true, DARK).pressesInScreen(false, false), "the screen closed");
	}
}
