package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.PortalProjectileEntity;
import com.goodoldtimes.portalgun.rule.ColourRule;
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

/**
 * Draws the Portal Gun's projectile ({@code docs/modpack/portal-gun.md}, section Projétil) as the
 * original did: one square of half a block, always facing the camera, in
 * {@code textures/entity/portalgun/projectile.png} tinted with the shot's colour and unlit.
 */
public class PortalProjectileRenderer extends EntityRenderer<PortalProjectileEntity, PortalProjectileRenderer.State> {
	private static final Identifier TEXTURE = GoodOldTimes.id("textures/entity/portalgun/projectile.png");
	/** Half the side of the square. */
	private static final float HALF = 0.25F;

	public PortalProjectileRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	/** The shot's colour at the drawing gain, as opaque ARGB. */
	public static class State extends EntityRenderState {
		int argb = -1;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PortalProjectileEntity projectile, State state, float partialTick) {
		super.extractRenderState(projectile, state, partialTick);
		state.argb = 0xFF000000 | ColourRule.tint(projectile.rgb(), ColourRule.GAIN_PROJECTILE);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.rotate(camera.orientation);
		int argb = state.argb;
		collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(TEXTURE), (pose, out) -> {
			vertex(pose, out, -HALF, -HALF, 0.0F, 1.0F, argb);
			vertex(pose, out, HALF, -HALF, 1.0F, 1.0F, argb);
			vertex(pose, out, HALF, HALF, 1.0F, 0.0F, argb);
			vertex(pose, out, -HALF, HALF, 0.0F, 0.0F, argb);
		});
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, float u, float v, int argb) {
		out.addVertex(pose, x, y, 0.0F)
				.setColor(argb)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(LightCoordsUtil.FULL_BRIGHT)
				.setNormal(pose, 0.0F, 1.0F, 0.0F);
	}
}
