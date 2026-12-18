package com.goodoldtimes.gametest.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Locale;

import javax.imageio.ImageIO;

import com.goodoldtimes.portalgun.PortalNetwork;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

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

	/** The scene's places, worked out once the world is open. */
	private record Scene(int ground, BlockPos blueCell, BlockPos blueTop, BlockPos orangeCell) {
		/** The blue portal's centre: between its cells, on the wall's face. */
		double blueCentreY() {
			return (blueCell.getY() + blueTop.getY()) / 2.0 + 0.5;
		}
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			Scene scene = build(context, world);
			int[] wool = woolColour(context, world, scene);
			lookAtBluePortal(context, world, scene);
			planeIsNotTheView(context, wool);
		}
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
		BlockPos[] orange = world.getServer().computeOnServer(server -> open(server.overworld(), PortalColour.ORANGE, new BlockPos(12, ground + 1, 0)));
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
