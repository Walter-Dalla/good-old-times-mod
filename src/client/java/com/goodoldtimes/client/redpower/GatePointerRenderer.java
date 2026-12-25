package com.goodoldtimes.client.redpower;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import com.goodoldtimes.client.redpower.GateGeometry.Picture;
import com.goodoldtimes.client.redpower.GateGeometry.Point;
import com.goodoldtimes.client.redpower.GateGeometry.Quad;
import com.goodoldtimes.redpower.GateBlockEntity;
import com.goodoldtimes.redpower.GateCore;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.logic.GateKind;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The pointer of the timer, the sequencer and the state cell, turned in each frame; every other gate has nothing here. */
final class GatePointerRenderer implements BlockEntityRenderer<GateBlockEntity, GatePointerRenderer.State> {
	private final SpriteGetter sprites;

	GatePointerRenderer(BlockEntityRendererProvider.Context context) {
		sprites = context.sprites();
	}

	/** Where the pointer is in this frame. */
	static final class State extends BlockEntityRenderState {
		private final Matrix4f place = new Matrix4f();
		private boolean hasPointer;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(GateBlockEntity host, State state, float partialTick, Vec3 camera, @Nullable CrumblingOverlay breaking) {
		BlockEntityRenderer.super.extractRenderState(host, state, partialTick, camera, breaking);
		Level level = host.getLevel();
		state.hasPointer = false;
		if (level != null && host.getRenderData() instanceof MicroHostBlockEntity.CoreRenderData data && data.core() instanceof GateCore.View gate
				&& GatePointer.moves(gate.kind())) {
			float partial = gate.kind() == GateKind.SEQUENCER && isDayStopped(level) ? 0 : partialTick;
			double turns = GatePointer.turns(gate.kind(), gate.flags(), gate.config(), gate.start(), gate.interval(), gate.running(), level.getGameTime(),
					level.getOverworldClockTime(), partial);
			GatePointerPlace.put(state.place, gate.kind(), gate.config(), turns, gate.face(), gate.rotation());
			state.hasPointer = true;
		}
	}

	/** Then the pointer of a sequencer stands still, instead of shaking within a tick. */
	private static boolean isDayStopped(Level level) {
		return level.registryAccess().get(WorldClocks.OVERWORLD).map(clock -> level.clockManager().getInstance(clock).isPaused()).orElse(false);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (!state.hasPointer) {
			return;
		}
		int light = state.lightCoords;
		TextureAtlasSprite stone = sprites.get(GateDraw.sprite(Picture.SMOOTH_STONE));
		poseStack.pushPose();
		poseStack.mulPose(state.place);
		collector.submitCustomGeometry(poseStack, GateDraw.sprite(Picture.SMOOTH_STONE).renderType(RenderTypes::entitySolid), (pose, out) -> {
			for (Quad quad : GatePointerPlace.SHAPE) {
				for (Point point : quad.points()) {
					// Its light is its own: every face has the normal of one that looks up.
					out.addVertex(pose, (float) point.x(), (float) point.y(), (float) point.z()).setColor(GateDraw.argb(quad))
							.setUv(stone.getU((float) point.u()), stone.getV((float) point.v())).setOverlay(OverlayTexture.NO_OVERLAY)
							.setLight(light).setNormal(0, 1, 0);
				}
			}
		});
		poseStack.popPose();
	}
}
