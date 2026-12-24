package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.WirelessEtherGameTests.CHUNK_TICKS;
import static com.goodoldtimes.gametest.WirelessEtherGameTests.far;
import static com.goodoldtimes.gametest.WirelessTestKit.frequencyIs;

import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.goodoldtimes.wirelessredstone.TrackerEntity;
import com.goodoldtimes.wirelessredstone.WirelessEntities;
import com.goodoldtimes.wirelessredstone.WirelessFrequency;
import com.goodoldtimes.wirelessredstone.ether.TrackerRule;
import com.goodoldtimes.wirelessredstone.ether.TrackerRule.State;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the tracker: thrown, held on to a pig, let go. Frequencies 4600 to 4699. */
public class WirelessTrackerGameTests {
	private static final State READY = new State(null, false, 0);
	private static final BlockPos PIG = new BlockPos(5, 2, 4);

	/** Holds a chunk loaded and running. */
	private static final TicketType HELD = Registry.register(BuiltInRegistries.TICKET_TYPE,
			Identifier.fromNamespaceAndPath("good-old-times-gametest", "tracker_held"),
			new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION));

	static {
		WirelessTestKit.register();
	}

	/** The throw of a player: it leaves the hand, reaches the pig and transmits from it. */
	@GameTest(maxTicks = 60)
	public void thrownAtAPigItHoldsOnAndTransmits(GameTestHelper helper) {
		int frequency = 4600;
		floor(helper);
		Mob pig = pig(helper);
		ServerPlayer player = thrower(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, tuned(frequency));
		player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, player.getMainHandItem().isEmpty(), "the throw left the tracker in the hand");
		TrackerEntity tracker = trackers(helper).getFirst();
		helper.runBeforeTestEnd(tracker::discard);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, pig.getUUID().equals(tracker.attachedTo()), "the tracker is not on the pig"))
				.thenExecute(() -> frequencyIs(helper, frequency, true))
				.thenExecute(() -> pig.snapTo(helper.absoluteVec(new Vec3(3.5, 2.0, 2.5))))
				.thenExecuteAfter(2, () -> check(helper, tracker.distanceTo(pig) < 1.5F, "the pig walked and left the tracker behind"))
				.thenExecute(() -> check(helper, pig.getUUID().equals(tracker.attachedTo()), "it let go of a pig that walked"))
				.thenExecute(tracker::discard)
				.thenExecute(() -> frequencyIs(helper, frequency, false))
				.thenSucceed();
	}

	/** Loose it transmits from its first tick; the fire it falls into makes it an item, that still transmits. */
	@GameTest(maxTicks = 60)
	public void aLooseTrackerTransmits(GameTestHelper helper) {
		int frequency = 4601;
		BlockPos fire = new BlockPos(4, 2, 4);
		floor(helper);
		helper.setBlock(fire.below(), Blocks.NETHERRACK);
		helper.setBlock(fire, Blocks.FIRE);
		TrackerEntity tracker = launch(helper, new Vec3(4.5, 4.0, 4.5), Vec3.ZERO, frequency);
		frequencyIs(helper, frequency, false);
		helper.startSequence()
				.thenExecuteAfter(1, () -> {
					check(helper, tracker.tickCount == 1 && tracker.attachedTo() == null, "it is not in its first loose tick, but in tick " + tracker.tickCount);
					frequencyIs(helper, frequency, true);
				})
				.thenWaitUntil(() -> check(helper, tracker.isItem(), "the fire did not make it an item"))
				.thenExecute(() -> {
					check(helper, tracker.isAlive() && !tracker.isOnFire(), "it still burns");
					frequencyIs(helper, frequency, true);
				}).thenSucceed();
	}

	/** The contact is looked for along the move of the tick before. */
	@GameTest(maxTicks = 60)
	public void itAttachesOneTickAfterTouching(GameTestHelper helper) {
		floor(helper);
		Mob pig = pig(helper);
		TrackerEntity tracker = launch(helper, new Vec3(3.5, 3.0, 4.5), new Vec3(0.3, 0.0, 0.0), 4602);
		tracker.setState(READY);
		AABB touch = pig.getBoundingBox().inflate(0.2, 0.1, 0.2);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, touch.contains(tracker.getBoundingBox().getCenter()), "it did not reach the pig"))
				.thenExecute(() -> check(helper, tracker.attachedTo() == null, "it held on in the tick it touched"))
				.thenExecuteAfter(1, () -> check(helper, pig.getUUID().equals(tracker.attachedTo()), "it is still loose one tick after it touched"))
				.thenSucceed();
	}

	@GameTest(maxTicks = 60)
	public void aBurningPigDropsIt(GameTestHelper helper) {
		int frequency = 4603;
		floor(helper);
		Mob pig = pig(helper);
		TrackerEntity tracker = launch(helper, new Vec3(3.9, 2.6, 4.5), new Vec3(0.3, 0.0, 0.0), frequency);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, tracker.attachedTo() != null, "it did not hold on"))
				.thenExecute(() -> pig.igniteForSeconds(5.0F))
				.thenExecuteAfter(2, () -> {
					check(helper, tracker.attachedTo() == null, "it holds on to a burning pig");
					frequencyIs(helper, frequency, true);
				}).thenSucceed();
	}

	/** Two cells from a sticky piston that faces it: the pull of the piston takes it off, the push does not. */
	@GameTest(maxTicks = 60)
	public void aRetractingStickyPistonTakesItOff(GameTestHelper helper) {
		BlockPos piston = new BlockPos(2, 2, 4);
		floor(helper);
		Mob pig = pig(helper);
		pig.snapTo(helper.absoluteVec(new Vec3(5.25, 2.0, 4.5)));
		helper.setBlock(piston, Blocks.STICKY_PISTON, Direction.EAST);
		TrackerEntity tracker = launch(helper, new Vec3(4.2, 2.6, 4.5), new Vec3(0.2, 0.0, 0.0), 4604);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, tracker.attachedTo() != null, "it did not hold on"))
				.thenExecuteAfter(1, () -> {
					BlockPos cell = BlockPos.containing(tracker.getBoundingBox().getCenter());
					check(helper, cell.equals(helper.absolutePos(piston.east(2))), "the tracker is " + cell.subtract(helper.absolutePos(piston)) + " from the piston");
					helper.setBlock(piston.west(), Blocks.REDSTONE_BLOCK);
				})
				.thenExecuteAfter(8, () -> {
					helper.assertBlockPresent(Blocks.PISTON_HEAD, piston.east());
					check(helper, tracker.attachedTo() != null, "the push took it off");
					helper.setBlock(piston.west(), Blocks.AIR);
				})
				.thenWaitUntil(() -> check(helper, tracker.attachedTo() == null, "the pull did not take it off"))
				.thenSucceed();
	}

	@GameTest(maxTicks = 60)
	public void itDisappearsAfterSixThousandLooseTicks(GameTestHelper helper) {
		int frequency = 4605;
		floor(helper);
		TrackerEntity tracker = launch(helper, new Vec3(4.5, 2.0, 4.5), Vec3.ZERO, frequency);
		tracker.setState(new State(null, false, 1 - TrackerRule.LOOSE_TICKS));
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					check(helper, tracker.isAlive(), "it went before its time");
					frequencyIs(helper, frequency, true);
				})
				.thenExecuteAfter(2, () -> {
					check(helper, tracker.isRemoved(), "it is still there");
					frequencyIs(helper, frequency, false);
				}).thenSucceed();
	}

	@GameTest
	public void withNoFrequencyItIsNotThrown(GameTestHelper helper) {
		ServerPlayer player = thrower(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WirelessEntities.WIRELESS_TRACKER));
		player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, player.getMainHandItem().getCount() == 1, "the tracker left the hand");
		check(helper, trackers(helper).isEmpty(), "a tracker with no frequency was thrown");
		helper.succeed();
	}

	/** An item on the ground goes to who walks over it, still tuned. */
	@GameTest
	public void asAnItemItIsPickedUpWithItsFrequency(GameTestHelper helper) {
		int frequency = 4606;
		ServerPlayer player = thrower(helper);
		TrackerEntity tracker = launch(helper, new Vec3(1.5, 2.0, 4.5), Vec3.ZERO, frequency);
		tracker.playerTouch(player);
		check(helper, !tracker.isRemoved(), "it was picked up while it was no item");
		tracker.setState(new State(null, true, TrackerRule.ITEM_TICKS));
		tracker.playerTouch(player);
		check(helper, tracker.isRemoved(), "it was not picked up");
		ItemStack stack = player.getInventory().getItem(0);
		check(helper, stack.is(WirelessEntities.WIRELESS_TRACKER) && WirelessFrequency.of(stack) == frequency, "the player got " + stack);
		helper.succeed();
	}

	/** As after the world is closed on it: the one read back holds on to the same pig, at the same place, and transmits. */
	@GameTest(maxTicks = 60)
	public void aSavedTrackerIsStillAttached(GameTestHelper helper) {
		int frequency = 4607;
		floor(helper);
		Mob pig = pig(helper);
		TrackerEntity tracker = launch(helper, new Vec3(3.9, 2.6, 4.5), new Vec3(0.3, 0.0, 0.0), frequency);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, tracker.attachedTo() != null, "it did not hold on"))
				.thenExecuteAfter(1, () -> {
					Vec3 place = tracker.position();
					State state = tracker.state();
					TrackerEntity read = reloaded(helper, tracker);
					frequencyIs(helper, frequency, false);
					check(helper, read.state().equals(state), "saved as " + state + ", read as " + read.state());
					helper.runAfterDelay(2, () -> {
						check(helper, pig.getUUID().equals(read.attachedTo()), "the one read back is loose");
						check(helper, read.position().closerThan(place, 0.01), "it moved from " + place + " to " + read.position());
						frequencyIs(helper, frequency, true);
						helper.succeed();
					});
				});
	}

	/**
	 * The pig is in the next chunk, which is not loaded: the tracker is silent, its clock stands, and it goes on
	 * waiting. With the chunk loaded the pig is there, and it holds on. Its ticks are run by hand: the game runs
	 * none before the chunks around are loaded.
	 */
	@GameTest(maxTicks = CHUNK_TICKS * 2)
	public void itWaitsForAPigWhoseChunkIsNotLoaded(GameTestHelper helper) {
		int frequency = 4608;
		ServerLevel level = helper.getLevel();
		ChunkPos chunk = ChunkPos.containing(far(helper, 24));
		Vec3 border = new Vec3(chunk.getMaxBlockX() + 1.0, 120.0, chunk.getMinBlockZ() + 8.5);
		Vec3 inside = border.subtract(1.0, 0.0, 0.0);
		level.getChunkSource().addTicketWithRadius(HELD, chunk, 2);
		Mob[] pig = new Mob[1];
		TrackerEntity[] tracker = new TrackerEntity[1];
		State[] waiting = new State[1];
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, level.isPositionEntityTicking(BlockPos.containing(inside)), "the far chunk does not run"))
				.thenExecute(() -> {
					pig[0] = Objects.requireNonNull(EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND));
					pig[0].setNoAi(true);
					pig[0].setNoGravity(true);
					pig[0].setPersistenceRequired();
					pig[0].snapTo(border.add(0.3, 0.0, 0.0), 0.0F, 0.0F);
					pig[0].setYBodyRot(0.0F);
					level.addFreshEntity(pig[0]);
					tracker[0] = TrackerEntity.launch(level, border.add(-0.4, 0.6, 0.0), new Vec3(0.3, 0.0, 0.0), frequency);
					tracker[0].setState(READY);
				})
				.thenWaitUntil(() -> check(helper, tracker[0].attachedTo() != null, "it did not hold on"))
				.thenExecuteAfter(1, () -> {
					check(helper, ChunkPos.containing(tracker[0].blockPosition()).equals(chunk), "the tracker is in the pig's chunk");
					level.getChunkSource().removeTicketWithRadius(HELD, chunk, 2);
				})
				.thenWaitUntil(() -> check(helper, tracker[0].isRemoved() && pig[0].isRemoved(), "the far chunks are still loaded"))
				.thenExecute(() -> hold(helper, level, inside, 0))
				.thenWaitUntil(() -> check(helper, level.getEntity(tracker[0].getUUID()) != null, "the tracker was not read back"))
				.thenExecute(() -> {
					tracker[0] = (TrackerEntity) Objects.requireNonNull(level.getEntity(tracker[0].getUUID()));
					helper.runBeforeTestEnd(tracker[0]::discard);
					waiting[0] = tracker[0].state();
					check(helper, !level.areEntitiesLoaded(ChunkPos.pack(chunk.x() + 1, chunk.z())), "the pig's chunk is loaded too");
					for (int tick = 0; tick < 20; tick++) {
						tracker[0].tick();
					}
					check(helper, tracker[0].state().equals(waiting[0]), "it went from " + waiting[0] + " to " + tracker[0].state());
					frequencyIs(helper, frequency, false);
					// Both chunks are there and neither runs its entities, which is enough.
					hold(helper, level, inside, 1);
				})
				.thenWaitUntil(() -> frequencyIs(helper, frequency, true))
				.thenExecute(() -> {
					check(helper, pig[0].getUUID().equals(tracker[0].attachedTo()), "it let go");
					Entity back = Objects.requireNonNull(level.getEntity(pig[0].getUUID()));
					helper.runBeforeTestEnd(back::discard);
					check(helper, tracker[0].distanceTo(back) < 1.5F, "it is not on the pig");
				}).thenSucceed();
	}

	/** The pig died while the tracker was not in the world: read back, it waits in silence for five ticks, falls loose and holds on to another. */
	@GameTest(maxTicks = 100)
	public void itLetsGoOfAPigThatIsNoLongerThere(GameTestHelper helper) {
		int frequency = 4616;
		floor(helper);
		Mob pig = pig(helper);
		TrackerEntity tracker = launch(helper, new Vec3(3.9, 2.6, 4.5), new Vec3(0.3, 0.0, 0.0), frequency);
		TrackerEntity[] read = new TrackerEntity[1];
		Mob[] other = new Mob[1];
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, tracker.attachedTo() != null, "it did not hold on"))
				.thenExecuteAfter(1, () -> {
					read[0] = reloaded(helper, tracker);
					pig.discard();
				})
				.thenExecuteAfter(4, () -> {
					check(helper, pig.getUUID().equals(read[0].attachedTo()), "it let go before the fifth tick, in tick " + read[0].tickCount);
					frequencyIs(helper, frequency, false);
				})
				.thenExecuteAfter(2, () -> {
					check(helper, read[0].isAlive() && read[0].attachedTo() == null, "it still waits for a pig that is gone");
					frequencyIs(helper, frequency, true);
					other[0] = pig(helper);
				})
				.thenWaitUntil(() -> {
					other[0].snapTo(read[0].position());
					check(helper, other[0].getUUID().equals(read[0].attachedTo()), "it does not hold on to another pig");
				}).thenSucceed();
	}

	/** The world is closed and opened again without the player: a mob would have been given up after five ticks. */
	@GameTest(maxTicks = 60)
	public void itWaitsForAPlayerWhoIsAwayAfterAReload(GameTestHelper helper) {
		int frequency = 4617;
		floor(helper);
		ServerPlayer player = thrower(helper);
		TrackerEntity tracker = on(helper, player, frequency);
		TrackerEntity[] read = new TrackerEntity[1];
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, player.getUUID().equals(tracker.attachedTo()), "it did not hold on"))
				.thenExecuteAfter(1, () -> {
					frequencyIs(helper, frequency, true);
					CompoundTag tag = saved(helper, tracker);
					tracker.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
					helper.getLevel().getServer().getPlayerList().remove(player);
					read[0] = read(helper, tag);
				})
				.thenExecuteAfter(12, () -> {
					check(helper, read[0].isAlive() && read[0].tickCount > 10, "it ran " + read[0].tickCount + " ticks only");
					check(helper, player.getUUID().equals(read[0].attachedTo()), "it let go of a player who is away");
					frequencyIs(helper, frequency, false);
					read[0].discard();
				}).thenSucceed();
	}

	/** A player who dies is waited for where they fell, and followed again once back. */
	@GameTest(maxTicks = 60)
	public void itWaitsForAPlayerWhoDied(GameTestHelper helper) {
		int frequency = 4609;
		floor(helper);
		ServerPlayer player = thrower(helper);
		TrackerEntity tracker = launch(helper, new Vec3(1.5, 2.8, 4.5), Vec3.ZERO, frequency);
		tracker.setState(READY);
		ServerPlayer[] back = {player};
		helper.runBeforeTestEnd(() -> helper.getLevel().getServer().getPlayerList().remove(back[0]));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, player.getUUID().equals(tracker.attachedTo()), "it did not hold on"))
				.thenExecute(() -> player.remove(Entity.RemovalReason.KILLED))
				.thenExecuteAfter(3, () -> {
					check(helper, player.getUUID().equals(tracker.attachedTo()), "it let go of a player who died");
					frequencyIs(helper, frequency, false);
					back[0] = helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
					back[0].setNoGravity(true);
					back[0].snapTo(helper.absoluteVec(new Vec3(4.5, 2.0, 4.5)));
				})
				.thenExecuteAfter(2, () -> {
					check(helper, tracker.distanceTo(back[0]) < 2.0F, "it stayed where the player died");
					frequencyIs(helper, frequency, true);
				}).thenSucceed();
	}

	/** It comes out beside the pig in the same tick, and the frequency is on all the way. */
	@GameTest(maxTicks = 60)
	public void theTrackerFollowsItsTargetToTheNether(GameTestHelper helper) {
		int frequency = 4610;
		ServerLevel nether = Objects.requireNonNull(helper.getLevel().getServer().getLevel(Level.NETHER));
		Vec3 there = new Vec3(4600.5, 100.0, 4600.5);
		ChunkPos chunk = ChunkPos.containing(BlockPos.containing(there));
		nether.setChunkForced(chunk.x(), chunk.z(), true);
		helper.runBeforeTestEnd(() -> nether.setChunkForced(chunk.x(), chunk.z(), false));
		floor(helper);
		Mob pig = pig(helper);
		TrackerEntity tracker = launch(helper, new Vec3(3.9, 2.6, 4.5), new Vec3(0.3, 0.0, 0.0), frequency);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, tracker.attachedTo() != null, "it did not hold on"))
				.thenExecuteAfter(1, () -> {
					Entity moved = Objects.requireNonNull(pig.teleport(new TeleportTransition(nether, there, Vec3.ZERO, 0.0F, 0.0F, TeleportTransition.DO_NOTHING)));
					helper.runBeforeTestEnd(moved::discard);
					check(helper, tracker.isRemoved(), "the tracker stayed behind");
					frequencyIs(helper, frequency, true);
				})
				.thenWaitUntil(() -> check(helper, nether.getEntity(tracker.getUUID()) != null, "the tracker is not in the Nether"))
				.thenExecute(() -> {
					TrackerEntity followed = (TrackerEntity) Objects.requireNonNull(nether.getEntity(tracker.getUUID()));
					helper.runBeforeTestEnd(followed::discard);
					check(helper, pig.getUUID().equals(followed.attachedTo()), "it let go on the way");
					check(helper, followed.position().closerThan(there, 2.0), "it is at " + followed.position());
					frequencyIs(helper, frequency, true);
				})
				.thenExecuteAfter(3, () -> frequencyIs(helper, frequency, true))
				.thenSucceed();
	}

	/** The tracker waits near no other player, so only its own ticket holds its chunk; the player comes back at the world's spawn. */
	@GameTest(maxTicks = CHUNK_TICKS)
	public void aFarRespawnBringsIt(GameTestHelper helper) {
		int frequency = 4611;
		ServerLevel level = helper.getLevel();
		ServerPlayer player = thrower(helper);
		TrackerEntity[] tracker = new TrackerEntity[1];
		ServerPlayer[] back = {player};
		helper.runBeforeTestEnd(() -> level.getServer().getPlayerList().remove(back[0]));
		Vec3 far = Vec3.atBottomCenterOf(far(helper, 21));
		goFar(player, far);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, level.isPositionEntityTicking(player.blockPosition()), "the far chunk does not run"))
				.thenExecute(() -> tracker[0] = on(helper, player, frequency))
				.thenWaitUntil(() -> check(helper, player.getUUID().equals(tracker[0].attachedTo()), "it did not hold on"))
				.thenExecute(() -> player.setHealth(0.0F))
				// What the game does itself, which runs no ticks for this player.
				.thenExecuteAfter(20, () -> player.remove(Entity.RemovalReason.KILLED))
				.thenExecuteAfter(100, () -> {
					check(helper, !tracker[0].isRemoved(), "it was unloaded while the player was dead: " + tracker[0]);
					frequencyIs(helper, frequency, false);
					back[0] = level.getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
					check(helper, back[0].level() == level && back[0].position().distanceTo(far) > 640.0, "the player came back near, at " + back[0].position());
					check(helper, tracker[0].distanceTo(back[0]) < 3.0F, "it stayed where the player died");
				})
				.thenWaitUntil(() -> frequencyIs(helper, frequency, true))
				.thenExecute(() -> check(helper, tracker[0].distanceTo(back[0]) < 3.0F, "it is not on the player"))
				.thenSucceed();
	}

	@GameTest(maxTicks = CHUNK_TICKS)
	public void aFarTeleportBringsIt(GameTestHelper helper) {
		int frequency = 4612;
		ServerLevel level = helper.getLevel();
		ServerPlayer player = thrower(helper);
		TrackerEntity[] tracker = new TrackerEntity[1];
		Vec3 from = Vec3.atBottomCenterOf(far(helper, 22));
		Vec3 to = Vec3.atBottomCenterOf(far(helper, 23));
		goFar(player, from);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, level.isPositionEntityTicking(player.blockPosition()), "the far chunk does not run"))
				.thenExecute(() -> tracker[0] = on(helper, player, frequency))
				.thenWaitUntil(() -> check(helper, player.getUUID().equals(tracker[0].attachedTo()), "it did not hold on"))
				.thenExecute(() -> goFar(player, to))
				.thenExecuteAfter(100, () -> {
					check(helper, from.distanceTo(to) >= 640.0, "the teleport is not far");
					check(helper, !tracker[0].isRemoved() && tracker[0].distanceTo(player) < 3.0F, "it stayed behind: " + tracker[0]);
				})
				.thenWaitUntil(() -> check(helper, level.isPositionEntityTicking(tracker[0].blockPosition()), "the chunk it came to does not run"))
				.thenExecuteAfter(2, () -> frequencyIs(helper, frequency, true))
				.thenSucceed();
	}

	/** A teleport inside the level, with the answer of the client, which makes the server load the chunks there. */
	private static void goFar(ServerPlayer player, Vec3 to) {
		player.teleportTo(player.level(), to.x, to.y, to.z, Set.of(), 0.0F, 0.0F, false);
		player.level().getChunkSource().move(player);
	}

	/** The tracker is out of the overworld in the very call that takes the player away, and the frequency never blinks. */
	@GameTest(maxTicks = CHUNK_TICKS)
	public void theTrackerFollowsAPlayerToTheNether(GameTestHelper helper) {
		int frequency = 4613;
		ServerLevel nether = Objects.requireNonNull(helper.getLevel().getServer().getLevel(Level.NETHER));
		floor(helper);
		ServerPlayer player = thrower(helper);
		TrackerEntity tracker = on(helper, player, frequency);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, player.getUUID().equals(tracker.attachedTo()), "it did not hold on"))
				.thenExecuteAfter(1, () -> {
					player.teleportTo(nether, 4700.5, 100.0, 4700.5, Set.of(), 0.0F, 0.0F, false);
					check(helper, tracker.isRemoved(), "the tracker stayed behind");
					frequencyIs(helper, frequency, true);
				})
				.thenWaitUntil(() -> isOn(helper, nether, tracker, player))
				.thenExecuteAfter(3, () -> frequencyIs(helper, frequency, true))
				.thenSucceed();
	}

	/** Dead in the Nether, the player comes back in the overworld, and the tracker with them. */
	@GameTest(maxTicks = CHUNK_TICKS)
	public void aRespawnInAnotherDimensionBringsIt(GameTestHelper helper) {
		int frequency = 4614;
		ServerLevel overworld = helper.getLevel();
		ServerLevel nether = Objects.requireNonNull(overworld.getServer().getLevel(Level.NETHER));
		ServerPlayer player = thrower(helper);
		TrackerEntity[] tracker = new TrackerEntity[1];
		ServerPlayer[] back = {player};
		helper.runBeforeTestEnd(() -> overworld.getServer().getPlayerList().remove(back[0]));
		player.teleportTo(nether, 5500.5, 100.0, 5500.5, Set.of(), 0.0F, 0.0F, false);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, nether.isPositionEntityTicking(player.blockPosition()), "the Nether does not run there"))
				.thenExecute(() -> tracker[0] = on(helper, player, frequency))
				.thenWaitUntil(() -> check(helper, player.getUUID().equals(tracker[0].attachedTo()), "it did not hold on"))
				.thenExecute(() -> player.setHealth(0.0F))
				.thenExecuteAfter(20, () -> player.remove(Entity.RemovalReason.KILLED))
				.thenExecuteAfter(3, () -> {
					frequencyIs(helper, frequency, false);
					back[0] = overworld.getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
					check(helper, back[0].level() == overworld, "the player came back in " + back[0].level());
					check(helper, tracker[0].isRemoved(), "the tracker stayed in the Nether");
				})
				.thenWaitUntil(() -> isOn(helper, overworld, tracker[0], back[0]))
				.thenWaitUntil(() -> frequencyIs(helper, frequency, true))
				.thenSucceed();
	}

	/** The pig went to the Nether while the tracker was not in the world: read back, the tracker goes after it. */
	@GameTest(maxTicks = CHUNK_TICKS)
	public void readBackItGoesToTheDimensionItsTargetIsIn(GameTestHelper helper) {
		int frequency = 4615;
		ServerLevel nether = Objects.requireNonNull(helper.getLevel().getServer().getLevel(Level.NETHER));
		Vec3 there = new Vec3(6300.5, 100.0, 6300.5);
		hold(helper, nether, there, 2);
		floor(helper);
		Mob pig = pig(helper);
		TrackerEntity tracker = launch(helper, new Vec3(3.9, 2.6, 4.5), new Vec3(0.3, 0.0, 0.0), frequency);
		CompoundTag[] tag = new CompoundTag[1];
		TrackerEntity[] read = new TrackerEntity[1];
		Entity[] moved = new Entity[1];
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, nether.isPositionEntityTicking(BlockPos.containing(there)), "the Nether does not run there"))
				.thenWaitUntil(() -> check(helper, tracker.attachedTo() != null, "it did not hold on"))
				.thenExecute(() -> {
					tag[0] = saved(helper, tracker);
					tracker.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
					moved[0] = Objects.requireNonNull(pig.teleport(new TeleportTransition(nether, there, Vec3.ZERO, 0.0F, 0.0F, TeleportTransition.DO_NOTHING)));
					helper.runBeforeTestEnd(moved[0]::discard);
					read[0] = read(helper, tag[0]);
					read[0].tick();
					check(helper, read[0].isRemoved(), "its first tick left it in the overworld");
				})
				.thenWaitUntil(() -> isOn(helper, nether, read[0], moved[0]))
				.thenWaitUntil(() -> frequencyIs(helper, frequency, true))
				.thenSucceed();
	}

	/** The tracker that came out in {@code level} under the UUID of {@code tracker} holds on to {@code target}, and is beside it. */
	private static void isOn(GameTestHelper helper, ServerLevel level, TrackerEntity tracker, Entity target) {
		check(helper, level.getEntity(tracker.getUUID()) instanceof TrackerEntity, "the tracker is not in " + level);
		TrackerEntity found = (TrackerEntity) Objects.requireNonNull(level.getEntity(tracker.getUUID()));
		helper.runBeforeTestEnd(found::discard);
		check(helper, target.getUUID().equals(found.attachedTo()), "it let go on the way");
		check(helper, found.distanceTo(target) < 3.0F, "it is " + found.distanceTo(target) + " blocks away");
	}

	/** Holds the chunk of a place until the test ends; with radius 2 its entities run, with radius 0 only the chunk itself is there. */
	private static void hold(GameTestHelper helper, ServerLevel level, Vec3 at, int radius) {
		ChunkPos chunk = ChunkPos.containing(BlockPos.containing(at));
		level.getChunkSource().addTicketWithRadius(HELD, chunk, radius);
		helper.runBeforeTestEnd(() -> level.getChunkSource().removeTicketWithRadius(HELD, chunk, radius));
	}

	/** A tracker about to hold on to a player. */
	private static TrackerEntity on(GameTestHelper helper, ServerPlayer player, int frequency) {
		TrackerEntity tracker = TrackerEntity.launch(player.level(), player.position().add(0.0, 0.8, 0.0), Vec3.ZERO, frequency);
		tracker.setState(READY);
		helper.runBeforeTestEnd(tracker::discard);
		return tracker;
	}

	private static CompoundTag saved(GameTestHelper helper, Entity entity) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		entity.saveWithoutId(output);
		return output.buildResult();
	}

	/** The tracker leaves the world as its chunk does, and another is read from what it saved. */
	private static TrackerEntity reloaded(GameTestHelper helper, TrackerEntity tracker) {
		CompoundTag tag = saved(helper, tracker);
		tracker.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
		return read(helper, tag);
	}

	private static TrackerEntity read(GameTestHelper helper, CompoundTag tag) {
		TrackerEntity read = new TrackerEntity(WirelessEntities.TRACKER, helper.getLevel());
		read.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		helper.getLevel().addFreshEntity(read);
		helper.runBeforeTestEnd(read::discard);
		return read;
	}

	private static void floor(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 1, 7)) {
			helper.setBlock(pos.immutable(), Blocks.STONE);
		}
	}

	/** A pig that stays where it is. */
	private static Mob pig(GameTestHelper helper) {
		Mob pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, PIG);
		pig.setNoAi(true);
		pig.setNoGravity(true);
		return pig;
	}

	private static ItemStack tuned(int frequency) {
		ItemStack stack = new ItemStack(WirelessEntities.WIRELESS_TRACKER);
		WirelessFrequency.set(stack, frequency);
		return stack;
	}

	private static TrackerEntity launch(GameTestHelper helper, Vec3 from, Vec3 speed, int frequency) {
		TrackerEntity tracker = TrackerEntity.launch(helper.getLevel(), helper.absoluteVec(from), speed, frequency);
		helper.runBeforeTestEnd(tracker::discard);
		return tracker;
	}

	private static List<TrackerEntity> trackers(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(TrackerEntity.class, helper.absoluteAABB(new AABB(0.0, 0.0, 0.0, 8.0, 8.0, 8.0)));
	}

	/** A player in survival, inside the structure, looking a little down at the pig. */
	private static ServerPlayer thrower(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		helper.runBeforeTestEnd(() -> helper.getLevel().getServer().getPlayerList().remove(player));
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.setGameMode(GameType.SURVIVAL);
		player.setNoGravity(true);
		Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.0, 4.5));
		player.snapTo(at.x, at.y, at.z, -90.0F, 9.0F);
		return player;
	}
}
