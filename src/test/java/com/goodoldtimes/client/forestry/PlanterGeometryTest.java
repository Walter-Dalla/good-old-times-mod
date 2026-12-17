package com.goodoldtimes.client.forestry;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.client.forestry.PlanterGeometry.Box;
import com.goodoldtimes.client.forestry.PlanterGeometry.Face;
import com.goodoldtimes.client.forestry.PlanterGeometry.FaceUv;
import com.goodoldtimes.client.forestry.PlanterGeometry.Turn;
import com.goodoldtimes.forestry.cultivation.PlanterKind;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** The planter's boxes and skins; numbers worked out from the boxes and angles of RenderPlanter and the 1.2.5 model box. */
class PlanterGeometryTest {
	private static List<Box> allBoxes() {
		return Stream.of(PlanterGeometry.boxes(), PlanterGeometry.itemBoxes(), MillGeometry.boxes(), MillGeometry.restBoxes())
				.flatMap(List::stream).toList();
	}

	private static void assertBox(Box box, String part, float... corners) {
		assertEquals(part, box.part());
		assertArrayEquals(corners, box.corners(), part);
	}

	@Test
	void fourBoxesInTheReferenceOrder() {
		List<Box> boxes = PlanterGeometry.boxes();
		assertEquals(4, boxes.size());
		assertBox(boxes.get(0), "base", 0, 0, 0, 16, 4, 16);
		assertBox(boxes.get(1), "ceiling", 0, 12, 0, 16, 16, 16);
		assertBox(boxes.get(2), "terrarium", 2, 3, 2, 14, 15, 14);
		assertBox(boxes.get(3), "showcase", 4, 4, 4, 12, 12, 12);
		assertArrayEquals(new float[] {0, 12, 0, 16, 16, 16}, boxes.getFirst().model(), "the base of the model is at its top");
		assertEquals(180, boxes.getFirst().turn().degreesAboutZ());
	}

	@Test
	void itemLiesOnItsSideWithTheBaseToTheEast() {
		List<Box> boxes = PlanterGeometry.itemBoxes();
		assertEquals(4, boxes.size());
		assertBox(boxes.get(0), "base", 12, 0, 0, 16, 16, 16);
		assertBox(boxes.get(1), "ceiling", 0, 0, 0, 4, 16, 16);
		assertBox(boxes.get(2), "terrarium", 1, 2, 2, 13, 14, 14);
		assertBox(boxes.get(3), "showcase", 4, 4, 4, 12, 12, 12);
	}

	@Test
	void boxesStayInsideTheBlock() {
		for (Box box : allBoxes()) {
			float[] corners = box.corners();
			for (int axis = 0; axis < 3; axis++) {
				assertTrue(corners[axis] >= 0 && corners[axis] < corners[axis + 3] && corners[axis + 3] <= 16, box.part());
			}
		}
	}

	@Test
	void faceRectanglesStayInsideTheSkin() {
		for (Box box : allBoxes()) {
			float[] corners = box.corners();
			float sizeX = corners[3] - corners[0];
			float sizeY = corners[4] - corners[1];
			float sizeZ = corners[5] - corners[2];
			for (Face face : Face.values()) {
				FaceUv uv = PlanterGeometry.faceUv(box, face);
				String name = box.part() + " " + face;
				for (int u : new int[] {uv.u0(), uv.u1()}) {
					assertTrue(u >= 0 && u <= PlanterGeometry.SKIN_WIDTH, name);
				}
				for (int v : new int[] {uv.v0(), uv.v1()}) {
					assertTrue(v >= 0 && v <= PlanterGeometry.SKIN_HEIGHT, name);
				}
				// one pixel of the skin for each sixteenth of the face
				float width = face == Face.WEST || face == Face.EAST ? sizeZ : sizeX;
				float height = face == Face.UP || face == Face.DOWN ? sizeZ : sizeY;
				boolean turned = uv.rotation() == 90;
				assertEquals(turned ? height : width, Math.abs(uv.u1() - uv.u0()), name);
				assertEquals(turned ? width : height, Math.abs(uv.v1() - uv.v0()), name);
			}
		}
	}

	private static void assertFaces(Box box, FaceUv down, FaceUv up, FaceUv north, FaceUv south, FaceUv west, FaceUv east) {
		assertEquals(List.of(down, up, north, south, west, east),
				Stream.of(Face.values()).map(face -> PlanterGeometry.faceUv(box, face)).toList(), box.part());
	}

	/** An unturned box shows the plain unwrap with the model's low y, the top of its skin, at the bottom. */
	@Test
	void plainUnwrapStandsUpsideDown() {
		Box box = PlanterGeometry.centred("test", 0, 0, 0, 2, 3, 4, Turn.NONE);
		assertFaces(box,
				new FaceUv(4, 0, 6, 4, 0), new FaceUv(6, 4, 8, 0, 0),
				new FaceUv(6, 7, 4, 4, 0), new FaceUv(12, 7, 10, 4, 0),
				new FaceUv(4, 7, 0, 4, 0), new FaceUv(10, 7, 6, 4, 0));
	}

	@Test
	void placedPlanterShowsItsSkinsUpright() {
		assertFaces(PlanterGeometry.boxes().getFirst(),
				new FaceUv(48, 0, 32, 16, 0), new FaceUv(32, 16, 16, 0, 0),
				new FaceUv(16, 16, 32, 20, 0), new FaceUv(48, 16, 64, 20, 0),
				new FaceUv(32, 16, 48, 20, 0), new FaceUv(0, 16, 16, 20, 0));
	}

	/** Each skin pixel is whole or empty, so cutting the empty ones out loses nothing. */
	@Test
	void noBoxIsTranslucent() throws IOException {
		for (PlanterKind kind : PlanterKind.values()) {
			for (Box box : PlanterGeometry.boxes()) {
				String name = kind.id() + "_" + box.part() + ".png";
				try (InputStream file = PlanterGeometryTest.class.getResourceAsStream(
						"/assets/good-old-times/textures/block/" + name)) {
					assertNotNull(file, name);
					BufferedImage skin = ImageIO.read(file);
					assertEquals(PlanterGeometry.SKIN_WIDTH, skin.getWidth(), name);
					assertEquals(PlanterGeometry.SKIN_HEIGHT, skin.getHeight(), name);
					for (int y = 0; y < skin.getHeight(); y++) {
						for (int x = 0; x < skin.getWidth(); x++) {
							int alpha = skin.getRGB(x, y) >>> 24;
							assertTrue(alpha == 0 || alpha == 255, name + " at " + x + "," + y);
						}
					}
				}
			}
		}
	}
}
