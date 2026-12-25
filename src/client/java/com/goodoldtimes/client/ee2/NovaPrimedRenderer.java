package com.goodoldtimes.client.ee2;

import com.goodoldtimes.ee2.Ee2Nova;
import com.goodoldtimes.ee2.NovaPrimedEntity;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.TntRenderer;
import net.minecraft.client.renderer.entity.state.TntRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Draws a lit nova: its block, swelling in the last ten ticks, with a white flash that grows as the fuse burns. */
public class NovaPrimedRenderer extends EntityRenderer<NovaPrimedEntity, NovaPrimedRenderer.State> {
	private static final float SWELL_TICKS = 10;
	/** The share of white of the game's strongest white overlay. */
	private static final float FULL_OVERLAY = 0.75F;

	private final BlockModelResolver blockModelResolver;

	/** What the game keeps of its lit TNT, and the flash. */
	public static final class State extends TntRenderState {
		/** Share of white over the block, 0 to 0.8. */
		private float flash;
	}

	public NovaPrimedRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.shadowRadius = 0.5F;
		this.blockModelResolver = context.getBlockModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(NovaPrimedEntity entity, State state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.fuseRemainingInTicks = entity.getFuse() - partialTick + 1;
		state.flash = entity.getFuse() / 5 % 2 == 0 ? Math.clamp((1 - state.fuseRemainingInTicks / 100) * 0.8F, 0, 0.8F) : 0;
		blockModelResolver.update(state.blockState, Ee2Nova.block(entity.nova()).defaultBlockState(), TntRenderer.BLOCK_DISPLAY_CONTEXT);
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0, state.boundingBoxHeight / 2, 0);
		if (state.fuseRemainingInTicks < SWELL_TICKS) {
			float scale = 1 + TntRenderer.getSwellAmount(state.fuseRemainingInTicks);
			pose.scale(scale, scale, scale);
		}
		pose.translate(-0.5F, -0.5F, -0.5F);
		int overlay = OverlayTexture.pack(Math.min(1, state.flash / FULL_OVERLAY), false);
		state.blockState.submit(pose, collector, state.lightCoords, overlay, state.outlineColor);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}
}
