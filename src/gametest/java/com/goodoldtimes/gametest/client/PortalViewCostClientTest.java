package com.goodoldtimes.gametest.client;

import static com.goodoldtimes.gametest.client.PortalViewClientTest.build;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.fill;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.floor;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.load;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.open;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.standAt;
import static com.goodoldtimes.gametest.client.PortalViewClientTest.waitFrames;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
import net.minecraft.world.phys.Vec3;

/**
 * Which portals are redrawn, and when. It builds with
 * the scenes of {@link PortalViewClientTest}, which runs first in the same client and counts the frames
 * {@code waitFrames} waits for. Same report: a {@code VIEW} line per value, and a failed check fails the run.
 */
public class PortalViewCostClientTest implements FabricClientGameTest {
	private static final Path MEASUREMENTS = Path.of("portal-view-cost.txt");
	/** The option's value for no frame limit. */
	private static final int UNLIMITED_FRAMES = 260;
	/** Frames until every portal on screen has its image. */
	private static final int VIEW_FRAMES = 40;
	/** Frames in which a portal the player cannot see must not be redrawn. */
	private static final int HIDDEN_FRAMES = 100;
	private static final int TURN_FRAMES = 400;
	/** The longest wait for a ten-second window of the counters to end, in ticks. */
	private static final int WINDOW_WAIT_TICKS = 6000;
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

	private static void setRenderDistance(ClientGameTestContext context, int chunks) {
		context.runOnClient(client -> client.options.renderDistance().set(chunks));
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
