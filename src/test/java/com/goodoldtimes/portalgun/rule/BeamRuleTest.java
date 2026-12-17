package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.portalgun.rule.BeamRule.Effect;
import com.goodoldtimes.portalgun.rule.BeamRule.Hit;
import com.goodoldtimes.portalgun.rule.BeamRule.Kind;
import com.goodoldtimes.portalgun.rule.BeamRule.Link;
import com.goodoldtimes.portalgun.rule.BeamRule.Receiver;
import com.goodoldtimes.portalgun.rule.BeamRule.Segment;
import com.goodoldtimes.portalgun.rule.BeamRule.Start;
import com.goodoldtimes.portalgun.rule.BeamRule.Target;
import com.goodoldtimes.portalgun.rule.BeamRule.Touched;
import com.goodoldtimes.portalgun.rule.BeamRule.Trace;
import com.goodoldtimes.portalgun.rule.BeamRule.Walk;
import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;
import com.goodoldtimes.portalgun.rule.TravelRule.Cell;

/**
 * The heat beam's walk over a scripted world on one line: the beam starts at x 0.1, y 64.5, z 0.5 and
 * flies east. The ways through a pair of walls were stepped in jshell from the original statements.
 */
class BeamRuleTest {
	private static final Start EAST = BeamRule.emitter(5, 0, 64, 0);

	/** Walls, sensors and entities on the x axis, met by a beam that flies east or west. */
	private static final class Line implements BeamRule.World {
		private final List<Integer> walls = new ArrayList<>();
		private final List<Integer> sensorsMetAside = new ArrayList<>();
		private final List<Integer> sensorsMetInFront = new ArrayList<>();
		private final Map<Integer, Touched> entities = new HashMap<>();
		private final Map<Integer, Start> prisms = new HashMap<>();
		private final Map<Cell, Target> devices = new HashMap<>();
		private final Map<Cell, Link> links = new HashMap<>();

		/** An entity whose grown box the beam enters at {@code x}. */
		Line entity(int id, Kind kind, double x, boolean onGround) {
			entities.put(id, new Touched(id, kind, 0.0, new Point(x, 64.5, 0.5), onGround));
			return this;
		}

		@Override
		public Trace trace(Point from, Point direction, double length) {
			double sign = Math.signum(direction.x());
			List<Cell> passed = new ArrayList<>();
			for (double x = Math.floor(from.x()); Math.abs(x - from.x()) <= length; x += sign) {
				int cell = (int) x;
				if (sensorsMetAside.contains(cell)) {
					passed.add(new Cell(cell, 64, 0));
				}
				if (walls.contains(cell) || sensorsMetInFront.contains(cell)) {
					Point at = new Point(sign > 0 ? cell : cell + 1, from.y(), from.z());
					return new Trace(Optional.of(new Hit(at, new Cell(cell, 64, 0), sign > 0 ? 4 : 5)), passed);
				}
			}
			return new Trace(Optional.empty(), passed);
		}

		@Override
		public List<Touched> entities(Point from, Point to) {
			return entities.values().stream()
					.filter(entity -> entity.at().x() >= Math.min(from.x(), to.x()) && entity.at().x() <= Math.max(from.x(), to.x()))
					.map(entity -> new Touched(entity.id(), entity.kind(), Math.abs(entity.at().x() - from.x()), entity.at(), entity.onGround()))
					.toList();
		}

		@Override
		public Optional<Link> portal(Hit hit) {
			return Optional.ofNullable(links.get(hit.outside()));
		}

		@Override
		public Optional<Start> prism(Touched cube) {
			return Optional.ofNullable(prisms.get(cube.id()));
		}

		@Override
		public Target target(Hit hit) {
			return devices.getOrDefault(hit.outside(), Target.NONE);
		}
	}

	@Test
	void theConstants() {
		assertEquals(21, BeamRule.SEGMENTS);
		assertEquals(39.99, BeamRule.LENGTH);
		assertEquals(5, BeamRule.TIMEOUT);
		assertEquals(10, BeamRule.FLASH);
		assertEquals(0, BeamRule.DOES_DAMAGE);
		assertEquals(0.3, BeamRule.MARGIN);
		assertEquals(8, BeamRule.TURRET_FIRE_SECONDS);
	}

	@Test
	void theSixFacings() {
		assertStart(10.5, 64.9, 20.5, BeamRule.emitter(0, 10, 64, 20));
		assertStart(10.5, 64.1, 20.5, BeamRule.emitter(1, 10, 64, 20));
		assertStart(10.5, 64.5, 20.9, BeamRule.emitter(2, 10, 64, 20));
		assertStart(10.5, 64.5, 20.1, BeamRule.emitter(3, 10, 64, 20));
		assertStart(10.9, 64.5, 20.5, BeamRule.emitter(4, 10, 64, 20));
		assertStart(10.1, 64.5, 20.5, BeamRule.emitter(5, 10, 64, 20));
		assertPoint(new Point(0, -1, 0), BeamRule.direction(0));
		assertPoint(new Point(0, 1, 0), BeamRule.direction(1));
		assertPoint(new Point(0, 0, -1), BeamRule.direction(2));
		assertPoint(new Point(0, 0, 1), BeamRule.direction(3));
		assertPoint(new Point(-1, 0, 0), BeamRule.direction(4));
		assertPoint(new Point(1, 0, 0), BeamRule.direction(5));
		assertPoint(new Point(-0.46983295104716366, 0.34195061257283094, 0.8138345928480925), BeamRule.direction(30F, -20F));
	}

	@Test
	void theCellOutsideEachFace() {
		Point at = new Point(0, 0, 0);
		Cell cell = new Cell(10, 64, 20);
		assertEquals(new Cell(10, 63, 20), new Hit(at, cell, 0).outside());
		assertEquals(new Cell(10, 65, 20), new Hit(at, cell, 1).outside());
		assertEquals(new Cell(10, 64, 19), new Hit(at, cell, 2).outside());
		assertEquals(new Cell(10, 64, 21), new Hit(at, cell, 3).outside());
		assertEquals(new Cell(9, 64, 20), new Hit(at, cell, 4).outside());
		assertEquals(new Cell(11, 64, 20), new Hit(at, cell, 5).outside());
	}

	@Test
	void beamStopsAtTheFirstBlock() {
		Line line = new Line();
		line.walls.add(6);
		line.walls.add(9);
		Walk walk = BeamRule.walk(EAST, line);
		assertSegments(walk, 0.1, 6.0);
		assertEquals(List.of(spark(6.0)), walk.effects());
	}

	@Test
	void beamEndsInTheAirWithoutASpark() {
		Walk walk = BeamRule.walk(EAST, new Line());
		assertSegments(walk, 0.1, 40.09);
		assertEquals(List.of(), walk.effects());
	}

	@Test
	void beamNeverWalksMoreThanTwentyOneSegments() {
		Line line = new Line();
		line.walls.add(6);
		line.walls.add(-4);
		// East wall: the portal faces -x (type 2); west wall: it faces +x (type 4).
		PortalPlane east = new PortalPlane(PortalPlane.WALL, 2, false);
		PortalPlane west = new PortalPlane(PortalPlane.WALL, 4, false);
		line.links.put(new Cell(5, 64, 0), new Link(east, new Cell(5, 64, 0), west, new Cell(-3, 64, 0)));
		Walk walk = BeamRule.walk(EAST, line);
		assertEquals(21, walk.segments().size());
		assertPoint(new Point(0.1, 64.5, 0.5), walk.segments().get(0).from());
		for (Segment segment : walk.segments().subList(1, 21)) {
			assertPoint(new Point(-2.95, 64.5, 0.5), segment.from());
			assertPoint(new Point(6.0, 64.5, 0.5), segment.to());
		}
		assertEquals(List.of(), walk.effects());
	}

	@Test
	void prismCubeSendsTheBeamOnAndLights() {
		Line line = new Line().entity(7, Kind.PRISM, 3.0, false);
		line.prisms.put(7, new Start(new Point(3.7, 64.5, 0.5), 90F, 0F));
		line.walls.add(6);
		line.walls.add(-4);
		Walk walk = BeamRule.walk(EAST, line);
		assertEquals(2, walk.segments().size());
		assertPoint(new Point(3.0, 64.5, 0.5), walk.segments().get(0).to());
		assertPoint(new Point(3.7, 64.5, 0.5), walk.segments().get(1).from());
		// Its own box, met again on the way out, does not stop the beam that leaves it.
		assertPoint(new Point(-3.0, 64.5, 0.5), walk.segments().get(1).to());
		assertEquals(List.of(new Effect.LightPrism(7), spark(-3.0)), walk.effects());
	}

	@Test
	void aPrismMetAgainEndsTheBeamWithoutASpark() {
		Line line = new Line().entity(7, Kind.PRISM, 3.0, false).entity(8, Kind.PRISM, 9.0, false);
		line.prisms.put(7, new Start(new Point(3.7, 64.5, 0.5), 270F, 0F));
		line.prisms.put(8, new Start(new Point(9.7, 64.5, 0.5), 90F, 0F));
		Walk walk = BeamRule.walk(EAST, line);
		assertEquals(3, walk.segments().size());
		assertPoint(new Point(3.0, 64.5, 0.5), walk.segments().get(2).to());
		assertEquals(List.of(new Effect.LightPrism(7), new Effect.LightPrism(8)), walk.effects());
	}

	@Test
	void beamPassesTwoSensorsAndActivatesBoth() {
		Line line = new Line();
		line.sensorsMetAside.addAll(List.of(2, 4));
		line.walls.add(6);
		Walk walk = BeamRule.walk(EAST, line);
		assertSegments(walk, 0.1, 6.0);
		assertEquals(List.of(lit(2, Target.SENSOR), lit(4, Target.SENSOR), spark(6.0)), walk.effects());
	}

	@Test
	void sensorBehindAnEntityIsStillActivated() {
		Line line = new Line().entity(7, Kind.SOLID, 2.0, true);
		line.sensorsMetAside.add(4);
		line.walls.add(6);
		Walk walk = BeamRule.walk(EAST, line);
		assertSegments(walk, 0.1, 2.0);
		assertEquals(List.of(lit(4, Target.SENSOR), spark(2.0)), walk.effects());
	}

	@Test
	void sensorMetOnItsFrontEndsTheBeamAndStaysOff() {
		Line line = new Line();
		line.sensorsMetInFront.add(4);
		Walk walk = BeamRule.walk(EAST, line);
		assertSegments(walk, 0.1, 4.0);
		assertEquals(List.of(spark(4.0)), walk.effects());
	}

	@Test
	void receiverBesideTheEndFaceIsActivated() {
		Line line = new Line();
		line.walls.add(6);
		line.devices.put(new Cell(5, 64, 0), Target.RECEIVER);
		assertEquals(List.of(lit(5, Target.RECEIVER)), BeamRule.walk(EAST, line).effects());
	}

	@Test
	void sensorBesideTheEndFaceIsActivatedWithASpark() {
		Line line = new Line();
		line.walls.add(6);
		line.devices.put(new Cell(5, 64, 0), Target.SENSOR);
		assertEquals(List.of(lit(5, Target.SENSOR), spark(6.0)), BeamRule.walk(EAST, line).effects());
	}

	@Test
	void aPortalLinkedToTheMoonEndsTheBeamWithoutASpark() {
		Line line = new Line();
		line.walls.add(6);
		line.devices.put(new Cell(5, 64, 0), Target.MOON_PORTAL);
		Walk walk = BeamRule.walk(EAST, line);
		assertSegments(walk, 0.1, 6.0);
		assertEquals(List.of(), walk.effects());
	}

	@Test
	void beamAcrossAReceiverDoesNothing() {
		Line line = new Line();
		line.walls.add(6);
		line.devices.put(new Cell(3, 64, 0), Target.RECEIVER);
		assertEquals(List.of(spark(6.0)), BeamRule.walk(EAST, line).effects());
	}

	@Test
	void anEntityThatCutsTheBeamKeepsItFromTheReceiver() {
		Line line = new Line().entity(7, Kind.SOLID, 2.0, true);
		line.walls.add(6);
		line.devices.put(new Cell(5, 64, 0), Target.RECEIVER);
		assertEquals(List.of(spark(2.0)), BeamRule.walk(EAST, line).effects());
	}

	@Test
	void aTurretBeforeAWallCutsTheBeamAndBurns() {
		Line line = new Line().entity(7, Kind.TURRET, 3.0, true).entity(8, Kind.LIVING, 4.0, true);
		line.walls.add(6);
		Walk walk = BeamRule.walk(EAST, line);
		assertSegments(walk, 0.1, 3.0);
		assertEquals(List.of(new Effect.Ignite(7), spark(3.0)), walk.effects());
	}

	@Test
	void aPelletCrossedFadesAndLetsTheBeamThrough() {
		Line line = new Line().entity(7, Kind.PELLET, 3.0, false);
		line.walls.add(6);
		Walk walk = BeamRule.walk(EAST, line);
		assertSegments(walk, 0.1, 6.0);
		assertEquals(List.of(new Effect.FadePellet(7), spark(6.0)), walk.effects());
	}

	@Test
	void onlyALivingThingOnTheGroundIsPushed() {
		Line line = new Line().entity(7, Kind.LIVING, 3.0, true).entity(8, Kind.LIVING, 4.0, false);
		line.walls.add(6);
		Walk walk = BeamRule.walk(EAST, line);
		assertSegments(walk, 0.1, 6.0);
		assertEquals(List.of(new Effect.Push(7, new Point(3.0, 64.5, 0.5)), spark(6.0)), walk.effects());
		assertEquals(0.125, BeamRule.push(3.5, 3.0));
		assertEquals(-0.125, BeamRule.push(3.0, 3.5));
	}

	@Test
	void fromWallToWallTheBeamKeepsItsPlaceInTheCell() {
		double[][][] places = {
				{{30.3, 70.6, 40.05}, {30.95, 70.6, 40.3}, {30.7, 70.6, 40.95}, {30.05, 70.6, 40.7}},
				{{30.2, 70.4, 40.05}, {30.95, 70.4, 40.2}, {30.8, 70.4, 40.95}, {30.05, 70.4, 40.8}},
				{{30.7, 70.6, 40.05}, {30.95, 70.6, 40.7}, {30.3, 70.6, 40.95}, {30.05, 70.6, 40.3}},
				{{30.8, 70.4, 40.05}, {30.95, 70.4, 40.8}, {30.2, 70.4, 40.95}, {30.05, 70.4, 40.2}}};
		Point[] hits = {new Point(10.7, 64.6, 20.0), new Point(11.0, 64.4, 20.8), new Point(10.7, 64.6, 21.0), new Point(10.0, 64.4, 20.8)};
		float[] yawIn = {180F, 270F, 0F, 90F};
		float[] yawOut = {0F, 90F, 180F, 270F};
		for (int in = 1; in <= 4; in++) {
			for (int out = 1; out <= 4; out++) {
				Start start = BeamRule.through(link(PortalPlane.WALL, in, PortalPlane.WALL, out), hits[in - 1], yawIn[in - 1], 0F);
				double[] place = places[in - 1][out - 1];
				assertStart(place[0], place[1], place[2], start);
				assertEquals(yawOut[out - 1], (start.yaw() + 360F) % 360F, in + " to " + out);
				assertEquals(0F, start.pitch());
			}
		}
	}

	@Test
	void aSlantedBeamLeavesAWallLevel() {
		Start start = BeamRule.through(link(PortalPlane.WALL, 1, PortalPlane.WALL, 2), new Point(10.7, 64.6, 20.0), 150F, 30F);
		assertStart(30.95, 70.6, 40.326791727542876, start);
		assertEquals(60F, (start.yaw() + 360F) % 360F);
		assertEquals(0F, start.pitch());
	}

	@Test
	void betweenFloorsCeilingsAndWallsTheBeamLeavesFromTheMiddleOfTheCell() {
		Point hit = new Point(10.7, 64.6, 20.2);
		for (int in = PortalPlane.CEILING; in <= PortalPlane.WALL; in++) {
			Start down = BeamRule.through(link(in, 1, PortalPlane.CEILING, 1), hit, 33F, 12F);
			assertStart(30.5, 70.95, 40.5, down);
			assertPoint(new Point(0, -1, 0), BeamRule.direction(down.yaw(), down.pitch()));
			Start up = BeamRule.through(link(in, 1, PortalPlane.FLOOR, 1), hit, 33F, 12F);
			assertStart(30.5, 70.05, 40.5, up);
			assertPoint(new Point(0, 1, 0), BeamRule.direction(up.yaw(), up.pitch()));
		}
		for (int in = PortalPlane.CEILING; in <= PortalPlane.FLOOR; in++) {
			Start south = BeamRule.through(link(in, 1, PortalPlane.WALL, 1), hit, 0F, 90F);
			assertStart(30.5, 70.5, 40.05, south);
			assertPoint(new Point(0, 0, 1), BeamRule.direction(south.yaw(), south.pitch()));
			Start west = BeamRule.through(link(in, 1, PortalPlane.WALL, 2), hit, 0F, 90F);
			assertStart(30.95, 70.5, 40.5, west);
			assertPoint(new Point(-1, 0, 0), BeamRule.direction(west.yaw(), west.pitch()));
		}
	}

	@Test
	void receiverGoesOffFiveTicksAfterTheLastLight() {
		Receiver receiver = Receiver.OFF.lit();
		for (int tick = 0; tick < 50; tick++) {
			receiver = receiver.lit().step();
			assertTrue(receiver.active());
		}
		receiver = receiver.lit();
		for (int tick = 1; tick <= 4; tick++) {
			receiver = receiver.step();
			assertTrue(receiver.active(), "tick " + tick);
		}
		assertEquals(Receiver.OFF, receiver.step());
		assertEquals(Receiver.OFF, Receiver.OFF.step());
	}

	@Test
	void receiverSavedActiveWithNoTimeLeftGoesOff() {
		assertFalse(new Receiver(true, 0).step().active());
	}

	private static Link link(int inSet, int inType, int outSet, int outType) {
		return new Link(new PortalPlane(inSet, inType, false), new Cell(10, 64, 20),
				new PortalPlane(outSet, outType, false), new Cell(30, 70, 40));
	}

	private static Effect lit(int x, Target target) {
		return new Effect.Activate(new Cell(x, 64, 0), target);
	}

	private static Effect spark(double x) {
		return new Effect.Spark(new Point(x, 64.5, 0.5));
	}

	/** One segment, from x to x. */
	private static void assertSegments(Walk walk, double from, double to) {
		assertEquals(1, walk.segments().size());
		assertPoint(new Point(from, 64.5, 0.5), walk.segments().get(0).from());
		assertPoint(new Point(to, 64.5, 0.5), walk.segments().get(0).to());
	}

	private static void assertStart(double x, double y, double z, Start actual) {
		assertPoint(new Point(x, y, z), actual.at());
	}

	private static void assertPoint(Point expected, Point actual) {
		assertEquals(expected.x(), actual.x(), 1.0E-9, "x");
		assertEquals(expected.y(), actual.y(), 1.0E-9, "y");
		assertEquals(expected.z(), actual.z(), 1.0E-9, "z");
	}
}
