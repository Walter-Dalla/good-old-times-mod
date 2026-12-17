package com.goodoldtimes.client.forestry;

import java.util.List;

import com.goodoldtimes.client.forestry.PlanterRenderer.Part;
import com.goodoldtimes.forestry.MillBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws a whole Forestry mill (its block model only gives the particle), turned the same way for every
 * placement: pedestal, column in the skin of its charge, extension, and the two blades sliding apart
 * and back once per turn. Boxes and movement come from {@link MillGeometry}, the drawing of a box from
 * {@link PlanterRenderer}.
 */
public class MillRenderer implements BlockEntityRenderer<MillBlockEntity, MillRenderer.State> {
	private static final float SIXTEENTHS = 16.0F;

	private static final List<Part> PARTS = PlanterRenderer.parts(MillGeometry.boxes());

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(MillBlockEntity mill, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(mill, state, partialTicks, cameraPosition, breakProgress);
		state.blockId = PlanterRenderer.blockId(mill.getBlockState());
		state.charge = mill.charge();
		state.progress = mill.progress();
		state.speed = mill.speed();
		state.partialTick = partialTicks;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		float travel = MillGeometry.bladeTravel(MillGeometry.drawnProgress(state.progress, state.speed, state.partialTick)) / SIXTEENTHS;
		for (Part part : PARTS) {
			String name = part.box().part();
			switch (name) {
				case "column" -> submit(part, MillGeometry.column(state.charge), 0.0F, state, poseStack, collector);
				case "blade1" -> submit(part, name, MillGeometry.BLADE1_SENSE * travel, state, poseStack, collector);
				case "blade2" -> submit(part, name, MillGeometry.BLADE2_SENSE * travel, state, poseStack, collector);
				default -> submit(part, name, 0.0F, state, poseStack, collector);
			}
		}
	}

	/** @param x how far the part is from its rest along the world's x, in blocks */
	private static void submit(Part part, String skin, float x, State state, PoseStack poseStack, SubmitNodeCollector collector) {
		poseStack.pushPose();
		poseStack.translate(x, 0.0F, 0.0F);
		part.submit(collector, poseStack, PlanterRenderer.skin(state.blockId, skin), state.lightCoords);
		poseStack.popPose();
	}

	public static final class State extends BlockEntityRenderState {
		/** The registry path of the mill. */
		public String blockId = "";
		/** 0 to {@link MillGeometry#MAX_CHARGE}: the skin of the column. */
		public int charge;
		/** Part of the turn done at the last tick, 0 to 1. */
		public float progress;
		/** What one update adds to the progress; 0 at rest. */
		public float speed;
		public float partialTick;
	}
}
