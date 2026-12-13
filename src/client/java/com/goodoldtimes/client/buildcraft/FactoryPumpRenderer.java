package com.goodoldtimes.client.buildcraft;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.FactoryPumpBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the pump's tube, as the 1.2.5 pump: a column half a block wide, centred under the pump,
 * from the pump's bottom down to the synced lower end of the tube. The column is cut into pieces
 * of at most one block from its lower end up, each lit by the block it starts in, so the
 * texture ({@code textures/entity/factory/pump_tube.png}) repeats once per block.
 * <p>
 * The tube can reach far below the pump: the renderer draws off screen, and it is in view while
 * the camera is within {@link #VIEW_DISTANCE} of any point of the tube.
 */
public class FactoryPumpRenderer implements BlockEntityRenderer<FactoryPumpBlockEntity, FactoryPumpRenderer.State> {
	static final Identifier TUBE_TEXTURE = GoodOldTimes.id("textures/entity/factory/pump_tube.png");
	/** Width of the tube, and its inset from the pump's sides. */
	static final float TUBE_WIDTH = 0.5F;
	static final float TUBE_INSET = 0.25F;
	/** Blocks from the camera to the nearest point of the tube within which it is drawn. */
	static final int VIEW_DISTANCE = 64;

	public FactoryPumpRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(FactoryPumpBlockEntity pump, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(pump, state, partialTicks, cameraPosition, breakProgress);
		state.pieces = new ArrayList<>();
		BlockPos pos = pump.getBlockPos();
		double length = pos.getY() - pump.tubeY();
		if (length <= 0.0) {
			return;
		}
		float bottom = (float) -length;
		for (float y = bottom; y < 0.0F; y += 1.0F) {
			float top = Math.min(y + 1.0F, 0.0F);
			float[] bounds = {TUBE_INSET, y, TUBE_INSET, TUBE_INSET + TUBE_WIDTH, top, TUBE_INSET + TUBE_WIDTH};
			state.pieces.add(new Piece(bounds, light(pump.getLevel(), pos.getX(), pos.getY() + y, pos.getZ(), state.lightCoords)));
		}
	}

	/** Light of the block holding the world point; {@code fallback} with no level. */
	static int light(@Nullable Level level, double x, double y, double z, int fallback) {
		if (level == null) {
			return fallback;
		}
		return LightCoordsUtil.getLightCoords(level, BlockPos.containing(x, y, z));
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		List<Piece> pieces = state.pieces;
		if (pieces.isEmpty()) {
			return;
		}
		collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(TUBE_TEXTURE), (pose, out) -> {
			for (Piece piece : pieces) {
				box(pose, out, -1, piece.light, piece.bounds);
			}
		});
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public int getViewDistance() {
		return VIEW_DISTANCE;
	}

	/** In view while the camera is near the pump or any point of the tube below it. */
	@Override
	public boolean shouldRender(FactoryPumpBlockEntity pump, Vec3 cameraPosition) {
		BlockPos pos = pump.getBlockPos();
		double low = Math.min(pump.tubeY(), pos.getY());
		double nearestY = Math.clamp(cameraPosition.y, low, pos.getY() + 1.0);
		return new Vec3(pos.getX() + 0.5, nearestY, pos.getZ() + 0.5).closerThan(cameraPosition, getViewDistance());
	}

	/**
	 * The six faces of a box of at most one block per side, {x0, y0, z0, x1, y1, z1} in block
	 * units, carrying a whole texture of its own: each face takes the part of the texture its size
	 * covers, from the texture's corner.
	 */
	static void box(PoseStack.Pose pose, VertexConsumer out, int colour, int light, float[] b) {
		float x0 = b[0];
		float y0 = b[1];
		float z0 = b[2];
		float x1 = b[3];
		float y1 = b[4];
		float z1 = b[5];
		float w = x1 - x0;
		float h = y1 - y0;
		float d = z1 - z0;
		// down
		vertex(pose, out, colour, light, x0, y0, z1, 0, d, 0, -1, 0);
		vertex(pose, out, colour, light, x0, y0, z0, 0, 0, 0, -1, 0);
		vertex(pose, out, colour, light, x1, y0, z0, w, 0, 0, -1, 0);
		vertex(pose, out, colour, light, x1, y0, z1, w, d, 0, -1, 0);
		// up
		vertex(pose, out, colour, light, x0, y1, z0, 0, 0, 0, 1, 0);
		vertex(pose, out, colour, light, x0, y1, z1, 0, d, 0, 1, 0);
		vertex(pose, out, colour, light, x1, y1, z1, w, d, 0, 1, 0);
		vertex(pose, out, colour, light, x1, y1, z0, w, 0, 0, 1, 0);
		// north
		vertex(pose, out, colour, light, x1, y1, z0, 0, 0, 0, 0, -1);
		vertex(pose, out, colour, light, x1, y0, z0, 0, h, 0, 0, -1);
		vertex(pose, out, colour, light, x0, y0, z0, w, h, 0, 0, -1);
		vertex(pose, out, colour, light, x0, y1, z0, w, 0, 0, 0, -1);
		// south
		vertex(pose, out, colour, light, x0, y1, z1, 0, 0, 0, 0, 1);
		vertex(pose, out, colour, light, x0, y0, z1, 0, h, 0, 0, 1);
		vertex(pose, out, colour, light, x1, y0, z1, w, h, 0, 0, 1);
		vertex(pose, out, colour, light, x1, y1, z1, w, 0, 0, 0, 1);
		// west
		vertex(pose, out, colour, light, x0, y1, z0, 0, 0, -1, 0, 0);
		vertex(pose, out, colour, light, x0, y0, z0, 0, h, -1, 0, 0);
		vertex(pose, out, colour, light, x0, y0, z1, d, h, -1, 0, 0);
		vertex(pose, out, colour, light, x0, y1, z1, d, 0, -1, 0, 0);
		// east
		vertex(pose, out, colour, light, x1, y1, z1, 0, 0, 1, 0, 0);
		vertex(pose, out, colour, light, x1, y0, z1, 0, h, 1, 0, 0);
		vertex(pose, out, colour, light, x1, y0, z0, d, h, 1, 0, 0);
		vertex(pose, out, colour, light, x1, y1, z0, d, 0, 1, 0, 0);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer out, int colour, int light,
			float x, float y, float z, float u, float v, float nx, float ny, float nz) {
		out.addVertex(pose, x, y, z)
				.setColor(colour)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(pose, nx, ny, nz);
	}

	/** A box of at most one block per side, in block units from the block entity, and its light. */
	record Piece(float[] bounds, int light) {
	}

	public static final class State extends BlockEntityRenderState {
		public List<Piece> pieces = List.of();
	}
}
