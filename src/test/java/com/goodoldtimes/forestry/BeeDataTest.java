package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.forestry.apiculture.Genome;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;

/** The saved form of a bee and what it refuses. */
class BeeDataTest {
	private static final Genome FOREST = Genome.template("forest");
	private static final Genome MODEST = Genome.template("modest");

	@Test
	void aBeeWithoutAMateComesBackAndSavesNoMate() {
		BeeData bee = new BeeData(FOREST, Optional.empty(), 7, true);
		JsonObject saved = save(bee);
		assertEquals(Set.of("genome", "health", "analyzed"), saved.keySet());
		assertEquals(26, saved.getAsJsonArray("genome").size());
		assertEquals(bee, load(saved).orElseThrow());
	}

	@Test
	void aMatedBeeComesBack() {
		BeeData bee = new BeeData(FOREST, Optional.of(MODEST), 0, false);
		JsonObject saved = save(bee);
		assertEquals(26, saved.getAsJsonArray("mate").size());
		assertEquals(bee, load(saved).orElseThrow());
	}

	@Test
	void aNewBeeHasItsWholeLife() {
		assertEquals(new BeeData(FOREST, Optional.empty(), 20, false), BeeData.fresh(FOREST));
	}

	@Test
	void theLifeOfABeeStopsAtZero() {
		BeeData dead = new BeeData(FOREST, Optional.empty(), 0, false);
		BeeData older = new BeeData(dead.genome(), dead.mate(), dead.health() - 1, dead.analyzed());
		assertEquals(0, older.health());
		assertEquals(dead, load(save(older)).orElseThrow());
	}

	@Test
	void anUnknownAlleleIsRefused() {
		refused(bee -> bee.getAsJsonArray("genome").set(2, new JsonPrimitive("speed_of_light")));
		refused(bee -> bee.getAsJsonArray("mate").set(0, new JsonPrimitive("bumble")));
	}

	@Test
	void anAlleleOfAnotherGeneIsRefused() {
		refused(bee -> bee.getAsJsonArray("genome").set(2, new JsonPrimitive("lifespan_short")));
	}

	@Test
	void aWrongCountOfAllelesIsRefused() {
		refused(bee -> bee.getAsJsonArray("genome").remove(25));
		refused(bee -> bee.getAsJsonArray("genome").add("effect_none"));
		refused(bee -> bee.add("mate", new JsonArray()));
	}

	@Test
	void aHealthThatIsNegativeOrNoNumberIsRefused() {
		refused(bee -> bee.addProperty("health", -1));
		refused(bee -> bee.addProperty("health", true));
		refused(bee -> bee.addProperty("health", "7"));
	}

	@Test
	void aMissingFieldIsRefused() {
		refused(bee -> bee.remove("genome"));
		refused(bee -> bee.remove("health"));
		refused(bee -> bee.remove("analyzed"));
	}

	private static void refused(Consumer<JsonObject> damage) {
		JsonObject saved = save(new BeeData(FOREST, Optional.of(MODEST), 7, true));
		assertTrue(load(saved).isPresent());
		damage.accept(saved);
		assertFalse(load(saved).isPresent(), saved.toString());
	}

	private static JsonObject save(BeeData bee) {
		return BeeData.CODEC.encodeStart(JsonOps.INSTANCE, bee).getOrThrow().getAsJsonObject();
	}

	private static Optional<BeeData> load(JsonElement saved) {
		return BeeData.CODEC.parse(JsonOps.INSTANCE, saved).result();
	}
}
