package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.PelletEntity;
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
 * Draws the energy pellet ({@code docs/modpack/portal-gun-energia.md}) as the original did: one square of
 * a whole block, always facing the camera, centred on the pellet's position and unlit, a little more
 * transparent with each bounce ({@link #FADE_PER_BOUNCE}). It keeps its size while it fades out. The
 * scorch marks the original left where it bounced are not drawn.
 */
public class PelletRenderer extends EntityRenderer<PelletEntity, PelletRenderer.State> {
	private static final Identifier TEXTURE = GoodOldTimes.id("textures/entity/portalgun/pellet.png");
	/** Half the side of the square, in blocks. */
	private static final float HALF = 0.5F;
	/** Opacity lost at each bounce. */
	private static final float FADE_PER_BOUNCE = 0.03F;

	public PelletRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	/** The square's colour: white, its opacity from the bounces. */
	public static class State extends EntityRenderState {
		int argb = -1;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PelletEntity pellet, State state, float partialTick) {
		super.extractRenderState(pellet, state, partialTick);
		float alpha = Math.max(0.0F, 1.0F - FADE_PER_BOUNCE * pellet.shownBounces());
		state.argb = Math.round(alpha * 255.0F) << 24 | 0xFFFFFF;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.rotate(camera.orientation);
		submitQuad(collector, poseStack, TEXTURE, new Vector3f(HALF, 0.0F, 0.0F), new Vector3f(0.0F, HALF, 0.0F), state.argb);
		poseStack.popPose();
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
