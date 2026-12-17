package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.portalgun.GrabbedBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.FallingBlockRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.RenderShape;

/** Draws a grabbed block as the game draws a falling one: the block's model, full size, around the middle of its box. */
public class GrabbedBlockRenderer extends EntityRenderer<GrabbedBlockEntity, FallingBlockRenderState> {
	public GrabbedBlockRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.shadowRadius = 0.5F;
	}

	@Override
	public FallingBlockRenderState createRenderState() {
		return new FallingBlockRenderState();
	}

	@Override
	public void extractRenderState(GrabbedBlockEntity grabbed, FallingBlockRenderState state, float partialTick) {
		super.extractRenderState(grabbed, state, partialTick);
		BlockPos pos = BlockPos.containing(grabbed.getBoundingBox().getCenter());
		// One seed wherever it flies: a model that varies by position keeps its look.
		state.movingBlockRenderState.randomSeedPos = BlockPos.ZERO;
		state.movingBlockRenderState.blockPos = pos;
		state.movingBlockRenderState.blockState = grabbed.state();
		if (grabbed.level() instanceof ClientLevel level) {
			state.movingBlockRenderState.biome = level.getBiome(pos);
			state.movingBlockRenderState.cardinalLighting = level.cardinalLighting();
			state.movingBlockRenderState.lightEngine = level.getLightEngine();
		}
	}

	@Override
	public void submit(FallingBlockRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.movingBlockRenderState.blockState.getRenderShape() == RenderShape.MODEL) {
			poseStack.pushPose();
			poseStack.translate(-0.5, (GrabbedBlockEntity.SIZE - 1.0) / 2.0, -0.5);
			collector.submitMovingBlock(poseStack, state.movingBlockRenderState, state.outlineColor);
			poseStack.popPose();
		}
		super.submit(state, poseStack, collector, camera);
	}
}
