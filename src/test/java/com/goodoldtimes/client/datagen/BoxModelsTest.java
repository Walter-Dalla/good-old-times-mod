package com.goodoldtimes.client.datagen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import java.util.Map;

import com.goodoldtimes.client.core.SheetPixels;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

/** The text is compared, not the object: it also fixes the key order and 4 against 4.0. */
class BoxModelsTest {
	@Test
	void cubeHasOneTexturePerFace() {
		assertJson("""
				{"parent": "minecraft:block/block",
				"textures": {"particle": "m:w", "down": "m:d", "up": "m:u", "north": "m:n", "south": "m:s", "west": "m:w", "east": "m:e"},
				"elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
					"down": {"texture": "#down", "cullface": "down"},
					"up": {"texture": "#up", "cullface": "up"},
					"north": {"texture": "#north", "cullface": "north"},
					"south": {"texture": "#south", "cullface": "south"},
					"west": {"texture": "#west", "cullface": "west"},
					"east": {"texture": "#east", "cullface": "east"}}}]}
				""", BoxModels.cube("m:d", "m:u", "m:n", "m:s", "m:w", "m:e"));
	}

	@Test
	void faceLeftOutIsNotWritten() {
		Map<String, String> faces = BoxModels.faces("#end", "#end", "#side");
		faces.remove("down");
		assertJson("""
				{"from": [4, 0, 4], "to": [12, 8, 12], "faces": {
					"up": {"texture": "#end"},
					"north": {"texture": "#side"},
					"south": {"texture": "#side"},
					"west": {"texture": "#side"},
					"east": {"texture": "#side"}}}
				""", BoxModels.element(new int[] {4, 0, 4}, new int[] {12, 8, 12}, faces));
	}

	@Test
	void fractionalBoxWithUvAndOneCulledFace() {
		assertJson("""
				{"from": [-0.8, 0.0, 5.6], "to": [16.8, 10.4, 10.4], "faces": {
					"up": {"uv": [0.0, 0.0, 16.0, 16.0], "texture": "#glow", "cullface": "up"},
					"north": {"texture": "#glow"}}}
				""", BoxModels.element(new double[] {-0.8, 0, 5.6}, new double[] {16.8, 10.4, 10.4},
				Map.of("north", "#glow", "up", "#glow"), Map.of("up", new double[] {0, 0, 16, 16}), List.of("up")));
	}

	/** 8 x 12 x 8 pixels at (4, 4, 4): on the 64 x 32 sheet a pixel is 0.25 wide and 0.5 high. */
	@Test
	void unwrappedBoxReadsItsSheet() {
		assertJson("""
				{"from": [4, 4, 4], "to": [12, 16, 12], "faces": {
					"up": {"uv": [4.0, 4.0, 6.0, 0.0], "texture": "#trunk"},
					"north": {"uv": [4.0, 10.0, 2.0, 4.0], "texture": "#trunk", "cullface": "north"},
					"south": {"uv": [8.0, 10.0, 6.0, 4.0], "texture": "#trunk"},
					"west": {"uv": [2.0, 10.0, 0.0, 4.0], "texture": "#trunk"},
					"east": {"uv": [6.0, 10.0, 4.0, 4.0], "texture": "#trunk"}}}
				""", BoxModels.unwrapped("#trunk", new int[] {4, 4, 4}, new int[] {8, 12, 8}, List.of("down"), List.of("north")));
	}

	/** The resource tank of the generated {@code block/bio_generator.json}: three different sizes, every face drawn. */
	@Test
	void unwrappedBoxWithAllItsFaces() {
		assertJson("""
				{"from": [2, 0, 2], "to": [14, 16, 8], "faces": {
					"down": {"uv": [1.5, 0.0, 4.5, 3.0], "texture": "#resource"},
					"up": {"uv": [4.5, 3.0, 7.5, 0.0], "texture": "#resource"},
					"north": {"uv": [4.5, 11.0, 1.5, 3.0], "texture": "#resource"},
					"south": {"uv": [9.0, 11.0, 6.0, 3.0], "texture": "#resource"},
					"west": {"uv": [1.5, 11.0, 0.0, 3.0], "texture": "#resource"},
					"east": {"uv": [6.0, 11.0, 4.5, 3.0], "texture": "#resource"}}}
				""", BoxModels.unwrapped("#resource", new int[] {2, 0, 2}, new int[] {12, 16, 6}, List.of(), List.of()));
	}

	/** Three different sizes, so that no face can stand for another, against the box a renderer draws. */
	@Test
	void unwrappedBoxReadsTheSheetAsARendererDoes() throws IOException {
		JsonObject model = BoxModels.model(BoxModels.BLOCK, BoxModels.textures("s", "m:s"),
				List.of(BoxModels.unwrapped("#s", new int[] {2, 0, 2}, new int[] {12, 16, 6}, List.of(), List.of())));
		BufferedImage sheet = SheetPixels.sheet("block/bio_generator_tank_empty");
		SheetPixels.assertSamePixels("tank", SheetPixels.elements(new StringReader(model.toString())).getFirst(), sheet, 0,
				SheetPixels.part(2, 0, 2, 12, 16, 6), sheet);
	}

	@Test
	void tintedModelTintsEveryFaceOfEveryElement() {
		JsonObject model = BoxModels.model(BoxModels.BLOCK, BoxModels.textures("s", "m:s"), List.of(
				BoxModels.element(new int[] {0, 0, 0}, new int[] {1, 1, 1}, Map.of("up", "#s")),
				BoxModels.element(new int[] {1, 1, 1}, new int[] {2, 2, 2}, Map.of("down", "#s", "north", "#s"))));
		assertJson("""
				{"parent": "minecraft:block/block", "textures": {"s": "m:s"}, "elements": [
					{"from": [0, 0, 0], "to": [1, 1, 1], "faces": {"up": {"texture": "#s", "tintindex": 0}}},
					{"from": [1, 1, 1], "to": [2, 2, 2], "faces": {
						"down": {"texture": "#s", "tintindex": 0}, "north": {"texture": "#s", "tintindex": 0}}}]}
				""", BoxModels.tinted(model, 0));
	}

	private static void assertJson(String expected, JsonObject actual) {
		assertEquals(JsonParser.parseString(expected).toString(), actual.toString());
	}
}
