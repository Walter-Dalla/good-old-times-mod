package com.goodoldtimes.gametest.client;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;

import com.goodoldtimes.redpower.GateCore;
import com.goodoldtimes.redpower.GatePayloads;
import com.goodoldtimes.redpower.HostCore;
import com.goodoldtimes.redpower.MicroHostBlock;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.RedPowerLogic;
import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.wirelessredstone.FrequencyPayloads;
import com.goodoldtimes.wirelessredstone.WirelessNode;
import com.goodoldtimes.wirelessredstone.WirelessPartCore;
import com.goodoldtimes.wirelessredstone.WirelessParts;
import com.goodoldtimes.wirelessredstone.ether.PartRule;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The screens that a click on a placed part opens, on a real client and its server: the frequency of a wireless
 * transmitter and the interval of a timer. The values go to {@code part-screens.txt}, written only once all has run.
 */
public class WirelessPartScreenClientTest implements FabricClientGameTest {
	private static final Path RESULT = Path.of("part-screens.txt");
	private static final double EYE_HEIGHT = 1.62;
	private static final BlockPos PART = new BlockPos(0, 100, 0);
	/** On the plate, near the player and beside what stands on it. */
	private static final Vec3 AIMED = Vec3.atLowerCornerOf(PART).add(0.5, 0.125, 0.85);
	private static final Vec3 EYE = Vec3.atLowerCornerOf(PART).add(0.5, EYE_HEIGHT, 2.3);
	private static final int FREQUENCY = 3990;
	private static final int INTERVAL = 40;
	private static final int SECOND = 20;
	private static final String FREQUENCY_SCREEN = "FrequencyScreen";
	private static final String GATE_SCREEN = "GateScreen";
	/** Ticks for a request to go to the server and be dealt with. */
	private static final int ANSWERED = 10;

	private final Map<String, String> results = new LinkedHashMap<>();

	@Override
	public void runTest(ClientGameTestContext context) {
		RESULT.toFile().delete();
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runOnServer(server -> BlockPos.betweenClosed(PART.offset(-2, -1, -2), PART.offset(2, -1, 4))
					.forEach(pos -> server.overworld().setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL)));
			Vec3 ray = AIMED.subtract(EYE);
			world.getServer().runCommand(String.format(Locale.ROOT, "tp @a %.4f %.4f %.4f 180 %.3f", EYE.x, EYE.y - EYE_HEIGHT, EYE.z,
					-Math.toDegrees(Math.atan2(ray.y, Math.hypot(ray.x, ray.z)))));
			PortalViewClientTest.settle(context, world);
			theFrequencyScreenTunesARealTransmitter(context, world);
			theIntervalScreenSetsARealTimer(context, world);
		}
		try {
			Files.write(RESULT, results.entrySet().stream().map(entry -> entry.getKey() + "=" + entry.getValue()).toList());
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
		if (results.containsValue("fail")) {
			throw new AssertionError("checks failed: " + results);
		}
	}

	/** Its signal comes from a block of redstone behind it, so that the ether shows on which frequency it is. */
	private void theFrequencyScreenTunesARealTransmitter(ClientGameTestContext context, TestSingleplayerContext world) {
		place(context, world, WirelessParts.TRANSMITTER, new WirelessPartCore(PartRule.TRANSMITTER, 0, 0));
		world.getServer().runOnServer(server -> {
			server.overworld().setBlock(PART.west(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
			((FrequencyPayloads.Tunable) part(server)).tune(FREQUENCY);
		});
		context.waitTicks(ANSWERED);
		String name = "theFrequencyScreenTunesARealTransmitter";
		open(context, FREQUENCY_SCREEN);
		context.takeScreenshot("frequency-screen");
		List<Object> values = List.of(shown(context, "frequency"), onServer(world, WirelessPartScreenClientTest::tuned));
		context.clickScreenButton("+");
		context.waitTicks(ANSWERED);
		Object stepped = shown(context, "frequency");
		context.clickScreenButton("x");
		closed(context);
		Object after = onServer(world, WirelessPartScreenClientTest::tuned);
		open(context, FREQUENCY_SCREEN);
		Object again = shown(context, "frequency");
		world.getServer().runOnServer(server -> server.overworld().destroyBlock(PART, false));
		closed(context);
		check(name, List.of(values, stepped, after, again), List.of(List.of(FREQUENCY, tuned(FREQUENCY, false)), FREQUENCY + 1, tuned(FREQUENCY + 1, true),
				FREQUENCY + 1));
		clear(context, world);
	}

	/** What the screen shows goes to the server when it closes, and not before. */
	private void theIntervalScreenSetsARealTimer(ClientGameTestContext context, TestSingleplayerContext world) {
		place(context, world, RedPowerLogic.GATE_BLOCK, GateCore.of(GateKind.TIMER, 0, 0));
		open(context, GATE_SCREEN);
		context.takeScreenshot("timer-screen");
		Object before = shown(context, "values");
		context.clickScreenButton("+1s");
		context.waitTicks(ANSWERED);
		Object stepped = shown(context, "values");
		Object waiting = onServer(world, (server, part) -> interval(part));
		context.getInput().pressKey(options -> options.keyInventory);
		closed(context);
		context.waitTicks(ANSWERED);
		Object after = onServer(world, (server, part) -> interval(part));
		open(context, GATE_SCREEN);
		Object again = shown(context, "values");
		context.getInput().pressKey(options -> options.keyInventory);
		closed(context);
		List<Integer> old = List.of(INTERVAL);
		List<Integer> chosen = List.of(INTERVAL + SECOND);
		check("theIntervalScreenSetsARealTimer", List.of(before, stepped, waiting, after, again), List.of(old, chosen, old, chosen, chosen));
		clear(context, world);
	}

	// ---- the scene ----

	private static void place(ClientGameTestContext context, TestSingleplayerContext world, MicroHostBlock block, HostCore core) {
		world.getServer().runOnServer(server -> {
			if (!MicroHostSwap.place(server.overworld(), PART, block, core)) {
				throw new AssertionError("the part of the scene was refused");
			}
		});
		context.waitTicks(ANSWERED);
	}

	private static void clear(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> List.of(PART, PART.west())
				.forEach(pos -> server.overworld().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL)));
		context.waitTicks(ANSWERED);
	}

	private static BlockEntity part(MinecraftServer server) {
		ServerLevel level = server.overworld();
		return level.getBlockEntity(PART);
	}

	private static Object onServer(TestSingleplayerContext world, BiFunction<MinecraftServer, BlockEntity, Object> read) {
		return world.getServer().computeOnServer(server -> read.apply(server, part(server)));
	}

	/** The frequency of the transmitter, and whether the one it had and the next are on. */
	private static Object tuned(MinecraftServer server, BlockEntity part) {
		return List.of(((WirelessNode.Tuned) part).frequency(), WirelessNode.isOn(server, FREQUENCY), WirelessNode.isOn(server, FREQUENCY + 1));
	}

	private static Object tuned(int frequency, boolean stepped) {
		return List.of(frequency, !stepped, stepped);
	}

	private static Object interval(BlockEntity part) {
		return Arrays.stream(((GatePayloads.Target) part).settings()).boxed().toList();
	}

	// ---- the screen ----

	/** Clicks the part with an empty hand and waits for the screen of that class; that of the gates is seen only in its package. */
	private static void open(ClientGameTestContext context, String screen) {
		context.getInput().pressKey(options -> options.keyUse);
		context.waitFor(client -> client.gui.screen() != null && client.gui.screen().getClass().getSimpleName().equals(screen));
	}

	private static void closed(ClientGameTestContext context) {
		context.waitFor(client -> client.gui.screen() == null);
	}

	/** What the open screen draws its text from: it keeps it to itself. */
	private static Object shown(ClientGameTestContext context, String name) {
		return context.computeOnClient(client -> {
			try {
				Field field = client.gui.screen().getClass().getDeclaredField(name);
				field.setAccessible(true);
				Object value = field.get(client.gui.screen());
				return value instanceof int[] many ? Arrays.stream(many).boxed().toList() : value;
			} catch (ReflectiveOperationException exception) {
				throw new IllegalStateException(exception);
			}
		});
	}

	private void check(String name, Object seen, Object expected) {
		results.put(name + "_seen", seen.toString());
		results.put(name, seen.equals(expected) ? "pass" : "fail");
		System.out.println("SCREEN " + name + "=" + results.get(name) + " " + seen + " expected " + expected);
	}
}
