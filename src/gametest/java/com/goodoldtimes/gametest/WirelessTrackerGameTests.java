package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.WirelessTestKit.frequencyIs;

import java.util.List;

import com.goodoldtimes.wirelessredstone.TrackerEntity;
import com.goodoldtimes.wirelessredstone.WirelessEntities;
import com.goodoldtimes.wirelessredstone.WirelessFrequency;
import com.goodoldtimes.wirelessredstone.ether.TrackerRule;
import com.goodoldtimes.wirelessredstone.ether.TrackerRule.State;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the tracker: thrown, held on to a pig, let go. Frequencies 4600 to 4699. */
public class WirelessTrackerGameTests {
	private static final State READY = new State(null, false, 0);
	private static final BlockPos PIG = new BlockPos(5, 2, 4);

	static {
		WirelessTestKit.register();
	}

	/** The throw of a player: it leaves the hand, reaches the pig and transmits from it. */
	@GameTest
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
	@GameTest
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
	@GameTest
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

	@GameTest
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

	@GameTest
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
