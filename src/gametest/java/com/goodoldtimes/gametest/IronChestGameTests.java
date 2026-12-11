package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.ironchests.ChestUpgrade;
import com.goodoldtimes.ironchests.ChestVariant;
import com.goodoldtimes.ironchests.IronChestBlock;
import com.goodoldtimes.ironchests.IronChestBlockEntity;
import com.goodoldtimes.ironchests.IronChestMenu;
import com.goodoldtimes.ironchests.IronChests;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.LockCode;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * In-world checks of the Iron Chests chest and upgrade rules. Upgrades go through the real
 * {@link UseBlockCallback} event, the same path a player's right click takes on the server.
 */
public class IronChestGameTests {
	private static final BlockPos CHEST = new BlockPos(2, 1, 2);
	/** Search radius for stray item entities around the chest. */
	private static final double AROUND = 4.0;

	/** 1. iron→gold keeps facing, slots 0 and 53, drops nothing, consumes the upgrade. */
	@GameTest
	public void ironToGoldKeepsEverything(GameTestHelper helper) {
		helper.setBlock(CHEST, IronChests.block(ChestVariant.IRON).defaultBlockState().setValue(IronChestBlock.FACING, Direction.EAST));
		IronChestBlockEntity iron = helper.getBlockEntity(CHEST, IronChestBlockEntity.class);
		ItemStack first = new ItemStack(Items.EMERALD, 7);
		ItemStack last = new ItemStack(Items.APPLE, 13);
		iron.setItem(0, first.copy());
		iron.setItem(53, last.copy());

		Player player = playerHolding(helper, ChestUpgrade.IRON_TO_GOLD);
		InteractionResult result = use(helper, player, CHEST);

		check(helper, result.consumesAction(), "upgrade not applied: " + result);
		helper.assertBlockPresent(IronChests.block(ChestVariant.GOLD), CHEST);
		helper.assertBlockProperty(CHEST, IronChestBlock.FACING, Direction.EAST);
		IronChestBlockEntity gold = helper.getBlockEntity(CHEST, IronChestBlockEntity.class);
		check(helper, gold.variant() == ChestVariant.GOLD, "block entity variant " + gold.variant());
		check(helper, ItemStack.matches(gold.getItem(0), first), "slot 0 holds " + gold.getItem(0));
		check(helper, ItemStack.matches(gold.getItem(53), last), "slot 53 holds " + gold.getItem(53));
		check(helper, countNonEmpty(gold) == 2, "unexpected stacks in the gold chest");
		check(helper, itemsAround(helper, CHEST).isEmpty(), "item entities were dropped");
		check(helper, player.getMainHandItem().isEmpty(), "upgrade not consumed: " + player.getMainHandItem());
		helper.succeed();
	}

	/** 1b. the upgrade keeps the custom name, the lock and the waterlogged state. */
	@GameTest
	public void upgradeKeepsNameLockAndWater(GameTestHelper helper) {
		helper.setBlock(CHEST, IronChests.block(ChestVariant.IRON).defaultBlockState()
				.setValue(IronChestBlock.FACING, Direction.WEST).setValue(IronChestBlock.WATERLOGGED, true));
		IronChestBlockEntity iron = helper.getBlockEntity(CHEST, IronChestBlockEntity.class);
		Component name = Component.literal("Loot of the old times");
		LockCode lock = new LockCode(ItemPredicate.Builder.item().of(BuiltInRegistries.ITEM, Items.TRIPWIRE_HOOK).build());
		iron.applyComponents(DataComponentMap.builder()
				.set(DataComponents.CUSTOM_NAME, name)
				.set(DataComponents.LOCK, lock)
				.build(), DataComponentPatch.EMPTY);
		check(helper, name.equals(iron.getCustomName()) && iron.isLocked(), "setup: name or lock not applied");

		Player player = playerHolding(helper, ChestUpgrade.IRON_TO_GOLD);
		InteractionResult result = use(helper, player, CHEST);

		check(helper, result.consumesAction(), "upgrade not applied: " + result);
		helper.assertBlockPresent(IronChests.block(ChestVariant.GOLD), CHEST);
		helper.assertBlockProperty(CHEST, IronChestBlock.FACING, Direction.WEST);
		helper.assertBlockProperty(CHEST, IronChestBlock.WATERLOGGED, true);
		IronChestBlockEntity gold = helper.getBlockEntity(CHEST, IronChestBlockEntity.class);
		check(helper, name.equals(gold.getCustomName()), "custom name lost: " + gold.getCustomName());
		check(helper, lock.equals(gold.collectComponents().get(DataComponents.LOCK)), "lock lost");
		helper.succeed();
	}

	/** 2. iron→gold on a gold chest changes nothing and keeps the item. */
	@GameTest
	public void ironToGoldRefusedOnGoldChest(GameTestHelper helper) {
		helper.setBlock(CHEST, IronChests.block(ChestVariant.GOLD).defaultBlockState());
		helper.getBlockEntity(CHEST, IronChestBlockEntity.class).setItem(4, new ItemStack(Items.STONE, 3));

		Player player = playerHolding(helper, ChestUpgrade.IRON_TO_GOLD);
		InteractionResult result = use(helper, player, CHEST);

		check(helper, result == InteractionResult.PASS, "expected PASS, got " + result);
		helper.assertBlockPresent(IronChests.block(ChestVariant.GOLD), CHEST);
		check(helper, ItemStack.matches(helper.getBlockEntity(CHEST, IronChestBlockEntity.class).getItem(4), new ItemStack(Items.STONE, 3)),
				"content changed");
		check(helper, player.getMainHandItem().getCount() == 1, "upgrade item was consumed");
		helper.succeed();
	}

	/** 3. an open iron chest refuses the upgrade. */
	@GameTest
	public void upgradeRefusedWhileOpen(GameTestHelper helper) {
		helper.setBlock(CHEST, IronChests.block(ChestVariant.IRON).defaultBlockState());
		IronChestBlockEntity iron = helper.getBlockEntity(CHEST, IronChestBlockEntity.class);
		Player viewer = helper.makeMockPlayer(GameType.SURVIVAL);
		iron.startOpen(viewer);
		check(helper, iron.openCount() == 1, "viewer not counted: " + iron.openCount());

		Player player = playerHolding(helper, ChestUpgrade.IRON_TO_GOLD);
		InteractionResult result = use(helper, player, CHEST);

		check(helper, result == InteractionResult.PASS, "expected PASS, got " + result);
		helper.assertBlockPresent(IronChests.block(ChestVariant.IRON), CHEST);
		check(helper, player.getMainHandItem().getCount() == 1, "upgrade item was consumed");
		iron.stopOpen(viewer);
		helper.succeed();
	}

	/** 4. copper→iron on the plain and on the waxed oxidized copper chest keeps the 27 stacks. */
	@GameTest
	public void copperToIronOnCopperChests(GameTestHelper helper) {
		BlockPos plain = new BlockPos(1, 1, 1);
		BlockPos waxed = new BlockPos(4, 1, 4);
		for (BlockPos pos : List.of(plain, waxed)) {
			Block copper = vanillaBlock(pos == plain ? "copper_chest" : "waxed_oxidized_copper_chest");
			helper.setBlock(pos, copper.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
			ChestBlockEntity chest = helper.getBlockEntity(pos, ChestBlockEntity.class);
			for (int i = 0; i < 27; i++) {
				chest.setItem(i, numbered(i));
			}

			Player player = playerHolding(helper, ChestUpgrade.COPPER_TO_IRON);
			InteractionResult result = use(helper, player, pos);

			check(helper, result.consumesAction(), "upgrade not applied on " + copper + ": " + result);
			helper.assertBlockPresent(IronChests.block(ChestVariant.IRON), pos);
			helper.assertBlockProperty(pos, IronChestBlock.FACING, Direction.SOUTH);
			IronChestBlockEntity iron = helper.getBlockEntity(pos, IronChestBlockEntity.class);
			for (int i = 0; i < 27; i++) {
				check(helper, ItemStack.matches(iron.getItem(i), numbered(i)), "slot " + i + " holds " + iron.getItem(i));
			}
			check(helper, countNonEmpty(iron) == 27, "unexpected stacks in the iron chest");
			check(helper, player.getMainHandItem().isEmpty(), "upgrade not consumed");
		}
		check(helper, itemsAround(helper, plain).isEmpty() && itemsAround(helper, waxed).isEmpty(), "item entities were dropped");
		helper.succeed();
	}

	/** 5. copper→silver on one half of a double copper chest: that half only, the other becomes single. */
	@GameTest
	public void copperToSilverOnHalfOfDoubleChest(GameTestHelper helper) {
		Block copper = vanillaBlock("copper_chest");
		BlockPos left = new BlockPos(2, 1, 2);
		// Facing north, the left half connects to the east (clockwise).
		BlockPos right = left.east();
		helper.setBlock(left, copper.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.LEFT));
		helper.setBlock(right, copper.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.RIGHT));
		helper.assertBlockProperty(left, ChestBlock.TYPE, ChestType.LEFT);
		helper.assertBlockProperty(right, ChestBlock.TYPE, ChestType.RIGHT);
		ChestBlockEntity leftChest = helper.getBlockEntity(left, ChestBlockEntity.class);
		ChestBlockEntity rightChest = helper.getBlockEntity(right, ChestBlockEntity.class);
		ItemStack leftStack = new ItemStack(Items.GOLD_INGOT, 11);
		ItemStack leftLast = new ItemStack(Items.REDSTONE, 5);
		ItemStack rightStack = new ItemStack(Items.IRON_INGOT, 17);
		leftChest.setItem(0, leftStack.copy());
		leftChest.setItem(26, leftLast.copy());
		rightChest.setItem(3, rightStack.copy());

		Player player = playerHolding(helper, ChestUpgrade.COPPER_TO_SILVER);
		InteractionResult result = use(helper, player, left);

		check(helper, result.consumesAction(), "upgrade not applied: " + result);
		helper.assertBlockPresent(IronChests.block(ChestVariant.SILVER), left);
		helper.assertBlockProperty(left, IronChestBlock.FACING, Direction.NORTH);
		IronChestBlockEntity silver = helper.getBlockEntity(left, IronChestBlockEntity.class);
		check(helper, ItemStack.matches(silver.getItem(0), leftStack), "silver slot 0 holds " + silver.getItem(0));
		check(helper, ItemStack.matches(silver.getItem(26), leftLast), "silver slot 26 holds " + silver.getItem(26));
		check(helper, countNonEmpty(silver) == 2, "the silver chest got content that was not its own");

		helper.assertBlockPresent(copper, right);
		helper.assertBlockProperty(right, ChestBlock.TYPE, ChestType.SINGLE);
		ChestBlockEntity stillCopper = helper.getBlockEntity(right, ChestBlockEntity.class);
		check(helper, ItemStack.matches(stillCopper.getItem(3), rightStack), "copper slot 3 holds " + stillCopper.getItem(3));
		check(helper, countNonEmpty(stillCopper) == 1, "the copper half changed content");
		check(helper, itemsAround(helper, left).isEmpty(), "item entities were dropped");
		helper.succeed();
	}

	/** 6. breaking a diamond chest drops the chest item and scatters its content. */
	@GameTest
	public void breakingDiamondChestDropsChestAndContent(GameTestHelper helper) {
		helper.setBlock(CHEST, IronChests.block(ChestVariant.DIAMOND).defaultBlockState());
		IronChestBlockEntity diamond = helper.getBlockEntity(CHEST, IronChestBlockEntity.class);
		diamond.setItem(0, new ItemStack(Items.COAL, 20));
		diamond.setItem(107, new ItemStack(Items.FLINT, 9));

		BlockPos absolute = helper.absolutePos(CHEST);
		helper.getLevel().destroyBlock(absolute, true);

		helper.assertBlockNotPresent(IronChests.block(ChestVariant.DIAMOND), CHEST);
		List<ItemEntity> drops = itemsAround(helper, CHEST);
		check(helper, total(drops, IronChests.item(ChestVariant.DIAMOND)) == 1, "chest item dropped " + total(drops, IronChests.item(ChestVariant.DIAMOND)));
		check(helper, total(drops, Items.COAL) == 20, "coal dropped " + total(drops, Items.COAL));
		check(helper, total(drops, Items.FLINT) == 9, "flint dropped " + total(drops, Items.FLINT));
		helper.succeed();
	}

	/** 7. a block with a solid face above keeps the chest shut; without it the menu opens and counts the viewer. */
	@GameTest
	public void solidBlockAboveKeepsChestShut(GameTestHelper helper) {
		helper.setBlock(CHEST, IronChests.block(ChestVariant.IRON).defaultBlockState());
		helper.setBlock(CHEST.above(), Blocks.STONE);
		IronChestBlockEntity iron = helper.getBlockEntity(CHEST, IronChestBlockEntity.class);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			helper.moveTo(player, CHEST.north());
			helper.useBlock(CHEST, player);
			check(helper, player.containerMenu == player.inventoryMenu, "chest opened under a solid block");
			check(helper, iron.openCount() == 0, "viewer counted while shut");

			helper.setBlock(CHEST.above(), Blocks.AIR);
			helper.useBlock(CHEST, player);
			check(helper, player.containerMenu instanceof IronChestMenu menu && menu.container() == iron, "chest did not open");
			check(helper, iron.openCount() == 1, "viewer not counted: " + iron.openCount());
			player.closeContainer();
			check(helper, iron.openCount() == 0, "viewer still counted after closing: " + iron.openCount());
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** 8. an open copper chest refuses the copper upgrade. */
	@GameTest
	public void copperUpgradeRefusedWhileCopperChestOpen(GameTestHelper helper) {
		Block copper = vanillaBlock("copper_chest");
		helper.setBlock(CHEST, copper.defaultBlockState());
		ChestBlockEntity chest = helper.getBlockEntity(CHEST, ChestBlockEntity.class);
		chest.setItem(0, new ItemStack(Items.STONE, 3));
		Player viewer = helper.makeMockPlayer(GameType.SURVIVAL);
		chest.startOpen(viewer);
		check(helper, ChestBlockEntity.getOpenCount(helper.getLevel(), helper.absolutePos(CHEST)) == 1, "viewer not counted");

		Player player = playerHolding(helper, ChestUpgrade.COPPER_TO_IRON);
		InteractionResult result = use(helper, player, CHEST);

		check(helper, result == InteractionResult.PASS, "expected PASS, got " + result);
		helper.assertBlockPresent(copper, CHEST);
		check(helper, ItemStack.matches(chest.getItem(0), new ItemStack(Items.STONE, 3)), "content changed");
		check(helper, player.getMainHandItem().getCount() == 1, "upgrade item was consumed");
		chest.stopOpen(viewer);
		helper.succeed();
	}

	/** 9. shift-click moves chest → player filling from the end (hotbar slot 8 first), and player → chest from slot 0. */
	@GameTest
	public void quickMoveBothDirections(GameTestHelper helper) {
		helper.setBlock(CHEST, IronChests.block(ChestVariant.SILVER).defaultBlockState());
		IronChestBlockEntity silver = helper.getBlockEntity(CHEST, IronChestBlockEntity.class);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		IronChestMenu menu = IronChestMenu.server(ChestVariant.SILVER, 1, player.getInventory(), silver);
		int chestSlots = ChestVariant.SILVER.slots();
		check(helper, menu.slots.size() == chestSlots + 36, "slot count " + menu.slots.size());

		ItemStack stack = new ItemStack(Items.EMERALD, 12);
		silver.setItem(5, stack.copy());
		menu.quickMoveStack(player, 5);
		check(helper, silver.getItem(5).isEmpty(), "chest slot not emptied");
		// Menu order: chest slots, 27 inventory slots, then hotbar 0..8; filling from the end lands in hotbar 8.
		check(helper, ItemStack.matches(player.getInventory().getItem(8), stack), "hotbar 8 holds " + player.getInventory().getItem(8));

		int hotbar8 = chestSlots + 27 + 8;
		menu.quickMoveStack(player, hotbar8);
		check(helper, player.getInventory().getItem(8).isEmpty(), "hotbar slot not emptied");
		check(helper, ItemStack.matches(silver.getItem(0), stack), "chest slot 0 holds " + silver.getItem(0));
		menu.removed(player);
		helper.succeed();
	}

	/** 10. the crystal chest's top stacks follow its content: summed, most plentiful first, at most 8. */
	@GameTest
	public void crystalTopStacksFollowContent(GameTestHelper helper) {
		helper.setBlock(CHEST, IronChests.block(ChestVariant.CRYSTAL).defaultBlockState());
		IronChestBlockEntity crystal = helper.getBlockEntity(CHEST, IronChestBlockEntity.class);
		check(helper, crystal.topStacks().isEmpty(), "empty chest shows stacks");

		crystal.setItem(0, new ItemStack(Items.DIRT, 10));
		crystal.setItem(1, new ItemStack(Items.STONE, 30));
		crystal.setItem(50, new ItemStack(Items.DIRT, 25));
		List<ItemStack> top = crystal.topStacks();
		check(helper, top.size() == 2, "expected 2 kinds, got " + top);
		check(helper, top.get(0).is(Items.DIRT) && top.get(0).getCount() == 35, "first is " + top.get(0));
		check(helper, top.get(1).is(Items.STONE) && top.get(1).getCount() == 30, "second is " + top.get(1));

		Item[] kinds = {Items.SAND, Items.GRAVEL, Items.CLAY_BALL, Items.FLINT, Items.COAL, Items.BONE, Items.STICK, Items.STRING};
		for (int i = 0; i < kinds.length; i++) {
			crystal.setItem(10 + i, new ItemStack(kinds[i], 1));
		}
		check(helper, crystal.topStacks().size() == 8, "not cut at 8: " + crystal.topStacks().size());

		crystal.removeItem(0, 10);
		crystal.removeItem(50, 25);
		check(helper, crystal.topStacks().get(0).is(Items.STONE), "top did not follow removal: " + crystal.topStacks().get(0));
		check(helper, helper.getBlockEntity(CHEST, IronChestBlockEntity.class) == crystal, "block entity replaced");

		helper.setBlock(new BlockPos(5, 1, 5), IronChests.block(ChestVariant.IRON).defaultBlockState());
		IronChestBlockEntity iron = helper.getBlockEntity(new BlockPos(5, 1, 5), IronChestBlockEntity.class);
		iron.setItem(0, new ItemStack(Items.DIRT, 5));
		check(helper, iron.topStacks().isEmpty(), "a non-crystal chest keeps top stacks");
		helper.succeed();
	}

	private static Player playerHolding(GameTestHelper helper, ChestUpgrade upgrade) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(IronChests.upgradeItem(upgrade)));
		return player;
	}

	private static InteractionResult use(GameTestHelper helper, Player player, BlockPos relative) {
		BlockPos absolute = helper.absolutePos(relative);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
		return UseBlockCallback.EVENT.invoker().interact(player, helper.getLevel(), InteractionHand.MAIN_HAND, hit);
	}

	private static Block vanillaBlock(String path) {
		return BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(path));
	}

	/** A distinct stack per slot: the item cycles over a few kinds, the count is the slot + 1. */
	private static ItemStack numbered(int slot) {
		Item[] kinds = {Items.COBBLESTONE, Items.DIRT, Items.SAND, Items.OAK_LOG};
		return new ItemStack(kinds[slot % kinds.length], slot + 1);
	}

	private static int countNonEmpty(Container container) {
		int count = 0;
		for (int i = 0; i < container.getContainerSize(); i++) {
			if (!container.getItem(i).isEmpty()) {
				count++;
			}
		}
		return count;
	}

	private static List<ItemEntity> itemsAround(GameTestHelper helper, BlockPos relative) {
		return helper.getEntities(EntityTypes.ITEM, relative, AROUND);
	}

	private static int total(List<ItemEntity> drops, Item item) {
		return drops.stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
