package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.WirelessTestKit.frequencyIs;
import static com.goodoldtimes.gametest.WirelessTestKit.power;
import static com.goodoldtimes.gametest.WirelessTestKit.transmitter;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.wirelessredstone.JamServer;
import com.goodoldtimes.wirelessredstone.RepEntity;
import com.goodoldtimes.wirelessredstone.WirelessEntities;
import com.goodoldtimes.wirelessredstone.ether.RepRule;
import com.goodoldtimes.wirelessredstone.ether.RepRule.Volley;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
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

/**
 * In-world checks of the redstone ether pulse. Its stray bolts go 10 blocks every way, so each test has a
 * height of its own, far above the structures and the other tests of bolts. Frequencies 4700 to 4799.
 */
public class WirelessRepGameTests {
	/** Ticks for every bolt to arrive and end: 3 a block, and up to 29 more. */
	private static final int BOLT_TICKS = 80;

	static {
		WirelessTestKit.register();
	}

	/** It goes off on the wall, by itself, and jams the block near it. */
	@GameTest(maxTicks = BOLT_TICKS * 2)
	public void atAWallItGoesOffAndJamsTheBlocksNear(GameTestHelper helper) {
		int frequency = 4700;
		BlockPos node = new BlockPos(2, 90, 6);
		for (BlockPos pos : BlockPos.betweenClosed(6, 88, 1, 6, 92, 7)) {
			helper.setBlock(pos.immutable(), Blocks.STONE);
		}
		transmitter(helper, node, frequency);
		power(helper, node, true);
		frequencyIs(helper, frequency, true);
		RepEntity rep = RepEntity.launch(helper.getLevel(), null, helper.absoluteVec(new Vec3(2.0, 90.5, 3.5)), new Vec3(1.0, 0.0, 0.0));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, rep.isRemoved(), "it is still in the air"))
				.thenWaitUntil(() -> check(helper, JamServer.isJammed(helper.getLevel(), helper.absolutePos(node)), "the transmitter is not jammed"))
				.thenExecute(() -> frequencyIs(helper, frequency, false))
				.thenIdle(BOLT_TICKS)
				.thenSucceed();
	}

	/** A torch does not stop a snowball of today; it stopped every thrown thing in 1.2.5. */
	@GameTest(maxTicks = BOLT_TICKS * 2)
	public void aTorchSetsItOff(GameTestHelper helper) {
		BlockPos torch = new BlockPos(5, 116, 4);
		helper.setBlock(torch.below(), Blocks.STONE);
		helper.setBlock(torch, Blocks.TORCH);
		RepEntity rep = RepEntity.launch(helper.getLevel(), null, helper.absoluteVec(new Vec3(3.0, 116.4, 4.5)), new Vec3(1.0, 0.0, 0.0));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, rep.isRemoved(), "it is still in the air"))
				.thenExecute(() -> check(helper, rep.getX() < helper.absoluteVec(new Vec3(7.0, 0.0, 0.0)).x, "it went through the torch"))
				.thenIdle(BOLT_TICKS)
				.thenSucceed();
	}

	/** Two bolts go to the feet of each pig, and one that touches only the soles hurts nobody, as in 1.2.5: a volley may miss. */
	@GameTest(maxTicks = BOLT_TICKS * 12)
	public void eachOfThreePigsIsHurt(GameTestHelper helper) {
		List<Mob> pigs = List.of(pig(helper, new Vec3(1.5, 140.0, 1.5)), pig(helper, new Vec3(6.5, 140.0, 1.5)), pig(helper, new Vec3(4.5, 142.0, 6.5)));
		Volley volley = still(helper, new Vec3(4.0, 143.0, 4.0)).detonate();
		check(helper, volley.equals(new Volley(3, 0, RepRule.STRAY_BOLTS)), "it let out " + volley);
		for (int again = 1; again < 10; again++) {
			helper.runAfterDelay((long) BOLT_TICKS * again, () -> {
				if (pigs.stream().anyMatch(pig -> pig.getHealth() == pig.getMaxHealth())) {
					still(helper, new Vec3(4.0, 143.0, 4.0)).detonate();
				}
			});
		}
		helper.startSequence()
				.thenWaitUntil(() -> pigs.forEach(pig -> check(helper, pig.getHealth() < pig.getMaxHealth(), "a pig is not hurt")))
				.thenIdle(BOLT_TICKS)
				.thenSucceed();
	}

	/** The limit is looked at before each pig, so 26 of them are hit, and nothing else. */
	@GameTest(maxTicks = BOLT_TICKS * 2)
	public void fortyPigsTakeNoMoreThanFiftyTwoBolts(GameTestHelper helper) {
		List<Mob> pigs = new ArrayList<>();
		for (int i = 0; i < 40; i++) {
			pigs.add(pig(helper, new Vec3(1.0 + i % 7, 165.0 + i / 7 * 1.5, 4.5)));
		}
		Volley volley = still(helper, new Vec3(4.0, 169.0, 1.0)).detonate();
		check(helper, volley.bolts() == 52 && volley.creatures() == 26, "it let out " + volley);
		helper.startSequence()
				.thenIdle(BOLT_TICKS)
				.thenExecute(() -> check(helper, pigs.stream().anyMatch(pig -> pig.getHealth() < pig.getMaxHealth()), "no pig was hurt"))
				.thenSucceed();
	}

	/** Used again, the item sets off the one in the air, at once and for free; the next throw waits for its time. */
	@GameTest(maxTicks = BOLT_TICKS * 3)
	public void theSecondUseSetsItOffInTheAirAndAThrowWaitsFortyTicks(GameTestHelper helper) {
		ServerPlayer player = thrower(helper, new Vec3(1.5, 190.0, 4.5));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WirelessEntities.REP, 3));
		use(player);
		check(helper, player.getMainHandItem().getCount() == 2, "the throw left " + player.getMainHandItem());
		List<RepEntity> thrown = flying(helper);
		check(helper, thrown.size() == 1, thrown.size() + " in the air");
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					check(helper, thrown.getFirst().isAlive(), "it went off by itself");
					use(player);
					check(helper, thrown.getFirst().isRemoved(), "the second use did not set it off");
					use(player);
					check(helper, flying(helper).isEmpty(), "thrown again at once");
					check(helper, player.getMainHandItem().getCount() == 2, "setting it off left " + player.getMainHandItem());
				})
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "it spared who threw it"))
				.thenExecute(() -> {
					// Nothing ticks the cooldowns of a mock player.
					waitCooldown(player, RepRule.THROW_DELAY - 1);
					use(player);
					check(helper, flying(helper).isEmpty(), "thrown again before forty ticks");
					waitCooldown(player, 1);
					use(player);
					List<RepEntity> again = flying(helper);
					check(helper, again.size() == 1 && player.getMainHandItem().getCount() == 1, "not thrown after forty ticks");
					again.getFirst().discard();
				})
				.thenIdle(BOLT_TICKS)
				.thenSucceed();
	}

	private static void use(ServerPlayer player) {
		player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
	}

	private static void waitCooldown(ServerPlayer player, int ticks) {
		for (int tick = 0; tick < ticks; tick++) {
			player.getCooldowns().tick();
		}
	}

	/** One to be set off before it moves. */
	private static RepEntity still(GameTestHelper helper, Vec3 at) {
		return RepEntity.launch(helper.getLevel(), null, helper.absoluteVec(at), new Vec3(0.0, 1.0, 0.0));
	}

	private static List<RepEntity> flying(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(RepEntity.class, helper.absoluteAABB(new AABB(0.0, 180.0, 0.0, 10.0, 200.0, 9.0)));
	}

	/** A pig that stays where it is, in the air. */
	private static Mob pig(GameTestHelper helper, Vec3 at) {
		Mob pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, at);
		pig.setNoAi(true);
		pig.setNoGravity(true);
		helper.runBeforeTestEnd(pig::discard);
		return pig;
	}

	private static ServerPlayer thrower(GameTestHelper helper, Vec3 at) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		helper.runBeforeTestEnd(() -> helper.getLevel().getServer().getPlayerList().remove(player));
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.setGameMode(GameType.SURVIVAL);
		player.setNoGravity(true);
		Vec3 place = helper.absoluteVec(at);
		player.snapTo(place.x, place.y, place.z, -90.0F, 0.0F);
		return player;
	}
}
