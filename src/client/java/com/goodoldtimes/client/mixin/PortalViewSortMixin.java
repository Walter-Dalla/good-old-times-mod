package com.goodoldtimes.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.goodoldtimes.client.portalgun.PortalView;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.world.phys.Vec3;

/**
 * Keeps the faces of water, glass and ice sorted for the player while the world is drawn for the view
 * through a portal. The game holds one place to sort for: the block it last sorted at, and the camera's
 * place that its worker threads read when a sort runs. Two cameras in one frame would sort every such
 * section again and again, and the player could see an order made for the other camera. A capture changes
 * neither, so its image shows these faces in the player's order.
 */
@Mixin(LevelRenderer.class)
abstract class PortalViewSortMixin {
	@Inject(method = "scheduleTranslucentSectionResort", at = @At("HEAD"), cancellable = true)
	private void goodOldTimes$sortForThePlayer(Vec3 camera, CallbackInfo info) {
		if (PortalView.capturing()) {
			info.cancel();
		}
	}

	@WrapWithCondition(method = "repositionCamera", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher;setCameraPosition(Lnet/minecraft/world/phys/Vec3;)V"))
	private boolean goodOldTimes$workForThePlayer(SectionRenderDispatcher dispatcher, Vec3 camera) {
		return !PortalView.capturing();
	}
}
