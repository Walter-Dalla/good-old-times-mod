package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.WirelessTestKit.boltsTo;
import static com.goodoldtimes.gametest.WirelessTestKit.emits;
import static com.goodoldtimes.gametest.WirelessTestKit.frequencyIs;
import static com.goodoldtimes.gametest.WirelessTestKit.jammer;
import static com.goodoldtimes.gametest.WirelessTestKit.jammerAt;
import static com.goodoldtimes.gametest.WirelessTestKit.player;
import static com.goodoldtimes.gametest.WirelessTestKit.power;
import static com.goodoldtimes.gametest.WirelessTestKit.receiver;
import static com.goodoldtimes.gametest.WirelessTestKit.sees;
import static com.goodoldtimes.gametest.WirelessTestKit.stopJammer;
import static com.goodoldtimes.gametest.WirelessTestKit.transmitter;
import static com.goodoldtimes.gametest.WirelessTestKit.unload;
import static com.goodoldtimes.gametest.WirelessTestKit.watcher;

import com.goodoldtimes.gametest.WirelessTestKit.TransmitterEntity;
import java.util.List;

import com.goodoldtimes.wirelessredstone.BoltServer.BoltPayload;
import com.goodoldtimes.wirelessredstone.JamServer;
import com.goodoldtimes.wirelessredstone.JamServer.InRange;
import com.goodoldtimes.wirelessredstone.WirelessDevices;
import com.goodoldtimes.wirelessredstone.WirelessFrequency;

import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * In-world checks of jamming. Frequencies 4100 to 4199. A test with a jammer runs high in the air, in
 * the middle of its structure: what the test beside has there is out of the jammer's range, and so are
 * the creatures of every other test.
 */
public class WirelessJamGameTests {
	private static final BlockPos TRANSMITTER = new BlockPos(1, 2, 1);
	private static final BlockPos RECEIVER = new BlockPos(1, 2, 5);
	private static final BlockPos MOB = new BlockPos(4, 2, 4);
	/** Where the tests with a jammer have it, and a part two blocks from it. */
	private static final BlockPos JAMMER = new BlockPos(4, 100, 4);
	private static final BlockPos NEAR = JAMMER.offset(0, 2, 0);
	/** Where a bolt hits a cow for sure: it ends at the feet, and one from below would touch the soles only. */
	private static final BlockPos BELOW = JAMMER.offset(0, -4, 0);
	/** A term long enough to look inside it. */
	private static final int TERM = 8;
	/** The ticks of the world at which the waits in range start over. */
	private static final int DRAWN_EVERY = 600;
	/** The wait of a part from its draw to its jam: 201 to 400 ticks, and the flight of a bolt two blocks long. */
	private static final int SOONEST = 201;
	private static final int LATEST = 400 + 20;
	/** Enough for a watcher to be sent the chunk they are in, with the whole build beside, and to see a bolt. */
	private static final int WATCHED_TICKS = 1000;
	/** The ticks of the world at which the creatures in range are drawn again. */
	private static final int DRAWN_AGAIN = 10;
	/**
	 * Enough for a creature to be hit twice. Drawn again every 10 ticks, it is hit in each of those by one
	 * chance in 10: the wait has no end that is certain, and 2000 ticks miss it once in a hundred million.
	 */
	private static final int CREATURE_TICKS = 2000;
	/** A jammed creature in range is hit at each multiple of this. */
	private static final int HIT_AGAIN = 200;
	/** Runs from when the far chunk is let go: enough for it to be saved and gone. */
	private static final int FAR_TERM = 400;
	/** Holds a chunk loaded; those beside it are held a level lower, where they can no longer be reached and do not unload. */
	private static final TicketType HELD = Registry.register(BuiltInRegistries.TICKET_TYPE,
			Identifier.fromNamespaceAndPath("good-old-times-gametest", "wireless_jam_held"), new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING));

	static {
		WirelessTestKit.register();
	}

	@GameTest
	public void aJammedTransmitterStopsAndResumesWhenTheTermEnds(GameTestHelper helper) {
		int frequency = 4100;
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(TRANSMITTER);
		transmitter(helper, TRANSMITTER, frequency);
		receiver(helper, RECEIVER, frequency);
		power(helper, TRANSMITTER, true);
		JamServer.jamNode(level, at, TERM);
		check(helper, JamServer.isJammed(level, at), "the transmitter is not jammed");
		frequencyIs(helper, frequency, false);
		emits(helper, RECEIVER, false);
		// A change of its signal does not put it back.
		power(helper, TRANSMITTER, false);
		power(helper, TRANSMITTER, true);
		frequencyIs(helper, frequency, false);
		helper.startSequence()
				.thenExecuteAfter(TERM / 2, () -> frequencyIs(helper, frequency, false))
				.thenExecuteAfter(TERM / 2 + 1, () -> {
					check(helper, !JamServer.isJammed(level, at), "the term is over and the transmitter is still jammed");
					frequencyIs(helper, frequency, true);
					emits(helper, RECEIVER, true);
				}).thenSucceed();
	}

	@GameTest
	public void aJammedReceiverHearsNothingUntilItIsFreed(GameTestHelper helper) {
		int frequency = 4101;
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(RECEIVER);
		transmitter(helper, TRANSMITTER, frequency);
		receiver(helper, RECEIVER, frequency);
		power(helper, TRANSMITTER, true);
		JamServer.jamNode(level, at, TERM * 100);
		emits(helper, RECEIVER, false);
		power(helper, TRANSMITTER, false);
		power(helper, TRANSMITTER, true);
		emits(helper, RECEIVER, false);
		JamServer.freeNode(level, at);
		emits(helper, RECEIVER, true);
		helper.succeed();
	}

	@GameTest
	public void aReloadClearsTheJam(GameTestHelper helper) {
		int frequency = 4102;
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(TRANSMITTER);
		transmitter(helper, TRANSMITTER, frequency);
		receiver(helper, RECEIVER, frequency);
		power(helper, TRANSMITTER, true);
		JamServer.jamNode(level, at, TERM * 100);
		frequencyIs(helper, frequency, false);
		unload(helper, TRANSMITTER);
		helper.startSequence().thenIdle(3).thenExecute(() -> {
			check(helper, !JamServer.isJammed(level, at), "the reloaded transmitter is still jammed");
			frequencyIs(helper, frequency, true);
			emits(helper, RECEIVER, true);
		}).thenSucceed();
	}

	/** Breaking a jammed block forgets the jam: the next one placed there is free. */
	@GameTest
	public void aBrokenBlockTakesItsJamAway(GameTestHelper helper) {
		int frequency = 4103;
		ServerLevel level = helper.getLevel();
		transmitter(helper, TRANSMITTER, frequency);
		JamServer.jamNode(level, helper.absolutePos(TRANSMITTER), TERM * 100);
		helper.destroyBlock(TRANSMITTER);
		check(helper, !JamServer.isJammed(level, helper.absolutePos(TRANSMITTER)), "the jam stayed where no block is");
		transmitter(helper, TRANSMITTER, frequency);
		power(helper, TRANSMITTER, true);
		frequencyIs(helper, frequency, true);
		helper.succeed();
	}

	/** Waiting for the first bolt is not a jam, and the wait changes nothing when it ends with no jammer near. */
	@GameTest
	public void aBlockThatWaitsForABoltStillTransmits(GameTestHelper helper) {
		int frequency = 4104;
		ServerLevel level = helper.getLevel();
		transmitter(helper, TRANSMITTER, frequency);
		power(helper, TRANSMITTER, true);
		JamServer.jamNodeSometime(level, helper.absolutePos(TRANSMITTER));
		helper.startSequence().thenIdle(3).thenExecute(() -> {
			check(helper, !JamServer.isJammed(level, helper.absolutePos(TRANSMITTER)), "a block that waits is jammed");
			frequencyIs(helper, frequency, true);
		}).thenSucceed();
	}

	/** The jam of a transmitter ends with nobody near it: its chunk is woken for it to transmit again. */
	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS * 2)
	public void aFarTransmitterTransmitsAgainWhenItsTermEnds(GameTestHelper helper) {
		int frequency = 4106;
		ServerLevel level = helper.getLevel();
		BlockPos far = WirelessEtherGameTests.far(helper, 4);
		receiver(helper, RECEIVER, frequency);
		level.setBlockAndUpdate(far, WirelessTestKit.TRANSMITTER.defaultBlockState());
		TransmitterEntity placed = (TransmitterEntity) level.getBlockEntity(far);
		placed.setFrequency(frequency);
		level.setBlockAndUpdate(far.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		emits(helper, RECEIVER, true);
		helper.startSequence()
				.thenWaitUntil(() -> {
					// The term is renewed while the block can be reached: how long the unload takes is up to the disk.
					if (WirelessEtherGameTests.chunkNow(level, far) != null) {
						JamServer.jamNode(level, far, FAR_TERM);
					}
					WirelessEtherGameTests.isUnloaded(helper, placed);
				})
				.thenExecute(() -> {
					check(helper, JamServer.isJammed(level, far), "the term ended before the chunk unloaded");
					frequencyIs(helper, frequency, false);
				})
				.thenWaitUntil(() -> check(helper, !JamServer.isJammed(level, far), "the term is not over"))
				.thenWaitUntil(() -> {
					frequencyIs(helper, frequency, true);
					emits(helper, RECEIVER, true);
				}).thenSucceed();
	}

	/**
	 * The chunk beside is held, so the far one is kept in memory at a level where nothing reaches its blocks. The
	 * wake brings it back with no load, which leaves the block to the queue of those that were freed.
	 */
	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS)
	public void aJamThatEndsInAHeldChunkGivesTheBlockBack(GameTestHelper helper) {
		int frequency = 4109;
		ServerLevel level = helper.getLevel();
		BlockPos far = WirelessEtherGameTests.far(helper, 5);
		ChunkPos chunk = ChunkPos.containing(far);
		ChunkPos beside = new ChunkPos(chunk.x() + 1, chunk.z());
		level.getChunkSource().addTicketWithRadius(HELD, beside, 0);
		receiver(helper, RECEIVER, frequency);
		level.setBlockAndUpdate(far, WirelessTestKit.TRANSMITTER.defaultBlockState());
		TransmitterEntity placed = (TransmitterEntity) level.getBlockEntity(far);
		placed.setFrequency(frequency);
		level.setBlockAndUpdate(far.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		emits(helper, RECEIVER, true);
		helper.startSequence()
				.thenWaitUntil(() -> {
					if (WirelessEtherGameTests.chunkNow(level, far) != null) {
						JamServer.jamNode(level, far, TERM);
						throw helper.assertionException(Component.literal("the far chunk can still be reached"));
					}
				})
				.thenExecute(() -> {
					check(helper, JamServer.isJammed(level, far), "the term ended while the chunk was within reach");
					frequencyIs(helper, frequency, false);
				})
				.thenWaitUntil(() -> check(helper, !JamServer.isJammed(level, far), "the term is not over"))
				.thenWaitUntil(() -> {
					frequencyIs(helper, frequency, true);
					emits(helper, RECEIVER, true);
				})
				.thenExecute(() -> {
					check(helper, !placed.isRemoved(), "the chunk loaded again, so its load gave the block back");
					check(helper, placed.freed == 1, "the transmitter was freed " + placed.freed + " times");
					level.getChunkSource().removeTicketWithRadius(HELD, beside, 0);
				}).thenSucceed();
	}

	/** A jammed block that is made to wait for a bolt is out of the ether until the wait ends, 201 to 400 ticks later. */
	@GameTest(maxTicks = 500)
	public void aBlockJammedAgainComesBackOnce(GameTestHelper helper) {
		int frequency = 4107;
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(TRANSMITTER);
		TransmitterEntity placed = transmitter(helper, TRANSMITTER, frequency);
		power(helper, TRANSMITTER, true);
		JamServer.jamNode(level, at, TERM * 100);
		JamServer.jamNode(level, at, TERM * 100);
		JamServer.jamNodeSometime(level, at);
		frequencyIs(helper, frequency, false);
		check(helper, placed.freed == 0, "the wait ended the jam at once");
		helper.startSequence()
				.thenWaitUntil(() -> frequencyIs(helper, frequency, true))
				.thenIdle(5)
				.thenExecute(() -> check(helper, placed.freed == 1, "the transmitter was freed " + placed.freed + " times"))
				.thenSucceed();
	}

	/** A bolt cut while such a block waits frees it as well. */
	@GameTest
	public void aWaitingBlockThatWasJammedIsFreedByACutBolt(GameTestHelper helper) {
		int frequency = 4108;
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(TRANSMITTER);
		TransmitterEntity placed = transmitter(helper, TRANSMITTER, frequency);
		power(helper, TRANSMITTER, true);
		JamServer.jamNode(level, at, TERM * 100);
		JamServer.jamNodeSometime(level, at);
		JamServer.freeNode(level, at);
		frequencyIs(helper, frequency, true);
		check(helper, placed.freed == 1, "the transmitter was freed " + placed.freed + " times");
		helper.succeed();
	}

	@GameTest
	public void aJamNearAWorkingJammerIsRenewed(GameTestHelper helper) {
		int frequency = 4110;
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(NEAR);
		BlockPos edge = JAMMER.offset(0, 10, 0);
		transmitter(helper, NEAR, frequency);
		transmitter(helper, edge, frequency + 1);
		power(helper, NEAR, true);
		power(helper, edge, true);
		jammer(helper, JAMMER);
		JamServer.jamNode(level, at, TERM);
		JamServer.jamNode(level, helper.absolutePos(edge), TERM);
		helper.startSequence().thenIdle(TERM + 3).thenExecute(() -> {
			check(helper, JamServer.isJammed(level, at), "the term is over and the jammer did not renew it");
			frequencyIs(helper, frequency, false);
			check(helper, !JamServer.isJammed(level, helper.absolutePos(edge)), "a block at 10 blocks sharp was jammed again");
			frequencyIs(helper, frequency + 1, true);
		}).thenSucceed();
	}

	@GameTest
	public void aStoppedJammerLetsTheJamEnd(GameTestHelper helper) {
		theJamEndsAfter(helper, 4112, () -> stopJammer(helper, JAMMER));
	}

	@GameTest
	public void aRemovedJammerLetsTheJamEnd(GameTestHelper helper) {
		theJamEndsAfter(helper, 4113, () -> JamServer.removeJammer(helper.getLevel(), helper.absolutePos(JAMMER)));
	}

	/** The jam of a jammer that is no more lasts its term, and is not renewed. */
	private static void theJamEndsAfter(GameTestHelper helper, int frequency, Runnable ending) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(NEAR);
		transmitter(helper, NEAR, frequency);
		power(helper, NEAR, true);
		jammer(helper, JAMMER);
		JamServer.jamNode(level, at, TERM);
		ending.run();
		check(helper, JamServer.isJammed(level, at), "the jam ended with the jammer, before its term");
		helper.startSequence().thenIdle(TERM + 2).thenExecute(() -> {
			check(helper, !JamServer.isJammed(level, at), "the term is over and the transmitter is still jammed");
			frequencyIs(helper, frequency, true);
		}).thenSucceed();
	}

	@GameTest(maxTicks = DRAWN_EVERY * 2)
	public void aTransmitterPlacedNearAJammerIsJammedInTime(GameTestHelper helper) {
		int frequency = 4117;
		jammedInTime(helper, NEAR, () -> jammer(helper, JAMMER), () -> {
			transmitter(helper, NEAR, frequency);
			power(helper, NEAR, true);
			frequencyIs(helper, frequency, true);
		}, () -> frequencyIs(helper, frequency, false));
	}

	/** The part is there first; a receiver waits as a transmitter does. */
	@GameTest(maxTicks = DRAWN_EVERY * 2)
	public void aReceiverIsJammedInTimeByAJammerThatStarts(GameTestHelper helper) {
		receiver(helper, NEAR, 4118);
		jammedInTime(helper, NEAR, () -> {
		}, () -> jammer(helper, JAMMER), () -> {
		});
	}

	/** A load is a call with the focus it had. The part has no clock, which is how a cut bolt leaves one. */
	@GameTest(maxTicks = DRAWN_EVERY * 2)
	public void aJammerThatLoadsAgainStartsTheWaitsAgain(GameTestHelper helper) {
		BlockPos jammer = helper.absolutePos(JAMMER);
		receiver(helper, NEAR, 4125);
		jammedInTime(helper, NEAR, () -> jammer(helper, JAMMER), () -> {
			JamServer.freeNode(helper.getLevel(), helper.absolutePos(NEAR));
			JamServer.setJammer(helper.getLevel(), jammer, Vec3.atCenterOf(jammer), true);
		}, () -> {
		});
	}

	@GameTest(maxTicks = DRAWN_EVERY * 2)
	public void aJammerThatTurnsStartsNoWait(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos jammer = helper.absolutePos(JAMMER);
		receiver(helper, NEAR, 4126);
		early(helper, () -> jammer(helper, JAMMER))
				.thenExecute(() -> {
					JamServer.freeNode(level, helper.absolutePos(NEAR));
					JamServer.setJammer(level, jammer, Vec3.atLowerCornerOf(jammer), true);
				})
				.thenExecuteFor(LATEST, () -> check(helper, !JamServer.isJammed(level, helper.absolutePos(NEAR)), "the turn started a wait"))
				.thenSucceed();
	}

	/** The load frees the part and erases its clock. The jammer already works, so only the load itself can make the part wait again. */
	@GameTest(maxTicks = DRAWN_EVERY * 2)
	public void aPartLoadedNearAJammerIsJammedAgain(GameTestHelper helper) {
		int frequency = 4119;
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(NEAR);
		transmitter(helper, NEAR, frequency);
		power(helper, NEAR, true);
		jammedInTime(helper, NEAR, () -> jammer(helper, JAMMER), () -> {
			JamServer.jamNode(level, at, TERM * 1000);
			unload(helper, NEAR);
			helper.runAfterDelay(2, () -> {
				check(helper, !JamServer.isJammed(level, at), "the reloaded transmitter is still jammed");
				frequencyIs(helper, frequency, true);
			});
		}, () -> frequencyIs(helper, frequency, false));
	}

	/**
	 * Does something early between two draws, and expects the part to be jammed after its first wait: a part
	 * that only waited for the next draw would be late.
	 *
	 * @param before what must already stand when the cause comes, such as a working jammer
	 */
	private static void jammedInTime(GameTestHelper helper, BlockPos part, Runnable before, Runnable cause, Runnable whenJammed) {
		ServerLevel level = helper.getLevel();
		long[] start = new long[1];
		early(helper, before)
				.thenExecute(() -> {
					cause.run();
					start[0] = level.getGameTime();
				})
				.thenIdle(3)
				.thenWaitUntil(() -> check(helper, JamServer.isJammed(level, helper.absolutePos(part)), "the part is not jammed"))
				.thenExecute(() -> {
					long took = level.getGameTime() - start[0];
					check(helper, took >= SOONEST && took <= LATEST, "jammed after " + took + " ticks");
					whenJammed.run();
				}).thenSucceed();
	}

	/**
	 * Waits until the whole of a wait fits before the next draw, and only then starts the jammer: that takes
	 * up to {@link #LATEST} ticks, in which a jammer already there would fire at the part, or jam it.
	 *
	 * @param before run then, 2 ticks before what follows, for the end of a tick to deal with it
	 */
	private static GameTestSequence early(GameTestHelper helper, Runnable before) {
		return helper.startSequence()
				.thenWaitUntil(() -> {
					long sinceTheDraw = helper.getLevel().getGameTime() % DRAWN_EVERY;
					check(helper, sinceTheDraw > 0 && sinceTheDraw + 2 + LATEST < DRAWN_EVERY, "a draw is near");
				})
				.thenExecute(before)
				.thenIdle(2);
	}

	/** Its own signal does not put a jammed transmitter back, not even one that waits for its next bolt and no longer counts as jammed. */
	@GameTest
	public void flickingTheLeverDoesNotFreeAJammedTransmitter(GameTestHelper helper) {
		int frequency = 4120;
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(NEAR);
		transmitter(helper, NEAR, frequency);
		jammer(helper, JAMMER);
		JamServer.jamNode(level, at, TERM * 100);
		for (int flick = 0; flick < 3; flick++) {
			power(helper, NEAR, true);
			frequencyIs(helper, frequency, false);
			check(helper, JamServer.isJammed(level, at), "its signal ended the jam");
			power(helper, NEAR, false);
		}
		JamServer.jamNodeSometime(level, at);
		check(helper, !JamServer.isJammed(level, at), "a block that waits counts as jammed");
		power(helper, NEAR, true);
		frequencyIs(helper, frequency, false);
		helper.succeed();
	}

	/** Each change of the signal starts the wait over. The transmitter beside, which stays on, shows the jammer works. */
	@GameTest(maxTicks = DRAWN_EVERY * 2)
	public void aFastPulseIsNeverJammed(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos steady = JAMMER.offset(0, -3, 0);
		transmitter(helper, NEAR, 4121);
		transmitter(helper, steady, 4122);
		jammer(helper, JAMMER);
		boolean[] on = new boolean[1];
		int[] ticks = new int[1];
		helper.startSequence().thenExecuteFor(DRAWN_EVERY + LATEST, () -> {
			if (ticks[0]++ % (SOONEST - 1) == 0) {
				on[0] = !on[0];
				power(helper, NEAR, on[0]);
			}
			check(helper, !JamServer.isJammed(level, helper.absolutePos(NEAR)), "jammed between two changes of its signal");
		}).thenExecute(() -> {
			check(helper, JamServer.isJammed(level, helper.absolutePos(steady)), "the steady transmitter is not jammed");
		}).thenSucceed();
	}

	/**
	 * A part in range with no clock, which is how a cut bolt leaves one, waits from the next draw: so the
	 * jam comes so many ticks after a multiple of 600, whenever the test began.
	 */
	@GameTest(maxTicks = DRAWN_EVERY * 2)
	public void aNodeInRangeIsDrawnEverySixHundredTicks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(NEAR);
		BlockPos edge = JAMMER.offset(0, 10, 0);
		receiver(helper, NEAR, 4123);
		receiver(helper, edge, 4123);
		jammer(helper, JAMMER);
		helper.startSequence()
				.thenIdle(2)
				.thenExecute(() -> JamServer.freeNode(level, at))
				.thenWaitUntil(() -> check(helper, JamServer.isJammed(level, at), "the receiver is not jammed"))
				.thenExecute(() -> {
					long since = level.getGameTime() % DRAWN_EVERY;
					check(helper, since >= SOONEST && since <= LATEST, "jammed " + since + " ticks after a draw");
					check(helper, !JamServer.isJammed(level, helper.absolutePos(edge)), "a part at 10 blocks sharp was jammed");
				}).thenSucceed();
	}

	/**
	 * A jammer goes on renewing a jam in an area that unloaded, with nothing drawn and no chunk loaded for
	 * it. The original loaded the chunk instead.
	 */
	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS)
	public void aFarJammedPartStaysJammedNearAWorkingJammer(GameTestHelper helper) {
		int frequency = 4114;
		ServerLevel level = helper.getLevel();
		BlockPos far = WirelessEtherGameTests.far(helper, 6);
		level.setBlockAndUpdate(far, WirelessTestKit.TRANSMITTER.defaultBlockState());
		TransmitterEntity placed = (TransmitterEntity) level.getBlockEntity(far);
		placed.setFrequency(frequency);
		level.setBlockAndUpdate(far.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		jammerAt(helper, far.above(3), Vec3.atCenterOf(far.above(3)));
		helper.startSequence()
				.thenWaitUntil(() -> {
					if (WirelessEtherGameTests.chunkNow(level, far) != null) {
						JamServer.jamNode(level, far, FAR_TERM);
					}
					WirelessEtherGameTests.isUnloaded(helper, placed);
				})
				.thenExecuteFor(FAR_TERM + 100, () -> {
					check(helper, JamServer.isJammed(level, far), "the jam ended with the jammer near");
					check(helper, WirelessEtherGameTests.chunkNow(level, far) == null, "the jam loaded the chunk");
					frequencyIs(helper, frequency, false);
				}).thenSucceed();
	}

	/** The focus is the point the jammer gave, off the middle of its block, and the bolt jams the part it is fired at. */
	@GameTest(maxTicks = WATCHED_TICKS)
	public void aJamNearAJammerDrawsABoltFromItsFocus(GameTestHelper helper) {
		int frequency = 4115;
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(NEAR);
		Vec3 focus = Vec3.atCenterOf(helper.absolutePos(JAMMER)).add(0.3125, 0.24, 0.0);
		transmitter(helper, NEAR, frequency);
		EmbeddedChannel sent = new EmbeddedChannel();
		ServerPlayer watcher = watcher(helper, Vec3.atCenterOf(JAMMER.offset(2, 0, 0)), sent);
		helper.startSequence().thenWaitUntil(() -> sees(helper, watcher, sent, JAMMER)).thenExecute(() -> {
			jammerAt(helper, helper.absolutePos(JAMMER), focus);
			JamServer.jamNode(level, at, TERM);
		}).thenIdle(TERM + 40).thenExecute(() -> {
			List<BoltPayload> bolts = boltsTo(sent, Vec3.atCenterOf(at));
			check(helper, bolts.size() == 1, bolts.size() + " bolts at the transmitter");
			check(helper, bolts.getFirst().from().equals(focus), "the bolt left from " + bolts.getFirst().from() + ", not from " + focus);
			check(helper, JamServer.isJammed(level, at), "the bolt freed the transmitter");
		}).thenSucceed();
	}

	/** The cow stands inside the block of a transmitter, which would be jammed if it were the target of the bolt. */
	@GameTest(maxTicks = WATCHED_TICKS)
	public void aBoltAtACreatureHasNoTargetNode(GameTestHelper helper) {
		int frequency = 4116;
		transmitter(helper, BELOW, frequency);
		Mob cow = stillCow(helper, Vec3.atCenterOf(BELOW));
		EmbeddedChannel sent = new EmbeddedChannel();
		ServerPlayer watcher = watcher(helper, Vec3.atCenterOf(JAMMER.offset(2, 0, 0)), sent);
		helper.startSequence().thenWaitUntil(() -> sees(helper, watcher, sent, JAMMER)).thenExecute(() -> {
			jammer(helper, JAMMER);
			// One tick before a jammed creature is hit again.
			JamServer.jamEntity(cow, HIT_AGAIN + 1);
		}).thenWaitUntil(() -> check(helper, cow.getHealth() < cow.getMaxHealth(), "the bolt did not hurt the cow")).thenIdle(20).thenExecute(() -> {
			check(helper, !boltsTo(sent, cow.position()).isEmpty(), "no bolt was fired at the feet of the cow");
			check(helper, !JamServer.isJammed(helper.getLevel(), helper.absolutePos(BELOW)), "the bolt at the cow jammed the block it stands in");
		}).thenSucceed();
	}

	/** The bolt hurts, and the jam stops the remote in the player's hand. */
	@GameTest(maxTicks = CREATURE_TICKS)
	public void aPlayerNearAJammerIsHitAndJammed(GameTestHelper helper) {
		int frequency = 4124;
		ServerPlayer player = player(helper, GameType.SURVIVAL, Vec3.atCenterOf(NEAR));
		ItemStack remote = new ItemStack(WirelessDevices.REMOTE);
		WirelessFrequency.set(remote, frequency);
		player.setItemInHand(InteractionHand.MAIN_HAND, remote);
		player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
		frequencyIs(helper, frequency, true);
		jammer(helper, JAMMER);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, JamServer.isJammed(player), "the player is not jammed"))
				.thenExecute(() -> check(helper, player.getHealth() < player.getMaxHealth(), "the player was jammed and not hurt"))
				.thenExecuteAfter(2, () -> frequencyIs(helper, frequency, false))
				.thenExecuteFor(DRAWN_AGAIN * 3, () -> check(helper, JamServer.isJammed(player), "a jammed player was drawn again"))
				.thenSucceed();
	}

	/** A creature that is no player is drawn again though jammed, which ends its jam and brings the next bolt soon. */
	@GameTest(maxTicks = CREATURE_TICKS)
	public void aMobNearAJammerIsHurt(GameTestHelper helper) {
		Mob cow = stillCow(helper, Vec3.atCenterOf(BELOW));
		jammer(helper, JAMMER);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, cow.getHealth() < cow.getMaxHealth(), "no bolt hurt the cow"))
				.thenWaitUntil(() -> check(helper, cow.isDeadOrDying(), "no other bolt hurt the cow"))
				.thenSucceed();
	}

	/** Nine blocks away on each axis it is in the box, and 15 blocks from the jammer. Losing a long jam shows it is drawn. */
	@GameTest(maxTicks = CREATURE_TICKS)
	public void aCreatureInTheCornerOfTheBoxIsNeverHit(GameTestHelper helper) {
		// Lower than the jammers of the other tests: this corner is over the structure beside.
		BlockPos jammer = JAMMER.below(45);
		Mob corner = stillCow(helper, Vec3.atCenterOf(jammer.offset(9, 9, 9)));
		Mob outside = stillCow(helper, Vec3.atCenterOf(jammer.offset(0, 11, 0)));
		JamServer.jamEntity(corner, TERM * 1000);
		JamServer.jamEntity(outside, TERM * 1000);
		jammer(helper, jammer);
		helper.startSequence().thenIdle(DRAWN_AGAIN + 1).thenExecuteFor(300, () -> {
			check(helper, !JamServer.isJammed(corner), "the cow in the corner was not drawn again, or was jammed");
			check(helper, JamServer.isJammed(outside), "a cow out of the box was drawn");
			check(helper, corner.getHealth() == corner.getMaxHealth(), "a bolt hit the cow in the corner");
		}).thenSucceed();
	}

	/** The stopped jammer draws nobody, so a jam stays, and fires at nobody. */
	@GameTest(maxTicks = CREATURE_TICKS)
	public void nothingHappensToCreaturesNearAStoppedJammer(GameTestHelper helper) {
		Mob jammed = stillCow(helper, Vec3.atCenterOf(NEAR));
		Mob free = stillCow(helper, Vec3.atCenterOf(BELOW));
		JamServer.jamEntity(jammed, TERM * 1000);
		jammer(helper, JAMMER);
		stopJammer(helper, JAMMER);
		helper.startSequence().thenExecuteFor(300, () -> {
			check(helper, JamServer.isJammed(jammed) && !JamServer.isJammed(free), "a stopped jammer changed a jam");
			check(helper, jammed.getHealth() == jammed.getMaxHealth() && free.getHealth() == free.getMaxHealth(), "a stopped jammer fired");
		}).thenSucceed();
	}

	/** A cow that stays where it is, in the air. */
	private static Mob stillCow(GameTestHelper helper, Vec3 at) {
		Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, BlockPos.containing(at));
		cow.setNoAi(true);
		cow.setNoGravity(true);
		cow.snapTo(helper.absoluteVec(at));
		return cow;
	}

	@GameTest
	public void aJammedMobIsFreeWhenTheTermEnds(GameTestHelper helper) {
		LivingEntity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, MOB);
		check(helper, !JamServer.isJammed(cow), "a cow is born jammed");
		JamServer.jamEntity(cow, TERM);
		check(helper, JamServer.isJammed(cow), "the cow is not jammed");
		helper.startSequence()
				.thenExecuteAfter(TERM / 2, () -> check(helper, JamServer.isJammed(cow), "the jam ended too soon"))
				.thenExecuteAfter(TERM / 2 + 1, () -> check(helper, !JamServer.isJammed(cow), "the term is over and the cow is still jammed"))
				.thenSucceed();
	}

	@GameTest
	public void deathEndsAPlayersJam(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		JamServer.jamEntity(player, TERM * 100);
		check(helper, JamServer.isJammed(player), "the player is not jammed");
		player.hurtServer(helper.getLevel(), player.damageSources().source(JamServer.BOLT), 1000.0F);
		check(helper, player.isDeadOrDying(), "the player survived");
		check(helper, !JamServer.isJammed(player), "the jam outlived the player");
		JamServer.jamEntity(player, TERM);
		check(helper, !JamServer.isJammed(player), "a dead player was jammed");
		helper.succeed();
	}

	@GameTest
	public void theRangeFindsBlocksAndCreatures(GameTestHelper helper) {
		int frequency = 4105;
		ServerLevel level = helper.getLevel();
		transmitter(helper, TRANSMITTER, frequency);
		receiver(helper, RECEIVER, frequency);
		LivingEntity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, MOB);
		BlockPos transmitter = helper.absolutePos(TRANSMITTER);
		BlockPos receiver = helper.absolutePos(RECEIVER);
		JamServer.jamNode(level, receiver, TERM);
		InRange near = JamServer.inRange(level, Vec3.atLowerCornerOf(transmitter).add(0.0, 5.0, 0.0));
		check(helper, near.nodes().contains(transmitter), "the transmitter was not found");
		check(helper, near.nodes().contains(receiver), "the jammed receiver was not found");
		check(helper, near.creatures().contains(cow), "the cow was not found");
		InRange edge = JamServer.inRange(level, Vec3.atLowerCornerOf(transmitter).add(0.0, 10.0, 0.0));
		check(helper, !edge.nodes().contains(transmitter), "a block at 10 blocks sharp was found");
		helper.succeed();
	}
}
