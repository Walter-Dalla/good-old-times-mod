package com.goodoldtimes.client.enderstorage;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.enderstorage.EnderChestBlock;
import com.goodoldtimes.enderstorage.EnderChestBlockEntity;
import com.goodoldtimes.enderstorage.EnderFrequency;
import com.goodoldtimes.enderstorage.EnderLid;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the ender chest, turned to its facing: the chest (base, lid and knob on the original's
 * 64 × 64 skin), the three dye buttons in the colours of the frequency turning with the lid, the
 * pearl spinning and bobbing above the base and rising as the lid opens, and the portal surface
 * inside, drawn with the end portal's render type in place of the original's sixteen passes.
 * <p>
 * The chest and the pearl are drawn as the original does, in a model space flipped upside down
 * ({@code scale(1, -1, -1)}, the entity convention the skin is painted for), so the skin needs no
 * change; the buttons and the portal are in block-local world space. Every part turns about the
 * block's vertical centre axis by the facing's quarter turns (SOUTH 0, WEST 1, NORTH 2, EAST 3).
 * The block model holds only the particle texture.
 */
public class EnderChestRenderer implements BlockEntityRenderer<EnderChestBlockEntity, EnderChestRenderer.State> {
	static final Identifier CHEST_TEXTURE = texture("chest");
	static final Identifier BUTTONS_TEXTURE = texture("buttons");
	static final Identifier PEARL_TEXTURE = texture("pearl");

	/** The lid's and the knob's pivot, in pixels of the flipped model space. */
	private static final float LID_PIVOT_Y = 7.0F;
	private static final float LID_PIVOT_Z = 15.0F;

	/** The base, 14 × 10 × 14 pixels, its skin at (0, 19). */
	private static final ModelPart BASE = part(0, 19, 0.0F, 0.0F, 0.0F, 14, 10, 14, 1.0F, 6.0F, 1.0F);
	/** The lid, 14 × 5 × 14, hinged at its pivot on the back edge of the base's top. */
	private static final ModelPart LID = part(0, 0, 0.0F, -5.0F, -14.0F, 14, 5, 14, 1.0F, LID_PIVOT_Y, LID_PIVOT_Z);
	/** The knob, 2 × 4 × 1 at the front of the lid, turning with it about the same hinge. */
	private static final ModelPart KNOB = part(0, 0, -1.0F, -2.0F, -15.0F, 2, 4, 1, 8.0F, LID_PIVOT_Y, LID_PIVOT_Z);

	public EnderChestRenderer(BlockEntityRendererProvider.Context context) {
	}

	private static Identifier texture(String name) {
		return GoodOldTimes.id("textures/entity/ender_chest/" + name + ".png");
	}

	/** One box at (x, y, z) of size (w, h, d) about a pivot, its skin at (u, v) of the 64 × 64 sheet; pixels. */
	private static ModelPart part(int u, int v, float x, float y, float z, int w, int h, int d, float px, float py, float pz) {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("box", CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d),
				PartPose.offset(px, py, pz));
		return LayerDefinition.create(mesh, 64, 64).bakeRoot();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(EnderChestBlockEntity chest, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(chest, state, partialTicks, cameraPosition, breakProgress);
		state.facing = chest.getBlockState().getValueOrElse(EnderChestBlock.FACING, Direction.SOUTH);
		state.frequency = chest.frequency();
		float lid = chest.previousLidAngle() + (chest.lidAngle() - chest.previousLidAngle()) * partialTicks;
		state.lidRadians = (float) EnderLid.radians(lid);
		Level level = chest.getLevel();
		state.time = (level == null ? 0L : level.getGameTime()) + partialTicks;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		// get2DDataValue: SOUTH 0, WEST 1, NORTH 2, EAST 3; the original turns by −90° about +Y per step.
		poseStack.rotateAround(Axis.YP.rotation(state.facing.get2DDataValue() * (float) (-Math.PI / 2.0)), 0.5F, 0.5F, 0.5F);
		submitChest(state.frequency, state.lidRadians, state.time, poseStack, collector, state.lightCoords);
		collector.submitCustomGeometry(poseStack, RenderTypes.endPortal(), EnderChestRenderer::portal);
		poseStack.popPose();
	}

	/**
	 * Draws the chest, its buttons and its pearl facing south in the block at the pose's origin,
	 * with no block entity: {@code frequency} gives the button colours, {@code lidRadians} the lid
	 * ({@link EnderLid#radians}: 0 closed, about −π/2 open) and {@code time} the pearl's motion
	 * (game time plus partial tick, in ticks). Used by the block renderer and by the item.
	 */
	public static void submitChest(int frequency, float lidRadians, float time, PoseStack poseStack,
			SubmitNodeCollector collector, int light) {
		poseStack.pushPose();
		// The original's flipped model space: (x, y, z) → (x, 1 − y, 1 − z).
		poseStack.translate(0.0F, 1.0F, 1.0F);
		poseStack.scale(1.0F, -1.0F, -1.0F);
		RenderType skin = RenderTypes.entityCutout(CHEST_TEXTURE);
		submit(collector, BASE, poseStack, skin, light);
		poseStack.pushPose();
		poseStack.rotateAround(Axis.XP.rotation(lidRadians), 0.0F, LID_PIVOT_Y / 16.0F, LID_PIVOT_Z / 16.0F);
		submit(collector, LID, poseStack, skin, light);
		submit(collector, KNOB, poseStack, skin, light);
		poseStack.popPose();

		// The pearl, at the block's centre in x and z; its world height y is 1 − y in the flipped space.
		poseStack.pushPose();
		poseStack.translate(0.5F, 1.0F - EnderChestGeometry.pearlCentreY(time, lidRadians), 0.5F);
		poseStack.rotate(Axis.YP.rotation(EnderChestGeometry.pearlSpin(time)));
		poseStack.rotate(Axis.ZP.rotation(EnderChestGeometry.PEARL_TILT));
		collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(PEARL_TEXTURE), (pose, out) -> pearl(pose, out, light));
		poseStack.popPose();
		poseStack.popPose();

		poseStack.pushPose();
		poseStack.rotateAround(Axis.XP.rotation(lidRadians), 0.0F, EnderChestGeometry.HINGE_Y, EnderChestGeometry.HINGE_Z);
		int masked = EnderFrequency.masked(frequency);
		collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(BUTTONS_TEXTURE), (pose, out) -> {
			for (int button = 0; button < EnderFrequency.BUTTONS; button++) {
				button(pose, out, light, button, EnderFrequency.colour(masked, button));
			}
		});
		poseStack.popPose();
	}

	/** A part with its own texture (no atlas: the UV mapping is the identity). */
	private static void submit(SubmitNodeCollector collector, ModelPart part, PoseStack poseStack, RenderType renderType, int light) {
		collector.submitModelPart(part, poseStack, renderType, light, OverlayTexture.NO_OVERLAY, null);
	}

	/** The pearl's 20 triangles, each as a quad with its last corner repeated, as the original. */
	private static void pearl(PoseStack.Pose pose, VertexConsumer out, int light) {
		float[][] v = EnderChestGeometry.PEARL_VERTICES;
		for (int i = 0; i < EnderChestGeometry.PEARL_TRIANGLES.length; i++) {
			int[] t = EnderChestGeometry.PEARL_TRIANGLES[i];
			float[] uv = EnderChestGeometry.PEARL_UV[i];
			float[] n = EnderChestGeometry.normal(v[t[0]], v[t[1]], v[t[2]]);
			vertex(pose, out, light, v[t[0]], uv[0], uv[1], n);
			vertex(pose, out, light, v[t[1]], uv[2], uv[3], n);
			vertex(pose, out, light, v[t[2]], uv[4], uv[5], n);
			vertex(pose, out, light, v[t[2]], uv[4], uv[5], n);
		}
	}

	/** The five drawn faces of one button in its colour's cell of {@code buttons.png}. */
	private static void button(PoseStack.Pose pose, VertexConsumer out, int light, int button, int colour) {
		float[][] v = EnderChestGeometry.buttonVertices(button);
		float[][][] uv = EnderChestGeometry.buttonUv(colour);
		for (int face = 0; face < EnderChestGeometry.BUTTON_FACES.length; face++) {
			int[] f = EnderChestGeometry.BUTTON_FACES[face];
			float[] n = EnderChestGeometry.normal(v[f[0]], v[f[1]], v[f[2]]);
			for (int corner = 0; corner < 4; corner++) {
				vertex(pose, out, light, v[f[corner]], uv[face][corner][0], uv[face][corner][1], n);
			}
		}
	}

	/** The portal surface; the end portal render type takes positions only. */
	private static void portal(PoseStack.Pose pose, VertexConsumer out) {
		for (float[] corner : EnderChestGeometry.portalSquare()) {
			out.addVertex(pose, corner[0], corner[1], corner[2]);
		}
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer out, int light, float[] p, float u, float v, float[] n) {
		out.addVertex(pose, p[0], p[1], p[2])
				.setColor(-1)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(pose, n[0], n[1], n[2]);
	}

	public static final class State extends BlockEntityRenderState {
		public Direction facing = Direction.SOUTH;
		public int frequency;
		/** Lid rotation about the hinge, radians: 0 closed, about −π/2 open. */
		public float lidRadians;
		/** Game time plus partial tick, in ticks. */
		public float time;
	}
}
