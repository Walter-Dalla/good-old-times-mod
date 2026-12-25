package com.goodoldtimes.gametest.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.ToDoubleFunction;

import javax.imageio.ImageIO;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import com.goodoldtimes.client.redpower.MicroModels;
import com.goodoldtimes.gametest.RedPowerHostKit;
import com.goodoldtimes.redpower.HostCore;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.MicroPart;
import com.goodoldtimes.redpower.RedPowerMicro;
import com.goodoldtimes.redpower.RedPowerWiring;
import com.goodoldtimes.redpower.WireCore;
import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.micro.Micro.Shape;
import com.goodoldtimes.redpower.micro.MicroGeometry;
import com.goodoldtimes.redpower.micro.MicroGeometry.Box;
import com.goodoldtimes.redpower.micro.MicroGeometry.Piece;
import com.goodoldtimes.redpower.micro.MicroMaterials;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.client.renderer.chunk.SectionMesh;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The drawing of the microblocks on a real client: that pieces which share surfaces do not flicker, that the
 * check for it sees a flicker, and what 10,000 of them cost beside as many iron bars. Every value goes to
 * {@code micro-draw.txt}, written only once all has run.
 */
public class MicroDrawClientTest implements FabricClientGameTest {
	private static final Path RESULT = Path.of("micro-draw.txt");
	/** The option's value for no frame limit. */
	private static final int UNLIMITED_FRAMES = 260;
	private static final double EYE_HEIGHT = 1.62;

	/** The blocks of the first scene: 3 x 2, a block apart, in the air; its colours are read at the same place before. */
	private static final BlockPos SCENE = new BlockPos(0, 100, 0);
	private static final Vec3 SCENE_CENTRE = new Vec3(2.5, 101.5, 0.5);
	private static final Vec3[] CAMERAS = {new Vec3(-2.5, 2.2, 3.6), new Vec3(2.8, -1.8, 3.4), new Vec3(1.5, 2.0, -4.0)};
	/** How far the camera moves to see whether the picture holds. */
	private static final double NUDGE = 0.001;
	/** Per channel: more than a texel of wool beside another, less than one material in the place of another. */
	private static final int CHANGED = 40;
	/** Fewer visible named places than this from a camera would prove little. */
	private static final int FEWEST_POINTS = 15;
	private static final String SKY = "sky";
	private static final String GLASS = "glass";
	private static final List<String> COLOURS = List.of("red_wool", "lime_wool", "blue_wool", "yellow_wool", "magenta_wool", "cyan_wool", "stone");

	/** How much more red than anything else the darkest wire has; stone has none. */
	private static final int WIRE_RED = 12;

	/** On the ground, looking up at the empty sky to the north. */
	private static final Vec3 ITEM_CAMERA = new Vec3(0.5, -60 + EYE_HEIGHT, -20.5);
	/** The items in the slots of the hotbar after the first: shape and material. */
	private static final List<String> ITEMS = List.of("cover_4 red_wool", "hollow_1 lime_wool", "column_2 blue_wool", "cover_4 glass");
	/** Pixels of the screen for each one of the interface, as few as an item may change, and the share in its colour. */
	private static final int ITEM_SCALE = 2;
	private static final int FEWEST_ITEM_PIXELS = 60;
	/** Per channel: the slot behind an item stands still, so a small change is the item, as the thin frame of the glass is. */
	private static final int ITEM_CHANGED = 9;
	private static final double IN_ITS_COLOUR = 0.95;
	/** The item of a wire is thin, and a jacket's ends show the wire inside. */
	private static final int FEWEST_WIRE_PIXELS = 40;
	private static final double JACKET_SHARE = 0.4;

	private static final int SIDE = 100;
	private static final int POSITIONS = SIDE * SIDE;
	/** The first air over the flat world's ground, in the same sections as the ground. */
	private static final BlockPos FIELD = new BlockPos(0, -60, 0);
	private static final int FIELD_SECTION_Y = -64;
	private static final Vec3 FIELD_CAMERA = new Vec3(50, -14, -30);
	private static final float FIELD_PITCH = 38;
	private static final int RENDER_DISTANCE = 12;
	private static final long SEED = 20261224;
	private static final int WARM_UP_FRAMES = 60;
	private static final int MEASURED_FRAMES = 150;
	/** Rounds that count of each judged scene, after one of each that does not. */
	private static final int ROUNDS = 5;
	/** Times the sections of the field are built again at the end of a round, one after the other, on one thread. */
	private static final int BUILDS = 3;
	private static final int ROUND_TICKS = 6000;
	/** The most the microblocks may take, in times the bars; building sections measured 2.08 when the owner accepted it. */
	private static final double MOST = 2.0;
	private static final double MOST_TO_BUILD = 2.5;
	/** The rounds of a scene may differ by this much of the smallest one. */
	private static final double UNSTEADY = 0.25;
	private static final double AT_A_CAP = 0.05;
	private static final double IDLE_PERIOD = 1000.0 / 30;

	/** Glass and plainly different others, for the 10,000. */
	private static final List<String> FIELD_MATERIALS = List.of("red_wool", "stone", GLASS, "planks", "marble", "books", "gold", "blue_wool");

	/** A block of the first scene. */
	private record Placed(String name, BlockPos pos, TreeMap<Integer, MicroPart> parts, List<Piece> pieces) {
	}

	/** What a pixel shows: which face of which piece, through which glass, and its material (null = the sky, or the frame of the glass). */
	private record Hit(String key, @Nullable String place, @Nullable String material) {
	}

	/** A camera's rays, from the frame drawn last. */
	private record Eye(Vec3 position, Matrix4f back, Vector3f forward) {
		Vec3 ray(double x, double y, int width, int height) {
			Vector3f far = back.transformProject(new Vector3f((float) (x / width * 2 - 1), (float) (1 - y / height * 2), 0.5F));
			Vec3 ray = new Vec3(far.x, far.y, far.z).normalize();
			return ray.x * forward.x + ray.y * forward.y + ray.z * forward.z < 0 ? ray.scale(-1) : ray;
		}
	}

	/** What the check of the first scene found, from every camera together. */
	private static final class Findings {
		private int points;
		private int fewestPoints = Integer.MAX_VALUE;
		private final List<String> wrongPoints = new ArrayList<>();
		private int pixels;
		private int wrongPixels;
		private int unstablePixels;
		private final Map<String, Integer> wrongByBlock = new TreeMap<>();
		private final Map<String, Integer> unstableByBlock = new TreeMap<>();

		private boolean clean() {
			return wrongPoints.isEmpty() && wrongPixels == 0 && unstablePixels == 0;
		}
	}

	/** One of the field's scenes, filled, built and timed; read frame by frame on the render thread. */
	private static final class Round {
		private final String scene;
		private final boolean changes;
		private final Set<SectionMesh> before;
		/** Set on the server's thread once every block is there. */
		private volatile long filled;
		private long arrived;
		private long built;
		private int idleFrames;
		private long measuredFrom;
		private long measuredTo;
		private int sectionsInView;
		private int sectionsBuilt;
		/** The time of {@link #BUILDS} builds of every section of the field. */
		private long building;
		private volatile boolean done;

		private Round(String scene, boolean changes, Set<SectionMesh> before) {
			this.scene = scene;
			this.changes = changes;
			this.before = before;
		}

		private void frame(Minecraft client) {
			long now = System.nanoTime();
			if (filled == 0 || done) {
				return;
			}
			if (arrived == 0) {
				if (hasArrived(client, scene)) {
					arrived = now;
				}
				return;
			}
			if (isBusy(client)) {
				idleFrames = 0;
				return;
			}
			if (idleFrames++ == 0) {
				built = now;
			}
			if (idleFrames == WARM_UP_FRAMES) {
				measuredFrom = now;
			} else if (idleFrames == WARM_UP_FRAMES + MEASURED_FRAMES) {
				measuredTo = now;
				countSections(client);
				done = true;
			}
		}

		/** Whether a section of the field waits to be built, or still shows what it did before the fill. */
		private boolean isBusy(Minecraft client) {
			if (!client.levelRenderer.hasRenderedAllSections()) {
				return true;
			}
			for (SectionRenderDispatcher.RenderSection section : fieldSections(client)) {
				if (section.hasCompileTaskScheduled() || changes && before.contains(section.getSectionMesh())) {
					return true;
				}
			}
			return false;
		}

		private void countSections(Minecraft client) {
			for (SectionRenderDispatcher.RenderSection section : client.levelRenderer.visibleSections()) {
				BlockPos origin = section.getRenderOrigin();
				if (origin.getY() == FIELD_SECTION_Y && origin.getX() >= 0 && origin.getX() < SIDE && origin.getZ() >= 0 && origin.getZ() < SIDE) {
					sectionsInView++;
					if (section.getSectionMesh().hasRenderableLayers()) {
						sectionsBuilt++;
					}
				}
			}
		}

		/** From the fill until nothing waits: it holds the server's sending, and is read once per frame. */
		private double untilBuiltMillis() {
			return (built - filled) / 1e6;
		}

		private double meshMillis() {
			return building / 1e6 / BUILDS;
		}

		private double frameMillis() {
			return (measuredTo - measuredFrom) / 1e6 / MEASURED_FRAMES;
		}
	}

	private static volatile @Nullable Round round;

	private final Map<String, String> results = new LinkedHashMap<>();
	private final Map<String, int[]> colours = new LinkedHashMap<>();
	private int[] glassPixels = new int[0];

	@Override
	public void runTest(ClientGameTestContext context) {
		deleteResult();
		context.runOnClient(client -> {
			client.options.enableVsync().set(false);
			client.options.framerateLimit().set(UNLIMITED_FRAMES);
			client.options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED);
			client.options.cloudStatus().set(CloudStatus.OFF);
			client.options.renderDistance().set(RENDER_DISTANCE);
			LevelRenderEvents.END_MAIN.register(drawn -> {
				Round timed = round;
				if (timed != null) {
					timed.frame(client);
				}
			});
			glassPixels = glassTexture(client);
		});
		boolean hudWasShown = context.computeOnClient(client -> {
			boolean shown = !client.gui.hud.isHidden();
			if (shown) {
				client.gui.hud.toggle();
			}
			return shown;
		});
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("gamemode spectator @a");
			readColours(context, world);
			List<Placed> scene = buildScene(context, world);
			overlap(context, world, scene);
			shrinkOff(context, world, scene);
			clearScene(world, scene);
			mining(context, world);
			coreMining(context, world);
			aRealCoreIsDrawn(context, world);
			onlyWhatChangedIsRedrawn(context, world);
			item(context, world);
			wireItems(context, world);
			cost(context, world);
		} finally {
			context.runOnClient(client -> {
				MicroModels.setShrink(true);
				if (hudWasShown) {
					client.gui.hud.toggle();
				}
			});
		}
		writeResult();
		if (results.containsValue("fail") || results.containsValue("blind")) {
			throw new AssertionError("checks failed: " + results);
		}
	}

	// ---- 1 and 2: pieces that share surfaces ----

	private void overlap(ClientGameTestContext context, TestSingleplayerContext world, List<Placed> scene) {
		Findings found = look(context, world, scene, "micro-overlap");
		report("overlap.", found);
		report("overlap", found.clean() && found.fewestPoints >= FEWEST_POINTS ? "pass" : "fail");
	}

	/** The planted fault: whole boxes, which overlap, under the same check. */
	private void shrinkOff(ClientGameTestContext context, TestSingleplayerContext world, List<Placed> scene) {
		redraw(context, world, false);
		Findings found = look(context, world, scene, "micro-shrink-off");
		report("shrinkOff.", found);
		report("shrinkOff", found.wrongPoints.isEmpty() && found.unstablePixels == 0 ? "blind" : "red");
		redraw(context, world, true);
	}

	private static void redraw(ClientGameTestContext context, TestSingleplayerContext world, boolean shrink) {
		context.runOnClient(client -> {
			MicroModels.setShrink(shrink);
			client.levelExtractor.allChanged();
		});
		settle(context, world);
	}

	private Findings look(ClientGameTestContext context, TestSingleplayerContext world, List<Placed> scene, String shot) {
		Findings found = new Findings();
		for (int i = 0; i < CAMERAS.length; i++) {
			Vec3 from = SCENE_CENTRE.add(CAMERAS[i]);
			lookFrom(context, world, from, SCENE_CENTRE);
			BufferedImage image = shot(context, shot + "-" + i);
			Hit[] shown = trace(eye(context), scene, image.getWidth(), image.getHeight());
			boolean[] inside = inside(shown, image.getWidth(), image.getHeight());
			points(context, scene, shown, inside, image, found, i);
			pixels(shown, inside, image, found);
			// The picture is compared from two other places, a hair away, that turn no further.
			for (int nudge = 0; nudge < 2; nudge++) {
				Vec3 beside = nudge == 0 ? from.add(NUDGE, 0, 0) : from.add(0, NUDGE, 0);
				lookFrom(context, world, beside, beside.add(CAMERAS[i].scale(-1)));
				moved(shown, inside, image, shot(context, shot + "-" + i + "-moved-" + nudge), found);
			}
		}
		return found;
	}

	/** The middle of each drawn face that this camera sees: the colour there is the one of the part in front. */
	private void points(ClientGameTestContext context, List<Placed> scene, Hit[] shown, boolean[] inside, BufferedImage image, Findings found,
			int camera) {
		int seen = 0;
		for (int block = 0; block < scene.size(); block++) {
			Placed placed = scene.get(block);
			for (int piece = 0; piece < placed.pieces.size(); piece++) {
				for (int face = 0; face < 6; face++) {
					if ((placed.pieces.get(piece).faces() & 1 << face) == 0) {
						continue;
					}
					int[] at = pixel(context, middle(placed, placed.pieces.get(piece).box(), face), image);
					if (at[0] < 1 || at[1] < 1 || at[0] >= image.getWidth() - 1 || at[1] >= image.getHeight() - 1) {
						continue;
					}
					int index = at[1] * image.getWidth() + at[0];
					Hit hit = shown[index];
					if (!inside[index] || hit.material == null || !hit.key.endsWith(key(block, piece, face))) {
						continue;
					}
					seen++;
					String colour = nearest(average(image, at[0], at[1], 1));
					if (!colour.equals(hit.material)) {
						found.wrongPoints.add("camera " + camera + " " + placed.name + "/" + hit.place + " expected " + hit.material + " saw " + colour);
					}
				}
			}
		}
		found.points += seen;
		found.fewestPoints = Math.min(found.fewestPoints, seen);
	}

	private void pixels(Hit[] shown, boolean[] inside, BufferedImage image, Findings found) {
		for (int i = 0; i < shown.length; i++) {
			if (inside[i] && shown[i].material != null) {
				found.pixels++;
				if (!nearest(rgb(image.getRGB(i % image.getWidth(), i / image.getWidth()))).equals(shown[i].material)) {
					found.wrongPixels++;
					found.wrongByBlock.merge(blockOf(shown[i]), 1, Integer::sum);
				}
			}
		}
	}

	private static void moved(Hit[] shown, boolean[] inside, BufferedImage image, BufferedImage moved, Findings found) {
		for (int i = 0; i < shown.length; i++) {
			if (inside[i] && shown[i].material != null) {
				int[] a = rgb(image.getRGB(i % image.getWidth(), i / image.getWidth()));
				int[] b = rgb(moved.getRGB(i % image.getWidth(), i / image.getWidth()));
				if (isChanged(a, b, CHANGED)) {
					found.unstablePixels++;
					found.unstableByBlock.merge(blockOf(shown[i]), 1, Integer::sum);
				}
			}
		}
	}

	private static String blockOf(Hit hit) {
		return hit.place == null ? "" : hit.place.substring(0, hit.place.indexOf('/'));
	}

	private void report(String prefix, Findings found) {
		report(prefix + "points", found.points + " (fewest from a camera " + found.fewestPoints + ")");
		report(prefix + "wrongPoints", found.wrongPoints.size() + " " + found.wrongPoints);
		report(prefix + "pixels", String.valueOf(found.pixels));
		report(prefix + "wrongPixels", found.wrongPixels + " " + found.wrongByBlock);
		report(prefix + "unstablePixels", found.unstablePixels + " " + found.unstableByBlock);
	}

	/** Each material as the game shows it, and the sky behind. */
	private void readColours(ClientGameTestContext context, TestSingleplayerContext world) {
		Map<String, BlockPos> places = new LinkedHashMap<>();
		for (int i = 0; i < COLOURS.size(); i++) {
			BlockPos pos = SCENE.offset(i % 3 * 2, i / 3 * 2 - 1, 0);
			places.put(COLOURS.get(i), pos);
			world.getServer().runCommand("setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " minecraft:" + COLOURS.get(i));
		}
		lookFrom(context, world, SCENE_CENTRE.add(0, 0, 5.5), SCENE_CENTRE);
		BufferedImage image = shot(context, "micro-colours");
		places.forEach((material, pos) -> {
			int[] at = pixel(context, new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 1), image);
			colours.put(material, average(image, at[0], at[1], 12));
		});
		int[] between = pixel(context, new Vec3(SCENE.getX() + 1.5, SCENE.getY() + 2.5, SCENE.getZ() + 1), image);
		colours.put(SKY, average(image, between[0], between[1], 3));
		StringBuilder text = new StringBuilder();
		colours.forEach((name, rgb) -> text.append(name).append(' ').append(rgb[0]).append(',').append(rgb[1]).append(',').append(rgb[2]).append("; "));
		report("colours", text.toString());
		places.values().forEach(pos -> world.getServer().runCommand("setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " minecraft:air"));
	}

	private static List<Placed> buildScene(ClientGameTestContext context, TestSingleplayerContext world) {
		List<Placed> scene = List.of(
				placed("coverStripsCorners", 0, "0 cover_1 red_wool", "14 strip_2 lime_wool", "15 strip_2 blue_wool", "16 strip_2 yellow_wool",
						"17 strip_2 magenta_wool", "6 corner_3 cyan_wool", "7 corner_3 stone", "8 corner_3 cyan_wool", "9 corner_3 stone"),
				placed("strips23to25", 1, "23 strip_2 red_wool", "24 strip_2 lime_wool", "25 strip_2 blue_wool"),
				placed("twoColumns", 2, "26 column_2 red_wool", "28 column_1 cyan_wool"),
				placed("threeColumns", 3, "26 column_1 yellow_wool", "27 column_2 blue_wool", "28 column_1 magenta_wool"),
				placed("glassOverPanel", 4, "0 cover_2 stone", "3 cover_1 glass"),
				placed("hollowRing", 5, "0 hollow_1 red_wool", "1 hollow_1 lime_wool", "2 hollow_1 blue_wool", "3 hollow_1 yellow_wool",
						"4 hollow_1 magenta_wool", "5 hollow_1 cyan_wool"));
		scene.forEach(MicroDrawClientTest::assertNoKnownOverlap);
		world.getServer().runOnServer(server -> scene.forEach(placed -> place(server.overworld(), placed.pos, placed.parts)));
		settle(context, world);
		return scene;
	}

	private static Placed placed(String name, int index, String... parts) {
		TreeMap<Integer, MicroPart> at = new TreeMap<>();
		for (String part : parts) {
			String[] words = part.split(" ");
			at.put(Integer.valueOf(words[0]), part(words[1], words[2]));
		}
		return new Placed(name, SCENE.offset(index % 3 * 2, index / 3 * 2, 0), at, pieces(at));
	}

	private static MicroPart part(String shape, String material) {
		Shape known = Shape.parse(shape);
		if (known == null || MicroMaterials.byId(material) == null) {
			throw new AssertionError("no such part: " + shape + " " + material);
		}
		return new MicroPart(known, material);
	}

	private static Shape[] shapes(Map<Integer, MicroPart> parts) {
		Shape[] shapes = new Shape[Micro.PLACES];
		parts.forEach((place, part) -> shapes[place] = part.shape());
		return shapes;
	}

	private static List<Piece> pieces(Map<Integer, MicroPart> parts) {
		int glass = 0;
		for (Map.Entry<Integer, MicroPart> entry : parts.entrySet()) {
			if (entry.getValue().material().equals(GLASS)) {
				glass |= 1 << entry.getKey();
			}
		}
		return MicroGeometry.pieces(shapes(parts), glass).stream().filter(piece -> !piece.box().isEmpty()).toList();
	}

	/** A pair that flickers in the original too would say nothing about our drawing. */
	private static void assertNoKnownOverlap(Placed placed) {
		Shape[] shapes = shapes(placed.parts);
		for (int a : placed.parts.keySet()) {
			for (int b : placed.parts.keySet()) {
				if (a < b && MicroGeometry.overlapsAsInTheOriginal(a, shapes[a], b, shapes[b], shapes)) {
					throw new AssertionError(placed.name + ": the parts at " + a + " and " + b + " overlap in the original");
				}
			}
		}
	}

	private static void place(ServerLevel level, BlockPos pos, Map<Integer, MicroPart> parts) {
		level.setBlock(pos, RedPowerMicro.BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		if (!(level.getBlockEntity(pos) instanceof MicroHostBlockEntity host)) {
			throw new AssertionError("no microblock at " + pos);
		}
		parts.forEach((place, part) -> {
			if (!host.add(place, part)) {
				throw new AssertionError("does not fit at " + pos + ": " + place + " " + part);
			}
		});
	}

	private static void clearScene(TestSingleplayerContext world, List<Placed> scene) {
		world.getServer().runOnServer(server -> scene.forEach(
				placed -> server.overworld().setBlock(placed.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL)));
	}

	// ---- mining: the client keeps the parts that stay ----

	/** Breaks the strip of a block as a click does and reads what the client has there after the server's answer: {@code mining=pass}. */
	private void mining(ClientGameTestContext context, TestSingleplayerContext world) {
		Placed block = placed("mined", 0, "0 cover_1 red_wool", "23 strip_2 lime_wool", "10 corner_2 blue_wool");
		Map<Integer, MicroPart> left = new TreeMap<>(block.parts);
		left.remove(23);
		world.getServer().runCommand("gamemode creative @a");
		world.getServer().runOnServer(server -> place(server.overworld(), block.pos, block.parts));
		Vec3 strip = Vec3.atLowerCornerOf(block.pos).add(0.5, 0.875, 1);
		lookFrom(context, world, strip.add(0, 0, 2), strip);
		boolean whole = block.parts.equals(clientParts(context, block.pos));
		context.runOnClient(client -> client.gameMode.startDestroyBlock(block.pos, Direction.SOUTH));
		boolean gone = clientParts(context, block.pos) == null;
		context.waitTicks(10);
		Map<Integer, MicroPart> after = clientParts(context, block.pos);
		report("mining.parts", "whole before " + whole + ", taken away by the client " + gone + ", after " + after);
		report("mining", whole && gone && left.equals(after) ? "pass" : "fail");
		world.getServer().runOnServer(server -> server.overworld().setBlock(block.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));
		world.getServer().runCommand("gamemode spectator @a");
	}

	/**
	 * Breaks a core that two covers share the block with: the client takes the whole block away, the server refuses and
	 * swaps it, and the client must end with the block of covers and its two covers: {@code coreMining=pass}.
	 */
	private void coreMining(ClientGameTestContext context, TestSingleplayerContext world) {
		Placed block = placed("coreMined", 0, "1 cover_1 red_wool", "4 cover_1 lime_wool");
		world.getServer().runCommand("gamemode creative @a");
		world.getServer().runOnServer(server -> {
			place(server.overworld(), block.pos, block.parts);
			if (!MicroHostSwap.place(server.overworld(), block.pos, RedPowerHostKit.FAKE, new RedPowerHostKit.FakeCore("client").jacketed())) {
				throw new AssertionError("the core was refused");
			}
		});
		Vec3 core = Vec3.atLowerCornerOf(block.pos).add(0.5, 0.5, 0.75);
		lookFrom(context, world, core.add(0, 0, 2), core);
		boolean whole = context.computeOnClient(client -> client.level.getBlockState(block.pos).is(RedPowerHostKit.FAKE)
				&& client.level.getBlockEntity(block.pos) instanceof MicroHostBlockEntity host && host.isCorePart(HostCore.CENTRE))
				&& block.parts.equals(clientParts(context, block.pos));
		context.runOnClient(client -> client.gameMode.startDestroyBlock(block.pos, Direction.SOUTH));
		boolean gone = clientParts(context, block.pos) == null;
		context.waitTicks(10);
		boolean swapped = context.computeOnClient(client -> client.level.getBlockState(block.pos).is(RedPowerMicro.BLOCK));
		Map<Integer, MicroPart> after = clientParts(context, block.pos);
		report("coreMining.parts", "whole before " + whole + ", taken away by the client " + gone + ", swapped " + swapped + ", after " + after);
		report("coreMining", whole && gone && swapped && block.parts.equals(after) ? "pass" : "fail");
		world.getServer().runOnServer(server -> server.overworld().setBlock(block.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));
		world.getServer().runCommand("gamemode spectator @a");
	}

	// ---- the core that is a wire ----

	/**
	 * Two red alloy wires side by side on the floor, with a cover beside one of them, dark and then lit:
	 * {@code aRealCoreIsDrawn=pass} when the arm between the two squares is there, which needs the joined edges in the
	 * client's data, is redder when lit, and the cover keeps its colour. A wire alone shows no arm there.
	 */
	private void aRealCoreIsDrawn(ClientGameTestContext context, TestSingleplayerContext world) {
		BlockPos west = SCENE;
		BlockPos east = SCENE.east();
		world.getServer().runOnServer(server -> {
			for (BlockPos pos : List.of(west, east)) {
				server.overworld().setBlock(pos.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
			}
			wire(server.overworld(), west);
		});
		Vec3 between = Vec3.atLowerCornerOf(east).add(0, 2 / 16.0, 0.5);
		lookFrom(context, world, between.add(0, 2.2, 1.2), between);
		int[] alone = arm(context, shot(context, "micro-wire-alone"), west);
		world.getServer().runOnServer(server -> {
			wire(server.overworld(), east);
			MicroHostBlockEntity host = (MicroHostBlockEntity) server.overworld().getBlockEntity(east);
			if (!host.add(Direction.EAST.get3DDataValue(), part("cover_1", "lime_wool"))) {
				throw new AssertionError("the cover does not fit beside the wire");
			}
		});
		settle(context, world);
		int[] dark = arm(context, shot(context, "micro-wire-dark"), west);
		world.getServer().runOnServer(server -> server.overworld().setBlock(west.west(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL));
		settle(context, world);
		BufferedImage image = shot(context, "micro-wire-lit");
		int[] lit = arm(context, image, west);
		int[] litEast = arm(context, image, east);
		// The top of the cover, 1/8 of a block thick.
		int[] top = pixel(context, Vec3.atLowerCornerOf(east).add(15 / 16.0, 1, 0.5), image);
		String cover = nearest(average(image, top[0], top[1], 1));
		report("aRealCoreIsDrawn.colours", "alone " + Arrays.toString(alone) + ", dark " + Arrays.toString(dark) + ", lit " + Arrays.toString(lit)
				+ " and " + Arrays.toString(litEast) + ", cover " + cover);
		boolean stone = Math.abs(alone[0] - alone[1]) < WIRE_RED / 2;
		boolean drawn = isRed(dark) && isRed(lit) && isRed(litEast) && lit[0] > dark[0] * 1.5;
		report("aRealCoreIsDrawn", stone && drawn && cover.equals("lime_wool") ? "pass" : "fail");
		world.getServer().runOnServer(server -> {
			for (BlockPos pos : List.of(west.west(), west, east, west.below(), east.below())) {
				server.overworld().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
		});
	}

	private static void wire(ServerLevel level, BlockPos pos) {
		wire(level, pos, WireKind.RED_ALLOY, -1);
	}

	private static void wire(ServerLevel level, BlockPos pos, WireKind kind, int colour) {
		if (!MicroHostSwap.place(level, pos, RedPowerWiring.WIRE_BLOCK, new WireCore(kind, colour, 1 << Direction.DOWN.get3DDataValue(), ""))) {
			throw new AssertionError("the wire was refused at " + pos);
		}
	}

	/**
	 * {@code onlyWhatChangedIsRedrawn=pass} when a strength that shows builds the section again and one that does not leaves
	 * its mesh alone, though the client has it; and when a cover that comes, one that is mined and a red wire still build it.
	 */
	private void onlyWhatChangedIsRedrawn(ClientGameTestContext context, TestSingleplayerContext world) {
		BlockPos insulated = SCENE;
		BlockPos bare = SCENE.east(2);
		world.getServer().runOnServer(server -> {
			for (BlockPos pos : List.of(insulated, bare)) {
				server.overworld().setBlock(pos.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
			}
			wire(server.overworld(), insulated, WireKind.INSULATED, 14);
			wire(server.overworld(), bare, WireKind.RED_ALLOY, -1);
		});
		lookFrom(context, world, Vec3.atLowerCornerOf(insulated).add(0.5, 0.5, 3), Vec3.atLowerCornerOf(insulated).add(0.5, 0.5, 1));
		List<String> wrong = new ArrayList<>();
		redrawn(context, world, "insulated 0 to 9", true, wrong, () -> strength(world, insulated, 9));
		redrawn(context, world, "insulated 9 to 200", false, wrong, () -> strength(world, insulated, 200));
		if (clientStrength(context, insulated) != 200) {
			wrong.add("the client does not have the new strength");
		}
		redrawn(context, world, "red alloy 0 to 9", true, wrong, () -> strength(world, bare, 9));
		redrawn(context, world, "red alloy 9 to 200", true, wrong, () -> strength(world, bare, 200));
		redrawn(context, world, "a cover comes", true, wrong, () -> world.getServer().runOnServer(server -> {
			if (!((MicroHostBlockEntity) server.overworld().getBlockEntity(insulated)).add(Direction.SOUTH.get3DDataValue(), part("cover_1", "lime_wool"))) {
				throw new AssertionError("the cover does not fit beside the wire");
			}
		}));
		world.getServer().runCommand("gamemode creative @a");
		settle(context, world);
		redrawn(context, world, "the cover is mined", true, wrong,
				() -> context.runOnClient(client -> client.gameMode.startDestroyBlock(insulated, Direction.SOUTH)));
		// The wire that stays is drawn again, after the client took the whole block away.
		BufferedImage image = shot(context, "micro-wire-after-mining");
		int[] at = pixel(context, Vec3.atLowerCornerOf(insulated).add(0.5, 1 / 16.0, 0.74), image);
		int[] left = average(image, at[0], at[1], 1);
		if (!isRed(left)) {
			wrong.add("the wire is not seen after mining: " + Arrays.toString(left));
		}
		report("onlyWhatChangedIsRedrawn.wrong", wrong.toString());
		report("onlyWhatChangedIsRedrawn", wrong.isEmpty() ? "pass" : "fail");
		world.getServer().runCommand("gamemode spectator @a");
		world.getServer().runOnServer(server -> {
			for (BlockPos pos : List.of(insulated, bare, insulated.below(), bare.below())) {
				server.overworld().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
		});
		settle(context, world);
	}

	/** Whether the section of the scene has another mesh after a change; every mesh is made by one build. */
	private static void redrawn(ClientGameTestContext context, TestSingleplayerContext world, String what, boolean expected, List<String> wrong, Runnable change) {
		SectionMesh before = sceneMesh(context);
		change.run();
		settle(context, world);
		if (sceneMesh(context) != before != expected) {
			wrong.add(what + (expected ? " built nothing" : " built the section again"));
		}
	}

	private static SectionMesh sceneMesh(ClientGameTestContext context) {
		return context.computeOnClient(client -> client.levelRenderer.viewArea().getRenderSectionAt(SCENE).getSectionMesh());
	}

	/** Gives a wire a strength as the engine does, with no source beside it. */
	private static void strength(TestSingleplayerContext world, BlockPos pos, int strength) {
		world.getServer().runOnServer(server -> {
			MicroHostBlockEntity host = (MicroHostBlockEntity) server.overworld().getBlockEntity(pos);
			((WireCore) host.core()).strength(0, 0, strength);
			host.coreChanged();
		});
	}

	private static int clientStrength(ClientGameTestContext context, BlockPos pos) {
		return context.computeOnClient(client -> client.level.getBlockEntity(pos) instanceof MicroHostBlockEntity host && host.core() instanceof WireCore wire
				? wire.strength(0, 0) : -1);
	}

	/** The colour of the wire between the squares, near the end of a cell: 13/16 of the west one, 3/16 of the east one. */
	private static int[] arm(ClientGameTestContext context, BufferedImage image, BlockPos cell) {
		double x = cell.equals(SCENE) ? 13 / 16.0 : 3 / 16.0;
		int[] at = pixel(context, Vec3.atLowerCornerOf(cell).add(x, 2 / 16.0, 0.5), image);
		return average(image, at[0], at[1], 3);
	}

	private static boolean isRed(int[] rgb) {
		return rgb[0] - Math.max(rgb[1], rgb[2]) >= WIRE_RED;
	}

	/** The parts the client knows at a place; null when it has no microblock there. */
	private static @Nullable Map<Integer, MicroPart> clientParts(ClientGameTestContext context, BlockPos pos) {
		return context.computeOnClient(client -> client.level.getBlockEntity(pos) instanceof MicroHostBlockEntity host ? new TreeMap<>(host.parts()) : null);
	}

	// ---- the rays: what each pixel must show, worked out from the geometry alone ----

	private Hit[] trace(Eye eye, List<Placed> scene, int width, int height) {
		Hit[] shown = new Hit[width * height];
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				shown[y * width + x] = trace(eye.position, eye.ray(x + 0.5, y + 0.5, width, height), scene);
			}
		}
		return shown;
	}

	private Hit trace(Vec3 from, Vec3 ray, List<Placed> scene) {
		StringBuilder through = new StringBuilder();
		double after = 0;
		while (true) {
			double nearest = Double.POSITIVE_INFINITY;
			int hitBlock = -1;
			int hitPiece = -1;
			int hitFace = -1;
			for (int block = 0; block < scene.size(); block++) {
				Placed placed = scene.get(block);
				Vec3 local = from.subtract(placed.pos.getX(), placed.pos.getY(), placed.pos.getZ());
				for (int piece = 0; piece < placed.pieces.size(); piece++) {
					double[] entry = enter(placed.pieces.get(piece).box(), local, ray);
					if (entry == null || entry[0] <= after || entry[0] >= nearest) {
						continue;
					}
					// A face that is not drawn is a hole: what is behind it shows.
					if ((placed.pieces.get(piece).faces() & 1 << (int) entry[1]) != 0) {
						nearest = entry[0];
						hitBlock = block;
						hitPiece = piece;
						hitFace = (int) entry[1];
					}
				}
			}
			if (hitBlock < 0) {
				return new Hit(through + SKY, null, null);
			}
			Placed placed = scene.get(hitBlock);
			Piece piece = placed.pieces.get(hitPiece);
			String key = through + key(hitBlock, hitPiece, hitFace);
			MicroPart part = placed.parts.get(piece.part(hitFace));
			if (!part.material().equals(GLASS)) {
				return new Hit(key, placed.name + "/" + piece.part(hitFace) + ":" + Direction.from3DDataValue(hitFace), part.material());
			}
			Vec3 at = from.add(ray.scale(nearest)).subtract(placed.pos.getX(), placed.pos.getY(), placed.pos.getZ());
			Box point = new Box((float) at.x, (float) at.y, (float) at.z, (float) at.x, (float) at.y, (float) at.z);
			MicroGeometry.Corner on = MicroGeometry.corner(point, hitFace, 0);
			int texel = Math.clamp((int) (on.v() * 16), 0, 15) * 16 + Math.clamp((int) (on.u() * 16), 0, 15);
			if (glassPixels[texel] >>> 24 != 0) {
				return new Hit(key + " texel " + texel, null, null);
			}
			through.append(key).append(" > ");
			after = nearest;
		}
	}

	private static String key(int block, int piece, int face) {
		return "[" + block + "," + piece + "," + face + "]";
	}

	/** Where a ray goes into a box from outside: how far, and through which face. */
	private static double @Nullable [] enter(Box box, Vec3 from, Vec3 ray) {
		double[] low = {box.y0(), box.z0(), box.x0()};
		double[] high = {box.y1(), box.z1(), box.x1()};
		double[] start = {from.y, from.z, from.x};
		double[] along = {ray.y, ray.z, ray.x};
		double in = Double.NEGATIVE_INFINITY;
		double out = Double.POSITIVE_INFINITY;
		int face = -1;
		for (int axis = 0; axis < 3; axis++) {
			if (along[axis] == 0) {
				if (start[axis] <= low[axis] || start[axis] >= high[axis]) {
					return null;
				}
				continue;
			}
			boolean up = along[axis] > 0;
			double near = ((up ? low[axis] : high[axis]) - start[axis]) / along[axis];
			double far = ((up ? high[axis] : low[axis]) - start[axis]) / along[axis];
			if (near > in) {
				in = near;
				face = 2 * axis + (up ? 0 : 1);
			}
			out = Math.min(out, far);
		}
		return in < out && in > 0 ? new double[] {in, face} : null;
	}

	/** The pixels whose neighbours all show the same face: an edge moves with the camera, and is no flicker. */
	private static boolean[] inside(Hit[] shown, int width, int height) {
		boolean[] inside = new boolean[shown.length];
		for (int y = 1; y < height - 1; y++) {
			for (int x = 1; x < width - 1; x++) {
				String key = shown[y * width + x].key;
				boolean same = true;
				for (int dy = -1; dy <= 1 && same; dy++) {
					for (int dx = -1; dx <= 1 && same; dx++) {
						same = shown[(y + dy) * width + x + dx].key.equals(key);
					}
				}
				inside[y * width + x] = same;
			}
		}
		return inside;
	}

	private static Vec3 middle(Placed placed, Box box, int face) {
		MicroGeometry.Corner a = MicroGeometry.corner(box, face, 0);
		MicroGeometry.Corner c = MicroGeometry.corner(box, face, 2);
		return new Vec3(placed.pos.getX() + (a.x() + c.x()) / 2.0, placed.pos.getY() + (a.y() + c.y()) / 2.0, placed.pos.getZ() + (a.z() + c.z()) / 2.0);
	}

	private static Eye eye(ClientGameTestContext context) {
		return context.computeOnClient(client -> new Eye(client.gameRenderer.mainCamera().position(),
				client.gameRenderer.mainCamera().getViewRotationProjectionMatrix(new Matrix4f()).invert(),
				new Vector3f(client.gameRenderer.mainCamera().forwardVector())));
	}

	private static int[] pixel(ClientGameTestContext context, Vec3 place, BufferedImage image) {
		Vec3 ndc = context.computeOnClient(client -> client.gameRenderer.projectPointToScreen(place));
		return new int[] {(int) Math.floor((ndc.x + 1) / 2 * image.getWidth()), (int) Math.floor((1 - ndc.y) / 2 * image.getHeight())};
	}

	/** The colour it is most like, whatever the shade: the sides of a block are darker than its top. */
	private String nearest(int[] rgb) {
		String best = SKY;
		double most = -1;
		for (Map.Entry<String, int[]> colour : colours.entrySet()) {
			int[] of = colour.getValue();
			double like = (rgb[0] * of[0] + rgb[1] * of[1] + rgb[2] * of[2]) / (length(rgb) * length(of));
			if (like > most) {
				most = like;
				best = colour.getKey();
			}
		}
		return best;
	}

	private static double length(int[] rgb) {
		return Math.max(1, Math.sqrt(rgb[0] * rgb[0] + rgb[1] * rgb[1] + rgb[2] * rgb[2]));
	}

	private static int[] rgb(int argb) {
		return new int[] {argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF};
	}

	private static int[] average(BufferedImage image, int x, int y, int reach) {
		int[] sum = new int[3];
		for (int dy = -reach; dy <= reach; dy++) {
			for (int dx = -reach; dx <= reach; dx++) {
				int[] rgb = rgb(image.getRGB(x + dx, y + dy));
				for (int i = 0; i < 3; i++) {
					sum[i] += rgb[i];
				}
			}
		}
		int count = (2 * reach + 1) * (2 * reach + 1);
		return new int[] {sum[0] / count, sum[1] / count, sum[2] / count};
	}

	private static int[] glassTexture(Minecraft client) {
		try (InputStream in = client.getResourceManager().open(Identifier.withDefaultNamespace("textures/block/glass.png"));
				NativeImage image = NativeImage.read(in)) {
			if (image.getWidth() != 16 || image.getHeight() != 16) {
				throw new AssertionError("the glass is not 16 x 16");
			}
			return image.getPixels();
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	private static BufferedImage shot(ClientGameTestContext context, String name) {
		try {
			return ImageIO.read(context.takeScreenshot(name).toFile());
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	private static void lookFrom(ClientGameTestContext context, TestSingleplayerContext world, Vec3 eye, Vec3 at) {
		Vec3 ray = at.subtract(eye);
		double yaw = Math.toDegrees(Math.atan2(-ray.x, ray.z));
		double pitch = -Math.toDegrees(Math.atan2(ray.y, Math.hypot(ray.x, ray.z)));
		stand(context, world, eye, yaw, pitch);
	}

	private static void stand(ClientGameTestContext context, TestSingleplayerContext world, Vec3 eye, double yaw, double pitch) {
		world.getServer().runCommand(String.format(Locale.ROOT, "tp @a %.4f %.4f %.4f %.3f %.3f", eye.x, eye.y - EYE_HEIGHT, eye.z, yaw, pitch));
		settle(context, world);
	}

	private static void settle(ClientGameTestContext context, TestSingleplayerContext world) {
		context.waitTicks(10);
		world.getConnection().waitForChunksRender(false);
		context.waitTicks(25);
	}

	// ---- the item, in the hotbar ----

	private void item(ClientGameTestContext context, TestSingleplayerContext world) {
		BufferedImage[] shots = hotbar(context, world, "micro-item", ITEMS.stream().map(item -> item.split(" "))
				.map(words -> "microblock[good-old-times:microblock={shape:\"" + words[0] + "\",material:\"" + words[1] + "\"}]").toList());
		List<String> wrong = itemsWrong(shots[0], shots[1]);
		// A model that draws nothing leaves the picture without items: the same check must refuse every one.
		List<String> empty = itemsWrong(shots[0], shots[0]);
		report("item.wrong", wrong.toString());
		report("item.withAnEmptyModel", empty.size() == ITEMS.size() ? "red" : "blind");
		report("item", wrong.isEmpty() ? "pass" : "fail");
	}

	/** A bare red alloy wire is red and a jacketed one shows its jacket: {@code wireItems=pass}. */
	private void wireItems(ClientGameTestContext context, TestSingleplayerContext world) {
		BufferedImage[] shots = hotbar(context, world, "micro-wire-item",
				List.of("red_alloy_wire", "jacketed_wire[good-old-times:microblock={shape:\"cover_1\",material:\"lime_wool\"}]"));
		List<String> wrong = wireItemsWrong(shots[0], shots[1]);
		report("wireItems.wrong", wrong.toString());
		report("wireItems.withAnEmptyModel", wireItemsWrong(shots[0], shots[0]).size() == 2 ? "red" : "blind");
		report("wireItems", wrong.isEmpty() ? "pass" : "fail");
	}

	private List<String> wireItemsWrong(BufferedImage without, BufferedImage with) {
		List<String> wrong = new ArrayList<>();
		for (int slot = 0; slot < 2; slot++) {
			int left = with.getWidth() / 2 + (-90 + 20 * (slot + 1) + 2) * ITEM_SCALE;
			int top = with.getHeight() - 19 * ITEM_SCALE;
			int drawn = 0;
			int inItsColour = 0;
			for (int y = top; y < top + 16 * ITEM_SCALE; y++) {
				for (int x = left; x < left + 16 * ITEM_SCALE; x++) {
					int[] rgb = rgb(with.getRGB(x, y));
					if (isChanged(rgb(without.getRGB(x, y)), rgb, ITEM_CHANGED)) {
						drawn++;
						if (slot == 0 ? isRed(rgb) : nearest(rgb).equals("lime_wool")) {
							inItsColour++;
						}
					}
				}
			}
			String found = (slot == 0 ? "bare: " : "jacketed: ") + drawn + " pixels, " + inItsColour + " in its colour";
			System.out.println("MICRO wire item " + found);
			// The ends of the jacket show the wire.
			if (drawn < FEWEST_WIRE_PIXELS || inItsColour < (slot == 0 ? IN_ITS_COLOUR : JACKET_SHARE) * drawn) {
				wrong.add(found);
			}
		}
		return wrong;
	}

	/** The picture of the screen without items and with these ones in the slots after the first. */
	private static BufferedImage[] hotbar(ClientGameTestContext context, TestSingleplayerContext world, String name, List<String> items) {
		world.getServer().runCommand("gamemode creative @a");
		stand(context, world, ITEM_CAMERA, 180, -40);
		int scale = context.computeOnClient(client -> {
			client.gui.hud.toggle();
			int before = client.getWindow().getGuiScale();
			client.getWindow().setGuiScale(ITEM_SCALE);
			return before;
		});
		context.waitTicks(20);
		BufferedImage without = shot(context, name + "-none");
		for (int i = 0; i < items.size(); i++) {
			world.getServer().runCommand("item replace entity @a hotbar." + (i + 1) + " with good-old-times:" + items.get(i));
		}
		context.waitTicks(40);
		BufferedImage with = shot(context, name);
		context.runOnClient(client -> {
			client.gui.hud.toggle();
			client.getWindow().setGuiScale(scale);
		});
		world.getServer().runCommand("clear @a");
		world.getServer().runCommand("gamemode spectator @a");
		return new BufferedImage[] {without, with};
	}

	private List<String> itemsWrong(BufferedImage without, BufferedImage with) {
		List<String> wrong = new ArrayList<>();
		for (int i = 0; i < ITEMS.size(); i++) {
			String material = ITEMS.get(i).split(" ")[1];
			// The 16 x 16 of the slot, as the game places them.
			int left = with.getWidth() / 2 + (-90 + 20 * (i + 1) + 2) * ITEM_SCALE;
			int top = with.getHeight() - 19 * ITEM_SCALE;
			int size = 16 * ITEM_SCALE;
			int drawn = 0;
			int inItsColour = 0;
			for (int y = top; y < top + size; y++) {
				for (int x = left; x < left + size; x++) {
					if (isChanged(rgb(without.getRGB(x, y)), rgb(with.getRGB(x, y)), ITEM_CHANGED)) {
						drawn++;
						if (nearest(rgb(with.getRGB(x, y))).equals(material)) {
							inItsColour++;
						}
					}
				}
			}
			int centre = with.getRGB(left + size / 2, top + size / 2);
			boolean solid = isChanged(rgb(without.getRGB(left + size / 2, top + size / 2)), rgb(centre), ITEM_CHANGED);
			boolean seeThrough = material.equals(GLASS) || ITEMS.get(i).startsWith("hollow");
			System.out.println("MICRO item " + ITEMS.get(i) + ": " + drawn + " pixels, " + inItsColour + " in its colour, centre " + (solid ? "drawn" : "open"));
			if (drawn < FEWEST_ITEM_PIXELS || solid == seeThrough || !material.equals(GLASS) && inItsColour < IN_ITS_COLOUR * drawn) {
				wrong.add(ITEMS.get(i) + ": " + drawn + " pixels, " + inItsColour + " in its colour, centre " + (solid ? "drawn" : "open"));
			}
		}
		return wrong;
	}

	private static boolean isChanged(int[] a, int[] b, int by) {
		return Math.abs(a[0] - b[0]) > by || Math.abs(a[1] - b[1]) > by || Math.abs(a[2] - b[2]) > by;
	}

	// ---- 3: 10,000 of them ----

	private void cost(ClientGameTestContext context, TestSingleplayerContext world) {
		stand(context, world, FIELD_CAMERA, 0, FIELD_PITCH);
		world.getServer().runCommand("forceload add 0 0 " + (SIDE - 1) + " " + (SIDE - 1));
		world.getServer().waitFor(server -> server.overworld().hasChunksAt(0, 0, SIDE - 1, SIDE - 1));
		world.getServer().runOnServer(server -> forEachPosition((pos, i) ->
				server.overworld().setBlock(pos.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)));
		context.waitFor(client -> hasArrived(client, "ground"), ROUND_TICKS);
		settle(context, world);

		report("load.before", load());
		List<TreeMap<Integer, MicroPart>> parts = fieldParts();
		for (String scene : List.of("empty", "bars", "micro")) {
			time(context, world, scene, parts);
		}
		Map<String, List<Round>> rounds = new LinkedHashMap<>();
		Map<String, Integer> faces = new LinkedHashMap<>();
		for (int i = 0; i < ROUNDS; i++) {
			// The order turns, so that neither scene always follows the other.
			for (String scene : i % 2 == 0 ? List.of("empty", "bars", "micro") : List.of("empty", "micro", "bars")) {
				rounds.computeIfAbsent(scene, unused -> new ArrayList<>()).add(time(context, world, scene, parts));
				faces.computeIfAbsent(scene, unused -> context.computeOnClient(client -> facesDrawn(client, parts)));
			}
		}
		shot(context, "micro-cost");
		// For information: the game's slabs, which hide each other's sides and the ground.
		time(context, world, "slabs", parts);
		rounds.put("slabs", List.of(time(context, world, "slabs", parts)));
		faces.put("slabs", context.computeOnClient(client -> facesDrawn(client, parts)));
		report("load.after", load());
		judge(context, rounds, faces);
	}

	private static Round time(ClientGameTestContext context, TestSingleplayerContext world, String scene, List<TreeMap<Integer, MicroPart>> parts) {
		Round timed = context.computeOnClient(client -> {
			Set<SectionMesh> before = Collections.newSetFromMap(new IdentityHashMap<>());
			fieldSections(client).forEach(section -> before.add(section.getSectionMesh()));
			return new Round(scene, !hasArrived(client, scene), before);
		});
		round = timed;
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			forEachPosition((pos, i) -> {
				if (scene.equals("micro")) {
					place(level, pos, parts.get(i));
				} else {
					level.setBlock(pos, gameBlock(scene).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				}
			});
			timed.filled = System.nanoTime();
		});
		context.waitFor(client -> timed.done, ROUND_TICKS);
		round = null;
		for (int i = 0; i < BUILDS; i++) {
			context.runOnClient(client -> timed.building += buildAll(client));
			context.waitTicks(2);
		}
		world.getConnection().waitForChunksRender(false);
		return timed;
	}

	private static Block gameBlock(String scene) {
		return switch (scene) {
			case "slabs" -> Blocks.STONE_SLAB;
			case "bars" -> Blocks.IRON_BARS;
			default -> Blocks.AIR;
		};
	}

	/** Builds every section of the field here and now, as the game does for a block the player changed; in nanoseconds. */
	private static long buildAll(Minecraft client) {
		List<SectionRenderDispatcher.RenderSection> sections = fieldSections(client);
		long from = System.nanoTime();
		RenderRegionCache regions = new RenderRegionCache();
		for (SectionRenderDispatcher.RenderSection section : sections) {
			section.compileSync(regions.createRegion(client.level, section.getSectionNode()));
		}
		return System.nanoTime() - from;
	}

	private void judge(ClientGameTestContext context, Map<String, List<Round>> rounds, Map<String, Integer> faces) {
		String renderer = context.computeOnClient(client -> RenderSystem.getDevice().getDeviceInfo().backendName() + ", "
				+ RenderSystem.getDevice().getDeviceInfo().name());
		int limit = context.computeOnClient(client -> client.getFramerateLimitTracker().getFramerateLimit());
		report("backend", renderer);
		String name = renderer.toLowerCase(Locale.ROOT);
		report("rendering", name.contains("llvmpipe") || name.contains("softpipe") || name.contains("lavapipe")
				? "software (" + renderer + "): the frame time is mostly pixels filled and hides part of the vertex cost; the mesh ratio and the face counts follow the geometry"
				: "hardware (" + renderer + ")");
		report("frameLimit", limit + (limit >= UNLIMITED_FRAMES ? " (none)" : ""));

		List<String> wrong = new ArrayList<>();
		int sections = (SIDE + 15 >> 4) * (SIDE + 15 >> 4);
		report("sectionsHoldingThem", String.valueOf(sections));
		faces.forEach((scene, count) -> report("faces." + scene, count + " drawn after culling, the ground's included"));
		rounds.forEach((scene, of) -> {
			report(scene + ".frame", spread(of, Round::frameMillis));
			report(scene + ".mesh", spread(of, Round::meshMillis));
			report(scene + ".untilBuilt", spread(of, Round::untilBuiltMillis));
			report(scene + ".sections", "in view " + of.stream().map(one -> one.sectionsInView).toList() + ", built " + of.stream().map(one -> one.sectionsBuilt).toList());
			if (of.stream().anyMatch(one -> one.sectionsBuilt < sections)) {
				wrong.add(scene + " did not build all of the " + sections + " sections");
			}
		});
		for (double period : new double[] {1000.0 / limit, IDLE_PERIOD}) {
			for (String scene : List.of("bars", "micro")) {
				if (allNear(rounds.get("empty"), period) && allNear(rounds.get(scene), period)) {
					wrong.add("empty and " + scene + " sit at the frame cap of " + period + " ms");
				}
			}
		}
		for (String scene : List.of("bars", "micro")) {
			if (unsteady(rounds.get(scene), Round::frameMillis)) {
				wrong.add("invalid: the frame times of " + scene + " differ by more than 25%");
			}
			if (unsteady(rounds.get(scene), Round::meshMillis)) {
				wrong.add("invalid: the mesh times of " + scene + " differ by more than 25%");
			}
		}
		ratio("frame", rounds, Round::frameMillis, MOST, wrong);
		ratio("mesh", rounds, Round::meshMillis, MOST_TO_BUILD, wrong);
		// Read once per frame, so its rounds are not asked to agree; its ratio is held to the limit of the frame.
		ratio("untilBuilt", rounds, Round::untilBuiltMillis, MOST, wrong);
		double empty = median(rounds.get("empty"), Round::frameMillis);
		report("info.frameOverEmpty", String.format(Locale.ROOT, "bars %.2f ms, micro %.2f ms, slabs %.2f ms", median(rounds.get("bars"), Round::frameMillis) - empty,
				median(rounds.get("micro"), Round::frameMillis) - empty, median(rounds.get("slabs"), Round::frameMillis) - empty));
		report("cost.why", wrong.toString());
		report("cost", wrong.isEmpty() ? "pass" : "fail");
	}

	private void ratio(String name, Map<String, List<Round>> rounds, ToDoubleFunction<Round> value, double most, List<String> wrong) {
		double ratio = median(rounds.get("micro"), value) / median(rounds.get("bars"), value);
		report("ratio." + name, String.format(Locale.ROOT, "%.3f", ratio));
		if (!(ratio <= most)) {
			wrong.add(name + " ratio " + ratio);
		}
	}

	private static double median(List<Round> rounds, ToDoubleFunction<Round> value) {
		double[] sorted = rounds.stream().mapToDouble(value).sorted().toArray();
		return sorted[sorted.length / 2];
	}

	private static String spread(List<Round> rounds, ToDoubleFunction<Round> value) {
		double[] all = rounds.stream().mapToDouble(value).toArray();
		double least = Arrays.stream(all).min().orElseThrow();
		double most = Arrays.stream(all).max().orElseThrow();
		return String.format(Locale.ROOT, "median %.2f ms, spread %.0f%%, rounds %s", median(rounds, value), (most / least - 1) * 100,
				Arrays.stream(all).mapToObj(one -> String.format(Locale.ROOT, "%.2f", one)).toList());
	}

	private static boolean allNear(List<Round> rounds, double period) {
		return rounds.stream().allMatch(one -> nearCap(one.frameMillis(), period));
	}

	private static String load() {
		try {
			return Files.readString(Path.of("/proc/loadavg")).trim();
		} catch (IOException exception) {
			return "unknown";
		}
	}

	private static boolean nearCap(double millis, double period) {
		return Math.abs(millis - period) <= period * AT_A_CAP;
	}

	private static boolean unsteady(List<Round> rounds, ToDoubleFunction<Round> value) {
		double[] all = rounds.stream().mapToDouble(value).toArray();
		double least = Arrays.stream(all).min().orElseThrow();
		return Arrays.stream(all).max().orElseThrow() - least > UNSTEADY * least;
	}

	/** One part for each position: the six kinds and the materials, mixed the same way in every run. */
	private static List<TreeMap<Integer, MicroPart>> fieldParts() {
		String[] shapes = {"cover_1", "cover_2", "strip_2", "corner_2", "hollow_1", "column_1"};
		int[] first = {0, 0, 14, 6, 0, 26};
		int[] places = {6, 6, 12, 8, 6, 3};
		Random random = new Random(SEED);
		List<TreeMap<Integer, MicroPart>> parts = new ArrayList<>();
		for (int i = 0; i < POSITIONS; i++) {
			int kind = random.nextInt(shapes.length);
			String material = FIELD_MATERIALS.get(random.nextInt(FIELD_MATERIALS.size()));
			parts.add(new TreeMap<>(Map.of(first[kind] + random.nextInt(places[kind]), part(shapes[kind], material))));
		}
		return parts;
	}

	/** What the field and its ground draw, counted the same way in every scene: a face the neighbour hides does not count. */
	private static int facesDrawn(Minecraft client, List<TreeMap<Integer, MicroPart>> parts) {
		int[] faces = new int[1];
		forEachPosition((pos, i) -> {
			faces[0] += modelFaces(client, pos.below());
			if (client.level.getBlockState(pos).is(RedPowerMicro.BLOCK)) {
				for (Piece piece : pieces(parts.get(i))) {
					for (int face = 0; face < 6; face++) {
						if ((piece.faces() & 1 << face) != 0
								&& (!MicroGeometry.isOnTheSide(piece.box(), face) || isShown(client, pos, Direction.from3DDataValue(face)))) {
							faces[0]++;
						}
					}
				}
			} else {
				faces[0] += modelFaces(client, pos);
			}
		});
		return faces[0];
	}

	private static int modelFaces(Minecraft client, BlockPos pos) {
		BlockState state = client.level.getBlockState(pos);
		if (state.isAir()) {
			return 0;
		}
		List<BlockStateModelPart> parts = new ArrayList<>();
		client.getModelManager().getBlockStateModelSet().get(state).collectParts(RandomSource.create(0), parts);
		int faces = 0;
		for (BlockStateModelPart part : parts) {
			faces += part.getQuads(null).size();
			for (Direction direction : Direction.values()) {
				if (isShown(client, pos, direction)) {
					faces += part.getQuads(direction).size();
				}
			}
		}
		return faces;
	}

	private static boolean isShown(Minecraft client, BlockPos pos, Direction direction) {
		return Block.shouldRenderFace(client.level.getBlockState(pos), client.level.getBlockState(pos.relative(direction)), direction);
	}

	private static boolean hasArrived(Minecraft client, String scene) {
		boolean[] all = {true};
		forEachPosition((pos, i) -> all[0] = all[0] && switch (scene) {
			case "micro" -> client.level.getBlockEntity(pos) instanceof MicroHostBlockEntity host && !host.isEmpty();
			case "ground" -> client.level.getBlockState(pos.below()).is(Blocks.STONE);
			default -> client.level.getBlockState(pos).is(gameBlock(scene));
		});
		return all[0];
	}

	private static List<SectionRenderDispatcher.RenderSection> fieldSections(Minecraft client) {
		List<SectionRenderDispatcher.RenderSection> sections = new ArrayList<>();
		for (int x = 0; x < SIDE; x += 16) {
			for (int z = 0; z < SIDE; z += 16) {
				sections.add(client.levelRenderer.viewArea().getRenderSectionAt(new BlockPos(x, FIELD_SECTION_Y, z)));
			}
		}
		return sections;
	}

	private interface AtPosition {
		void run(BlockPos pos, int index);
	}

	private static void forEachPosition(AtPosition action) {
		for (int i = 0; i < POSITIONS; i++) {
			action.run(FIELD.offset(i % SIDE, 0, i / SIDE), i);
		}
	}

	// ---- the result ----

	private void report(String name, String value) {
		results.put(name, value);
		System.out.println("MICRO " + name + "=" + value);
	}

	private static void deleteResult() {
		try {
			Files.deleteIfExists(RESULT);
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	private void writeResult() {
		List<String> lines = new ArrayList<>();
		results.forEach((name, value) -> lines.add(name + "=" + value));
		try {
			Files.write(RESULT, lines, StandardCharsets.UTF_8);
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}
}
