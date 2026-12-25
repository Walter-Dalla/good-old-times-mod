package com.goodoldtimes.ee2.power;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import com.goodoldtimes.ee2.power.PowerState.Mode;

/** The modes, durations and wait kept for each player. */
class PowerStateTest {
	private static final String WATCH = "good-old-times:watch_of_flowing_time";

	@Test
	void eachModeHasTheStatesOfTheOriginal() {
		List<Integer> sizes = new ArrayList<>();
		for (Mode mode : Mode.values()) {
			sizes.add(mode.keys().size());
		}
		assertEquals(List.of(4, 2, 2, 3, 4, 2, 2), sizes);
	}

	/** The first press of all only says the state it is in. */
	@ParameterizedTest
	@EnumSource(Mode.class)
	void theFirstPressDoesNotAdvance(Mode mode) {
		PowerState state = new PowerState();
		assertEquals(mode.keys().getFirst(), state.next(mode));
		assertEquals(0, state.get(mode));
		assertEquals(mode.keys().get(1), state.next(mode));
		assertEquals(1, state.get(mode));
	}

	/** Looking at a mode, as an item does when it works, is enough to set it. */
	@ParameterizedTest
	@EnumSource(Mode.class)
	void afterALookTheFirstPressAdvances(Mode mode) {
		PowerState state = new PowerState();
		assertFalse(state.isOn(mode));
		assertEquals(mode.keys().get(1), state.next(mode));
		assertTrue(state.isOn(mode));
	}

	@ParameterizedTest
	@EnumSource(Mode.class)
	void theModeGoesRound(Mode mode) {
		PowerState state = new PowerState();
		List<String> heard = new ArrayList<>();
		for (int press = 0; press <= mode.keys().size(); press++) {
			heard.add(state.next(mode));
		}
		List<String> round = new ArrayList<>(mode.keys());
		round.add(mode.keys().getFirst());
		assertEquals(round, heard);
	}

	@Test
	void oneModeDoesNotSetAnother() {
		PowerState state = new PowerState();
		state.next(Mode.TOOL);
		state.next(Mode.TOOL);
		assertEquals(Mode.HAMMER.keys().getFirst(), state.next(Mode.HAMMER));
		assertEquals(1, state.get(Mode.TOOL));
	}

	@ParameterizedTest
	@EnumSource(Mode.class)
	void everyChatLineHasAText(Mode mode) throws IOException {
		for (String lang : List.of("en_us", "pt_br")) {
			JsonObject texts = JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/good-old-times/lang", lang + ".json"))).getAsJsonObject();
			mode.keys().forEach(key -> assertTrue(texts.has(key), lang + " " + key));
		}
	}

	@Test
	void aDurationIsReplacedAndNeverAdded() {
		PowerState state = new PowerState();
		assertEquals(0, state.duration(WATCH));
		state.setDuration(WATCH, 256);
		state.setDuration(WATCH, 64);
		assertEquals(64, state.duration(WATCH));
		assertEquals(0, state.duration("good-old-times:zero_ring"));
	}

	@Test
	void theWaitRunsOutInAsManyTicks() {
		PowerState state = new PowerState();
		state.setToggleCooldown(2);
		state.tickToggleCooldown();
		assertEquals(1, state.toggleCooldown());
		state.tickToggleCooldown();
		state.tickToggleCooldown();
		assertEquals(0, state.toggleCooldown());
	}

	@Test
	void eachPlayerHasAStateUntilLeaving() {
		UUID one = UUID.randomUUID();
		UUID other = UUID.randomUUID();
		PowerState state = PowerState.of(one);
		state.setDuration(WATCH, 5);
		assertSame(state, PowerState.of(one));
		assertEquals(0, PowerState.of(other).duration(WATCH));
		PowerState.forget(one);
		assertNotSame(state, PowerState.of(one));
		PowerState.forget(one);
		PowerState.forget(other);
	}
}
