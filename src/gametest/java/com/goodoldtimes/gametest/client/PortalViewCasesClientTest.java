package com.goodoldtimes.gametest.client;

import static com.goodoldtimes.gametest.client.PortalViewClientTest.build;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.bunker;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.colourAt;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.fill;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.floor;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.load;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.lookAt;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.near;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.open;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.portalRectangle;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.read;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.rgb;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.settle;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.standAt;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.woolColour;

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
import java.util.stream.StreamSupport;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.client.portalgun.PortalView;
import com.goodoldtimes.client.portalgun.PortalViewStats;
import com.goodoldtimes.gametest.client.PortalViewClientTest.Portal;
import com.goodoldtimes.gametest.client.PortalViewClientTest.Scene;
import com.goodoldtimes.portalgun.PortalBlockEntity;
import com.goodoldtimes.portalgun.PortalNetwork;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

import net.minecraft.client.CameraType;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The cases around the view through linked portals: many pairs, a portal in a portal's image, a link lost, made
 * again, to the moon or to a far place, the world left and opened again, the menu, third person, the glow of an
 * entity and a window resized. Then two measurements, never judged: the cost of the view, and an item seen
 * through the portal by a player ever farther from it. It uses the scene builders of {@link PortalViewClientTest}
 * but a world and a frame count of its own. Same report: a {@code VIEW} line per value, and a failed check fails
 * the run.
 */
public class PortalViewCasesClientTest implements FabricClientGameTest {
	private static final Path MEASUREMENTS = Path.of("portal-view-cases.txt");
	/** In the client's run directory, build/run/clientGameTest. */
	private static final Path LOG = Path.of("logs", "latest.log");
	private static final String RENDER_THREAD_ERROR = "[Render thread/ERROR]";
	/** The option's value for no frame limit. */
	private static final int UNLIMITED_FRAMES = 260;
	/** Frames within which the portals on screen have their image. */
	private static final int VIEW_FRAMES = 40;
	/** Frames of a case that must go on without an error, and those a new link has to show its image in. */
	private static final int CASE_FRAMES = 100;
	/** Frames between two pictures of a check that takes several. */
	private static final int PICTURE_FRAMES = 5;
	/** The longest wait for a number of frames or for a ten-second window of the counters, in ticks. */
	private static final int WAIT_TICKS = 6000;
	/** Ticks after leaving the world, for the images to be released. */
	private static final int LEAVE_TICKS = 20;

	private static final ChannelKey KEY = ChannelKey.of(PortalChannel.DEF, "");
	private static final List<ChannelKey> KEYS = List.of(KEY, ChannelKey.of(PortalChannel.COOP_A, ""), ChannelKey.of(PortalChannel.COOP_B, ""),
			ChannelKey.of(PortalChannel.SELF, "someone"));

	/** The open scene, on the floor that {@link PortalViewClientTest#floor} lays, and the blocks its portals open on. */
	private static final BlockPos SCENE = new BlockPos(0, 64, 0);
	private static final BlockPos BLUE_HIT = SCENE.offset(0, 1, 0);
	private static final BlockPos ORANGE_HIT = SCENE.offset(12, 1, 0);
	/** Beside the lime wool, so that a camera four blocks behind the player still sees the blue portal, left of the player. */
	private static final Vec3 BESIDE_THE_BLUE = new Vec3(5.5, 64.0, 5.0);
	/** Beyond the render distance of the tests, 5 chunks; its wool would show if the portal had an image. */
	private static final BlockPos BEYOND = new BlockPos(160, 64, 0);

	/** Eight portals side by side on one wall, 3 blocks apart, and behind the player eight columns of wool. */
	private static final BlockPos ROW = new BlockPos(0, 64, 160);
	private static final int ROW_STEP = 3;
	private static final int ROW_WOOL_Z = 20;
	/** From a scene's origin to its wool wall in {@link PortalViewClientTest#woolColour}. */
	private static final int WOOL_Z = 6;
	private static final String[] ROW_WOOL = {"white_wool", "yellow_wool", "lime_wool", "red_wool", "blue_wool", "black_wool", "magenta_wool",
			"cyan_wool"};
	private static final Vec3 BEFORE_THE_ROW = new Vec3(11.0, 64.0, 171.0);
	/** The longest wait for the eight images, and the frames they must stay for. */
	private static final int ROW_FRAMES = 800;
	private static final int ROW_STAY_FRAMES = 200;
	private static final int ROW_PICTURE_FRAMES = 20;

	/** Two portals face to face, 6 blocks from plane to plane, the blue one on yellow wool, the orange one on blue wool. */
	private static final BlockPos CORRIDOR = new BlockPos(64, 64, 64);
	private static final int CORRIDOR_LENGTH = 6;
	private static final int CORRIDOR_FRAMES = 200;
	/**
	 * On the portal looked at, blocks above its centre, where no floor is seen. The portal in its image is 0.32 of its
	 * size: the first place is inside that one and outside the third, and the other two hold the inner one's upper edge
	 * between them.
	 */
	private static final double IN_THE_INNER_PORTAL = 0.21;
	private static final double INNER_EDGE_FROM = 0.25;
	private static final double INNER_EDGE_TO = 0.36;
	private static final double INNER_EDGE_STEP = 0.01;

	/** The moon pulls blocks and players 7.5 blocks around: the player stands farther, to a side. */
	private static final BlockPos MOON = new BlockPos(64, 64, 0);
	private static final Vec3 AWAY_FROM_THE_MOON = new Vec3(67.5, 64.0, 13.0);

	/** Thirty blocks from the blue portal, with no wool between, and the yaw toward it. */
	private static final Vec3 THIRTY_FROM_THE_SCENE = new Vec3(14.5, 64.0, 27.5);
	private static final float YAW_TO_THE_SCENE = 152.0F;
	/** In front of the portal outside {@link PortalViewClientTest#bunker}. */
	private static final Vec3 THREE_FROM_THE_BUNKER = new Vec3(17.5, 64.0, -77.0);
	private static final Vec3 THIRTY_FROM_THE_BUNKER = new Vec3(17.5, 64.0, -50.0);

	private static final int ITEM_RENDER_DISTANCE = 8;
	private static final int[] ITEM_DISTANCES = {10, 30, 60, 100};
	/** Two blocks in front of the orange portal. */
	private static final Vec3 ITEM = new Vec3(12.5, 65.0, 3.0);
	private static final int LATER_FRAMES = 200;
	private static final int FAR_SETTLE_TICKS = 40;

	/** Around the portal's rectangle, pixels not compared; the gap per channel that counts; and the share allowed. */
	private static final int MARGIN = 8;
	private static final int PIXEL_GAP = 16;
	private static final double MAX_DIFFERENT = 0.005;

	/** The captures of some frames; written on the render thread. */
	private static final class Watch {
		private int captures;
		private int sinceFrame;
		/** The most captures between two of the player's frames. */
		private int most;
	}

	/** The player's frames drawn since this class began. */
	private static volatile long frames;
	private static volatile @Nullable Watch watch;

	/** Every measured value, in the order measured. */
	private final Map<String, String> results = new LinkedHashMap<>();

	@Override
	public void runTest(ClientGameTestContext context) {
		deleteMeasurements();
		context.runOnClient(client -> {
			PortalView.setEnabled(true);
			client.options.enableVsync().set(false);
			client.options.framerateLimit().set(UNLIMITED_FRAMES);
			client.options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED);
			LevelRenderEvents.END_MAIN.register(drawn -> worldDrawn());
		});
		TestWorldSave save;
		Scene scene;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			save = world.getWorldSave();
			floor(world);
			scene = build(context, world, SCENE);
			thirdPersonAlsoRedraws(context, world, scene);
			pausedDoesNotRedraw(context, world, scene);
			resizeKeepsTheView(context, world, scene);
			glowingEntityDoesNotBreak(context, world, scene);
			unlinkedGoesBackToThePlane(context, world, scene);
			relinkStartsFresh(context, world, scene);
			farPortalKeepsThePlane(context, world, scene);
			closeAll(world);
			fourPairsAllShow(context, world);
			closeAll(world);
			portalInPortal(context, world);
			closeAll(world);
			moonLinkKeepsThePlane(context, world, scene);
			closeAll(world);
			cost(context, world, scene);
			closeAll(world);
			farItem(context, world);
			openPair(world);
			lookAt(context, world, scene, scene.blue());
			waitFrames(context, VIEW_FRAMES);
		}
		rejoinShowsTheView(context, save, scene);
		context.runOnClient(client -> PortalView.setEnabled(false));
		writeMeasurements();
		if (results.containsValue("fail")) {
			throw new AssertionError("checks failed: " + results);
		}
	}

	private static void worldDrawn() {
		Watch watching = watch;
		if (PortalView.capturing()) {
			if (watching != null) {
				watching.captures++;
				watching.sinceFrame++;
				watching.most = Math.max(watching.most, watching.sinceFrame);
			}
			return;
		}
		frames++;
		if (watching != null) {
			watching.sinceFrame = 0;
		}
	}

	/** In third person the image is still redrawn: another wool in front of the exit reaches it. */
	private void thirdPersonAlsoRedraws(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		wool(world, "blue_wool");
		int[] blue = woolColour(context, world, SCENE, 12.5, "cases-blue-wool");
		wool(world, "red_wool");
		standAt(context, world, BESIDE_THE_BLUE, 180.0F, 0.0F);
		context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		waitFrames(context, CASE_FRAMES);
		int[] before = through(context, scene.blue(), "cases-third-person-red");
		wool(world, "blue_wool");
		settle(context, world);
		waitFrames(context, CASE_FRAMES);
		int[] after = through(context, scene.blue(), "cases-third-person-blue");
		context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		wool(world, "red_wool");
		settle(context, world);
		check("thirdPersonAlsoRedraws", near(before, scene.red()) && near(after, blue), "red wool=" + rgb(before) + " of " + rgb(scene.red())
				+ ", then blue wool=" + rgb(after) + " of " + rgb(blue));
	}

	/** With the game menu open in single player no image is redrawn; closed, they are again. */
	private void pausedDoesNotRedraw(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		lookAt(context, world, scene, scene.blue());
		int before = watchFrames(context, VIEW_FRAMES).captures;
		context.setScreen(() -> new PauseScreen(true));
		context.waitFor(Minecraft::isPaused);
		waitFrames(context, PICTURE_FRAMES);
		int paused = watchFrames(context, CASE_FRAMES).captures;
		context.setScreen(() -> null);
		context.waitFor(client -> !client.isPaused());
		waitFrames(context, PICTURE_FRAMES);
		int after = watchFrames(context, VIEW_FRAMES).captures;
		check("pausedDoesNotRedraw", before > 0 && paused == 0 && after > 0,
				"captures before=" + before + ", in " + CASE_FRAMES + " paused frames=" + paused + ", after=" + after);
	}

	/** The window made larger and then as it was: the portal has its image in both. */
	private void resizeKeepsTheView(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		lookAt(context, world, scene, scene.blue());
		waitFrames(context, VIEW_FRAMES);
		long errors = errorsLogged();
		int width = context.computeOnClient(client -> client.getWindow().getWidth());
		int height = context.computeOnClient(client -> client.getWindow().getHeight());
		context.getInput().resizeWindow(1280, 720);
		waitFrames(context, VIEW_FRAMES);
		PortalView.State large = stateOf(context, scene.blue());
		int[] largeColour = through(context, scene.blue(), "cases-resize-large");
		String largeSize = context.computeOnClient(client -> client.getWindow().getWidth() + "x" + client.getWindow().getHeight());
		context.getInput().resizeWindow(width, height);
		waitFrames(context, VIEW_FRAMES);
		PortalView.State back = stateOf(context, scene.blue());
		int[] backColour = through(context, scene.blue(), "cases-resize-back");
		String backSize = context.computeOnClient(client -> client.getWindow().getWidth() + "x" + client.getWindow().getHeight());
		long logged = errorsLogged() - errors;
		check("resizeKeepsTheView", largeSize.equals("1280x720") && backSize.equals(width + "x" + height) && large == PortalView.State.LIVE
				&& back == PortalView.State.LIVE && near(largeColour, scene.red()) && near(backColour, scene.red()) && logged == 0,
				largeSize + ": " + large + " " + rgb(largeColour) + "; " + backSize + ": " + back + " " + rgb(backColour) + "; errors=" + logged);
	}

	/** An entity that glows in front of the exit, out of the player's own sight: the view goes on, and the player's frame is as without it. */
	private void glowingEntityDoesNotBreak(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		lookAt(context, world, scene, scene.blue());
		long errors = errorsLogged();
		world.getServer().runCommand("summon armor_stand 12.5 64 4.5 {Glowing:1b,NoGravity:1b}");
		settle(context, world);
		int captures = watchFrames(context, CASE_FRAMES).captures;
		context.takeScreenshot("cases-glowing");
		long glowing = context.computeOnClient(client -> StreamSupport.stream(client.level.entitiesForRendering().spliterator(), false)
				.filter(client::shouldEntityAppearGlowing).count());
		Untouched untouched = untouched(context, scene.blue(), "cases-glowing");
		PortalView.State state = stateOf(context, scene.blue());
		long logged = errorsLogged() - errors;
		world.getServer().runCommand("kill @e[type=armor_stand]");
		settle(context, world);
		check("glowingEntityDoesNotBreak", glowing == 1 && captures > 0 && untouched.pass() && state == PortalView.State.LIVE && logged == 0,
				"glowing=" + glowing + " captures=" + captures + " " + untouched + " " + state + " errors=" + logged);
	}

	/** With the other portal closed the plane is back and the images are gone. */
	private void unlinkedGoesBackToThePlane(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		lookAt(context, world, scene, scene.blue());
		waitFrames(context, VIEW_FRAMES);
		PortalView.State before = stateOf(context, scene.blue());
		int alive = liveTargets(context);
		closeOrange(world);
		settle(context, world);
		waitFrames(context, PICTURE_FRAMES);
		PortalView.State state = stateOf(context, scene.blue());
		int left = liveTargets(context);
		int[] centre = through(context, scene.blue(), "cases-unlinked");
		check("unlinkedGoesBackToThePlane", before == PortalView.State.LIVE && alive > 0 && state == PortalView.State.NONE && left == 0
				&& !near(centre, scene.red()), before + " with " + alive + " images, then " + state + " with " + left + ", centre=" + rgb(centre));
	}

	/** The other portal opened again, now before blue wool: that wool shows, and no image has the red one of the link before. */
	private void relinkStartsFresh(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		wool(world, "blue_wool");
		int[] blue = woolColour(context, world, SCENE, 12.5, "cases-relink-wool");
		lookAt(context, world, scene, scene.blue());
		open(world, ORANGE_HIT, PortalColour.ORANGE, Direction.SOUTH);
		long until = frames + CASE_FRAMES;
		int old = 0;
		int pictures = 0;
		boolean shown = false;
		int[] seen;
		do {
			// Read first: what is LIVE now is what the picture after it shows.
			PortalView.State state = stateOf(context, scene.blue());
			seen = through(context, scene.blue(), "cases-relink");
			pictures++;
			if (state == PortalView.State.LIVE && near(seen, scene.red())) {
				old++;
			}
			shown = state == PortalView.State.LIVE && near(seen, blue);
			waitFrames(context, 1);
		} while (frames < until);
		wool(world, "red_wool");
		check("relinkStartsFresh", shown && old == 0, "last=" + rgb(seen) + " blue wool=" + rgb(blue) + ", pictures=" + pictures
				+ ", with the old image=" + old);
	}

	/** The other portal beyond the render distance: linked, but the plane. */
	private void farPortalKeepsThePlane(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		load(world, BEYOND.getX() - 16, BEYOND.getZ() - 16, BEYOND.getX() + 15, BEYOND.getZ() + 15);
		fill(world, BEYOND.offset(-2, 0, 0), BEYOND.offset(2, 2, 0), "stone");
		fill(world, BEYOND.offset(-2, 0, WOOL_Z), BEYOND.offset(2, 2, WOOL_Z), "red_wool");
		open(world, BEYOND.offset(0, 1, 0), PortalColour.ORANGE, Direction.SOUTH);
		lookAt(context, world, scene, scene.blue());
		waitFrames(context, VIEW_FRAMES);
		PortalView.State state = stateOf(context, scene.blue());
		boolean linked = context.computeOnClient(client -> client.level.getBlockEntity(scene.blue().lower()) instanceof PortalBlockEntity cell
				&& cell.linked() && !cell.moonLink());
		int[] centre = through(context, scene.blue(), "cases-far");
		check("farPortalKeepsThePlane", state == PortalView.State.NONE && linked && !near(centre, scene.red()),
				state + " linked=" + linked + " centre=" + rgb(centre));
	}

	/**
	 * Four pairs on screen at once, each portal linked to the one four places on. Eight is the most the view keeps an own
	 * visibility for ({@code PortalViewSections}): all eight show their own wool, and go on showing it.
	 */
	private void fourPairsAllShow(ClientGameTestContext context, TestSingleplayerContext world) {
		load(world, ROW.getX() - 16, ROW.getZ() - 16, ROW.getX() + 31, ROW.getZ() + 31);
		int count = ROW_WOOL.length;
		int last = (count - 1) * ROW_STEP + 1;
		fill(world, ROW.offset(-1, 0, 0), ROW.offset(last, 3, 0), "stone");
		fill(world, ROW.offset(9, -1, 9), ROW.offset(13, -1, 13), "stone");
		// Only while the wools are looked at from near.
		fill(world, ROW.offset(-1, -1, ROW_WOOL_Z - 2), ROW.offset(last, -1, ROW_WOOL_Z - 1), "stone");
		List<int[]> wools = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			fill(world, ROW.offset(i * ROW_STEP - 1, -6, ROW_WOOL_Z), ROW.offset(i * ROW_STEP + 1, 8, ROW_WOOL_Z), ROW_WOOL[i]);
		}
		for (int i = 0; i < count; i++) {
			wools.add(woolColour(context, world, ROW.offset(0, 0, ROW_WOOL_Z - WOOL_Z), i * ROW_STEP + 0.5, "cases-row-wool-" + i));
		}
		List<Portal> portals = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			PortalColour colour = i < KEYS.size() ? PortalColour.BLUE : PortalColour.ORANGE;
			portals.add(openFor(world, KEYS.get(i % KEYS.size()), ROW.offset(i * ROW_STEP, 1, 0), colour, Direction.SOUTH));
		}
		standAt(context, world, BEFORE_THE_ROW, 180.0F, 0.0F);
		fill(world, ROW.offset(-1, -1, ROW_WOOL_Z - 2), ROW.offset(last, -1, ROW_WOOL_Z - 1), "air");
		Watch watching = new Watch();
		watch = watching;
		long start = frames;
		Row row = row(context, portals, wools, "cases-row");
		while (row.shown < count && frames - start < ROW_FRAMES) {
			waitFrames(context, ROW_PICTURE_FRAMES);
			row = row(context, portals, wools, "cases-row");
		}
		long taken = frames - start;
		int alive = liveTargets(context);
		int fewest = row.shown;
		String worst = row.detail;
		for (int i = 0; i < ROW_STAY_FRAMES / ROW_PICTURE_FRAMES; i++) {
			waitFrames(context, ROW_PICTURE_FRAMES);
			Row again = row(context, portals, wools, "cases-row-stay");
			if (again.shown < fewest) {
				fewest = again.shown;
				worst = again.detail;
			}
		}
		watch = null;
		check("fourPairsAllShow", fewest == count && alive == count && watching.captures > 0 && watching.most == 1,
				"shown after " + taken + " frames=" + row.shown + ", fewest in the next " + ROW_STAY_FRAMES + "=" + fewest + ", images=" + alive
						+ ", captures=" + watching.captures + ", most in one frame=" + watching.most + "; " + worst);
	}

	/** How many of the row's portals show the wool their exit looks at. */
	private record Row(int shown, String detail) {
	}

	private static Row row(ClientGameTestContext context, List<Portal> portals, List<int[]> wools, String shot) {
		BufferedImage image = read(context.takeScreenshot(shot));
		int shown = 0;
		StringBuilder detail = new StringBuilder();
		for (int i = 0; i < portals.size(); i++) {
			int[] seen = colourAt(context, image, portals.get(i).centre());
			int[] wool = wools.get((i + KEYS.size()) % portals.size());
			if (near(seen, wool)) {
				shown++;
			}
			detail.append(rgb(seen)).append(" of ").append(rgb(wool)).append("; ");
		}
		return new Row(shown, detail.toString());
	}

	/** Two portals face to face: the portal seen in each one's image has an image too, and the player's frame is as without the view. */
	private void portalInPortal(ClientGameTestContext context, TestSingleplayerContext world) {
		load(world, CORRIDOR.getX() - 16, CORRIDOR.getZ() - 16, CORRIDOR.getX() + 15, CORRIDOR.getZ() + 15);
		fill(world, CORRIDOR.offset(-3, -1, 0), CORRIDOR.offset(3, -1, CORRIDOR_LENGTH + 1), "stone");
		fill(world, CORRIDOR.offset(-3, 0, 0), CORRIDOR.offset(3, 4, 0), "yellow_wool");
		fill(world, CORRIDOR.offset(-3, 0, CORRIDOR_LENGTH + 1), CORRIDOR.offset(3, 4, CORRIDOR_LENGTH + 1), "blue_wool");
		Portal blue = open(world, CORRIDOR.offset(0, 1, 0), PortalColour.BLUE, Direction.SOUTH);
		Portal orange = open(world, CORRIDOR.offset(0, 1, CORRIDOR_LENGTH + 1), PortalColour.ORANGE, Direction.NORTH);
		long errors = errorsLogged();
		double middle = CORRIDOR.getX() + 0.5;
		standAt(context, world, new Vec3(middle, CORRIDOR.getY(), CORRIDOR.getZ() + 4.0), 180.0F, 0.0F);
		waitFrames(context, CORRIDOR_FRAMES);
		Inner inBlue = inner(context, blue.centre(), "cases-corridor-blue");
		Untouched untouched = untouched(context, blue, "cases-corridor");
		standAt(context, world, new Vec3(middle, CORRIDOR.getY(), CORRIDOR.getZ() + 4.0), 0.0F, 0.0F);
		waitFrames(context, CORRIDOR_FRAMES);
		// The record's centre is that of a portal that looks at +z; this one's plane is on the other side of its cell.
		Inner inOrange = inner(context, orange.centre().add(0.0, 0.0, 0.99), "cases-corridor-orange");
		PortalView.State blueState = stateOf(context, blue);
		PortalView.State orangeState = stateOf(context, orange);
		long logged = errorsLogged() - errors;
		check("portalInPortal", inBlue.pass() && inOrange.pass() && untouched.pass() && blueState == PortalView.State.LIVE
				&& orangeState == PortalView.State.LIVE && logged == 0,
				"blue " + blueState + ": " + inBlue + "; orange " + orangeState + ": " + inOrange + "; " + untouched + "; errors=" + logged);
	}

	/** What the portal inside a portal's image shows: the wall around the third portal, as its own image has it, and its edge. */
	private record Inner(int[] wall, int[] inside, boolean edge) {
		boolean pass() {
			return near(inside, wall) && edge;
		}

		@Override
		public String toString() {
			return "inside the inner portal=" + rgb(inside) + " wall=" + rgb(wall) + " its edge " + (edge ? "seen" : "not seen");
		}
	}

	private static Inner inner(ClientGameTestContext context, Vec3 centre, String shot) {
		BufferedImage image = read(context.takeScreenshot(shot));
		int[] wall = colourAt(context, image, centre.add(1.0, 0.0, 0.0));
		int[] inside = colourAt(context, image, centre.add(0.0, IN_THE_INNER_PORTAL, 0.0));
		boolean edge = false;
		for (double above = INNER_EDGE_FROM; above <= INNER_EDGE_TO; above += INNER_EDGE_STEP) {
			edge |= !near(colourAt(context, image, centre.add(0.0, above, 0.0)), wall);
		}
		return new Inner(wall, inside, edge);
	}

	/** The blue portal linked to the moon: linked, but the plane, and the orange portal's cells are gone. */
	private void moonLinkKeepsThePlane(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		load(world, MOON.getX() - 16, MOON.getZ() - 16, MOON.getX() + 31, MOON.getZ() + 31);
		fill(world, MOON.offset(-2, 0, 0), MOON.offset(2, 2, 0), "stone");
		fill(world, MOON.offset(10, 0, 0), MOON.offset(14, 2, 0), "stone");
		fill(world, MOON.offset(10, 0, WOOL_Z), MOON.offset(14, 2, WOOL_Z), "red_wool");
		fill(world, MOON.offset(2, -1, 11), MOON.offset(6, -1, 15), "stone");
		Portal blue = open(world, MOON.offset(0, 1, 0), PortalColour.BLUE, Direction.SOUTH);
		Portal orange = open(world, MOON.offset(12, 1, 0), PortalColour.ORANGE, Direction.SOUTH);
		standAt(context, world, AWAY_FROM_THE_MOON, 180.0F, 0.0F);
		waitFrames(context, VIEW_FRAMES);
		PortalView.State before = stateOf(context, blue);
		long errors = errorsLogged();
		world.getServer().runOnServer(server -> PortalNetwork.of(server.overworld()).openMoon(server.overworld(), KEY, PortalColour.ORANGE));
		settle(context, world);
		int captures = watchFrames(context, CASE_FRAMES).captures;
		PortalView.State state = stateOf(context, blue);
		boolean linked = context.computeOnClient(client -> client.level.getBlockEntity(blue.lower()) instanceof PortalBlockEntity cell && cell.linked()
				&& cell.moonLink());
		boolean gone = context.computeOnClient(client -> !(client.level.getBlockEntity(orange.lower()) instanceof PortalBlockEntity)
				&& !(client.level.getBlockEntity(orange.upper()) instanceof PortalBlockEntity));
		int alive = liveTargets(context);
		int[] centre = colourAt(context, read(context.takeScreenshot("cases-moon")), blue.centre());
		long logged = errorsLogged() - errors;
		check("moonLinkKeepsThePlane", before == PortalView.State.LIVE && state == PortalView.State.NONE && linked && gone && alive == 0 && captures == 0
				&& !near(centre, scene.red()) && logged == 0, before + ", then " + state + " linked to the moon=" + linked + " orange cells gone=" + gone
						+ " images=" + alive + " captures=" + captures + " centre=" + rgb(centre) + " errors=" + logged);
	}

	/** Only measured: what the view costs with a pair on screen, near and far, in the open and with the exit in a closed room. */
	private void cost(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		openPair(world);
		fill(world, SCENE.offset(12, -1, 25), SCENE.offset(16, -1, 30), "stone");
		lookAt(context, world, scene, scene.blue());
		costHere(context, "open_3");
		standAt(context, world, THIRTY_FROM_THE_SCENE, YAW_TO_THE_SCENE, 0.0F);
		costHere(context, "open_30");
		bunker(world);
		load(world, 0, -64, 31, -33);
		fill(world, new BlockPos(15, 63, -53), new BlockPos(19, 63, -47), "stone");
		standAt(context, world, THREE_FROM_THE_BUNKER, 180.0F, 0.0F);
		costHere(context, "bunker_3");
		standAt(context, world, THIRTY_FROM_THE_BUNKER, 180.0F, 0.0F);
		costHere(context, "bunker_30");
	}

	/** A whole window of the counters with the view off and one with it on; the window running at each change is not read. */
	private void costHere(ClientGameTestContext context, String place) {
		context.runOnClient(client -> PortalView.setEnabled(false));
		nextWindow(context);
		PortalViewStats.Window off = nextWindow(context);
		context.runOnClient(client -> PortalView.setEnabled(true));
		nextWindow(context);
		PortalViewStats.Window on = nextWindow(context);
		context.takeScreenshot("cases-cost-" + place);
		String prefix = "cost_" + place + "_";
		report(prefix + "frame_without_ms", number(off.withoutMillis()));
		report(prefix + "frame_with_ms", number(on.withMillis()));
		report(prefix + "capture_ms", number(on.captureMillis()));
		report(prefix + "capture_max_ms", number(on.maxCaptureMillis()));
		report(prefix + "captures_per_s", number(on.captures() / on.seconds()));
		report(prefix + "skipped_per_s", number(on.skipped() / on.seconds()));
		report(prefix + "sections", String.valueOf(on.sections()));
		report(prefix + "entities", String.valueOf(on.entities()));
	}

	/**
	 * Only measured: an item in front of the exit, seen by a player ever farther from it, who always has the blue portal
	 * three blocks ahead. What the client has, what the capture draws with the item and drew without it.
	 */
	private void farItem(ClientGameTestContext context, TestSingleplayerContext world) {
		int before = context.computeOnClient(client -> client.options.renderDistance().get());
		context.runOnClient(client -> client.options.renderDistance().set(ITEM_RENDER_DISTANCE));
		load(world, -112, -16, 31, 31);
		open(world, ORANGE_HIT, PortalColour.ORANGE, Direction.SOUTH);
		for (int distance : ITEM_DISTANCES) {
			int x = (int) Math.floor(ITEM.x - distance);
			fill(world, new BlockPos(x - 2, 63, -1), new BlockPos(x + 2, 63, 5), "stone");
			fill(world, new BlockPos(x - 2, 64, 0), new BlockPos(x + 2, 66, 0), "stone");
			Portal blue = open(world, new BlockPos(x, 65, 0), PortalColour.BLUE, Direction.SOUTH);
			world.getServer().runCommand(String.format(Locale.ROOT, "tp @a %.2f 64 4 180 0", x + 0.5));
			settleFar(context, world);
			waitFrames(context, CASE_FRAMES);
			int without = nextWindow(context).entities();
			world.getServer().runCommand(String.format(Locale.ROOT, "summon item %.2f %.2f %.2f {Item:{id:\"minecraft:diamond_block\",count:1},"
					+ "PickupDelay:32767s,Age:-32768s,NoGravity:1b}", ITEM.x, ITEM.y, ITEM.z));
			settleFar(context, world);
			waitFrames(context, CASE_FRAMES);
			report("item_" + distance, itemLine(context, blue, without));
			context.takeScreenshot("cases-item-" + distance);
			waitFrames(context, LATER_FRAMES);
			report("item_" + distance + "_later", itemLine(context, blue, without));
			world.getServer().runCommand("kill @e[type=item]");
			settleFar(context, world);
		}
		context.runOnClient(client -> client.options.renderDistance().set(before));
	}

	/**
	 * As {@link PortalViewClientTest#settle}, which never ends at a render distance of 7 chunks or more: it waits for the
	 * whole square of chunks, and from there on the server does not send its corners.
	 */
	private static void settleFar(ClientGameTestContext context, TestSingleplayerContext world) {
		context.waitTicks(FAR_SETTLE_TICKS);
		world.getConnection().waitForChunksRender(false);
	}

	private static String itemLine(ClientGameTestContext context, Portal blue, int without) {
		int drawn = nextWindow(context).entities();
		long items = context.computeOnClient(client -> StreamSupport.stream(client.level.entitiesForRendering().spliterator(), false)
				.filter(ItemEntity.class::isInstance).count());
		return "client " + items + " drawn " + drawn + " without " + without + " state " + stateOf(context, blue);
	}

	/** The world left with the pair open and the same save opened again: no image in between, and the view is there again. */
	private void rejoinShowsTheView(ClientGameTestContext context, TestWorldSave save, Scene scene) {
		context.waitTicks(LEAVE_TICKS);
		int between = liveTargets(context);
		long errors = errorsLogged();
		try (TestSingleplayerContext world = save.open()) {
			settle(context, world);
			lookAt(context, world, scene, scene.blue());
			waitFrames(context, VIEW_FRAMES);
			PortalView.State state = stateOf(context, scene.blue());
			int[] centre = through(context, scene.blue(), "cases-rejoin");
			long logged = errorsLogged() - errors;
			check("rejoinShowsTheView", between == 0 && state == PortalView.State.LIVE && near(centre, scene.red()) && logged == 0,
					"images in between=" + between + ", then " + state + " centre=" + rgb(centre) + " wool=" + rgb(scene.red()) + " errors=" + logged);
		}
	}

	/** Two pictures with the view off and one with it on, compared outside the portal looked at (G2 of {@link PortalViewClientTest}). */
	private record Untouched(double view, double control) {
		boolean pass() {
			return view <= Math.max(MAX_DIFFERENT, control);
		}

		@Override
		public String toString() {
			return String.format(Locale.ROOT, "pixels changed outside the portal=%.5f, without the view=%.5f", view, control);
		}
	}

	private static Untouched untouched(ClientGameTestContext context, Portal portal, String shot) {
		context.runOnClient(client -> PortalView.setEnabled(false));
		BufferedImage off = still(context, shot + "-off");
		BufferedImage again = still(context, shot + "-control");
		context.runOnClient(client -> PortalView.setEnabled(true));
		BufferedImage on = still(context, shot + "-on");
		int[] rect = portalRectangle(context, portal, off.getWidth(), off.getHeight());
		return new Untouched(difference(off, on, rect), difference(off, again, rect));
	}

	private static BufferedImage still(ClientGameTestContext context, String shot) {
		waitFrames(context, VIEW_FRAMES);
		return read(context.takeScreenshot(TestScreenshotOptions.of(shot).withDeltaTicks(1.0F)));
	}

	/** Share of the pixels outside {@code rect} and its margin that differ. */
	private static double difference(BufferedImage a, BufferedImage b, int[] rect) {
		int outside = 0;
		int differ = 0;
		for (int y = 0; y < a.getHeight(); y++) {
			for (int x = 0; x < a.getWidth(); x++) {
				if (x >= rect[0] - MARGIN && x <= rect[2] + MARGIN && y >= rect[1] - MARGIN && y <= rect[3] + MARGIN) {
					continue;
				}
				outside++;
				int one = a.getRGB(x, y);
				int other = b.getRGB(x, y);
				if (Math.abs((one >> 16 & 0xFF) - (other >> 16 & 0xFF)) > PIXEL_GAP || Math.abs((one >> 8 & 0xFF) - (other >> 8 & 0xFF)) > PIXEL_GAP
						|| Math.abs((one & 0xFF) - (other & 0xFF)) > PIXEL_GAP) {
					differ++;
				}
			}
		}
		return outside == 0 ? 1.0 : (double) differ / outside;
	}

	/** The colour near the centre of a portal that looks at +z, a little beside the crosshair. */
	private static int[] through(ClientGameTestContext context, Portal portal, String shot) {
		return colourAt(context, read(context.takeScreenshot(shot)), portal.centre().add(0.15, -0.15, 0.0));
	}

	/** Waits until {@code count} more frames of the world were drawn for the player. */
	private static void waitFrames(ClientGameTestContext context, int count) {
		long until = frames + count;
		context.waitFor(client -> frames >= until, WAIT_TICKS);
	}

	private static Watch watchFrames(ClientGameTestContext context, int count) {
		Watch watching = new Watch();
		watch = watching;
		waitFrames(context, count);
		watch = null;
		return watching;
	}

	/** Waits until the running window of the view's counters ends. */
	private static PortalViewStats.Window nextWindow(ClientGameTestContext context) {
		PortalViewStats.Window running = context.computeOnClient(client -> PortalView.stats());
		context.waitFor(client -> PortalView.stats() != running, WAIT_TICKS);
		return context.computeOnClient(client -> PortalView.stats());
	}

	private static int liveTargets(ClientGameTestContext context) {
		return context.computeOnClient(client -> PortalView.liveTargets());
	}

	private static PortalView.State stateOf(ClientGameTestContext context, Portal portal) {
		return context.computeOnClient(client -> client.level.getBlockEntity(portal.lower()) instanceof PortalBlockEntity cell
				? PortalView.stateOf(cell) : PortalView.State.NONE);
	}

	/** The wool wall in front of the orange portal of the open scene. */
	private static void wool(TestSingleplayerContext world, String wool) {
		fill(world, SCENE.offset(10, 0, WOOL_Z), SCENE.offset(14, 2, WOOL_Z), wool);
	}

	private static void openPair(TestSingleplayerContext world) {
		open(world, BLUE_HIT, PortalColour.BLUE, Direction.SOUTH);
		open(world, ORANGE_HIT, PortalColour.ORANGE, Direction.SOUTH);
	}

	private static void closeOrange(TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> PortalNetwork.of(server.overworld()).closeColour(server.overworld(), KEY, PortalColour.ORANGE));
	}

	private static void closeAll(TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> KEYS.forEach(key -> PortalNetwork.of(server.overworld()).closeKey(server.overworld(), key)));
	}

	/** As {@link PortalViewClientTest#open}, for a pair of any channel. */
	private static Portal openFor(TestSingleplayerContext world, ChannelKey key, BlockPos hit, PortalColour colour, Direction face) {
		PortalNetwork.Opened opened = world.getServer().computeOnServer(server -> PortalNetwork.of(server.overworld())
				.open(server.overworld(), key, colour, hit, face, 0.0F)
				.orElseThrow(() -> new AssertionError("the " + colour + " portal of " + key + " did not open on " + hit)));
		BlockPos first = opened.first();
		BlockPos second = opened.second();
		return first.getY() <= second.getY() ? new Portal(first, second) : new Portal(second, first);
	}

	private static long errorsLogged() {
		try (Stream<String> lines = Files.lines(LOG, StandardCharsets.ISO_8859_1)) {
			return lines.filter(line -> line.contains(RENDER_THREAD_ERROR)).count();
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	private static String number(double value) {
		return Double.isNaN(value) ? "n/a" : String.format(Locale.ROOT, "%.1f", value);
	}

	private void report(String name, String value) {
		results.put(name, value);
		System.out.println("VIEW " + name + "=" + value);
	}

	private void check(String name, boolean pass, String detail) {
		report(name, pass ? "pass" : "fail");
		report(name + "_detail", detail);
	}

	/** As in the other classes: only a whole run leaves the file. */
	private static void deleteMeasurements() {
		try {
			Files.deleteIfExists(MEASUREMENTS);
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	private void writeMeasurements() {
		List<String> lines = new ArrayList<>();
		results.forEach((name, value) -> lines.add("VIEW " + name + "=" + value));
		try {
			Files.write(MEASUREMENTS, lines);
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}
}
