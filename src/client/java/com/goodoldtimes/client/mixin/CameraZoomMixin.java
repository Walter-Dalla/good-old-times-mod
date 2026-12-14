package com.goodoldtimes.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;

import com.goodoldtimes.client.portalgun.PortalGunZoom;

import net.minecraft.client.Camera;

/**
 * The Portal Gun zoom narrows the camera's field of view. The game computes it in one private
 * method; the zoom changes only the value it returns, after the game's own changes (sprint, fluid,
 * death), and leaves it untouched while there is no zoom.
 */
@Mixin(Camera.class)
abstract class CameraZoomMixin {
	@ModifyReturnValue(method = "calculateFov", at = @At("RETURN"))
	private float goodOldTimes$portalGunZoom(float fov, @Local(argsOnly = true) float partialTick) {
		return PortalGunZoom.fov(fov, partialTick);
	}
}
