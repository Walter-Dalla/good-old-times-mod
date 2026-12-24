package com.goodoldtimes.client.wirelessredstone;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.wirelessredstone.RepEntity;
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

/**
 * Draws the redstone ether pulse in the air as the original did: the picture of its item, half a block
 * wide, always facing the camera, its lower quarter below the entity's position, in the light of the place.
 */
public class RepRenderer extends EntityRenderer<RepEntity, EntityRenderState> {
	private static final Identifier TEXTURE = GoodOldTimes.id("textures/item/rep.png");
	private static final float SIDE = 0.5F;
	/** The part of the picture below the entity's position. */
	private static final float BELOW = 0.25F;

	public RepRenderer(EntityRendererProvider.Context context) {
		super(context);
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
		collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TEXTURE), (pose, out) -> {
			vertex(pose, out, 0.0F, 0.0F, light);
			vertex(pose, out, 1.0F, 0.0F, light);
			vertex(pose, out, 1.0F, 1.0F, light);
			vertex(pose, out, 0.0F, 1.0F, light);
		});
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}

	/** A corner of the picture, from 0 to 1 to the right and up. */
	private static void vertex(PoseStack.Pose pose, VertexConsumer out, float right, float up, int light) {
		out.addVertex(pose, (right - 0.5F) * SIDE, (up - BELOW) * SIDE, 0.0F)
				.setColor(-1)
				.setUv(right, 1.0F - up)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(0.0F, 1.0F, 0.0F);
	}
}
