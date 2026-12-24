package com.goodoldtimes.redpower;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A block entity whose parts the screwdriver turns ({@link ScrewdriverItem};
 * {@code docs/modpack/redpower-2-chave-de-fenda.md} § Peças que giram). A part is the number of its
 * place in a microblock host, and 0 in any other block. A click asks {@link #aimedPart}, then
 * {@link #maxRotation}, on both sides, so the client must know enough to answer them; only the
 * server goes on to {@link #rotation} and {@link #rotate}.
 */
public interface Rotatable {
	/** What {@link #aimedPart} answers when the player aims at no part. */
	int NO_PART = -1;

	/** The part {@code player} aims at with the click {@code hit}; {@link #NO_PART} refuses the turn, which then costs nothing. */
	default int aimedPart(Player player, BlockHitResult hit) {
		return 0;
	}

	/**
	 * The last rotation of {@code part}, counted from 0; 0 when it does not turn, which costs nothing.
	 *
	 * @param sneaking whether the player sneaks, which may turn something else of the same part
	 */
	int maxRotation(int part, boolean sneaking);

	/** The rotation {@code part} has now, from 0 to {@link #maxRotation}. */
	int rotation(int part, boolean sneaking);

	/** Gives {@code part} the rotation {@code rotation}; the block entity saves it and tells the clients. */
	void rotate(int part, boolean sneaking, int rotation);
}
