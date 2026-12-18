package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.portalgun.GunPedestalEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;

/**
 * Draws the gun pedestal: its model ({@link GunPedestalModel}) and, when it holds one, the stored gun's
 * own item model lying in the clamp, so the gun shows its channel's colours. The whole pose turns
 * with the pedestal's yaw; the gun's barrel points to yaw + 180, the way the shot leaves.
 */
public class GunPedestalRenderer extends EntityRenderer<GunPedestalEntity, GunPedestalRenderer.State> {
	private final GunPedestalModel model;
	private final ItemModelResolver itemModelResolver;

	public GunPedestalRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new GunPedestalModel(context.bakeLayer(GunPedestalModel.LAYER));
		itemModelResolver = context.getItemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(GunPedestalEntity pedestal, State state, float partialTicks) {
		super.extractRenderState(pedestal, state, partialTicks);
		state.yaw = pedestal.getYRot(partialTicks);
		itemModelResolver.updateForNonLiving(state.gun, pedestal.gun(), ItemDisplayContext.NONE, pedestal);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.rotateDegrees(Axis.YP, PedestalGeometry.barrelTurn(state.yaw));
		poseStack.pushPose();
		poseStack.scale(-1.0F, -1.0F, 1.0F);
		poseStack.translate(0.0F, -GunPedestalModel.FEET_BLOCKS, 0.0F);
		collector.submitModel(model, state, poseStack, model.renderType(GunPedestalModel.TEXTURE), state.lightCoords,
				OverlayTexture.NO_OVERLAY, state.outlineColor);
		poseStack.popPose();
		if (!state.gun.isEmpty()) {
			AABB box = state.gun.getModelBoundingBox();
			poseStack.pushPose();
			poseStack.translate(0.0F, PedestalGeometry.GUN_HEIGHT, 0.0F);
			poseStack.rotateDegrees(Axis.ZP, PedestalGeometry.GUN_ROLL);
			poseStack.scale(PedestalGeometry.GUN_SCALE, PedestalGeometry.GUN_SCALE, PedestalGeometry.GUN_SCALE);
			poseStack.translate(-(box.minX + box.maxX) / 2.0, -(box.minY + box.maxY) / 2.0, -(box.minZ + box.maxZ) / 2.0);
			state.gun.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
			poseStack.popPose();
		}
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}

	/** The pedestal's yaw between ticks and its gun's item model, empty when it holds none. */
	public static final class State extends EntityRenderState {
		public float yaw;
		public final ItemStackRenderState gun = new ItemStackRenderState();
	}
}
