package com.goodoldtimes.client.wirelessredstone;

/**
 * When the client tells the server that the remote's button was let go, and when a click in the
 * frequency screen is a press of it, free of any game class. The spec is the section "Controle remoto
 * e triangulador" of {@code docs/modpack/wireless-redstone.md}.
 *
 * @param isHeld whether in the last tick the button was down where it keeps a remote on
 * @param ticksInScreen how many ticks a screen has been open
 * @param ticksSinceTold ticks since the server was last told, up to {@link #TELL_AGAIN}
 * @param tellsRelease whether the server is to be told in this tick
 */
record RemoteGesture(boolean isHeld, int ticksInScreen, int ticksSinceTold, boolean tellsRelease) {
	/** Ticks a remote may still show as on after the release was told: the answer takes a while to come. */
	static final int TELL_AGAIN = 10;
	static final RemoteGesture IDLE = new RemoteGesture(false, 0, TELL_AGAIN, false);

	/** What the player has before it. */
	enum View {
		WORLD, FREQUENCY_SCREEN, OTHER_SCREEN
	}

	/**
	 * Whether the button counts as down. In the frequency screen the right button does as well, whatever
	 * the key bindings say. With the game's option to toggle the use, one press in the world holds it and
	 * the next lets go, so there the game's own state answers, and not the button.
	 *
	 * @param isToggled whether that option is on
	 * @param isUsing whether the game takes the use as held
	 * @param isButtonDown whether the button bound to the use is physically down
	 * @param isRightDown whether the right mouse button is
	 */
	static boolean isHeld(View view, boolean isToggled, boolean isUsing, boolean isButtonDown, boolean isRightDown) {
		if (view == View.FREQUENCY_SCREEN) {
			return isButtonDown || isRightDown;
		}
		return isToggled ? isUsing : isButtonDown;
	}

	/**
	 * One tick. A release is told when the button goes up, or a screen that is not the frequency one
	 * opens, with a remote in hand. It is also told of a remote that shows as on with nothing holding it:
	 * a press shorter than a tick is never seen here, but the server got it.
	 *
	 * @param isDown whether the button is down
	 * @param hasRemote whether there is a remote in one of the hands
	 * @param isLit whether one of them shows as on
	 */
	RemoteGesture tick(View view, boolean isDown, boolean hasRemote, boolean isLit) {
		int inScreen = view == View.WORLD ? 0 : ticksInScreen + 1;
		if (isDown && view != View.OTHER_SCREEN) {
			return new RemoteGesture(true, inScreen, TELL_AGAIN, false);
		}
		int since = Math.min(ticksSinceTold + 1, TELL_AGAIN);
		boolean tells = isHeld && hasRemote || isLit && since == TELL_AGAIN;
		return new RemoteGesture(false, inScreen, tells ? 0 : since, tells);
	}

	/** Whether a right click in the frequency screen turns the remote on; the click that opened the screen does not count. */
	boolean pressesInScreen(boolean isLit, boolean isSneaking) {
		return ticksInScreen > 0 && !isLit && !isSneaking;
	}
}
