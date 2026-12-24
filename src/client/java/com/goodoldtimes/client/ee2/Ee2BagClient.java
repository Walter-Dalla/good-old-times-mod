package com.goodoldtimes.client.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Bag;
import com.goodoldtimes.ee2.LootBallEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Client side of the loot ball of Equivalent Exchange 2; the alchemy bags share the chest's screen. */
public final class Ee2BagClient {
	private Ee2BagClient() {
	}

	static void register() {
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Ee2Bag.LOOT_BALL_ENTITY, context -> new LootBallRenderer(context));
	}

	/** Draws a loot ball as its whole picture on one square that faces the camera, around the centre of the entity. */
	private static final class LootBallRenderer extends EntityRenderer<LootBallEntity, EntityRenderState> {
		private static final Identifier TEXTURE = GoodOldTimes.id("textures/entity/ee2/loot_ball.png");
		/** Half the side of the square, in blocks. */
		private static final float HALF = 0.25F;

		LootBallRenderer(EntityRendererProvider.Context context) {
			super(context);
		}

		@Override
		public EntityRenderState createRenderState() {
			return new EntityRenderState();
		}

		@Override
		public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
			poseStack.pushPose();
			poseStack.translate(0.0F, state.boundingBoxHeight / 2, 0.0F);
			poseStack.rotate(camera.orientation);
			collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TEXTURE), (pose, buffer) -> {
				vertex(pose, buffer, state.lightCoords, -HALF, -HALF, 0.0F, 1.0F);
				vertex(pose, buffer, state.lightCoords, HALF, -HALF, 1.0F, 1.0F);
				vertex(pose, buffer, state.lightCoords, HALF, HALF, 1.0F, 0.0F);
				vertex(pose, buffer, state.lightCoords, -HALF, HALF, 0.0F, 0.0F);
			});
			poseStack.popPose();
			super.submit(state, poseStack, collector, camera);
		}

		private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, int light, float x, float y, float u, float v) {
			buffer.addVertex(pose, x, y, 0.0F)
					.setColor(-1)
					.setUv(u, v)
					.setOverlay(OverlayTexture.NO_OVERLAY)
					.setLight(light)
					.setNormal(pose, 0.0F, 1.0F, 0.0F);
		}
	}
}
