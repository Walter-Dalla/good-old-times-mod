package com.goodoldtimes.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.goodoldtimes.client.portalgun.PortalView;

import net.minecraft.client.RotatingSectionStorage;
import net.minecraft.core.SectionPos;

/**
 * Keeps the game's two grids of terrain sections (the drawn ones and the ones to rebuild) centred on the
 * player while the world is drawn for the view through a portal. The game centres them on the camera, and
 * a section that leaves the grid at one side loses its mesh: two cameras in one frame would throw meshes
 * away every frame. For both callers "false" is "the centre did not move".
 */
@Mixin(RotatingSectionStorage.class)
abstract class PortalViewSectionGridMixin {
	@Inject(method = "repositionCenter", at = @At("HEAD"), cancellable = true)
	private void goodOldTimes$stayOnThePlayer(SectionPos centre, CallbackInfoReturnable<Boolean> info) {
		if (PortalView.capturing()) {
			info.setReturnValue(false);
		}
	}
}
