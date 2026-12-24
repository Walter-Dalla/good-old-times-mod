package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.wirelessredstone.DevicePayloads.NeedlePayload;
import com.goodoldtimes.wirelessredstone.DevicePayloads.Reading;
import com.goodoldtimes.wirelessredstone.JamServer;
import com.goodoldtimes.wirelessredstone.RemoteItem;
import com.goodoldtimes.wirelessredstone.TriangulatorItem;
import com.goodoldtimes.wirelessredstone.WirelessDevices;
import com.goodoldtimes.wirelessredstone.WirelessFrequency;
import com.goodoldtimes.wirelessredstone.ether.Ether.Node;
import com.goodoldtimes.wirelessredstone.ether.NeedleRule;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the triangulator: what the server reads of the ether, with the stand-in transmitter of {@link WirelessTestKit}. */
public class WirelessTriangulatorGameTests {
	/** Where the player stands: the middle of this block. */
	private static final BlockPos PLAYER = new BlockPos(3, 1, 3);
	/** The yaw of a player who looks east, and south. */
	private static final float EAST = -90.0F;
	private static final float SOUTH = 0.0F;

	private static final int ALONE = 4350;
	private static final int TWO = 4351;
	private static final int OFF = 4352;
	private static final int ELSEWHERE = 4353;
	private static final int OWN = 4354;
	private static final int STUCK = 4355;
	private static final int JAMMED = 4356;
	private static final int TOLD = 4357;

	/** Stands in for the tracker, which another lane makes. */
	private static final class StandInTracker extends ArmorStand implements TriangulatorItem.Attached {
		private @Nullable UUID target;

		StandInTracker(ServerLevel level) {
			super(EntityTypes.ARMOR_STAND, level);
			setNoGravity(true);
		}

		@Override
		public @Nullable UUID attachedTo() {
			return target;
		}
	}

	/** One transmitter to the east: looking at it the needle points up, angle 180 degrees; looking south, to the left. */
	@GameTest
	public void theNeedlePointsToTheOnlyTransmitter(GameTestHelper helper) {
		transmitter(helper, new BlockPos(6, 1, 3), ALONE);
		ServerPlayer player = player(helper);
		Reading reading = TriangulatorItem.read(player, ALONE);
		pointsTo(helper, reading, 3.0, 0.0);
		double up = NeedleRule.target(reading.direction().orElseThrow(), EAST);
		check(helper, Math.abs(Math.cos(up) + 1.0) < 1.0E-6, "looking east the needle is at " + up);
		double aside = NeedleRule.target(reading.direction().orElseThrow(), SOUTH);
		check(helper, Math.abs(Math.sin(aside) + 1.0) < 1.0E-6, "looking south the needle is at " + aside);
		remove(helper, player);
		helper.succeed();
	}

	/** East at 3 and south at 1: the pulls are 1/3 and 1, each the way over the distance squared. */
	@GameTest
	public void theNearerTransmitterPullsMore(GameTestHelper helper) {
		transmitter(helper, new BlockPos(6, 1, 3), TWO);
		transmitter(helper, new BlockPos(3, 1, 4), TWO);
		ServerPlayer player = player(helper);
		pointsTo(helper, TriangulatorItem.read(player, TWO), 1.0 / 3.0, 1.0);
		remove(helper, player);
		helper.succeed();
	}

	/** One that is off does not pull, and with nothing on there is no needle. */
	@GameTest
	public void aTransmitterThatIsOffDoesNotCount(GameTestHelper helper) {
		WirelessTestKit.transmitter(helper, new BlockPos(3, 1, 5), OFF);
		ServerPlayer player = player(helper);
		reads(helper, player, OFF, Reading.OFF);
		transmitter(helper, new BlockPos(6, 1, 3), OFF);
		pointsTo(helper, TriangulatorItem.read(player, OFF), 3.0, 0.0);
		remove(helper, player);
		helper.succeed();
	}

	/** One in another dimension turns the frequency on, so the needle is there, but gives no direction: it spins. */
	@GameTest
	public void aTransmitterInAnotherDimensionGivesNoDirection(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		BlockPos at = player.blockPosition();
		Node far = new Node("minecraft:the_nether", at.getX() + 5, at.getY(), at.getZ());
		WirelessTestKit.state(helper).setTransmitter(ELSEWHERE, far, true);
		try {
			reads(helper, player, ELSEWHERE, Reading.SPINNING);
			transmitter(helper, new BlockPos(3, 1, 6), ELSEWHERE);
			pointsTo(helper, TriangulatorItem.read(player, ELSEWHERE), 0.0, 3.0);
		} finally {
			WirelessTestKit.state(helper).removeTransmitter(ELSEWHERE, far);
		}
		remove(helper, player);
		helper.succeed();
	}

	/** The remote of another player pulls like a transmitter; the player's own makes the needle spin, whatever else is on. */
	@GameTest
	public void theOwnRemoteMakesItSpin(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ServerPlayer other = player(helper);
		other.snapTo(player.position().add(-2.0, 0.0, 0.0));
		use(other, OWN);
		pointsTo(helper, TriangulatorItem.read(player, OWN), -2.0, 0.0);
		use(player, OWN);
		reads(helper, player, OWN, Reading.SPINNING);
		RemoteItem.release(player);
		pointsTo(helper, TriangulatorItem.read(player, OWN), -2.0, 0.0);
		RemoteItem.release(other);
		remove(helper, player);
		remove(helper, other);
		helper.succeed();
	}

	/** A tracker pulls from where it is, stuck to something else as well; stuck to the player it makes the needle spin. */
	@GameTest
	public void aTrackerStuckToThePlayerMakesItSpin(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		StandInTracker tracker = new StandInTracker(helper.getLevel());
		tracker.snapTo(player.position().add(0.0, 0.0, -2.0));
		helper.getLevel().addFreshEntity(tracker);
		WirelessTestKit.state(helper).addMobile(tracker.getUUID(), STUCK);
		pointsTo(helper, TriangulatorItem.read(player, STUCK), 0.0, -2.0);
		tracker.target = UUID.randomUUID();
		pointsTo(helper, TriangulatorItem.read(player, STUCK), 0.0, -2.0);
		tracker.target = player.getUUID();
		reads(helper, player, STUCK, Reading.SPINNING);
		WirelessTestKit.state(helper).removeMobile(tracker.getUUID());
		tracker.discard();
		remove(helper, player);
		helper.succeed();
	}

	@GameTest
	public void aJammedPlayerSeesNoNeedle(GameTestHelper helper) {
		transmitter(helper, new BlockPos(6, 1, 3), JAMMED);
		ServerPlayer player = player(helper);
		JamServer.jamEntity(player, 100);
		reads(helper, player, JAMMED, Reading.OFF);
		remove(helper, player);
		helper.succeed();
	}

	/** The player is told only what changed, only of what it carries, and that the needle is gone when the triangulator is. */
	@GameTest
	public void onlyChangesAreTold(GameTestHelper helper) {
		BlockPos at = new BlockPos(6, 1, 3);
		transmitter(helper, at, TOLD);
		ServerPlayer player = player(helper);
		tells(helper, player, List.of());
		ItemStack triangulator = new ItemStack(WirelessDevices.TRIANGULATOR);
		player.getInventory().setItem(20, triangulator);
		tells(helper, player, List.of());
		WirelessFrequency.set(triangulator, TOLD);
		NeedlePayload east = new NeedlePayload(TOLD, TriangulatorItem.read(player, TOLD));
		tells(helper, player, List.of(east));
		tells(helper, player, List.of());
		ByteBuf buffer = Unpooled.buffer();
		NeedlePayload.CODEC.encode(buffer, east);
		check(helper, NeedlePayload.CODEC.decode(buffer).equals(east), "the reading changed on the way");
		WirelessTestKit.power(helper, at, false);
		tells(helper, player, List.of(new NeedlePayload(TOLD, Reading.OFF)));
		WirelessTestKit.power(helper, at, true);
		tells(helper, player, List.of(east));
		player.getInventory().setItem(20, ItemStack.EMPTY);
		tells(helper, player, List.of(new NeedlePayload(TOLD, Reading.OFF)));
		tells(helper, player, List.of());
		remove(helper, player);
		helper.succeed();
	}

	private static void tells(GameTestHelper helper, ServerPlayer player, List<NeedlePayload> expected) {
		List<NeedlePayload> told = TriangulatorItem.changes(player);
		check(helper, told.equals(expected), "told " + told + ", not " + expected);
	}

	private static void reads(GameTestHelper helper, ServerPlayer player, int frequency, Reading expected) {
		Reading reading = TriangulatorItem.read(player, frequency);
		check(helper, reading.equals(expected), "read " + reading + ", not " + expected);
	}

	/** The direction is that of the vector: x grows to the east and z to the south. */
	private static void pointsTo(GameTestHelper helper, Reading reading, double x, double z) {
		check(helper, reading.isOn() && reading.direction().isPresent(), "read " + reading);
		double direction = reading.direction().get();
		double length = Math.hypot(x, z);
		check(helper, Math.abs(-Math.sin(direction) - x / length) < 1.0E-6 && Math.abs(Math.cos(direction) - z / length) < 1.0E-6,
				"direction " + direction + " is not that of " + x + ", " + z);
	}

	/** A stand-in transmitter that is on. */
	private static void transmitter(GameTestHelper helper, BlockPos pos, int frequency) {
		WirelessTestKit.transmitter(helper, pos, frequency);
		WirelessTestKit.power(helper, pos, true);
	}

	/** Holds the use of a remote on the frequency. */
	private static void use(ServerPlayer player, int frequency) {
		ItemStack remote = new ItemStack(WirelessDevices.REMOTE);
		WirelessFrequency.set(remote, frequency);
		player.setItemInHand(InteractionHand.MAIN_HAND, remote);
		player.gameMode.useItem(player, player.level(), remote, InteractionHand.MAIN_HAND);
	}

	/** A player in the middle of {@link #PLAYER}. */
	@SuppressWarnings("removal") // the only test player with a connection (docs/fabric-delta/26.4.md § Rede e teclas)
	private static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(PLAYER)));
		return player;
	}

	private static void remove(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}
}
