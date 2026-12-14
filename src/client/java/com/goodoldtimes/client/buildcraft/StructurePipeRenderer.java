package com.goodoldtimes.client.buildcraft;

import java.util.List;

import com.goodoldtimes.buildcraft.GenericPipeBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the wires and the gate of a structure pipe, which carries nothing else ({@link PipeOverlayRenderer}). */
public class StructurePipeRenderer implements BlockEntityRenderer<GenericPipeBlockEntity, StructurePipeRenderer.State> {
	public StructurePipeRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(GenericPipeBlockEntity pipe, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(pipe, state, partialTicks, cameraPosition, breakProgress);
		state.overlay = PipeOverlayRenderer.extract(pipe);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		PipeOverlayRenderer.submit(state.overlay, poseStack, collector, state.lightCoords);
	}

	public static final class State extends BlockEntityRenderState {
		public List<PipeOverlayRenderer.Part> overlay = List.of();
	}
}
