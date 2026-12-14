package com.goodoldtimes.portalgun.rule;

/**
 * Which pair a portal belongs to. {@link PortalChannel#SELF} has one pair per player; the other
 * three channels have one pair per dimension shared by every player, so their {@code player} is
 * empty.
 *
 * @param channel the gun's channel
 * @param player  the player's name for {@link PortalChannel#SELF}, empty otherwise; never null
 */
public record ChannelKey(PortalChannel channel, String player) {
	public ChannelKey {
		player = player == null ? "" : player;
	}

	/** The key of a shot: the player's name counts only for {@link PortalChannel#SELF}. */
	public static ChannelKey of(PortalChannel channel, String playerName) {
		return new ChannelKey(channel, channel.perPlayer() ? playerName : "");
	}
}
