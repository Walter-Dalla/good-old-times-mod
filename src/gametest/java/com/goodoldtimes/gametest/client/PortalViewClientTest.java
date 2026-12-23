package com.goodoldtimes.gametest.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.client.portalgun.PortalView;
import com.goodoldtimes.client.portalgun.PortalViewStats;
import com.goodoldtimes.portalgun.PortalBlockEntity;
import com.goodoldtimes.portalgun.PortalNetwork;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.mojang.blaze3d.systems.RenderSystem;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

import net.minecraft.client.CameraType;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.chunk.TranslucencyPointOfView;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * The view through linked portals on a real client: a blue portal on one stone wall and an orange one on
 * another, 12 blocks apart; six blocks in front of the blue one a wall of lime wool and in front of the
 * orange one a wall of red wool. Each measured value is a {@code VIEW} line; a check that fails says
 * {@code fail} and, once all have run, fails the run.
 */
public class PortalViewClientTest implements FabricClientGameTest {
	/** The pair of the scene's portals. */
	private static final ChannelKey KEY = ChannelKey.of(PortalChannel.DEF, "");
	/** Each channel of two colours that count as the same, 0 to 255. */
	private static final int SAME_COLOUR = 40;
	/** Below the centre, past the crosshair (15 GUI pixels at scale 2). */
	private static final int BELOW_CROSSHAIR = 24;
	/** Blocks between the player and the portal looked at. */
	private static final int PLAYER_DISTANCE = 3;
	private static final double EYE_HEIGHT = 1.62;
	/** Where the scene stands, on a floor of its own: the first air above the floor, at the blue portal's wall. */
	private static final BlockPos RAISED = new BlockPos(0, 64, 0);
	/** The column of the second scene, which stands on the flat world's own ground, below height 0. */
	private static final BlockPos FLAT_COLUMN = new BlockPos(0, 0, 96);
	/** From a scene's origin to the blocks its portals are opened on; the last one is 60 blocks from the player. */
	private static final BlockPos BLUE_HIT = new BlockPos(0, 1, 0);
	private static final BlockPos ORANGE_HIT = new BlockPos(12, 1, 0);
	private static final BlockPos FAR_ORANGE_HIT = new BlockPos(60, 1, 0);
	/** Frames of G3 and of the bunker (each side), of G4, and those G5 waits with the view off. */
	private static final int SECTION_FRAMES = 200;
	/** Captures in those frames that prove the view ran: on a slow machine the time budget skips some frames. */
	private static final int CAPTURE_FLOOR = SECTION_FRAMES / 4;
	private static final int STABLE_FRAMES = 2000;
	private static final int TIMED_FRAMES = 300;
	/** The option's value for no frame limit. */
	private static final int UNLIMITED_FRAMES = 260;
	/** Frames drawn with the view on before a check reads the screen. */
	private static final int VIEW_FRAMES = 40;
	/** The longest wait for a number of frames, in ticks. */
	private static final int FRAME_WAIT_TICKS = 1200;
	/** Ticks until the vignette, which moves 1% of the way per tick after a change of place, stands still. */
	private static final int VIGNETTE_TICKS = 800;
	/** The longest wait for a ten-second window of the counters to end, in ticks. */
	private static final int WINDOW_WAIT_TICKS = 6000;
	/** Frames with the player's back to the portals. */
	private static final int HIDDEN_FRAMES = 100;
	/** Ten blocks from the blue portal, to the side of the wool wall in front of it. */
	private static final Vec3 TEN_BLOCKS = new Vec3(6.5, 0.0, 9.5);
	/** From the edges of the portal's two cells: to the wall seen in its corners, and to the rim at its side. */
	private static final double CORNER_INSET = 0.08;
	private static final double RIM_INSET = 0.03;
	/** From the scene's origin to where both portals are behind the player, with no visible section in common. */
	private static final Vec3 AWAY = new Vec3(6.5, 0.0, 40.5);

	/**
	 * The bunker: the first block of the middle one of seven cubes of 16, and the player in front of the
	 * south face of the west one, two sections west of the middle.
	 */
	private static final BlockPos BUNKER = new BlockPos(32, 64, -96);
	private static final Vec3 OUTSIDE_BUNKER = new Vec3(15.5, 64.0, -74.5);
	/** Looks at the bunker: as the capture out of the room looks, and toward the terrain at the grid's west edge. */
	private static final float[] BUNKER_YAWS = {180.0F, 155.0F};
	/** With it, a grid centred on the room would not hold the pillar two sections from the player's west edge. */
	private static final int BUNKER_RENDER_DISTANCE = 4;
	/** The player's turn on the spot and walk along x, over the line between two sections (x 16), outside the bunker. */
	private static final int TURN_STEPS = 24;
	private static final int WALK_STEPS = 25;
	private static final double WALK_FROM = 9.5;
	private static final double WALK_STEP = 0.5;
	/** Ticks at each step: the hand's sway and the game's own visibility search end within them. */
	private static final int STEP_TICKS = 12;
	/**
	 * The glass scene, in one section (x 0..15, y 64..79, z 160..175): from the player to the north two black
	 * panes, two white ones with water on the floor between them, and a stone wall with the blue portal beside the
	 * panes. The exit is two sections farther north and looks south, at the panes' other side: sorted for it, the white
	 * panes come over the black ones.
	 */
	private static final BlockPos GLASS = new BlockPos(3, 65, 169);
	private static final double GLASS_WALK_FROM = 4.5;
	private static final int GLASS_WALK_STEPS = 17;
	private static final double GLASS_WALK_Z = 173.5;
	/** Pictures taken with the player still. */
	private static final int STILL_PICTURES = 20;
	/** Per channel: more than the water's own movement, less than the panes in the wrong order. */
	private static final int GLASS_GAP = 40;
	/** The last frames of a count, in which no section may be waiting to be built. */
	private static final int IDLE_FRAMES = 100;
	/** G2: margin around the portal's rectangle, rows of the hotbar, gap per channel, share of differing pixels. */
	private static final int MARGIN = 8;
	private static final int HOTBAR_ROWS = 40;
	private static final int PIXEL_GAP = 16;
	private static final double MAX_DIFFERENT = 0.005;

	/** In the client's run directory, build/run/clientGameTest. */
	private static final Path LOG = Path.of("logs", "latest.log");
	private static final String FAILURE_LOGGED = "The view through portals failed";
	private static final Path MEASUREMENTS = Path.of("portal-view-measurements.txt");

	/** Where the wool walls stand, in front of the portals' walls at z 0. */
	private static final int WOOL_Z = 6;
	/** Between the two portals, 10 blocks back: both are on screen, and neither wool wall is in the way. */
	private static final Vec3 BETWEEN = new Vec3(6.5, 0.0, 10.5);

	/** The two cells of an open portal on a wall that faces +z. */
	record Portal(BlockPos lower, BlockPos upper) {
		/** Between the cells, on the wall's face. */
		Vec3 centre() {
			return new Vec3(lower.getX() + 0.5, (lower.getY() + upper.getY()) / 2.0 + 0.5, lower.getZ() + 0.005);
		}
	}

	/** The scene's places, worked out once the world is open, and the two wools as they look. */
	record Scene(BlockPos origin, Portal blue, Portal orange, int[] red, int[] lime) {
	}

	/** What the player's frames drew, frame by frame. */
	private static final class Sections {
		private int frames;
		private int min = Integer.MAX_VALUE;
		private int max = Integer.MIN_VALUE;
		/** Frames that drew another number of sections than the frame before; a flicker is two or more. */
		private int changes;
		private int before = -1;
		/** Of the last {@link #IDLE_FRAMES} frames, those with sections still waiting to be built. */
		private int busy;

		private void add(Minecraft client) {
			if (frames == SECTION_FRAMES) {
				return;
			}
			frames++;
			int count = client.levelExtractor.countRenderedSections();
			if (before >= 0 && count != before) {
				changes++;
			}
			before = count;
			min = Math.min(min, count);
			max = Math.max(max, count);
			if (frames > SECTION_FRAMES - IDLE_FRAMES && !client.levelRenderer.hasRenderedAllSections()) {
				busy++;
			}
		}

		private boolean same(Sections other) {
			return min == other.min && max == other.max && busy == 0 && other.busy == 0;
		}

		@Override
		public String toString() {
			return min + ".." + max + " changes=" + changes + " busy=" + busy;
		}
	}

	/** How the section of the panes was sorted, in the player's frames. */
	private static final class Sorting {
		private int frames;
		/** Frames that drew it in an order made for a camera in another section. */
		private int other;
		/** Frames with another sort on its way. */
		private int pending;

		private void add(Minecraft client) {
			frames++;
			SectionRenderDispatcher.RenderSection section = client.levelRenderer.viewArea().getRenderSectionAt(GLASS);
			Vec3 camera = client.gameRenderer.mainCamera().position();
			if (section.getSectionMesh().isDifferentPointOfView(TranslucencyPointOfView.of(camera, section.getSectionNode()))) {
				other++;
			}
			if (section.transparencyResortingScheduled()) {
				pending++;
			}
		}

		@Override
		public String toString() {
			return frames + " frames, " + other + " in another camera's order, " + pending + " with a sort pending";
		}
	}

	/** Counted on the render thread: the player's frames that drew the world, and the drawings for the view. */
	private static volatile long playerFrames;
	private static volatile long captures;
	private static volatile @Nullable Sections sections;
	private static volatile @Nullable Sorting sorting;
	/** While set, every capture throws once the world is extracted for its camera; and how many did. */
	private static volatile boolean failCaptures;
	private static volatile int failures;

	/** Every measured value, in the order measured, written as {@code VIEW name=value}. */
	private final Map<String, String> results = new LinkedHashMap<>();

	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(client -> {
			PortalView.setEnabled(false);
			// The frame times are the machine's, not the limiter's (without input the game falls to 30 frames a second).
			client.options.enableVsync().set(false);
			client.options.framerateLimit().set(UNLIMITED_FRAMES);
			client.options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED);
			LevelRenderEvents.END_MAIN.register(drawn -> worldDrawn(client));
			LevelExtractionEvents.END_EXTRACTION.register(extracted -> {
				if (failCaptures && PortalView.capturing()) {
					failures++;
					throw new IllegalStateException("thrown by the test inside a capture");
				}
			});
		});
		report("backend", context.computeOnClient(client -> RenderSystem.getDevice().getDeviceInfo().backendName() + ", "
				+ RenderSystem.getDevice().getDeviceInfo().name()));
		deleteMeasurements();
		measure(context);
		writeMeasurements();
		if (results.containsValue("fail")) {
			throw new AssertionError("checks failed: " + results);
		}
	}

	/** Every check, in one world: G4 ends by leaving it. */
	private void measure(ClientGameTestContext context) {
		boolean stable;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			floor(world);
			Scene scene = build(context, world, RAISED);
			lookAt(context, world, scene, scene.blue());
			planeIsNotTheView(context, scene);
			context.waitTicks(VIGNETTE_TICKS);
			mainViewUntouched(context, scene);
			viewShowsTheOtherSide(context, world, scene);
			bothPortalsShow(context, world, scene);
			drawnAsTheOriginal(context, world, scene);
			lookAt(context, world, scene, scene.blue());
			sectionsKept(context);
			frameTime(context, "g5_");
			farPortal(context, world, scene);
			hiddenPortalIsNotRedrawn(context, world, scene);
			failedCaptureSwitchesTheViewOff(context, world, scene);
			flatGroundShowsTheView(context, world);
			translucentSteadyWithTheView(context, world);
			mainSectionsSteadyBehindWalls(context, world);
			open(world, scene.origin().offset(BLUE_HIT), PortalColour.BLUE, Direction.SOUTH);
			open(world, scene.origin().offset(ORANGE_HIT), PortalColour.ORANGE, Direction.SOUTH);
			stable = stableOverFrames(context, world, scene);
		}
		context.waitTicks(20);
		int left = context.computeOnClient(client -> PortalView.liveTargets());
		check("g4", stable && left == 0, "two images after " + STABLE_FRAMES + " frames: " + stable + ", images after leaving the world: " + left);
		context.runOnClient(client -> PortalView.setEnabled(false));
	}

	private static void worldDrawn(Minecraft client) {
		if (PortalView.capturing()) {
			captures++;
			return;
		}
		playerFrames++;
		Sections counting = sections;
		if (counting != null) {
			counting.add(client);
		}
		Sorting sorted = sorting;
		if (sorted != null) {
			sorted.add(client);
		}
	}

	/** G3: the frame drawn for the player keeps as many terrain sections with the view on as with it off. */
	private void sectionsKept(ClientGameTestContext context) {
		int off = sectionsDrawn(context, false);
		int on = sectionsDrawn(context, true);
		check("g3", off == on, "off=" + off + " on=" + on);
	}

	/**
	 * Each portal shows its own other side at the same time: the blue one the red wool, the orange one the
	 * lime wool, seen from between them and then from right in front of each.
	 */
	private void bothPortalsShow(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		Seen both = bothPortals(context, world, scene, "both");
		check("bothPortalsShow", both.pass(), both.detail());
	}

	/** The same scene on the flat world's ground, below height 0: both portals show, and the wall is in the corners. */
	private void flatGroundShowsTheView(ClientGameTestContext context, TestSingleplayerContext world) {
		load(world, FLAT_COLUMN.getX() - 16, FLAT_COLUMN.getZ() - 16, FLAT_COLUMN.getX() + 31, FLAT_COLUMN.getZ() + 31);
		int ground = world.getServer().computeOnServer(server -> server.overworld().getHeight(Heightmap.Types.WORLD_SURFACE, FLAT_COLUMN.getX(),
				FLAT_COLUMN.getZ()));
		Scene scene = build(context, world, FLAT_COLUMN.atY(ground));
		Seen both = bothPortals(context, world, scene, "flat");
		lookAt(context, world, scene, scene.blue());
		waitFrames(context, VIEW_FRAMES);
		Seen corners = corners(context, scene, read(context.takeScreenshot("flat-oval")));
		check("flatGroundShowsTheView", ground < 0 && both.pass() && corners.pass(),
				"ground=" + ground + " " + both.detail() + " corners: " + corners.detail());
	}

	private static Seen bothPortals(ClientGameTestContext context, TestSingleplayerContext world, Scene scene, String shot) {
		context.runOnClient(client -> PortalView.setEnabled(false));
		standAt(context, world, at(scene, BETWEEN), 180.0F, 0.0F);
		context.runOnClient(client -> PortalView.setEnabled(true));
		waitFrames(context, VIEW_FRAMES);
		BufferedImage both = read(context.takeScreenshot(shot + "-portals"));
		int[] blue = colourAt(context, both, scene.blue().centre());
		int[] orange = colourAt(context, both, scene.orange().centre());
		lookAt(context, world, scene, scene.blue());
		waitFrames(context, VIEW_FRAMES);
		int[] blueNear = centreSample(context.takeScreenshot(shot + "-blue"));
		lookAt(context, world, scene, scene.orange());
		waitFrames(context, VIEW_FRAMES);
		int[] orangeNear = centreSample(context.takeScreenshot(shot + "-orange"));
		return new Seen(near(blue, scene.red()) && near(orange, scene.lime()) && near(blueNear, scene.red()) && near(orangeNear, scene.lime()),
				"blue=" + rgb(blue) + " orange=" + rgb(orange) + " blueNear=" + rgb(blueNear) + " orangeNear=" + rgb(orangeNear)
						+ " red=" + rgb(scene.red()) + " lime=" + rgb(scene.lime()));
	}

	/** Sections drawn by the main frame, after {@link #SECTION_FRAMES} frames with the view on or off. */
	private static int sectionsDrawn(ClientGameTestContext context, boolean view) {
		context.runOnClient(client -> PortalView.setEnabled(view));
		waitFrames(context, SECTION_FRAMES);
		return context.computeOnClient(client -> client.levelExtractor.countRenderedSections());
	}

	/** The blue portal from 3 and from 10 blocks: the image only inside the oval, the wall in the corners, the rim over it. */
	private void drawnAsTheOriginal(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		context.runOnClient(client -> PortalView.setEnabled(true));
		lookAt(context, world, scene, scene.blue());
		waitFrames(context, VIEW_FRAMES);
		BufferedImage near = read(context.takeScreenshot("oval-near"));
		int[] centreNear = sample(near, near.getWidth() / 2, near.getHeight() / 2 + BELOW_CROSSHAIR);
		Seen cornersNear = corners(context, scene, near);
		Seen rimNear = rim(context, scene, near);
		standAt(context, world, at(scene, TEN_BLOCKS), 180.0F, 0.0F);
		waitFrames(context, VIEW_FRAMES);
		BufferedImage far = read(context.takeScreenshot("oval-far"));
		int[] centreFar = colourAt(context, far, scene.blue().centre());
		Seen cornersFar = corners(context, scene, far);
		Seen rimFar = rim(context, scene, far);
		check("cornersShowTheWall", cornersNear.pass() && cornersFar.pass(), "near: " + cornersNear.detail() + "far: " + cornersFar.detail());
		check("rimIsOverTheImage", rimNear.pass() && rimFar.pass(), "near: " + rimNear.detail() + " far: " + rimFar.detail());
		check("centreStillShows", near(centreNear, scene.red()) && near(centreFar, scene.red()),
				"near=" + rgb(centreNear) + " far=" + rgb(centreFar) + " wool=" + rgb(scene.red()));
	}

	/** What a check read on one screenshot. */
	record Seen(boolean pass, String detail) {
	}

	/** Whether the corners of the blue portal's two cells show the wall, as it is a block beside them, and not the wool. */
	private static Seen corners(ClientGameTestContext context, Scene scene, BufferedImage image) {
		boolean pass = true;
		StringBuilder detail = new StringBuilder();
		for (int side = -1; side <= 1; side += 2) {
			for (int end = -1; end <= 1; end += 2) {
				Vec3 corner = scene.blue().centre().add(side * (0.5 - CORNER_INSET), end * (1.0 - CORNER_INSET), 0.0);
				int[] seen = pixelAt(context, image, corner);
				int[] wall = pixelAt(context, image, corner.add(side, 0.0, 0.0));
				pass &= near(seen, wall) && !near(seen, scene.red());
				detail.append(rgb(seen)).append(" wall ").append(rgb(wall)).append("; ");
			}
		}
		return new Seen(pass, detail.toString());
	}

	/** Whether the side edge of the blue portal's oval, at mid height, is the rim: neither the wool nor the wall. */
	private static Seen rim(ClientGameTestContext context, Scene scene, BufferedImage image) {
		Vec3 edge = scene.blue().centre().add(0.5 - RIM_INSET, 0.0, 0.0);
		int[] seen = pixelAt(context, image, edge);
		int[] wall = pixelAt(context, image, edge.add(1.0, 0.0, 0.0));
		return new Seen(!near(seen, scene.red()) && !near(seen, wall), rgb(seen) + " wall " + rgb(wall));
	}

	/**
	 * G5, only measured: mean time of the frames without and with a capture, from one ten-second window of
	 * the view's own counters, some seconds of it with the view off and the rest with it on.
	 */
	private void frameTime(ClientGameTestContext context, String prefix) {
		context.runOnClient(client -> PortalView.setEnabled(true));
		waitWindow(context);
		context.runOnClient(client -> PortalView.setEnabled(false));
		waitFrames(context, TIMED_FRAMES);
		context.runOnClient(client -> PortalView.setEnabled(true));
		PortalViewStats.Window window = waitWindow(context);
		report(prefix + "off_ms", millis(window.withoutMillis()));
		report(prefix + "on_ms", millis(window.withMillis()));
		report(prefix + "ratio", String.format(Locale.ROOT, "%.2f", window.withMillis() / window.withoutMillis()));
		report(prefix + "line", window.toString());
	}

	/** Waits until the running window of the counters ends. */
	private static PortalViewStats.Window waitWindow(ClientGameTestContext context) {
		PortalViewStats.Window running = context.computeOnClient(client -> PortalView.stats());
		context.waitFor(client -> PortalView.stats() != running, WINDOW_WAIT_TICKS);
		return context.computeOnClient(client -> PortalView.stats());
	}

	private static String millis(double value) {
		return String.format(Locale.ROOT, "%.3f", value);
	}

	/**
	 * Only measured, beyond the criteria: in the fixed scene both portals and the player share one
	 * chunk section, so the terrain never has to follow the capture's camera. Here the orange portal
	 * opens on a wall 60 blocks away, with its own wool, and the sections, the player's frame and the
	 * frame time are read again. The near orange portal opens again after.
	 */
	private void farPortal(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		fill(world, scene.origin().offset(58, 0, 0), scene.origin().offset(62, 2, 0), "stone");
		fill(world, scene.origin().offset(58, 0, 3), scene.origin().offset(62, 2, 3), "red_wool");
		open(world, scene.origin().offset(FAR_ORANGE_HIT), PortalColour.ORANGE, Direction.SOUTH);
		settle(context, world);
		int off = sectionsDrawn(context, false);
		int[] plane = centreSample(context.takeScreenshot("far-off"));
		int on = sectionsDrawn(context, true);
		int[] seen = centreSample(context.takeScreenshot("far-on"));
		report("far_detail", "sections off=" + off + " on=" + on + " plane=" + rgb(plane) + " view=" + rgb(seen));
		frameTime(context, "far_");
		// For the eye: without the wool, a lapis block at the bottom left and a gold one at the bottom right.
		fill(world, scene.origin().offset(58, 0, 3), scene.origin().offset(62, 2, 3), "air");
		fill(world, scene.origin().offset(61, 0, 6), scene.origin().offset(61, 0, 6), "lapis_block");
		fill(world, scene.origin().offset(59, 0, 6), scene.origin().offset(59, 0, 6), "gold_block");
		settle(context, world);
		waitFrames(context, VIEW_FRAMES);
		context.takeScreenshot("far-sides");
		open(world, scene.origin().offset(ORANGE_HIT), PortalColour.ORANGE, Direction.SOUTH);
		settle(context, world);
	}

	/**
	 * With both portals behind the player no capture runs; once the player turns back, both show their
	 * image within {@link #VIEW_FRAMES} frames, drawn again.
	 */
	private void hiddenPortalIsNotRedrawn(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		fill(world, scene.origin().offset(4, -1, 38), scene.origin().offset(8, -1, 42), "stone");
		context.runOnClient(client -> PortalView.setEnabled(true));
		waitFrames(context, VIEW_FRAMES);
		standAt(context, world, at(scene, AWAY), 0.0F, 0.0F);
		waitFrames(context, VIEW_FRAMES);
		long before = captures;
		waitFrames(context, HIDDEN_FRAMES);
		long hidden = captures - before;
		context.runOnClient(client -> client.player.setYRot(180.0F));
		waitFrames(context, VIEW_FRAMES);
		long back = captures - before - hidden;
		PortalView.State blue = stateOf(context, scene.blue());
		PortalView.State orange = stateOf(context, scene.orange());
		check("hiddenPortalIsNotRedrawn", hidden == 0 && back > 0 && blue == PortalView.State.LIVE && orange == PortalView.State.LIVE,
				"captures in " + HIDDEN_FRAMES + " frames looking away=" + hidden + ", in " + VIEW_FRAMES + " looking back=" + back
						+ ", blue=" + blue + " orange=" + orange);
	}

	/**
	 * A capture that throws leaves the player's camera, the camera option and the window's size as they were, is
	 * logged once and switches the view off: both portals show the plane. Switched on again, the view works.
	 */
	private void failedCaptureSwitchesTheViewOff(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		context.runOnClient(client -> PortalView.setEnabled(true));
		standAt(context, world, at(scene, BETWEEN), 180.0F, 0.0F);
		waitFrames(context, VIEW_FRAMES);
		long logged = failuresLogged();
		// Between two frames, so what is read right after is what the capture left, not what the next frame set again.
		String left = context.computeOnClient(client -> {
			CameraType type = client.options.getCameraType();
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			String before = heldByTheCapture(client);
			failCaptures = true;
			PortalView.frame();
			String after = heldByTheCapture(client);
			client.options.setCameraType(type);
			return after.equals(before) ? "" : "before " + before + " after " + after;
		});
		waitFrames(context, VIEW_FRAMES);
		BufferedImage image = read(context.takeScreenshot("failed-capture"));
		int[] blue = colourAt(context, image, scene.blue().centre());
		int[] orange = colourAt(context, image, scene.orange().centre());
		PortalView.State blueOff = stateOf(context, scene.blue());
		PortalView.State orangeOff = stateOf(context, scene.orange());
		long times = failuresLogged() - logged;
		int thrown = failures;
		failCaptures = false;
		context.runOnClient(client -> PortalView.setEnabled(true));
		waitFrames(context, VIEW_FRAMES);
		PortalView.State blueOn = stateOf(context, scene.blue());
		PortalView.State orangeOn = stateOf(context, scene.orange());
		check("failedCaptureSwitchesTheViewOff", thrown == 1 && times == 1 && left.isEmpty() && blueOff == PortalView.State.NONE
				&& orangeOff == PortalView.State.NONE && !near(blue, scene.red()) && !near(orange, scene.lime())
				&& blueOn == PortalView.State.LIVE && orangeOn == PortalView.State.LIVE,
				"thrown=" + thrown + " logged=" + times + " changed=[" + left + "] after: " + blueOff + ", " + orangeOff + " blue=" + rgb(blue) + " orange="
						+ rgb(orange) + "; on again: " + blueOn + ", " + orangeOn);
	}

	/** What a capture changes and has to put back. */
	private static String heldByTheCapture(Minecraft client) {
		Entity eye = client.gameRenderer.mainCamera().entity();
		return "eye=" + (eye == client.player ? "player" : String.valueOf(eye)) + " type=" + client.options.getCameraType() + " window="
				+ client.getWindow().getWidth() + "x" + client.getWindow().getHeight() + " frustum="
				+ client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.isFrustumCaptured + " capturing=" + PortalView.capturing();
	}

	private static long failuresLogged() {
		try (Stream<String> lines = Files.lines(LOG, StandardCharsets.ISO_8859_1)) {
			return lines.filter(line -> line.contains(FAILURE_LOGGED)).count();
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	private static PortalView.State stateOf(ClientGameTestContext context, Portal portal) {
		return context.computeOnClient(client -> client.level.getBlockEntity(portal.lower()) instanceof PortalBlockEntity cell
				? PortalView.stateOf(cell) : PortalView.State.NONE);
	}

	/**
	 * The player outside a bunker of solid stone, the orange portal in a closed room in its middle, two
	 * sections away: the player's frames draw the same terrain sections with the view on as with it off,
	 * and no section is built again.
	 */
	private void mainSectionsSteadyBehindWalls(ClientGameTestContext context, TestSingleplayerContext world) {
		int distance = context.computeOnClient(client -> client.options.renderDistance().get());
		Portal outside = bunker(world);
		context.runOnClient(client -> client.options.renderDistance().set(BUNKER_RENDER_DISTANCE));
		boolean pass = true;
		StringBuilder detail = new StringBuilder();
		for (float yaw : BUNKER_YAWS) {
			standAt(context, world, OUTSIDE_BUNKER, yaw, 0.0F);
			Sections off = countSections(context, false);
			long before = captures;
			Sections on = countSections(context, true);
			long drawn = captures - before;
			pass &= off.same(on) && drawn >= CAPTURE_FLOOR;
			detail.append(String.format(Locale.ROOT, "yaw %.0f: off=%s on=%s captures=%d; ", yaw, off, on, drawn));
		}
		context.takeScreenshot("bunker");
		check("mainSectionsSteadyBehindWalls", pass, detail.toString());
		terrainSteadyWhileMoving(context, world, outside);
		context.runOnClient(client -> client.options.renderDistance().set(distance));
	}

	/**
	 * Water and stained glass near the player keep the order made for the player: with the view on, as with it
	 * off, no frame shows the order of another camera nor sorts again while the player stands still, and the
	 * pictures are the same outside the portal, with the player still and then walking.
	 */
	private void translucentSteadyWithTheView(ClientGameTestContext context, TestSingleplayerContext world) {
		load(world, 0, 128, 15, 175);
		fill(world, new BlockPos(0, 63, 160), new BlockPos(15, 64, 175), "stone");
		fill(world, new BlockPos(2, 65, 163), new BlockPos(14, 70, 163), "stone");
		fill(world, new BlockPos(3, 64, 165), new BlockPos(10, 64, 166), "water");
		fill(world, new BlockPos(3, 65, 164), new BlockPos(10, 68, 164), "white_stained_glass");
		fill(world, new BlockPos(3, 65, 167), new BlockPos(10, 68, 167), "white_stained_glass");
		fill(world, GLASS, GLASS.offset(7, 3, 0), "black_stained_glass");
		fill(world, GLASS.offset(0, 0, 2), GLASS.offset(7, 3, 2), "black_stained_glass");
		fill(world, new BlockPos(7, 65, 140), new BlockPos(9, 67, 140), "stone");
		open(world, new BlockPos(8, 66, 140), PortalColour.ORANGE, Direction.SOUTH);
		Portal portal = open(world, new BlockPos(13, 66, 163), PortalColour.BLUE, Direction.SOUTH);
		Vec3 middle = new Vec3(8.5, GLASS.getY(), GLASS_WALK_Z);

		standAt(context, world, middle, 180.0F, 0.0F);
		Sorting stillOff = countSorting(context, false);
		Step off = step(context, portal, "glass-off", middle, 180.0F);
		long before = captures;
		Sorting stillOn = countSorting(context, true);
		double still = 0.0;
		for (int i = 0; i < STILL_PICTURES; i++) {
			still = Math.max(still, difference(off, step(context, portal, "glass-on-" + i, middle, 180.0F), GLASS_GAP));
		}
		long drawn = captures - before;

		List<Step> walkOff = glassWalk(context, portal, false);
		Sorting moving = new Sorting();
		context.runOnClient(client -> PortalView.setEnabled(true));
		waitFrames(context, VIEW_FRAMES);
		sorting = moving;
		List<Step> walkOn = glassWalk(context, portal, true);
		sorting = null;
		double walked = 0.0;
		for (int i = 0; i < walkOff.size(); i++) {
			walked = Math.max(walked, difference(walkOff.get(i), walkOn.get(i), GLASS_GAP));
		}
		check("translucentSteadyWithTheView", stillOff.other == 0 && stillOff.pending == 0 && stillOn.other == 0 && stillOn.pending == 0
				&& moving.other == 0 && still <= MAX_DIFFERENT && walked <= MAX_DIFFERENT && drawn >= CAPTURE_FLOOR,
				String.format(Locale.ROOT, "still off: %s; still on: %s; walking on: %s; most pixels still=%.5f walking=%.5f; captures=%d", stillOff,
						stillOn, moving, still, walked, drawn));
	}

	private static Sorting countSorting(ClientGameTestContext context, boolean view) {
		context.runOnClient(client -> PortalView.setEnabled(view));
		waitFrames(context, VIEW_FRAMES);
		Sorting counting = new Sorting();
		sorting = counting;
		waitFrames(context, SECTION_FRAMES);
		sorting = null;
		return counting;
	}

	private static List<Step> glassWalk(ClientGameTestContext context, Portal portal, boolean view) {
		context.runOnClient(client -> PortalView.setEnabled(view));
		List<Step> steps = new ArrayList<>();
		for (int i = 0; i < GLASS_WALK_STEPS; i++) {
			Vec3 feet = new Vec3(GLASS_WALK_FROM + i * WALK_STEP, GLASS.getY(), GLASS_WALK_Z);
			steps.add(step(context, portal, "glass-walk-" + i, feet, 180.0F));
		}
		return steps;
	}

	/** Share of the pixels that differ between two pictures by more than {@code gap}, outside the portal of both. */
	private static double difference(Step a, Step b, int gap) {
		int[] rect = {Math.min(a.portal[0], b.portal[0]), Math.min(a.portal[1], b.portal[1]), Math.max(a.portal[2], b.portal[2]),
				Math.max(a.portal[3], b.portal[3])};
		return compare(a.image, b.image, rect, gap).fraction();
	}

	/** What one step of the player drew: the sections frame by frame, the picture at its end, the portal in it. */
	private record Step(String name, Sections counted, int settled, BufferedImage image, int[] portal) {
	}

	/**
	 * The terrain does not flicker while the player turns and walks: at each step no frame draws fewer
	 * sections with the view on than the fewest with it off, the count does not go back and forth
	 * (one change, a new list, may come a frame apart from the one without the view), and the picture is the same outside the portal. More sections is no fault: without the view the game
	 * keeps its list while the player only walks; with it the list is filled again in every frame.
	 */
	private void terrainSteadyWhileMoving(ClientGameTestContext context, TestSingleplayerContext world, Portal portal) {
		List<Step> off = steps(context, world, portal, false);
		long before = captures;
		List<Step> on = steps(context, world, portal, true);
		int differ = 0;
		double most = 0.0;
		StringBuilder detail = new StringBuilder();
		for (int i = 0; i < off.size(); i++) {
			Step a = off.get(i);
			Step b = on.get(i);
			double fraction = difference(a, b, PIXEL_GAP);
			most = Math.max(most, fraction);
			if (b.settled < a.settled || b.counted.min < a.counted.min || b.counted.changes > a.counted.changes + 1
					|| fraction > MAX_DIFFERENT) {
				differ++;
				detail.append(String.format(Locale.ROOT, "; %s: off=%s settled %d, on=%s settled %d, pixels %.5f", a.name, a.counted, a.settled,
						b.counted, b.settled, fraction));
			}
		}
		check("terrainSteadyWhileMoving", differ == 0 && captures > before, differ + " of " + off.size() + " steps differ, most pixels "
				+ String.format(Locale.ROOT, "%.5f", most) + ", captures=" + (captures - before) + detail);
	}

	private static List<Step> steps(ClientGameTestContext context, TestSingleplayerContext world, Portal portal, boolean view) {
		List<Step> steps = new ArrayList<>();
		standAt(context, world, OUTSIDE_BUNKER, 0.0F, 0.0F);
		context.runOnClient(client -> PortalView.setEnabled(view));
		waitFrames(context, VIEW_FRAMES);
		for (int i = 0; i < TURN_STEPS; i++) {
			steps.add(step(context, portal, "turn-" + i, OUTSIDE_BUNKER, i * 360.0F / TURN_STEPS));
		}
		standAt(context, world, new Vec3(WALK_FROM, OUTSIDE_BUNKER.y, OUTSIDE_BUNKER.z), 180.0F, 0.0F);
		for (int i = 0; i < WALK_STEPS; i++) {
			steps.add(step(context, portal, "walk-" + i, new Vec3(WALK_FROM + i * WALK_STEP, OUTSIDE_BUNKER.y, OUTSIDE_BUNKER.z), 180.0F));
		}
		return steps;
	}

	/** Puts the player there between two frames, with no glide from the last step, and counts from the first frame on. */
	private static Step step(ClientGameTestContext context, Portal portal, String name, Vec3 feet, float yaw) {
		Sections counting = new Sections();
		context.runOnClient(client -> {
			client.player.snapTo(feet.x, feet.y, feet.z, yaw, 0.0F);
			client.player.setOldPosAndRot();
			sections = counting;
		});
		context.waitTicks(STEP_TICKS);
		sections = null;
		BufferedImage image = read(context.takeScreenshot(TestScreenshotOptions.of("step-" + name).withDeltaTicks(1.0F)));
		int settled = context.computeOnClient(client -> client.levelExtractor.countRenderedSections());
		Vec3 toPortal = portal.centre().subtract(feet);
		boolean ahead = toPortal.dot(Vec3.directionFromRotation(0.0F, yaw)) > 0.0;
		int[] rect = ahead ? portalRectangle(context, portal, image.getWidth(), image.getHeight()) : new int[4];
		return new Step(name, counting, settled, image, rect);
	}

	private static Sections countSections(ClientGameTestContext context, boolean view) {
		context.runOnClient(client -> PortalView.setEnabled(view));
		waitFrames(context, VIEW_FRAMES);
		Sections counting = new Sections();
		sections = counting;
		waitFrames(context, SECTION_FRAMES + 1);
		sections = null;
		return counting;
	}

	/** Builds the bunker, a floor for the player and a pillar at the west edge of the grid, and opens the pair there; the portal outside. */
	static Portal bunker(TestSingleplayerContext world) {
		load(world, -48, -112, 64, -60);
		BlockPos[] cubes = {BUNKER, BUNKER.west(16), BUNKER.east(16), BUNKER.north(16), BUNKER.south(16), BUNKER.below(16), BUNKER.above(16)};
		for (BlockPos cube : cubes) {
			fill(world, cube, cube.offset(15, 15, 15), "stone");
		}
		fill(world, BUNKER.offset(6, 6, 5), BUNKER.offset(10, 9, 9), "air");
		fill(world, BUNKER.offset(6, 6, 4), BUNKER.offset(10, 9, 4), "lime_wool");
		fill(world, new BlockPos(8, 63, -80), new BlockPos(22, 63, -72), "stone");
		fill(world, new BlockPos(-44, 64, -108), new BlockPos(-36, 67, -100), "stone");
		open(world, BUNKER.offset(8, 7, 10), PortalColour.ORANGE, Direction.NORTH);
		return open(world, new BlockPos(17, 65, -81), PortalColour.BLUE, Direction.SOUTH);
	}

	/** G4, inside the world: many frames with the view on while the player turns; whether the pair's two images are alive. */
	private static boolean stableOverFrames(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		context.runOnClient(client -> PortalView.setEnabled(true));
		long until = playerFrames + STABLE_FRAMES;
		for (int turn = 0; playerFrames < until; turn++) {
			world.getServer().runCommand(String.format(Locale.ROOT, "tp @a %.2f %d %.2f %d 0", scene.blue().centre().x, scene.origin().getY(),
					(double) scene.blue().lower().getZ() + PLAYER_DISTANCE, turn % 8 * 45 - 180));
			context.waitTicks(3);
		}
		return context.computeOnClient(client -> PortalView.liveTargets()) == 2;
	}

	/**
	 * The last run's file goes first and the new one is written only when every check ran: a client
	 * that stops in the middle may end the run with exit 0 (seen), and only the missing file tells.
	 */
	private static void deleteMeasurements() {
		try {
			Files.deleteIfExists(MEASUREMENTS);
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	/** The values as {@code VIEW name=value} lines. */
	private void writeMeasurements() {
		List<String> lines = new ArrayList<>();
		results.forEach((name, value) -> lines.add("VIEW " + name + "=" + value));
		try {
			Files.write(MEASUREMENTS, lines);
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	/**
	 * G1: with the view on, the blue portal's centre shows the red wool in front of the orange portal;
	 * with the orange portal closed, it no longer does. The orange portal is opened again after.
	 */
	private void viewShowsTheOtherSide(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		context.runOnClient(client -> PortalView.setEnabled(true));
		waitFrames(context, VIEW_FRAMES);
		int[] seen = centreSample(context.takeScreenshot("g1-view"));
		world.getServer().runOnServer(server -> PortalNetwork.of(server.overworld()).closeColour(server.overworld(), KEY, PortalColour.ORANGE));
		settle(context, world);
		waitFrames(context, VIEW_FRAMES);
		int[] closed = centreSample(context.takeScreenshot("g1-closed"));
		open(world, scene.origin().offset(ORANGE_HIT), PortalColour.ORANGE, Direction.SOUTH);
		settle(context, world);
		check("g1", near(seen, scene.red()) && !near(closed, scene.red()),
				"view=" + rgb(seen) + " closed=" + rgb(closed) + " wool=" + rgb(scene.red()));
	}

	/**
	 * G2: the frame drawn for the player is the same with the view on and off, outside the blue
	 * portal's screen rectangle and an 8-pixel margin: at most 0.5% of those pixels differ by more than 16
	 * in a channel, and the bottom 40 rows (hotbar) are identical. Two screenshots with the view off
	 * are compared the same way: what the machine alone changes is allowed too.
	 */
	private void mainViewUntouched(ClientGameTestContext context, Scene scene) {
		context.runOnClient(client -> PortalView.setEnabled(false));
		waitFrames(context, VIEW_FRAMES);
		BufferedImage off = read(context.takeScreenshot(TestScreenshotOptions.of("g2-off").withDeltaTicks(1.0F)));
		waitFrames(context, VIEW_FRAMES);
		BufferedImage offAgain = read(context.takeScreenshot(TestScreenshotOptions.of("g2-control").withDeltaTicks(1.0F)));
		context.runOnClient(client -> PortalView.setEnabled(true));
		waitFrames(context, VIEW_FRAMES);
		BufferedImage on = read(context.takeScreenshot(TestScreenshotOptions.of("g2-on").withDeltaTicks(1.0F)));
		int[] rect = portalRectangle(context, scene.blue(), off.getWidth(), off.getHeight());
		Difference control = compare(off, offAgain, rect, PIXEL_GAP);
		Difference view = compare(off, on, rect, PIXEL_GAP);
		check("g2", view.fraction() <= Math.max(MAX_DIFFERENT, control.fraction()) && view.hotbarSame(), "view=" + view + " control=" + control);
		context.runOnClient(client -> PortalView.setEnabled(false));
	}

	/** What two screenshots differ by outside the portal's rectangle: share of pixels, and the hotbar rows. */
	private record Difference(double fraction, boolean hotbarSame) {
		@Override
		public String toString() {
			return String.format(Locale.ROOT, "%.5f hotbar=%s", fraction, hotbarSame ? "same" : "different");
		}
	}

	private static Difference compare(BufferedImage off, BufferedImage on, int[] rect, int gap) {
		int outside = 0;
		int differ = 0;
		boolean hotbarSame = true;
		for (int y = 0; y < off.getHeight(); y++) {
			for (int x = 0; x < off.getWidth(); x++) {
				boolean hotbar = y >= off.getHeight() - HOTBAR_ROWS;
				if (hotbar && off.getRGB(x, y) != on.getRGB(x, y)) {
					hotbarSame = false;
				}
				if (x >= rect[0] - MARGIN && x <= rect[2] + MARGIN && y >= rect[1] - MARGIN && y <= rect[3] + MARGIN) {
					continue;
				}
				outside++;
				if (channelGap(off.getRGB(x, y), on.getRGB(x, y)) > gap) {
					differ++;
				}
			}
		}
		return new Difference(outside == 0 ? 1.0 : (double) differ / outside, hotbarSame);
	}

	/** A portal's rectangle on the screen, {x0, y0, x1, y1} in pixels of a {@code width} x {@code height} image. */
	static int[] portalRectangle(ClientGameTestContext context, Portal portal, int width, int height) {
		Vec3 centre = portal.centre();
		int[] rect = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
		for (int corner = 0; corner < 4; corner++) {
			int[] at = pixel(context, centre.add(corner % 2 - 0.5, corner / 2 * 2 - 1.0, 0.0), width, height);
			rect[0] = Math.min(rect[0], at[0]);
			rect[1] = Math.min(rect[1], at[1]);
			rect[2] = Math.max(rect[2], at[0]);
			rect[3] = Math.max(rect[3], at[1]);
		}
		return rect;
	}

	/** Where the last frame drew a place of the world, {x, y} in pixels of a {@code width} x {@code height} image. */
	static int[] pixel(ClientGameTestContext context, Vec3 place, int width, int height) {
		Vec3 ndc = context.computeOnClient(client -> client.gameRenderer.projectPointToScreen(place));
		return new int[] {(int) Math.floor((ndc.x + 1.0) / 2.0 * width), (int) Math.floor((1.0 - ndc.y) / 2.0 * height)};
	}

	/** The colour of a place of the world on a screenshot just taken. */
	static int[] colourAt(ClientGameTestContext context, BufferedImage image, Vec3 place) {
		int[] at = pixel(context, place, image.getWidth(), image.getHeight());
		return sample(image, at[0], at[1]);
	}

	/** The same, of the one pixel there: from 10 blocks the parts of the portal are two pixels wide. */
	private static int[] pixelAt(ClientGameTestContext context, BufferedImage image, Vec3 place) {
		int[] at = pixel(context, place, image.getWidth(), image.getHeight());
		int argb = image.getRGB(at[0], at[1]);
		return new int[] {argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF};
	}

	private static int channelGap(int a, int b) {
		int gap = 0;
		for (int shift = 0; shift <= 16; shift += 8) {
			gap = Math.max(gap, Math.abs((a >> shift & 0xFF) - (b >> shift & 0xFF)));
		}
		return gap;
	}

	/** Waits until {@code count} more frames of the world were drawn for the player. */
	static void waitFrames(ClientGameTestContext context, int count) {
		long until = playerFrames + count;
		context.waitFor(client -> playerFrames >= until, FRAME_WAIT_TICKS);
	}

	private void report(String name, String value) {
		results.put(name, value);
		System.out.println("VIEW " + name + "=" + value);
	}

	private void check(String name, boolean pass, String detail) {
		report(name, pass ? "pass" : "fail");
		report(name + "_detail", detail);
	}

	/** The raised scene's stone floor, high above the flat world's ground. */
	static void floor(TestSingleplayerContext world) {
		fill(world, RAISED.offset(-8, -1, -6), RAISED.offset(20, -1, 14), "stone");
	}

	/** Fixed noon, clear weather, no mobs; then the two walls, the two wool walls and the two portals. */
	static Scene build(ClientGameTestContext context, TestSingleplayerContext world, BlockPos origin) {
		world.getServer().runCommand("time set noon");
		world.getServer().runCommand("weather clear");
		world.getServer().runCommand("gamerule advance_time false");
		world.getServer().runCommand("gamerule advance_weather false");
		world.getServer().runCommand("gamerule spawn_mobs false");
		fill(world, origin.offset(-2, 0, 0), origin.offset(2, 2, 0), "stone");
		fill(world, origin.offset(10, 0, 0), origin.offset(14, 2, 0), "stone");
		fill(world, origin.offset(-2, 0, WOOL_Z), origin.offset(2, 2, WOOL_Z), "lime_wool");
		fill(world, origin.offset(10, 0, WOOL_Z), origin.offset(14, 2, WOOL_Z), "red_wool");
		Portal blue = open(world, origin.offset(BLUE_HIT), PortalColour.BLUE, Direction.SOUTH);
		Portal orange = open(world, origin.offset(ORANGE_HIT), PortalColour.ORANGE, Direction.SOUTH);
		context.waitTicks(5);
		return new Scene(origin, blue, orange, woolColour(context, world, origin, 12.5, "scene-red"), woolColour(context, world, origin, 0.5, "scene-lime"));
	}

	/** Has the server load the chunks of a rectangle of blocks, away from the player, so commands can build there. */
	static void load(TestSingleplayerContext world, int x0, int z0, int x1, int z1) {
		world.getServer().runCommand("forceload add " + x0 + " " + z0 + " " + x1 + " " + z1);
		world.getServer().waitFor(server -> server.overworld().hasChunksAt(x0, z0, x1, z1));
	}

	/** A place given from a scene's origin. */
	private static Vec3 at(Scene scene, Vec3 place) {
		return Vec3.atLowerCornerOf(scene.origin()).add(place);
	}

	static void fill(TestSingleplayerContext world, BlockPos from, BlockPos to, String block) {
		world.getServer().runCommand("fill " + from.getX() + " " + from.getY() + " " + from.getZ() + " " + to.getX() + " " + to.getY() + " " + to.getZ()
				+ " minecraft:" + block);
	}

	/** Opens a portal of the scene's pair on {@code face} of {@code hit}. */
	static Portal open(TestSingleplayerContext world, BlockPos hit, PortalColour colour, Direction face) {
		PortalNetwork.Opened opened = world.getServer().computeOnServer(server -> PortalNetwork.of(server.overworld())
				.open(server.overworld(), KEY, colour, hit, face, 0.0F)
				.orElseThrow(() -> new AssertionError("the " + colour + " portal did not open on " + hit)));
		BlockPos first = opened.first();
		BlockPos second = opened.second();
		return first.getY() <= second.getY() ? new Portal(first, second) : new Portal(second, first);
	}

	/** The colour of a wool wall seen straight on from one block away, at the point the checks read. */
	static int[] woolColour(ClientGameTestContext context, TestSingleplayerContext world, BlockPos origin, double x, String shot) {
		standAt(context, world, Vec3.atLowerCornerOf(origin).add(x, 0.0, WOOL_Z - 1), 0.0F, 0.0F);
		return centreSample(context.takeScreenshot(shot));
	}

	/** The player 3 blocks in front of {@code portal}, looking at its centre. */
	static void lookAt(ClientGameTestContext context, TestSingleplayerContext world, Scene scene, Portal portal) {
		Vec3 centre = portal.centre();
		double rise = centre.y - (scene.origin().getY() + EYE_HEIGHT);
		float pitch = (float) -Math.toDegrees(Math.atan2(rise, PLAYER_DISTANCE));
		standAt(context, world, new Vec3(centre.x, scene.origin().getY(), portal.lower().getZ() + PLAYER_DISTANCE), 180.0F, pitch);
	}

	static void standAt(ClientGameTestContext context, TestSingleplayerContext world, Vec3 feet, float yaw, float pitch) {
		world.getServer().runCommand(String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f %.2f %.2f", feet.x, feet.y, feet.z, yaw, pitch));
		settle(context, world);
	}

	/** Today's plane: the blue portal's centre shows the animated plane, not the wool behind the orange portal. */
	private void planeIsNotTheView(ClientGameTestContext context, Scene scene) {
		int[] centre = centreSample(context.takeScreenshot("scene-plane"));
		check("plane", !near(centre, scene.red()), "centre=" + rgb(centre) + " wool=" + rgb(scene.red()));
	}

	/** Waits until the chunks around the player are lit and drawn, then a few ticks for the block entities. */
	static void settle(ClientGameTestContext context, TestSingleplayerContext world) {
		context.waitTicks(5);
		world.getConnection().waitForChunksRender();
		context.waitTicks(10);
	}

	/** The colour at the point every check reads: the screen's centre, just below the crosshair. */
	private static int[] centreSample(Path png) {
		BufferedImage image = read(png);
		return sample(image, image.getWidth() / 2, image.getHeight() / 2 + BELOW_CROSSHAIR);
	}

	/** The mean colour of the 3 x 3 pixels around {@code (x, y)}, as {R, G, B}. */
	static int[] sample(BufferedImage image, int x, int y) {
		int[] sum = new int[3];
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				int argb = image.getRGB(x + dx, y + dy);
				sum[0] += argb >> 16 & 0xFF;
				sum[1] += argb >> 8 & 0xFF;
				sum[2] += argb & 0xFF;
			}
		}
		return new int[] {sum[0] / 9, sum[1] / 9, sum[2] / 9};
	}

	static int[] sample(Path png, int x, int y) {
		return sample(read(png), x, y);
	}

	static BufferedImage read(Path png) {
		try {
			BufferedImage image = ImageIO.read(png.toFile());
			if (image == null) {
				throw new IOException("not an image: " + png);
			}
			return image;
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	static boolean near(int[] a, int[] b) {
		for (int i = 0; i < 3; i++) {
			if (Math.abs(a[i] - b[i]) > SAME_COLOUR) {
				return false;
			}
		}
		return true;
	}

	static String rgb(int[] colour) {
		return colour[0] + "," + colour[1] + "," + colour[2];
	}
}
