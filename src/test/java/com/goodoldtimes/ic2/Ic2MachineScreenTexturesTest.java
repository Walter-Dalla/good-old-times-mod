package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.goodoldtimes.client.ic2.IronFurnaceScreen;
import com.goodoldtimes.ic2.machine.MachineKind;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Checks the machine textures as plain files (ic2-machines-22): the faces, cut from the original
 * sheet, and the screens, the original's own sheets. Each exists with the size its model or screen
 * expects, read from the PNG header, and the working look differs from the idle one on the faces
 * where the original's does. Only the names of the iron furnace's pictures come from a screen class.
 */
class Ic2MachineScreenTexturesTest {
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final Path MODELS = Path.of("src/main/generated/assets/good-old-times/models/block");
	private static final List<String> FACES = List.of("down", "up", "north", "south", "west", "east");
	/** The machines outside the common cycle, each with its own screen named after its id. */
	private static final List<String> SPECIAL_MACHINES = List.of("induction_furnace", "canning_machine", "electrolyzer", "mass_fabricator");

	/** Width and height from the IHDR chunk, which every PNG starts with (bytes 16 to 23). */
	private static int[] size(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		byte[] bytes = Files.readAllBytes(file);
		assertTrue(bytes.length >= 24, "too short for a PNG: " + file);
		assertEquals("IHDR", new String(bytes, 12, 4, StandardCharsets.US_ASCII), "not a PNG: " + file);
		ByteBuffer header = ByteBuffer.wrap(bytes, 16, 8);
		return new int[] {header.getInt(), header.getInt()};
	}

	private static void assertSize(String relative, int width, int height) throws IOException {
		int[] actual = size(TEXTURES.resolve(relative));
		assertEquals(width, actual[0], "width of " + relative);
		assertEquals(height, actual[1], "height of " + relative);
	}

	/** The texture a model puts on a face, checked to be a 16 x 16 PNG. */
	private static byte[] face(String model, String face) throws IOException {
		JsonObject textures = JsonParser.parseString(Files.readString(MODELS.resolve(model + ".json"))).getAsJsonObject().getAsJsonObject("textures");
		String texture = textures.get(face).getAsString().replace("good-old-times:", "") + ".png";
		assertSize(texture, 16, 16);
		return Files.readAllBytes(TEXTURES.resolve(texture));
	}

	/** The faces whose picture changes from one model to the other, in the order of {@link #FACES}. */
	private static String changedFaces(String model, String other) throws IOException {
		List<String> changed = new ArrayList<>();
		for (String face : FACES) {
			if (!Arrays.equals(face(model, face), face(other, face))) {
				changed.add(face);
			}
		}
		return String.join(" ", changed);
	}

	/** The faces that change while the machine works are those whose tiles differ in the original sheet. */
	@ParameterizedTest
	@CsvSource({
		"macerator, up", "extractor, north south west east", "compressor, north", "electric_furnace, north west east",
		"recycler, north", "iron_furnace, north", "induction_furnace, north", "canning_machine, north",
		"electrolyzer, north south west east", "mass_fabricator, south west east"})
	void machineFacesExistAndLightUp(String machine, String lit) throws IOException {
		assertEquals(lit, changedFaces(machine, machine + "_active"));
	}

	/** Running with amplifier looks like plain running: the original has no picture for it. */
	@Test
	void massFabricatorLooksTheSameWithScrap() throws IOException {
		assertEquals("", changedFaces("mass_fabricator_active", "mass_fabricator_scrap"));
	}

	@Test
	void screenTexturesExist() throws IOException {
		for (String machine : SPECIAL_MACHINES) {
			assertSize("gui/container/" + machine + ".png", 256, 256);
		}
	}

	/** ElectricMachineScreen shows {@code gui/container/<id>.png} of the menu's kind: five sheets, no two equal. */
	@Test
	void everyElectricMachineHasItsOwnScreen() throws IOException {
		Set<String> sheets = new HashSet<>();
		for (MachineKind kind : MachineKind.values()) {
			String sheet = "gui/container/" + kind.id() + ".png";
			assertSize(sheet, 256, 256);
			assertTrue(sheets.add(HexFormat.of().formatHex(Files.readAllBytes(TEXTURES.resolve(sheet)))), "same picture as another machine: " + sheet);
		}
	}

	/** As in the original, the iron furnace shows the game's own furnace pictures: the names it asks for exist in the game. */
	@Test
	void ironFurnaceShowsTheGamesOwnFurnace() {
		assertEquals("minecraft:textures/gui/container/furnace.png", IronFurnaceScreen.BACKGROUND.toString());
		assertEquals("minecraft:container/furnace/lit_progress", IronFurnaceScreen.FLAME.toString());
		assertEquals("minecraft:container/furnace/burn_progress", IronFurnaceScreen.ARROW.toString());
		for (String picture : List.of("container/furnace", "sprites/container/furnace/lit_progress", "sprites/container/furnace/burn_progress")) {
			assertNotNull(IronFurnaceScreen.class.getResource("/assets/minecraft/textures/gui/" + picture + ".png"), picture);
		}
	}
}
