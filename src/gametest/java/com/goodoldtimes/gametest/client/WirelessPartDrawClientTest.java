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

import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.wirelessredstone.FrequencyPayloads;
import com.goodoldtimes.wirelessredstone.WirelessPartBlock;
import com.goodoldtimes.wirelessredstone.WirelessPartCore;
import com.goodoldtimes.wirelessredstone.WirelessParts;
import com.goodoldtimes.wirelessredstone.ether.PartRule;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The transmitter, the receiver and the jammer in the real client: placed, off and with signal, and in the hotbar. The
 * oracle case {@code wireless-parts-draw} checks the shapes; this one, that they reach the screen, by comparing pictures
 * with and without them at the places where each shape must be. The values go to {@code wireless-parts-draw.txt}.
 */
public class WirelessPartDrawClientTest implements FabricClientGameTest {
	private static final Path RESULT = Path.of("wireless-parts-draw.txt");
	private static final double EYE_HEIGHT = 1.62;
	private static final List<WirelessPartBlock> PARTS = List.of(WirelessParts.TRANSMITTER, WirelessParts.RECEIVER, WirelessParts.JAMMER);
	private static final List<String> NAMES = List.of("transmitter", "receiver", "jammer");
	private static final int FREQUENCY = 1234;

	/** The first of the three, in the air, two blocks apart along z; their fronts look east. */
	private static final BlockPos SCENE = new BlockPos(0, 100, 0);
	/** The places of a part on the floor that must be drawn: a corner of the plate at its back, the rod or the dish, and the pearl. */
	private static final Map<String, List<Vec3>> PLACES = Map.of(
			"plate", List.of(new Vec3(0.1, 0.125, 0.15), new Vec3(0.1, 0.125, 0.15), new Vec3(0.1, 0.125, 0.15)),
			"middle", List.of(new Vec3(0.875, 0.35, 0.5), new Vec3(0.73, 0.613, 0.6), new Vec3(0.875, 0.35, 0.5)),
			"pearl", List.of(new Vec3(0.8125, 0.74, 0.5), new Vec3(0.58, 0.755, 0.5), new Vec3(0.8125, 0.74, 0.5)));
	/** Between the first number and the edge of the plate, over the whole number. */
	private static final double[] NUMBER = {0.3, 0.7, 0.78, 0.9};

	/** Per channel, what makes a pixel another one. */
	private static final int CHANGED = 12;
	private static final int BLACK = 24;
	/** On the ground, looking up at the empty sky to the north. */
	private static final Vec3 ITEM_CAMERA = new Vec3(0.5, -60 + EYE_HEIGHT, -20.5);
	private static final int ITEM_SCALE = 3;
	/** The plate alone is some 9 x 5 pixels of the interface, and what stands on it adds to its height. */
	private static final int FEWEST_ITEM_PIXELS = 80 * ITEM_SCALE * ITEM_SCALE / 2;

	private final Map<String, String> results = new LinkedHashMap<>();

	@Override
	public void runTest(ClientGameTestContext context) {
		RESULT.toFile().delete();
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
			placed(context, world);
			items(context, world);
		} finally {
			if (hudWasShown) {
				context.runOnClient(client -> {
					if (client.gui.hud.isHidden()) {
						client.gui.hud.toggle();
					}
				});
			}
		}
		try {
			Files.write(RESULT, results.entrySet().stream().map(entry -> entry.getKey() + "=" + entry.getValue()).toList());
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
		if (results.containsValue("fail") || results.containsValue("blind")) {
			throw new AssertionError("checks failed: " + results);
		}
	}

	private void report(String key, String value) {
		System.out.println("WIRELESS " + key + "=" + value);
		results.put(key, value);
	}

	private static BlockPos at(int type) {
		return SCENE.south(2 * type);
	}

	// ---- placed ----

	private void placed(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			for (int type = 0; type < PARTS.size(); type++) {
				server.overworld().setBlock(at(type).below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
			}
		});
		List<BufferedImage> empty = shots(context, world, "none");
		world.getServer().runOnServer(server -> {
			for (int type = 0; type < PARTS.size(); type++) {
				place(server.overworld(), type);
			}
		});
		List<BufferedImage> off = shots(context, world, "off");
		world.getServer().runOnServer(server -> {
			for (int type = 0; type < PARTS.size(); type++) {
				if (type != PartRule.RECEIVER) {
					server.overworld().setBlock(at(type).west(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
				}
			}
		});
		List<BufferedImage> on = shots(context, world, "on");
		List<String> missing = new ArrayList<>();
		List<String> missingOfNothing = new ArrayList<>();
		for (int type = 0; type < PARTS.size(); type++) {
			look(context, world, type);
			for (String place : PLACES.keySet()) {
				int[] pixel = pixel(context, type, PLACES.get(place).get(type), off.get(type));
				if (!isChanged(empty.get(type), off.get(type), pixel)) {
					missing.add(NAMES.get(type) + " " + place);
				}
				if (!isChanged(empty.get(type), empty.get(type), pixel)) {
					missingOfNothing.add(NAMES.get(type) + " " + place);
				}
			}
			int numbers = numberPixels(context, type, off.get(type));
			report("number." + NAMES.get(type), Integer.toString(numbers));
			if (type == PartRule.JAMMER != (numbers == 0)) {
				missing.add(NAMES.get(type) + " number");
			}
			// The jammer has signal too, and stops; the receiver hears the transmitter.
			if (!isChanged(off.get(type), on.get(type), pixel(context, type, PLACES.get("pearl").get(type), off.get(type)))) {
				missing.add(NAMES.get(type) + " pearl by its state");
			}
		}
		report("placed.missing", missing.toString());
		report("placed", missing.isEmpty() ? "pass" : "fail");
		report("placed.withNothingDrawn", missingOfNothing.size() == PLACES.size() * PARTS.size() ? "red" : "blind");
	}

	private static void place(ServerLevel level, int type) {
		if (!MicroHostSwap.place(level, at(type), PARTS.get(type), new WirelessPartCore(type, 0, 0))) {
			throw new AssertionError("refused: " + NAMES.get(type));
		}
		if (level.getBlockEntity(at(type)) instanceof MicroHostBlockEntity && level.getBlockEntity(at(type)) instanceof FrequencyPayloads.Tunable tunable) {
			tunable.tune(FREQUENCY);
		}
	}

	private static List<BufferedImage> shots(ClientGameTestContext context, TestSingleplayerContext world, String name) {
		List<BufferedImage> shots = new ArrayList<>();
		for (int type = 0; type < PARTS.size(); type++) {
			look(context, world, type);
			shots.add(shot(context, "wireless-" + NAMES.get(type) + "-" + name));
		}
		return shots;
	}

	/** From the front and a little to the right of the part, from above. */
	private static void look(ClientGameTestContext context, TestSingleplayerContext world, int type) {
		Vec3 at = Vec3.atLowerCornerOf(at(type)).add(0.5, 0.35, 0.5);
		Vec3 eye = at.add(0.8, 1.1, 0.9);
		Vec3 ray = at.subtract(eye);
		stand(context, world, eye, Math.toDegrees(Math.atan2(-ray.x, ray.z)), -Math.toDegrees(Math.atan2(ray.y, Math.hypot(ray.x, ray.z))));
	}

	private static int[] pixel(ClientGameTestContext context, int type, Vec3 place, BufferedImage image) {
		return PortalViewClientTest.pixel(context, Vec3.atLowerCornerOf(at(type)).add(place), image.getWidth(), image.getHeight());
	}

	/** The black pixels where the first number of a part is written. */
	private static int numberPixels(ClientGameTestContext context, int type, BufferedImage image) {
		int black = 0;
		for (double x = NUMBER[0]; x < NUMBER[1]; x += 0.01) {
			for (double z = NUMBER[2]; z < NUMBER[3]; z += 0.01) {
				int[] rgb = rgb(image, pixel(context, type, new Vec3(x, 0.126, z), image));
				if (Math.max(rgb[0], Math.max(rgb[1], rgb[2])) < BLACK) {
					black++;
				}
			}
		}
		return black;
	}

	// ---- in the hotbar ----

	private void items(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("gamemode creative @a");
		stand(context, world, ITEM_CAMERA, 180, -40);
		int scale = context.computeOnClient(client -> {
			client.gui.hud.toggle();
			int before = client.getWindow().getGuiScale();
			client.getWindow().setGuiScale(ITEM_SCALE);
			return before;
		});
		context.waitTicks(20);
		BufferedImage without = shot(context, "wireless-items-none");
		for (int type = 0; type < PARTS.size(); type++) {
			world.getServer().runCommand("item replace entity @a hotbar." + (type + 1) + " with good-old-times:wireless_" + NAMES.get(type));
		}
		context.waitTicks(40);
		BufferedImage with = shot(context, "wireless-items");
		List<String> wrong = new ArrayList<>();
		for (int type = 0; type < PARTS.size(); type++) {
			// The 16 x 16 of the slot, as the game places them.
			int left = with.getWidth() / 2 + (-90 + 20 * (type + 1) + 2) * ITEM_SCALE;
			int top = with.getHeight() - 19 * ITEM_SCALE;
			int drawn = 0;
			int magenta = 0;
			for (int y = top; y < top + 16 * ITEM_SCALE; y++) {
				for (int x = left; x < left + 16 * ITEM_SCALE; x++) {
					int[] at = {x, y};
					drawn += isChanged(without, with, at) ? 1 : 0;
					int[] rgb = rgb(with, at);
					magenta += rgb[0] > 200 && rgb[1] < 40 && rgb[2] > 200 ? 1 : 0;
				}
			}
			report("item." + NAMES.get(type), drawn + " pixels, " + magenta + " of a missing texture");
			if (drawn < FEWEST_ITEM_PIXELS || magenta > 0) {
				wrong.add(NAMES.get(type));
			}
		}
		// The second one in the hand.
		context.runOnClient(client -> client.player.getInventory().setSelectedSlot(2));
		context.waitTicks(20);
		shot(context, "wireless-hand");
		report("items", wrong.isEmpty() ? "pass" : "fail");
		context.runOnClient(client -> client.getWindow().setGuiScale(scale));
	}

	// ---- the screen ----

	private static BufferedImage shot(ClientGameTestContext context, String name) {
		try {
			return ImageIO.read(context.takeScreenshot(name).toFile());
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	private static void stand(ClientGameTestContext context, TestSingleplayerContext world, Vec3 eye, double yaw, double pitch) {
		world.getServer().runCommand(String.format(Locale.ROOT, "tp @a %.4f %.4f %.4f %.3f %.3f", eye.x, eye.y - EYE_HEIGHT, eye.z, yaw, pitch));
		PortalViewClientTest.settle(context, world);
	}

	private static int[] rgb(BufferedImage image, int[] at) {
		int argb = image.getRGB(at[0], at[1]);
		return new int[] {argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF};
	}

	private static boolean isChanged(BufferedImage before, BufferedImage after, int[] at) {
		int[] a = rgb(before, at);
		int[] b = rgb(after, at);
		return Math.abs(a[0] - b[0]) > CHANGED || Math.abs(a[1] - b[1]) > CHANGED || Math.abs(a[2] - b[2]) > CHANGED;
	}
}
