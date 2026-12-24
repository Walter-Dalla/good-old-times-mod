package com.goodoldtimes.client.buildcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.buildcraft.builders.BuildRobot;
import com.goodoldtimes.buildcraft.factory.QuarryFrameBuild;
import org.junit.jupiter.api.Test;

/** The robot beam's power, texture and running place, against the energy laser of 3.1.5. */
class RobotBeamGeometryTest {
	@Test
	void thePowerIsTheQueuesFillTimesFour() {
		assertEquals(0.0F, RobotBeamGeometry.power(0));
		assertEquals(1.0F, RobotBeamGeometry.power(5));
		assertEquals(4.0F, RobotBeamGeometry.power(20));
	}

	/** One rule serves both robots only while their queues hold the same number of actions. */
	@Test
	void bothRobotsHaveTheSameQueue() {
		assertEquals(BuildRobot.MAX_QUEUED, QuarryFrameBuild.MAX_QUEUED);
	}

	@Test
	void theTextureChangesJustAboveEachWholePower() {
		assertEquals(1, RobotBeamGeometry.level(0.0F));
		assertEquals(1, RobotBeamGeometry.level(1.0F));
		assertEquals(2, RobotBeamGeometry.level(1.01F));
		assertEquals(2, RobotBeamGeometry.level(2.0F));
		assertEquals(3, RobotBeamGeometry.level(2.01F));
		assertEquals(3, RobotBeamGeometry.level(3.0F));
		assertEquals(4, RobotBeamGeometry.level(3.01F));
		assertEquals(4, RobotBeamGeometry.level(4.0F));
	}

	/** Two whole turns of the forty places, tick by tick: one place forward every three ticks. */
	@Test
	void theTextureRunsOnePlaceEveryThreeTicksAndWraps() {
		for (int tick = 0; tick < 240; tick++) {
			assertEquals(tick / 3 % 40, RobotBeamGeometry.stage(tick), "tick " + tick);
			assertEquals(tick / 3 % 40, RobotBeamGeometry.stage(tick + 0.9), "late in tick " + tick);
		}
		assertEquals(39, RobotBeamGeometry.stage(-1.0));
	}
}
