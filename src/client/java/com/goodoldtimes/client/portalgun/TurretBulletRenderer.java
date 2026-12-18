package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.TurretBulletEntity;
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
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Draws a turret's bullet ({@code docs/modpack/portal-gun-torretas.md}, section "Bala") as the original
 * did: two crossed planes along its motion, each drawn from both sides, 0.9 long and 0.225 wide,
 * reaching 0.225 past the bullet and trailing the rest, turned 45 degrees about their line, and a small
 * square closing the tail, unlit. The sizes are the original's, in its units of {@link #UNIT} block.
 */
public class TurretBulletRenderer extends EntityRenderer<TurretBulletEntity, TurretBulletRenderer.State> {
	private static final Identifier TEXTURE = GoodOldTimes.id("textures/entity/portalgun/turret_bullet.png");
	/** One unit of the bullet's shape, in blocks. */
	private static final float UNIT = 0.05625F;
	/** The shape is moved this many units back along the line. */
	private static final float BACK = 4.0F;
	/** The planes reach this many units either way along the line. */
	private static final float HALF_LENGTH = 8.0F;
	/** Half the width of a plane, and of the tail's square, in units. */
	private static final float HALF_WIDTH = 2.0F;
	/** Where the tail's square stands along the line, in units. */
	private static final float TAIL = -7.0F;
	/** The texture is 32 x 32: the plane's picture in its top left 16 x 5, the tail's in the 5 x 5 below it. */
	private static final float SHEET = 32.0F;

	public TurretBulletRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	/** Yaw and pitch of the motion, as the original counted them: yaw 0 along +z, 90 along +x; pitch up positive. */
	public static class State extends EntityRenderState {
		boolean moving;
		float yaw;
		float pitch;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(TurretBulletEntity bullet, State state, float partialTick) {
		super.extractRenderState(bullet, state, partialTick);
		Vec3 motion = bullet.getDeltaMovement();
		state.moving = motion.lengthSqr() > 1.0E-12;
		state.yaw = (float) Math.toDegrees(Math.atan2(motion.x, motion.z));
		state.pitch = (float) Math.toDegrees(Math.atan2(motion.y, Math.sqrt(motion.x * motion.x + motion.z * motion.z)));
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.moving) {
			poseStack.pushPose();
			// After these turns the shape's +x runs along the motion.
			poseStack.rotateDegrees(Axis.YP, state.yaw - 90.0F);
			poseStack.rotateDegrees(Axis.ZP, state.pitch);
			poseStack.rotateDegrees(Axis.XP, 45.0F);
			poseStack.scale(UNIT, UNIT, UNIT);
			poseStack.translate(-BACK, 0.0F, 0.0F);
			collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(TEXTURE), (pose, out) -> {
				float u1 = 5.0F / SHEET;
				float v0 = 5.0F / SHEET;
				float v1 = 10.0F / SHEET;
				vertex(pose, out, TAIL, -HALF_WIDTH, -HALF_WIDTH, 0.0F, v0);
				vertex(pose, out, TAIL, -HALF_WIDTH, HALF_WIDTH, u1, v0);
				vertex(pose, out, TAIL, HALF_WIDTH, HALF_WIDTH, u1, v1);
				vertex(pose, out, TAIL, HALF_WIDTH, -HALF_WIDTH, 0.0F, v1);
				vertex(pose, out, TAIL, HALF_WIDTH, -HALF_WIDTH, 0.0F, v0);
				vertex(pose, out, TAIL, HALF_WIDTH, HALF_WIDTH, u1, v0);
				vertex(pose, out, TAIL, -HALF_WIDTH, HALF_WIDTH, u1, v1);
				vertex(pose, out, TAIL, -HALF_WIDTH, -HALF_WIDTH, 0.0F, v1);
				float u2 = 16.0F / SHEET;
				float v2 = 5.0F / SHEET;
				for (int quarter = 0; quarter < 4; quarter++) {
					// The plane turned a quarter more about the line each time: the two planes, both ways.
					float cos = (float) Math.cos(Math.PI / 2.0 * (quarter + 1));
					float sin = (float) Math.sin(Math.PI / 2.0 * (quarter + 1));
					vertex(pose, out, -HALF_LENGTH, -HALF_WIDTH * cos, -HALF_WIDTH * sin, 0.0F, 0.0F);
					vertex(pose, out, HALF_LENGTH, -HALF_WIDTH * cos, -HALF_WIDTH * sin, u2, 0.0F);
					vertex(pose, out, HALF_LENGTH, HALF_WIDTH * cos, HALF_WIDTH * sin, u2, v2);
					vertex(pose, out, -HALF_LENGTH, HALF_WIDTH * cos, HALF_WIDTH * sin, 0.0F, v2);
				}
			});
			poseStack.popPose();
		}
		super.submit(state, poseStack, collector, camera);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float u, float v) {
		out.addVertex(pose, x, y, z)
				.setColor(-1)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(LightCoordsUtil.FULL_BRIGHT)
				.setNormal(pose, 1.0F, 0.0F, 0.0F);
	}

	/**
	 * One unlit quad from {@code from} to {@code to}, both from the pose's origin, {@code width} wide
	 * and turned about its line to face the camera at {@code toCamera}; the texture's width runs along
	 * the line. The turret's laser sight.
	 */
	static void submitStreak(SubmitNodeCollector collector, PoseStack poseStack, Identifier texture, Vector3fc from, Vector3fc to,
			float width, Vector3fc toCamera, int argb) {
		Vector3f half = to.sub(from, new Vector3f()).mul(0.5F);
		if (half.lengthSquared() < 1.0E-12F) {
			return;
		}
		Vector3f centre = from.add(half, new Vector3f());
		Vector3f side = half.cross(toCamera.sub(centre, new Vector3f()), new Vector3f());
		if (side.lengthSquared() < 1.0E-12F) {
			// Seen straight along its line: any side will do.
			side = half.cross(Math.abs(half.y()) < 0.9F * half.length() ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F),
					new Vector3f());
		}
		side.normalize(width / 2.0F);
		poseStack.pushPose();
		poseStack.translate(centre.x(), centre.y(), centre.z());
		PelletRenderer.submitQuad(collector, poseStack, texture, half, side, argb);
		poseStack.popPose();
	}
}
