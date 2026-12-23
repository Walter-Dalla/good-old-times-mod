package com.goodoldtimes.client.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.math.Quadrant;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.client.resources.model.cuboid.UnbakedCuboidGeometry;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector3i;

/**
 * Reads 64 x 32 sheets through the two things that draw them, the boxes of a block model and the
 * boxes of a renderer ({@link ModelPart}), to compare them pixel by pixel.
 */
public final class SheetPixels {
	private static final Path RESOURCES = Path.of("src/main/resources/assets/good-old-times");
	private static final Path GENERATED = Path.of("src/main/generated/assets/good-old-times");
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

	private SheetPixels() {
	}

	/** A renderer's box, its texture at the corner of the sheet. */
	public static ModelPart part(float x, float y, float z, float w, float h, float d) {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("box", CubeListBuilder.create().texOffs(0, 0).addBox(x, y, z, w, h, d), PartPose.ZERO);
		return LayerDefinition.create(mesh, SHEET_WIDTH, SHEET_HEIGHT).bakeRoot();
	}

	/** The boxes of {@code block/<model>}, written by hand or by the datagen. */
	public static List<CuboidModelElement> elements(String model) throws IOException {
		String file = "models/block/" + model + ".json";
		Path path = Files.exists(RESOURCES.resolve(file)) ? RESOURCES.resolve(file) : GENERATED.resolve(file);
		try (Reader reader = Files.newBufferedReader(path)) {
			return elements(reader);
		}
	}

	/** The boxes of the model whose JSON {@code reader} gives. */
	public static List<CuboidModelElement> elements(Reader reader) {
		return ((UnbakedCuboidGeometry) CuboidModel.fromStream(reader).geometry()).elements();
	}

	public static BufferedImage sheet(String texture) throws IOException {
		BufferedImage image = ImageIO.read(RESOURCES.resolve("textures/" + texture + ".png").toFile());
		assertEquals(SHEET_WIDTH, image.getWidth(), texture);
		assertEquals(SHEET_HEIGHT, image.getHeight(), texture);
		return image;
	}

	/**
	 * Each face {@code element} draws from {@code elementSheet}, its bottom at {@code bottom}, against
	 * the same face the renderer draws of {@code part} (a part of one box, "box") from {@code partSheet}.
	 */
	public static void assertSamePixels(String where, CuboidModelElement element, BufferedImage elementSheet, int bottom, ModelPart part,
			BufferedImage partSheet) {
		ModelPart.Cube cube = cube(part);
		Vector3f from = new Vector3f(element.from());
		Vector3f to = new Vector3f(element.to());
		float raised = from.y - cube.minY;
		assertEquals(bottom, from.y, EPSILON, where);
		assertEquals(0.0F, from.distance(cube.minX, cube.minY + raised, cube.minZ), EPSILON, where);
		assertEquals(0.0F, to.distance(cube.maxX, cube.maxY + raised, cube.maxZ), EPSILON, where);
		assertTrue(!element.faces().isEmpty(), where);
		element.faces().forEach((side, modelFace) -> {
			Face drawn = modelFace(side, modelFace, from, to);
			Face expected = partFace(cube, side, raised);
			for (Vector3f at : points(side, from, to)) {
				Vector2f uv = drawn.uv(at);
				Vector2f expectedUv = expected.uv(at);
				assertEquals(0.0F, uv.distance(expectedUv), EPSILON, where + " " + side + " at " + at + ": " + uv + " for " + expectedUv);
				assertEquals(colour(partSheet, expectedUv), colour(elementSheet, uv), where + " " + side + " at " + at);
			}
		});
	}

	/**
	 * What the block state and the renderer show of {@code part} on each facing, against the original:
	 * the state's turn (when {@code inBlockModel}) and {@link UprightTurn#rotation}.
	 */
	public static void assertTurnedAsTheOriginal(String block, ModelPart part, BufferedImage sheet, boolean inBlockModel) throws IOException {
		JsonObject variants = JsonParser.parseString(Files.readString(GENERATED.resolve("blockstates/" + block + ".json"))).getAsJsonObject()
				.getAsJsonObject("variants");
		assertEquals(6, variants.size(), block);
		for (Direction facing : Direction.values()) {
			String where = block + " " + facing;
			Matrix4f original = originalTurn(facing);
			assertEquals(0.0F, original.transformDirection(new Vector3f(0, 1, 0)).distance(facing.getStepX(), facing.getStepY(), facing.getStepZ()),
					EPSILON, where);
			Map<Vector3i, Integer> expected = pixels(part, sheet, original);
			assertEquals(expected, pixels(part, sheet, new Matrix4f().rotation(UprightTurn.rotation(facing))), where + " renderer");
			if (inBlockModel) {
				assertEquals(expected, pixels(part, sheet, stateTurn(variants.getAsJsonObject("facing=" + facing.getSerializedName()))),
						where + " block state");
			}
		}
	}

	/** The turn of the 1.2.5 RenderEngine, BuildCraft's and Forestry's, by orientation: about x for north and south, about z for the others. */
	private static Matrix4f originalTurn(Direction facing) {
		return switch (facing) {
			case UP -> new Matrix4f();
			case DOWN -> new Matrix4f().rotationZ((float) Math.PI);
			case NORTH -> new Matrix4f().rotationX((float) (-Math.PI / 2));
			case SOUTH -> new Matrix4f().rotationX((float) (Math.PI / 2));
			case WEST -> new Matrix4f().rotationZ((float) (Math.PI / 2));
			case EAST -> new Matrix4f().rotationZ((float) (-Math.PI / 2));
		};
	}

	private static Matrix4fc stateTurn(JsonObject variant) {
		return BlockModelRotation.get(Quadrant.fromXYZAngles(angle(variant, "x"), angle(variant, "y"), angle(variant, "z"))).transformation()
				.getMatrix();
	}

	private static Quadrant angle(JsonObject variant, String axis) {
		return Quadrant.parseJson(variant.has(axis) ? variant.get(axis).getAsInt() : 0);
	}

	/** The colour of every pixel of the part's faces by its place, in half pixels from the block's centre, after {@code turn}. */
	private static Map<Vector3i, Integer> pixels(ModelPart part, BufferedImage sheet, Matrix4fc turn) {
		ModelPart.Cube cube = cube(part);
		Vector3f from = new Vector3f(cube.minX, cube.minY, cube.minZ);
		Vector3f to = new Vector3f(cube.maxX, cube.maxY, cube.maxZ);
		Map<Vector3i, Integer> pixels = new HashMap<>();
		for (Direction side : Direction.values()) {
			Face face = partFace(cube, side, 0);
			for (Vector3f at : points(side, from, to)) {
				Vector3f turned = turn.transformDirection(new Vector3f(at).sub(8, 8, 8)).mul(2);
				pixels.put(new Vector3i(Math.round(turned.x), Math.round(turned.y), Math.round(turned.z)), colour(sheet, face.uv(at)));
			}
		}
		return pixels;
	}

	private static int colour(BufferedImage sheet, Vector2f uv) {
		return sheet.getRGB((int) uv.x, (int) uv.y);
	}

	private static ModelPart.Cube cube(ModelPart part) {
		return part.getChild("box").getRandomCube(RandomSource.create(0L));
	}

	/** The centres of the pixels of one side of the box. */
	private static List<Vector3f> points(Direction side, Vector3f from, Vector3f to) {
		int axis = side.getAxis().ordinal();
		boolean far = side.getAxisDirection() == Direction.AxisDirection.POSITIVE;
		Vector3f low = new Vector3f(from).add(0.5F, 0.5F, 0.5F);
		Vector3f high = new Vector3f(to);
		low.setComponent(axis, far ? to.get(axis) : from.get(axis));
		high.setComponent(axis, low.get(axis) + 0.5F);
		List<Vector3f> points = new ArrayList<>();
		for (float x = low.x; x < high.x; x++) {
			for (float y = low.y; y < high.y; y++) {
				for (float z = low.z; z < high.z; z++) {
					points.add(new Vector3f(x, y, z));
				}
			}
		}
		assertTrue(!points.isEmpty(), side.toString());
		return points;
	}

	/** A block model's face, as the game bakes it: its corners in the order of {@link FaceInfo}, its UVs in sixteenths of the sheet. */
	private static Face modelFace(Direction side, CuboidFace face, Vector3f from, Vector3f to) {
		Vector3f[] corners = new Vector3f[4];
		Vector2f[] uvs = new Vector2f[4];
		for (int i = 0; i < 4; i++) {
			corners[i] = FaceInfo.fromFacing(side).getVertexInfo(i).select(from, to);
			uvs[i] = new Vector2f(CuboidFace.getU(face.uvs(), face.rotation(), i) * SHEET_WIDTH,
					CuboidFace.getV(face.uvs(), face.rotation(), i) * SHEET_HEIGHT);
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
}
