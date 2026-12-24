package com.goodoldtimes.client.buildcraft;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;

/** The refinery's magnets against the 3.1.5 refinery renderer. */
class RefineryRendererTest {
	@Test
	void theMagnetFollowsTheAnimationSpeed() {
		assertEquals(0, RefineryRenderer.magnetRow(0.9F));
		assertEquals(0, RefineryRenderer.magnetRow(1.0F));
		assertEquals(1, RefineryRenderer.magnetRow(1.1F));
		assertEquals(1, RefineryRenderer.magnetRow(2.5F));
		assertEquals(2, RefineryRenderer.magnetRow(2.6F));
		assertEquals(2, RefineryRenderer.magnetRow(4.5F));
		assertEquals(3, RefineryRenderer.magnetRow(4.6F));
	}

	/** Each magnet is 8 x 4 x 4 pixels in the front half of the block, on its own row of the sheet. */
	@Test
	void theMagnetsAreTheOriginalBoxes() {
		for (int row = 0; row < 4; row++) {
			assertBox(RefineryRenderer.magnet(row), 32, row * 8, new float[] {8, 0, 0}, new float[] {8, 4, 4});
		}
	}

	/**
	 * The part is one box of {@code size} pixels from {@code from}, each face on its rectangle of the
	 * 1.2.5 box layout that starts at (u, v) of a 64 x 32 sheet.
	 */
	static void assertBox(ModelPart part, int u, int v, float[] from, float[] size) {
		float w = size[0];
		float h = size[1];
		float d = size[2];
		// By the face's normal: {u, v, width, height} on the sheet, in pixels.
		Map<String, float[]> layout = Map.of(
				"0 -1 0", new float[] {u + d, v, w, d},
				"0 1 0", new float[] {u + d + w, v, w, d},
				"-1 0 0", new float[] {u, v + d, d, h},
				"0 0 -1", new float[] {u + d, v + d, w, h},
				"1 0 0", new float[] {u + d + w, v + d, d, h},
				"0 0 1", new float[] {u + d + w + d, v + d, w, h});
		Map<String, float[]> faces = new HashMap<>();
		part.visit(new PoseStack(), (pose, path, index, cube) -> {
			assertArrayEquals(from, new float[] {cube.minX, cube.minY, cube.minZ});
			assertArrayEquals(size, new float[] {cube.maxX - cube.minX, cube.maxY - cube.minY, cube.maxZ - cube.minZ});
			for (ModelPart.Polygon face : cube.polygons) {
				float u0 = 1;
				float v0 = 1;
				float u1 = 0;
				float v1 = 0;
				for (ModelPart.Vertex vertex : face.vertices()) {
					u0 = Math.min(u0, vertex.u());
					v0 = Math.min(v0, vertex.v());
					u1 = Math.max(u1, vertex.u());
					v1 = Math.max(v1, vertex.v());
				}
				String normal = Math.round(face.normal().x()) + " " + Math.round(face.normal().y()) + " " + Math.round(face.normal().z());
				faces.put(normal, new float[] {u0 * 64, v0 * 32, (u1 - u0) * 64, (v1 - v0) * 32});
			}
		});
		assertEquals(layout.keySet(), faces.keySet());
		layout.forEach((normal, rectangle) -> assertArrayEquals(rectangle, faces.get(normal), 1e-4F, "face " + normal));
	}

	@Test
	void theMagnetsRiseAndCross() {
		assertArrayEquals(new float[] {0.0F, 0.0F}, RefineryRenderer.magnetLifts(0));
		assertArrayEquals(new float[] {0.75F, 0.0F}, RefineryRenderer.magnetLifts(100));
		assertArrayEquals(new float[] {0.375F, 0.375F}, RefineryRenderer.magnetLifts(150));
		assertArrayEquals(new float[] {0.0F, 0.75F}, RefineryRenderer.magnetLifts(200));
		assertArrayEquals(new float[] {0.75F, 0.0F}, RefineryRenderer.magnetLifts(300));
	}
}
