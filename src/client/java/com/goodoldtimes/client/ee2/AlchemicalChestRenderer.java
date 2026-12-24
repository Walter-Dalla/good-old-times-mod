package com.goodoldtimes.client.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.AlchemicalChestBlock;
import com.goodoldtimes.ee2.AlchemicalChestBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.chest.ChestModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the alchemical chest with the game's single-chest model and its own skin, the latch on the side of the block's
 * facing, the lid eased as the game's chests.
 */
public class AlchemicalChestRenderer implements BlockEntityRenderer<AlchemicalChestBlockEntity, AlchemicalChestRenderer.State> {
	/** A texture of its own, in no atlas. */
	private static final Identifier SKIN = GoodOldTimes.id("textures/entity/ee2/alchemical_chest.png");

	private final ChestModel model;

	public AlchemicalChestRenderer(BlockEntityRendererProvider.Context context) {
		this.model = new ChestModel(context.bakeLayer(ModelLayers.CHEST));
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(AlchemicalChestBlockEntity chest, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(chest, state, partialTicks, cameraPosition, breakProgress);
		state.facing = chest.getBlockState().getValueOrElse(AlchemicalChestBlock.FACING, Direction.SOUTH);
		state.open = chest.getOpenNess(partialTicks);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.mulPose(ChestRenderer.modelTransformation(state.facing));
		float closed = 1.0F - state.open;
		float open = 1.0F - closed * closed * closed;
		collector.submitModel(model, open, poseStack, SKIN, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		if (state.breakProgress != null) {
			collector.order(1).submitCrumblingOverlay(model, open, poseStack, model.renderType(SKIN), state.lightCoords,
					OverlayTexture.NO_OVERLAY, -1, state.breakProgress);
		}
		poseStack.popPose();
	}

	public static final class State extends BlockEntityRenderState {
		public Direction facing = Direction.SOUTH;
		public float open;
	}
}
