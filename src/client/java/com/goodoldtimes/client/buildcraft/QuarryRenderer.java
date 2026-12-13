package com.goodoldtimes.client.buildcraft;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3f;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.QuarryBlockEntity;
import com.goodoldtimes.buildcraft.factory.QuarryArea;
import com.goodoldtimes.client.buildcraft.RenderBoxes.Piece;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws what the quarry shows of its work, from the block entity's synced state
 * ({@link QuarryRenderGeometry} for the sizes). In the dig phase, the mechanical arm at the synced
 * head: the beams along x and z and the upright in {@code quarry_arm.png}, the head in
 * {@code quarry_head.png}. In the frame phase, the box's twelve edges as striped lasers and the
 * builder robot, a cube in {@code builder_robot.png} drifting inside the box on a path of its own,
 * with a thin red beam to the cell of the next frame action when there is one. Nothing before the
 * box is known.
 * <p>
 * A quarry that is not moving keeps its last synced state, so the arm stands still; only the
 * robot's path runs on the client clock. The arm and the outline reach far from the quarry: the
 * renderer draws off screen, in view while the camera is within {@link #VIEW_DISTANCE} of the box.
 */
public class QuarryRenderer implements BlockEntityRenderer<QuarryBlockEntity, QuarryRenderer.State> {
	private static final Identifier ARM_TEXTURE = texture("quarry_arm");
	private static final Identifier HEAD_TEXTURE = texture("quarry_head");
	private static final Identifier LASER_TEXTURE = texture("laser_stripes");
	private static final Identifier ROBOT_TEXTURE = texture("builder_robot");
	/** Blocks from the camera to the nearest point of the box within which the quarry is drawn. */
	static final int VIEW_DISTANCE = 96;
	/** Tint of the robot's beam over the laser stripes. */
	static final int BEAM_COLOUR = 0xFFFF3020;
	/** Half the width of each strip of the robot's beam. */
	static final float BEAM_HALF_WIDTH = 0.05F;

	public QuarryRenderer(BlockEntityRendererProvider.Context context) {
	}

	private static Identifier texture(String name) {
		return GoodOldTimes.id("textures/entity/factory/" + name + ".png");
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(QuarryBlockEntity quarry, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(quarry, state, partialTicks, cameraPosition, breakProgress);
		state.arm = new ArrayList<>();
		state.head = new ArrayList<>();
		state.lasers = new ArrayList<>();
		state.robot = new ArrayList<>();
		state.beamFrom = null;
		state.beamTo = null;
		QuarryArea box = quarry.box();
		if (box == null) {
			return;
		}
		BlockPos pos = quarry.getBlockPos();
		Level level = quarry.getLevel();
		if (quarry.phase() == QuarryBlockEntity.Phase.DIG) {
			double[][] arm = QuarryRenderGeometry.arm(box, pos.getY(), quarry.headX(), quarry.headY(), quarry.headZ());
			add(state.arm, arm[QuarryRenderGeometry.X_BEAM], pos, level, state.lightCoords);
			add(state.arm, arm[QuarryRenderGeometry.Z_BEAM], pos, level, state.lightCoords);
			add(state.arm, arm[QuarryRenderGeometry.UPRIGHT], pos, level, state.lightCoords);
			add(state.head, arm[QuarryRenderGeometry.HEAD], pos, level, state.lightCoords);
			return;
		}
		for (double[] edge : QuarryRenderGeometry.outline(box)) {
			for (double[] piece : QuarryRenderGeometry.pieces(edge)) {
				state.lasers.add(new Piece(relative(piece, pos), LightCoordsUtil.FULL_BRIGHT));
			}
		}
		double time = level == null ? 0.0 : level.getGameTime() + (double) partialTicks;
		double[] centre = QuarryRenderGeometry.robot(box, pos.asLong(), time);
		double half = QuarryRenderGeometry.ROBOT / 2;
		add(state.robot, new double[] {centre[0] - half, centre[1] - half, centre[2] - half,
				centre[0] + half, centre[1] + half, centre[2] + half}, pos, level, state.lightCoords);
		QuarryArea.Cell queued = quarry.queuedCell();
		if (queued != null) {
			state.beamFrom = new Vector3f((float) (centre[0] - pos.getX()), (float) (centre[1] - pos.getY()), (float) (centre[2] - pos.getZ()));
			state.beamTo = new Vector3f(queued.x() - pos.getX() + 0.5F, queued.y() - pos.getY() + 0.5F, queued.z() - pos.getZ() + 0.5F);
		}
	}

	/** The box's one-block pieces, relative to the quarry, each lit by the block of its low corner. */
	private static void add(List<Piece> pieces, double[] box, BlockPos pos, @Nullable Level level, int fallback) {
		for (double[] piece : QuarryRenderGeometry.pieces(box)) {
			pieces.add(new Piece(relative(piece, pos), RenderBoxes.light(level, piece[0], piece[1], piece[2], fallback)));
		}
	}

	private static float[] relative(double[] box, BlockPos pos) {
		return new float[] {(float) (box[0] - pos.getX()), (float) (box[1] - pos.getY()), (float) (box[2] - pos.getZ()),
				(float) (box[3] - pos.getX()), (float) (box[4] - pos.getY()), (float) (box[5] - pos.getZ())};
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		submit(collector, poseStack, ARM_TEXTURE, state.arm);
		submit(collector, poseStack, HEAD_TEXTURE, state.head);
		submit(collector, poseStack, LASER_TEXTURE, state.lasers);
		submit(collector, poseStack, ROBOT_TEXTURE, state.robot);
		Vector3f from = state.beamFrom;
		Vector3f to = state.beamTo;
		if (from != null && to != null && from.distanceSquared(to) > 1.0e-6F) {
			collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(LASER_TEXTURE), (pose, out) -> beam(pose, out, from, to));
		}
	}

	private static void submit(SubmitNodeCollector collector, PoseStack poseStack, Identifier texture, List<Piece> pieces) {
		if (pieces.isEmpty()) {
			return;
		}
		collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(texture), (pose, out) -> {
			for (Piece piece : pieces) {
				RenderBoxes.box(pose, out, -1, piece.light(), piece.bounds());
			}
		});
	}

	/**
	 * The robot's beam: two crossed strips from {@code from} to {@code to}, both faces, cut into
	 * one-block lengths so the stripes repeat along it; tinted red and unlit, as a laser glows.
	 */
	private static void beam(PoseStack.Pose pose, VertexConsumer out, Vector3f from, Vector3f to) {
		Vector3f direction = new Vector3f(to).sub(from);
		float length = direction.length();
		direction.div(length);
		Vector3f side = new Vector3f(direction).cross(0.0F, 1.0F, 0.0F);
		if (side.lengthSquared() < 1.0e-6F) {
			side.set(1.0F, 0.0F, 0.0F);
		}
		side.normalize();
		Vector3f across = new Vector3f(direction).cross(side).normalize();
		for (float start = 0.0F; start < length; start += 1.0F) {
			float end = Math.min(start + 1.0F, length);
			Vector3f a = new Vector3f(direction).mul(start).add(from);
			Vector3f b = new Vector3f(direction).mul(end).add(from);
			strip(pose, out, a, b, end - start, side, across);
			strip(pose, out, a, b, end - start, across, side);
		}
	}

	/** One strip across {@code width} from {@code a} to {@code b}, facing {@code normal} and its opposite. */
	private static void strip(PoseStack.Pose pose, VertexConsumer out, Vector3f a, Vector3f b, float u, Vector3f width, Vector3f normal) {
		Vector3f half = new Vector3f(width).mul(BEAM_HALF_WIDTH);
		Vector3f a0 = new Vector3f(a).add(half);
		Vector3f a1 = new Vector3f(a).sub(half);
		Vector3f b1 = new Vector3f(b).sub(half);
		Vector3f b0 = new Vector3f(b).add(half);
		float v = BEAM_HALF_WIDTH * 2;
		vertex(pose, out, a0, 0.0F, 0.0F, normal);
		vertex(pose, out, a1, 0.0F, v, normal);
		vertex(pose, out, b1, u, v, normal);
		vertex(pose, out, b0, u, 0.0F, normal);
		Vector3f back = new Vector3f(normal).negate();
		vertex(pose, out, b0, u, 0.0F, back);
		vertex(pose, out, b1, u, v, back);
		vertex(pose, out, a1, 0.0F, v, back);
		vertex(pose, out, a0, 0.0F, 0.0F, back);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer out, Vector3f at, float u, float v, Vector3f normal) {
		out.addVertex(pose, at.x, at.y, at.z)
				.setColor(BEAM_COLOUR)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(LightCoordsUtil.FULL_BRIGHT)
				.setNormal(pose, normal.x, normal.y, normal.z);
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public int getViewDistance() {
		return VIEW_DISTANCE;
	}

	/** In view while the camera is near the quarry, any point of its box, or the arm down to the head. */
	@Override
	public boolean shouldRender(QuarryBlockEntity quarry, Vec3 cameraPosition) {
		BlockPos pos = quarry.getBlockPos();
		QuarryArea box = quarry.box();
		double minX = pos.getX();
		double minY = pos.getY();
		double minZ = pos.getZ();
		double maxX = pos.getX() + 1.0;
		double maxY = pos.getY() + 1.0;
		double maxZ = pos.getZ() + 1.0;
		if (box != null) {
			minX = Math.min(minX, box.xMin());
			minY = Math.min(minY, box.yMin());
			minZ = Math.min(minZ, box.zMin());
			maxX = Math.max(maxX, box.xMax() + 1.0);
			maxY = Math.max(maxY, box.yMax() + 1.0);
			maxZ = Math.max(maxZ, box.zMax() + 1.0);
		}
		if (quarry.phase() == QuarryBlockEntity.Phase.DIG) {
			minY = Math.min(minY, quarry.headY());
		}
		Vec3 nearest = new Vec3(Math.clamp(cameraPosition.x, minX, maxX), Math.clamp(cameraPosition.y, minY, maxY),
				Math.clamp(cameraPosition.z, minZ, maxZ));
		return nearest.closerThan(cameraPosition, getViewDistance());
	}

	public static final class State extends BlockEntityRenderState {
		/** Pieces of the beams and the upright, of the head, of the outline and of the robot. */
		public List<Piece> arm = List.of();
		public List<Piece> head = List.of();
		public List<Piece> lasers = List.of();
		public List<Piece> robot = List.of();
		/** Ends of the robot's beam, relative to the quarry; null when there is none. */
		public @Nullable Vector3f beamFrom;
		public @Nullable Vector3f beamTo;
	}
}
