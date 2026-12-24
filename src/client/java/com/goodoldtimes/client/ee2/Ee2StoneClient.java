package com.goodoldtimes.client.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Stone;
import com.goodoldtimes.ee2.PhilosopherEssenceEntity;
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

/** The client side of the Philosopher's Stone of Equivalent Exchange 2: how its projectile is drawn. */
public final class Ee2StoneClient {
	private Ee2StoneClient() {
	}

	static void register() {
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Ee2Stone.PHILOSOPHER_ESSENCE, EssenceRenderer::new);
	}

	/** One square of half a block, centred on the projectile and facing the camera, with the whole picture, lit by the world. */
	private static final class EssenceRenderer extends EntityRenderer<PhilosopherEssenceEntity, EntityRenderState> {
		private static final Identifier TEXTURE = GoodOldTimes.id("textures/entity/ee2/philosopher_essence.png");
		/** Half the side of the square. */
		private static final float HALF = 0.25F;

		private EssenceRenderer(EntityRendererProvider.Context context) {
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
}
