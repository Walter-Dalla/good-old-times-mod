package com.goodoldtimes.client.datagen;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/**
 * Writes the JSON of block models made of boxes, for the datagen classes. Faces are named as the game
 * names the directions ({@link #FACES}) and textures are strings, so this class needs no game class.
 */
public final class BoxModels {
	/** The six faces, in the order an element writes them. */
	public static final List<String> FACES = List.of("down", "up", "north", "south", "west", "east");
	/** The parent of every block model of boxes. */
	public static final String BLOCK = "minecraft:block/block";

	/** Width and height, in pixels, of the sheet of an {@link #unwrapped} box. */
	private static final int SHEET_WIDTH = 64;
	private static final int SHEET_HEIGHT = 32;

	private BoxModels() {
	}

	/** A model of {@code elements}; {@code textures} gives each texture name its texture. */
	public static JsonObject model(String parent, Map<String, String> textures, List<JsonObject> elements) {
		JsonObject model = new JsonObject();
		model.addProperty("parent", parent);
		JsonObject textureEntries = new JsonObject();
		textures.forEach(textureEntries::addProperty);
		model.add("textures", textureEntries);
		JsonArray boxes = new JsonArray();
		elements.forEach(boxes::add);
		model.add("elements", boxes);
		return model;
	}

	/** A full cube, one texture per face, each hidden behind a full neighbour; the particle is the west one. */
	public static JsonObject cube(String down, String up, String north, String south, String west, String east) {
		Map<String, String> faces = new HashMap<>();
		FACES.forEach(face -> faces.put(face, "#" + face));
		return model(BLOCK,
				textures("particle", west, "down", down, "up", up, "north", north, "south", south, "west", west, "east", east),
				List.of(element(new int[] {0, 0, 0}, new int[] {16, 16, 16}, faces, Map.of(), FACES)));
	}

	/** A box from {@code from} to {@code to}; {@code faces} gives each face its texture, and a face left out is not drawn. */
	public static JsonObject element(int[] from, int[] to, Map<String, String> faces) {
		return element(from, to, faces, Map.of(), List.of());
	}

	/**
	 * The same, with the rectangle of the texture ({@code u1, v1, u2, v2}) of each face in {@code uvs},
	 * and the faces in {@code culled} hidden behind a full neighbour on their side.
	 */
	public static JsonObject element(int[] from, int[] to, Map<String, String> faces, Map<String, double[]> uvs,
			Collection<String> culled) {
		return element(vector(from), vector(to), faces, uvs, culled);
	}

	/** The same, for a box whose corners are not on whole pixels. */
	public static JsonObject element(double[] from, double[] to, Map<String, String> faces, Map<String, double[]> uvs,
			Collection<String> culled) {
		return element(vector(from), vector(to), faces, uvs, culled);
	}

	/**
	 * A box with its lowest corner at {@code from} and {@code size} (width, height, depth) pixels big,
	 * textured with its unwrap from the corner of a 64 x 32 sheet: for width w, height h and depth d the
	 * bottom is at (d, 0), the top at (d + w, 0) and the four sides in a row from (0, d), each h high.
	 * The faces lie on the box as a renderer's {@code ModelPart} draws them, and as the 1.2.5 one did,
	 * with no flip: the sides upside down and mirrored, the top mirrored along z.
	 * The faces in {@code skipped} are not drawn; {@code culled} as in {@link #element}.
	 */
	public static JsonObject unwrapped(String texture, int[] from, int[] size, Collection<String> skipped, Collection<String> culled) {
		int w = size[0];
		int h = size[1];
		int d = size[2];
		Map<String, double[]> uvs = new HashMap<>();
		uvs.put("down", sheetArea(d, 0, w, d));
		uvs.put("up", sheetArea(d + w, d, w, -d));
		uvs.put("west", sheetArea(d, d + h, -d, -h));
		uvs.put("north", sheetArea(d + w, d + h, -w, -h));
		uvs.put("east", sheetArea(d + w + d, d + h, -d, -h));
		uvs.put("south", sheetArea(d + w + d + w, d + h, -w, -h));
		Map<String, String> faces = faces(texture, texture, texture);
		faces.keySet().removeAll(skipped);
		return element(from, new int[] {from[0] + w, from[1] + h, from[2] + d}, faces, uvs, culled);
	}

	/** {@code model} with every face of every element tinted by the item's tint {@code index}; returns the same object. */
	public static JsonObject tinted(JsonObject model, int index) {
		for (var element : model.getAsJsonArray("elements")) {
			for (var face : element.getAsJsonObject().getAsJsonObject("faces").entrySet()) {
				face.getValue().getAsJsonObject().addProperty("tintindex", index);
			}
		}
		return model;
	}

	/** The faces of a box with {@code side} on the four horizontal ones. */
	public static Map<String, String> faces(String down, String up, String side) {
		Map<String, String> faces = new HashMap<>();
		FACES.forEach(face -> faces.put(face, side));
		faces.put("down", down);
		faces.put("up", up);
		return faces;
	}

	/** Texture names and their textures, in pairs, kept in this order. */
	public static Map<String, String> textures(String... namesAndTextures) {
		Map<String, String> textures = new LinkedHashMap<>();
		for (int i = 0; i < namesAndTextures.length; i += 2) {
			textures.put(namesAndTextures[i], namesAndTextures[i + 1]);
		}
		return textures;
	}

	private static JsonObject element(JsonArray from, JsonArray to, Map<String, String> faces, Map<String, double[]> uvs,
			Collection<String> culled) {
		JsonObject faceEntries = new JsonObject();
		for (String face : FACES) {
			if (!faces.containsKey(face)) {
				continue;
			}
			JsonObject entry = new JsonObject();
			if (uvs.containsKey(face)) {
				entry.add("uv", vector(uvs.get(face)));
			}
			entry.addProperty("texture", faces.get(face));
			if (culled.contains(face)) {
				entry.addProperty("cullface", face);
			}
			faceEntries.add(face, entry);
		}
		JsonObject element = new JsonObject();
		element.add("from", from);
		element.add("to", to);
		element.add("faces", faceEntries);
		return element;
	}

	/** The sheet's rectangle from pixel ({@code u}, {@code v}), in the 16 x 16 units of a model; a negative size reads it backwards. */
	private static double[] sheetArea(int u, int v, int width, int height) {
		return new double[] {16.0 * u / SHEET_WIDTH, 16.0 * v / SHEET_HEIGHT, 16.0 * (u + width) / SHEET_WIDTH,
				16.0 * (v + height) / SHEET_HEIGHT};
	}

	private static JsonArray vector(int[] values) {
		JsonArray vector = new JsonArray();
		for (int value : values) {
			vector.add(value);
		}
		return vector;
	}

	private static JsonArray vector(double[] values) {
		JsonArray vector = new JsonArray();
		for (double value : values) {
			vector.add(value);
		}
		return vector;
	}
}
