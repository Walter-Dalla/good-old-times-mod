package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import com.goodoldtimes.client.ic2.MiningLaserRenderer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.world.phys.Vec3;

/**
 * Reads the mining laser's data written by {@code runDatagen}, the lang files and the ids doc as
 * plain files: its flat model and texture, every text it shows in both languages, its id row and
 * its recipe ({@code docs/modpack/industrialcraft-2-ferramentas.md} § Receitas); and the corners the
 * beam's renderer draws.
 */
class Ic2LaserDataTest {
	private static final Path IDS = Path.of("docs/modpack/ids.md");
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";

	/** Lang key, English text, Portuguese text: the item, the seven modes, the two chat lines, the three keys and their category. */
	static Stream<Arguments> names() {
		String mode = "item.good-old-times.mining_laser.mode.";
		return Stream.of(
				Arguments.of("item.good-old-times.mining_laser", "Mining Laser", "Laser de Mineração"),
				Arguments.of(mode + "mining", "Mining", "Mineração"),
				Arguments.of(mode + "low_focus", "Low-Focus", "Foco Curto"),
				Arguments.of(mode + "long_range", "Long-Range", "Longo Alcance"),
				Arguments.of(mode + "horizontal", "Horizontal", "Horizontal"),
				Arguments.of(mode + "super_heat", "Super-Heat", "Superaquecimento"),
				Arguments.of(mode + "scatter", "Scatter", "Dispersão"),
				Arguments.of(mode + "explosive", "Explosive", "Explosivo"),
				Arguments.of("message.good-old-times.laser_mode", "Laser Mode: %s", "Modo do laser: %s"),
				Arguments.of("message.good-old-times.laser_angle_too_steep", "The mining laser cannot fire at such a steep angle",
						"O laser de mineração não dispara num ângulo tão inclinado"),
				Arguments.of("key.good-old-times.alt", "ALT Key", "Tecla ALT"),
				Arguments.of("key.good-old-times.boost", "Boost Key", "Tecla de Impulso"),
				Arguments.of("key.good-old-times.mode_switch", "Mode Switch Key", "Tecla de Troca de Modo"),
				Arguments.of("key.category.good-old-times.main", "Good Old Times", "Good Old Times"));
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static String name(String key, String lang) throws IOException {
		JsonElement value = read(LANG.resolve(lang + ".json")).get(key);
		return value == null ? null : value.getAsString();
	}

	@Test
	void laserHasFlatModelAndTexture() throws IOException {
		JsonObject model = read(ASSETS.resolve("items/mining_laser.json")).getAsJsonObject("model");
		assertEquals(NS + "item/mining_laser", model.get("model").getAsString());
		JsonObject flat = read(ASSETS.resolve("models/item/mining_laser.json"));
		assertEquals("minecraft:item/generated", flat.get("parent").getAsString());
		assertEquals(NS + "item/mining_laser", flat.getAsJsonObject("textures").get("layer0").getAsString());
		Ic2DustsDataTest.assertSixteenSquare(TEXTURES.resolve("item/mining_laser.png"));
		byte[] sheet = Files.readAllBytes(TEXTURES.resolve("entity/mining_laser.png"));
		assertEquals(32, ByteBuffer.wrap(sheet).getInt(16), "width of the beam's sheet");
		assertEquals(32, ByteBuffer.wrap(sheet).getInt(20), "height of the beam's sheet");
	}

	/** The numbers of the original's crossed renderer: sizes, place along the flight and parts of the sheet. */
	@Test
	void beamUsesTheOriginalSheet() {
		List<float[]> corners = beam(new PoseStack());
		assertEquals(24, corners.size(), "two sides of the tail square, four quads of the planes");
		assertEquals(Set.of("-7.0 -2.0 -2.0 0.0 5.0", "-7.0 -2.0 2.0 5.0 5.0", "-7.0 2.0 2.0 5.0 10.0", "-7.0 2.0 -2.0 0.0 10.0",
				"-7.0 2.0 -2.0 0.0 5.0", "-7.0 2.0 2.0 5.0 5.0", "-7.0 -2.0 2.0 5.0 10.0", "-7.0 -2.0 -2.0 0.0 10.0"), rows(corners.subList(0, 8)));
		assertEquals(Set.of("-8.0 -2.0 0.0 0.0 0.0", "8.0 -2.0 0.0 16.0 0.0", "8.0 2.0 0.0 16.0 5.0", "-8.0 2.0 0.0 0.0 5.0",
				"-8.0 0.0 -2.0 0.0 0.0", "8.0 0.0 -2.0 16.0 0.0", "8.0 0.0 2.0 16.0 5.0", "-8.0 0.0 2.0 0.0 5.0",
				"-8.0 2.0 0.0 0.0 0.0", "8.0 2.0 0.0 16.0 0.0", "8.0 -2.0 0.0 16.0 5.0", "-8.0 -2.0 0.0 0.0 5.0",
				"-8.0 0.0 2.0 0.0 0.0", "8.0 0.0 2.0 16.0 0.0", "8.0 0.0 -2.0 16.0 5.0", "-8.0 0.0 -2.0 0.0 5.0"), rows(corners.subList(8, 24)));
		assertEquals(0.05625F, MiningLaserRenderer.SCALE);
		assertEquals(-4.0F, MiningLaserRenderer.OFFSET);
	}

	/** Along any heading the planes run from 0.675 behind the entity to 0.225 ahead of it. */
	@ParameterizedTest
	@CsvSource({"0, 30, 0, 0.5, 0.8660254", "90, 0, 1, 0, 0", "180, 0, 0, 0, -1", "-90, 0, -1, 0, 0", "90, -90, 0, -1, 0"})
	void beamLiesAlongTheFlight(float yaw, float pitch, float x, float y, float z) {
		PoseStack stack = new PoseStack();
		MiningLaserRenderer.turn(stack, yaw, pitch);
		float back = 0.0F;
		float ahead = 0.0F;
		for (float[] corner : beam(stack)) {
			float along = corner[0] * x + corner[1] * y + corner[2] * z;
			back = Math.min(back, along);
			ahead = Math.max(ahead, along);
			float square = corner[0] * corner[0] + corner[1] * corner[1] + corner[2] * corner[2];
			assertTrue(square - along * along < 0.0254F, "a corner strays from the flight");
		}
		assertEquals(-0.675F, back, 1.0E-4F);
		assertEquals(0.225F, ahead, 1.0E-4F);
	}

	/** Motion, then the yaw and pitch it gives and whether the beam is drawn: all but level and exactly south. */
	@ParameterizedTest
	@CsvSource({
			"0, 0, 1, 0, 0, false",
			"0, 0, 0, 0, 0, false",
			"0.001, 0, 1, 0.0573, 0, true",
			"-0.001, 0, 1, -0.0573, 0, true",
			"0, 0.001, 1, 0, 0.0573, true",
			"1, 0, 0, 90, 0, true",
			"0, 0, -1, 180, 0, true",
			"-1, 0, 0, -90, 0, true",
			"1, 0, 1, 45, 0, true",
			"0, 1, 0, 0, 90, true",
			"0, -1, 0, 0, -90, true",
			"0.6, 0.8, 0, 90, 53.1301, true",
			"0, -0.8, -0.6, 180, -53.1301, true"})
	void beamHeadingComesFromTheMotion(double x, double y, double z, float yaw, float pitch, boolean drawn) {
		Vec3 motion = new Vec3(x, y, z);
		assertEquals(yaw, MiningLaserRenderer.yaw(motion), 1.0E-3F);
		assertEquals(pitch, MiningLaserRenderer.pitch(motion), 1.0E-3F);
		assertEquals(drawn, MiningLaserRenderer.drawn(MiningLaserRenderer.yaw(motion), MiningLaserRenderer.pitch(motion)));
	}

	private static Set<String> rows(List<float[]> corners) {
		return corners.stream().map(c -> (c[0] + 0.0F) + " " + (c[1] + 0.0F) + " " + (c[2] + 0.0F) + " " + c[3] * 32 + " " + c[4] * 32)
				.collect(Collectors.toSet());
	}

	/** Every corner the renderer draws: x, y, z, u, v. */
	private static List<float[]> beam(PoseStack stack) {
		List<float[]> corners = new ArrayList<>();
		MiningLaserRenderer.draw(stack.last(), new VertexConsumer() {
			@Override
			public VertexConsumer addVertex(float x, float y, float z) {
				corners.add(new float[] {x, y, z, 0.0F, 0.0F});
				return this;
			}

			@Override
			public VertexConsumer setUv(float u, float v) {
				corners.getLast()[3] = u;
				corners.getLast()[4] = v;
				return this;
			}

			@Override
			public VertexConsumer setColor(int red, int green, int blue, int alpha) {
				return this;
			}

			@Override
			public VertexConsumer setColor(int colour) {
				return this;
			}

			@Override
			public VertexConsumer setUv1(int u, int v) {
				return this;
			}

			@Override
			public VertexConsumer setUv2(int u, int v) {
				return this;
			}

			@Override
			public VertexConsumer setUv3(float u, float v) {
				return this;
			}

			@Override
			public VertexConsumer setNormal(float x, float y, float z) {
				return this;
			}

			@Override
			public VertexConsumer setLineWidth(float width) {
				return this;
			}
		}, 0);
		return corners;
	}

	@ParameterizedTest
	@MethodSource("names")
	void textIsNamedInBothLanguages(String key, String english, String portuguese) throws IOException {
		assertEquals(english, name(key, "en_us"), "en_us " + key);
		assertEquals(portuguese, name(key, "pt_br"), "pt_br " + key);
	}

	@Test
	void laserHasItsIdRow() throws IOException {
		List<String> rows = new ArrayList<>();
		boolean inside = false;
		for (String line : Files.readAllLines(IDS)) {
			if (line.startsWith("#")) {
				inside = line.equals("### IC2: laser");
			} else if (inside && line.startsWith("| `")) {
				rows.add(line);
			}
		}
		assertEquals(List.of("| `" + NS + "mining_laser` | item | `ic2` | ic2-electric-items |"), rows);
	}

	/**
	 * Redstone, two energy crystals; two advanced alloys and an advanced circuit; a gap and two
	 * advanced alloys. Electric shaped: the laser keeps the crystals' charge.
	 */
	@Test
	void recipeIsTheOriginalShape() throws IOException {
		JsonObject json = read(RECIPES.resolve("mining_laser.json"));
		assertEquals(NS + "electric_shaped", json.get("type").getAsString());
		assertEquals(List.of("Rcc", "AAC", " AA"), json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
		Map<String, String> key = new TreeMap<>();
		json.getAsJsonObject("key").entrySet().forEach(entry -> key.put(entry.getKey(), entry.getValue().getAsString()));
		assertEquals(Map.of("R", "#c:dusts/redstone", "c", NS + "energy_crystal", "A", NS + "advanced_alloy", "C", NS + "advanced_circuit"), key);
		JsonObject result = json.getAsJsonObject("result");
		assertNotNull(result);
		assertEquals(NS + "mining_laser", result.get("id").getAsString());
		assertFalse(result.has("count") && result.get("count").getAsInt() != 1, "count " + result.get("count"));
	}
}
