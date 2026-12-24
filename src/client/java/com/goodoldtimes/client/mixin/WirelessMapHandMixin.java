package com.goodoldtimes.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.goodoldtimes.client.wirelessredstone.MapOverlay;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;

/**
 * The layer of the wireless map goes over the map in the hand, and only there: an item frame draws its
 * map elsewhere. One hand or two, the game draws the map in the one private method below, 26.4, whose
 * boolean is true for the main hand:
 * <pre>
 * private void submitMap(PoseStack, SubmitNodeCollector, int, boolean, FirstPersonHandsAndItemsRenderState);
 *   120: ifeq          139
 *   127: invokevirtual Minecraft.getMapRenderer:()Lnet/minecraft/client/renderer/MapRenderer;
 *   136: invokevirtual MapRenderer.submit:(Lnet/minecraft/client/renderer/state/MapRenderState;...ZI)V
 *   139: return
 * </pre>
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class WirelessMapHandMixin {
	@Inject(method = "submitMap", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/client/renderer/MapRenderer;submit(Lnet/minecraft/client/renderer/state/MapRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ZI)V"))
	private void goodOldTimes$wirelessMapLayer(PoseStack poseStack, SubmitNodeCollector collector, int light, boolean isMainHand,
			FirstPersonHandsAndItemsRenderState state, CallbackInfo info) {
		MapOverlay.submit(isMainHand ? state.mainHandItem : state.offHandItem, poseStack, collector, light);
	}
}
