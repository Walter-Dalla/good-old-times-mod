package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.WirelessTestKit.frequencyIs;
import static com.goodoldtimes.gametest.WirelessTestKit.power;
import static com.goodoldtimes.gametest.WirelessTestKit.transmitter;

import java.util.List;
import java.util.function.LongPredicate;
import java.util.stream.LongStream;

import com.goodoldtimes.wirelessredstone.BoltServer;
import com.goodoldtimes.wirelessredstone.BoltServer.BoltPayload;
import com.goodoldtimes.wirelessredstone.BoltServer.SpecialResistance;
import com.goodoldtimes.wirelessredstone.JamServer;
import com.goodoldtimes.wirelessredstone.ether.BoltRule;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Bolt;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Obstacle;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Point;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * In-world checks of the bolts, high above the structures: the walls of barrier around each would cut
 * a bolt that strays. Frequencies 4200 to 4299.
 */
public class WirelessBoltGameTests {
	private static final int SKY = 40;
	private static final BlockPos SOURCE = new BlockPos(1, SKY, 4);
	private static final BlockPos TARGET = new BlockPos(5, SKY, 4);
	/** Longer than any bolt of these tests: 3 ticks a block and up to 29 more. */
	private static final int BOLT_TICKS = 60;
	private static final long SEED = 20260102L;

	/** Soft to an explosion and hard to a bolt. */
	private static final class BoltProof extends Block implements SpecialResistance {
		BoltProof(BlockBehaviour.Properties properties) {
			super(properties);
		}

		@Override
		public float blastResistance(BlockGetter level, BlockPos pos, Vec3 from) {
			return 1200.0F;
		}
	}

	private static final Block SOFT = block("soft", false);
	private static final Block BOLT_PROOF = block("bolt_proof", true);

	static {
		WirelessTestKit.register();
	}

	@GameTest(maxTicks = BOLT_TICKS + 20)
	public void aBoltInTheOpenJamsItsTarget(GameTestHelper helper) {
		int frequency = 4200;
		ServerLevel level = helper.getLevel();
		BlockPos target = helper.absolutePos(TARGET);
		transmitter(helper, TARGET, frequency);
		power(helper, TARGET, true);
		Bolt bolt = BoltServer.fire(level, centre(helper, SOURCE), centre(helper, TARGET), target, SEED);
		check(helper, bolt.arrives(), "the bolt was cut in the open");
		helper.startSequence()
				.thenExecuteAfter(bolt.travelTicks() - 2, () -> check(helper, !JamServer.isJammed(level, target), "jammed before the bolt arrived"))
				.thenExecuteAfter(3, () -> {
					check(helper, JamServer.isJammed(level, target), "the bolt arrived and the target is not jammed");
					frequencyIs(helper, frequency, false);
				}).thenSucceed();
	}

	@GameTest(maxTicks = BOLT_TICKS + 20)
	public void anObsidianWallCutsTheBoltAndFreesTheTarget(GameTestHelper helper) {
		int frequency = 4201;
		ServerLevel level = helper.getLevel();
		BlockPos target = helper.absolutePos(TARGET);
		transmitter(helper, TARGET, frequency);
		power(helper, TARGET, true);
		wallAround(helper, SOURCE, Blocks.OBSIDIAN);
		JamServer.jamNode(level, target, 1200);
		frequencyIs(helper, frequency, false);
		Bolt bolt = BoltServer.fire(level, centre(helper, SOURCE), centre(helper, TARGET), target, SEED);
		check(helper, !bolt.arrives(), "the bolt went through obsidian");
		helper.startSequence().thenExecuteAfter(bolt.travelTicks() + 1, () -> {
			check(helper, !JamServer.isJammed(level, target), "the bolt was cut and the target is still jammed");
			frequencyIs(helper, frequency, true);
		}).thenSucceed();
	}

	/** The bolt counts the faces it goes through. The game's own trace also stops where a piece starts inside the block, and none would arrive. */
	@GameTest
	public void oneBlockOfStoneDoesNotStopTheBolt(GameTestHelper helper) {
		helper.setBlock(new BlockPos(4, SKY, 4), Blocks.STONE);
		Vec3 from = centre(helper, new BlockPos(1, SKY, 4));
		Vec3 to = centre(helper, new BlockPos(8, SKY, 4));
		long arrived = LongStream.range(0, 200).filter(seed -> BoltServer.bolt(helper.getLevel(), from, to, seed).arrives()).count();
		check(helper, arrived > 180, "only " + arrived + " of 200 bolts went through one block of stone");
		helper.succeed();
	}

	@GameTest(maxTicks = BOLT_TICKS * 3)
	public void aBoltAtACreatureJamsItOnlyByHurtingIt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Mob struck = cow(helper, TARGET);
		Vec3 body = struck.getBoundingBox().getCenter();
		BlockPos walled = SOURCE.above(12);
		Mob free = cow(helper, TARGET.above(12));
		Mob jammed = cow(helper, TARGET.above(24));
		wallAround(helper, walled, Blocks.OBSIDIAN);
		wallAround(helper, SOURCE.above(24), Blocks.OBSIDIAN);
		JamServer.jamEntity(jammed, 1200);

		Bolt whole = BoltServer.fire(level, centre(helper, SOURCE), body, null, SEED);
		check(helper, whole.arrives(), "the bolt was cut in the open");
		for (Mob cow : List.of(free, jammed)) {
			Vec3 from = centre(helper, cow == free ? walled : SOURCE.above(24));
			check(helper, !BoltServer.fire(level, from, cow.getBoundingBox().getCenter(), null, SEED).arrives(), "the bolt went through obsidian");
		}
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, struck.getHealth() < struck.getMaxHealth(), "the bolt did not hurt the cow"))
				.thenExecute(() -> check(helper, JamServer.isJammed(struck), "the bolt hurt the cow and did not jam it"))
				.thenIdle(BOLT_TICKS)
				.thenExecute(() -> {
					check(helper, free.getHealth() == free.getMaxHealth() && !JamServer.isJammed(free), "a cut bolt reached a cow");
					check(helper, jammed.getHealth() == jammed.getMaxHealth() && JamServer.isJammed(jammed), "a cut bolt freed a cow");
				}).thenSucceed();
	}

	/** Two cows a block apart; the seed is one whose bolt has no end of a piece in the second. */
	@GameTest(maxTicks = BOLT_TICKS * 2)
	public void onlyWhoHoldsAPieceIsHurt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Mob struck = cow(helper, TARGET);
		Mob beside = cow(helper, TARGET.offset(0, 0, 2));
		Vec3 from = centre(helper, SOURCE);
		Vec3 to = struck.getBoundingBox().getCenter();
		LongPredicate missesTheSecond = seed -> BoltServer.bolt(level, from, to, seed).segments().stream()
				.noneMatch(segment -> holds(beside.getBoundingBox(), segment.start()) || holds(beside.getBoundingBox(), segment.end()));
		long seed = LongStream.range(0, 1000).filter(missesTheSecond).findFirst().orElseThrow();
		Bolt bolt = BoltServer.fire(level, from, to, null, seed);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, struck.getHealth() < struck.getMaxHealth(), "the bolt did not hurt the cow"))
				.thenExecute(() -> check(helper, struck.getHealth() == struck.getMaxHealth() - 5.0F, "the cow has " + struck.getHealth() + " left"))
				.thenIdle(bolt.travelTicks() + bolt.life())
				.thenExecute(() -> check(helper, beside.getHealth() == beside.getMaxHealth() && !JamServer.isJammed(beside), "the cow beside was struck"))
				.thenSucceed();
	}

	@GameTest(maxTicks = BOLT_TICKS * 2)
	public void aPlayerTakesThree(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		helper.runBeforeTestEnd(() -> level.getServer().getPlayerList().remove(player));
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.setGameMode(GameType.SURVIVAL);
		player.setNoGravity(true);
		player.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(TARGET)));
		BoltServer.fire(level, centre(helper, SOURCE), player.getBoundingBox().getCenter(), null, SEED);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "the bolt did not hurt the player"))
				.thenExecute(() -> {
					check(helper, player.getHealth() == player.getMaxHealth() - 3.0F, "the player has " + player.getHealth() + " left");
					check(helper, JamServer.isJammed(player), "the bolt hurt the player and did not jam them");
				}).thenSucceed();
	}

	@GameTest
	public void aBlockMayAnswerItsOwnResistance(GameTestHelper helper) {
		wallAround(helper, SOURCE, SOFT);
		check(helper, bolt(helper, SEED).arrives(), "a wall with no resistance cut the bolt");
		wallAround(helper, SOURCE, BOLT_PROOF);
		check(helper, !bolt(helper, SEED).arrives(), "the block's own resistance was not asked");
		helper.succeed();
	}

	@GameTest
	public void aLiquidIsNotInTheWay(GameTestHelper helper) {
		Bolt open = bolt(helper, SEED);
		wallAround(helper, SOURCE, Blocks.LAVA);
		Bolt through = bolt(helper, SEED);
		wallAround(helper, SOURCE, Blocks.AIR);
		check(helper, through.equals(open), "lava was in the way of the bolt");
		helper.succeed();
	}

	/** The bolt of the server is the one of the rule for the same seed, which the client builds again from the payload. */
	@GameTest
	public void theSameSeedIsCutAtTheSamePoint(GameTestHelper helper) {
		wallAround(helper, SOURCE, Blocks.OBSIDIAN);
		BlockPos source = helper.absolutePos(SOURCE);
		Vec3 from = centre(helper, SOURCE);
		Vec3 to = centre(helper, TARGET);
		Bolt rule = BoltRule.bolt(new Point(from.x, from.y, from.z), new Point(to.x, to.y, to.z), SEED, (x, y, z) -> {
			BlockPos at = new BlockPos(x, y, z);
			return at.distChessboard(source) == 1 ? Obstacle.full(1200.0F) : null;
		});
		Bolt fired = BoltServer.fire(helper.getLevel(), from, to, null, SEED);
		check(helper, fired.tip().equals(rule.tip()) && !fired.arrives(), "cut at " + fired.tip() + ", not at " + rule.tip());
		check(helper, fired.equals(rule), "the pieces differ");

		ByteBuf buffer = Unpooled.buffer();
		BoltPayload.CODEC.encode(buffer, new BoltPayload(from, to, SEED));
		BoltPayload read = BoltPayload.CODEC.decode(buffer);
		check(helper, BoltServer.bolt(helper.getLevel(), read.from(), read.to(), read.seed()).equals(fired), "the payload makes another bolt");
		helper.succeed();
	}

	private static Bolt bolt(GameTestHelper helper, long seed) {
		return BoltServer.bolt(helper.getLevel(), centre(helper, SOURCE), centre(helper, TARGET), seed);
	}

	private static Vec3 centre(GameTestHelper helper, BlockPos pos) {
		return Vec3.atCenterOf(helper.absolutePos(pos));
	}

	/** The 26 blocks around a place, which stays empty. */
	private static void wallAround(GameTestHelper helper, BlockPos pos, Block block) {
		for (BlockPos at : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
			if (!at.equals(pos)) {
				helper.setBlock(at.immutable(), block);
			}
		}
	}

	/** A cow that stays where it is, in the air. */
	private static Mob cow(GameTestHelper helper, BlockPos pos) {
		Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, pos);
		cow.setNoAi(true);
		cow.setNoGravity(true);
		return cow;
	}

	private static boolean holds(AABB box, Point at) {
		return box.contains(at.x(), at.y(), at.z());
	}

	private static Block block(String name, boolean special) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("good-old-times-gametest", "wireless_" + name));
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().noLootTable().setId(key);
		return Registry.register(BuiltInRegistries.BLOCK, key, special ? new BoltProof(properties) : new Block(properties));
	}
}
