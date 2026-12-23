package com.goodoldtimes.client.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import com.goodoldtimes.client.portalgun.PortalView;
import com.mojang.blaze3d.pipeline.RenderTarget;

import net.minecraft.client.TextureFilteringMethod;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.state.GameRenderState;

/**
 * What a second drawing of the world from another place needs of {@code GameRenderer}. The game does
 * two things in {@code render()}, before {@code renderLevel()}, that the capture of
 * {@link PortalView}, which calls {@code renderLevel()} alone, would miss: it writes the camera's
 * position to the global uniform the terrain is placed by, and it redraws the lightmap when the
 * extraction asked for it (the request is spent by the capture's extraction, not repeated).
 */
@Mixin(GameRenderer.class)
abstract class PortalViewTargetMixin {
	@Shadow
	@Final
	private GameRenderState gameRenderState;
	@Shadow
	@Final
	private GlobalSettingsUniform globalSettingsUniform;
	@Shadow
	@Final
	private Lightmap lightmap;

	@Shadow
	private boolean renderBlockOutline;

	/** A capture's drawing, with what {@code render()} would have done first, and no outline of the block looked at. */
	@WrapMethod(method = "renderLevel")
	private void goodOldTimes$drawCapture(Operation<Void> original) {
		if (!PortalView.capturing()) {
			original.call();
			return;
		}
		GameRenderState state = gameRenderState;
		globalSettingsUniform.update(state.windowRenderState.width, state.windowRenderState.height, state.optionsRenderState.glintStrength,
				state.levelRenderState.gameTime, state.levelRenderState.worldPartialTicks, state.optionsRenderState.menuBackgroundBlurriness,
				state.levelRenderState.cameraRenderState.pos, state.optionsRenderState.textureFiltering == TextureFilteringMethod.RGSS);
		lightmap.render(state.lightmapRenderState);
		boolean outline = renderBlockOutline;
		renderBlockOutline = false;
		try {
			original.call();
		} finally {
			renderBlockOutline = outline;
		}
	}

	/** During a capture the world is drawn into the view's scratch target. */
	@ModifyReturnValue(method = "mainRenderTarget", at = @At("RETURN"))
	private RenderTarget goodOldTimes$captureTarget(RenderTarget main) {
		RenderTarget view = PortalView.captureTarget();
		return view == null ? main : view;
	}
}
