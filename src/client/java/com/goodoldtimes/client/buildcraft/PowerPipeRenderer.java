package com.goodoldtimes.client.buildcraft;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.PowerPipeBlockEntity;
import com.goodoldtimes.buildcraft.transport.PowerPipeRule;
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
 */
public class PowerPipeRenderer implements BlockEntityRenderer<PowerPipeBlockEntity, PowerPipeRenderer.State> {
	/** Side of the bar at stage 0, in blocks. */
	static final float MIN_SIZE = 0.005F;
	/** Half-side added per stage: the core's half-side over the stages. */
	static final float UNIT = (0.5F - MIN_SIZE) / 2.0F / PowerPipeRule.DISPLAY_STAGES;
	private static final SpriteId SPRITE = Sheets.BLOCKS_MAPPER.apply(GoodOldTimes.id("pipe_power"));

	private final TextureAtlasSprite sprite;

	public PowerPipeRenderer(BlockEntityRendererProvider.Context context) {
		this.sprite = context.sprites().get(SPRITE);
	}

	/** The bar of {@code face} at {@code stage}: {x0, y0, z0, x1, y1, z1}. */
	static float[] bar(Direction face, int stage) {
		float half = MIN_SIZE / 2.0F + UNIT * stage;
		float[] min = {0.5F - half, 0.5F - half, 0.5F - half};
		float[] max = {0.5F + half, 0.5F + half, 0.5F + half};
		int axis = face.getAxis().ordinal();
		if (face.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
			max[axis] = 1.0F;
		} else {
			min[axis] = 0.0F;
		}
		return new float[] {min[0], min[1], min[2], max[0], max[1], max[2]};
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PowerPipeBlockEntity pipe, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(pipe, state, partialTicks, cameraPosition, breakProgress);
		state.bars = new ArrayList<>();
		for (Direction face : Direction.values()) {
			int stage = pipe.displayStage(face);
			if (stage >= 0) {
				state.bars.add(bar(face, stage));
			}
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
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
	}
}
