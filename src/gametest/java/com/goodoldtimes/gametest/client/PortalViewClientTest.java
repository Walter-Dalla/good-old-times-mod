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
 * Feasibility prototype of the portal view (portalgun-view, lane proto): a fixed scene with a blue
 * portal on one stone wall and an orange one on another, a wall of red wool in front of the orange
 * one, and the player in front of the blue one. Each check prints a {@code VIEW-PROTO} line.
 */
public class PortalViewClientTest implements FabricClientGameTest {
	/** The pair of the scene's portals. */
	private static final ChannelKey KEY = new ChannelKey(PortalChannel.SELF, "view");
	/** Each channel of two colours that count as the same, 0 to 255. */
	private static final int SAME_COLOUR = 40;
	/** Below the centre, past the crosshair (15 GUI pixels at scale 2). */
	private static final int BELOW_CROSSHAIR = 24;
	/** Blocks between the player and the blue portal. */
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

	/** The scene's places, worked out once the world is open. */
	private record Scene(int ground, BlockPos blueCell, BlockPos blueTop, BlockPos orangeCell) {
		/** The blue portal's centre: between its cells, on the wall's face. */
		double blueCentreY() {
			return (blueCell.getY() + blueTop.getY()) / 2.0 + 0.5;
		}
	}

	/** Every measured value, in the order measured, written as {@code VIEW-PROTO name=value}. */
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
		for (char capture : new char[] {'A', 'B'}) {
			measure(context, capture);
		}
		writeMeasurements();
		if (!passes('A') && !passes('B')) {
			throw new AssertionError("no capture met G1 to G4: " + results);
		}
	}

	/** Every check for one capture, in a world of its own: G4 ends by leaving it. */
	private void measure(ClientGameTestContext context, char capture) {
		boolean stable;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			Scene scene = build(context, world);
			int[] wool = woolColour(context, world, scene);
			lookAtBluePortal(context, world, scene);
			planeIsNotTheView(context, wool);
			context.waitTicks(VIGNETTE_TICKS);
			mainViewUntouched(context, scene, capture);
			viewShowsTheOtherSide(context, world, scene, wool, capture);
			if (!"pass".equals(results.get("g1_" + capture)) || !"pass".equals(results.get("g2_" + capture))) {
				context.runOnClient(client -> PortalView.setEnabled(false));
				return;
			}
			sectionsKept(context, capture);
			frameTime(context, capture, "g5_");
			farPortal(context, world, capture);
			stable = stableOverFrames(context, world, scene);
		}
		waitFrames(context, VIEW_FRAMES);
		int left = context.computeOnClient(client -> PortalView.liveTargets());
		report("g4_" + capture, stable && left == 0 ? "pass" : "fail");
		report("g4_" + capture + "_detail", "one target after " + STABLE_FRAMES + " frames: " + stable + ", targets after leaving the world: " + left);
		context.runOnClient(client -> PortalView.setEnabled(false));
	}

	private boolean passes(char capture) {
		for (int criterion = 1; criterion <= 4; criterion++) {
			if (!"pass".equals(results.get("g" + criterion + "_" + capture))) {
				return false;
			}
		}
		return true;
	}

	/** G3: the frame drawn for the player keeps as many terrain sections with the view on as with it off. */
	private void sectionsKept(ClientGameTestContext context, char capture) {
		int off = sections(context, false);
		int on = sections(context, true);
		report("g3_" + capture, off == on ? "pass" : "fail");
		report("g3_" + capture + "_detail", "off=" + off + " on=" + on);
	}

	/** Sections drawn by the main frame, after {@link #SECTION_FRAMES} frames with the view on or off. */
	private static int sections(ClientGameTestContext context, boolean view) {
		context.runOnClient(client -> PortalView.setEnabled(view));
		waitFrames(context, SECTION_FRAMES);
		return context.computeOnClient(client -> client.levelExtractor.countRenderedSections());
	}

	/** G5, only measured: mean frame time with the view off and on, and their ratio. */
	private void frameTime(ClientGameTestContext context, char capture, String prefix) {
		double off = meanFrame(context, false);
		double on = meanFrame(context, true);
		// The view-off time is measured beside each capture; the plain name is the one beside capture A.
		report(capture == 'A' ? prefix + "off_ms" : prefix + "off_beside_" + capture + "_ms", millis(off));
		report(prefix + capture + "_ms", millis(on));
		report(prefix + capture + "_ratio", String.format(Locale.ROOT, "%.2f", on / off));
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
	private void farPortal(ClientGameTestContext context, TestSingleplayerContext world, char capture) {
		world.getServer().runCommand(fill(58, GROUND, 0, 62, GROUND + 2, 0, "stone"));
		world.getServer().runCommand(fill(58, GROUND, 3, 62, GROUND + 2, 3, "red_wool"));
		world.getServer().computeOnServer(server -> open(server.overworld(), PortalColour.ORANGE, FAR_ORANGE_HIT));
		settle(context, world);
		int off = sections(context, false);
		int[] plane = centreSample(context.takeScreenshot("far-off-" + capture));
		int on = sections(context, true);
		int[] seen = centreSample(context.takeScreenshot("far-on-" + capture));
		report("far_" + capture + "_detail", "sections off=" + off + " on=" + on + " plane=" + rgb(plane) + " view=" + rgb(seen));
		frameTime(context, capture, "far_");
		// For the eye: without the wool, a lapis block at the bottom left and a gold one at the bottom right.
		world.getServer().runCommand(fill(58, GROUND, 3, 62, GROUND + 2, 3, "air"));
		world.getServer().runCommand(fill(61, GROUND, 6, 61, GROUND, 6, "lapis_block"));
		world.getServer().runCommand(fill(59, GROUND, 6, 59, GROUND, 6, "gold_block"));
		settle(context, world);
		waitFrames(context, VIEW_FRAMES);
		context.takeScreenshot("far-sides-" + capture);
		world.getServer().computeOnServer(server -> open(server.overworld(), PortalColour.ORANGE, ORANGE_HIT));
		settle(context, world);
	}

	/** G4, inside the world: many frames with the view on while the player turns; whether one target is alive. */
	private static boolean stableOverFrames(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		context.runOnClient(client -> PortalView.setEnabled(true));
		long until = context.computeOnClient(client -> PortalView.frames()) + STABLE_FRAMES;
		for (int turn = 0; context.computeOnClient(client -> PortalView.frames()) < until; turn++) {
			world.getServer().runCommand(String.format(Locale.ROOT, "tp @a %.2f %d %.2f %d 0", scene.blueCell().getX() + 0.5, scene.ground(),
					(double) scene.blueCell().getZ() + PLAYER_DISTANCE, turn % 8 * 45 - 180));
			context.waitTicks(3);
		}
		return context.computeOnClient(client -> PortalView.liveTargets()) == 1;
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

	/** The values as {@code VIEW-PROTO name=value} lines. */
	private void writeMeasurements() {
		List<String> lines = new ArrayList<>();
		results.forEach((name, value) -> lines.add("VIEW-PROTO " + name + "=" + value));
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
	private void viewShowsTheOtherSide(ClientGameTestContext context, TestSingleplayerContext world, Scene scene, int[] wool, char capture) {
		context.runOnClient(client -> {
			PortalView.setCapture(capture);
			PortalView.setEnabled(true);
		});
		waitFrames(context, VIEW_FRAMES);
		int[] seen = centreSample(context.takeScreenshot("g1-view-" + capture));
		world.getServer().runOnServer(server -> PortalNetwork.of(server.overworld()).closeColour(server.overworld(), KEY, PortalColour.ORANGE));
		settle(context, world);
		waitFrames(context, VIEW_FRAMES);
		int[] closed = centreSample(context.takeScreenshot("g1-closed-" + capture));
		world.getServer().computeOnServer(server -> open(server.overworld(), PortalColour.ORANGE, ORANGE_HIT));
		settle(context, world);
		boolean pass = near(seen, wool) && !near(closed, wool);
		report("g1_" + capture, pass ? "pass" : "fail");
		report("g1_" + capture + "_detail", "view=" + rgb(seen) + " closed=" + rgb(closed) + " wool=" + rgb(wool));
	}

	/**
	 * G2: the frame drawn for the player is the same with the view on and off, outside the blue
	 * portal's screen rectangle and an 8-pixel margin: at most 0.5% of those pixels differ by more than 16
	 * in a channel, and the bottom 40 rows (hotbar) are identical. Two screenshots with the view off
	 * are compared the same way, as a control.
	 */
	private void mainViewUntouched(ClientGameTestContext context, Scene scene, char capture) {
		context.runOnClient(client -> PortalView.setEnabled(false));
		waitFrames(context, VIEW_FRAMES);
		BufferedImage off = read(context.takeScreenshot(TestScreenshotOptions.of("g2-off-" + capture).withDeltaTicks(1.0F)));
		waitFrames(context, VIEW_FRAMES);
		BufferedImage offAgain = read(context.takeScreenshot(TestScreenshotOptions.of("g2-control-" + capture).withDeltaTicks(1.0F)));
		context.runOnClient(client -> {
			PortalView.setCapture(capture);
			PortalView.setEnabled(true);
		});
		waitFrames(context, VIEW_FRAMES);
		BufferedImage on = read(context.takeScreenshot(TestScreenshotOptions.of("g2-on-" + capture).withDeltaTicks(1.0F)));
		int[] rect = portalRectangle(context, scene, off.getWidth(), off.getHeight());
		Difference control = compare(off, offAgain, rect);
		Difference view = compare(off, on, rect);
		boolean pass = view.fraction() <= MAX_DIFFERENT && view.hotbarSame();
		report("g2_" + capture, pass ? "pass" : "fail");
		report("g2_" + capture + "_diff", view.toString());
		report("g2_" + capture + "_control", control.toString());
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
		double z = scene.blueCell().getZ() + 0.005;
		double x0 = scene.blueCell().getX();
		double y0 = scene.blueCell().getY();
		Vec3[] corners = {new Vec3(x0, y0, z), new Vec3(x0 + 1, y0, z), new Vec3(x0, y0 + 2, z), new Vec3(x0 + 1, y0 + 2, z)};
		int[] rect = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
		for (Vec3 corner : corners) {
			Vec3 ndc = context.computeOnClient(client -> client.gameRenderer.projectPointToScreen(corner));
			int px = (int) Math.round((ndc.x + 1.0) / 2.0 * width);
			int py = (int) Math.round((1.0 - ndc.y) / 2.0 * height);
			rect[0] = Math.min(rect[0], px);
			rect[1] = Math.min(rect[1], py);
			rect[2] = Math.max(rect[2], px);
			rect[3] = Math.max(rect[3], py);
		}
		return rect;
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
		System.out.println("VIEW-PROTO " + name + "=" + value);
	}

	/**
	 * Fixed noon, clear weather, no mobs; two stone walls 3 high and 5 wide, 12 blocks apart and both
	 * facing +z; red wool 3 blocks in front of the second; a blue portal on the first and an orange one
	 * on the second.
	 */
	private static Scene build(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("time set noon");
		world.getServer().runCommand("weather clear");
		world.getServer().runCommand("gamerule advance_time false");
		world.getServer().runCommand("gamerule advance_weather false");
		world.getServer().runCommand("gamerule spawn_mobs false");
		// The flat world's ground is below y 0, where no portal opens (PlacementRule.attempts): a stone floor above it.
		int ground = GROUND;
		world.getServer().runCommand(fill(-8, ground - 1, -6, 20, ground - 1, 10, "stone"));
		world.getServer().runCommand(fill(-2, ground, 0, 2, ground + 2, 0, "stone"));
		world.getServer().runCommand(fill(10, ground, 0, 14, ground + 2, 0, "stone"));
		world.getServer().runCommand(fill(10, ground, 3, 14, ground + 2, 3, "red_wool"));
		BlockPos[] blue = world.getServer().computeOnServer(server -> open(server.overworld(), PortalColour.BLUE, new BlockPos(0, ground + 1, 0)));
		BlockPos[] orange = world.getServer().computeOnServer(server -> open(server.overworld(), PortalColour.ORANGE, ORANGE_HIT));
		context.waitTicks(5);
		return new Scene(ground, blue[0], blue[1], orange[0]);
	}

	private static String fill(int x0, int y0, int z0, int x1, int y1, int z1, String block) {
		return "fill " + x0 + " " + y0 + " " + z0 + " " + x1 + " " + y1 + " " + z1 + " minecraft:" + block;
	}

	/** Opens a portal on the south face of {@code hit}; its lower cell first, then the upper one. */
	private static BlockPos[] open(ServerLevel level, PortalColour colour, BlockPos hit) {
		PortalNetwork.Opened opened = PortalNetwork.of(level).open(level, KEY, colour, hit, Direction.SOUTH, 0.0F)
				.orElseThrow(() -> new AssertionError("the " + colour + " portal did not open on " + hit));
		BlockPos first = opened.first();
		BlockPos second = opened.second();
		return first.getY() <= second.getY() ? new BlockPos[] {first, second} : new BlockPos[] {second, first};
	}

	/** The colour of the red wool seen straight on from one block away, at the point the checks read. */
	private static int[] woolColour(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		world.getServer().runCommand(String.format(Locale.ROOT, "tp @a %.2f %d %.2f 0 0", 12.5, scene.ground(), 2.0));
		settle(context, world);
		Path shot = context.takeScreenshot("scene-wool");
		return centreSample(shot);
	}

	/** The player 3 blocks in front of the blue portal, looking at its centre. */
	private static void lookAtBluePortal(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
		double x = scene.blueCell().getX() + 0.5;
		double z = scene.blueCell().getZ() + PLAYER_DISTANCE;
		double rise = scene.blueCentreY() - (scene.ground() + EYE_HEIGHT);
		float pitch = (float) -Math.toDegrees(Math.atan2(rise, z - scene.blueCell().getZ()));
		world.getServer().runCommand(String.format(Locale.ROOT, "tp @a %.2f %d %.2f 180 %.2f", x, scene.ground(), z, pitch));
		settle(context, world);
	}

	/** Today's plane: the blue portal's centre shows the animated plane, not the wool behind the orange portal. */
	private static void planeIsNotTheView(ClientGameTestContext context, int[] wool) {
		int[] centre = centreSample(context.takeScreenshot("scene-plane"));
		boolean red = near(centre, wool);
		System.out.println("VIEW-PROTO plane=" + (red ? "fail" : "pass") + " centre=" + rgb(centre) + " wool=" + rgb(wool));
		if (red) {
			throw new AssertionError("the blue portal shows the wool before any view: " + rgb(centre));
		}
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
