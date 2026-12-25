package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerGateGameTests.configure;
import static com.goodoldtimes.gametest.RedPowerGateGameTests.gate;
import static com.goodoldtimes.gametest.RedPowerGateGameTests.lit;
import static com.goodoldtimes.gametest.RedPowerGateGameTests.litIs;
import static com.goodoldtimes.gametest.RedPowerGateGameTests.place;
import static com.goodoldtimes.gametest.RedPowerGateGameTests.redAlloy;
import static com.goodoldtimes.gametest.RedPowerGateGameTests.source;
import static com.goodoldtimes.gametest.RedPowerMicroKit.host;
import static com.goodoldtimes.gametest.RedPowerMicroKit.player;
import static com.goodoldtimes.gametest.RedPowerWireKit.strengthIs;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import com.goodoldtimes.redpower.GateBlockEntity;
import com.goodoldtimes.redpower.GateCore;
import com.goodoldtimes.redpower.GatePayloads;
import com.goodoldtimes.redpower.RedPowerClock;
import com.goodoldtimes.redpower.RedPowerClock.Jumps;
import com.goodoldtimes.redpower.RedPowerGates;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.wiring.WireKind;

import io.netty.channel.embedded.EmbeddedChannel;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.impl.networking.RegistrationPayload;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The clock the logic gates of RedPower count by, and the gates that show it. */
public class RedPowerGateClockGameTests {
	private static final int TICKS = 10;
	private static final float FAST = 3.5F;
	private static final int FAST_TICKS = 5;

	private static final int RIGHT = FaceFrame.RIGHT;
	private static final int BACK = FaceFrame.BACK;
	private static final int LEFT = FaceFrame.LEFT;
	private static final int FRONT = FaceFrame.FRONT;
	/** What the timer lights. */
	private static final int BEAT = RIGHT | LEFT | FRONT;

	/** Every gate here looks east: FRONT is east, RIGHT south, BACK west and LEFT north. */
	private static final BlockPos POS = new BlockPos(3, 3, 3);
	private static final double PLATE = 2 / 16.0;
	/** The interval of a gate just placed, as its screen shows it. */
	private static final int INTERVAL = 40;
	private static final int PULSE = 2;
	/** Ticks for whatever a gate still has pending to run. */
	private static final int SETTLE = 6;

	static {
		RedPowerMicroKit.register();
		RedPowerWireKit.register();
	}

	/** One per tick, in each of the ticks; only one in which another test moved the day, which is everyone's, is let go. */
	@GameTest
	public void gateClockFollowsGameTime(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		RedPowerClock.observe(level.getServer());
		long[] now = new long[TICKS + 1];
		long[] day = new long[TICKS + 1];
		now[0] = RedPowerClock.now(level);
		day[0] = RedPowerClock.dayTime(level);
		for (int tick = 1; tick <= TICKS; tick++) {
			int passed = tick;
			helper.runAfterDelay(tick, () -> {
				RedPowerClock.observe(level.getServer());
				now[passed] = RedPowerClock.now(level);
				day[passed] = RedPowerClock.dayTime(level);
				if (day[passed] - day[passed - 1] <= 1) {
					helper.assertValueEqual(now[passed] - now[passed - 1], 1L, "the gate clock in the tick " + passed);
				}
			});
		}
		helper.runAfterDelay(TICKS + 1, () -> {
			CompoundTag saved = (CompoundTag) Jumps.CODEC.encodeStart(NbtOps.INSTANCE, new Jumps(12_345_678_901L)).getOrThrow();
			helper.assertValueEqual(saved.getLongOr("jumps", 0), 12_345_678_901L, "the saved jumps");
			helper.assertValueEqual(Jumps.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().sum(), 12_345_678_901L, "the jumps read back");
			helper.assertValueEqual(Jumps.CODEC.parse(NbtOps.INSTANCE, new CompoundTag()).getOrThrow().sum(), 0L, "the jumps of a new world");
			helper.succeed();
		});
	}

	/** What the game does to the clock when the players have slept, down to the marker. */
	@GameTest
	public void gateClockJumpsOnWaking(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		withClock(level, clock -> {
			long now = RedPowerClock.now(level);
			long day = RedPowerClock.dayTime(level);
			level.clockManager().moveToTimeMarker(clock, ClockTimeMarkers.WAKE_UP_FROM_SLEEP);
			RedPowerClock.observe(level.getServer());
			long slept = RedPowerClock.dayTime(level) - day;
			helper.assertTrue(slept > 0, "waking moved the day by " + slept);
			helper.assertValueEqual(RedPowerClock.now(level) - now, slept, "the jump of the gate clock");
			RedPowerClock.observe(level.getServer());
			helper.assertValueEqual(RedPowerClock.now(level) - now, slept, "the jump, looked at twice");
		});
		helper.succeed();
	}

	/** A day of three and a half ticks in each tick: the gates keep their pace, and a jump is still one. */
	@GameTest
	public void gateClockIgnoresAFasterDay(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Holder<WorldClock> clock = overworldClock(level);
		float before = level.clockManager().getInstance(clock).rate();
		helper.runBeforeTestEnd(() -> level.clockManager().setRate(clock, before));
		level.clockManager().setRate(clock, FAST);
		RedPowerClock.observe(level.getServer());
		long[] now = {RedPowerClock.now(level)};
		long[] day = {RedPowerClock.dayTime(level)};
		int[] fast = {0};
		for (int tick = 1; tick <= FAST_TICKS; tick++) {
			helper.runAfterDelay(tick, () -> {
				RedPowerClock.observe(level.getServer());
				long passed = RedPowerClock.dayTime(level) - day[0];
				if (passed <= Math.ceil(FAST)) {
					helper.assertValueEqual(RedPowerClock.now(level) - now[0], 1L, "the gate clock in a tick of a faster day");
				}
				fast[0] += passed > 1 ? 1 : 0;
				now[0] = RedPowerClock.now(level);
				day[0] = RedPowerClock.dayTime(level);
			});
		}
		helper.runAfterDelay(FAST_TICKS + 1, () -> {
			helper.assertTrue(fast[0] > 0, "the day did not run faster");
			withClock(level, same -> {
				long start = RedPowerClock.now(level);
				level.clockManager().addTicks(same, 5000);
				RedPowerClock.observe(level.getServer());
				helper.assertValueEqual(RedPowerClock.now(level) - start, 5000L, "the jump of a faster day");
			});
			helper.succeed();
		});
	}

	@GameTest
	public void gateClockIgnoresAClockSetBack(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		withClock(level, clock -> {
			level.clockManager().addTicks(clock, 5000);
			RedPowerClock.observe(level.getServer());
			long now = RedPowerClock.now(level);
			level.clockManager().setTotalTicks(clock, RedPowerClock.dayTime(level) - 3000);
			RedPowerClock.observe(level.getServer());
			helper.assertValueEqual(RedPowerClock.now(level), now, "the gate clock after the day was set back");
			level.clockManager().addTicks(clock, 100);
			RedPowerClock.observe(level.getServer());
			helper.assertValueEqual(RedPowerClock.now(level), now + 100, "a jump after the day was set back");
		});
		helper.succeed();
	}

	/** Another world opened in the same session has its own day, far from that of the last one. */
	@GameTest
	public void gateClockStartsCleanOnANewServer(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		withClock(level, clock -> {
			long now = RedPowerClock.now(level);
			level.clockManager().addTicks(clock, 5000);
			RedPowerClock.forget();
			RedPowerClock.observe(level.getServer());
			helper.assertValueEqual(RedPowerClock.now(level), now, "the gate clock at the first look");
			level.clockManager().addTicks(clock, 100);
			RedPowerClock.observe(level.getServer());
			helper.assertValueEqual(RedPowerClock.now(level), now + 100, "a jump after the first look");
		});
		helper.succeed();
	}

	// ---- the gates with a pointer ----

	/** The lit sides at each of the next ticks, in {@code seen}. */
	private static List<Integer> watch(GameTestHelper helper, GameTestSequence sequence, int ticks) {
		List<Integer> seen = new ArrayList<>();
		for (int tick = 0; tick < ticks; tick++) {
			sequence.thenExecuteAfter(1, () -> seen.add(lit(helper, POS)));
		}
		return seen;
	}

	/** So many ticks with these sides lit. */
	private static List<Integer> ticks(int ticks, int sides) {
		return Collections.nCopies(ticks, sides);
	}

	@SafeVarargs
	private static List<Integer> oneAfterAnother(List<Integer>... parts) {
		return Arrays.stream(parts).flatMap(List::stream).toList();
	}

	/** The ticks of {@code seen}, from 1, at which something was lit after a dark one. */
	private static List<Integer> rises(List<Integer> seen) {
		return IntStream.range(0, seen.size()).filter(tick -> seen.get(tick) != 0 && (tick == 0 || seen.get(tick - 1) == 0))
				.mapToObj(tick -> tick + 1).toList();
	}

	private static List<Integer> settings(GameTestHelper helper) {
		return list(((GateBlockEntity) host(helper, POS)).settings());
	}

	private static List<Integer> list(int[] values) {
		return Arrays.stream(values).boxed().toList();
	}

	/** What the server does with the request of a player's screen. */
	private static void set(GameTestHelper helper, ServerPlayer player, BlockPos pos, int... values) {
		GatePayloads.set(new GatePayloads.Set(helper.absolutePos(pos), values), new ServerPlayNetworking.Context() {
			@Override
			public MinecraftServer server() {
				return helper.getLevel().getServer();
			}

			@Override
			public ServerPlayer player() {
				return player;
			}

			@Override
			public PacketSender responseSender() {
				// the receiver answers nothing
				return null;
			}
		});
	}

	/** A player whose client takes the screen of the gates; what it is sent is in {@code sent}. */
	private static ServerPlayer screenPlayer(GameTestHelper helper, EmbeddedChannel sent) {
		ServerPlayer player = RedPowerMicroKit.recordedPlayer(helper, GameType.SURVIVAL, sent);
		player.snapTo(helper.absoluteVec(new Vec3(0.5, 1, 0.5)));
		player.connection.handleCustomPayload(new ServerboundCustomPayloadPacket(
				new RegistrationPayload(RegistrationPayload.REGISTER, List.of(GatePayloads.Open.TYPE.id()))));
		return player;
	}

	/** Clicks the plate with an empty hand; the values of each screen that opens. */
	private static List<List<Integer>> screens(GameTestHelper helper, ServerPlayer player, EmbeddedChannel sent) {
		sent.outboundMessages().clear();
		RedPowerMicroKit.click(helper, player, POS, Direction.UP, new Vec3(0.5, PLATE, 0.5));
		return sent.outboundMessages().stream().filter(ClientboundCustomPayloadPacket.class::isInstance)
				.map(packet -> ((ClientboundCustomPayloadPacket) packet).payload())
				.filter(GatePayloads.Open.class::isInstance).map(GatePayloads.Open.class::cast)
				.filter(open -> open.pos().equals(helper.absolutePos(POS))).map(open -> list(open.values())).toList();
	}

	/** Puts a timer when the world is older than the interval it is to have, as any but a new one is, and goes on from there. */
	private static GameTestSequence placeTimer(GameTestHelper helper, int interval) {
		return helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(RedPowerClock.now(helper.getLevel()) >= interval, "the world is too young"))
				.thenExecute(() -> place(helper, POS, RedPowerGates.REDPOWER_TIMER));
	}

	/** The timer keeps two ticks less than its screen shows, which are those of the pulse. */
	@GameTest(maxTicks = 200)
	public void aNewTimerOpensAtForty(GameTestHelper helper) {
		int chosen = 60;
		GameTestSequence sequence = placeTimer(helper, chosen).thenExecute(() -> {
			helper.assertValueEqual(settings(helper), List.of(INTERVAL), "the interval of a new timer");
			EmbeddedChannel sent = new EmbeddedChannel();
			ServerPlayer player = screenPlayer(helper, sent);
			helper.assertValueEqual(screens(helper, player, sent), List.of(List.of(INTERVAL)), "the screens of a click");
			set(helper, player, POS, chosen);
			helper.assertValueEqual(gate(helper, POS).state().interval(), chosen - PULSE, "the interval kept");
			helper.assertValueEqual(screens(helper, player, sent), List.of(List.of(chosen)), "the screens after another interval was chosen");
		});
		List<Integer> seen = watch(helper, sequence, 2 * chosen + PULSE);
		sequence.thenExecute(() -> helper.assertValueEqual(rises(seen), List.of(1, 1 + chosen, 1 + 2 * chosen), "the ticks at which it beat"))
				.thenSucceed();
	}

	@GameTest(maxTicks = 150)
	public void aTimerOfFortyBeatsEveryFortyForTwoTicks(GameTestHelper helper) {
		GameTestSequence sequence = placeTimer(helper, INTERVAL);
		List<Integer> seen = watch(helper, sequence, 2 * INTERVAL);
		List<Integer> beat = oneAfterAnother(ticks(PULSE, BEAT), ticks(INTERVAL - PULSE, 0));
		sequence.thenExecute(() -> helper.assertValueEqual(seen, oneAfterAnother(beat, beat), "the sides lit at each tick")).thenSucceed();
	}

	/** Its count starts at the beginning of the world. */
	@GameTest(maxTicks = 80)
	public void aTimerJustPlacedBeatsAtOnce(GameTestHelper helper) {
		placeTimer(helper, INTERVAL).thenExecute(() -> litIs(helper, POS, 0, "of a timer in the tick it was placed"))
				.thenExecuteAfter(1, () -> litIs(helper, POS, BEAT, "of a timer one tick later"))
				.thenSucceed();
	}

	/** Any of the three inputs; the count starts again when the last one goes. */
	@GameTest(maxTicks = 250)
	public void anInputHoldsTheTimer(GameTestHelper helper) {
		GameTestSequence sequence = helper.startSequence();
		for (BlockPos input : List.of(POS.west(), POS.south(), POS.north())) {
			sequence.thenExecute(() -> {
				source(helper, input, true);
				place(helper, POS, RedPowerGates.REDPOWER_TIMER);
			});
			List<Integer> held = watch(helper, sequence, INTERVAL / 2);
			sequence.thenExecute(() -> {
				helper.assertValueEqual(rises(held), List.of(), "the beats while " + input + " is lit");
				source(helper, input, false);
			});
			List<Integer> free = watch(helper, sequence, INTERVAL);
			sequence.thenExecute(() -> {
				helper.assertValueEqual(rises(free), List.of(INTERVAL - PULSE), "the beats after " + input + " went dark");
				helper.setBlock(POS, Blocks.AIR);
			});
		}
		sequence.thenSucceed();
	}

	/** With a quarter of a day for each side it follows the sun, one way or the other ({@code TileLogicPointer.java:158-173}). */
	@GameTest
	public void theSequencerFollowsTheDayClock(GameTestHelper helper) {
		int quarter = 6000;
		GateCore gate = place(helper, POS, RedPowerGates.SEQUENCER);
		set(helper, player(helper, GameType.SURVIVAL), POS, quarter);
		helper.assertValueEqual(settings(helper), List.of(quarter), "the interval chosen");
		ServerLevel level = helper.getLevel();
		int[][] sides = {{RIGHT, BACK, LEFT, FRONT}, {LEFT, BACK, RIGHT, FRONT}};
		for (int config = 0; config < sides.length; config++) {
			configure(helper, POS, config);
			int[] lit = sides[config];
			withClock(level, clock -> {
				for (int day = 0; day < 2; day++) {
					for (int side = 0; side < lit.length; side++) {
						long starts = (day * lit.length + side) * (long) quarter;
						for (long time : new long[] {starts, starts + quarter - 1}) {
							level.clockManager().setTotalTicks(clock, time);
							gate.tick();
							litIs(helper, POS, lit[side], "at the time " + time + " of the day clock");
						}
					}
				}
			});
		}
		helper.succeed();
	}

	/** It waits two ticks, lights LEFT for the interval, or RIGHT in the other configuration, and then FRONT for two ticks. */
	@GameTest(maxTicks = 150)
	public void theStateCellRunsItsThreeSteps(GameTestHelper helper) {
		GameTestSequence sequence = helper.startSequence();
		for (int config = 0; config < 2; config++) {
			int chosen = config;
			sequence.thenExecute(() -> {
				place(helper, POS, RedPowerGates.STATE_CELL);
				configure(helper, POS, chosen);
				helper.assertValueEqual(settings(helper), List.of(INTERVAL), "the interval of a new state cell");
			}).thenExecuteAfter(SETTLE, () -> {
				litIs(helper, POS, 0, "before the start");
				source(helper, POS.west(), true);
			});
			List<Integer> first = watch(helper, sequence, 1);
			sequence.thenExecute(() -> source(helper, POS.west(), false));
			List<Integer> rest = watch(helper, sequence, INTERVAL + 2 * PULSE);
			sequence.thenExecute(() -> {
				helper.assertValueEqual(oneAfterAnother(first, rest), oneAfterAnother(ticks(1, 0), ticks(INTERVAL, chosen == 0 ? LEFT : RIGHT),
						ticks(PULSE, FRONT), ticks(PULSE, 0)), "the sides lit at each tick, configuration " + chosen);
				helper.setBlock(POS, Blocks.AIR);
			});
		}
		sequence.thenSucceed();
	}

	/** What waits for a tick finds its time gone by when the players wake, as with the single clock of the original. */
	@GameTest(maxTicks = 60)
	public void aSleptNightMakesAPendingTickDue(GameTestHelper helper) {
		int evening = 13_000;
		int longest = 8;
		GateCore gate = place(helper, POS, RedPowerGates.REDPOWER_REPEATER);
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		for (int click = 0; click < longest; click++) {
			gate.use(player, gate.face());
		}
		helper.assertValueEqual(gate.state().config(), longest, "the delay chosen");
		ServerLevel level = helper.getLevel();
		helper.startSequence()
				.thenExecuteAfter(SETTLE, () -> source(helper, POS.west(), true))
				.thenExecuteAfter(SETTLE, () -> withClock(level, clock -> {
					level.clockManager().setTotalTicks(clock, evening);
					RedPowerClock.forget();
					RedPowerClock.observe(level.getServer());
					gate.tick();
					litIs(helper, POS, 0, "before the night");
					level.clockManager().moveToTimeMarker(clock, ClockTimeMarkers.WAKE_UP_FROM_SLEEP);
					RedPowerClock.observe(level.getServer());
					gate.tick();
					litIs(helper, POS, FRONT, "at the first tick after the night");
				}))
				.thenSucceed();
	}

	// ---- the counter ----

	/** A pulse on one input of the gate, long enough for its answer; the number must change 2 ticks after the rise. */
	private static void pulse(GameTestHelper helper, GameTestSequence sequence, BlockPos input, int before, int after, int sides) {
		sequence.thenExecute(() -> source(helper, input, true))
				.thenExecuteAfter(PULSE - 1, () -> countIs(helper, before, "one tick after the rise"))
				.thenExecuteAfter(1, () -> {
					countIs(helper, after, "two ticks after the rise");
					litIs(helper, POS, sides, "at " + after);
					source(helper, input, false);
				})
				.thenExecuteAfter(PULSE + 1, () -> countIs(helper, after, "after the fall"));
	}

	private static void countIs(GameTestHelper helper, int expected, String when) {
		helper.assertValueEqual(gate(helper, POS).state().count(), expected, "the number " + when);
	}

	/** RIGHT adds and LEFT takes; the other configuration trades them. BACK is lit at zero and FRONT at the maximum. */
	@GameTest(maxTicks = 150)
	public void aCounterCountsUpAndDownBetweenZeroAndItsMaximum(GameTestHelper helper) {
		GameTestSequence sequence = helper.startSequence();
		for (int config = 0; config < 2; config++) {
			int chosen = config;
			sequence.thenExecute(() -> {
				place(helper, POS, RedPowerGates.REDPOWER_COUNTER);
				helper.assertValueEqual(settings(helper), List.of(10, 1, 1), "a new counter");
				configure(helper, POS, chosen);
				set(helper, player(helper, GameType.SURVIVAL), POS, 5, 2, 3);
				litIs(helper, POS, BACK, "at zero");
			});
			BlockPos adds = chosen == 0 ? POS.south() : POS.north();
			BlockPos takes = chosen == 0 ? POS.north() : POS.south();
			pulse(helper, sequence, adds, 0, 2, 0);
			pulse(helper, sequence, adds, 2, 4, 0);
			pulse(helper, sequence, adds, 4, 5, FRONT);
			pulse(helper, sequence, adds, 5, 5, FRONT);
			pulse(helper, sequence, takes, 5, 2, 0);
			pulse(helper, sequence, takes, 2, 0, BACK);
			pulse(helper, sequence, takes, 0, 0, BACK);
			sequence.thenExecute(() -> helper.setBlock(POS, Blocks.AIR));
		}
		sequence.thenSucceed();
	}

	/** As in the original ({@code ContainerCounter.java:89-92}): until then the number is above the maximum, and FRONT dark. */
	@GameTest(maxTicks = 60)
	public void loweringTheMaximumDoesNotCorrectTheCountUntilTheNextEdge(GameTestHelper helper) {
		place(helper, POS, RedPowerGates.REDPOWER_COUNTER);
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		set(helper, player, POS, 10, 5, 1);
		GameTestSequence sequence = helper.startSequence();
		pulse(helper, sequence, POS.south(), 0, 5, 0);
		sequence.thenExecute(() -> set(helper, player, POS, 3, 1, 1))
				.thenExecuteAfter(SETTLE, () -> {
					countIs(helper, 5, "after the maximum was lowered");
					litIs(helper, POS, 0, "above the maximum");
				});
		pulse(helper, sequence, POS.south(), 5, 3, FRONT);
		sequence.thenSucceed();
	}

	/** As in the original ({@code TileLogicStorage.java:233-248}): the sides change with the maximum, and nobody is told. */
	@GameTest(maxTicks = 60)
	public void theOutputChangedByTheScreenIsSeenOnlyAtTheNextNotice(GameTestHelper helper) {
		BlockPos ahead = POS.east();
		place(helper, POS, RedPowerGates.REDPOWER_COUNTER);
		redAlloy(helper, ahead);
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		set(helper, player, POS, 10, 4, 1);
		GameTestSequence sequence = helper.startSequence();
		pulse(helper, sequence, POS.south(), 0, 4, 0);
		sequence.thenExecute(() -> set(helper, player, POS, 4, 4, 1))
				.thenExecuteAfter(SETTLE, () -> {
					litIs(helper, POS, FRONT, "at the new maximum");
					strengthIs(helper, ahead, 0, 0);
					helper.getLevel().neighborChanged(helper.absolutePos(ahead), Blocks.STONE, null);
					strengthIs(helper, ahead, 0, 255);
				})
				.thenSucceed();
	}

	/** {@code TileLogicStorage.java:115}; the gates with a pointer open to anyone ({@code TileLogicPointer.java:279-286}). */
	@GameTest
	public void onlyTheCounterKeepsItsScreenFromWhoSneaks(GameTestHelper helper) {
		EmbeddedChannel sent = new EmbeddedChannel();
		ServerPlayer player = screenPlayer(helper, sent);
		place(helper, POS, RedPowerGates.REDPOWER_COUNTER);
		player.setShiftKeyDown(true);
		helper.assertValueEqual(screens(helper, player, sent), List.of(), "the screens of the counter for who sneaks");
		player.setShiftKeyDown(false);
		helper.assertValueEqual(screens(helper, player, sent), List.of(List.of(10, 1, 1)), "the screens of the counter for who stands");
		helper.setBlock(POS, Blocks.AIR);
		place(helper, POS, RedPowerGates.SEQUENCER);
		player.setShiftKeyDown(true);
		helper.assertValueEqual(screens(helper, player, sent), List.of(List.of(INTERVAL)), "the screens of the sequencer for who sneaks");
		helper.succeed();
	}

	// ---- what a screen asks ----

	@GameTest
	public void settingAnIntervalBelowFourIsRaisedToFour(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		for (var item : List.of(RedPowerGates.REDPOWER_TIMER, RedPowerGates.SEQUENCER, RedPowerGates.STATE_CELL)) {
			place(helper, POS, item);
			for (int asked : new int[] {3, 0, Integer.MIN_VALUE}) {
				set(helper, player, POS, 100);
				helper.assertValueEqual(settings(helper), List.of(100), "the interval of " + item);
				set(helper, player, POS, asked);
				helper.assertValueEqual(settings(helper), List.of(4), "the interval of " + item + " after " + asked + " was asked");
			}
			helper.setBlock(POS, Blocks.AIR);
		}
		helper.succeed();
	}

	/** With the slack that the game gives to the screen of a chest. */
	@GameTest
	public void aSetFromOutOfReachIsRefused(GameTestHelper helper) {
		place(helper, POS, RedPowerGates.REDPOWER_TIMER);
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		double reach = player.blockInteractionRange() + Container.DEFAULT_DISTANCE_BUFFER;
		// The reach is from the eyes to the nearest point of the block.
		Vec3 above = helper.absoluteVec(new Vec3(3.5, 4 - player.getEyeHeight(), 3.5));
		player.snapTo(above.add(0, reach + 0.5, 0));
		set(helper, player, POS, 100);
		helper.assertValueEqual(settings(helper), List.of(INTERVAL), "the interval asked from afar");
		player.snapTo(above.add(0, reach - 0.5, 0));
		set(helper, player, POS, 100);
		helper.assertValueEqual(settings(helper), List.of(100), "the interval asked in reach");
		helper.succeed();
	}

	@GameTest
	public void aSetWithTheWrongNumberOfValuesIsRefused(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		place(helper, POS, RedPowerGates.REDPOWER_TIMER);
		for (int[] wrong : new int[][] {{}, {100, 100}, {100, 100, 100}}) {
			set(helper, player, POS, wrong);
			helper.assertValueEqual(settings(helper), List.of(INTERVAL), "the interval after " + wrong.length + " values");
		}
		helper.setBlock(POS, Blocks.AIR);
		place(helper, POS, RedPowerGates.REDPOWER_COUNTER);
		for (int[] wrong : new int[][] {{}, {100}, {100, 100}}) {
			set(helper, player, POS, wrong);
			helper.assertValueEqual(settings(helper), List.of(10, 1, 1), "the counter after " + wrong.length + " values");
		}
		helper.succeed();
	}

	@GameTest
	public void aSpectatorCannotSet(GameTestHelper helper) {
		place(helper, POS, RedPowerGates.REDPOWER_TIMER);
		// The mock player of the game is never a spectator.
		ServerPlayer player = screenPlayer(helper, new EmbeddedChannel());
		player.setGameMode(GameType.SPECTATOR);
		helper.assertTrue(player.isSpectator(), "the player of the scene is no spectator");
		set(helper, player, POS, 100);
		helper.assertValueEqual(settings(helper), List.of(INTERVAL), "the interval asked by a spectator");
		player.setGameMode(GameType.ADVENTURE);
		set(helper, player, POS, 100);
		helper.assertValueEqual(settings(helper), List.of(100), "the interval asked by the same player, no longer a spectator");
		helper.succeed();
	}

	/** A gate with no screen, a wire, blocks of the game and a chunk that is not loaded, which stays so. */
	@GameTest
	public void aSetOnABlockThatIsNoTargetDoesNothing(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		place(helper, POS, RedPowerGates.NOT_GATE);
		List<Runnable> scenes = List.of(() -> { },
				() -> RedPowerWireKit.onStone(helper, POS, WireKind.RED_ALLOY, RedPowerWireKit.NO_COLOUR),
				() -> helper.setBlock(POS, Blocks.CHEST), () -> helper.setBlock(POS, Blocks.STONE));
		for (Runnable scene : scenes) {
			scene.run();
			Block block = helper.getBlockState(POS).getBlock();
			CompoundTag before = saved(helper);
			for (int[] values : new int[][] {{}, {100}, {100, 100, 100}}) {
				set(helper, player, POS, values);
			}
			helper.assertFalse(GatePayloads.open(player, helper.absolutePos(POS)), "a screen for " + block);
			helper.assertBlockPresent(block, POS);
			helper.assertValueEqual(saved(helper), before, "what is saved of " + block);
			helper.setBlock(POS, Blocks.AIR);
		}
		BlockPos far = POS.offset(0, 0, 80_000);
		Vec3 near = player.position();
		player.snapTo(helper.absoluteVec(Vec3.atCenterOf(far)));
		set(helper, player, far, 100);
		boolean loaded = helper.getLevel().hasChunkAt(helper.absolutePos(far));
		player.snapTo(near);
		helper.assertFalse(loaded, "the request loaded the chunk");
		helper.succeed();
	}

	/** What the block entity there saves; empty when there is none. */
	private static CompoundTag saved(GameTestHelper helper) {
		var entity = helper.getLevel().getBlockEntity(helper.absolutePos(POS));
		return entity == null ? new CompoundTag() : entity.saveWithFullMetadata(helper.getLevel().registryAccess());
	}

	/** Lets a test move the day, and puts the day and the jumps back in the same tick: every other gate counts by them. */
	private static void withClock(ServerLevel level, Consumer<Holder<WorldClock>> test) {
		Holder<WorldClock> clock = overworldClock(level);
		RedPowerClock.observe(level.getServer());
		long day = level.clockManager().getInstance(clock).totalTicks();
		long jumps = RedPowerClock.jumps(level);
		try {
			test.accept(clock);
		} finally {
			level.clockManager().setTotalTicks(clock, day);
			Jumps before = new Jumps(jumps);
			before.setDirty();
			level.getServer().overworld().getDataStorage().set(Jumps.TYPE, before);
			RedPowerClock.forget();
			RedPowerClock.observe(level.getServer());
		}
	}

	private static Holder<WorldClock> overworldClock(ServerLevel level) {
		return level.getServer().overworld().dimensionType().defaultClock().orElseThrow();
	}
}
