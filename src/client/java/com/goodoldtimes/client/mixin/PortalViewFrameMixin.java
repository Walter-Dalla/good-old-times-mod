package com.goodoldtimes.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.goodoldtimes.client.portalgun.PortalView;

import net.minecraft.client.Minecraft;

/**
 * The view through a linked portal is drawn once per frame, right before the frame's own camera
 * update: the frame that follows puts the camera back on the player and draws on the main target
 * as if nothing had happened.
 */
@Mixin(Minecraft.class)
abstract class PortalViewFrameMixin {
	@Inject(method = "renderFrame", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/GameRenderer;update(Lnet/minecraft/client/DeltaTracker;)V"))
	private void goodOldTimes$portalView(CallbackInfo info) {
		PortalView.frame();
	}
}
