package com.goodoldtimes.client.buildcraft;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.PowerPipeBlockEntity;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the power flowing in a power pipe, as the 1.2.5 pipe renderer: for each face whose
 * display stage is 0 or more, a square bar from that face to just past the centre, textured by
 * {@code block/pipe_power}. The bar's side grows with the stage, from 0.005 block at stage 0 by
 * equal steps to just under 0.5 block, the pipe's core, at the last stage.
 * <p>
 * The pipe's wires and gate are drawn too ({@link PipeOverlayRenderer}).
 */
public class PowerPipeRenderer implements BlockEntityRenderer<PowerPipeBlockEntity, PowerPipeRenderer.State> {
	private static final MjSide[] SIDES = MjSide.values();
	private static final SpriteId SPRITE = Sheets.BLOCKS_MAPPER.apply(GoodOldTimes.id("pipe_power"));

	private final TextureAtlasSprite sprite;

	public PowerPipeRenderer(BlockEntityRendererProvider.Context context) {
		this.sprite = context.sprites().get(SPRITE);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PowerPipeBlockEntity pipe, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(pipe, state, partialTicks, cameraPosition, breakProgress);
		state.overlay = PipeOverlayRenderer.extract(pipe);
		state.bars = new ArrayList<>();
		for (Direction face : Direction.values()) {
			int stage = pipe.displayStage(face);
			if (stage >= 0) {
				state.bars.add(PipeRenderGeometry.powerBar(SIDES[face.ordinal()], stage));
			}
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		PipeOverlayRenderer.submit(state.overlay, poseStack, collector, state.lightCoords);
		if (state.bars.isEmpty()) {
			return;
		}
		List<float[]> bars = state.bars;
		int light = state.lightCoords;
		TextureAtlasSprite texture = sprite;
		RenderType renderType = SPRITE.renderType(RenderTypes::entityCutout);
		collector.submitCustomGeometry(poseStack, renderType, (pose, out) -> {
			for (float[] bar : bars) {
				FluidPipeRenderer.box(pose, out, texture, -1, light, bar);
			}
		});
	}

	public static final class State extends BlockEntityRenderState {
		public List<float[]> bars = List.of();
		public List<PipeOverlayRenderer.Part> overlay = List.of();
	}
}
