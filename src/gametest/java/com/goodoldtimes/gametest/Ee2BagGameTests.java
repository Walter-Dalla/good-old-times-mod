package com.goodoldtimes.gametest;

import java.util.UUID;

import com.goodoldtimes.ee2.AlchemicalStorageGeometry;
import com.goodoldtimes.ee2.AlchemicalStorageMenu;
import com.goodoldtimes.ee2.AlchemyBagState;
import com.goodoldtimes.ee2.Ee2Bag;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.KleinStarItem;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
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
