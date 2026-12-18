package com.goodoldtimes.client.portalgun;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.HeatBeamBlockEntity;
import com.goodoldtimes.portalgun.rule.BeamRule;
import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Draws an emitter's heat beam: each segment the server sent ({@link HeatBeamBlockEntity#segments()})
 * as two thin crossed red quads ({@link BeamGeometry}), with no texture and at full brightness. The
 * beam reaches far beyond its emitter, so an emitter with a beam is drawn when its block is off screen
 * and up to the farthest a beam goes; a device without a beam is never drawn. The receiver and the
 * sensor draw nothing here: their lit state shows on the block.
 *
 * <p>The game asks whether to draw off screen once for the whole type, with no block entity: every
 * device of the type answers yes, and {@link #shouldRender} then turns away those without a beam.
 */
public class HeatBeamRenderer implements BlockEntityRenderer<HeatBeamBlockEntity, HeatBeamRenderer.State> {
	/** Opaque red. */
	private static final int COLOUR = 0xFFFF2020;

	/** The drawn corners of each emitter, kept while its segments stay the same list; the server sends a new list only when the beam changes. */
	private final Map<HeatBeamBlockEntity, Drawn> drawn = new WeakHashMap<>();

	public HeatBeamRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(HeatBeamBlockEntity device, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(device, state, partialTicks, cameraPosition, breakProgress);
		List<BeamRule.Segment> segments = device.segments();
		Drawn known = drawn.get(device);
		if (known == null || known.segments() != segments) {
			known = new Drawn(segments, corners(device.getBlockPos(), segments));
			drawn.put(device, known);
		}
		state.corners = known.corners();
	}

	private static List<Point[]> corners(BlockPos pos, List<BeamRule.Segment> segments) {
		Point origin = new Point(pos.getX(), pos.getY(), pos.getZ());
		List<Point[]> corners = new ArrayList<>(segments.size());
		for (BeamRule.Segment segment : segments) {
			corners.add(BeamGeometry.corners(segment, BeamGeometry.WIDTH, origin));
		}
		return List.copyOf(corners);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.corners.isEmpty()) {
			return;
		}
		List<Point[]> all = state.corners;
		collector.submitCustomGeometry(poseStack, RenderTypes.lightning(), (pose, out) -> {
			for (Point[] corners : all) {
				for (int quad = 0; quad < BeamGeometry.CORNERS; quad += 4) {
					// Both windings: the quad shows from either side.
					for (int i = 0; i < 4; i++) {
						vertex(pose, out, corners[quad + i]);
					}
					for (int i = 3; i >= 0; i--) {
						vertex(pose, out, corners[quad + i]);
					}
				}
			}
		});
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer out, Point corner) {
		out.addVertex(pose, (float) corner.x(), (float) corner.y(), (float) corner.z()).setColor(COLOUR);
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	/** Only a device with a beam, while the camera is within the farthest a beam reaches from it. */
	@Override
	public boolean shouldRender(HeatBeamBlockEntity device, Vec3 cameraPosition) {
		return !device.segments().isEmpty() && Vec3.atCenterOf(device.getBlockPos()).closerThan(cameraPosition, BeamGeometry.REACH);
	}

	/** One emitter's segments and the corners drawn for them. */
	private record Drawn(List<BeamRule.Segment> segments, List<Point[]> corners) {
	}

	/** The corners of each segment's quads, relative to the device's block; none without a beam. */
	public static final class State extends BlockEntityRenderState {
		public List<Point[]> corners = List.of();
	}
}
