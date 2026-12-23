package com.goodoldtimes.gametest.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.imageio.ImageIO;

import com.goodoldtimes.client.portalgun.PortalView;
import com.goodoldtimes.portalgun.PortalNetwork;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.mojang.blaze3d.systems.RenderSystem;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * The view through linked portals on a real client: a blue portal on one stone wall and an orange one on
 * another, 12 blocks apart; six blocks in front of the blue one a wall of lime wool and in front of the
 * orange one a wall of red wool. Each measured value is a {@code VIEW} line; a check that fails says
 * {@code fail} and, once all have run, fails the run.
 */
public class PortalViewClientTest implements FabricClientGameTest {
	/** The pair of the scene's portals. */
	private static final ChannelKey KEY = new ChannelKey(PortalChannel.SELF, "view");
	/** Each channel of two colours that count as the same, 0 to 255. */
	private static final int SAME_COLOUR = 40;
	/** Below the centre, past the crosshair (15 GUI pixels at scale 2). */
	private static final int BELOW_CROSSHAIR = 24;
	/** Blocks between the player and the portal looked at. */
	private static final int PLAYER_DISTANCE = 3;
	private static final double EYE_HEIGHT = 1.62;
	/** The first air above the scene's floor. */
	private static final int GROUND = 64;
	/** The block of the second wall the orange portal is opened on. */
	private static final BlockPos ORANGE_HIT = new BlockPos(12, GROUND + 1, 0);
	/** The block of the third wall, 60 blocks from the player, the orange portal is opened on. */
	private static final BlockPos FAR_ORANGE_HIT = new BlockPos(60, GROUND + 1, 0);
	/** Frames of G3 (each side), G4 and G5 (each side). */
	private static final int SECTION_FRAMES = 200;
	private static final int STABLE_FRAMES = 2000;
	private static final int TIMED_FRAMES = 600;
	/** The option's value for no frame limit. */
	private static final int UNLIMITED_FRAMES = 260;
	/** Frames drawn with the view on before a check reads the screen. */
	private static final int VIEW_FRAMES = 40;
	/** The longest wait for a number of frames, in ticks. */
	private static final int FRAME_WAIT_TICKS = 1200;
	/** Ticks until the vignette, which moves 1% of the way per tick after a change of place, stands still. */
	private static final int VIGNETTE_TICKS = 800;
	/** G2: margin around the portal's rectangle, rows of the hotbar, gap per channel, share of differing pixels. */
	private static final int MARGIN = 8;
	private static final int HOTBAR_ROWS = 40;
	private static final int PIXEL_GAP = 16;
	private static final double MAX_DIFFERENT = 0.005;

	/** In the client's run directory, build/run/clientGameTest. */
	private static final Path MEASUREMENTS = Path.of("portal-view-measurements.txt");

	/** Where the wool walls stand, in front of the portals' walls at z 0. */
	private static final int WOOL_Z = 6;
	/** Between the two portals, 10 blocks back: both are on screen, and neither wool wall is in the way. */
	private static final Vec3 BETWEEN = new Vec3(6.5, GROUND, 10.5);

	/** The two cells of an open portal on a wall that faces +z. */
	private record Portal(BlockPos lower, BlockPos upper) {
		/** Between the cells, on the wall's face. */
		Vec3 centre() {
			return new Vec3(lower.getX() + 0.5, (lower.getY() + upper.getY()) / 2.0 + 0.5, lower.getZ() + 0.005);
		}
	}

	/** The scene's places, worked out once the world is open, and the two wools as they look. */
	private record Scene(int ground, Portal blue, Portal orange, int[] red, int[] lime) {
	}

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
			Scene scene = build(context, world);
			lookAt(context, world, scene, scene.blue());
			planeIsNotTheView(context, scene);
			context.waitTicks(VIGNETTE_TICKS);
			mainViewUntouched(context, scene);
			viewShowsTheOtherSide(context, world, scene);
			bothPortalsShow(context, world, scene);
			lookAt(context, world, scene, scene.blue());
			sectionsKept(context);
			frameTime(context, "g5_");
			farPortal(context, world);
			stable = stableOverFrames(context, world, scene);
		}
		waitFrames(context, VIEW_FRAMES);
		int left = context.computeOnClient(client -> PortalView.liveTargets());
		check("g4", stable && left == 0, "two images after " + STABLE_FRAMES + " frames: " + stable + ", images after leaving the world: " + left);
		context.runOnClient(client -> PortalView.setEnabled(false));
	}

	/** G3: the frame drawn for the player keeps as many terrain sections with the view on as with it off. */
	private void sectionsKept(ClientGameTestContext context) {
		int off = sections(context, false);
		int on = sections(context, true);
		check("g3", off == on, "off=" + off + " on=" + on);
	}

	/**
	 * Each portal shows its own other side at the same time: the blue one the red wool, the orange one the
	 * lime wool, seen from between them and then from right in front of each.
	 */
	private void bothPortalsShow(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		context.runOnClient(client -> PortalView.setEnabled(false));
		standAt(context, world, BETWEEN, 180.0F, 0.0F);
		context.runOnClient(client -> PortalView.setEnabled(true));
		waitFrames(context, VIEW_FRAMES);
		BufferedImage both = read(context.takeScreenshot("both-portals"));
		int[] blue = colourAt(context, both, scene.blue().centre());
		int[] orange = colourAt(context, both, scene.orange().centre());
		lookAt(context, world, scene, scene.blue());
		waitFrames(context, VIEW_FRAMES);
		int[] blueNear = centreSample(context.takeScreenshot("both-blue"));
		lookAt(context, world, scene, scene.orange());
		waitFrames(context, VIEW_FRAMES);
		int[] orangeNear = centreSample(context.takeScreenshot("both-orange"));
		check("bothPortalsShow", near(blue, scene.red()) && near(orange, scene.lime()) && near(blueNear, scene.red()) && near(orangeNear, scene.lime()),
				"blue=" + rgb(blue) + " orange=" + rgb(orange) + " blueNear=" + rgb(blueNear) + " orangeNear=" + rgb(orangeNear)
						+ " red=" + rgb(scene.red()) + " lime=" + rgb(scene.lime()));
	}

	/** Sections drawn by the main frame, after {@link #SECTION_FRAMES} frames with the view on or off. */
	private static int sections(ClientGameTestContext context, boolean view) {
		context.runOnClient(client -> PortalView.setEnabled(view));
		waitFrames(context, SECTION_FRAMES);
		return context.computeOnClient(client -> client.levelExtractor.countRenderedSections());
	}

	/** G5, only measured: mean frame time with the view off and on, and their ratio. */
	private void frameTime(ClientGameTestContext context, String prefix) {
		double off = meanFrame(context, false);
		double on = meanFrame(context, true);
		report(prefix + "off_ms", millis(off));
		report(prefix + "on_ms", millis(on));
		report(prefix + "ratio", String.format(Locale.ROOT, "%.2f", on / off));
	}

	private static double meanFrame(ClientGameTestContext context, boolean view) {
		context.runOnClient(client -> PortalView.setEnabled(view));
		waitFrames(context, VIEW_FRAMES);
		context.runOnClient(client -> PortalView.resetFrameClock());
		waitFrames(context, TIMED_FRAMES);
		return context.computeOnClient(client -> PortalView.meanFrameMillis());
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
	private void farPortal(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand(fill(58, GROUND, 0, 62, GROUND + 2, 0, "stone"));
		world.getServer().runCommand(fill(58, GROUND, 3, 62, GROUND + 2, 3, "red_wool"));
		world.getServer().computeOnServer(server -> open(server.overworld(), PortalColour.ORANGE, FAR_ORANGE_HIT));
		settle(context, world);
		int off = sections(context, false);
		int[] plane = centreSample(context.takeScreenshot("far-off"));
		int on = sections(context, true);
		int[] seen = centreSample(context.takeScreenshot("far-on"));
		report("far_detail", "sections off=" + off + " on=" + on + " plane=" + rgb(plane) + " view=" + rgb(seen));
		frameTime(context, "far_");
		// For the eye: without the wool, a lapis block at the bottom left and a gold one at the bottom right.
		world.getServer().runCommand(fill(58, GROUND, 3, 62, GROUND + 2, 3, "air"));
		world.getServer().runCommand(fill(61, GROUND, 6, 61, GROUND, 6, "lapis_block"));
		world.getServer().runCommand(fill(59, GROUND, 6, 59, GROUND, 6, "gold_block"));
		settle(context, world);
		waitFrames(context, VIEW_FRAMES);
		context.takeScreenshot("far-sides");
		world.getServer().computeOnServer(server -> open(server.overworld(), PortalColour.ORANGE, ORANGE_HIT));
		settle(context, world);
	}

	/** G4, inside the world: many frames with the view on while the player turns; whether the pair's two images are alive. */
	private static boolean stableOverFrames(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		context.runOnClient(client -> PortalView.setEnabled(true));
		long until = context.computeOnClient(client -> PortalView.frames()) + STABLE_FRAMES;
		for (int turn = 0; context.computeOnClient(client -> PortalView.frames()) < until; turn++) {
			world.getServer().runCommand(String.format(Locale.ROOT, "tp @a %.2f %d %.2f %d 0", scene.blue().centre().x, scene.ground(),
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
		world.getServer().computeOnServer(server -> open(server.overworld(), PortalColour.ORANGE, ORANGE_HIT));
		settle(context, world);
		check("g1", near(seen, scene.red()) && !near(closed, scene.red()),
				"view=" + rgb(seen) + " closed=" + rgb(closed) + " wool=" + rgb(scene.red()));
	}

	/**
	 * G2: the frame drawn for the player is the same with the view on and off, outside the blue
	 * portal's screen rectangle and an 8-pixel margin: at most 0.5% of those pixels differ by more than 16
	 * in a channel, and the bottom 40 rows (hotbar) are identical. Two screenshots with the view off
	 * are compared the same way, as a control.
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
		int[] rect = portalRectangle(context, scene, off.getWidth(), off.getHeight());
		Difference control = compare(off, offAgain, rect);
		Difference view = compare(off, on, rect);
		check("g2", view.fraction() <= MAX_DIFFERENT && view.hotbarSame(), "view=" + view + " control=" + control);
		context.runOnClient(client -> PortalView.setEnabled(false));
	}

	/** What two screenshots differ by outside the portal's rectangle: share of pixels, and the hotbar rows. */
	private record Difference(double fraction, boolean hotbarSame) {
		@Override
		public String toString() {
			return String.format(Locale.ROOT, "%.5f hotbar=%s", fraction, hotbarSame ? "same" : "different");
		}
	}

	private static Difference compare(BufferedImage off, BufferedImage on, int[] rect) {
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
				if (channelGap(off.getRGB(x, y), on.getRGB(x, y)) > PIXEL_GAP) {
					differ++;
				}
			}
		}
		return new Difference(outside == 0 ? 1.0 : (double) differ / outside, hotbarSame);
	}

	/** The blue portal's rectangle on the screen, {x0, y0, x1, y1} in pixels of a {@code width} x {@code height} image. */
	private static int[] portalRectangle(ClientGameTestContext context, Scene scene, int width, int height) {
		Vec3 centre = scene.blue().centre();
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
	private static int[] pixel(ClientGameTestContext context, Vec3 place, int width, int height) {
		Vec3 ndc = context.computeOnClient(client -> client.gameRenderer.projectPointToScreen(place));
		return new int[] {(int) Math.round((ndc.x + 1.0) / 2.0 * width), (int) Math.round((1.0 - ndc.y) / 2.0 * height)};
	}

	/** The colour of a place of the world on a screenshot just taken. */
	private static int[] colourAt(ClientGameTestContext context, BufferedImage image, Vec3 place) {
		int[] at = pixel(context, place, image.getWidth(), image.getHeight());
		return sample(image, at[0], at[1]);
	}

	private static int channelGap(int a, int b) {
		int gap = 0;
		for (int shift = 0; shift <= 16; shift += 8) {
			gap = Math.max(gap, Math.abs((a >> shift & 0xFF) - (b >> shift & 0xFF)));
		}
		return gap;
	}

	/** Waits until {@code count} more frames were drawn. */
	private static void waitFrames(ClientGameTestContext context, int count) {
		long until = context.computeOnClient(client -> PortalView.frames()) + count;
		context.waitFor(client -> PortalView.frames() >= until, FRAME_WAIT_TICKS);
	}

	private void report(String name, String value) {
		results.put(name, value);
		System.out.println("VIEW " + name + "=" + value);
	}

	private void check(String name, boolean pass, String detail) {
		report(name, pass ? "pass" : "fail");
		report(name + "_detail", detail);
	}

	/** Fixed noon, clear weather, no mobs; then the two walls, the two wool walls and the two portals. */
	private static Scene build(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("time set noon");
		world.getServer().runCommand("weather clear");
		world.getServer().runCommand("gamerule advance_time false");
		world.getServer().runCommand("gamerule advance_weather false");
		world.getServer().runCommand("gamerule spawn_mobs false");
		// The scene stands on its own stone floor, above the flat world's ground.
		int ground = GROUND;
		world.getServer().runCommand(fill(-8, ground - 1, -6, 20, ground - 1, 14, "stone"));
		world.getServer().runCommand(fill(-2, ground, 0, 2, ground + 2, 0, "stone"));
		world.getServer().runCommand(fill(10, ground, 0, 14, ground + 2, 0, "stone"));
		world.getServer().runCommand(fill(-2, ground, WOOL_Z, 2, ground + 2, WOOL_Z, "lime_wool"));
		world.getServer().runCommand(fill(10, ground, WOOL_Z, 14, ground + 2, WOOL_Z, "red_wool"));
		Portal blue = world.getServer().computeOnServer(server -> open(server.overworld(), PortalColour.BLUE, new BlockPos(0, ground + 1, 0)));
		Portal orange = world.getServer().computeOnServer(server -> open(server.overworld(), PortalColour.ORANGE, ORANGE_HIT));
		context.waitTicks(5);
		return new Scene(ground, blue, orange, woolColour(context, world, 12.5, ground, "scene-red"), woolColour(context, world, 0.5, ground, "scene-lime"));
	}

	private static String fill(int x0, int y0, int z0, int x1, int y1, int z1, String block) {
		return "fill " + x0 + " " + y0 + " " + z0 + " " + x1 + " " + y1 + " " + z1 + " minecraft:" + block;
	}

	/** Opens a portal on the south face of {@code hit}. */
	private static Portal open(ServerLevel level, PortalColour colour, BlockPos hit) {
		PortalNetwork.Opened opened = PortalNetwork.of(level).open(level, KEY, colour, hit, Direction.SOUTH, 0.0F)
				.orElseThrow(() -> new AssertionError("the " + colour + " portal did not open on " + hit));
		BlockPos first = opened.first();
		BlockPos second = opened.second();
		return first.getY() <= second.getY() ? new Portal(first, second) : new Portal(second, first);
	}

	/** The colour of a wool wall seen straight on from one block away, at the point the checks read. */
	private static int[] woolColour(ClientGameTestContext context, TestSingleplayerContext world, double x, int ground, String shot) {
		standAt(context, world, new Vec3(x, ground, WOOL_Z - 1), 0.0F, 0.0F);
		return centreSample(context.takeScreenshot(shot));
	}

	/** The player 3 blocks in front of {@code portal}, looking at its centre. */
	private static void lookAt(ClientGameTestContext context, TestSingleplayerContext world, Scene scene, Portal portal) {
		Vec3 centre = portal.centre();
		double rise = centre.y - (scene.ground() + EYE_HEIGHT);
		float pitch = (float) -Math.toDegrees(Math.atan2(rise, PLAYER_DISTANCE));
		standAt(context, world, new Vec3(centre.x, scene.ground(), portal.lower().getZ() + PLAYER_DISTANCE), 180.0F, pitch);
	}

	private static void standAt(ClientGameTestContext context, TestSingleplayerContext world, Vec3 feet, float yaw, float pitch) {
		world.getServer().runCommand(String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f %.2f %.2f", feet.x, feet.y, feet.z, yaw, pitch));
		settle(context, world);
	}

	/** Today's plane: the blue portal's centre shows the animated plane, not the wool behind the orange portal. */
	private void planeIsNotTheView(ClientGameTestContext context, Scene scene) {
		int[] centre = centreSample(context.takeScreenshot("scene-plane"));
		check("plane", !near(centre, scene.red()), "centre=" + rgb(centre) + " wool=" + rgb(scene.red()));
	}

	/** Waits until the chunks around the player are lit and drawn, then a few ticks for the block entities. */
	private static void settle(ClientGameTestContext context, TestSingleplayerContext world) {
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
