package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.PelletEntity;
import com.goodoldtimes.portalgun.rule.PelletRule;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Draws the energy pellet ({@code docs/modpack/portal-gun-dispositivos.md}) as one square of
 * {@link PelletRule#SIZE}, always facing the camera, centred on the pellet's position and unlit. Once it
 * fades it shrinks to nothing over {@link PelletRule#FADE} ticks. The scorch marks the original left
 * where it bounced are not drawn.
 */
public class PelletRenderer extends EntityRenderer<PelletEntity, PelletRenderer.State> {
	private static final Identifier TEXTURE = GoodOldTimes.id("textures/entity/portalgun/pellet.png");

	public PelletRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	/** Half the side of the square, in blocks, after the fade. */
	public static class State extends EntityRenderState {
		float half;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PelletEntity pellet, State state, float partialTick) {
		super.extractRenderState(pellet, state, partialTick);
		int fade = pellet.fadeTicks();
		float faded = fade > 0 ? Math.min(PelletRule.FADE, fade + partialTick) : 0.0F;
		state.half = (float) (PelletRule.SIZE / 2.0 * (1.0F - faded / PelletRule.FADE));
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.half > 0.0F) {
			poseStack.pushPose();
			poseStack.rotate(camera.orientation);
			submitQuad(collector, poseStack, TEXTURE, new Vector3f(state.half, 0.0F, 0.0F), new Vector3f(0.0F, state.half, 0.0F), -1);
			poseStack.popPose();
		}
		super.submit(state, poseStack, collector, camera);
	}

	/**
	 * One unlit quad around the pose's origin, the texture times {@code argb}: the texture's width runs
	 * along {@code across} and its height along {@code up}, each half the side. Shared with
	 * {@link TurretBulletRenderer}.
	 */
	static void submitQuad(SubmitNodeCollector collector, PoseStack poseStack, Identifier texture, Vector3fc across, Vector3fc up,
			int argb) {
		collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(texture), (pose, out) -> {
			vertex(pose, out, across, up, -1.0F, -1.0F, 0.0F, 1.0F, argb);
			vertex(pose, out, across, up, 1.0F, -1.0F, 1.0F, 1.0F, argb);
			vertex(pose, out, across, up, 1.0F, 1.0F, 1.0F, 0.0F, argb);
			vertex(pose, out, across, up, -1.0F, 1.0F, 0.0F, 0.0F, argb);
		});
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer out, Vector3fc across, Vector3fc up, float a, float b, float u, float v,
			int argb) {
		out.addVertex(pose, across.x() * a + up.x() * b, across.y() * a + up.y() * b, across.z() * a + up.z() * b)
				.setColor(argb)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(LightCoordsUtil.FULL_BRIGHT)
				.setNormal(pose, 0.0F, 1.0F, 0.0F);
	}
}
