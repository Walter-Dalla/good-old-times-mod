package com.goodoldtimes.gametest;

import java.util.List;
import java.util.UUID;

import com.goodoldtimes.ee2.AlchemicalChestBlockEntity;
import com.goodoldtimes.ee2.AlchemicalStorageGeometry;
import com.goodoldtimes.ee2.AlchemicalStorageMenu;
import com.goodoldtimes.ee2.AlchemyBagState;
import com.goodoldtimes.ee2.Ee2Bag;
import com.goodoldtimes.ee2.Ee2Chest;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Passive;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.LootBallEntity;
import com.goodoldtimes.ee2.LootBallItem;
import com.goodoldtimes.ee2.storage.AttractRule;
import com.goodoldtimes.ee2.storage.StorageAdapter;
import com.goodoldtimes.forestry.ForestryBackpacks;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the alchemy bags of Equivalent Exchange 2. */
public class Ee2BagGameTests {
	private static final int LAST = AlchemicalStorageGeometry.SLOTS - 1;

	@GameTest
	public void eachPlayerAndColourHasItsOwnContent(GameTestHelper helper) {
		AlchemyBagState state = new AlchemyBagState();
		UUID one = new UUID(1, 1);
		UUID other = new UUID(1, 2);
		state.container(one, DyeColor.WHITE).setItem(0, new ItemStack(Items.APPLE, 1));
		state.container(one, DyeColor.BLACK).setItem(0, new ItemStack(Items.APPLE, 2));
		state.container(other, DyeColor.WHITE).setItem(0, new ItemStack(Items.APPLE, 3));
		check(helper, state.isDirty(), "a change does not ask to be saved");
		check(helper, state.container(one, DyeColor.WHITE).getItem(0).getCount() == 1, "the white bag of the first player");
		check(helper, state.container(one, DyeColor.BLACK).getItem(0).getCount() == 2, "the black bag of the first player");
		check(helper, state.container(other, DyeColor.WHITE).getItem(0).getCount() == 3, "the white bag of the second player");
		check(helper, state.container(other, DyeColor.BLACK).isEmpty(), "the black bag of the second player");
		state.container(one, DyeColor.WHITE).clearContent();
		check(helper, state.container(one, DyeColor.WHITE).getItem(0).getCount() == 1, "clearContent emptied the shared content");
		helper.succeed();
	}

	@GameTest
	public void theContentSurvivesSaveAndLoad(GameTestHelper helper) {
		AlchemyBagState state = new AlchemyBagState();
		UUID player = new UUID(7, 9);
		ItemStack star = new ItemStack(Ee2Klein.KLEIN_STAR_EIN);
		KleinStarItem.setPoints(star, 1234);
		state.container(player, DyeColor.LIGHT_BLUE).setItem(LAST, star.copy());
		state.container(player, DyeColor.LIGHT_BLUE).setItem(0, new ItemStack(Items.APPLE, 64));

		RegistryOps<Tag> ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		Tag saved = AlchemyBagState.TYPE.codec().encodeStart(ops, state).getOrThrow();
		Container loaded = AlchemyBagState.TYPE.codec().parse(ops, saved).getOrThrow().container(player, DyeColor.LIGHT_BLUE);

		check(helper, saved.toString().contains("light_blue"), "the colour is not saved by its name: " + saved);
		check(helper, ItemStack.matches(loaded.getItem(LAST), star), "slot " + LAST + " holds " + loaded.getItem(LAST));
		check(helper, ItemStack.matches(loaded.getItem(0), new ItemStack(Items.APPLE, 64)), "slot 0 holds " + loaded.getItem(0));
		check(helper, loaded.countItem(Items.APPLE) == 64, "the apples were copied");
		helper.succeed();
	}

	@GameTest
	public void theBagOpensInTheAirOnABlockAndByTheExtraKey(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		give(player, 0, DyeColor.RED);
		Container content = content(player, DyeColor.RED);
		content.setItem(LAST, new ItemStack(Items.APPLE, 7));

		player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
		checkOpen(helper, player, content);
		check(helper, player.containerMenu.getSlot(LAST).getItem().getCount() == 7, "the last slot shows " + player.containerMenu.getSlot(LAST).getItem());
		player.closeContainer();

		// The game asks the block first, then the item in the air.
		BlockPos stone = new BlockPos(3, 1, 3);
		helper.setBlock(stone, Blocks.STONE);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(stone)), Direction.UP, helper.absolutePos(stone), false);
		check(helper, player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit) == InteractionResult.PASS,
				"the click on a block does not go on to the bag");

		Ee2Power.handle(player, 0);
		checkOpen(helper, player, content);
		helper.succeed();
	}

	@GameTest
	public void theMenuStaysOpenWhileABagOfItsColourIsCarried(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		give(player, 0, DyeColor.RED);
		Ee2Power.handle(player, 0);
		Container content = content(player, DyeColor.RED);
		player.containerMenu.setCarried(player.getInventory().removeItem(0, 1));
		player.tick();
		checkOpen(helper, player, content);
		player.containerMenu.setCarried(ItemStack.EMPTY);
		give(player, 20, DyeColor.RED);
		player.tick();
		checkOpen(helper, player, content);
		give(player, 20, DyeColor.BLUE);
		player.tick();
		check(helper, player.containerMenu == player.inventoryMenu, "open without a red bag");
		helper.succeed();
	}

	/** The stack on the cursor falls into the world with the inventory; the content stays the player's. */
	@GameTest
	public void dyingWithTheBagOpenLosesNothing(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		give(player, 0, DyeColor.RED);
		Ee2Power.handle(player, 0);
		Container content = content(player, DyeColor.RED);
		content.setItem(0, new ItemStack(Items.APPLE, 7));
		player.containerMenu.setCarried(new ItemStack(Items.EMERALD, 5));
		player.setHealth(0.0F); // a player who has just joined takes no damage
		player.die(helper.getLevel().damageSources().generic());
		player.tick();
		player.tick();
		ServerPlayer again = helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
		helper.runBeforeTestEnd(() -> helper.getLevel().getServer().getPlayerList().remove(again));
		int emeralds = again.getInventory().countItem(Items.EMERALD) + dropped(helper, Items.EMERALD);
		check(helper, emeralds == 5, emeralds + " emeralds after the death");
		check(helper, dropped(helper, Ee2Bag.RED_ALCHEMY_BAG) == 1, "the bag did not drop");
		check(helper, content(again, DyeColor.RED).countItem(Items.APPLE) == 7, "the content changed with the death");
		helper.succeed();
	}

	@GameTest
	public void aTalismanRepairsOnlyWhileTheBagIsCarried(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		Container content = content(player, DyeColor.RED);
		content.setItem(0, new ItemStack(Ee2Passive.TALISMAN_OF_REPAIR));
		content.setItem(LAST, worn(10));
		BlockPos chest = new BlockPos(3, 1, 5);
		helper.setBlock(chest, Blocks.CHEST);
		helper.getBlockEntity(chest, ChestBlockEntity.class).setItem(0, new ItemStack(Ee2Bag.RED_ALCHEMY_BAG));
		tick(player, 25);
		check(helper, content.getItem(LAST).getDamageValue() == 10, "a bag in a chest repairs");
		give(player, 30, DyeColor.RED);
		tick(player, 20);
		check(helper, content.getItem(LAST).getDamageValue() == 10, "a repair before the 21st tick");
		tick(player, 1);
		check(helper, content.getItem(LAST).getDamageValue() == 9, "damage on the 21st tick: " + content.getItem(LAST).getDamageValue());
		helper.succeed();
	}

	/** The numbers of the chest's test of the same rule. */
	@GameTest
	public void aGemTurnsCobblestoneIntoAnIronIngot(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		give(player, 0, DyeColor.RED);
		Container content = content(player, DyeColor.RED);
		fillWithCobblestone(content);
		tick(player, 25);
		checkCondensed(helper, content, 0, 50, 250);
		tick(player, 1);
		checkCondensed(helper, content, 1, 40, 4);
		tick(player, 10);
		checkCondensed(helper, content, 1, 40, 4);
		helper.succeed();
	}

	/** Each bag runs the whole chain: 13 ticks do what one bag does in 26, and the content is one. */
	@GameTest
	public void twoBagsOfOneColourDoEverythingTwicePerTick(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		give(player, 0, DyeColor.RED);
		give(player, 9, DyeColor.RED);
		Container content = content(player, DyeColor.RED);
		fillWithCobblestone(content);
		content.setItem(20, new ItemStack(Ee2Passive.TALISMAN_OF_REPAIR));
		content.setItem(21, worn(10));
		tick(player, 10);
		checkCondensed(helper, content, 0, 100, 200);
		check(helper, content.getItem(21).getDamageValue() == 10, "a repair before the 21st bag tick");
		tick(player, 3);
		checkCondensed(helper, content, 1, 40, 4);
		check(helper, content.getItem(21).getDamageValue() == 9, "damage: " + content.getItem(21).getDamageValue());

		content.setItem(30, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		ItemEntity item = drop(helper, new ItemStack(Items.EMERALD, 40), new Vec3(3.5, 6.5, 3.5));
		tick(player, 1);
		double twice = item.getDeltaMovement().y;
		player.getInventory().setItem(9, ItemStack.EMPTY);
		item.setDeltaMovement(Vec3.ZERO);
		tick(player, 1);
		check(helper, twice < 0 && Math.abs(twice - 2 * item.getDeltaMovement().y) < 1.0E-9, "two bags pull by " + twice + ", one by " + item.getDeltaMovement().y);
		give(player, 9, DyeColor.RED);
		item.snapTo(helper.absoluteVec(new Vec3(3.5, 3.5, 3.5)));
		tick(player, 1);
		check(helper, !item.isAlive() && content.countItem(Items.EMERALD) == 40, "the bag holds " + content.countItem(Items.EMERALD) + " emeralds");
		helper.succeed();
	}

	@GameTest(maxTicks = 120)
	public void aBandPullsAnItemFourBlocksAwayIntoTheBag(GameTestHelper helper) {
		for (int x = 0; x < 8; x++) {
			helper.setBlock(x, 1, 3, Blocks.STONE);
		}
		ServerPlayer player = join(helper);
		give(player, 0, DyeColor.RED);
		Container content = content(player, DyeColor.RED);
		content.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		ItemStack named = new ItemStack(Items.EMERALD, 5);
		named.set(DataComponents.CUSTOM_NAME, Component.literal("Lucky"));
		drop(helper, named.copy(), new Vec3(7.5, 2.0, 3.5));
		helper.onEachTick(() -> tick(player, 1));
		helper.succeedWhen(() -> check(helper, ItemStack.matches(content.getItem(1), named), "slot 1 holds " + content.getItem(1)));
	}

	/** The bag is at the block of the eyes, not of the feet: 1.62 over an integer height is the block above. */
	@GameTest
	public void itGrabsAtTheHeightOfTheHeadAndLeavesOrbsAlone(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		give(player, 0, DyeColor.RED);
		Container content = content(player, DyeColor.RED);
		content.setItem(0, new ItemStack(Ee2Passive.VOID_RING));
		ItemEntity head = drop(helper, new ItemStack(Items.EMERALD), new Vec3(3.5, 3.4, 3.5));
		ItemEntity feet = drop(helper, new ItemStack(Items.BEDROCK), new Vec3(3.5, 2.0, 3.5));
		Vec3 at = helper.absoluteVec(new Vec3(6.5, 3.0, 3.5));
		ExperienceOrb orb = new ExperienceOrb(helper.getLevel(), at.x, at.y, at.z, 1);
		helper.getLevel().addFreshEntity(orb);
		Vec3 speed = orb.getDeltaMovement();
		tick(player, 1);
		check(helper, !head.isAlive() && content.getItem(1).is(Items.EMERALD), "the item at the head was not taken");
		check(helper, feet.isAlive() && feet.getDeltaMovement().y > 0, "the item at the feet was taken, or not pulled up");
		check(helper, orb.getDeltaMovement().equals(speed), "the orb was pulled: " + orb.getDeltaMovement());
		orb.discard();
		helper.succeed();
	}

	@GameTest
	public void onlyTheFirstColourAttracts(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		give(player, 0, DyeColor.ORANGE);
		give(player, 1, DyeColor.WHITE);
		Container white = content(player, DyeColor.WHITE);
		Container orange = content(player, DyeColor.ORANGE);
		orange.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		drop(helper, new ItemStack(Items.EMERALD), new Vec3(3.5, 3.4, 3.5));
		tick(player, 1);
		check(helper, orange.countItem(Items.EMERALD) == 1, "a white bag that does not attract is in the way");
		white.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		drop(helper, new ItemStack(Items.EMERALD, 2), new Vec3(3.5, 3.4, 3.5));
		tick(player, 1);
		check(helper, white.countItem(Items.EMERALD) == 2 && orange.countItem(Items.EMERALD) == 1,
				"white holds " + white.countItem(Items.EMERALD) + ", orange " + orange.countItem(Items.EMERALD));
		helper.succeed();
	}

	/** The original deleted the dropped stack here. */
	@GameTest
	public void aFullBagLeavesTheItemInTheWorld(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		give(player, 0, DyeColor.RED);
		Container content = content(player, DyeColor.RED);
		fillWithBedrock(content);
		content.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		content.setItem(1, new ItemStack(Items.EMERALD, 60));
		ItemEntity item = drop(helper, new ItemStack(Items.EMERALD, 10), new Vec3(3.5, 3.4, 3.5));
		tick(player, 3);
		check(helper, item.isAlive() && item.getItem().getCount() == 10 && content.getItem(1).getCount() == 60,
				"in the world " + item.getItem() + ", in the bag " + content.getItem(1));
		helper.succeed();
	}

	/** Put in a bag that has already ticked, a band starts to pull; taken out, by either way of the game, it stops. */
	@GameTest
	public void effectsFollowTheItemsPutInAndTakenOut(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		give(player, 0, DyeColor.RED);
		Container content = content(player, DyeColor.RED);
		ItemEntity item = drop(helper, new ItemStack(Items.EMERALD), new Vec3(3.5, 6.5, 3.5));
		tick(player, 2);
		checkPulled(helper, item, false, "an empty bag");
		content.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		tick(player, 1);
		checkPulled(helper, item, true, "a band put in");
		content.removeItem(0, 1);
		tick(player, 1);
		checkPulled(helper, item, false, "a band taken out");
		content.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		tick(player, 1);
		checkPulled(helper, item, true, "a band put in again");
		content.removeItemNoUpdate(0);
		tick(player, 1);
		checkPulled(helper, item, false, "a band taken out by removeItemNoUpdate");
		helper.succeed();
	}

	/** Clicks and effects take turns on the same slots: the value of all there is stays 300. */
	@GameTest
	public void anOpenBagKeepsWorkingAndLosesNothing(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		give(player, 0, DyeColor.RED);
		Container content = content(player, DyeColor.RED);
		fillWithCobblestone(content);
		Ee2Power.handle(player, 0);
		tick(player, 3);
		player.containerMenu.clicked(1, 0, ContainerInput.PICKUP, player);
		tick(player, 3);
		player.containerMenu.clicked(2, 0, ContainerInput.QUICK_MOVE, player);
		tick(player, 3);
		check(helper, player.containerMenu.getCarried().getCount() == 64, "on the cursor: " + player.containerMenu.getCarried());
		check(helper, player.getInventory().countItem(Items.COBBLESTONE) == 64, "in the inventory: " + player.getInventory().countItem(Items.COBBLESTONE));
		player.containerMenu.clicked(50, 0, ContainerInput.PICKUP, player);
		tick(player, 1);
		long stored = content.getItem(LAST).getOrDefault(Ee2Components.STORED_EMC, 0L);
		long all = stored + content.countItem(Items.COBBLESTONE) + player.getInventory().countItem(Items.COBBLESTONE) + 256 * content.countItem(Items.IRON_INGOT);
		check(helper, stored > 0 && all == 300, "worth " + all + ", " + stored + " of it stored");
		helper.succeed();
	}

	/** The original kept as many places as stacks when it loaded, and lost those past them. */
	@GameTest
	public void aHalfEmptiedLootBallKeepsItsStacksWhenLoaded(GameTestHelper helper) {
		LootBallEntity ball = ball(helper, new Vec3(3.5, 3.0, 3.5), new ItemStack(Items.BEDROCK, 1), new ItemStack(Items.APPLE, 2),
				new ItemStack(Items.EMERALD, 3), new ItemStack(Items.STICK, 4));
		ball.empty(stack -> stack.setCount(stack.is(Items.BEDROCK) ? 0 : stack.getCount()));
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		ball.saveWithoutId(output);
		LootBallEntity loaded = new LootBallEntity(Ee2Bag.LOOT_BALL_ENTITY, helper.getLevel());
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), output.buildResult()));
		checkHolds(helper, loaded.items(), new ItemStack(Items.APPLE, 2), new ItemStack(Items.EMERALD, 3), new ItemStack(Items.STICK, 4));
		ball.discard();
		helper.succeed();
	}

	@GameTest
	public void aPlayerTakesFromALootBallOnlyWholeStacks(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		fillWithBedrock(player);
		player.getInventory().setItem(5, new ItemStack(Items.APPLE, 60));
		player.getInventory().setItem(20, ItemStack.EMPTY);
		LootBallEntity ball = ball(helper, new Vec3(3.5, 3.0, 3.5), new ItemStack(Items.APPLE, 10), new ItemStack(Items.EMERALD, 3), new ItemStack(Items.STICK, 4));
		ball.setPickUpDelay(1);
		ball.playerTouch(player);
		check(helper, ball.items().size() == 3, "it gave during the pick-up delay");
		ball.tick();
		ball.playerTouch(player);
		// the free slot goes to the apples, which the 60 cannot take whole
		check(helper, player.getInventory().countItem(Items.APPLE) == 70, "apples: " + player.getInventory().countItem(Items.APPLE));
		check(helper, ball.isAlive(), "a ball with two stacks is gone");
		checkHolds(helper, ball.items(), new ItemStack(Items.EMERALD, 3), new ItemStack(Items.STICK, 4));
		player.getInventory().clearContent();
		ball.playerTouch(player);
		check(helper, !ball.isAlive() && player.getInventory().countItem(Items.EMERALD) == 3 && player.getInventory().countItem(Items.STICK) == 4,
				"the rest was not taken, or the empty ball stays");
		helper.succeed();
	}

	/** A full chest does not keep the ball: the player gets what is left. */
	@GameTest
	public void aChestTakesWhatFitsOfALootBall(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, Ee2Chest.ALCHEMICAL_CHEST);
		AlchemicalChestBlockEntity chest = helper.getBlockEntity(pos, AlchemicalChestBlockEntity.class);
		fillWithBedrock(chest);
		chest.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		chest.setItem(7, ItemStack.EMPTY);
		chest.setItem(9, ItemStack.EMPTY);
		LootBallEntity ball = ball(helper, new Vec3(3.5, 3.2, 3.5), new ItemStack(Items.APPLE, 2), new ItemStack(Items.EMERALD, 3), new ItemStack(Items.STICK, 4));
		helper.runAfterDelay(5, () -> {
			check(helper, chest.getItem(7).getCount() == 2 && chest.getItem(9).getCount() == 3, "in the chest: " + chest.getItem(7) + ", " + chest.getItem(9));
			check(helper, ball.isAlive(), "the ball is gone with a stack");
			checkHolds(helper, ball.items(), new ItemStack(Items.STICK, 4));
			ServerPlayer player = join(helper);
			ball.playerTouch(player);
			check(helper, !ball.isAlive() && player.getInventory().countItem(Items.STICK) == 4, "the player cannot take what the chest left");
			chest.clearContent();
			helper.succeed();
		});
	}

	@GameTest
	public void aFullBagDoesNotKeepALootBallFromItsPlayer(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		give(player, 0, DyeColor.RED);
		Container content = content(player, DyeColor.RED);
		fillWithBedrock(content);
		content.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		LootBallEntity ball = ball(helper, new Vec3(3.5, 5.5, 3.5), new ItemStack(Items.EMERALD, 3));
		ball.setDeltaMovement(Vec3.ZERO);
		tick(player, 1);
		check(helper, ball.getDeltaMovement().y < 0, "the ball was not pulled");
		ball.playerTouch(player);
		check(helper, ball.isAlive(), "taken from under the pull of the bag");
		ball.snapTo(helper.absoluteVec(new Vec3(3.5, 3.4, 3.5)));
		tick(player, 1);
		check(helper, ball.isAlive() && ball.items().size() == 1, "a full bag took the stack");
		ball.playerTouch(player);
		check(helper, !ball.isAlive() && player.getInventory().countItem(Items.EMERALD) == 3, "the full bag keeps the ball from the player");
		helper.succeed();
	}

	/** Two players and a bag reach for the same stacks in one tick: each stack goes to one of them. */
	@GameTest
	public void takersInTheSameTickDoNotShareAStack(GameTestHelper helper) {
		ServerPlayer first = join(helper);
		ServerPlayer second = join(helper);
		fillWithBedrock(first);
		first.getInventory().setItem(3, ItemStack.EMPTY);
		give(second, 0, DyeColor.RED);
		Container content = content(second, DyeColor.RED);
		content.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		LootBallEntity ball = ball(helper, new Vec3(3.5, 3.4, 3.5), new ItemStack(Items.EMERALD, 3), new ItemStack(Items.STICK, 4));
		ball.playerTouch(first);
		tick(second, 1);
		ball.playerTouch(second);
		ball.playerTouch(first);
		int emeralds = first.getInventory().countItem(Items.EMERALD) + second.getInventory().countItem(Items.EMERALD) + content.countItem(Items.EMERALD);
		int sticks = first.getInventory().countItem(Items.STICK) + second.getInventory().countItem(Items.STICK) + content.countItem(Items.STICK);
		check(helper, emeralds == 3 && sticks == 4 && content.countItem(Items.STICK) == 4 && !ball.isAlive(), emeralds + " emeralds and " + sticks + " sticks");
		helper.succeed();
	}

	@GameTest
	public void aLootBallFallsLikeAnItemAndEndsAtItsAge(GameTestHelper helper) {
		helper.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
		LootBallEntity ball = ball(helper, new Vec3(3.5, 3.0, 3.5), new ItemStack(Items.EMERALD, 3));
		ball.setDeltaMovement(new Vec3(0, 0.2, 0));
		ball.tick();
		check(helper, Math.abs(ball.getDeltaMovement().y - 0.16 * 0.98) < 1.0E-6, "speed after a tick: " + ball.getDeltaMovement().y);
		check(helper, !ball.hurtServer(helper.getLevel(), helper.getLevel().damageSources().lava(), 100) && ball.isAlive(), "it was hurt");
		for (int i = 1; i < LootBallEntity.LIFETIME - 1; i++) {
			ball.tick();
		}
		check(helper, ball.isAlive() && ball.onGround() && Math.abs(ball.getY() - helper.absoluteVec(new Vec3(0, 2, 0)).y) < 1.0E-3, "it is at " + ball.position());
		ball.tick();
		check(helper, !ball.isAlive(), "it lives past " + LootBallEntity.LIFETIME + " ticks");
		helper.succeed();
	}

	@GameTest
	public void theItemFormUnpacksInAnInventoryAndDropsWhatDoesNotFit(GameTestHelper helper) {
		for (GameType mode : new GameType[] {GameType.SURVIVAL, GameType.CREATIVE}) {
			ServerPlayer player = join(helper);
			player.setGameMode(mode);
			fillWithBedrock(player);
			player.getInventory().setItem(5, new ItemStack(Items.APPLE, 60));
			player.getInventory().setItem(20, LootBallItem.of(List.of(new ItemStack(Items.APPLE, 10), new ItemStack(Items.EMERALD, 3))));
			tick(player, 1);
			check(helper, player.getInventory().countItem(Ee2Bag.LOOT_BALL) == 0, mode + ": the ball is still there");
			int apples = player.getInventory().countItem(Items.APPLE);
			check(helper, apples == 70, mode + ": " + apples + " apples");
			check(helper, player.getInventory().countItem(Items.EMERALD) == 0 && dropped(helper, Items.EMERALD) == 3,
					mode + ": " + dropped(helper, Items.EMERALD) + " emeralds in the world");
			helper.getEntities(EntityTypes.ITEM).forEach(ItemEntity::discard);
		}
		helper.succeed();
	}

	/** The original deleted what did not fit here. */
	@GameTest
	public void aBagTakesWhatFitsOfALootBallItem(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		give(player, 0, DyeColor.RED);
		Container content = content(player, DyeColor.RED);
		fillWithBedrock(content);
		content.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		content.setItem(4, ItemStack.EMPTY);
		ItemEntity item = drop(helper, LootBallItem.of(List.of(new ItemStack(Items.EMERALD, 3), new ItemStack(Items.STICK, 4))), new Vec3(3.5, 3.4, 3.5));
		tick(player, 2);
		check(helper, content.getItem(4).getCount() == 3 && item.isAlive(), "slot 4 holds " + content.getItem(4));
		checkHolds(helper, LootBallItem.contents(item.getItem()), new ItemStack(Items.STICK, 4));
		ItemStack left = item.getItem();
		tick(player, 1);
		check(helper, item.getItem() == left, "the item is set again with nothing taken from it");
		content.setItem(5, ItemStack.EMPTY);
		tick(player, 1);
		check(helper, content.getItem(5).getCount() == 4 && !item.isAlive(), "slot 5 holds " + content.getItem(5));
		helper.succeed();
	}

	/** In the original the bag went in; here, with the last one inside, the menu would close and only a new bag would open it. */
	@GameTest
	public void aBagRefusesBagsOfItsOwnColour(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		Inventory inventory = player.getInventory();
		give(player, 0, DyeColor.RED);
		give(player, 1, DyeColor.BLUE);
		inventory.setItem(Inventory.SLOT_OFFHAND, new ItemStack(Ee2Bag.RED_ALCHEMY_BAG));
		Container content = content(player, DyeColor.RED);
		Ee2Power.handle(player, 0);
		AbstractContainerMenu menu = player.containerMenu;
		int hotbar = AlchemicalStorageGeometry.SLOTS + 27;
		menu.clicked(hotbar, 0, ContainerInput.QUICK_MOVE, player);
		menu.clicked(3, 0, ContainerInput.SWAP, player);
		menu.clicked(3, Inventory.SLOT_OFFHAND, ContainerInput.SWAP, player);
		check(helper, content.isEmpty() && inventory.getItem(0).is(Ee2Bag.RED_ALCHEMY_BAG) && inventory.getItem(Inventory.SLOT_OFFHAND).is(Ee2Bag.RED_ALCHEMY_BAG),
				"by shift-click or swap a red bag left its place: " + content.countItem(Ee2Bag.RED_ALCHEMY_BAG) + " inside");
		menu.clicked(hotbar, 0, ContainerInput.PICKUP, player);
		menu.clicked(3, 0, ContainerInput.PICKUP, player);
		check(helper, content.isEmpty() && menu.getCarried().is(Ee2Bag.RED_ALCHEMY_BAG), "a red bag went in from the cursor");
		menu.clicked(hotbar, 0, ContainerInput.PICKUP, player);
		menu.clicked(hotbar + 1, 0, ContainerInput.QUICK_MOVE, player);
		check(helper, content.getItem(0).is(Ee2Bag.BLUE_ALCHEMY_BAG), "a blue bag was refused");

		// one that is inside already, saved before the rule, comes out
		content.setItem(4, new ItemStack(Ee2Bag.RED_ALCHEMY_BAG));
		menu.clicked(4, 0, ContainerInput.QUICK_MOVE, player);
		check(helper, content.getItem(4).isEmpty() && inventory.countItem(Ee2Bag.RED_ALCHEMY_BAG) == 3, "the red bag does not come out");
		helper.succeed();
	}

	@GameTest
	public void anAttractingBagLeavesBagsOfItsOwnColour(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		give(player, 0, DyeColor.RED);
		Container content = content(player, DyeColor.RED);
		content.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		Vec3 head = new Vec3(3.5, 3.4, 3.5);
		ItemEntity red = drop(helper, new ItemStack(Ee2Bag.RED_ALCHEMY_BAG), head);
		ItemEntity blue = drop(helper, new ItemStack(Ee2Bag.BLUE_ALCHEMY_BAG), head);
		LootBallEntity ball = ball(helper, head, new ItemStack(Ee2Bag.RED_ALCHEMY_BAG), new ItemStack(Items.EMERALD, 3));
		tick(player, 1);
		check(helper, content.countItem(Ee2Bag.RED_ALCHEMY_BAG) == 0 && red.isAlive() && red.getItem().getCount() == 1, "a red bag was taken in");
		check(helper, content.countItem(Ee2Bag.BLUE_ALCHEMY_BAG) == 1 && !blue.isAlive() && content.countItem(Items.EMERALD) == 3, "the blue bag or the emeralds were not");
		checkHolds(helper, ball.items(), new ItemStack(Ee2Bag.RED_ALCHEMY_BAG));
		ball.playerTouch(player);
		check(helper, player.getInventory().countItem(Ee2Bag.RED_ALCHEMY_BAG) == 2 && !ball.isAlive(), "the player cannot take the red bag of the ball");
		helper.succeed();
	}

	/** One free slot and both in reach: the chest serves the ball first, the bag the item, as in the original. */
	@GameTest
	public void theChestTakesLootBallsFirstAndTheBagItems(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		Container content = content(player, DyeColor.RED);
		Vec3 corner = helper.absoluteVec(new Vec3(3, 3, 3));
		for (AttractRule.Params params : List.of(AttractRule.CHEST, AttractRule.BAG)) {
			fillWithBedrock(content);
			content.setItem(7, ItemStack.EMPTY);
			ItemEntity item = drop(helper, new ItemStack(Items.EMERALD), new Vec3(3.5, 3.4, 3.5));
			LootBallEntity ball = ball(helper, new Vec3(3.5, 3.4, 3.5), new ItemStack(Items.STICK));
			StorageAdapter.attract(helper.getLevel(), corner, content, params);
			boolean ballFirst = params == AttractRule.CHEST;
			check(helper, content.getItem(7).is(ballFirst ? Items.STICK : Items.EMERALD) && ball.isAlive() != ballFirst && item.isAlive() == ballFirst,
					"slot 7 holds " + content.getItem(7) + " with " + params);
			item.discard();
			ball.discard();
		}
		helper.succeed();
	}

	@GameTest
	public void aStackOverItsMaximumIsSplitInTheBall(GameTestHelper helper) {
		ItemStack[] split = {new ItemStack(Items.ENDER_PEARL, 16), new ItemStack(Items.ENDER_PEARL, 16), new ItemStack(Items.ENDER_PEARL, 8)};
		LootBallEntity ball = ball(helper, new Vec3(3.5, 3.4, 3.5), new ItemStack(Items.ENDER_PEARL, 40), ItemStack.EMPTY);
		checkHolds(helper, ball.items(), split);
		checkHolds(helper, LootBallItem.contents(LootBallItem.of(List.of(new ItemStack(Items.ENDER_PEARL, 40), ItemStack.EMPTY))), split);
		ball.discard();
		helper.succeed();
	}

	/** The original marked a ball at its first pull for good. */
	@GameTest
	public void aBallPulledOnceIsFreeInTheNextTick(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		give(player, 0, DyeColor.RED);
		content(player, DyeColor.RED).setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		LootBallEntity ball = ball(helper, new Vec3(3.5, 6.5, 3.5), new ItemStack(Items.EMERALD, 3));
		tick(player, 1);
		ball.playerTouch(player);
		check(helper, ball.isAlive(), "taken in the tick of the pull");
		player.getInventory().clearContent();
		helper.runAfterDelay(1, () -> {
			ball.playerTouch(player);
			check(helper, !ball.isAlive() && player.getInventory().countItem(Items.EMERALD) == 3, "the ball is still held by the pull");
			helper.succeed();
		});
	}

	@GameTest
	public void anUnpackedStackGoesToTheBackpackThatTakesIt(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.getInventory().setItem(0, new ItemStack(ForestryBackpacks.MINER_BACKPACK));
		player.getInventory().setItem(9, LootBallItem.of(List.of(new ItemStack(Items.COAL, 10), new ItemStack(Items.APPLE, 2))));
		tick(player, 1);
		NonNullList<ItemStack> stored = NonNullList.withSize(ForestryBackpacks.MINER_BACKPACK.slots(), ItemStack.EMPTY);
		player.getInventory().getItem(0).getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(stored);
		int coal = stored.stream().filter(stack -> stack.is(Items.COAL)).mapToInt(ItemStack::getCount).sum();
		check(helper, coal == 10 && player.getInventory().countItem(Items.COAL) == 0, "coal in the backpack: " + coal);
		check(helper, player.getInventory().countItem(Items.APPLE) == 2, "the apples are not in the inventory");
		helper.succeed();
	}

	private static LootBallEntity ball(GameTestHelper helper, Vec3 centre, ItemStack... items) {
		Vec3 pos = helper.absoluteVec(centre);
		LootBallEntity ball = new LootBallEntity(helper.getLevel(), pos.x, pos.y, pos.z, List.of(items));
		helper.getLevel().addFreshEntity(ball);
		return ball;
	}

	private static void checkHolds(GameTestHelper helper, List<ItemStack> held, ItemStack... expected) {
		check(helper, ItemStack.listMatches(held, List.of(expected)), "the ball holds " + held);
	}

	private static void checkPulled(GameTestHelper helper, ItemEntity item, boolean pulled, String what) {
		check(helper, pulled ? item.getDeltaMovement().y < 0 : item.getDeltaMovement().equals(Vec3.ZERO), what + ": speed " + item.getDeltaMovement());
		item.setDeltaMovement(Vec3.ZERO);
	}

	private static void checkCondensed(GameTestHelper helper, Container content, int ingots, int cobblestone, long stored) {
		long emc = content.getItem(LAST).getOrDefault(Ee2Components.STORED_EMC, 0L);
		check(helper, content.countItem(Items.IRON_INGOT) == ingots && content.countItem(Items.COBBLESTONE) == cobblestone && emc == stored,
				content.countItem(Items.IRON_INGOT) + " ingots, " + content.countItem(Items.COBBLESTONE) + " cobblestone, " + emc + " EMC");
	}

	/** 300 cobblestone in the first slots and a gem in the last. */
	private static void fillWithCobblestone(Container content) {
		for (int slot = 0; slot < 5; slot++) {
			content.setItem(slot, new ItemStack(Items.COBBLESTONE, slot < 4 ? 64 : 44));
		}
		content.setItem(LAST, new ItemStack(Ee2Passive.GEM_OF_ETERNAL_DENSITY));
	}

	/** Full stacks of bedrock, which has no EMC, in every slot. */
	private static void fillWithBedrock(Container content) {
		for (int slot = 0; slot <= LAST; slot++) {
			content.setItem(slot, new ItemStack(Items.BEDROCK, 64));
		}
	}

	private static void fillWithBedrock(ServerPlayer player) {
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			player.getInventory().setItem(slot, new ItemStack(Items.BEDROCK, 64));
		}
	}

	private static ItemStack worn(int damage) {
		ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
		pickaxe.setDamageValue(damage);
		return pickaxe;
	}

	/** Ticks what the player carries; the game does not do it for a mock player. */
	private static void tick(ServerPlayer player, int times) {
		for (int i = 0; i < times; i++) {
			player.getInventory().tick();
		}
	}

	/** A dropped stack without speed at a position of the structure. */
	private static ItemEntity drop(GameTestHelper helper, ItemStack stack, Vec3 at) {
		Vec3 pos = helper.absoluteVec(at);
		ItemEntity entity = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack, 0, 0, 0);
		helper.getLevel().addFreshEntity(entity);
		return entity;
	}

	private static void checkOpen(GameTestHelper helper, ServerPlayer player, Container content) {
		check(helper, player.containerMenu instanceof AlchemicalStorageMenu menu && menu.storage() == content, "the menu is " + player.containerMenu);
	}

	/** A survival player standing in the structure, at an integer height; leaves when the test ends. */
	private static ServerPlayer join(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		helper.runBeforeTestEnd(() -> helper.getLevel().getServer().getPlayerList().remove(player));
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 2.0, 3.5)));
		return player;
	}

	private static void give(ServerPlayer player, int slot, DyeColor colour) {
		player.getInventory().setItem(slot, new ItemStack(Ee2Bag.DYE_ALCHEMY_BAG.get(colour.ordinal())));
	}

	private static Container content(ServerPlayer player, DyeColor colour) {
		return AlchemyBagState.of(player.level().getServer()).container(player.getUUID(), colour);
	}

	/** How many of an item lie around the player's place. */
	private static int dropped(GameTestHelper helper, Item item) {
		return helper.getEntities(EntityTypes.ITEM, new BlockPos(3, 2, 3), 6.0).stream().map(ItemEntity::getItem)
				.filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, message);
	}
}
