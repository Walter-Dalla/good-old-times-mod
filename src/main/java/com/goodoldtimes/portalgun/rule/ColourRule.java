package com.goodoldtimes.portalgun.rule;

/**
 * The colours of portals, projectiles, sparks and crosshair indicators, as 0xRRGGBB. The spec is
 * the section "Cores" of {@code docs/modpack/portal-gun.md}.
 */
public final class ColourRule {
	/** Gain the original draws portals and sparks with. */
	public static final float GAIN_PORTAL = 1.7F;
	/** Gain the original draws the projectile and the crosshair indicators with. */
	public static final float GAIN_PROJECTILE = 1.8F;

	/** Left crosshair indicator of the plain gun and both indicators of a blue single gun. */
	public static final int HUD_BLUE = 0x65B7FF;
	/** Right crosshair indicator of the plain gun and both indicators of an orange single gun. */
	public static final int HUD_ORANGE = 0xF9BB54;

	private ColourRule() {
	}

	/**
	 * Colour of the portal of {@code colour} in {@code channel}.
	 *
	 * @param playerName read only for {@link PortalChannel#SELF}
	 */
	public static int rgb(PortalChannel channel, PortalColour colour, String playerName) {
		boolean blue = colour == PortalColour.BLUE;
		return switch (channel) {
			case DEF -> blue ? 0x0582FF : 0xFFB006;
			case COOP_A -> blue ? 0x53A6D0 : 0x3E03D1;
			case COOP_B -> blue ? 0xF9D660 : 0x801614;
			case SELF -> blue ? selfFirst(playerName) : selfSecond(selfFirst(playerName));
		};
	}

	/**
	 * Colour of one crosshair indicator.
	 *
	 * @param right the right indicator (orange portal); false for the left one (blue portal)
	 */
	public static int hudRgb(PortalChannel channel, GunRule.Single single, boolean right, String playerName) {
		return switch (single) {
			case BLUE -> HUD_BLUE;
			case ORANGE -> HUD_ORANGE;
			case NONE -> channel == PortalChannel.DEF
				? (right ? HUD_ORANGE : HUD_BLUE)
				: rgb(channel, right ? PortalColour.ORANGE : PortalColour.BLUE, playerName);
		};
	}

	/**
	 * The colour as the original hands it to the renderer: each channel halved, times
	 * {@code gain}, truncated to an integer and capped at 255.
	 */
	public static int tint(int rgb, float gain) {
		return channelTint(rgb >> 16 & 0xFF, gain) << 16 | channelTint(rgb >> 8 & 0xFF, gain) << 8 | channelTint(rgb & 0xFF, gain);
	}

	private static int channelTint(int value, float gain) {
		float half = 0.5F * (value / 255.0F);
		return Math.min(255, (int) (half * gain * 255.0F));
	}

	/**
	 * First colour of the porkchop gun: the first six hex digits of the name's hash (padded on the
	 * right with zeros when shorter), subtracted from white.
	 */
	private static int selfFirst(String playerName) {
		String hex = Integer.toHexString(playerName.hashCode());
		hex = hex.length() >= 6 ? hex.substring(0, 6) : (hex + "000000").substring(0, 6);
		return 0xFFFFFF - Integer.parseInt(hex, 16);
	}

	/**
	 * Second colour of the porkchop gun: each byte of the first one inverted, the three written in
	 * hex one after the other with no leading zero, and that text read back as one number. A byte
	 * below 0x10 so takes one digit and shifts the bytes before it, as in the original.
	 */
	private static int selfSecond(int first) {
		StringBuilder hex = new StringBuilder();
		for (int shift = 16; shift >= 0; shift -= 8) {
			hex.append(Integer.toHexString(255 - (first >> shift & 0xFF)));
		}
		return Integer.parseInt(hex.toString(), 16);
	}
}
