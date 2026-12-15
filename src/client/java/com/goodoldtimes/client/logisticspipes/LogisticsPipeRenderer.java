package com.goodoldtimes.client.logisticspipes;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.client.buildcraft.ItemPipeRenderer;
import com.goodoldtimes.client.buildcraft.PipeOverlayRenderer;
import com.goodoldtimes.client.logisticspipes.RouteDisplayClient.Beam;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws a logistics pipe as BuildCraft's item pipes, and over each arm that leads to another
 * logistics pipe the texture of a routed arm, in place of the not routed one of the block model. The
 * arm a chassis points with keeps its own texture.
 * <p>
 * From the one pipe whose ways the player asked to see ({@link RouteDisplayClient}) it also draws
 * them, as the original's lasers: unlit beams from pipe centre to pipe centre, striped, or red for
 * the way to a satellite. They reach far from the pipe, so the renderer draws off screen, in view
 * while the camera is within the view distance of the box that holds them.
 */
public class LogisticsPipeRenderer extends ItemPipeRenderer {
	private static final MjSide[] SIDES = MjSide.values();
	private static final Identifier PIPE_ROUTED = GoodOldTimes.id("textures/block/logistics_pipe_routed.png");
	private static final Identifier CHASSIS_ROUTED = GoodOldTimes.id("textures/block/logistics_chassis_routed.png");
	private static final Identifier ROUTE = GoodOldTimes.id("textures/entity/factory/laser_stripes.png");
	private static final Identifier SATELLITE_ROUTE = GoodOldTimes.id("textures/entity/builders/laser_red.png");
	private static final RenderStateDataKey<List<Beam>> BEAMS = RenderStateDataKey.create(() -> "logistics route beams");

	public LogisticsPipeRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected List<PipeOverlayRenderer.Part> extraParts(ItemPipeBlockEntity pipe) {
		if (!(pipe instanceof LogisticsPipeBlockEntity logistics)) {
			return List.of();
		}
		Set<Direction> routed = logistics.routedFaces();
		if (routed.isEmpty()) {
			return List.of();
		}
		BlockState state = pipe.getBlockState();
		Direction pointed = state.hasProperty(GenericPipeBlock.TARGET) ? state.getValue(GenericPipeBlock.TARGET).direction() : null;
		Identifier texture = logistics.logisticsKind().chassis() ? CHASSIS_ROUTED : PIPE_ROUTED;
		List<PipeOverlayRenderer.Part> parts = new ArrayList<>(routed.size());
		for (Direction face : routed) {
			if (face != pointed && state.getValue(GenericPipeBlock.CONNECTED.get(face))) {
				parts.add(new PipeOverlayRenderer.Part(texture, LogisticsOverlayGeometry.armShell(SIDES[face.ordinal()])));
			}
		}
		return parts;
	}

	@Override
	public void extractRenderState(ItemPipeBlockEntity pipe, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		super.extractRenderState(pipe, state, partialTicks, cameraPosition, breakProgress);
		state.setData(BEAMS, RouteDisplayClient.beams(pipe.getBlockPos()));
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		List<Beam> beams = state.getDataOrDefault(BEAMS, List.of());
		submit(beams.stream().filter(beam -> !beam.satellite()).toList(), ROUTE, poseStack, collector);
		submit(beams.stream().filter(Beam::satellite).toList(), SATELLITE_ROUTE, poseStack, collector);
	}

	private static void submit(List<Beam> beams, Identifier texture, PoseStack poseStack, SubmitNodeCollector collector) {
		if (!beams.isEmpty()) {
			collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture), (pose, out) -> beams.forEach(beam -> box(pose, out, beam.bounds())));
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

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public boolean shouldRender(ItemPipeBlockEntity pipe, Vec3 cameraPosition) {
		AABB box = RouteDisplayClient.box(pipe.getBlockPos());
		Vec3 nearest = new Vec3(Math.clamp(cameraPosition.x, box.minX, box.maxX), Math.clamp(cameraPosition.y, box.minY, box.maxY),
				Math.clamp(cameraPosition.z, box.minZ, box.maxZ));
		return nearest.closerThan(cameraPosition, getViewDistance());
	}
}
