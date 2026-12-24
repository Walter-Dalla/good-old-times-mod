package com.goodoldtimes.wirelessredstone.ether;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.wirelessredstone.ether.NeedleRule.Emitter;
import com.goodoldtimes.wirelessredstone.ether.NeedleRule.Needle;
import java.nio.ByteBuffer;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The needle: its pull, its swing and its drawings. Expected numbers stepped from the original statements. */
class NeedleRuleTest {
	private static final double EXACT = 1.0E-6;

	private static double pull(Emitter... emitters) {
		return NeedleRule.direction(0.0, 0.0, List.of(emitters)).orElseThrow();
	}

	@Test
	void theNeedlePointsAheadWhenThePlayerFacesTheEmitter() {
		// Yaw 0 is south, -90 east, 180 north, 90 west; pi is the top of the icon.
		assertEquals(Math.PI, NeedleRule.target(pull(new Emitter(0.0, 9.0)), 0.0F), EXACT);
		assertEquals(Math.PI, NeedleRule.target(pull(new Emitter(9.0, 0.0)), -90.0F), EXACT);
		assertEquals(Math.PI, NeedleRule.target(pull(new Emitter(-9.0, 0.0)), 90.0F), EXACT);
		assertEquals(1.0, Math.sin(NeedleRule.target(pull(new Emitter(9.0, 0.0)), 180.0F)), EXACT, "facing north, east is to the right");
	}

	@Test
	void eachEmitterPullsByTheInverseOfItsDistance() {
		// The direction over the distance squared: 1/2 to the south, 1/4 to the east.
		assertEquals(Math.atan2(-0.25, 0.5), pull(new Emitter(0.0, 2.0), new Emitter(4.0, 0.0)), EXACT);
	}

	@Test
	void withNoDirectionThereIsNone() {
		assertTrue(NeedleRule.direction(0.0, 0.0, List.of()).isEmpty());
		assertTrue(NeedleRule.direction(0.0, 0.0, List.of(new Emitter(3.0, 0.0), new Emitter(-3.0, 0.0))).isEmpty());
		assertTrue(NeedleRule.direction(1.5, 1.5, List.of(new Emitter(1.5, 1.5))).isEmpty(), "right on top of the player");
		Random random = new Random(1L);
		for (int i = 0; i < 1000; i++) {
			double angle = NeedleRule.anyAngle(random);
			assertTrue(angle >= 0.0 && angle < Math.PI * 2.0);
		}
	}

	@Test
	void theNeedleSwingsWithInertiaAndFriction() {
		// (0 + 0.5 * 0.1) * 0.8 = 0.04; (0.04 + 0.46 * 0.1) * 0.8 = 0.0688.
		Needle first = Needle.STILL.turnedTo(0.5);
		assertEquals(0.04, first.angle(), EXACT);
		Needle second = first.turnedTo(0.5);
		assertEquals(0.0688, second.speed(), EXACT);
		assertEquals(0.1088, second.angle(), EXACT);
		assertEquals(0.08, Needle.STILL.turnedTo(3.0).angle(), EXACT, "it is pulled by 1 at most");
		assertEquals(-0.08, Needle.STILL.turnedTo(4.0).angle(), EXACT, "by the shorter side");
		assertEquals(0.032, first.slowed().speed(), EXACT, "off, it only slows down");
		Needle needle = Needle.STILL;
		for (int i = 0; i < 200; i++) {
			needle = needle.turnedTo(2.0);
		}
		assertEquals(2.0, needle.angle(), 1.0E-4);
	}

	@Test
	void theNeedleHas104Drawings() {
		Set<Integer> frames = new HashSet<>();
		int bands = 0;
		int last = -1;
		for (int i = 0; i < 200_000; i++) {
			int frame = NeedleRule.frame((float) (i * Math.PI * 2.0 / 200_000));
			frames.add(frame);
			bands += frame == last ? 0 : 1;
			last = frame;
		}
		assertEquals(104, NeedleRule.FRAMES);
		assertEquals(NeedleRule.FRAMES, frames.size(), "every one of them shows");
		assertEquals(105, bands, "the first one also ends the circle");
	}

	@Test
	void everyAngleHasItsOwnDrawing() {
		Set<ByteBuffer> drawings = new HashSet<>();
		for (int frame = 0; frame < NeedleRule.FRAMES; frame++) {
			drawings.add(ByteBuffer.wrap(NeedleRule.pixels(frame)));
		}
		assertEquals(NeedleRule.FRAMES, drawings.size());
		assertEquals(NeedleRule.frame(1.0F), NeedleRule.frame((float) (1.0 + Math.PI * 20.0)), "whole turns do not count");
	}

	@Test
	void theNeedleAheadIsAnUprightLine() {
		byte[] pixels = NeedleRule.pixels(NeedleRule.frame((float) Math.PI));
		// Column 8, from the tip at row 5 down to the back at row 8.
		StringBuilder column = new StringBuilder();
		int painted = 0;
		for (int row = 0; row < NeedleRule.SIZE; row++) {
			column.append(pixels[row * NeedleRule.SIZE + 8]);
			for (int x = 0; x < NeedleRule.SIZE; x++) {
				painted += pixels[row * NeedleRule.SIZE + x] == NeedleRule.EMPTY ? 0 : 1;
			}
		}
		assertEquals("0000022210000000", column.toString());
		assertEquals(4, painted);
	}

	@Test
	void theTipIsRedOrBlueNeverTheColourOfTheFrequency() {
		assertEquals(0xFFFF0000, NeedleRule.tipColour(Ether.NO_COLOUR));
		assertEquals(0xFF808080, NeedleRule.sideColour(Ether.NO_COLOUR));
		assertEquals(0xFF0000FF, NeedleRule.tipColour(0));
		assertEquals(0xFFFF0000, NeedleRule.tipColour(3));
		assertEquals(0xFF404040, NeedleRule.sideColour(9));
		assertFalse(NeedleRule.sideColour(7) == NeedleRule.sideColour(6));
	}
}
