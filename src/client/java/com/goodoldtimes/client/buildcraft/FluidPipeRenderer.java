package com.goodoldtimes.client.buildcraft;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.buildcraft.FluidPipeBlockEntity;
import com.goodoldtimes.buildcraft.transport.FluidPipeRule;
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
 * fill in 40 steps. A horizontal arm and the centre fill from the bottom up; a vertical arm, and
 * the centre when liquid stands above it, grow in width. Each box carries the still sprite of its
 * liquid and the liquid's tint at the pipe (water takes the biome's colour).
 */
public class FluidPipeRenderer implements BlockEntityRenderer<FluidPipeBlockEntity, FluidPipeRenderer.State> {
	/** Fill steps of a box; a full section is drawn at step 39. */
	static final int STAGES = 40;
	/** Inner bounds of the liquid in the pipe's core, just inside the pipe walls. */
	static final float CORE_MIN = 0.26F;
	static final float CORE_MAX = 0.74F;
	/** Half width of a vertical arm's box, and of the centre's when it grows in width, when full. */
	static final float ARM_HALF_WIDTH = 0.24F;
	static final float CENTRE_HALF_WIDTH = 0.23F;

	public FluidPipeRenderer(BlockEntityRendererProvider.Context context) {
	}

	/** The fill step of a section holding {@code units}: 0 to {@link #STAGES} - 1. */
	static int stage(int units) {
		int clamped = Math.min(Math.max(units, 0), FluidPipeRule.SECTION_UNITS);
		return (int) ((float) clamped / FluidPipeRule.SECTION_UNITS * (STAGES - 1));
	}

	/** The box of the liquid in the arm of {@code face} at {@code stage}: {x0, y0, z0, x1, y1, z1}. */
	static float[] arm(Direction face, int stage) {
		float ratio = (float) stage / STAGES;
		if (face.getAxis() == Direction.Axis.Y) {
			float half = ARM_HALF_WIDTH * ratio;
			float y0 = face == Direction.UP ? CORE_MAX : 0.0F;
			float y1 = face == Direction.UP ? 1.0F : CORE_MIN;
			return new float[] {0.5F - half, y0, 0.5F - half, 0.5F + half, y1, 0.5F + half};
		}
		float top = CORE_MIN + (CORE_MAX - CORE_MIN) * ratio;
		float near = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? CORE_MAX : 0.0F;
		float far = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1.0F : CORE_MIN;
		if (face.getAxis() == Direction.Axis.X) {
			return new float[] {near, CORE_MIN, CORE_MIN, far, top, CORE_MAX};
		}
		return new float[] {CORE_MIN, CORE_MIN, near, CORE_MAX, top, far};
	}

	/** The centre's box filling from the bottom up. */
	static float[] centreLevel(int stage) {
		float top = CORE_MIN + (CORE_MAX - CORE_MIN) * stage / STAGES;
		return new float[] {CORE_MIN, CORE_MIN, CORE_MIN, CORE_MAX, top, CORE_MAX};
	}

	/** The centre's box growing in width, for liquid standing above it. */
	static float[] centreColumn(int stage) {
		float half = CENTRE_HALF_WIDTH * stage / STAGES;
		return new float[] {0.5F - half, CORE_MIN, 0.5F - half, 0.5F + half, CORE_MAX, 0.5F + half};
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(FluidPipeBlockEntity pipe, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(pipe, state, partialTicks, cameraPosition, breakProgress);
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
			add(state, pipe, fluid, arm(face, stage(contents.units(face))));
		}
		FluidVariant centre = contents.centreFluid();
		if (contents.centreUnits() > 0 && centre != null && !centre.isBlank()) {
			int stage = stage(contents.centreUnits());
			if (above) {
				add(state, pipe, centre, centreColumn(stage));
			}
			if (!above || sides) {
				add(state, pipe, centre, centreLevel(stage));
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
	 * part of the sprite it covers.
	 */
	static void box(PoseStack.Pose pose, VertexConsumer out, TextureAtlasSprite sprite, int colour, int light, float[] b) {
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

	private static void vertex(PoseStack.Pose pose, VertexConsumer out, TextureAtlasSprite sprite, int colour, int light,
			float x, float y, float z, float u, float v, float nx, float ny, float nz) {
		out.addVertex(pose, x, y, z)
				.setColor(colour)
				.setUv(sprite.getU(u), sprite.getV(v))
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(pose, nx, ny, nz);
	}

	/** One box of liquid: its sprite, its tint (opaque ARGB) and its bounds in block units. */
	record Box(TextureAtlasSprite sprite, int colour, float[] bounds) {
	}

	public static final class State extends BlockEntityRenderState {
		public List<Box> boxes = List.of();
	}
}
