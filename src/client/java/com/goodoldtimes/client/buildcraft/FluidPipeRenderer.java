package com.goodoldtimes.client.buildcraft;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.buildcraft.FluidPipeBlockEntity;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the liquid inside a fluid pipe, as the 1.2.5 pipe renderer: each face section holding
 * liquid is a box in that arm, the centre section a box in the core, each sized by the section's
 * fill in 40 steps ({@link PipeRenderGeometry}). A horizontal arm and the centre fill from the bottom up; a vertical arm, and
 * the centre when liquid stands above it, grow in width. Each box carries the still sprite of its
 * liquid and the liquid's tint at the pipe (water takes the biome's colour).
 * <p>
 * The pipe's wires and gate are drawn too ({@link PipeOverlayRenderer}).
 */
public class FluidPipeRenderer implements BlockEntityRenderer<FluidPipeBlockEntity, FluidPipeRenderer.State> {
	private static final MjSide[] SIDES = MjSide.values();

	public FluidPipeRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(FluidPipeBlockEntity pipe, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(pipe, state, partialTicks, cameraPosition, breakProgress);
		state.overlay = PipeOverlayRenderer.extract(pipe);
		state.boxes = new ArrayList<>();
		FluidPipeBlockEntity.Contents contents = pipe.contents();
		boolean above = false;
		boolean sides = false;
		for (Direction face : Direction.values()) {
			FluidVariant fluid = contents.fluid(face);
			if (contents.units(face) <= 0 || fluid == null || fluid.isBlank()) {
				continue;
			}
			if (face == Direction.UP) {
				above = true;
			} else if (face != Direction.DOWN) {
				sides = true;
			}
			add(state, pipe, fluid, PipeRenderGeometry.liquidArm(SIDES[face.ordinal()], PipeRenderGeometry.liquidStage(contents.units(face))));
		}
		FluidVariant centre = contents.centreFluid();
		if (contents.centreUnits() > 0 && centre != null && !centre.isBlank()) {
			int stage = PipeRenderGeometry.liquidStage(contents.centreUnits());
			if (above) {
				add(state, pipe, centre, PipeRenderGeometry.liquidCentreColumn(stage));
			}
			if (!above || sides) {
				add(state, pipe, centre, PipeRenderGeometry.liquidCentreLevel(stage));
			}
		}
	}

	private static void add(State state, FluidPipeBlockEntity pipe, FluidVariant fluid, float[] box) {
		TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
				.get(fluid.getFluid().defaultFluidState()).stillMaterial().sprite();
		int colour = pipe.getLevel() instanceof ClientLevel level
				? FluidVariantRendering.getColor(fluid, level, pipe.getBlockPos())
				: FluidVariantRendering.getColor(fluid);
		state.boxes.add(new Box(sprite, 0xFF000000 | colour, box));
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		PipeOverlayRenderer.submit(state.overlay, poseStack, collector, state.lightCoords);
		if (state.boxes.isEmpty()) {
			return;
		}
		List<Box> boxes = state.boxes;
		int light = state.lightCoords;
		// Every liquid sprite is in the blocks atlas.
		RenderType renderType = RenderTypes.entityTranslucent(boxes.get(0).sprite.atlasLocation());
		collector.submitCustomGeometry(poseStack, renderType, (pose, out) -> {
			for (Box box : boxes) {
				box(pose, out, box.sprite, box.colour, light, box.bounds);
			}
		});
	}

	/**
	 * The six faces of a box in block units, {x0, y0, z0, x1, y1, z1}, each face mapped onto the
	 * sprite by its own coordinates in the block (as a block's faces are), so a small box shows the
	 * part of the sprite it covers. With no sprite, the same mapping on a whole texture of its own.
	 */
	static void box(PoseStack.Pose pose, VertexConsumer out, @Nullable TextureAtlasSprite sprite, int colour, int light, float[] b) {
		float x0 = b[0];
		float y0 = b[1];
		float z0 = b[2];
		float x1 = b[3];
		float y1 = b[4];
		float z1 = b[5];
		// down
		vertex(pose, out, sprite, colour, light, x0, y0, z1, x0, z1, 0, -1, 0);
		vertex(pose, out, sprite, colour, light, x0, y0, z0, x0, z0, 0, -1, 0);
		vertex(pose, out, sprite, colour, light, x1, y0, z0, x1, z0, 0, -1, 0);
		vertex(pose, out, sprite, colour, light, x1, y0, z1, x1, z1, 0, -1, 0);
		// up
		vertex(pose, out, sprite, colour, light, x0, y1, z0, x0, z0, 0, 1, 0);
		vertex(pose, out, sprite, colour, light, x0, y1, z1, x0, z1, 0, 1, 0);
		vertex(pose, out, sprite, colour, light, x1, y1, z1, x1, z1, 0, 1, 0);
		vertex(pose, out, sprite, colour, light, x1, y1, z0, x1, z0, 0, 1, 0);
		// north
		vertex(pose, out, sprite, colour, light, x1, y1, z0, 1 - x1, 1 - y1, 0, 0, -1);
		vertex(pose, out, sprite, colour, light, x1, y0, z0, 1 - x1, 1 - y0, 0, 0, -1);
		vertex(pose, out, sprite, colour, light, x0, y0, z0, 1 - x0, 1 - y0, 0, 0, -1);
		vertex(pose, out, sprite, colour, light, x0, y1, z0, 1 - x0, 1 - y1, 0, 0, -1);
		// south
		vertex(pose, out, sprite, colour, light, x0, y1, z1, x0, 1 - y1, 0, 0, 1);
		vertex(pose, out, sprite, colour, light, x0, y0, z1, x0, 1 - y0, 0, 0, 1);
		vertex(pose, out, sprite, colour, light, x1, y0, z1, x1, 1 - y0, 0, 0, 1);
		vertex(pose, out, sprite, colour, light, x1, y1, z1, x1, 1 - y1, 0, 0, 1);
		// west
		vertex(pose, out, sprite, colour, light, x0, y1, z0, z0, 1 - y1, -1, 0, 0);
		vertex(pose, out, sprite, colour, light, x0, y0, z0, z0, 1 - y0, -1, 0, 0);
		vertex(pose, out, sprite, colour, light, x0, y0, z1, z1, 1 - y0, -1, 0, 0);
		vertex(pose, out, sprite, colour, light, x0, y1, z1, z1, 1 - y1, -1, 0, 0);
		// east
		vertex(pose, out, sprite, colour, light, x1, y1, z1, 1 - z1, 1 - y1, 1, 0, 0);
		vertex(pose, out, sprite, colour, light, x1, y0, z1, 1 - z1, 1 - y0, 1, 0, 0);
		vertex(pose, out, sprite, colour, light, x1, y0, z0, 1 - z0, 1 - y0, 1, 0, 0);
		vertex(pose, out, sprite, colour, light, x1, y1, z0, 1 - z0, 1 - y1, 1, 0, 0);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer out, @Nullable TextureAtlasSprite sprite, int colour, int light,
			float x, float y, float z, float u, float v, float nx, float ny, float nz) {
		out.addVertex(pose, x, y, z)
				.setColor(colour)
				.setUv(sprite == null ? u : sprite.getU(u), sprite == null ? v : sprite.getV(v))
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(pose, nx, ny, nz);
	}

	/** One box of liquid: its sprite, its tint (opaque ARGB) and its bounds in block units. */
	record Box(TextureAtlasSprite sprite, int colour, float[] bounds) {
	}

	public static final class State extends BlockEntityRenderState {
		public List<Box> boxes = List.of();
		public List<PipeOverlayRenderer.Part> overlay = List.of();
	}
}
