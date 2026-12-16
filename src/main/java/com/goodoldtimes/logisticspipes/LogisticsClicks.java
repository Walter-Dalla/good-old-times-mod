package com.goodoldtimes.logisticspipes;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;

/**
 * The clicks every logistics pipe answers alike, whatever its logic. Each does nothing until the
 * feature behind it sets its handler.
 */
public enum LogisticsClicks {
	/** Sneaking with an empty hand: shows the routes of the pipe. */
	DISPLAY,
	/** With the network monitor. */
	MONITOR,
	/** With the remote orderer. */
	ORDERER;

	/** Answers a click, on the server, on a pipe that is in the network. */
	@FunctionalInterface
	public interface Handler {
		InteractionResult clicked(ServerPlayer player, LogisticsPipeBlockEntity pipe);
	}

	private volatile Handler handler = (player, pipe) -> InteractionResult.SUCCESS;

	/** Sets what the click does; returns what it did before, for a test to put back. */
	public Handler set(Handler handler) {
		Handler before = this.handler;
		this.handler = handler;
		return before;
	}

	InteractionResult clicked(ServerPlayer player, LogisticsPipeBlockEntity pipe) {
		return handler.clicked(player, pipe);
	}
}
