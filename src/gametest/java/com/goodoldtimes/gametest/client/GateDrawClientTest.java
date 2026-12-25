package com.goodoldtimes.gametest.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.imageio.ImageIO;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.redpower.GateGeometry;
import com.goodoldtimes.client.redpower.GateGeometry.Held;
import com.goodoldtimes.client.redpower.GateGeometry.Look;
import com.goodoldtimes.client.redpower.GateGeometry.Models;
import com.goodoldtimes.client.redpower.GateGeometry.Picture;
import com.goodoldtimes.client.redpower.GateGeometry.Point;
import com.goodoldtimes.client.redpower.GateGeometry.Quad;
import com.goodoldtimes.redpower.GateCore;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostBlockEntity.CoreRenderData;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.RedPowerLogic;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.logic.GateParts;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.renderer.chunk.SectionMesh;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The drawing of RedPower's gates on a real client: a placed gate shows its own plate, the pointer moves, an array cell
 * follows what is beside it in the next section, and every gate has a picture as an item. Every value goes to
 * {@code gate-draw.txt}, written only once all has run.
 */
public class GateDrawClientTest implements FabricClientGameTest {
	private static final Path RESULT = Path.of("gate-draw.txt");
	private static final double EYE_HEIGHT = 1.62;
	/** The last block of its section toward east: the one beside it lies in the next section. */
	private static final BlockPos CELL = new BlockPos(15, 100, 0);
	private static final BlockPos BESIDE = CELL.east();
	private static final int DOWN = Direction.DOWN.get3DDataValue();
	/** On the floor: FRONT north and RIGHT east; and FRONT east, a quarter turn from it. */
	private static final int RAISED_WIRE_EAST = 3;
	private static final int ACROSS = 0;
	private static final int SHEET = 256;
	private static final int TILE = 16;
	/** Per channel: the same colour, and one plainly different. */
	private static final int LIKE = 20;
	private static final int UNLIKE = 60;
	/** Of the pixels that tell a plate from the same one turned round: the torches hide some of them. */
	private static final double MOST_OF_THEM = 0.7;
	private static final double FEW_OF_THEM = 0.3;
	private static final int FEWEST_THAT_TELL = 20;
	private static final int CHANGED = 24;
	/** Per channel: the grain of the stone, less than what the light of the directions takes away. */
	private static final int SAME_SHADE = 14;
	private static final int ITEM_CHANGED = 9;
	/** Two pictures of what did not change differ in fewer pixels than this. */
	private static final int STILL = 12;
	private static final int ITEM_SCALE = 2;
	/** The slots of the hotbar after the first, and the fewest pixels of an item, of 32 x 32: a plate is flat. */
	private static final int SLOTS = 8;
	private static final int FEWEST_ITEM_PIXELS = 200;
	/** Its item has no lit torch, and the red of its plate is elsewhere with every other turn. */
	private static final GateKind SHOWN = GateKind.SYNCHRONIZER;
	private static final int DUST_TICKS = 200;
	private static final Vec3 ITEM_CAMERA = new Vec3(0.5, -60 + EYE_HEIGHT, -20.5);

	private final Map<String, String> results = new LinkedHashMap<>();

	@Override
	public void runTest(ClientGameTestContext context) {
		writeResult(false);
		context.runOnClient(client -> client.options.cloudStatus().set(CloudStatus.OFF));
		boolean hudWasShown = context.computeOnClient(client -> !client.gui.hud.isHidden());
		if (hudWasShown) {
			context.runOnClient(client -> client.gui.hud.toggle());
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("gamemode spectator @a");
			world.getServer().runOnServer(server -> {
				for (BlockPos pos : List.of(CELL, BESIDE)) {
					server.overworld().setBlock(pos.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
				}
			});
			aLitTorchGivesRedDust(context, world);
			// From here on the dust would be in the pictures.
			context.runOnClient(client -> client.options.particles().set(ParticleStatus.MINIMAL));
			aPlacedGateShowsItsPlate(context, world);
			thePointerMoves(context, world);
			thePointerIsAsBrightOnEveryFace(context, world);
			aCellFollowsItsNeighbour(context, world);
			anItemIsTurnedForWhereItIsSeen(context, world);
			everyGateHasAnItem(context, world);
		} finally {
			if (hudWasShown) {
				context.runOnClient(client -> client.gui.hud.toggle());
			}
		}
		writeResult(true);
		if (results.containsValue("fail")) {
			throw new AssertionError("checks failed: " + results);
		}
	}

	// ---- the red dust ----

	/** The toggle latch has a lit torch, and the randomizer has none. */
	private void aLitTorchGivesRedDust(ClientGameTestContext context, TestSingleplayerContext world) {
		int[] particles = new int[2];
		List<GateKind> kinds = List.of(GateKind.RANDOMIZER, GateKind.TOGGLE_LATCH);
		for (int i = 0; i < particles.length; i++) {
			place(world, CELL, kinds.get(i), RAISED_WIRE_EAST);
			lookFrom(context, world, Vec3.atLowerCornerOf(CELL).add(0.5, 2.2, 0.51), Vec3.atLowerCornerOf(CELL).add(0.5, 0.125, 0.5));
			for (int tick = 0; tick < DUST_TICKS && particles[i] == 0; tick++) {
				context.waitTick();
				particles[i] = Integer.parseInt(context.computeOnClient(client -> client.particleEngine.countParticles()).replaceFirst(".*T ", "").trim());
			}
			clear(world, CELL);
		}
		report("dust", "without a torch " + particles[0] + ", with a lit one " + particles[1]);
		report("aLitTorchGivesRedDust", particles[0] == 0 && particles[1] > 0 ? "pass" : "fail");
	}

	// ---- the plate ----

	/** The pixels of the plate's tile are on the plate where the geometry puts them, and not where it puts those of the gate turned round. */
	private void aPlacedGateShowsItsPlate(ClientGameTestContext context, TestSingleplayerContext world) {
		boolean right = true;
		for (GateKind kind : List.of(GateKind.OR, GateKind.PULSE_FORMER)) {
			place(world, CELL, kind, RAISED_WIRE_EAST);
			lookFrom(context, world, Vec3.atLowerCornerOf(CELL).add(0.5, 2.2, 0.51), Vec3.atLowerCornerOf(CELL).add(0.5, 0.125, 0.5));
			BufferedImage image = shot(context, "gate-" + kind.id());
			double shown = plateShare(context, image, RAISED_WIRE_EAST);
			double turnedRound = plateShare(context, image, RAISED_WIRE_EAST + 2 & 3);
			report("plate." + kind.id(), String.format(Locale.ROOT, "%.3f, turned round %.3f", shown, turnedRound));
			right &= shown >= MOST_OF_THEM && turnedRound <= FEW_OF_THEM;
			clear(world, CELL);
		}
		report("aPlacedGateShowsItsPlate", right ? "pass" : "fail");
	}

	/** The share that the screen shows at its place, of the pixels of the plate's picture that are another in the picture turned round. */
	private static double plateShare(ClientGameTestContext context, BufferedImage image, int rotation) {
		GateCore.View view = view(context, CELL);
		Look look = new Look(view.kind(), view.inputs(), view.outputs(), view.flags(), view.config(), view.count(), view.max(), view.strengths(), view.bus());
		Quad top = GateGeometry.placed(look, DOWN, rotation, false, false, new Models(Map.of(), Map.of())).stream()
				.filter(quad -> quad.picture().ordinal() <= Picture.SENSOR.ordinal() && quad.points().stream().allMatch(point -> Math.abs(point.y() - 0.125) < 1e-6))
				.findFirst().orElseThrow();
		int[] sheet = texture(context, top.picture().name().toLowerCase(Locale.ROOT).replace("_", ""));
		Point a = top.points().get(0);
		Point b = top.points().get(1);
		Point c = top.points().get(2);
		Point d = top.points().get(3);
		int like = 0;
		int telling = 0;
		for (int row = 0; row < TILE; row++) {
			for (int column = 0; column < TILE; column++) {
				double s = (column + 0.5) / TILE;
				double t = (row + 0.5) / TILE;
				double u = a.u() + s * (b.u() - a.u()) + t * (d.u() - a.u());
				double v = a.v() + s * (b.v() - a.v()) + t * (d.v() - a.v());
				Vec3 at = new Vec3(a.x() + s * (b.x() - a.x()) + t * (d.x() - a.x()), a.y(), a.z() + s * (b.z() - a.z()) + t * (d.z() - a.z()));
				int[] expected = rgb(sheet[(int) (v * SHEET) * SHEET + (int) (u * SHEET)]);
				double oppositeU = a.u() + c.u() - u;
				double oppositeV = a.v() + c.v() - v;
				if (!isChanged(expected, rgb(sheet[(int) (oppositeV * SHEET) * SHEET + (int) (oppositeU * SHEET)]), UNLIKE)) {
					continue;
				}
				telling++;
				int[] pixel = pixel(context, Vec3.atLowerCornerOf(CELL).add(at), image);
				if (!isChanged(average(image, pixel[0], pixel[1], 1), expected, LIKE)) {
					like++;
				}
			}
		}
		if (telling < FEWEST_THAT_TELL) {
			throw new AssertionError(view.kind().id() + ": only " + telling + " pixels tell the plate from the same one turned round");
		}
		return like / (double) telling;
	}

	// ---- the pointer ----

	/** With the world held still, the pointer of a sequencer is elsewhere at another time of the day, and only it. */
	private void thePointerMoves(ClientGameTestContext context, TestSingleplayerContext world) {
		place(world, CELL, GateKind.SEQUENCER, RAISED_WIRE_EAST);
		lookFrom(context, world, Vec3.atLowerCornerOf(CELL).add(0.5, 2.4, 0.51), Vec3.atLowerCornerOf(CELL).add(0.5, 0.4, 0.5));
		world.getServer().runCommand("tick freeze");
		int interval = view(context, CELL).interval();
		// Two intervals more, and it points to BACK.
		int noon = pointsToFront(interval);
		BufferedImage[] shots = new BufferedImage[3];
		for (int i = 0; i < shots.length; i++) {
			world.getServer().runCommand("time set " + (noon + i % 2 * 2 * interval));
			context.waitTicks(20);
			shots[i] = shot(context, "gate-pointer-" + i);
		}
		world.getServer().runCommand("tick unfreeze");
		Vec3 axis = Vec3.atLowerCornerOf(CELL).add(0.5, 0.5, 0.5);
		boolean front = isChangedAt(context, shots[0], shots[1], axis.add(0, 0, -0.27));
		boolean back = isChangedAt(context, shots[0], shots[1], axis.add(0, 0, 0.27));
		boolean side = isChangedAt(context, shots[0], shots[1], axis.add(0.4, -0.37, 0.4));
		int again = differences(shots[0], shots[2], 0, 0, shots[0].getWidth(), shots[0].getHeight());
		report("pointer", "interval " + interval + ", front changed " + front + ", back changed " + back + ", the plate changed " + side
				+ ", pixels that did not come back " + again);
		report("thePointerMoves", front && back && !side && again < STILL ? "pass" : "fail");
		clear(world, CELL);
	}

	/** A time about noon at which the pointer of a sequencer points to FRONT: a whole number of rounds, less what it adds to the day. */
	private static int pointsToFront(int interval) {
		return 6000 / (4 * interval) * 4 * interval + Math.floorMod(-6000, 4 * interval);
	}

	/** The top of the pointer, at the same place of its picture, on the six faces: the light of the directions does not darken it. */
	private void thePointerIsAsBrightOnEveryFace(ClientGameTestContext context, TestSingleplayerContext world) {
		// Then every place has the full light, also under the stone that holds a gate.
		world.getServer().runCommand("effect give @a minecraft:night_vision infinite 0 true");
		// The stone below would be before the ceiling.
		clear(world, CELL.below());
		List<int[]> shades = new ArrayList<>();
		for (Direction face : Direction.values()) {
			world.getServer().runOnServer(server -> {
				server.overworld().setBlock(CELL.relative(face), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
				if (!MicroHostSwap.place(server.overworld(), CELL, RedPowerLogic.GATE_BLOCK, GateCore.of(GateKind.SEQUENCER, face.get3DDataValue(), 0))) {
					throw new AssertionError("the gate was refused on " + face);
				}
			});
			Vec3 middle = Vec3.atCenterOf(CELL);
			lookFrom(context, world, middle.add(face.getOpposite().getUnitVec3().scale(2)).add(0, 0, 1.0E-3), middle);
			world.getServer().runCommand("tick freeze");
			world.getServer().runCommand("time set " + pointsToFront(view(context, CELL).interval()));
			context.waitTicks(20);
			BufferedImage image = shot(context, "gate-pointer-on-" + face.getSerializedName());
			world.getServer().runCommand("tick unfreeze");
			// Its top is in the middle of the block; the torch hides the axis.
			Vec3 front = Direction.from3DDataValue(FaceFrame.worldFace(face.get3DDataValue(), 0, FaceFrame.FRONT)).getUnitVec3();
			int[] at = pixel(context, middle.add(front.scale(0.22)), image);
			shades.add(average(image, at[0], at[1], 2));
			clear(world, CELL);
			clear(world, CELL.relative(face));
		}
		world.getServer().runCommand("effect clear @a");
		world.getServer().runOnServer(server -> server.overworld().setBlock(CELL.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL));
		int[] stone = rgb(texture(context, Identifier.withDefaultNamespace("textures/block/smooth_stone.png"))[8 * TILE + 8]);
		boolean right = true;
		for (int[] shade : shades) {
			// Nine tenths of its picture, the original's own shade.
			right &= !isChanged(shade, new int[] {stone[0] * 9 / 10, stone[1] * 9 / 10, stone[2] * 9 / 10}, SAME_SHADE);
		}
		report("shades", "of " + Arrays.toString(stone) + ": " + shades.stream().map(Arrays::toString).toList());
		report("thePointerIsAsBrightOnEveryFace", right ? "pass" : "fail");
	}

	private static boolean isChangedAt(ClientGameTestContext context, BufferedImage before, BufferedImage after, Vec3 at) {
		int[] pixel = pixel(context, at, before);
		return isChanged(average(before, pixel[0], pixel[1], 1), average(after, pixel[0], pixel[1], 1), CHANGED);
	}

	// ---- the array cell and what is beside it, in the next section ----

	/**
	 * The raised wire of a cell comes down at its end, but not beside a cell in its way. Each time the block beside it, of
	 * another section, comes, turns, becomes another gate or goes, the end is as expected, and the picture of the cell is
	 * the one that building every section again gives.
	 */
	private void aCellFollowsItsNeighbour(ClientGameTestContext context, TestSingleplayerContext world) {
		place(world, CELL, GateKind.NULL_CELL, RAISED_WIRE_EAST);
		Vec3 corner = Vec3.atLowerCornerOf(CELL);
		// From the west of it: the posts of wood are not in front of the end.
		lookFrom(context, world, corner.add(-0.6, 1, -1.6), corner.add(0.6, 0.35, 0.44));
		List<String> wrong = new ArrayList<>();
		int[] down = end(context, shot(context, "gate-cell-alone"));
		step(context, world, "placed", false, down, wrong, () -> place(world, BESIDE, GateKind.NULL_CELL, RAISED_WIRE_EAST));
		step(context, world, "turned", true, down, wrong, () -> turn(world, ACROSS));
		step(context, world, "turned back", false, down, wrong, () -> turn(world, RAISED_WIRE_EAST));
		step(context, world, "another gate", true, down, wrong, () -> world.getServer().runOnServer(server -> {
			// Within one tick: the client sees the same block with another core.
			server.overworld().setBlock(BESIDE, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			put(server.overworld(), BESIDE, GateKind.RANDOMIZER, RAISED_WIRE_EAST);
		}));
		step(context, world, "another cell", false, down, wrong, () -> world.getServer().runOnServer(server -> {
			server.overworld().setBlock(BESIDE, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			put(server.overworld(), BESIDE, GateKind.INVERT_CELL, RAISED_WIRE_EAST);
		}));
		step(context, world, "taken away", true, down, wrong, () -> clear(world, BESIDE));
		report("cell.wrong", "the end " + Arrays.toString(down) + ", " + wrong);
		report("aCellFollowsItsNeighbour", wrong.isEmpty() ? "pass" : "fail");
		clear(world, CELL);
	}

	private static void step(ClientGameTestContext context, TestSingleplayerContext world, String what, boolean comesDown, int[] down, List<String> wrong,
			Runnable change) {
		SectionMesh before = mesh(context);
		change.run();
		settle(context, world);
		BufferedImage image = shot(context, "gate-cell-" + what.replace(' ', '-'));
		int[] end = end(context, image);
		if (isChanged(end, down, CHANGED) == comesDown) {
			wrong.add(what + ": the end is " + Arrays.toString(end));
		}
		if (mesh(context) == before) {
			wrong.add(what + ": the section of the cell was not built again");
		}
		context.runOnClient(client -> client.levelExtractor.allChanged());
		settle(context, world);
		int differences = differences(image, shot(context, "gate-cell-again"), 0, 0, image.getWidth(), image.getHeight());
		if (differences >= STILL) {
			wrong.add(what + ": " + differences + " pixels are others once everything is built again");
		}
	}

	/** The colour where the raised wire comes down, on the side of the cell beside, seen from the north. */
	private static int[] end(ClientGameTestContext context, BufferedImage image) {
		int[] at = pixel(context, Vec3.atLowerCornerOf(CELL).add(15 / 16.0, 0.4, 0.4375), image);
		return average(image, at[0], at[1], 1);
	}

	private static SectionMesh mesh(ClientGameTestContext context) {
		return context.computeOnClient(client -> client.levelRenderer.viewArea().getRenderSectionAt(CELL).getSectionMesh());
	}

	private static void turn(TestSingleplayerContext world, int rotation) {
		world.getServer().runOnServer(server -> ((MicroHostBlockEntity) server.overworld().getBlockEntity(BESIDE)).rotate(DOWN, false, rotation));
	}

	// ---- the items ----

	/**
	 * A gate shown by a display entity in each way of holding an item, seen from over its plate: the red of its picture is
	 * where {@link Held} puts it, and less so with every other turn.
	 */
	private void anItemIsTurnedForWhereItIsSeen(ClientGameTestContext context, TestSingleplayerContext world) {
		Map<String, Held> ways = new LinkedHashMap<>();
		ways.put("gui", Held.SLOT);
		ways.put("thirdperson_righthand", Held.THIRD_PERSON);
		ways.put("firstperson_righthand", Held.ELSEWHERE);
		ways.put("ground", Held.ELSEWHERE);
		Vec3 middle = Vec3.atCenterOf(CELL.above(4));
		JsonObject display = display(context);
		boolean right = true;
		for (Map.Entry<String, Held> way : ways.entrySet()) {
			world.getServer().runCommand(String.format(Locale.ROOT, "summon item_display %.1f %.1f %.1f {item:{id:\"good-old-times:%s\"},item_display:\"%s\"}",
					middle.x, middle.y, middle.z, SHOWN.id(), way.getKey()));
			Matrix4f onScreen = shown(display.getAsJsonObject(way.getKey()));
			Vec3 plate = at(onScreen, middle, new Point(0.5, 0.125, 0.5, 0, 0));
			Vec3 up = at(onScreen, middle, new Point(0.5, 1.125, 0.5, 0, 0)).subtract(plate);
			lookFrom(context, world, plate.add(up.scale(2)).add(0, 0, 1.0E-3), plate);
			BufferedImage image = shot(context, "gate-shown-" + way.getKey());
			double[] shares = new double[4];
			for (int turn = 0; turn < 4; turn++) {
				shares[turn] = redShare(context, image, onScreen, middle, turn);
			}
			int expected = way.getValue().rotation(GateParts.item(SHOWN).rotation());
			report("shown." + way.getKey(), "rotation " + expected + " of " + Arrays.toString(shares));
			for (int turn = 0; turn < 4; turn++) {
				right &= turn == expected ? shares[turn] >= MOST_OF_THEM : shares[turn] < MOST_OF_THEM - 0.1;
			}
			world.getServer().runCommand("kill @e[type=item_display]");
		}
		report("anItemIsTurnedForWhereItIsSeen", right ? "pass" : "fail");
	}

	/** The share of the red pixels of the plate's picture that are red on the screen, were the item drawn with that rotation. */
	private static double redShare(ClientGameTestContext context, BufferedImage image, Matrix4f onScreen, Vec3 middle, int rotation) {
		int tile = GateParts.item(SHOWN).tile();
		int[] sheet = texture(context, tile < SHEET ? "logic1" : "logic2");
		int red = 0;
		int shown = 0;
		for (int row = 0; row < TILE; row++) {
			for (int column = 0; column < TILE; column++) {
				if (!isRed(rgb(sheet[(tile % SHEET / TILE * TILE + row) * SHEET + tile % TILE * TILE + column]))) {
					continue;
				}
				red++;
				// The top of the picture is toward FRONT, its right toward RIGHT.
				GateParts.Spot on = new GateParts.Spot(0.5 - (row + 0.5) / TILE, 0, (column + 0.5) / TILE - 0.5).turned(DOWN, rotation);
				int[] pixel = pixel(context, at(onScreen, middle, new Point(on.x() + 0.5, 0.125, on.z() + 0.5, 0, 0)), image);
				shown += isRed(average(image, pixel[0], pixel[1], 1)) ? 1 : 0;
			}
		}
		return shown / (double) red;
	}

	private static boolean isRed(int[] rgb) {
		return rgb[0] > 2 * Math.max(rgb[1], rgb[2]) + 20;
	}

	/** How the game holds and shows a block. */
	private static JsonObject display(ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			try (Reader file = client.getResourceManager().openAsReader(Identifier.withDefaultNamespace("models/block/block.json"))) {
				return JsonParser.parseReader(file).getAsJsonObject().getAsJsonObject("display");
			} catch (IOException exception) {
				throw new UncheckedIOException(exception);
			}
		});
	}

	/** From the block of an item's model to where a display entity shows it, half a turn round. */
	private static Matrix4f shown(JsonObject way) {
		float[] move = numbers(way, "translation");
		float[] turn = numbers(way, "rotation");
		float[] size = numbers(way, "scale");
		return new Matrix4f().rotateY((float) Math.PI).translate(move[0] / 16, move[1] / 16, move[2] / 16)
				.rotateXYZ((float) Math.toRadians(turn[0]), (float) Math.toRadians(turn[1]), (float) Math.toRadians(turn[2]))
				.scale(size[0], size[1], size[2]).translate(-0.5F, -0.5F, -0.5F);
	}

	private static float[] numbers(JsonObject way, String name) {
		JsonArray numbers = way.getAsJsonArray(name);
		return new float[] {numbers.get(0).getAsFloat(), numbers.get(1).getAsFloat(), numbers.get(2).getAsFloat()};
	}

	private static Vec3 at(Matrix4f onScreen, Vec3 middle, Point point) {
		Vector3f at = onScreen.transformPosition(new Vector3f((float) point.x(), (float) point.y(), (float) point.z()));
		return middle.add(at.x, at.y, at.z);
	}

	/** Every gate, eight at a time in the hotbar: drawn, and with no pixel of the picture of what is missing. */
	private void everyGateHasAnItem(ClientGameTestContext context, TestSingleplayerContext world) {
		List<String> wrong = new ArrayList<>();
		world.getServer().runCommand("gamemode creative @a");
		stand(context, world, ITEM_CAMERA, 180, -40);
		int scale = context.computeOnClient(client -> {
			client.gui.hud.toggle();
			int before = client.getWindow().getGuiScale();
			client.getWindow().setGuiScale(ITEM_SCALE);
			return before;
		});
		context.waitTicks(20);
		BufferedImage without = shot(context, "gate-item-none");
		GateKind[] kinds = GateKind.values();
		for (int from = 0; from < kinds.length; from += SLOTS) {
			world.getServer().runCommand("clear @a");
			for (int slot = 0; slot < SLOTS && from + slot < kinds.length; slot++) {
				world.getServer().runCommand("item replace entity @a hotbar." + (slot + 1) + " with good-old-times:" + kinds[from + slot].id());
			}
			context.waitTicks(40);
			BufferedImage with = shot(context, "gate-item-" + from / SLOTS);
			for (int slot = 0; slot < SLOTS && from + slot < kinds.length; slot++) {
				int left = with.getWidth() / 2 + (-90 + 20 * (slot + 1) + 2) * ITEM_SCALE;
				int top = with.getHeight() - 19 * ITEM_SCALE;
				int size = 16 * ITEM_SCALE;
				int drawn = differences(without, with, left, top, size, size, ITEM_CHANGED);
				int missing = missing(with, left, top, size);
				if (drawn < FEWEST_ITEM_PIXELS || missing > 0) {
					wrong.add(kinds[from + slot].id() + ": " + drawn + " pixels, " + missing + " of the missing picture");
				}
			}
		}
		context.runOnClient(client -> {
			client.gui.hud.toggle();
			client.getWindow().setGuiScale(scale);
		});
		world.getServer().runCommand("clear @a");
		report("items", kinds.length + " drawn, wrong " + wrong);
		report("everyGateHasAnItem", wrong.isEmpty() ? "pass" : "fail");
	}

	/** Pixels in the magenta of the picture that stands for a missing one, in any light. */
	private static int missing(BufferedImage image, int left, int top, int size) {
		int missing = 0;
		for (int y = top; y < top + size; y++) {
			for (int x = left; x < left + size; x++) {
				int[] rgb = rgb(image.getRGB(x, y));
				missing += rgb[0] > 60 && rgb[1] < rgb[0] / 8 && Math.abs(rgb[0] - rgb[2]) < 8 ? 1 : 0;
			}
		}
		return missing;
	}

	// ---- the world and the screen ----

	private static void place(TestSingleplayerContext world, BlockPos pos, GateKind kind, int rotation) {
		world.getServer().runOnServer(server -> put(server.overworld(), pos, kind, rotation));
	}

	private static void put(ServerLevel level, BlockPos pos, GateKind kind, int rotation) {
		if (!MicroHostSwap.place(level, pos, RedPowerLogic.GATE_BLOCK, GateCore.of(kind, DOWN, rotation))) {
			throw new AssertionError("the gate was refused at " + pos);
		}
	}

	private static void clear(TestSingleplayerContext world, BlockPos pos) {
		world.getServer().runOnServer(server -> server.overworld().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));
	}

	private static GateCore.View view(ClientGameTestContext context, BlockPos pos) {
		return context.computeOnClient(client -> client.level.getBlockEntity(pos) instanceof MicroHostBlockEntity host
				&& host.getRenderData() instanceof CoreRenderData data && data.core() instanceof GateCore.View view ? view : null);
	}

	private static int[] texture(ClientGameTestContext context, String sheet) {
		return texture(context, GoodOldTimes.id("textures/block/redpower/" + sheet + ".png"));
	}

	private static int[] texture(ClientGameTestContext context, Identifier picture) {
		return context.computeOnClient(client -> {
			try (InputStream in = client.getResourceManager().open(picture);
					NativeImage image = NativeImage.read(in)) {
				return image.getPixels();
			} catch (IOException exception) {
				throw new UncheckedIOException(exception);
			}
		});
	}

	private static int[] pixel(ClientGameTestContext context, Vec3 place, BufferedImage image) {
		Vec3 ndc = context.computeOnClient(client -> client.gameRenderer.projectPointToScreen(place));
		return new int[] {(int) Math.floor((ndc.x + 1) / 2 * image.getWidth()), (int) Math.floor((1 - ndc.y) / 2 * image.getHeight())};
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

	private static boolean isChanged(int[] a, int[] b, int by) {
		return Math.abs(a[0] - b[0]) > by || Math.abs(a[1] - b[1]) > by || Math.abs(a[2] - b[2]) > by;
	}

	private static int differences(BufferedImage a, BufferedImage b, int left, int top, int width, int height) {
		return differences(a, b, left, top, width, height, CHANGED);
	}

	private static int differences(BufferedImage a, BufferedImage b, int left, int top, int width, int height, int by) {
		int differences = 0;
		for (int y = top; y < top + height; y++) {
			for (int x = left; x < left + width; x++) {
				differences += isChanged(rgb(a.getRGB(x, y)), rgb(b.getRGB(x, y)), by) ? 1 : 0;
			}
		}
		return differences;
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
		stand(context, world, eye, Math.toDegrees(Math.atan2(-ray.x, ray.z)), -Math.toDegrees(Math.atan2(ray.y, Math.hypot(ray.x, ray.z))));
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

	private void report(String name, String value) {
		results.put(name, value);
		System.out.println("GATE " + name + "=" + value);
	}

	/** Before all has run there is no file, so that an old one says nothing. */
	private void writeResult(boolean done) {
		try {
			if (done) {
				Files.write(RESULT, results.entrySet().stream().map(entry -> entry.getKey() + "=" + entry.getValue()).toList(), StandardCharsets.UTF_8);
			} else {
				Files.deleteIfExists(RESULT);
			}
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}
}
