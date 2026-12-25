package com.goodoldtimes.client.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.element.EssenceEntity;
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

/** One square of half a block, centred on the shot and facing the camera, with the whole picture, lit by the world. */
final class EssenceRenderer<T extends EssenceEntity> extends EntityRenderer<T, EntityRenderState> {
	/** Half the side of the square. */
	private static final float HALF = 0.25F;

	private final Identifier texture;

	EssenceRenderer(EntityRendererProvider.Context context, String id) {
		super(context);
		this.texture = GoodOldTimes.id("textures/entity/ee2/" + id + ".png");
	}

	@Override
	public EntityRenderState createRenderState() {
		return new EntityRenderState();
	}

	@Override
	public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.rotate(camera.orientation);
		int light = state.lightCoords;
		collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture), (pose, out) -> {
			vertex(pose, out, -HALF, -HALF, 0.0F, 1.0F, light);
			vertex(pose, out, HALF, -HALF, 1.0F, 1.0F, light);
			vertex(pose, out, HALF, HALF, 1.0F, 0.0F, light);
			vertex(pose, out, -HALF, HALF, 0.0F, 0.0F, light);
		});
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, float u, float v, int light) {
		out.addVertex(pose, x, y, 0.0F)
				.setColor(-1)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(pose, 0.0F, 1.0F, 0.0F);
	}
}
