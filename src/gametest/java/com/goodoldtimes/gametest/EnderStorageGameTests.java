package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;

import com.goodoldtimes.enderstorage.EnderChestBlockEntity;
import com.goodoldtimes.enderstorage.EnderChestDyeRecipe;
import com.goodoldtimes.enderstorage.EnderFrequency;
import com.goodoldtimes.enderstorage.EnderInventory;
import com.goodoldtimes.enderstorage.EnderOpenPayload;
import com.goodoldtimes.enderstorage.EnderStorage;
import com.goodoldtimes.enderstorage.EnderStorageState;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * In-world checks of EnderStorage ({@code docs/modpack/enderstorage.md}). The saved data persists
 * between runs and tests run together: each test uses its own frequency and clears it first.
 */
public class EnderStorageGameTests {
	private static final int SHARED = 0x101;
	private static final int CODEC = 0x102;
	private static final int CODEC_MASKED = 0x103;
	private static final int EDGES = 0x104;
	private static final int PLACED = 0x123;
	private static final int BROKEN = 0x106;
	private static final int OPENED = 0x107;
	private static final int LIDS = 0x108;
	private static final int UNBREAKABLE = 0x109;
	private static final int BESIDE = 0x10A;
	private static final int HOPPER = 0x10B;
	private static final int PIPE = 0x10C;
	private static final int SCATTER = 0x10D;
	private static final int CLEARED = 0x10E;
	private static final int DIRTY = 0x10F;
	private static final int POUCH_TAKES = 0x201;
	private static final int POUCH_OPENS = 0x202;
	private static final int BROADCAST = 0x203;
	private static final int LEAVING = 0x204;
	/** Block-local x of the centre of button 0 on a chest facing south with the lid closed. */
	private static final double BUTTON_0_X = 0.3125;
	private static final BlockPos CHEST = new BlockPos(2, 2, 2);

	/** Two lookups of one frequency give the same inventory; another frequency gives another one. */
	@GameTest
	public void enderInventoryIsSharedByFrequency(GameTestHelper helper) {
		EnderStorageState state = EnderStorageState.get(helper.getLevel().getServer());
		EnderInventory inventory = cleared(helper, SHARED);
		check(helper, state.inventory(SHARED) == inventory, "a second inventory for one frequency");
		check(helper, state.inventory(SHARED + 4096) == inventory, "frequency not masked to 12 bits");
		check(helper, state.inventory(SHARED + 1) != inventory, "two frequencies share an inventory");
		check(helper, inventory.getContainerSize() == 27 && inventory.getMaxStackSize() == 64,
				"size " + inventory.getContainerSize() + ", stack " + inventory.getMaxStackSize());
		helper.succeed();
	}

	/**
	 * The store goes through its codec unchanged: same stacks in the same slots; a saved slot 40 is
	 * dropped, a frequency above 4095 is masked and an empty inventory is not written.
	 */
	@GameTest
	public void enderStorageSurvivesTheCodec(GameTestHelper helper) {
		RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, helper.getLevel().registryAccess());
		EnderStorageState state = new EnderStorageState();
		state.inventory(CODEC).setItem(0, new ItemStack(Items.COBBLESTONE, 5));
		state.inventory(CODEC).setItem(26, new ItemStack(Items.DIAMOND, 3));
		state.inventory(CODEC_MASKED).setItem(4, new ItemStack(Items.STICK, 7));
		state.inventory(0x105);
		CompoundTag saved = (CompoundTag) EnderStorageState.CODEC.encodeStart(ops, state).getOrThrow();
		ListTag inventories = saved.getListOrEmpty("inventories");
		check(helper, inventories.size() == 2, "saved inventories " + saved);

		for (int i = 0; i < inventories.size(); i++) {
			CompoundTag entry = inventories.getCompoundOrEmpty(i);
			if (entry.getIntOr("frequency", -1) == CODEC) {
				CompoundTag outside = new CompoundTag();
				outside.putInt("slot", 40);
				outside.put("item", ItemStack.CODEC.encodeStart(ops, new ItemStack(Items.GOLD_INGOT)).getOrThrow());
				entry.getListOrEmpty("items").add(outside);
			} else {
				entry.putInt("frequency", CODEC_MASKED + 4096);
			}
		}

		EnderStorageState back = EnderStorageState.CODEC.parse(ops, saved).getOrThrow();
		EnderInventory inventory = back.inventory(CODEC);
		check(helper, inventory.getItem(0).is(Items.COBBLESTONE) && inventory.getItem(0).getCount() == 5, "slot 0 " + inventory.getItem(0));
		check(helper, inventory.getItem(26).is(Items.DIAMOND) && inventory.getItem(26).getCount() == 3, "slot 26 " + inventory.getItem(26));
		check(helper, filled(inventory) == 2, "slots filled " + filled(inventory) + ": the slot 40 entry was not dropped");
		EnderInventory masked = back.inventory(CODEC_MASKED);
		check(helper, masked.getItem(4).is(Items.STICK) && masked.getItem(4).getCount() == 7, "masked frequency slot 4 " + masked.getItem(4));
		helper.succeed();
	}

	/** Two menus opening and two closing tell the open listener twice: open, then closed. */
	@GameTest
	public void openCountNotifiesOnlyOnTheEdges(GameTestHelper helper) {
		BiConsumer<Integer, Boolean> previous = EnderStorageState.openListener();
		List<Boolean> calls = new ArrayList<>();
		EnderStorageState.setOpenListener((frequency, open) -> {
			if (frequency == EDGES) {
				calls.add(open);
			}
			if (previous != null) {
				previous.accept(frequency, open);
			}
		});
		try {
			EnderInventory inventory = cleared(helper, EDGES);
			Player first = helper.makeMockPlayer(GameType.SURVIVAL);
			Player second = helper.makeMockPlayer(GameType.SURVIVAL);
			inventory.startOpen(first);
			inventory.startOpen(second);
			check(helper, inventory.openCount() == 2, "open count " + inventory.openCount());
			inventory.stopOpen(first);
			inventory.stopOpen(second);
			inventory.stopOpen(second);
			check(helper, inventory.openCount() == 0, "open count after closing " + inventory.openCount());
			check(helper, calls.equals(List.of(true, false)), "listener calls " + calls);
		} finally {
			EnderStorageState.setOpenListener(previous);
		}
		helper.succeed();
	}

	/** An ender chest item with frequency 0x123 placed by a player's right-click gives a chest on 0x123. */
	@GameTest
	public void placedChestTakesTheItemsFrequency(GameTestHelper helper) {
		helper.setBlock(CHEST.below(), Blocks.STONE);
		ServerPlayer player = survivalPlayer(helper);
		try {
			ItemStack stack = new ItemStack(EnderStorage.ENDER_CHEST_ITEM);
			stack.set(EnderStorage.FREQUENCY, PLACED);
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			player.snapTo(helper.absoluteVec(new Vec3(5.5, 2.0, 5.5)));
			rightClick(helper, player, stack, CHEST.below(), Direction.UP);
			helper.assertBlockPresent(EnderStorage.ENDER_CHEST, CHEST);
			EnderChestBlockEntity chest = helper.getBlockEntity(CHEST, EnderChestBlockEntity.class);
			check(helper, chest.frequency() == PLACED, "frequency " + Integer.toHexString(chest.frequency()));
		} finally {
			remove(helper, player);
		}
		helper.succeed();
	}

	/**
	 * A chest broken with a pickaxe drops one chest item carrying its frequency and nothing else;
	 * the stack in the frequency stays there.
	 */
	@GameTest
	public void brokenChestDropsItsFrequencyAndKeepsTheContents(GameTestHelper helper) {
		EnderInventory inventory = cleared(helper, BROKEN);
		inventory.setItem(3, new ItemStack(Items.DIAMOND, 4));
		chest(helper, CHEST, BROKEN);
		ServerPlayer player = survivalPlayer(helper);
		try {
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
			player.gameMode.destroyBlock(helper.absolutePos(CHEST));
		} finally {
			remove(helper, player);
		}
		helper.assertBlockPresent(Blocks.AIR, CHEST);
		List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM, CHEST, 3.0);
		check(helper, drops.size() == 1, "item entities " + drops);
		ItemStack drop = drops.get(0).getItem();
		check(helper, drop.is(EnderStorage.ENDER_CHEST_ITEM) && drop.getCount() == 1, "drop " + drop);
		Integer frequency = drop.get(EnderStorage.FREQUENCY);
		check(helper, frequency != null && frequency == BROKEN, "dropped frequency " + frequency);
		check(helper, inventory.getItem(3).is(Items.DIAMOND) && inventory.getItem(3).getCount() == 4, "contents " + inventory.getItem(3));
		drops.forEach(ItemEntity::discard);
		helper.succeed();
	}

	/** A right-click without an item opens a three-row chest menu on the frequency's inventory. */
	@GameTest
	public void chestOpensTheFrequencyInventory(GameTestHelper helper) {
		EnderInventory inventory = cleared(helper, OPENED);
		chest(helper, CHEST, OPENED);
		ServerPlayer player = survivalPlayer(helper);
		try {
			BlockPos absolute = helper.absolutePos(CHEST);
			InteractionResult result = helper.getLevel().getBlockState(absolute).useWithoutItem(helper.getLevel(), player,
					new BlockHitResult(Vec3.atCenterOf(absolute), Direction.NORTH, absolute, false));
			check(helper, result.consumesAction(), "result " + result);
			check(helper, player.containerMenu instanceof ChestMenu menu && menu.getContainer() == inventory,
					"menu " + player.containerMenu);
			player.closeContainer();
		} finally {
			remove(helper, player);
		}
		helper.succeed();
	}

	/** Opening the frequency opens the lids of both its chests in 10 ticks; closing it closes both. */
	@GameTest(maxTicks = 40)
	public void everyChestOfTheFrequencyOpens(GameTestHelper helper) {
		EnderInventory inventory = cleared(helper, LIDS);
		EnderChestBlockEntity first = chest(helper, CHEST, LIDS);
		EnderChestBlockEntity second = chest(helper, CHEST.east(3), LIDS);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		inventory.startOpen(player);
		helper.startSequence()
				.thenExecuteAfter(12, () -> {
					check(helper, first.lidAngle() == 1.0F && second.lidAngle() == 1.0F,
							"open lids " + first.lidAngle() + ", " + second.lidAngle());
					inventory.stopOpen(player);
				})
				.thenExecuteAfter(12, () -> check(helper, first.lidAngle() == 0.0F && second.lidAngle() == 0.0F,
						"closed lids " + first.lidAngle() + ", " + second.lidAngle()))
				.thenSucceed();
	}

	/** With a diamond pickaxe the chest makes no breaking progress while its lid is open, and some when closed. */
	@GameTest(maxTicks = 40)
	public void openChestCannotBeBroken(GameTestHelper helper) {
		EnderInventory inventory = cleared(helper, UNBREAKABLE);
		chest(helper, CHEST, UNBREAKABLE);
		Player opener = helper.makeMockPlayer(GameType.SURVIVAL);
		Player miner = helper.makeMockPlayer(GameType.SURVIVAL);
		miner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
		BlockPos absolute = helper.absolutePos(CHEST);
		inventory.startOpen(opener);
		helper.startSequence()
				.thenExecuteAfter(12, () -> {
					float progress = helper.getLevel().getBlockState(absolute).getDestroyProgress(miner, helper.getLevel(), absolute);
					check(helper, progress == 0.0F, "progress while open " + progress);
					inventory.stopOpen(opener);
				})
				.thenExecuteAfter(12, () -> {
					float progress = helper.getLevel().getBlockState(absolute).getDestroyProgress(miner, helper.getLevel(), absolute);
					check(helper, progress > 0.0F, "progress when closed " + progress);
				})
				.thenSucceed();
	}

	/** Red dye on button 0 of a white chest makes it red, white, white and uses one dye. */
	@GameTest
	public void dyeOnAButtonRecoloursIt(GameTestHelper helper) {
		EnderChestBlockEntity chest = chest(helper, CHEST, EnderFrequency.of(0, 0, 0));
		ServerPlayer player = survivalPlayer(helper);
		try {
			ItemStack dye = new ItemStack(Items.DYE.red(), 3);
			InteractionResult result = clickTopFrom(helper, player, dye, BUTTON_0_X);
			check(helper, result.consumesAction(), "result " + result);
			check(helper, chest.frequency() == EnderFrequency.of(14, 0, 0), "frequency " + Integer.toHexString(chest.frequency()));
			check(helper, dye.getCount() == 2, "dyes left " + dye.getCount());
		} finally {
			remove(helper, player);
		}
		helper.succeed();
	}

	/** White dye on a white button: the frequency, the dye and the screen stay as they were. */
	@GameTest
	public void sameColourDoesNothing(GameTestHelper helper) {
		EnderChestBlockEntity chest = chest(helper, CHEST, EnderFrequency.of(0, 0, 0));
		ServerPlayer player = survivalPlayer(helper);
		try {
			ItemStack dye = new ItemStack(Items.DYE.white(), 3);
			clickTopFrom(helper, player, dye, BUTTON_0_X);
			check(helper, chest.frequency() == 0, "frequency " + Integer.toHexString(chest.frequency()));
			check(helper, dye.getCount() == 3, "dyes left " + dye.getCount());
			check(helper, player.containerMenu == player.inventoryMenu, "a menu opened: " + player.containerMenu);
		} finally {
			remove(helper, player);
		}
		helper.succeed();
	}

	/** A dye aimed at the lid beside the buttons opens the chest and is not used. */
	@GameTest
	public void dyeBesideTheButtonsOpensTheChest(GameTestHelper helper) {
		EnderInventory inventory = cleared(helper, BESIDE);
		EnderChestBlockEntity chest = chest(helper, CHEST, BESIDE);
		ServerPlayer player = survivalPlayer(helper);
		try {
			ItemStack dye = new ItemStack(Items.DYE.red(), 3);
			clickTopFrom(helper, player, dye, 0.9);
			check(helper, chest.frequency() == BESIDE, "frequency " + Integer.toHexString(chest.frequency()));
			check(helper, dye.getCount() == 3, "dyes left " + dye.getCount());
			check(helper, player.containerMenu instanceof ChestMenu menu && menu.getContainer() == inventory, "menu " + player.containerMenu);
			player.closeContainer();
		} finally {
			remove(helper, player);
		}
		helper.succeed();
	}

	/**
	 * The server's handling of a right-click with {@code stack} on the top face of the chest at
	 * {@link #CHEST}, by a player looking straight down at block-local {@code (x, 0.5)}.
	 */
	private static InteractionResult clickTopFrom(GameTestHelper helper, ServerPlayer player, ItemStack stack, double x) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos absolute = helper.absolutePos(CHEST);
		player.snapTo(absolute.getX() + x, absolute.getY() + 1.0, absolute.getZ() + 0.5, 0.0F, 90.0F);
		Vec3 hit = new Vec3(absolute.getX() + x, absolute.getY() + 1.0, absolute.getZ() + 0.5);
		return player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
				new BlockHitResult(hit, Direction.UP, absolute, false));
	}

	/** A hopper above a chest pushes its item into the frequency's inventory. */
	@GameTest
	public void hopperFeedsTheFrequency(GameTestHelper helper) {
		EnderInventory inventory = cleared(helper, HOPPER);
		chest(helper, CHEST, HOPPER);
		helper.setBlock(CHEST.above(), Blocks.HOPPER);
		helper.getBlockEntity(CHEST.above(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.FLINT));
		helper.succeedWhen(() -> check(helper, count(inventory, Items.FLINT) == 1, "flint in the frequency " + count(inventory, Items.FLINT)));
	}

	/** The transfer API finds the chest; 5 cobblestone put in through it show up in another chest of the frequency. */
	@GameTest
	public void itemStorageReachesTheFrequency(GameTestHelper helper) {
		EnderInventory inventory = cleared(helper, PIPE);
		chest(helper, CHEST, PIPE);
		EnderChestBlockEntity other = chest(helper, CHEST.east(3), PIPE);
		Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(CHEST), Direction.UP);
		check(helper, storage != null, "no item storage on the chest");
		long inserted;
		try (Transaction transaction = Transaction.openOuter()) {
			inserted = storage.insert(ItemVariant.of(Items.COBBLESTONE), 5, transaction);
			transaction.commit();
		}
		check(helper, inserted == 5, "inserted " + inserted);
		check(helper, count(other, Items.COBBLESTONE) == 5, "cobblestone seen by the other chest " + count(other, Items.COBBLESTONE));
		check(helper, count(inventory, Items.COBBLESTONE) == 5, "cobblestone in the frequency " + count(inventory, Items.COBBLESTONE));
		helper.succeed();
	}

	/** Removing a chest whose frequency holds items leaves no item entity: the contents stay with the frequency. */
	@GameTest
	public void brokenContainerChestScattersNothing(GameTestHelper helper) {
		EnderInventory inventory = cleared(helper, SCATTER);
		inventory.setItem(0, new ItemStack(Items.IRON_INGOT, 9));
		chest(helper, CHEST, SCATTER);
		helper.getLevel().destroyBlock(helper.absolutePos(CHEST), false);
		helper.assertBlockPresent(Blocks.AIR, CHEST);
		List<ItemEntity> items = helper.getEntities(EntityTypes.ITEM, CHEST, 3.0);
		check(helper, items.isEmpty(), "item entities " + items);
		check(helper, count(inventory, Items.IRON_INGOT) == 9, "iron left in the frequency " + count(inventory, Items.IRON_INGOT));
		helper.succeed();
	}

	/**
	 * Clearing the chest ({@link Clearable#clearContent}), recolouring it and replacing the block
	 * leave the frequency's contents alone.
	 */
	@GameTest
	public void clearingTheChestKeepsTheFrequency(GameTestHelper helper) {
		EnderInventory inventory = cleared(helper, CLEARED);
		inventory.setItem(0, new ItemStack(Items.GOLD_INGOT, 6));
		EnderChestBlockEntity chest = chest(helper, CHEST, CLEARED);
		Clearable clearable = chest;
		clearable.clearContent();
		check(helper, count(inventory, Items.GOLD_INGOT) == 6, "gold left after the clear " + count(inventory, Items.GOLD_INGOT));
		chest.setFrequency(CLEARED + 1);
		chest.setFrequency(CLEARED);
		check(helper, count(inventory, Items.GOLD_INGOT) == 6, "gold left after recolouring " + count(inventory, Items.GOLD_INGOT));
		check(helper, count(chest, Items.GOLD_INGOT) == 6, "gold seen through the chest " + count(chest, Items.GOLD_INGOT));
		helper.setBlock(CHEST, Blocks.STONE);
		check(helper, count(inventory, Items.GOLD_INGOT) == 6, "gold left after replacing the chest " + count(inventory, Items.GOLD_INGOT));
		check(helper, helper.getEntities(EntityTypes.ITEM, CHEST, 3.0).isEmpty(), "replacing the chest dropped items");
		helper.succeed();
	}

	/** A new frequency on a chest does not mark the shared store dirty; an item put in through the chest does. */
	@GameTest
	public void onlyContentChangesDirtyTheStore(GameTestHelper helper) {
		cleared(helper, DIRTY);
		EnderStorageState state = EnderStorageState.get(helper.getLevel().getServer());
		EnderChestBlockEntity chest = chest(helper, CHEST, DIRTY);
		state.setDirty(false);
		chest.setFrequency(DIRTY + 1);
		chest.setFrequency(DIRTY);
		check(helper, !state.isDirty(), "recolouring the chest marked the store dirty");
		chest.setItem(0, new ItemStack(Items.APPLE));
		check(helper, state.isDirty(), "an item put in through the chest left the store clean");
		chest.removeItemNoUpdate(0);
		helper.succeed();
	}

	/**
	 * A pouch used on a chest takes the chest's frequency, standing (the chest's own branch) and
	 * sneaking (the pouch's {@code useOn}); no screen opens either way.
	 */
	@GameTest
	public void pouchTakesTheChestsFrequency(GameTestHelper helper) {
		chest(helper, CHEST, POUCH_TAKES);
		ServerPlayer player = survivalPlayer(helper);
		try {
			for (boolean sneaking : new boolean[] {false, true}) {
				ItemStack pouch = new ItemStack(EnderStorage.ENDER_POUCH);
				player.setItemInHand(InteractionHand.MAIN_HAND, pouch);
				player.setShiftKeyDown(sneaking);
				InteractionResult result = rightClick(helper, player, pouch, CHEST, Direction.UP);
				Integer frequency = pouch.get(EnderStorage.FREQUENCY);
				check(helper, result.consumesAction(), "sneaking " + sneaking + ": result " + result);
				check(helper, frequency != null && frequency == POUCH_TAKES, "sneaking " + sneaking + ": pouch frequency " + frequency);
				check(helper, player.containerMenu == player.inventoryMenu, "sneaking " + sneaking + ": a menu opened: " + player.containerMenu);
			}
		} finally {
			remove(helper, player);
		}
		helper.succeed();
	}

	/** A pouch used in the air opens a three-row chest menu over its frequency's inventory. */
	@GameTest
	public void pouchOpensItsFrequency(GameTestHelper helper) {
		EnderInventory inventory = cleared(helper, POUCH_OPENS);
		ServerPlayer player = survivalPlayer(helper);
		try {
			ItemStack pouch = pouch(POUCH_OPENS);
			player.setItemInHand(InteractionHand.MAIN_HAND, pouch);
			InteractionResult result = player.gameMode.useItem(player, helper.getLevel(), pouch, InteractionHand.MAIN_HAND);
			check(helper, result.consumesAction(), "result " + result);
			check(helper, player.containerMenu instanceof ChestMenu menu && menu.getContainer() == inventory, "menu " + player.containerMenu);
			player.closeContainer();
		} finally {
			remove(helper, player);
		}
		helper.succeed();
	}

	/**
	 * Two players open one frequency through their pouches and close it, the second inside the
	 * first: one {@code open} message when the first opens and one {@code closed} when the last closes.
	 */
	@GameTest
	public void openingBroadcastsOnceAndClosingOnce(GameTestHelper helper) {
		EnderInventory inventory = cleared(helper, BROADCAST);
		EnderOpenPayload.SENT.removeIf(payload -> payload.frequency() == BROADCAST);
		ServerPlayer first = survivalPlayer(helper);
		ServerPlayer second = survivalPlayer(helper);
		try {
			openPouch(helper, first, BROADCAST);
			openPouch(helper, second, BROADCAST);
			check(helper, inventory.openCount() == 2, "open count " + inventory.openCount());
			second.closeContainer();
			first.closeContainer();
			List<EnderOpenPayload> sent = sent(BROADCAST);
			check(helper, sent.equals(List.of(new EnderOpenPayload(BROADCAST, true), new EnderOpenPayload(BROADCAST, false))), "sent " + sent);
		} finally {
			remove(helper, first);
			remove(helper, second);
		}
		helper.succeed();
	}

	/** A player who leaves with the frequency open closes it: the open count goes back to 0. */
	@GameTest
	public void leavingPlayerReleasesTheFrequency(GameTestHelper helper) {
		EnderInventory inventory = cleared(helper, LEAVING);
		ServerPlayer player = survivalPlayer(helper);
		try {
			openPouch(helper, player, LEAVING);
			check(helper, inventory.openCount() == 1, "open count " + inventory.openCount());
		} finally {
			remove(helper, player);
		}
		check(helper, inventory.openCount() == 0, "open count after leaving " + inventory.openCount());
		helper.succeed();
	}

	/**
	 * A white chest in the top row over red, green and blue dyes gives one chest coloured red, green,
	 * blue; the game hands the recipe a grid trimmed to 3 × 2.
	 */
	@GameTest
	public void threeDyesRecolourAChest(GameTestHelper helper) {
		CraftingInput input = grid(new ItemStack(EnderStorage.ENDER_CHEST_ITEM), Items.DYE.red(), Items.DYE.green(), Items.DYE.blue());
		check(helper, input.width() == 3 && input.height() == 2, "grid not trimmed: " + input.width() + " × " + input.height());
		checkRecoloured(helper, input, EnderFrequency.of(14, 13, 11));
		helper.succeed();
	}

	/** The same with the chest in the middle row and the dyes in the bottom one: the original's second place. */
	@GameTest
	public void dyesRecolourAChestInTheMiddleRow(GameTestHelper helper) {
		CraftingInput input = grid(1, new ItemStack(EnderStorage.ENDER_CHEST_ITEM), Items.DYE.yellow(), Items.DYE.black(), Items.DYE.white());
		checkRecoloured(helper, input, EnderFrequency.of(4, 15, 0));
		helper.succeed();
	}

	/**
	 * Cells outside the chest and its dye row are not looked at: a stick in the top corner, with the
	 * chest in the middle row, still recolours (the grid is then 3 × 3).
	 */
	@GameTest
	public void anExtraItemDoesNotPreventTheRecolouring(GameTestHelper helper) {
		List<ItemStack> cells = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
		cells.set(0, new ItemStack(Items.STICK));
		cells.set(4, new ItemStack(EnderStorage.ENDER_CHEST_ITEM));
		cells.set(6, new ItemStack(Items.DYE.red()));
		cells.set(7, new ItemStack(Items.DYE.red()));
		cells.set(8, new ItemStack(Items.DYE.red()));
		CraftingInput input = trimmed(cells);
		check(helper, input.width() == 3 && input.height() == 3, "grid " + input.width() + " × " + input.height());
		checkRecoloured(helper, input, EnderFrequency.of(14, 14, 14));
		helper.succeed();
	}

	/** A chest in the bottom row, with its dyes above it, is no recolouring. */
	@GameTest
	public void dyesAboveTheChestDoNotMatch(GameTestHelper helper) {
		List<ItemStack> cells = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
		cells.set(3, new ItemStack(Items.DYE.red()));
		cells.set(4, new ItemStack(Items.DYE.red()));
		cells.set(5, new ItemStack(Items.DYE.red()));
		cells.set(7, new ItemStack(EnderStorage.ENDER_CHEST_ITEM));
		CraftingInput input = trimmed(cells);
		check(helper, !EnderChestDyeRecipe.INSTANCE.matches(input, helper.getLevel()), "the recipe matches " + input.items());
		helper.succeed();
	}

	/** A chest over two dyes and an empty cell is no recolouring. */
	@GameTest
	public void twoDyesDoNotMatch(GameTestHelper helper) {
		CraftingInput input = grid(new ItemStack(EnderStorage.ENDER_CHEST_ITEM), Items.DYE.red(), Items.DYE.green(), Items.AIR);
		check(helper, !EnderChestDyeRecipe.INSTANCE.matches(input, helper.getLevel()), "the recipe matches " + input.items());
		helper.succeed();
	}

	/** A pouch over three dyes is not recoloured: only the chest is. */
	@GameTest
	public void aPouchIsNotRecoloured(GameTestHelper helper) {
		CraftingInput input = grid(new ItemStack(EnderStorage.ENDER_POUCH), Items.DYE.red(), Items.DYE.green(), Items.DYE.blue());
		check(helper, !EnderChestDyeRecipe.INSTANCE.matches(input, helper.getLevel()), "the recipe matches " + input.items());
		helper.succeed();
	}

	/** {@link #grid(int, ItemStack, Item, Item, Item)} with the chest in the top row. */
	private static CraftingInput grid(ItemStack chest, Item left, Item middle, Item right) {
		return grid(0, chest, left, middle, right);
	}

	/**
	 * A 3 × 3 crafting grid with {@code chest} in the middle cell of row {@code row} and three items
	 * in the row below, handed over as the crafting menu hands it: trimmed to the occupied
	 * rectangle ({@link CraftingInput#ofPositioned}).
	 */
	private static CraftingInput grid(int row, ItemStack chest, Item left, Item middle, Item right) {
		List<ItemStack> cells = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
		cells.set(row * 3 + 1, chest);
		cells.set(row * 3 + 3, new ItemStack(left));
		cells.set(row * 3 + 4, new ItemStack(middle));
		cells.set(row * 3 + 5, new ItemStack(right));
		return trimmed(cells);
	}

	/** The 3 × 3 {@code cells} (row after row) trimmed as the crafting menu trims them. */
	private static CraftingInput trimmed(List<ItemStack> cells) {
		return CraftingInput.ofPositioned(3, 3, cells).input();
	}

	/** The recipe matches {@code input} and makes one chest on {@code frequency}. */
	private static void checkRecoloured(GameTestHelper helper, CraftingInput input, int frequency) {
		check(helper, EnderChestDyeRecipe.INSTANCE.matches(input, helper.getLevel()), "the recipe does not match " + input.items());
		ItemStack result = EnderChestDyeRecipe.INSTANCE.assemble(input);
		Integer made = result.get(EnderStorage.FREQUENCY);
		check(helper, result.is(EnderStorage.ENDER_CHEST_ITEM) && result.getCount() == 1, "result " + result);
		check(helper, made != null && made == frequency, "frequency " + made);
	}

	/** {@code player} uses a pouch on {@code frequency} in the air, which opens that frequency. */
	private static void openPouch(GameTestHelper helper, ServerPlayer player, int frequency) {
		ItemStack pouch = pouch(frequency);
		player.setItemInHand(InteractionHand.MAIN_HAND, pouch);
		player.gameMode.useItem(player, helper.getLevel(), pouch, InteractionHand.MAIN_HAND);
	}

	/** The messages broadcast for {@code frequency}, in order. */
	private static List<EnderOpenPayload> sent(int frequency) {
		synchronized (EnderOpenPayload.SENT) {
			return EnderOpenPayload.SENT.stream().filter(payload -> payload.frequency() == frequency).toList();
		}
	}

	/** A pouch on {@code frequency}. */
	private static ItemStack pouch(int frequency) {
		ItemStack pouch = new ItemStack(EnderStorage.ENDER_POUCH);
		pouch.set(EnderStorage.FREQUENCY, frequency);
		return pouch;
	}

	private static int count(Container container, Item item) {
		int count = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot);
			if (stack.is(item)) {
				count += stack.getCount();
			}
		}
		return count;
	}

	/** An ender chest at {@code pos} on {@code frequency}. */
	private static EnderChestBlockEntity chest(GameTestHelper helper, BlockPos pos, int frequency) {
		helper.setBlock(pos, EnderStorage.ENDER_CHEST);
		EnderChestBlockEntity chest = helper.getBlockEntity(pos, EnderChestBlockEntity.class);
		chest.setFrequency(frequency);
		return chest;
	}

	private static ServerPlayer survivalPlayer(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
		return player;
	}

	private static void remove(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}

	/** The server's handling of a right-click of {@code player} on the centre of face {@code face} of {@code pos}. */
	private static InteractionResult rightClick(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos, Direction face) {
		BlockPos absolute = helper.absolutePos(pos);
		Vec3 hit = Vec3.atCenterOf(absolute).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
		return player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, absolute, false));
	}

	/** The world's inventory of {@code frequency}, emptied. */
	private static EnderInventory cleared(GameTestHelper helper, int frequency) {
		EnderInventory inventory = EnderStorageState.get(helper.getLevel().getServer()).inventory(frequency);
		inventory.clearContent();
		return inventory;
	}

	private static int filled(EnderInventory inventory) {
		int filled = 0;
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (!inventory.getItem(slot).isEmpty()) {
				filled++;
			}
		}
		return filled;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
