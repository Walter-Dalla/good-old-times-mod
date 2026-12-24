package com.goodoldtimes.client.forestry;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.client.forestry.BioGeneratorGeometry.Facing;
import com.goodoldtimes.forestry.ApiaristChestBlockEntity;
import com.goodoldtimes.forestry.FactoryMachineBlock;
import com.goodoldtimes.forestry.ForestryApiarist;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Client registration of the Forestry apiarist: how the apiarist's chest is drawn, and its screen. */
final class ForestryApiaristClient {
	private ForestryApiaristClient() {
	}

	static void register() {
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), ForestryApiarist.CHEST_ENTITY, context -> new ChestRenderer());
		MenuScreens.register(ClientRegistries.menuScreens(), ForestryApiarist.CHEST_MENU, ApiaristChestScreen::new);
	}

	/** Draws the whole chest, whose block model only gives the particle: the one box of {@link ApiaristChestGeometry}. */
	private static final class ChestRenderer implements BlockEntityRenderer<ApiaristChestBlockEntity, ChestRenderer.State> {
		private static final Identifier SHEET = GoodOldTimes.id("textures/block/" + ForestryApiarist.CHEST_ID + "_base.png");

		private final ModelPart box = box(ApiaristChestGeometry.BOX);

		private static ModelPart box(float[] box) {
			MeshDefinition mesh = new MeshDefinition();
			mesh.getRoot().addOrReplaceChild("box", CubeListBuilder.create().texOffs(0, 0)
					.addBox(box[0], box[1], box[2], box[3] - box[0], box[4] - box[1], box[5] - box[2]), PartPose.ZERO);
			return LayerDefinition.create(mesh, ApiaristChestGeometry.SHEET_WIDTH, ApiaristChestGeometry.SHEET_HEIGHT).bakeRoot();
		}

		@Override
		public State createRenderState() {
			return new State();
		}

		@Override
		public void extractRenderState(ApiaristChestBlockEntity chest, State state, float partialTicks, Vec3 cameraPosition,
				@Nullable CrumblingOverlay breakProgress) {
			BlockEntityRenderer.super.extractRenderState(chest, state, partialTicks, cameraPosition, breakProgress);
			state.facing = BioGeneratorGeometry.facing(chest.getBlockState().getValueOrElse(FactoryMachineBlock.FACING, Direction.WEST).name());
		}

		@Override
		public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
			poseStack.pushPose();
			// Applied to the box in reverse: first laid on its side, then turned clockwise seen from above.
			poseStack.rotateAround(Axis.YN.rotationDegrees(ApiaristChestGeometry.turnDegrees(state.facing)), 0.5F, 0.5F, 0.5F);
			poseStack.rotateAround(Axis.ZP.rotationDegrees(ApiaristChestGeometry.laidDegrees()), 0.5F, 0.5F, 0.5F);
			collector.submitModelPart(box, poseStack, RenderTypes.entityCutout(SHEET), state.lightCoords, OverlayTexture.NO_OVERLAY, null);
			poseStack.popPose();
		}

		private static final class State extends BlockEntityRenderState {
			private Facing facing = Facing.WEST;
		}
	}
}
