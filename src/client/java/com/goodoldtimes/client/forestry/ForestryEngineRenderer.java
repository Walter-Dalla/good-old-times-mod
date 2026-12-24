package com.goodoldtimes.client.forestry;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.core.UprightTurn;
import com.goodoldtimes.forestry.ForestryEngineBlock;
import com.goodoldtimes.forestry.ForestryEngineBlockEntity;
import com.goodoldtimes.forestry.ForestryEngineKind;
import com.goodoldtimes.forestry.energy.HeatStage;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the moving parts of the three Forestry engines, turned to the block's facing: the piston
 * pushed along the facing by the stroke, the bellows slices under it and the trunk in the sheet
 * of the heat stage. The block model ({@code block/<kind>_base}) already draws the boiler.
 * <p>
 * The parts are laid out pointing up by {@link ForestryEngineGeometry}, and the pose turns them
 * about the block's centre ({@link UprightTurn}, as the block state turns the boiler). Each part takes a whole 64 x 32 sheet of {@code textures/block/}
 * ({@code <kind>_piston}, {@code <kind>_extension}, {@code forestry_engine_trunk_<stage>}) from
 * its corner, in the cube layout; the transparent pixels of a sheet are cut out.
 */
public class ForestryEngineRenderer implements BlockEntityRenderer<ForestryEngineBlockEntity, ForestryEngineRenderer.State> {
	private static final int SHEET_WIDTH = 64;
	private static final int SHEET_HEIGHT = 32;
	private static final float PIXEL = 1.0F / ForestryEngineGeometry.BLOCK;

	static final ModelPart PISTON = part(ForestryEngineGeometry.PISTON);
	static final ModelPart SLICE = part(ForestryEngineGeometry.SLICE);
	static final ModelPart TRUNK = part(ForestryEngineGeometry.TRUNK);
	private static final Map<ForestryEngineKind, Identifier> PISTON_SHEETS = new EnumMap<>(ForestryEngineKind.class);
	private static final Map<ForestryEngineKind, Identifier> SLICE_SHEETS = new EnumMap<>(ForestryEngineKind.class);
	private static final Map<HeatStage, Identifier> TRUNK_SHEETS = new EnumMap<>(HeatStage.class);

	static {
		for (ForestryEngineKind kind : ForestryEngineKind.values()) {
			PISTON_SHEETS.put(kind, sheet(kind.id() + "_piston"));
			SLICE_SHEETS.put(kind, sheet(kind.id() + "_extension"));
		}
		for (HeatStage stage : HeatStage.values()) {
			TRUNK_SHEETS.put(stage, sheet(ForestryEngineGeometry.trunkSheet(stage)));
		}
	}

	public ForestryEngineRenderer(BlockEntityRendererProvider.Context context) {
	}

	private static Identifier sheet(String name) {
		return GoodOldTimes.id("textures/block/" + name + ".png");
	}

	/** One box {x0, y0, z0, x1, y1, z1} in pixels, its texture at (0, 0) of a 64 x 32 sheet. */
	private static ModelPart part(float[] box) {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("box", CubeListBuilder.create().texOffs(0, 0)
				.addBox(box[0], box[1], box[2], box[3] - box[0], box[4] - box[1], box[5] - box[2]), PartPose.ZERO);
		return LayerDefinition.create(mesh, SHEET_WIDTH, SHEET_HEIGHT).bakeRoot();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(ForestryEngineBlockEntity engine, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(engine, state, partialTicks, cameraPosition, breakProgress);
		state.kind = engine.kind();
		state.facing = engine.getBlockState().getValueOrElse(ForestryEngineBlock.FACING, Direction.WEST);
		state.stage = engine.stage();
		state.boxes = ForestryEngineGeometry.boxes(engine.progress());
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.rotateAround(UprightTurn.rotation(state.facing), 0.5F, 0.5F, 0.5F);
		for (ForestryEngineGeometry.Box box : state.boxes) {
			poseStack.pushPose();
			poseStack.translate(0.0F, box.offset() * PIXEL, 0.0F);
			switch (box.part()) {
				case BOILER -> {
					// the block model draws it
				}
				case PISTON -> submit(collector, PISTON, poseStack, PISTON_SHEETS.get(state.kind), state.lightCoords);
				case SLICE -> submit(collector, SLICE, poseStack, SLICE_SHEETS.get(state.kind), state.lightCoords);
				case TRUNK -> submit(collector, TRUNK, poseStack, TRUNK_SHEETS.get(state.stage), state.lightCoords);
			}
			poseStack.popPose();
		}
		poseStack.popPose();
	}

	/** A part with its own sheet (the UV mapping is the identity). */
	private static void submit(SubmitNodeCollector collector, ModelPart part, PoseStack poseStack, Identifier sheet, int light) {
		collector.submitModelPart(part, poseStack, RenderTypes.entityCutout(sheet), light, OverlayTexture.NO_OVERLAY, null);
	}

	public static final class State extends BlockEntityRenderState {
		public ForestryEngineKind kind = ForestryEngineKind.PEAT_FIRED;
		public Direction facing = Direction.WEST;
		public HeatStage stage = HeatStage.COOL;
		/** The boxes of the stroke's progress. */
		List<ForestryEngineGeometry.Box> boxes = List.of();
	}
}
