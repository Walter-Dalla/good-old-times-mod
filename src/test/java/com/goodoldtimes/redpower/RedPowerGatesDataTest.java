package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.goodoldtimes.redpower.logic.GateKind;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of RedPower gates written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerGatesDataTest {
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

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
