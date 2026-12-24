package com.goodoldtimes.client.wirelessredstone;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.wirelessredstone.MapOverlayGeometry.Corner;
import com.goodoldtimes.client.wirelessredstone.MapOverlayGeometry.Square;
import com.goodoldtimes.wirelessredstone.MapNodesPayload;
import com.goodoldtimes.wirelessredstone.MapNodesPayload.Layer;
import com.goodoldtimes.wirelessredstone.MapNodesPayload.Point;
import com.goodoldtimes.wirelessredstone.WirelessMaps;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.maps.MapId;

/** Draws the emitters over a wireless map held in first person: two turning squares for each. */
public final class MapOverlay {
	/** White all over: the render type asks for a picture, and the original draws with none. */
	private static final Identifier WHITE = GoodOldTimes.id("textures/misc/white.png");
	/** Above the drawing of the map and its marks, order 0, and the names of the marks, order 1. */
	private static final int FIRST_ORDER = 2;
	/** In front of the map (-0.01) and of its marks (from -0.02 on), for the render type looks at the depth. */
	private static final float HEIGHT = -0.2F;
	/** How much nearer the inner square is than the outer one. */
	private static final float STEP = -0.01F;

	private static List<Layer> layers = List.of();

	private MapOverlay() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(MapNodesPayload.TYPE, (payload, context) -> layers = payload.layers());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> layers = List.of()));
	}

	/**
	 * Draws the layer of the map in a hand, in the pixels of the map; called by {@code WirelessMapHandMixin}.
	 *
	 * @param held what that hand holds; anything but a wireless map has no layer
	 */
	public static void submit(ItemStack held, PoseStack poseStack, SubmitNodeCollector collector, int light) {
		ClientLevel level = Minecraft.getInstance().level;
		MapId map = held.is(WirelessMaps.WIRELESS_MAP) ? held.get(DataComponents.MAP_ID) : null;
		if (level == null || map == null) {
			return;
		}
		long time = level.getGameTime();
		for (Layer layer : layers) {
			if (!layer.map().equals(map)) {
				continue;
			}
			// One order for each square: all the outer ones come before any inner one.
			for (Square square : Square.values()) {
				collector.order(FIRST_ORDER + square.ordinal()).submitCustomGeometry(poseStack, RenderTypes.text(WHITE),
						(pose, out) -> layer.points().forEach(point -> draw(pose, out, square, point, time, light)));
			}
		}
	}

	private static void draw(PoseStack.Pose pose, VertexConsumer out, Square square, Point point, long time, int light) {
		int colour = MapOverlayGeometry.shade(square, colour(point.frequency()));
		float height = HEIGHT + STEP * square.ordinal();
		float angle = MapOverlayGeometry.spin(time, point.frequency());
		for (Corner corner : MapOverlayGeometry.corners(square, point.x(), point.z(), angle)) {
			out.addVertex(pose, corner.x(), corner.z(), height).setColor(colour).setUv(0.5F, 0.5F).setLight(light);
		}
	}

	private static int colour(int frequency) {
		return WirelessFrequencyClient.colour(frequency) == Ether.NO_COLOUR ? MapOverlayGeometry.NO_COLOUR : WirelessFrequencyClient.argb(frequency);
	}
}
