package com.goodoldtimes.client.portalgun;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.PortalGunActions.OpenPortalsPayload;
import com.goodoldtimes.portalgun.PortalGunItem;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.ColourRule;
import com.goodoldtimes.portalgun.rule.GunRule;
import com.goodoldtimes.portalgun.rule.PortalColour;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The two crosshair indicators of the held Portal Gun ({@code docs/modpack/portal-gun.md}, section
 * Mira): the left one for the blue portal and the right one for the orange, each full while that
 * portal of the gun's pair is open, from the mask the server sends.
 */
public final class PortalGunHud {
	private static final Identifier ELEMENT = GoodOldTimes.id("portal_gun_indicators");
	private static final Identifier LEFT_FULL = texture("indicator_left_full");
	private static final Identifier LEFT_EMPTY = texture("indicator_left_empty");
	private static final Identifier RIGHT_FULL = texture("indicator_right_full");
	private static final Identifier RIGHT_EMPTY = texture("indicator_right_empty");
	/** Side of the textures, in pixels. */
	private static final int TEXTURE_SIZE = 32;
	/** Side of each indicator on the scaled screen: the original's 256 frame less 77 on each side. */
	private static final int SIZE = 102;
	/** From the corner of a 256 frame centred on the screen to the indicator's corner. */
	private static final int INSET = 78;
	private static final int FRAME = 256;

	/** The last mask received: bit 1 blue open, bit 2 orange open. */
	private static int mask;
	/**
	 * The dimension the mask was received in; another dimension reads as no portal open. The server
	 * resends only on a change of dimension, pair or mask, so a new level object of the same dimension
	 * (a trip to another dimension and back) keeps the mask.
	 */
	private static @Nullable ResourceKey<Level> maskDimension;

	private PortalGunHud() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(OpenPortalsPayload.TYPE, PortalGunHud::receive);
		HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, ELEMENT, PortalGunHud::extract);
	}

	private static Identifier texture(String name) {
		return GoodOldTimes.id("textures/gui/portalgun/" + name + ".png");
	}

	private static void receive(OpenPortalsPayload payload, ClientPlayNetworking.Context context) {
		mask = payload.mask();
		maskDimension = context.client().level == null ? null : context.client().level.dimension();
	}

	/** Whether the portal of {@code colour} of the held gun's pair is open, as last told. */
	private static boolean open(Minecraft minecraft, PortalColour colour) {
		return minecraft.level != null && minecraft.level.dimension().equals(maskDimension) && (mask & colour.bit()) != 0;
	}

	private static void extract(GuiGraphicsExtractor graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		if (player == null || minecraft.gui.screen() != null) {
			return;
		}
		ItemStack stack = player.getMainHandItem();
		if (!PortalGunHeld.isGun(stack)) {
			return;
		}
		GunRule.Single single = PortalGunItem.single(stack);
		boolean leftFull;
		boolean rightFull;
		if (single == GunRule.Single.NONE) {
			leftFull = open(minecraft, PortalColour.BLUE);
			rightFull = open(minecraft, PortalColour.ORANGE);
		} else {
			// A single gun shows the state of its own colour on both sides.
			leftFull = open(minecraft, single == GunRule.Single.BLUE ? PortalColour.BLUE : PortalColour.ORANGE);
			rightFull = leftFull;
		}
		ChannelKey key = PortalGunItem.key(stack, player);
		int x = Math.floorDiv(graphics.guiWidth() - FRAME, 2) + INSET;
		int y = Math.floorDiv(graphics.guiHeight() - FRAME, 2) + INSET;
		draw(graphics, leftFull ? LEFT_FULL : LEFT_EMPTY, x, y, key, single, false);
		draw(graphics, rightFull ? RIGHT_FULL : RIGHT_EMPTY, x, y, key, single, true);
	}

	/**
	 * One indicator in its colour at the drawing gain; opaque where the texture is, as the
	 * original's per-vertex colour replaced the 0.8 it had set before.
	 */
	private static void draw(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, ChannelKey key,
			GunRule.Single single, boolean right) {
		int rgb = ColourRule.tint(ColourRule.hudRgb(key.channel(), single, right, key.player()), ColourRule.GAIN_PROJECTILE);
		graphics.blit(GuiPipeline.TEXTURED, texture, x, y, 0.0F, 0.0F, SIZE, SIZE, TEXTURE_SIZE, TEXTURE_SIZE,
				TEXTURE_SIZE, TEXTURE_SIZE, 0xFF000000 | rgb);
	}
}
