package com.goodoldtimes.client.buildcraft;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Boxes of the factory renderers that carry a whole texture of their own (no atlas): the pump's
 * tube and the quarry's arm, outline and robot. A long box is drawn as pieces of at most one
 * block, so the texture repeats once per block, each piece lit by its own block.
 */
final class RenderBoxes {
	private RenderBoxes() {
	}

	/** A box of at most one block per side, in block units from the block entity, and its light. */
	record Piece(float[] bounds, int light) {
	}

	/** Light of the block holding the world point; {@code fallback} with no level. */
	static int light(@Nullable Level level, double x, double y, double z, int fallback) {
		if (level == null) {
			return fallback;
		}
		return LightCoordsUtil.getLightCoords(level, BlockPos.containing(x, y, z));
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
}
