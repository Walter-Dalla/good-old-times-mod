package com.goodoldtimes.client.wirelessredstone;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.wirelessredstone.BoltGeometry.Layer;
import com.goodoldtimes.client.wirelessredstone.BoltGeometry.Shown;
import com.goodoldtimes.client.wirelessredstone.BoltGeometry.Vertex;
import com.goodoldtimes.wirelessredstone.BoltServer;
import com.goodoldtimes.wirelessredstone.BoltServer.BoltPayload;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Bolt;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Point;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Segment;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the bolts in the air. Each is built again from the ends and the seed the server sent, among
 * the blocks this client has, and lives as many ticks as on the server.
 */
final class BoltRenderer {
	private static final class Flight {
		final Bolt bolt;
		int tick;

		Flight(Bolt bolt) {
			this.bolt = bolt;
		}
	}

	private static final List<Flight> FLIGHTS = new ArrayList<>();

	private BoltRenderer() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(BoltPayload.TYPE, (payload, context) -> {
			ClientLevel level = context.client().level;
			if (level != null) {
				FLIGHTS.add(new Flight(BoltServer.bolt(level, payload.from(), payload.to(), payload.seed())));
			}
		});
		ClientTickEvents.END_LEVEL_TICK.register(level -> {
			FLIGHTS.forEach(flight -> flight.tick++);
			FLIGHTS.removeIf(flight -> flight.bolt.isLastTick(flight.tick));
		});
		ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> FLIGHTS.clear());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> FLIGHTS.clear());
		LevelRenderEvents.COLLECT_SUBMITS.register(BoltRenderer::submit);
	}

	private static void submit(LevelSubmitContext context) {
		if (FLIGHTS.isEmpty()) {
			return;
		}
		Vec3 eye = context.levelState().cameraRenderState.pos;
		Point camera = new Point(eye.x, eye.y, eye.z);
		PoseStack poseStack = context.poseStack();
		for (Layer layer : Layer.values()) {
			// The ribbons turn with the camera: worked out now, not when the game draws them.
			List<Ribbon> ribbons = ribbons(layer, camera);
			context.submitNodeCollector().order(layer.ordinal()).submitCustomGeometry(poseStack, RenderTypes.beaconBeam(texture(layer), true),
					(pose, out) -> ribbons.forEach(ribbon -> draw(pose, out, ribbon)));
		}
	}

	private record Ribbon(List<Vertex> vertices, int colour) {
	}

	private static List<Ribbon> ribbons(Layer layer, Point camera) {
		List<Ribbon> ribbons = new ArrayList<>();
		for (Flight flight : FLIGHTS) {
			float alpha = BoltGeometry.alpha(layer, flight.bolt, flight.tick);
			Shown shown = BoltGeometry.shown(flight.bolt, flight.tick);
			for (Segment segment : flight.bolt.segments()) {
				if (shown.has(segment)) {
					ribbons.add(new Ribbon(BoltGeometry.ribbon(segment, camera), ARGB.white(alpha * segment.light())));
				}
			}
		}
		return ribbons;
	}

	private static Identifier texture(Layer layer) {
		return GoodOldTimes.id("textures/entity/wirelessredstone/" + (layer == Layer.GLOWSTONE ? "bolt_glowstone" : "bolt_redstone") + ".png");
	}

	private static void draw(PoseStack.Pose pose, VertexConsumer out, Ribbon ribbon) {
		for (Vertex vertex : ribbon.vertices()) {
			out.addVertex(pose, (float) vertex.x(), (float) vertex.y(), (float) vertex.z())
					.setColor(ribbon.colour())
					.setUv(vertex.u(), vertex.v())
					.setOverlay(OverlayTexture.NO_OVERLAY)
					.setLight(LightCoordsUtil.FULL_BRIGHT)
					.setNormal(pose, 0.0F, 1.0F, 0.0F);
		}
	}
}
