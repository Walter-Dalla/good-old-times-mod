package com.goodoldtimes.client.redpower;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.goodoldtimes.client.redpower.GateGeometry.Models;
import com.goodoldtimes.client.redpower.GateGeometry.Picture;
import com.goodoldtimes.client.redpower.GateGeometry.Point;
import com.goodoldtimes.client.redpower.GateGeometry.Quad;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

/**
 * Reads {@code redpower/gate_models.json}, the models of the array cells and of the bus transceiver. No Minecraft class.
 * The format is in the header of {@code tools/extract/redpower-gate-models.py}, which writes the file.
 */
final class GateModels {
	static final String FILE = "redpower/gate_models.json";
	/** The key beside the models: what the items draw. */
	private static final String ITEMS = "items";
	private static final int CORNERS = 4;
	/** x, y, z, u, v and the normal. */
	private static final int NUMBERS = 8;

	private GateModels() {
	}

	/** Throws {@link JsonParseException} for a file of another shape. */
	static Models parse(Reader file) {
		try {
			Map<String, Map<String, List<Quad>>> models = new HashMap<>();
			Map<String, List<String>> items = new HashMap<>();
			for (Map.Entry<String, JsonElement> entry : JsonParser.parseReader(file).getAsJsonObject().entrySet()) {
				JsonObject value = entry.getValue().getAsJsonObject();
				if (entry.getKey().equals(ITEMS)) {
					value.entrySet().forEach(item -> items.put(item.getKey(),
							item.getValue().getAsJsonArray().asList().stream().map(JsonElement::getAsString).toList()));
				} else {
					Map<String, List<Quad>> groups = new HashMap<>();
					value.entrySet().forEach(group -> groups.put(group.getKey(),
							group.getValue().getAsJsonArray().asList().stream().map(face -> face(face.getAsJsonArray())).toList()));
					models.put(entry.getKey(), groups);
				}
			}
			return new Models(models, items);
		} catch (IllegalStateException | NumberFormatException | UnsupportedOperationException exception) {
			throw new JsonParseException(exception);
		}
	}

	private static Quad face(JsonArray corners) {
		if (corners.size() != CORNERS) {
			throw new JsonParseException("a face with " + corners.size() + " corners");
		}
		List<Point> points = new ArrayList<>();
		double light = 0;
		for (JsonElement corner : corners) {
			double[] n = corner.getAsJsonArray().asList().stream().mapToDouble(JsonElement::getAsDouble).toArray();
			if (n.length != NUMBERS) {
				throw new JsonParseException("a corner with " + n.length + " numbers");
			}
			points.add(new Point(n[0], n[1], n[2], n[3], n[4]));
			light = GateGeometry.light(n[5], n[6], n[7]);
		}
		return new Quad(Picture.ARRAY, List.copyOf(points), light, false);
	}
}
