package com.goodoldtimes.client.ee2;

import com.goodoldtimes.ee2.pedestal.PedestalBlock;
import com.goodoldtimes.ee2.pedestal.PedestalBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the held item standing still above the pedestal, its front to the side the block faces. The block itself is its model. */
public class PedestalRenderer implements BlockEntityRenderer<PedestalBlockEntity, PedestalRenderer.State> {
	private final ItemModelResolver itemModelResolver;

	public PedestalRenderer(BlockEntityRendererProvider.Context context) {
		this.itemModelResolver = context.itemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PedestalBlockEntity pedestal, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(pedestal, state, partialTicks, cameraPosition, breakProgress);
		state.turn = PedestalGeometry.itemTurn(pedestal.getBlockState().getValueOrElse(PedestalBlock.FACING, Direction.SOUTH).toYRot());
		itemModelResolver.updateForTopItem(state.item, pedestal.held(), ItemDisplayContext.NONE, pedestal.getLevel(), null,
				(int) pedestal.getBlockPos().asLong());
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.item.isEmpty()) {
			return;
		}
		poseStack.pushPose();
		poseStack.translate(0.5F, PedestalGeometry.itemHeight(), 0.5F);
		poseStack.rotateDegrees(Axis.YP, state.turn);
		poseStack.scale(PedestalGeometry.ITEM_SCALE, PedestalGeometry.ITEM_SCALE, PedestalGeometry.ITEM_SCALE);
		state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		poseStack.popPose();
	}

	public static final class State extends BlockEntityRenderState {
		public float turn;
		public final ItemStackRenderState item = new ItemStackRenderState();
	}
}
