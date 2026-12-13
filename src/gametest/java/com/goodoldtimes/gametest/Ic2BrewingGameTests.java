package com.goodoldtimes.gametest;

import com.goodoldtimes.ic2.BarrelBlock;
import com.goodoldtimes.ic2.BarrelBlockEntity;
import com.goodoldtimes.ic2.Ic2Brewing;
import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.Ic2Crops;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.brew.BarrelRule;
import com.goodoldtimes.ic2.brew.Booze;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the IndustrialCraft 2 brewing area. */
public class Ic2BrewingGameTests {
	private static final BlockPos BARREL = new BlockPos(2, 2, 2);

	/**
	 * A barrel item put on a wooden scaffold makes a barrel. A water bucket gives 1 litre and comes
	 * back empty; a sneaking player gives one water cell of three; ten wheat and five hops go in whole.
	 */
	@GameTest
	public void barrelTakesWaterWheatAndHops(GameTestHelper helper) {
		helper.setBlock(BARREL.below(), Blocks.STONE);
		helper.setBlock(BARREL, Ic2Construction.SCAFFOLD);
		ServerPlayer player = survivalPlayer(helper);
		try {
			ItemStack barrelItem = new ItemStack(Ic2Brewing.BARREL_ITEM);
			rightClick(helper, player, barrelItem, BARREL, Direction.UP);
			check(helper, helper.getBlockState(BARREL).is(Ic2Brewing.BARREL), "the scaffold did not become a barrel");
			check(helper, barrelItem.isEmpty(), "the barrel item was not used up");
			BarrelRule rule = rule(helper);
			check(helper, rule.isEmpty() && rule.detailed(), "a new barrel is not empty and detailed");

			ItemStack bucket = new ItemStack(Items.WATER_BUCKET);
			rightClick(helper, player, bucket, BARREL, Direction.NORTH);
			check(helper, player.getMainHandItem().is(Items.BUCKET), "the bucket came back as " + player.getMainHandItem());
			check(helper, rule.type() == BarrelRule.BEER && rule.amount() == 1, "after the bucket: " + rule.type() + "/" + rule.amount());

			ItemStack cells = new ItemStack(Ic2Materials.WATER_CELL, 3);
			player.setShiftKeyDown(true);
			rightClick(helper, player, cells, BARREL, Direction.NORTH);
			player.setShiftKeyDown(false);
			check(helper, cells.getCount() == 2 && rule.amount() == 2, "sneaking with cells: " + cells.getCount() + " left, " + rule.amount() + " L");

			ItemStack wheat = new ItemStack(Items.WHEAT, 10);
			rightClick(helper, player, wheat, BARREL, Direction.NORTH);
			ItemStack hops = new ItemStack(Ic2Crops.HOPS, 5);
			rightClick(helper, player, hops, BARREL, Direction.NORTH);
			check(helper, wheat.isEmpty() && rule.wheat() == 10, "wheat: " + wheat.getCount() + " left, " + rule.wheat() + " in");
			check(helper, hops.isEmpty() && rule.hops() == 5, "hops: " + hops.getCount() + " left, " + rule.hops() + " in");
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/**
	 * Sugar cane makes a rum barrel and is refused by a beer barrel. Hitting the barrel drops it as
	 * an item holding 20 litres of rum and leaves the wooden scaffold.
	 */
	@GameTest
	public void barrelBecomesRumBarrelWithSugarCane(GameTestHelper helper) {
		helper.setBlock(BARREL.below(), Blocks.STONE);
		helper.setBlock(BARREL, Ic2Brewing.BARREL);
		BlockPos beer = new BlockPos(5, 2, 5);
		helper.setBlock(beer, Ic2Brewing.BARREL);
		ServerPlayer player = survivalPlayer(helper);
		try {
			ItemStack cane = new ItemStack(Items.SUGAR_CANE, 20);
			rightClick(helper, player, cane, BARREL, Direction.EAST);
			BarrelRule rule = rule(helper);
			check(helper, cane.isEmpty(), cane.getCount() + " sugar cane left");
			check(helper, rule.type() == BarrelRule.RUM && rule.amount() == 20, "rum barrel: " + rule.type() + "/" + rule.amount());

			rightClick(helper, player, new ItemStack(Items.WATER_BUCKET), beer, Direction.EAST);
			ItemStack refused = new ItemStack(Items.SUGAR_CANE, 4);
			rightClick(helper, player, refused, beer, Direction.EAST);
			check(helper, refused.getCount() == 4, "a beer barrel took sugar cane");

			helper.getBlockState(BARREL).attack(helper.getLevel(), helper.absolutePos(BARREL), player);
			check(helper, helper.getBlockState(BARREL).is(Ic2Construction.SCAFFOLD), "the hit barrel is " + helper.getBlockState(BARREL));
			ItemStack dropped = droppedBarrel(helper, BARREL);
			Booze booze = dropped.get(Ic2Brewing.BOOZE);
			check(helper, booze != null && booze.type() == BarrelRule.RUM && booze.amount() == 20, "the dropped barrel holds " + booze);
			Component name = dropped.getHoverName();
			check(helper, name.getContents() instanceof TranslatableContents named && named.getKey().equals(BarrelBlock.BarrelItem.FILLED_NAME),
					"barrel item name " + name);
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	static ServerPlayer survivalPlayer(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
		return player;
	}

	/** The server's handling of a right-click of {@code player} holding {@code stack} on face {@code face} of {@code pos}. */
	static void rightClick(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos, Direction face) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos absolute = helper.absolutePos(pos);
		Vec3 hit = Vec3.atCenterOf(absolute).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
		player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, absolute, false));
	}

	static BarrelRule rule(GameTestHelper helper) {
		return helper.getBlockEntity(BARREL, BarrelBlockEntity.class).rule();
	}

	private static ItemStack droppedBarrel(GameTestHelper helper, BlockPos pos) {
		AABB box = new AABB(helper.absolutePos(pos)).inflate(1.5);
		for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, box)) {
			if (item.getItem().is(Ic2Brewing.BARREL_ITEM)) {
				return item.getItem();
			}
		}
		check(helper, false, "no barrel item dropped");
		return ItemStack.EMPTY;
	}

	static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, message);
	}
}
