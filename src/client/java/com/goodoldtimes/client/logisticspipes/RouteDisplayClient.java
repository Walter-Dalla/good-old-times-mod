package com.goodoldtimes.client.logisticspipes;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.logisticspipes.LogisticsDisplay.Route;
import com.goodoldtimes.logisticspipes.LogisticsDisplay.RoutesPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the ways through the network the server last told this client to show, as the original's
 * lasers: unlit beams from pipe centre to pipe centre, striped, or red for the way to a satellite.
 * <p>
 * They are drawn with the level and not by the pipe's renderer, so they stay in view when the pipe
 * they start from is off screen, while the camera is within {@link #VIEW_DISTANCE} of the box that
 * holds them all.
 */
final class RouteDisplayClient {
	private static final Identifier ROUTE = GoodOldTimes.id("textures/entity/factory/laser_stripes.png");
	private static final Identifier SATELLITE_ROUTE = GoodOldTimes.id("textures/entity/builders/laser_red.png");
	/** How far the beams are drawn, in blocks: as far as the game draws a block entity. */
	private static final double VIEW_DISTANCE = 64.0;

	/**
	 * The beams of the ways from one pipe, each a box in block units from it, and the box of the
	 * world that holds them all.
	 */
	private record Shown(BlockPos pipe, List<float[]> routes, List<float[]> satelliteRoutes, AABB box) {
	}

	private static @Nullable Shown shown;

	private RouteDisplayClient() {
	}

	/** Called from {@link LogisticsCoreClient#register()}. */
	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(RoutesPayload.TYPE, (payload, context) -> shown = shown(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> shown = null);
		LevelRenderEvents.COLLECT_SUBMITS.register(RouteDisplayClient::submit);
	}

	private static @Nullable Shown shown(RoutesPayload payload) {
		if (payload.routes().isEmpty()) {
			return null;
		}
		BlockPos pipe = payload.pipe();
		AABB box = new AABB(pipe);
		List<float[]> routes = new ArrayList<>();
		List<float[]> satelliteRoutes = new ArrayList<>();
		for (Route route : payload.routes()) {
			List<BlockPos> path = route.path();
			for (int i = 1; i < path.size(); i++) {
				(route.satellite() ? satelliteRoutes : routes).add(LogisticsOverlayGeometry.segment(offset(pipe, path.get(i - 1)), offset(pipe, path.get(i))));
				box = box.minmax(new AABB(path.get(i)));
			}
		}
		return new Shown(pipe, routes, satelliteRoutes, box);
	}

	private static int[] offset(BlockPos from, BlockPos to) {
		return new int[] {to.getX() - from.getX(), to.getY() - from.getY(), to.getZ() - from.getZ()};
	}

	private static void submit(LevelSubmitContext context) {
		Shown current = shown;
		if (current == null) {
			return;
		}
		Vec3 camera = context.levelState().cameraRenderState.pos;
		if (current.box().distanceToSqr(camera) > VIEW_DISTANCE * VIEW_DISTANCE) {
			return;
		}
		PoseStack poseStack = context.poseStack();
		poseStack.pushPose();
		poseStack.translate(current.pipe().getX() - camera.x, current.pipe().getY() - camera.y, current.pipe().getZ() - camera.z);
		submit(current.routes(), ROUTE, poseStack, context.submitNodeCollector());
		submit(current.satelliteRoutes(), SATELLITE_ROUTE, poseStack, context.submitNodeCollector());
		poseStack.popPose();
	}

	private static void submit(List<float[]> beams, Identifier texture, PoseStack poseStack, SubmitNodeCollector collector) {
		if (!beams.isEmpty()) {
			collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture), (pose, out) -> beams.forEach(beam -> box(pose, out, beam)));
		}
	}

	/** The six faces of a box of at most one block per side; each takes the part of the texture its size covers, from the corner. */
	private static void box(PoseStack.Pose pose, VertexConsumer out, float[] bounds) {
		for (int axis = 0; axis < 3; axis++) {
			int across = (axis + 1) % 3;
			int up = (axis + 2) % 3;
			for (int end = 0; end < 2; end++) {
				for (int corner = 0; corner < 4; corner++) {
					// Counter-clockwise seen from outside, on both ends.
					int step = end == 1 ? corner : 3 - corner;
					boolean right = step == 1 || step == 2;
					boolean top = step >= 2;
					float[] at = new float[3];
					at[axis] = bounds[axis + 3 * end];
					at[across] = bounds[across + (right ? 3 : 0)];
					at[up] = bounds[up + (top ? 3 : 0)];
					int normal = end == 1 ? 1 : -1;
					out.addVertex(pose, at[0], at[1], at[2])
							.setColor(-1)
							.setUv(at[across] - bounds[across], at[up] - bounds[up])
							.setOverlay(OverlayTexture.NO_OVERLAY)
							.setLight(LightCoordsUtil.FULL_BRIGHT)
							.setNormal(pose, axis == 0 ? normal : 0, axis == 1 ? normal : 0, axis == 2 ? normal : 0);
				}
			}
		}
	}
}
