package com.goodoldtimes.gametest.client;

import static com.goodoldtimes.gametest.client.PortalViewClientTest.bunker;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.build;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.colourAt;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.fill;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.floor;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.load;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.near;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.open;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.read;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.rgb;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.sample;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.settle;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.standAt;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.waitFrames;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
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
import com.goodoldtimes.portalgun.PortalBlockEntity;
import com.goodoldtimes.portalgun.PortalNetwork;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Which portals are redrawn, and what an image shows of a place closed off from the player. It builds with
 * the scenes of {@link PortalViewClientTest}, which runs first in the same client and counts the frames
 * {@code waitFrames} waits for. Same report: a {@code VIEW} line per value, and a failed check fails the run.
 */
public class PortalViewCostClientTest implements FabricClientGameTest {
	private static final Path MEASUREMENTS = Path.of("portal-view-cost.txt");
	/** In the client's run directory, build/run/clientGameTest. */
	private static final Path LOG = Path.of("logs", "latest.log");
	private static final String RENDER_THREAD_ERROR = "[Render thread/ERROR]";
	/** The option's value for no frame limit. */
	private static final int UNLIMITED_FRAMES = 260;
	/** Frames until every portal on screen has its image. */
	private static final int VIEW_FRAMES = 40;
	/** Frames in which a portal the player cannot see must not be redrawn. */
	private static final int HIDDEN_FRAMES = 100;
	private static final int TURN_FRAMES = 400;
	private static final int ROOM_FRAMES = 200;
	private static final int CHANGE_FRAMES = 100;
	/** Of the long run in the bunker scene, waited for in parts: each wait has a limit of ticks. */
	private static final int LONG_RUN_PARTS = 10;
	private static final int LONG_RUN_PART_FRAMES = 200;
	/** The longest wait for a ten-second window of the counters to end, in ticks. */
	private static final int WINDOW_WAIT_TICKS = 6000;
	/** Below the centre, past the crosshair. */
	private static final int BELOW_CROSSHAIR = 24;

	/** The first scene stands on the floor that {@link PortalViewClientTest#floor} lays, its portals' walls at z 0. */
	private static final BlockPos SCENE = new BlockPos(0, 64, 0);
	/** Two blocks in front of the blue portal, in its section. */
	private static final Vec3 IN_FRONT = new Vec3(0.5, 64.0, 3.0);
	/** Behind the blue portal's wall, which is one block thick. */
	private static final Vec3 BEHIND_THE_WALL = new Vec3(0.5, 64.0, -2.5);
	private static final Vec3 BEFORE_ALL_FOUR = new Vec3(6.5, 64.0, 10.5);
	/** The second pair, on a wall between the first two. */
	private static final ChannelKey SECOND_KEY = ChannelKey.of(PortalChannel.COOP_A, "");

	/**
	 * The scene at the grid's edge, with a render distance of 4 chunks: the exit in the section x 80..95, which the
	 * grid holds while the player is at x 16 or more and not one step to the west.
	 */
	private static final int EDGE_RENDER_DISTANCE = 4;
	private static final Vec3 INSIDE_THE_EDGE = new Vec3(16.3, 64.0, 68.5);
	private static final Vec3 OUTSIDE_THE_EDGE = new Vec3(15.7, 64.0, 68.5);
	private static final BlockPos EDGE_EXIT = new BlockPos(86, 65, 65);
	/** Each stay at one side, shorter than the frames an image is kept for; and the stays, ten at each side. */
	private static final int STAY_FRAMES = 10;
	private static final int STAYS = 20;
	private static final int AWAY_FRAMES = 60;

	/** The bunker's middle cube, as {@link PortalViewClientTest#bunker} builds it; the room and its wool wall are in it. */
	private static final BlockPos BUNKER = new BlockPos(32, 64, -96);
	/** Three blocks in front of the blue portal, outside. */
	private static final Vec3 BEFORE_THE_BUNKER = new Vec3(17.5, 64.0, -77.0);
	/** Beside it, on the same floor, with all the cubes to the north-east. */
	private static final Vec3 AROUND_THE_BUNKER = new Vec3(9.5, 64.0, -72.5);
	private static final int LIGHT_TICKS = 40;
	/** In the room, one and a half blocks from the wool. */
	private static final Vec3 IN_THE_ROOM = new Vec3(40.5, 70.0, -89.5);

	/** What the client drew, frame by frame; written on the render thread. */
	private static final class Watch {
		private int frames;
		private int captures;
		private int sinceFrame;
		/** The most captures between two of the player's frames. */
		private int most;
		/** Captures by the block their camera was in, which tells the exits apart. */
		private final Map<BlockPos, Integer> exits = new HashMap<>();

		private void drawn(Minecraft client) {
			if (PortalView.capturing()) {
				captures++;
				sinceFrame++;
				most = Math.max(most, sinceFrame);
				exits.merge(BlockPos.containing(client.gameRenderer.mainCamera().position()), 1, Integer::sum);
			} else {
				frames++;
				sinceFrame = 0;
			}
		}
	}

	/** Moves the player over the grid's edge every {@link #STAY_FRAMES} frames, and reads the portal in each. */
	private static final class EdgeWalk {
		private final Portal portal;
		private int frames;
		private int inside;
		private int outside;
		private int notLive;

		private EdgeWalk(Portal portal) {
			this.portal = portal;
		}

		private boolean done() {
			return frames >= STAY_FRAMES * STAYS;
		}

		private void drawn(Minecraft client) {
			if (PortalView.capturing() || done()) {
				return;
			}
			frames++;
			if (client.levelRenderer.viewArea().getRenderSectionAt(EDGE_EXIT) == null) {
				outside++;
			} else {
				inside++;
			}
			if (stateOf(client, portal.lower()) != PortalView.State.LIVE) {
				notLive++;
			}
			if (frames % STAY_FRAMES == 0) {
				Vec3 feet = frames / STAY_FRAMES % 2 == 1 ? OUTSIDE_THE_EDGE : INSIDE_THE_EDGE;
				client.player.snapTo(feet.x, feet.y, feet.z, 180.0F, 0.0F);
				client.player.setOldPosAndRot();
			}
		}
	}

	private static volatile @Nullable Watch watch;
	private static volatile @Nullable EdgeWalk walk;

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
			LevelRenderEvents.END_MAIN.register(drawn -> worldDrawn(client));
		});
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			floor(world);
			build(context, world, SCENE);
			portalBehindThePlayerIsNotRedrawn(context, world);
			portalSeenFromBehindIsNotRedrawn(context, world);
			noPortalStarves(context, world);
			int distance = context.computeOnClient(client -> client.options.renderDistance().get());
			setRenderDistance(context, EDGE_RENDER_DISTANCE);
			gridEdgeKeepsTheImage(context, world);
			closedRoom(context, world);
			setRenderDistance(context, distance);
		}
		context.runOnClient(client -> PortalView.setEnabled(false));
		writeMeasurements();
		if (results.containsValue("fail")) {
			throw new AssertionError("checks failed: " + results);
		}
	}

	private static void worldDrawn(Minecraft client) {
		Watch watching = watch;
		if (watching != null) {
			watching.drawn(client);
		}
		EdgeWalk walking = walk;
		if (walking != null) {
			walking.drawn(client);
		}
	}

	/**
	 * With the player's back to a portal in the player's own section, the portal is not redrawn. Fails when every
	 * portal of a visible section counts as seen.
	 */
	private void portalBehindThePlayerIsNotRedrawn(ClientGameTestContext context, TestSingleplayerContext world) {
		standAt(context, world, IN_FRONT, 180.0F, 0.0F);
		int facing = watchFrames(context, VIEW_FRAMES).captures;
		standAt(context, world, IN_FRONT, 0.0F, 0.0F);
		waitFrames(context, VIEW_FRAMES);
		Watch hidden = watchFrames(context, HIDDEN_FRAMES);
		// The window that is running still counts the frames of before the turn; the one after it does not.
		nextWindow(context);
		PortalViewStats.Window window = nextWindow(context);
		check("portalBehindThePlayerIsNotRedrawn", facing > 0 && hidden.captures == 0 && window.captures() == 0 && window.onScreen() == 0,
				"captures facing it=" + facing + ", with the back turned=" + hidden.captures + " in " + hidden.frames + " frames; window: " + window);
	}

	/** A portal on a one-block wall is not redrawn for a player looking at it from the wall's other side. Fails without the test of the side. */
	private void portalSeenFromBehindIsNotRedrawn(ClientGameTestContext context, TestSingleplayerContext world) {
		standAt(context, world, BEHIND_THE_WALL, 0.0F, 0.0F);
		waitFrames(context, VIEW_FRAMES);
		Watch hidden = watchFrames(context, HIDDEN_FRAMES);
		context.takeScreenshot("cost-behind-the-wall");
		check("portalSeenFromBehindIsNotRedrawn", hidden.captures == 0, "captures=" + hidden.captures + " in " + hidden.frames + " frames");
	}

	/** Four portals on screen: each is redrawn, and no frame redraws two. Fails when the turn sticks to some of them. */
	private void noPortalStarves(ClientGameTestContext context, TestSingleplayerContext world) {
		fill(world, SCENE.offset(3, 0, 0), SCENE.offset(9, 2, 0), "stone");
		openSecond(world, SCENE.offset(4, 1, 0), PortalColour.BLUE);
		openSecond(world, SCENE.offset(8, 1, 0), PortalColour.ORANGE);
		standAt(context, world, BEFORE_ALL_FOUR, 180.0F, 0.0F);
		waitFrames(context, VIEW_FRAMES);
		Watch turns = watchFrames(context, TURN_FRAMES);
		context.takeScreenshot("cost-four-portals");
		check("noPortalStarves", turns.exits.size() == 4 && turns.most == 1, "captures by exit=" + turns.exits.values() + " in " + turns.frames
				+ " frames, most in one frame=" + turns.most);
	}

	/**
	 * Stepping over the line where the exit's section leaves the grid, back and forth, the portal shows its image in
	 * every frame; standing outside, it goes back to the plane. Fails when the image goes with the section.
	 */
	private void gridEdgeKeepsTheImage(ClientGameTestContext context, TestSingleplayerContext world) {
		load(world, 0, 48, 96, 80);
		fill(world, new BlockPos(10, 63, 60), new BlockPos(22, 63, 72), "stone");
		fill(world, new BlockPos(14, 64, 64), new BlockPos(18, 66, 64), "stone");
		fill(world, new BlockPos(84, 64, 64), new BlockPos(88, 66, 64), "stone");
		open(world, new BlockPos(86, 65, 64), PortalColour.ORANGE, Direction.SOUTH);
		Portal portal = open(world, new BlockPos(16, 65, 64), PortalColour.BLUE, Direction.SOUTH);
		standAt(context, world, INSIDE_THE_EDGE, 180.0F, 0.0F);
		waitFrames(context, VIEW_FRAMES);
		PortalView.State before = stateOf(context, portal);
		EdgeWalk walking = new EdgeWalk(portal);
		walk = walking;
		context.waitFor(client -> walking.done(), WINDOW_WAIT_TICKS);
		walk = null;
		standAt(context, world, OUTSIDE_THE_EDGE, 180.0F, 0.0F);
		waitFrames(context, AWAY_FRAMES);
		PortalView.State away = stateOf(context, portal);
		standAt(context, world, INSIDE_THE_EDGE, 180.0F, 0.0F);
		waitFrames(context, VIEW_FRAMES);
		PortalView.State back = stateOf(context, portal);
		check("gridEdgeKeepsTheImage", before == PortalView.State.LIVE && walking.notLive == 0 && walking.inside > 0 && walking.outside > 0
				&& away == PortalView.State.NONE && back == PortalView.State.LIVE,
				"before=" + before + "; frames with the exit in the grid=" + walking.inside + ", outside=" + walking.outside + ", without the image="
						+ walking.notLive + "; standing outside=" + away + ", inside again=" + back);
	}

	/** The checks of the exit in a lit room closed off by whole sections of stone, the player outside in front of the blue portal. */
	private void closedRoom(ClientGameTestContext context, TestSingleplayerContext world) {
		Portal outside = bunker(world);
		fill(world, BUNKER.offset(6, 9, 6), BUNKER.offset(10, 9, 6), "light");
		// The chunks then reach the client with the light already worked out.
		context.waitTicks(LIGHT_TICKS);
		closeTheRoom(context, world);
		standAt(context, world, BEFORE_THE_BUNKER, 180.0F, 0.0F);
		waitFrames(context, ROOM_FRAMES);
		int[] room = throughThePortal(context, outside, "cost-sealed-room");

		int without = nextWindowTwice(context).entities();
		BlockPos exit = context.computeOnClient(client -> lowerCellInTheRoom(client));
		world.getServer().runCommand(String.format(Locale.ROOT, "summon item %.2f %.2f %.2f {Item:{id:\"minecraft:diamond_block\",count:1},"
				+ "PickupDelay:32767s,NoGravity:1b}", exit.getX() + 0.5, exit.getY() + 0.8, exit.getZ() - 1.5));
		settle(context, world);
		waitFrames(context, VIEW_FRAMES);
		long items = context.computeOnClient(client -> StreamSupport.stream(client.level.entitiesForRendering().spliterator(), false)
				.filter(ItemEntity.class::isInstance).count());
		PortalViewStats.Window window = nextWindow(context);
		context.takeScreenshot("cost-dropped-item");
		world.getServer().runCommand("kill @e[type=item]");

		fillWool(world, "blue_wool");
		waitFrames(context, CHANGE_FRAMES);
		int[] changed = throughThePortal(context, outside, "cost-block-change");

		// Only now into the room: before, the player's own frames would have built it.
		int[] blue = woolInTheRoom(context, world, "cost-blue");
		fillWool(world, "lime_wool");
		int[] lime = woolInTheRoom(context, world, "cost-lime");
		check("sealedRoomIsDrawn", near(room, lime) && !near(lime, blue), "centre=" + rgb(room) + " lime wool=" + rgb(lime));
		check("droppedItemInTheSealedRoom", items == 1 && window.entities() > without,
				"items the client has=" + items + ", entities in the capture=" + window.entities() + ", before=" + without);
		check("blockChangeReachesTheImage", near(changed, blue) && !near(changed, lime), "centre=" + rgb(changed) + " blue wool=" + rgb(blue));

		standAt(context, world, BEFORE_THE_BUNKER, 180.0F, 0.0F);
		renderDistanceChangeKeepsTheView(context, outside);
		longRun(context, outside);
		glassInTheRoom(context, world, outside);
	}

	/**
	 * Only measured, for the eye: the exit now looks at the player's side of the room, through black panes with
	 * white ones behind and water at their foot. The image, then the same place seen by the player in the room.
	 */
	private void glassInTheRoom(ClientGameTestContext context, TestSingleplayerContext world, Portal outside) {
		fillWool(world, "stone");
		fill(world, BUNKER.offset(6, 6, 7), BUNKER.offset(10, 8, 7), "black_stained_glass");
		fill(world, BUNKER.offset(6, 6, 9), BUNKER.offset(10, 8, 9), "white_stained_glass");
		fill(world, BUNKER.offset(6, 6, 8), BUNKER.offset(10, 6, 8), "water");
		open(world, BUNKER.offset(8, 7, 4), PortalColour.ORANGE, Direction.SOUTH);
		settle(context, world);
		waitFrames(context, CHANGE_FRAMES);
		int[] image = throughThePortal(context, outside, "cost-room-glass");
		standAt(context, world, Vec3.atLowerCornerOf(BUNKER).add(8.5, 6.0, 6.0), 0.0F, 0.0F);
		int[] seen = centreSample(context, "cost-room-glass-direct");
		report("glassInTheRoom_detail", "through the portal=" + rgb(image) + " seen in the room=" + rgb(seen));
	}

	/**
	 * Has the player look at the bunker from all it can be seen from there, with the view off. The game builds a
	 * section only when it is in sight, and one of the cubes not built since the stone came still lets the sight
	 * through into the room. The next place is in another cube of 8 blocks: from there the game looks for its sections anew.
	 */
	private static void closeTheRoom(ClientGameTestContext context, TestSingleplayerContext world) {
		context.runOnClient(client -> PortalView.setEnabled(false));
		for (float yaw : new float[] {180.0F, 225.0F, 270.0F}) {
			for (float pitch : new float[] {-35.0F, 10.0F}) {
				standAt(context, world, AROUND_THE_BUNKER, yaw, pitch);
			}
		}
		context.runOnClient(client -> PortalView.setEnabled(true));
	}

	/** The view is there again after the game made its grid anew, twice. Fails when a graph of the old grid is still asked. */
	private void renderDistanceChangeKeepsTheView(ClientGameTestContext context, Portal portal) {
		long errors = errorsLogged();
		setRenderDistance(context, 5);
		waitFrames(context, CHANGE_FRAMES);
		setRenderDistance(context, 8);
		waitFrames(context, CHANGE_FRAMES);
		PortalView.State far = stateOf(context, portal);
		setRenderDistance(context, 5);
		waitFrames(context, CHANGE_FRAMES);
		PortalView.State back = stateOf(context, portal);
		long logged = errorsLogged() - errors;
		check("renderDistanceChangeKeepsTheView", far == PortalView.State.LIVE && back == PortalView.State.LIVE && logged == 0,
				"at 8 chunks=" + far + ", back at 5=" + back + ", errors=" + logged);
	}

	/** Two thousand frames in front of the bunker, with no error of the render thread. */
	private void longRun(ClientGameTestContext context, Portal portal) {
		long errors = errorsLogged();
		Watch watching = new Watch();
		watch = watching;
		for (int part = 0; part < LONG_RUN_PARTS; part++) {
			waitFrames(context, LONG_RUN_PART_FRAMES);
		}
		watch = null;
		PortalView.State state = stateOf(context, portal);
		long logged = errorsLogged() - errors;
		report("room_line", context.computeOnClient(client -> PortalView.stats().toString()));
		check("closedRoomRunsLong", state == PortalView.State.LIVE && logged == 0 && watching.captures > 0,
				watching.frames + " frames, " + watching.captures + " captures, errors=" + logged + ", " + state);
	}

	/** Counts what is drawn in the next {@code frames} frames of the player. */
	private static Watch watchFrames(ClientGameTestContext context, int frames) {
		Watch watching = new Watch();
		watch = watching;
		waitFrames(context, frames);
		watch = null;
		return watching;
	}

	/** Waits until the running window of the view's counters ends. */
	private static PortalViewStats.Window nextWindow(ClientGameTestContext context) {
		PortalViewStats.Window running = context.computeOnClient(client -> PortalView.stats());
		context.waitFor(client -> PortalView.stats() != running, WINDOW_WAIT_TICKS);
		return context.computeOnClient(client -> PortalView.stats());
	}

	/** The same, of a window that began after the call. */
	private static PortalViewStats.Window nextWindowTwice(ClientGameTestContext context) {
		nextWindow(context);
		return nextWindow(context);
	}

	private static void setRenderDistance(ClientGameTestContext context, int chunks) {
		context.runOnClient(client -> client.options.renderDistance().set(chunks));
	}

	/** The colour at the portal's centre, a little beside the crosshair. */
	private static int[] throughThePortal(ClientGameTestContext context, Portal portal, String shot) {
		BufferedImage image = read(context.takeScreenshot(shot));
		return colourAt(context, image, portal.centre().add(0.15, -0.15, 0.0));
	}

	private static int[] woolInTheRoom(ClientGameTestContext context, TestSingleplayerContext world, String shot) {
		standAt(context, world, IN_THE_ROOM, 180.0F, 0.0F);
		return centreSample(context, shot);
	}

	private static int[] centreSample(ClientGameTestContext context, String shot) {
		BufferedImage image = read(context.takeScreenshot(shot));
		return sample(image, image.getWidth() / 2, image.getHeight() / 2 + BELOW_CROSSHAIR);
	}

	private static void fillWool(TestSingleplayerContext world, String wool) {
		fill(world, BUNKER.offset(6, 6, 4), BUNKER.offset(10, 9, 4), wool);
	}

	private static BlockPos lowerCellInTheRoom(Minecraft client) {
		for (int y = 6; y <= 9; y++) {
			BlockPos cell = BUNKER.offset(8, y, 9);
			if (client.level.getBlockEntity(cell) instanceof PortalBlockEntity) {
				return cell;
			}
		}
		throw new AssertionError("no portal in the room on the client");
	}

	private static PortalView.State stateOf(ClientGameTestContext context, Portal portal) {
		return context.computeOnClient(client -> stateOf(client, portal.lower()));
	}

	private static PortalView.State stateOf(Minecraft client, BlockPos cell) {
		return client.level.getBlockEntity(cell) instanceof PortalBlockEntity portal ? PortalView.stateOf(portal) : PortalView.State.NONE;
	}

	private static void openSecond(TestSingleplayerContext world, BlockPos hit, PortalColour colour) {
		world.getServer().runOnServer(server -> PortalNetwork.of(server.overworld()).open(server.overworld(), SECOND_KEY, colour, hit,
				Direction.SOUTH, 0.0F).orElseThrow(() -> new AssertionError("the " + colour + " portal did not open on " + hit)));
	}

	private static long errorsLogged() {
		try (Stream<String> lines = Files.lines(LOG, StandardCharsets.ISO_8859_1)) {
			return lines.filter(line -> line.contains(RENDER_THREAD_ERROR)).count();
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	private void report(String name, String value) {
		results.put(name, value);
		System.out.println("VIEW " + name + "=" + value);
	}

	private void check(String name, boolean pass, String detail) {
		report(name, pass ? "pass" : "fail");
		report(name + "_detail", detail);
	}

	/** As in the first class: only a whole run leaves the file. */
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
