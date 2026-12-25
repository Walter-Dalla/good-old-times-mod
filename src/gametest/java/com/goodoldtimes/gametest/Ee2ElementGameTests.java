package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Elements;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.LootBallEntity;
import com.goodoldtimes.ee2.LootBallItem;
import com.goodoldtimes.ee2.element.ElementComponents;
import com.goodoldtimes.ee2.element.EssenceEntity;
import com.goodoldtimes.ee2.power.PowerPayer;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the elemental items of Equivalent Exchange 2. */
public class Ee2ElementGameTests {
	private static final BlockPos FROM = new BlockPos(1, 1, 1);
	private static final BlockPos TO = new BlockPos(5, 5, 5);
	/** The middle of a cube's north side. */
	private static final BlockPos FRONT = new BlockPos(3, 3, 1);
	/** Far enough from {@link #WALL} for the widest shot not to be put out by its own shooter. */
	private static final Vec3 SHOOTER = new Vec3(-2.5, 1.0, 3.5);
	private static final int WALL = 7;

	/** The first tunnel buys with the dust in the inventory, one unit a block. */
	@GameTest
	public void theCatalystDigsATunnelByItsCharge(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		int[] left = new int[2];
		int[] fuel = new int[2];
		for (int charge = 0; charge < 2; charge++) {
			fill(helper, FROM, TO, Blocks.STONE);
			player.getInventory().setItem(9, new ItemStack(Items.GLOWSTONE_DUST));
			ItemStack catalyst = charged(Ee2Elements.DESTRUCTION_CATALYST, charge);
			useOn(helper, player, catalyst, FRONT, Direction.NORTH);
			left[charge] = count(helper, FROM, TO, Blocks.STONE);
			fuel[charge] = PowerPayer.fuel(catalyst);
			check(helper, player.getInventory().getItem(9).isEmpty(), "nothing was bought at charge " + charge);
		}
		leave(player);
		check(helper, left[0] == 125 - 9 && left[1] == 125 - 36, "left " + left[0] + " and " + left[1]);
		check(helper, fuel[0] - fuel[1] == 27, "fuel left " + fuel[0] + " and " + fuel[1]);
		check(helper, count(helper, new BlockPos(2, 2, 1), new BlockPos(4, 4, 4), Blocks.AIR) == 36, "the tunnel is elsewhere");
		helper.succeed();
	}

	/** Everything the tunnel gave is in one loot ball at the clicked block; bedrock stays. */
	@GameTest
	public void theCatalystGivesALootBallAndLeavesBedrock(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		fill(helper, FROM, new BlockPos(5, 5, 1), Blocks.STONE);
		helper.setBlock(FRONT, Blocks.BEDROCK);
		player.getInventory().setItem(9, new ItemStack(Items.GLOWSTONE_DUST));
		useOn(helper, player, charged(Ee2Elements.DESTRUCTION_CATALYST, 0), FRONT, Direction.NORTH);
		leave(player);
		helper.assertBlockPresent(Blocks.BEDROCK, FRONT);
		List<ItemEntity> balls = helper.getLevel().getEntitiesOfClass(ItemEntity.class, AABB.ofSize(helper.absoluteVec(Vec3.atCenterOf(FRONT)), 3, 3, 3));
		check(helper, balls.size() == 1 && balls.getFirst().getItem().getItem() instanceof LootBallItem, "dropped " + balls);
		List<ItemStack> inside = LootBallItem.contents(balls.getFirst().getItem());
		check(helper, inside.size() == 1 && inside.getFirst().is(Items.COBBLESTONE) && inside.getFirst().getCount() == 8, "the ball holds " + inside);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void theCatalystWaitsFiveTicks(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.getInventory().setItem(9, new ItemStack(Items.GLOWSTONE_DUST, 4));
		fill(helper, FROM, TO, Blocks.STONE);
		ItemStack catalyst = charged(Ee2Elements.DESTRUCTION_CATALYST, 0);
		useOn(helper, player, catalyst, FRONT, Direction.NORTH);
		useOn(helper, player, catalyst, FRONT.south(), Direction.NORTH);
		check(helper, count(helper, FROM, TO, Blocks.STONE) == 125 - 9, "it did not wait");
		helper.runAfterDelay(4, () -> {
			useOn(helper, player, catalyst, FRONT.south(), Direction.NORTH);
			check(helper, count(helper, FROM, TO, Blocks.STONE) == 125 - 9, "it waited less than 5 ticks");
		});
		helper.runAfterDelay(5, () -> {
			useOn(helper, player, catalyst, FRONT.south(), Direction.NORTH);
			leave(player);
			check(helper, count(helper, FROM, TO, Blocks.STONE) == 125 - 18, "it waited more than 5 ticks");
			helper.succeed();
		});
	}

	/** Through the air the tunnel starts beside the head, and without fuel to buy nothing breaks. */
	@GameTest
	public void theCatalystDigsFromTheAirOnlyWhenPaid(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 2.0, 0.5)), 0.0F, 0.0F);
		fill(helper, FROM, TO, Blocks.STONE);
		press(player, charged(Ee2Elements.DESTRUCTION_CATALYST, 1), Ee2Power.KEY_RELEASE);
		int unpaid = count(helper, FROM, TO, Blocks.STONE);
		player.getInventory().setItem(9, new ItemStack(Items.GLOWSTONE_DUST));
		press(player, charged(Ee2Elements.DESTRUCTION_CATALYST, 1), Ee2Power.KEY_RELEASE);
		leave(player);
		check(helper, unpaid == 125, "dug without fuel");
		check(helper, count(helper, new BlockPos(2, 2, 1), new BlockPos(4, 4, 4), Blocks.AIR) == 36
				&& count(helper, FROM, TO, Blocks.STONE) == 125 - 36, "the tunnel is elsewhere");
		helper.succeed();
	}

	/** Neither the wait nor the charge bobs the hand, and the wait leaves nothing on the stack. */
	@GameTest(maxTicks = 40)
	public void theWaitOfTheCatalystEnds(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		ItemStack lens = charged(Ee2Elements.CATALYTIC_LENS, 2);
		useOn(helper, player, lens, FRONT, Direction.NORTH);
		check(helper, lens.has(ElementComponents.READY), "it does not wait");
		check(helper, !lens.getItem().allowComponentsUpdateAnimation(player, InteractionHand.MAIN_HAND, charged(Ee2Elements.CATALYTIC_LENS, 1), lens),
				"the hand bobs");
		helper.runAfterDelay(5, () -> {
			lens.inventoryTick(helper.getLevel(), player, null);
			leave(player);
			check(helper, !lens.has(ElementComponents.READY), "the wait is still on the stack");
			helper.succeed();
		});
	}

	/** Charge, glowstone dust it costs, and the item. */
	@GameTest(maxTicks = 40)
	public void aHyperkineticShotIsPaidWhereItExplodes(GameTestHelper helper) {
		shotCosts(helper, charged(Ee2Elements.HYPERKINETIC_LENS, 1), Ee2Power.KEY_LEFT_CLICK, 2);
	}

	@GameTest(maxTicks = 40)
	public void aFullHyperkineticShotCostsSix(GameTestHelper helper) {
		shotCosts(helper, charged(Ee2Elements.HYPERKINETIC_LENS, 3), Ee2Power.KEY_RELEASE, 6);
	}

	@GameTest(maxTicks = 40)
	public void aCatalyticShotOfFourChargesCostsTwo(GameTestHelper helper) {
		shotCosts(helper, charged(Ee2Elements.CATALYTIC_LENS, 4), Ee2Power.KEY_RELEASE, 2);
	}

	@GameTest(maxTicks = 40)
	public void aFullCatalyticShotCostsFour(GameTestHelper helper) {
		shotCosts(helper, charged(Ee2Elements.CATALYTIC_LENS, 7), Ee2Power.KEY_RELEASE, 4);
	}

	/** With one dust more than the price, that one is left. */
	private static void shotCosts(GameTestHelper helper, ItemStack lens, int key, int price) {
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(9, new ItemStack(Items.GLOWSTONE_DUST, price + 1));
		press(player, lens, key);
		check(helper, player.getInventory().getItem(9).getCount() == price + 1, "paid before the impact");
		afterTheShot(helper, player, () -> {
			check(helper, player.getInventory().getItem(9).getCount() == 1, "left " + player.getInventory().getItem(9));
			check(helper, wallHoles(helper) > 0, "nothing exploded");
			List<LootBallEntity> balls = helper.getLevel().getEntitiesOfClass(LootBallEntity.class, AABB.ofSize(helper.absoluteVec(new Vec3(5.5, 2.5, 3.5)), 8, 8, 8));
			check(helper, balls.size() == 1, balls.size() + " loot balls");
			balls.forEach(LootBallEntity::discard);
		});
	}

	@GameTest(maxTicks = 40)
	public void anUnpaidShotDoesNotExplode(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(9, new ItemStack(Items.GLOWSTONE_DUST));
		press(player, charged(Ee2Elements.HYPERKINETIC_LENS, 1), Ee2Power.KEY_RELEASE);
		afterTheShot(helper, player, () -> check(helper, wallHoles(helper) == 0 && player.getInventory().getItem(9).getCount() == 1, "it exploded"));
	}

	/** Another player beside the impact puts the shot out, and it costs nothing. */
	@GameTest(maxTicks = 40)
	public void aPlayerNearPutsTheShotOut(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		ServerPlayer near = join(helper);
		near.setNoGravity(true);
		near.snapTo(helper.absoluteVec(new Vec3(5.5, 1.0, 5.5)));
		player.getInventory().setItem(9, star(384));
		press(player, charged(Ee2Elements.HYPERKINETIC_LENS, 0), Ee2Power.KEY_RELEASE);
		afterTheShot(helper, player, () -> {
			leave(near);
			check(helper, wallHoles(helper) == 0 && KleinStarItem.points(player.getInventory().getItem(9)) == 384, "it exploded");
		});
	}

	/** A player on a floor, looking east at a wall. */
	private static ServerPlayer shooter(GameTestHelper helper) {
		fill(helper, new BlockPos(WALL, 0, 0), new BlockPos(WALL, 6, 6), Blocks.STONE);
		ServerPlayer player = join(helper);
		player.setNoGravity(true);
		player.snapTo(helper.absoluteVec(SHOOTER), -90.0F, 0.0F);
		return player;
	}

	private static int wallHoles(GameTestHelper helper) {
		return 49 - count(helper, new BlockPos(WALL, 0, 0), new BlockPos(WALL, 6, 6), Blocks.STONE);
	}

	/** Once the one shot just fired is gone, runs {@code then} and ends the test. */
	private static void afterTheShot(GameTestHelper helper, ServerPlayer player, Runnable then) {
		List<EssenceEntity> shots = new ArrayList<>(helper.getLevel().getEntitiesOfClass(EssenceEntity.class, player.getBoundingBox().inflate(1.0)));
		check(helper, shots.size() == 1, shots.size() + " shots");
		helper.runAfterDelay(12, () -> {
			leave(player);
			check(helper, shots.getFirst().isRemoved(), "the shot did not end");
			then.run();
			helper.succeed();
		});
	}

	private static void press(ServerPlayer player, ItemStack stack, int key) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		Ee2Power.handle(player, key);
	}

	private static ItemStack charged(Item item, int charge) {
		ItemStack stack = new ItemStack(item);
		if (charge > 0) {
			stack.set(Ee2Components.CHARGE, charge);
		}
		return stack;
	}

	private static ItemStack star(long points) {
		ItemStack star = new ItemStack(Ee2Klein.KLEIN_STAR_EIN);
		KleinStarItem.setPoints(star, points);
		return star;
	}

	private static void useOn(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos, Direction face) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos absolute = helper.absolutePos(pos);
		player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(absolute), face, absolute, false));
	}

	private static void fill(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
		BlockPos.betweenClosed(from, to).forEach(pos -> helper.setBlock(pos, block));
	}

	private static int count(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
		int count = 0;
		for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
			if (helper.getBlockState(pos).is(block)) {
				count++;
			}
		}
		return count;
	}

	/** With an empty inventory: a payment looks at all of it. */
	private static ServerPlayer join(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getInventory().clearContent();
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 6.0, 3.5)));
		return player;
	}

	private static void leave(ServerPlayer player) {
		player.level().getServer().getPlayerList().remove(player);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
