package com.goodoldtimes.client.ic2;

import com.goodoldtimes.ic2.PrimedExplosiveEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.TntMinecartRenderer;
import net.minecraft.client.renderer.entity.TntRenderer;
import net.minecraft.client.renderer.entity.state.TntRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;

/**
 * Draws a primed IC2 explosive as the game draws its primed TNT: the explosive's block, swelling
 * in the last ticks and flashing white.
 */
public class PrimedExplosiveRenderer extends EntityRenderer<PrimedExplosiveEntity, TntRenderState> {
	private static final float SWELL_TICKS = 10.0F;

	private final BlockModelResolver blockModelResolver;

	public PrimedExplosiveRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.shadowRadius = 0.5F;
		this.blockModelResolver = context.getBlockModelResolver();
	}

	@Override
	public void submit(TntRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0.0F, 0.5F, 0.0F);
		if (state.fuseRemainingInTicks < SWELL_TICKS) {
			float scale = TntRenderer.getSwellAmount(state.fuseRemainingInTicks);
			pose.scale(scale, scale, scale);
		}
		pose.rotateDegrees(Axis.YP, -90.0F);
		pose.translate(-0.5F, -0.5F, 0.5F);
		pose.rotateDegrees(Axis.YP, 90.0F);
		if (!state.blockState.isEmpty()) {
			TntMinecartRenderer.submitWhiteSolidBlock(state.blockState, pose, collector, state.lightCoords,
					TntRenderer.isLit(state.fuseRemainingInTicks), state.outlineColor);
		}
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}

	@Override
	public TntRenderState createRenderState() {
		return new TntRenderState();
	}

	@Override
	public void extractRenderState(PrimedExplosiveEntity entity, TntRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.fuseRemainingInTicks = entity.getFuse() - partialTick + 1.0F;
		blockModelResolver.update(state.blockState, entity.getBlockState(), TntRenderer.BLOCK_DISPLAY_CONTEXT);
	}
}
