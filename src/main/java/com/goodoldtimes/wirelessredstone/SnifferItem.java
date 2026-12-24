package com.goodoldtimes.wirelessredstone;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * A sniffer: using it opens the screen that shows which frequencies are on ({@link SnifferPayloads}).
 * The private one differs only in the title and the tips of that screen.
 */
public final class SnifferItem extends Item {
	private final boolean isPrivate;

	SnifferItem(Properties properties, boolean isPrivate) {
		super(properties);
		this.isPrivate = isPrivate;
	}

	/** The arm does not swing, as in 1.2.5. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer user) {
			SnifferPayloads.open(user, isPrivate);
		}
		return InteractionResult.CONSUME;
	}
}
