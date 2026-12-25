package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.goodoldtimes.redpower.logic.GateKind;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of RedPower gates written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerGatesDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path ITEMS = Path.of("src/main/generated/assets/good-old-times/items");

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.redpower_timer", "Timer", "Temporizador"),
				Arguments.of("item.good-old-times.sequencer", "Sequencer", "Sequenciador"),
				Arguments.of("item.good-old-times.state_cell", "State Cell", "Célula de Estado"),
				Arguments.of("item.good-old-times.rs_latch", "RS Latch", "Trava RS"),
				Arguments.of("item.good-old-times.nor_gate", "NOR Gate", "Porta NOR"),
				Arguments.of("item.good-old-times.redpower_or_gate", "OR Gate", "Porta OR"),
				Arguments.of("item.good-old-times.nand_gate", "NAND Gate", "Porta NAND"),
				Arguments.of("item.good-old-times.redpower_and_gate", "AND Gate", "Porta AND"),
				Arguments.of("item.good-old-times.xnor_gate", "XNOR Gate", "Porta XNOR"),
				Arguments.of("item.good-old-times.xor_gate", "XOR Gate", "Porta XOR"),
				Arguments.of("item.good-old-times.pulse_former", "Pulse Former", "Formador de Pulso"),
				Arguments.of("item.good-old-times.toggle_latch", "Toggle Latch", "Trava Alternadora"),
				Arguments.of("item.good-old-times.not_gate", "NOT Gate", "Porta NOT"),
				Arguments.of("item.good-old-times.buffer_gate", "Buffer Gate", "Porta Buffer"),
				Arguments.of("item.good-old-times.multiplexer", "Multiplexer", "Multiplexador"),
				Arguments.of("item.good-old-times.redpower_repeater", "Repeater Gate", "Porta Repetidora"),
				Arguments.of("item.good-old-times.synchronizer", "Synchronizer", "Sincronizador"),
				Arguments.of("item.good-old-times.randomizer", "Randomizer", "Aleatorizador"),
				Arguments.of("item.good-old-times.transparent_latch", "Transparent Latch", "Trava Transparente"),
				Arguments.of("item.good-old-times.light_sensor", "Light Sensor", "Sensor de Luz"),
				Arguments.of("item.good-old-times.null_cell", "Null Cell", "Célula Nula"),
				Arguments.of("item.good-old-times.invert_cell", "Invert Cell", "Célula Inversora"),
				Arguments.of("item.good-old-times.non_invert_cell", "Non-Invert Cell", "Célula Não Inversora"),
				Arguments.of("item.good-old-times.redpower_counter", "Counter", "Contador"),
				Arguments.of("item.good-old-times.bus_transceiver", "Bus Transceiver", "Transceptor de Barramento"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	/** The list of names above is typed; the ids and their order are the kinds'. */
	@Test
	void thereIsOneItemForEachKindInTheSameOrder() {
		assertEquals(Arrays.stream(GateKind.values()).map(kind -> "item.good-old-times." + kind.id()).toList(),
				names().map(row -> (String) row.get()[0]).toList());
	}

	@Test
	void everyItemNamesTheModelOfTheGates() throws IOException {
		for (GateKind kind : GateKind.values()) {
			JsonObject model = read(ITEMS.resolve(kind.id() + ".json")).getAsJsonObject("model");
			assertEquals("good-old-times:redpower_gate", model.get("type").getAsString(), kind.id());
		}
	}

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("redpower_timer", "{\"result\": {\"id\": \"good-old-times:redpower_timer\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BWB\", \"WPW\", \"ACA\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"A\": \"good-old-times:stone_anode\", \"C\": \"good-old-times:stone_cathode\", \"P\": \"good-old-times:stone_pointer\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("sequencer", "{\"result\": {\"id\": \"good-old-times:sequencer\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BCB\", \"CPC\", \"BCB\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"C\": \"good-old-times:stone_cathode\", \"P\": \"good-old-times:stone_pointer\"}}"),
				Arguments.of("state_cell", "{\"result\": {\"id\": \"good-old-times:state_cell\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BAC\", \"WSP\", \"BWB\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"A\": \"good-old-times:stone_anode\", \"C\": \"good-old-times:stone_cathode\", \"P\": \"good-old-times:stone_pointer\", \"S\": \"good-old-times:silicon_chip\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("rs_latch", "{\"result\": {\"id\": \"good-old-times:rs_latch\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"WWA\", \"CBC\", \"AWW\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"A\": \"good-old-times:stone_anode\", \"C\": \"good-old-times:stone_cathode\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("nor_gate", "{\"result\": {\"id\": \"good-old-times:nor_gate\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BAB\", \"WCW\", \"BWB\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"A\": \"good-old-times:stone_anode\", \"C\": \"good-old-times:stone_cathode\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("redpower_or_gate", "{\"result\": {\"id\": \"good-old-times:redpower_or_gate\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BCB\", \"WCW\", \"BWB\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"C\": \"good-old-times:stone_cathode\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("nand_gate", "{\"result\": {\"id\": \"good-old-times:nand_gate\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"AAA\", \"CCC\", \"BWB\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"A\": \"good-old-times:stone_anode\", \"C\": \"good-old-times:stone_cathode\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("redpower_and_gate", "{\"result\": {\"id\": \"good-old-times:redpower_and_gate\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"ACA\", \"CCC\", \"BWB\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"A\": \"good-old-times:stone_anode\", \"C\": \"good-old-times:stone_cathode\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("xnor_gate", "{\"result\": {\"id\": \"good-old-times:xnor_gate\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"ACA\", \"CAC\", \"WCW\"], \"key\": {\"A\": \"good-old-times:stone_anode\", \"C\": \"good-old-times:stone_cathode\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("xor_gate", "{\"result\": {\"id\": \"good-old-times:xor_gate\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"AWA\", \"CAC\", \"WCW\"], \"key\": {\"A\": \"good-old-times:stone_anode\", \"C\": \"good-old-times:stone_cathode\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("pulse_former", "{\"result\": {\"id\": \"good-old-times:pulse_former\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"ACA\", \"CAC\", \"WWB\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"A\": \"good-old-times:stone_anode\", \"C\": \"good-old-times:stone_cathode\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("toggle_latch", "{\"result\": {\"id\": \"good-old-times:toggle_latch\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BCB\", \"WLW\", \"BCB\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"C\": \"good-old-times:stone_cathode\", \"L\": \"minecraft:lever\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("not_gate", "{\"result\": {\"id\": \"good-old-times:not_gate\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BAB\", \"ACA\", \"BWB\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"A\": \"good-old-times:stone_anode\", \"C\": \"good-old-times:stone_cathode\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("buffer_gate", "{\"result\": {\"id\": \"good-old-times:buffer_gate\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"ACA\", \"WCW\", \"BWB\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"A\": \"good-old-times:stone_anode\", \"C\": \"good-old-times:stone_cathode\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("multiplexer", "{\"result\": {\"id\": \"good-old-times:multiplexer\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"ACA\", \"CBC\", \"ACW\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"A\": \"good-old-times:stone_anode\", \"C\": \"good-old-times:stone_cathode\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("redpower_repeater", "{\"result\": {\"id\": \"good-old-times:redpower_repeater\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BCW\", \"BAW\", \"BWC\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"A\": \"good-old-times:stone_anode\", \"C\": \"good-old-times:stone_cathode\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("synchronizer", "{\"result\": {\"id\": \"good-old-times:synchronizer\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"WCW\", \"SAS\", \"WWW\"], \"key\": {\"A\": \"good-old-times:stone_anode\", \"C\": \"good-old-times:stone_cathode\", \"S\": \"good-old-times:silicon_chip\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("randomizer", "{\"result\": {\"id\": \"good-old-times:randomizer\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BSB\", \"WWW\", \"SWS\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"S\": \"good-old-times:tainted_silicon_chip\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("transparent_latch", "{\"result\": {\"id\": \"good-old-times:transparent_latch\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"ACW\", \"CCC\", \"CWB\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"A\": \"good-old-times:stone_anode\", \"C\": \"good-old-times:stone_cathode\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("light_sensor", "{\"result\": {\"id\": \"good-old-times:light_sensor\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BWB\", \"BSB\", \"BBB\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"S\": \"good-old-times:blue_doped_wafer\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("null_cell", "{\"result\": {\"id\": \"good-old-times:null_cell\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BRB\", \"RRR\", \"BRB\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"R\": \"good-old-times:stone_redwire\"}}"),
				Arguments.of("invert_cell", "{\"result\": {\"id\": \"good-old-times:invert_cell\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BRB\", \"RPR\", \"BRB\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"P\": \"good-old-times:plate_assembly\", \"R\": \"good-old-times:stone_redwire\"}}"),
				Arguments.of("non_invert_cell", "{\"result\": {\"id\": \"good-old-times:non_invert_cell\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BRB\", \"RPR\", \"BRC\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"C\": \"good-old-times:stone_cathode\", \"P\": \"good-old-times:plate_assembly\", \"R\": \"good-old-times:stone_redwire\"}}"),
				Arguments.of("redpower_counter", "{\"result\": {\"id\": \"good-old-times:redpower_counter\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"BWB\", \"CPC\", \"BWB\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"C\": \"good-old-times:stone_cathode\", \"P\": \"good-old-times:stone_pointer\", \"W\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("bus_transceiver", "{\"result\": {\"id\": \"good-old-times:bus_transceiver\"}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"CCC\", \"WBW\", \"CCC\"], \"key\": {\"B\": \"good-old-times:stone_wafer\", \"C\": \"good-old-times:stone_bundle\", \"W\": \"good-old-times:red_doped_wafer\"}}"));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void recipeIsTheOneOfTheTable(String id, String json) throws IOException {
		assertEquals(JsonParser.parseString(json), read(DATA.resolve("good-old-times/recipe/" + id + ".json")), id);
	}

	/** The original has one recipe for each gate, and each makes one: no other file, of whatever type, makes a gate. */
	@Test
	void everyKindHasOneRecipe() throws IOException {
		List<String> gates = Arrays.stream(GateKind.values()).map(kind -> "good-old-times:" + kind.id()).sorted().toList();
		List<String> made = new ArrayList<>();
		try (Stream<Path> files = Files.walk(DATA.resolve("good-old-times/recipe"))) {
			for (Path file : files.filter(one -> one.toString().endsWith(".json")).toList()) {
				// The result is an object with an id, or the id alone.
				JsonElement result = read(file).get("result");
				JsonElement id = result instanceof JsonObject stack ? stack.get("id") : result;
				if (id != null && id.isJsonPrimitive() && gates.contains(id.getAsString())) {
					made.add(id.getAsString());
				}
			}
		}
		assertEquals(gates, made.stream().sorted().toList());
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
