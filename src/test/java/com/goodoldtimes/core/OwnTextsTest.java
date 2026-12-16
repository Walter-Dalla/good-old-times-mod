package com.goodoldtimes.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The texts that once were equal to the original mods' keep our own words (technical-fixes-53). The
 * search for any other copied text is {@code tools/check-copied-texts.py}, which needs the originals.
 */
class OwnTextsTest {
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
		"message.good-old-times.laser_angle_too_steep | The mining laser cannot fire at such a steep angle | O laser de mineração não dispara num ângulo tão inclinado",
		"message.good-old-times.lossless_enabled | The wrench now removes machines without loss | A chave agora retira máquinas sem perda",
		"message.good-old-times.lossless_disabled | The wrench no longer removes machines without loss | A chave não retira mais máquinas sem perda",
		"message.good-old-times.wrench_not_enough_energy | The wrench lacks the energy to remove without loss | Falta energia na chave para retirar sem perda",
		"message.good-old-times.frequency_transmitter.linked | The transmitter now points at this teleporter. | O transmissor agora aponta para este teletransportador.",
		"message.good-old-times.frequency_transmitter.self | A teleporter cannot be its own target. | Um teletransportador não pode ser o próprio destino.",
		"message.good-old-times.painter_refill_on | The painter now refills itself from dyes | O pintor agora se recarrega com corantes",
		"message.good-old-times.painter_refill_off | The painter no longer refills itself | O pintor não se recarrega mais sozinho",
		"message.good-old-times.personal_safe_not_empty | Empty the safe before removing it with a wrench | Esvazie o cofre antes de retirá-lo com a chave",
		"container.good-old-times.logistics.supplier.title | Stock to keep here | Estoque a manter aqui",
		"container.good-old-times.logistics.liquid_supplier.title | Liquids to keep here | Líquidos a manter aqui"})
	void textIsOurs(String key, String english, String portuguese) throws IOException {
		assertEquals(english, text("en_us", key));
		assertEquals(portuguese, text("pt_br", key));
	}

	private static String text(String language, String key) throws IOException {
		JsonObject texts = JsonParser.parseString(Files.readString(LANG.resolve(language + ".json"))).getAsJsonObject();
		return texts.get(key).getAsString();
	}
}
