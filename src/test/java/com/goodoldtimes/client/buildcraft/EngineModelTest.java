package com.goodoldtimes.client.buildcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.math.Quadrant;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.client.resources.model.cuboid.UnbakedCuboidGeometry;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/**
 * The engines' block models (the base slab in the world, the whole engine of the item) against the
 * renderer's parts: every pixel of every face reads the same place of the same sheet, and the
 * renderer turns its parts as the block state turns the base slab.
 */
class EngineModelTest {
	private static final Path ASSETS = Path.of("src/main/resources/assets/good-old-times");
	private static final Path BLOCK_STATES = Path.of("src/main/generated/assets/good-old-times/blockstates");
	private static final List<String> KINDS = List.of("redstone_engine", "steam_engine", "combustion_engine");
	private static final int SHEET_WIDTH = 64;
	private static final int SHEET_HEIGHT = 32;
	private static final float EPSILON = 1e-4F;

	/** A flat rectangle of a model: three of its corners, the second and the third beside the first, and their places on the sheet in pixels. */
	private record Face(Vector3f corner, Vector3f second, Vector3f third, Vector2f cornerUv, Vector2f secondUv, Vector2f thirdUv) {
		/** The place on the sheet of the point {@code at} of the face. */
		Vector2f uv(Vector3f at) {
			Vector3f offset = new Vector3f(at).sub(corner);
			Vector3f down = new Vector3f(second).sub(corner);
			Vector3f across = new Vector3f(third).sub(corner);
			float s = offset.dot(down) / down.lengthSquared();
			float t = offset.dot(across) / across.lengthSquared();
			return new Vector2f(cornerUv).add(new Vector2f(secondUv).sub(cornerUv).mul(s)).add(new Vector2f(thirdUv).sub(cornerUv).mul(t));
		}
	}

	@Test
	void theBaseSlabReadsItsSheetAsTheMovingSlab() throws IOException {
		for (String kind : KINDS) {
			List<CuboidModelElement> elements = elements(kind + "_base");
			assertEquals(1, elements.size(), kind);
			assertEquals(Set.of(Direction.values()), elements.getFirst().faces().keySet(), kind);
			assertSamePixels(kind, elements.getFirst(), 0);
		}
	}

	@Test
	void theItemShowsTheEngineAQuarterIntoItsStroke() throws IOException {
		// at 3.995 pixels the slab is drawn at 4, and the third bellows box is inside it
		assertEquals(3, EngineRenderer.chambers(EngineRenderer.step(0.25F)));
		int slab = 4 + Math.round(EngineRenderer.step(0.25F));
		for (String kind : KINDS) {
			List<CuboidModelElement> elements = elements(kind);
			assertEquals(5, elements.size(), kind);
			assertSamePixels(kind, elements.get(0), 0);
			assertSamePixels(kind, elements.get(1), 4);
			assertSamePixels(kind, elements.get(2), 4 + EngineRenderer.CHAMBER_PITCH);
			assertSamePixels(kind, elements.get(3), 4);
			assertSamePixels(kind, elements.get(4), slab);
		}
	}

	@Test
	void theRendererTurnsAsTheBlockState() throws IOException {
		for (String kind : KINDS) {
			JsonObject variants = JsonParser.parseString(Files.readString(BLOCK_STATES.resolve(kind + ".json"))).getAsJsonObject()
					.getAsJsonObject("variants");
			assertEquals(6, variants.size(), kind);
			for (Direction facing : Direction.values()) {
				JsonObject variant = variants.getAsJsonObject("facing=" + facing.getSerializedName());
				var rotation = BlockModelRotation.get(Quadrant.fromXYAngles(angle(variant, "x"), angle(variant, "y"))).transformation().getMatrix();
				for (Vector3f axis : List.of(new Vector3f(1, 0, 0), new Vector3f(0, 1, 0), new Vector3f(0, 0, 1))) {
					Vector3f expected = rotation.transformDirection(axis, new Vector3f());
					Vector3f actual = EngineRenderer.turn(facing).transform(axis, new Vector3f());
					assertEquals(0.0F, expected.distance(actual), EPSILON, kind + " " + facing + " " + axis);
				}
				Vector3f up = EngineRenderer.turn(facing).transform(new Vector3f(0, 1, 0));
				assertEquals(0.0F, up.distance(facing.getStepX(), facing.getStepY(), facing.getStepZ()), EPSILON, facing.toString());
			}
		}
	}

	private static Quadrant angle(JsonObject variant, String axis) {
		return Quadrant.parseJson(variant.has(axis) ? variant.get(axis).getAsInt() : 0);
	}

	/** Each face {@code element} draws, its bottom at {@code bottom}, against the same face of the renderer's part, pixel by pixel. */
	private static void assertSamePixels(String kind, CuboidModelElement element, int bottom) throws IOException {
		String name = element.faces().values().iterator().next().texture();
		ModelPart part = switch (name) {
			case "#base" -> EngineRenderer.SLAB;
			case "#chamber" -> EngineRenderer.CHAMBER;
			case "#trunk" -> EngineRenderer.TRUNK;
			default -> throw new AssertionError(name);
		};
		BufferedImage blockSheet = sheet("block/" + (name.equals("#base") ? kind + "_base" : "buildcraft_engine_" + name.substring(1)));
		BufferedImage entitySheet = sheet("entity/engine/" + switch (name) {
			case "#base" -> kind;
			case "#chamber" -> "chamber";
			default -> "trunk_blue";
		});
		ModelPart.Cube cube = part.getChild("box").getRandomCube(RandomSource.create(0L));
		Vector3f from = new Vector3f(element.from());
		Vector3f to = new Vector3f(element.to());
		float raised = from.y - cube.minY;
		assertEquals(bottom, from.y, EPSILON, kind + " " + name);
		assertEquals(0.0F, from.distance(cube.minX, cube.minY + raised, cube.minZ), EPSILON, kind + " " + name);
		assertEquals(0.0F, to.distance(cube.maxX, cube.maxY + raised, cube.maxZ), EPSILON, kind + " " + name);
		for (Map.Entry<Direction, CuboidFace> entry : element.faces().entrySet()) {
			String where = kind + " " + name + " " + entry.getKey();
			assertEquals(name, entry.getValue().texture(), where);
			Face drawn = modelFace(entry.getKey(), entry.getValue(), from, to);
			Face expected = partFace(cube, entry.getKey(), raised);
			int pixels = 0;
			for (float x = from.x + 0.5F; x < to.x; x++) {
				for (float y = from.y + 0.5F; y < to.y; y++) {
					for (float z = from.z + 0.5F; z < to.z; z++) {
						Vector3f at = onFace(entry.getKey(), new Vector3f(x, y, z), from, to);
						if (at == null) {
							continue;
						}
						Vector2f uv = drawn.uv(at);
						Vector2f expectedUv = expected.uv(at);
						assertEquals(0.0F, uv.distance(expectedUv), EPSILON, where + " at " + at + ": " + uv + " for " + expectedUv);
						assertEquals(entitySheet.getRGB((int) expectedUv.x, (int) expectedUv.y), blockSheet.getRGB((int) uv.x, (int) uv.y), where);
						pixels++;
					}
				}
			}
			assertTrue(pixels > 0, where);
		}
	}

	/** The centre of a pixel's cube moved onto the face it touches; null when it does not touch it. */
	private static Vector3f onFace(Direction side, Vector3f centre, Vector3f from, Vector3f to) {
		int axis = side.getAxis().ordinal();
		float plane = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? to.get(axis) : from.get(axis);
		if (Math.abs(centre.get(axis) - plane) > 0.6F) {
			return null;
		}
		return centre.setComponent(axis, plane);
	}

	/** A block model's face, as the game bakes it: its corners in the order of {@link FaceInfo}, its UVs in sixteenths of the sheet. */
	private static Face modelFace(Direction side, CuboidFace face, Vector3f from, Vector3f to) {
		Vector3f[] corners = new Vector3f[4];
		Vector2f[] uvs = new Vector2f[4];
		for (int i = 0; i < 4; i++) {
			corners[i] = FaceInfo.fromFacing(side).getVertexInfo(i).select(from, to);
			uvs[i] = new Vector2f(CuboidFace.getU(face.uvs(), face.rotation(), i) * SHEET_WIDTH, CuboidFace.getV(face.uvs(), face.rotation(), i) * SHEET_HEIGHT);
		}
		return new Face(corners[0], corners[1], corners[3], uvs[0], uvs[1], uvs[3]);
	}

	private static Face partFace(ModelPart.Cube cube, Direction side, float raised) {
		for (ModelPart.Polygon polygon : cube.polygons) {
			if (polygon.normal().dot(side.getUnitVec3f()) < 0.5F) {
				continue;
			}
			ModelPart.Vertex[] v = polygon.vertices();
			return new Face(corner(v[0], raised), corner(v[1], raised), corner(v[3], raised), uv(v[0]), uv(v[1]), uv(v[3]));
		}
		throw new AssertionError(side);
	}

	private static Vector3f corner(ModelPart.Vertex vertex, float raised) {
		return new Vector3f(vertex.x(), vertex.y() + raised, vertex.z());
	}

	private static Vector2f uv(ModelPart.Vertex vertex) {
		return new Vector2f(vertex.u() * SHEET_WIDTH, vertex.v() * SHEET_HEIGHT);
	}

	private static List<CuboidModelElement> elements(String model) throws IOException {
		try (Reader reader = Files.newBufferedReader(ASSETS.resolve("models/block/" + model + ".json"))) {
			return ((UnbakedCuboidGeometry) CuboidModel.fromStream(reader).geometry()).elements();
		}
	}

	private static BufferedImage sheet(String texture) throws IOException {
		BufferedImage image = ImageIO.read(ASSETS.resolve("textures/" + texture + ".png").toFile());
		assertEquals(SHEET_WIDTH, image.getWidth(), texture);
		assertEquals(SHEET_HEIGHT, image.getHeight(), texture);
		return image;
	}
}
