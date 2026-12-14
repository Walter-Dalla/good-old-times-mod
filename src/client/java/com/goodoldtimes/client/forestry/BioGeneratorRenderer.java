package com.goodoldtimes.client.forestry;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.forestry.BioGeneratorGeometry.Facing;
import com.goodoldtimes.forestry.BioGeneratorBlock;
import com.goodoldtimes.forestry.BioGeneratorBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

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
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the whole bio generator (its block model only gives the particle): the two plates from
 * {@code bio_generator_base}, the resource tank in the sheet of its level and the product tank
 * always empty, laid on their side and turned to the block's facing.
 * <p>
 * The boxes are written upright by {@link BioGeneratorGeometry}; the pose lays them down (a quarter
 * turn about Z) and turns them clockwise about the block's centre by the facing. Each box takes a
 * whole 64 x 32 sheet of {@code textures/block/} from its corner, in the cube layout; the
 * transparent pixels of a sheet are cut out.
 */
public class BioGeneratorRenderer implements BlockEntityRenderer<BioGeneratorBlockEntity, BioGeneratorRenderer.State> {
	private static final int SHEET_WIDTH = 64;
	private static final int SHEET_HEIGHT = 32;
	private static final int TANK_LEVELS = 5;

	private static final ModelPart LOWER_PLATE = part(BioGeneratorGeometry.LOWER_PLATE);
	private static final ModelPart UPPER_PLATE = part(BioGeneratorGeometry.UPPER_PLATE);
	private static final ModelPart RESOURCE_TANK = part(BioGeneratorGeometry.RESOURCE_TANK);
	private static final ModelPart PRODUCT_TANK = part(BioGeneratorGeometry.PRODUCT_TANK);
	private static final Identifier BASE_SHEET = sheet("bio_generator_base");
	private static final Identifier PRODUCT_SHEET = sheet("bio_generator_tank_product_empty");
	private static final Identifier[] RESOURCE_SHEETS = new Identifier[TANK_LEVELS];

	static {
		for (int level = 0; level < TANK_LEVELS; level++) {
			RESOURCE_SHEETS[level] = sheet(BioGeneratorGeometry.tankSheet(level));
		}
	}

	public BioGeneratorRenderer(BlockEntityRendererProvider.Context context) {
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

	/** The geometry's facing of a horizontal direction; west for any other. */
	private static Facing facing(Direction direction) {
		return switch (direction) {
			case NORTH -> Facing.NORTH;
			case EAST -> Facing.EAST;
			case SOUTH -> Facing.SOUTH;
			default -> Facing.WEST;
		};
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(BioGeneratorBlockEntity generator, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(generator, state, partialTicks, cameraPosition, breakProgress);
		state.facing = facing(generator.getBlockState().getValueOrElse(BioGeneratorBlock.FACING, Direction.WEST));
		state.tankLevel = Math.clamp(generator.tankLevel(), 0, TANK_LEVELS - 1);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		// Applied to the boxes in reverse: first laid on their side, then turned clockwise seen from above.
		poseStack.rotateAround(Axis.YN.rotationDegrees(state.facing.turnDegrees()), 0.5F, 0.5F, 0.5F);
		poseStack.rotateAround(Axis.ZP.rotationDegrees(BioGeneratorGeometry.QUARTER), 0.5F, 0.5F, 0.5F);
		int light = state.lightCoords;
		RenderType base = RenderTypes.entityCutout(BASE_SHEET);
		submit(collector, LOWER_PLATE, poseStack, base, light);
		submit(collector, UPPER_PLATE, poseStack, base, light);
		submit(collector, RESOURCE_TANK, poseStack, RenderTypes.entityCutout(RESOURCE_SHEETS[state.tankLevel]), light);
		submit(collector, PRODUCT_TANK, poseStack, RenderTypes.entityCutout(PRODUCT_SHEET), light);
		poseStack.popPose();
	}

	/** A part with its own sheet (the UV mapping is the identity). */
	private static void submit(SubmitNodeCollector collector, ModelPart part, PoseStack poseStack, RenderType renderType, int light) {
		collector.submitModelPart(part, poseStack, renderType, light, OverlayTexture.NO_OVERLAY, null);
	}

	public static final class State extends BlockEntityRenderState {
		public Facing facing = Facing.WEST;
		/** The resource tank's look, 0 (empty) to 4 (maximum). */
		public int tankLevel;
	}
}
