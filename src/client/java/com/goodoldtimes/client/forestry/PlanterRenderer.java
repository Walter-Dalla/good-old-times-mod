package com.goodoldtimes.client.forestry;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.forestry.PlanterGeometry.Box;
import com.goodoldtimes.forestry.PlanterBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws a whole Forestry planter (its block model only gives the particle): the four boxes of
 * {@link PlanterGeometry}, each over its own skin {@code <planter>_<part>}. One renderer serves the
 * seven planters, and nothing in it moves.
 */
public class PlanterRenderer implements BlockEntityRenderer<PlanterBlockEntity, PlanterRenderer.State> {
	private static final List<Part> PARTS = parts(PlanterGeometry.boxes());

	/** A box of a planter or of a mill, baked. */
	record Part(Box box, ModelPart model) {
		/** Draws the box over {@code skin}, whose transparent pixels are cut out. */
		void submit(SubmitNodeCollector collector, PoseStack poseStack, Identifier skin, int light) {
			poseStack.pushPose();
			poseStack.rotateAround(Axis.YP.rotationDegrees(box.turn().degreesAboutY()), 0.5F, 0.5F, 0.5F);
			poseStack.rotateAround(Axis.ZP.rotationDegrees(box.turn().degreesAboutZ()), 0.5F, 0.5F, 0.5F);
			collector.submitModelPart(model, poseStack, RenderTypes.entityCutout(skin), light, OverlayTexture.NO_OVERLAY, null);
			poseStack.popPose();
		}
	}

	static List<Part> parts(List<Box> boxes) {
		return boxes.stream().map(box -> new Part(box, bake(box))).toList();
	}

	/** The box before its turn: the turn belongs to the pose, so that the skin unwraps as in 1.2.5. */
	private static ModelPart bake(Box box) {
		float[] model = box.model();
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("box", CubeListBuilder.create().texOffs(box.textureU(), box.textureV())
				.addBox(model[0], model[1], model[2], model[3] - model[0], model[4] - model[1], model[5] - model[2]), PartPose.ZERO);
		return LayerDefinition.create(mesh, PlanterGeometry.SKIN_WIDTH, PlanterGeometry.SKIN_HEIGHT).bakeRoot();
	}

	/** The registry path of the block, the start of its skins' names. */
	static String blockId(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
	}

	/** @param part the end of the skin's name */
	static Identifier skin(String blockId, String part) {
		return GoodOldTimes.id("textures/block/" + blockId + "_" + part + ".png");
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PlanterBlockEntity planter, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(planter, state, partialTicks, cameraPosition, breakProgress);
		state.blockId = blockId(planter.getBlockState());
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		for (Part part : PARTS) {
			part.submit(collector, poseStack, skin(state.blockId, part.box().part()), state.lightCoords);
		}
	}

	public static final class State extends BlockEntityRenderState {
		/** The registry path of the planter. */
		public String blockId = "";
	}
}
