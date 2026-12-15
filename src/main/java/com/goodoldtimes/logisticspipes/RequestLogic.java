package com.goodoldtimes.logisticspipes;

import com.goodoldtimes.logisticspipes.logic.StatsHistory;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;

/**
 * The request pipe: the wrench opens the order screen, and every {@link StatsHistory#PERIOD} ticks
 * it notes what the network offers. The notes are not saved.
 */
public class RequestLogic extends PipeLogic {
	private final StatsHistory<ItemKey> history = new StatsHistory<>();

	public RequestLogic(PipeHost host) {
		super(host);
	}

	/** What the network offered at each sample since the pipe was placed or loaded. */
	StatsHistory<ItemKey> history() {
		return history;
	}

	@Override
	public void tick() {
		if (host.level().getGameTime() % StatsHistory.PERIOD == 0) {
			history.sample(RequestService.available(host.level(), host.routerId()).stock());
		}
	}

	@Override
	public InteractionResult wrenched(Player player) {
		if (player instanceof ServerPlayer serverPlayer) {
			OrderPayloads.open(serverPlayer, host.pos(), true);
		}
		return InteractionResult.SUCCESS;
	}
}
