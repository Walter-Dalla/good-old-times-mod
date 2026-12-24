package com.goodoldtimes.client.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.MiningLaserEntity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a beam of the mining laser as 1.2.5 did, in the shape of its arrow: two crossed planes along
 * the flight and a small square across the tail, from the original sheet, lit by the world.
 */
public class MiningLaserRenderer extends EntityRenderer<MiningLaserEntity, MiningLaserRenderer.State> {
	private static final Identifier TEXTURE = GoodOldTimes.id("textures/entity/mining_laser.png");
	/** Blocks per unit of the sizes below. */
	public static final float SCALE = 0.05625F;
	/** The middle of the planes, in units ahead of the entity. */
	public static final float OFFSET = -4.0F;
	/** Half the length of the planes. */
	public static final float HALF_LENGTH = 8.0F;
	/** Half the width of the planes and of the tail square. */
	public static final float HALF_WIDTH = 2.0F;
	/** Where the tail square crosses the planes. */
	public static final float TAIL = -7.0F;
	/** Side of the sheet, in pixels. */
	public static final float SHEET = 32.0F;
	/** The planes take the sheet from its corner to this pixel across... */
	public static final float PLANE_U = 16.0F;
	/** ...and to this one down, where the tail square starts. */
	public static final float PLANE_V = 5.0F;
	/** Side of the tail square on the sheet, at its left edge under the planes. */
	public static final float TAIL_SIDE = 5.0F;

	public MiningLaserRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	/** The heading of the beam, in degrees: yaw from south to east, pitch upwards. */
	public static class State extends EntityRenderState {
		float yaw;
		float pitch;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(MiningLaserEntity entity, State state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		// from the motion: the rotation reaches the client rounded to 1/256 of a turn
		Vec3 motion = entity.getDeltaMovement();
		state.yaw = yaw(motion);
		state.pitch = pitch(motion);
	}

	/** The heading of {@code motion} on the ground, in degrees: 0 to the south, 90 to the east. */
	public static float yaw(Vec3 motion) {
		return (float) Math.toDegrees(Math.atan2(motion.x, motion.z));
	}

	/** The slope of {@code motion}, in degrees: 90 straight up. */
	public static float pitch(Vec3 motion) {
		return (float) Math.toDegrees(Math.atan2(motion.y, Math.sqrt(motion.x * motion.x + motion.z * motion.z)));
	}

	/** Whether the beam is drawn: as in 1.2.5, not with no heading, nor level and exactly to the south. */
	public static boolean drawn(float yaw, float pitch) {
		return yaw != 0.0F || pitch != 0.0F;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (drawn(state.yaw, state.pitch)) {
			poseStack.pushPose();
			turn(poseStack, state.yaw, state.pitch);
			int light = state.lightCoords;
			collector.submitCustomGeometry(poseStack, RenderTypes.entityCutoutCull(TEXTURE), (pose, buffer) -> draw(pose, buffer, light));
			poseStack.popPose();
		}
		super.submit(state, poseStack, collector, camera);
	}

	/** Moves {@code poseStack} from the entity to the beam: x along the flight, the planes on the diagonals. */
	public static void turn(PoseStack poseStack, float yaw, float pitch) {
		poseStack.rotateDegrees(Axis.YP, yaw - 90.0F);
		poseStack.rotateDegrees(Axis.ZP, pitch);
		poseStack.rotateDegrees(Axis.XP, 45.0F);
		poseStack.scale(SCALE, SCALE, SCALE);
		poseStack.translate(OFFSET, 0.0F, 0.0F);
	}

	/** The tail square, seen from both sides, and the two planes, a quad for each of their four sides. */
	public static void draw(PoseStack.Pose pose, VertexConsumer buffer, int light) {
		for (int side = 1; side >= -1; side -= 2) {
			float y = HALF_WIDTH * side;
			vertex(pose, buffer, light, TAIL, -y, -HALF_WIDTH, 0.0F, PLANE_V, side, 0.0F, 0.0F);
			vertex(pose, buffer, light, TAIL, -y, HALF_WIDTH, TAIL_SIDE, PLANE_V, side, 0.0F, 0.0F);
			vertex(pose, buffer, light, TAIL, y, HALF_WIDTH, TAIL_SIDE, PLANE_V + TAIL_SIDE, side, 0.0F, 0.0F);
			vertex(pose, buffer, light, TAIL, y, -HALF_WIDTH, 0.0F, PLANE_V + TAIL_SIDE, side, 0.0F, 0.0F);
		}
		for (int quarter = 0; quarter < 4; quarter++) {
			// the across direction and the normal, a quarter turn further around the flight each time
			float acrossY = quarter == 0 ? 1.0F : quarter == 2 ? -1.0F : 0.0F;
			float acrossZ = quarter == 1 ? 1.0F : quarter == 3 ? -1.0F : 0.0F;
			float y = HALF_WIDTH * acrossY;
			float z = HALF_WIDTH * acrossZ;
			vertex(pose, buffer, light, -HALF_LENGTH, -y, -z, 0.0F, 0.0F, 0.0F, -acrossZ, acrossY);
			vertex(pose, buffer, light, HALF_LENGTH, -y, -z, PLANE_U, 0.0F, 0.0F, -acrossZ, acrossY);
			vertex(pose, buffer, light, HALF_LENGTH, y, z, PLANE_U, PLANE_V, 0.0F, -acrossZ, acrossY);
			vertex(pose, buffer, light, -HALF_LENGTH, y, z, 0.0F, PLANE_V, 0.0F, -acrossZ, acrossY);
		}
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, int light, float x, float y, float z, float pixelU, float pixelV,
			float normalX, float normalY, float normalZ) {
		buffer.addVertex(pose, x, y, z)
				.setColor(-1)
				.setUv(pixelU / SHEET, pixelV / SHEET)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(pose, normalX, normalY, normalZ);
	}
}
