package com.goodoldtimes.buildcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * The animated strips {@code tools/liquid-frames.py} writes: 32 square frames, one per tick. The game
 * reads a strip with no {@code .mcmeta} as one tall still sprite.
 */
class LiquidTexturesDataTest {
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures/block");
	private static final int FRAMES = 32;

	@ParameterizedTest
	@CsvSource({"oil_still, 16", "oil_flow, 32", "fuel_still, 16", "fuel_flow, 32"})
	void stripHasThirtyTwoSquareFrames(String name, int side) throws IOException {
		BufferedImage image = ImageIO.read(TEXTURES.resolve(name + ".png").toFile());
		assertNotNull(image, name);
		assertEquals(side, image.getWidth(), "width of " + name);
		assertEquals(FRAMES * side, image.getHeight(), "height of " + name);
	}

	@ParameterizedTest
	@CsvSource({"oil_still", "oil_flow", "fuel_still", "fuel_flow"})
	void stripPlaysOneFramePerTick(String name) throws IOException {
		Path path = TEXTURES.resolve(name + ".png.mcmeta");
		assertTrue(Files.isRegularFile(path), "missing " + path);
		JsonObject animation = JsonParser.parseString(Files.readString(path)).getAsJsonObject().getAsJsonObject("animation");
		assertEquals(1, animation.get("frametime").getAsInt());
	}
}
