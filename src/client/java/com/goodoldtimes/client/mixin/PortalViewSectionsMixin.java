package com.goodoldtimes.client.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.goodoldtimes.client.portalgun.PortalViewSections;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.CameraRenderState;

/**
 * Lets the view through a portal see the terrain from its exit. The game has one visibility graph; the
 * graphs of {@link PortalViewSections} hear all that this one is told and answer in its place during a
 * capture.
 */
@Mixin(SectionOcclusionGraph.class)
abstract class PortalViewSectionsMixin implements PortalViewSections.Knowledge {
	@Shadow
	@Final
	private LongOpenHashSet loadedChunks;
	@Shadow
	@Final
	private LongOpenHashSet emptySections;

	@Override
	public LongOpenHashSet goodOldTimes$loadedChunks() {
		return loadedChunks;
	}

	@Override
	public LongOpenHashSet goodOldTimes$emptySections() {
		return emptySections;
	}

	@Inject(method = "addSectionsInFrustum", at = @At("HEAD"), cancellable = true)
	private void goodOldTimes$seenFromTheExit(Frustum frustum, List<RenderSection> visible, List<RenderSection> nearby, CallbackInfo info) {
		if (PortalViewSections.answer((SectionOcclusionGraph) (Object) this, frustum, visible, nearby)) {
			info.cancel();
		}
	}

	@Inject(method = "updateLoadedChunks", at = @At("HEAD"))
	private void goodOldTimes$tellLoadedChunks(LongOpenHashSet added, LongOpenHashSet removed, CallbackInfo info) {
		PortalViewSections.loadedChunks((SectionOcclusionGraph) (Object) this, added, removed);
	}

	@Inject(method = "updateEmptySections", at = @At("HEAD"))
	private void goodOldTimes$tellEmptySections(LongOpenHashSet added, LongOpenHashSet removed, CallbackInfo info) {
		PortalViewSections.emptySections((SectionOcclusionGraph) (Object) this, added, removed);
	}

	@Inject(method = "schedulePropagationFrom", at = @At("HEAD"))
	private void goodOldTimes$tellBuilt(RenderSection section, CallbackInfo info) {
		PortalViewSections.built((SectionOcclusionGraph) (Object) this, section);
	}

	/**
	 * A graph is grown on another thread, which reads the camera's state when it gets to it. The game has one
	 * such state for the player's frame and for the captures: without a copy, a graph could be grown from the
	 * place of the other camera.
	 */
	@ModifyVariable(method = "scheduleFullUpdate", at = @At("HEAD"), argsOnly = true)
	private CameraRenderState goodOldTimes$cameraOfItsOwn(CameraRenderState shared) {
		CameraRenderState own = new CameraRenderState();
		own.blockPos = shared.blockPos.immutable();
		own.pos = shared.pos;
		own.smartCull = shared.smartCull;
		return own;
	}
}
