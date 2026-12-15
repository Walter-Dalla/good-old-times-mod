package com.goodoldtimes.client.forestry;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.forestry.BioGeneratorGeometry.Facing;
import com.goodoldtimes.client.forestry.FactoryMachineGeometry.Tanks;
import com.goodoldtimes.forestry.FactoryMachineBlock;
import com.goodoldtimes.forestry.FactoryMachineBlockEntity;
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
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws a whole Forestry processing machine (its block model only gives the particle): the two
 * plates from {@code <machine>_base} and the two tank boxes, each in the sheet of its level, laid
 * on their side and turned to the block's facing, as {@link BioGeneratorRenderer} does. One
 * renderer is built for each machine, with its registry path and the tanks it has; boxes, levels
 * and sheet names come from {@link FactoryMachineGeometry}.
 */
public class FactoryMachineRenderer implements BlockEntityRenderer<FactoryMachineBlockEntity, FactoryMachineRenderer.State> {
	private static final int SHEET_WIDTH = 64;
	private static final int SHEET_HEIGHT = 32;

	private static final ModelPart LOWER_PLATE = part(FactoryMachineGeometry.LOWER_PLATE);
	private static final ModelPart UPPER_PLATE = part(FactoryMachineGeometry.UPPER_PLATE);
	private static final ModelPart RESOURCE_TANK = part(FactoryMachineGeometry.RESOURCE_TANK);
	private static final ModelPart PRODUCT_TANK = part(FactoryMachineGeometry.PRODUCT_TANK);

	private final Identifier baseSheet;
	private final Identifier[] resourceSheets = new Identifier[FactoryMachineGeometry.TANK_LEVELS];
	private final Identifier[] productSheets = new Identifier[FactoryMachineGeometry.TANK_LEVELS];

	/**
	 * @param machine the registry path of the machine, the start of its sheets' names
	 * @param tanks the tanks that show their level
	 */
	FactoryMachineRenderer(String machine, Tanks tanks) {
		baseSheet = sheet(FactoryMachineGeometry.baseSheet(machine));
		for (int level = 0; level < FactoryMachineGeometry.TANK_LEVELS; level++) {
			resourceSheets[level] = sheet(FactoryMachineGeometry.resourceSheet(machine, tanks, level));
			productSheets[level] = sheet(FactoryMachineGeometry.productSheet(machine, tanks, level));
		}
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
	public void extractRenderState(FactoryMachineBlockEntity machine, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(machine, state, partialTicks, cameraPosition, breakProgress);
		state.facing = FactoryMachineGeometry.facing(machine.getBlockState().getValueOrElse(FactoryMachineBlock.FACING, Direction.WEST).name());
		state.resourceLevel = BioGeneratorGeometry.tankLevel(machine.resourceLook().level());
		state.productLevel = BioGeneratorGeometry.tankLevel(machine.productLook().level());
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		// Applied to the boxes in reverse: first laid on their side, then turned clockwise seen from above.
		poseStack.rotateAround(Axis.YN.rotationDegrees(state.facing.turnDegrees()), 0.5F, 0.5F, 0.5F);
		poseStack.rotateAround(Axis.ZP.rotationDegrees(BioGeneratorGeometry.QUARTER), 0.5F, 0.5F, 0.5F);
		int light = state.lightCoords;
		submit(collector, LOWER_PLATE, poseStack, baseSheet, light);
		submit(collector, UPPER_PLATE, poseStack, baseSheet, light);
		submit(collector, RESOURCE_TANK, poseStack, resourceSheets[state.resourceLevel], light);
		submit(collector, PRODUCT_TANK, poseStack, productSheets[state.productLevel], light);
		poseStack.popPose();
	}

	/** A part with its own sheet, whose transparent pixels are cut out. */
	private static void submit(SubmitNodeCollector collector, ModelPart part, PoseStack poseStack, Identifier sheet, int light) {
		collector.submitModelPart(part, poseStack, RenderTypes.entityCutout(sheet), light, OverlayTexture.NO_OVERLAY, null);
	}

	public static final class State extends BlockEntityRenderState {
		public Facing facing = Facing.WEST;
		/** The look of each tank, 0 (empty) to 4 (maximum). */
		public int resourceLevel;
		public int productLevel;
	}
}
