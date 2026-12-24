package com.goodoldtimes.client.buildcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** The laser beam's texture, animation and start, and the assembly table screen's places, against 3.1.5. */
class SiliconClientTest {
	private static final double EPSILON = 1e-9;

	@Test
	void theBeamTextureFollowsTheMeanPower() {
		assertEquals(1, RobotBeamGeometry.level(0.0F));
		assertEquals(1, RobotBeamGeometry.level(1.0F));
		assertEquals(2, RobotBeamGeometry.level(1.01F));
		assertEquals(2, RobotBeamGeometry.level(2.0F));
		assertEquals(3, RobotBeamGeometry.level(2.5F));
		assertEquals(3, RobotBeamGeometry.level(3.0F));
		assertEquals(4, RobotBeamGeometry.level(3.5F));
		assertEquals(4, RobotBeamGeometry.level(4.0F));
	}

	/** The queue's fill times four, against the same thresholds. */
	@Test
	void theBuildersBeamFollowsTheMeanOfItsQueue() {
		assertEquals(0, RobotBeamGeometry.power(0));
		assertEquals(4, RobotBeamGeometry.power(20));
		assertEquals(1, RobotBeamGeometry.level(RobotBeamGeometry.power(5)));
		assertEquals(2, RobotBeamGeometry.level(RobotBeamGeometry.power(10)));
		assertEquals(3, RobotBeamGeometry.level(RobotBeamGeometry.power(15)));
		assertEquals(4, RobotBeamGeometry.level(RobotBeamGeometry.power(16)));
	}

	@Test
	void theBeamStageStepsEveryFewTicksAndWraps() {
		assertEquals(0, RobotBeamGeometry.stage(0.0));
		assertEquals(0, RobotBeamGeometry.stage(2.9));
		assertEquals(1, RobotBeamGeometry.stage(3.0));
		assertEquals(39, RobotBeamGeometry.stage(119.0));
		assertEquals(0, RobotBeamGeometry.stage(120.0));
		assertEquals(39, RobotBeamGeometry.stage(-1.0));
	}

	@Test
	void theBeamLeavesTheCentreAlongTheFacing() {
		assertVec(new Vec3(0.5, 0.8, 0.5), LaserRenderer.start(Direction.UP));
		assertVec(new Vec3(0.5, 0.2, 0.5), LaserRenderer.start(Direction.DOWN));
		assertVec(new Vec3(0.5, 0.5, 0.2), LaserRenderer.start(Direction.NORTH));
		assertVec(new Vec3(0.5, 0.5, 0.8), LaserRenderer.start(Direction.SOUTH));
		assertVec(new Vec3(0.2, 0.5, 0.5), LaserRenderer.start(Direction.WEST));
		assertVec(new Vec3(0.8, 0.5, 0.5), LaserRenderer.start(Direction.EAST));
	}

	private static void assertVec(Vec3 expected, Vec3 actual) {
		assertEquals(expected.x, actual.x, EPSILON);
		assertEquals(expected.y, actual.y, EPSILON);
		assertEquals(expected.z, actual.z, EPSILON);
	}

	@Test
	void theCompletionBarIsSeventyPixelsAtFull() {
		assertEquals(0, AssemblyTableScreen.barHeight(0));
		assertEquals(35, AssemblyTableScreen.barHeight(500));
		assertEquals(69, AssemblyTableScreen.barHeight(999));
		assertEquals(70, AssemblyTableScreen.barHeight(1000));
	}

	@Test
	void theOutputsFillTheFirstColumnBeforeTheSecond() {
		assertEquals(134, AssemblyTableScreen.outputX(0));
		assertEquals(36, AssemblyTableScreen.outputY(0));
		assertEquals(134, AssemblyTableScreen.outputX(3));
		assertEquals(90, AssemblyTableScreen.outputY(3));
		assertEquals(152, AssemblyTableScreen.outputX(4));
		assertEquals(36, AssemblyTableScreen.outputY(4));
		assertEquals(152, AssemblyTableScreen.outputX(7));
		assertEquals(90, AssemblyTableScreen.outputY(7));
	}
}
