package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Path;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/**
 * Reads the loot tables of the storage blocks and transformers as plain JSON (ic2-machines-41):
 * the BatBox and the LV transformer drop themselves, the MFE, MFSU and MV and HV transformers a
 * machine block, as in 1.95b. No game class is loaded.
 */
class Ic2StorageDropsDataTest {
	private static final Path BLOCKS = Ic2MaterialCraftingDataTest.GENERATED.resolve("good-old-times/loot_table/blocks");

	@ParameterizedTest
	@CsvSource({
		"batbox, batbox",
		"mfe, machine_block",
		"mfsu, machine_block",
		"lv_transformer, lv_transformer",
		"mv_transformer, machine_block",
		"hv_transformer, machine_block"})
	void minedBlockDropsWhatTheSpecSays(String block, String drop) throws IOException {
		JsonObject table = Ic2MaterialCraftingDataTest.read(BLOCKS.resolve(block + ".json"));
		assertEquals("minecraft:block", table.get("type").getAsString(), block);
		JsonArray pools = table.getAsJsonArray("pools");
		assertEquals(1, pools.size(), block);
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size(), block);
		JsonObject entry = entries.get(0).getAsJsonObject();
		assertEquals("minecraft:item", entry.get("type").getAsString(), block);
		assertEquals(Ic2MaterialCraftingDataTest.NS + drop, entry.get("name").getAsString(), block);
	}
}
