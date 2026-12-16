package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.TravelingItem;
import com.goodoldtimes.forestry.ForestryWorkshop;
import com.goodoldtimes.forestry.MoistenerBlockEntity;
import com.goodoldtimes.logisticspipes.GhostContainer;
import com.goodoldtimes.logisticspipes.GhostMenu;
import com.goodoldtimes.logisticspipes.Inventories;
import com.goodoldtimes.logisticspipes.ItemKey;
import com.goodoldtimes.logisticspipes.LiquidSupplierLogic;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsItems;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.logic.ModuleKind;
import com.goodoldtimes.logisticspipes.request.ProviderRule;

import io.netty.buffer.Unpooled;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.HashedStack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.RemoteSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/** In-world checks of Logistics Pipes: the pipe kit and its saved data. */
public class LogisticsKitGameTests {
	/** Nine kinds, nine items, each under the id of its kind; the lookup works both ways and a plain item has no kind. */
	@GameTest
	public void everyModuleKindHasItsItem(GameTestHelper helper) {
		Set<Item> items = new HashSet<>();
		for (ModuleKind kind : ModuleKind.values()) {
			Item item = LogisticsItems.module(kind);
			items.add(item);
			check(helper, BuiltInRegistries.ITEM.getKey(item).equals(GoodOldTimes.id(kind.id())), kind + " is " + item);
			check(helper, LogisticsItems.moduleKind(item) == kind, item + " is of kind " + LogisticsItems.moduleKind(item));
		}
		check(helper, items.size() == 9, items.size() + " module items");
		check(helper, LogisticsItems.moduleKind(Items.STONE) == null, "stone is a module");
		check(helper, LogisticsItems.moduleKind(LogisticsItems.REMOTE_ORDERER) == null, "the remote orderer is a module");
		helper.succeed();
	}

	/** Two pickaxes with different wear, and an unworn one, have equal keys; another tool does not. */
	@GameTest
	public void wornToolsShareAKey(GameTestHelper helper) {
		ItemStack worn = worn(Items.IRON_PICKAXE, 17);
		ItemKey key = ItemKey.of(worn);
		for (ItemStack other : List.of(new ItemStack(Items.IRON_PICKAXE), worn(Items.IRON_PICKAXE, 200))) {
			check(helper, key.equals(ItemKey.of(other)) && key.hashCode() == ItemKey.of(other).hashCode(), "wear makes another key: " + other);
			check(helper, key.matches(other), "the key does not match " + other);
			check(helper, ItemKey.ORDER.compare(key, ItemKey.of(other)) == 0, "wear counts in the order");
		}
		check(helper, !key.equals(ItemKey.of(new ItemStack(Items.IRON_AXE))), "an axe is a pickaxe");
		check(helper, !key.matches(ItemStack.EMPTY), "an empty stack matches");
		check(helper, ItemKey.of(ItemStack.EMPTY) == null, "an empty stack has a key");
		check(helper, worn.getDamageValue() == 17, "the stack lost its wear");
		helper.succeed();
	}

	/** An enchanted pickaxe is another item than a plain one, worn or not, and so is another level of the enchantment. */
	@GameTest
	public void enchantedAndPlainToolsDiffer(GameTestHelper helper) {
		ItemKey plain = ItemKey.of(new ItemStack(Items.IRON_PICKAXE));
		ItemKey one = ItemKey.of(enchanted(helper, 1));
		ItemKey two = ItemKey.of(enchanted(helper, 2));
		check(helper, !plain.equals(one) && !plain.matches(enchanted(helper, 1)), "enchanted equals plain");
		check(helper, !one.equals(two), "level 1 equals level 2");
		ItemStack wornToo = enchanted(helper, 1);
		wornToo.setDamageValue(30);
		check(helper, one.equals(ItemKey.of(wornToo)) && one.matches(wornToo), "wear makes another enchanted key");
		checkOrdered(helper, plain, one);
		checkOrdered(helper, one, two);
		helper.succeed();
	}

	/** Water, healing and poison bottles are three items, also for the order. */
	@GameTest
	public void potionsOfDifferentKindsDiffer(GameTestHelper helper) {
		ItemKey water = ItemKey.of(PotionContents.createItemStack(Items.POTION, Potions.WATER));
		ItemKey healing = ItemKey.of(PotionContents.createItemStack(Items.POTION, Potions.HEALING));
		ItemKey poison = ItemKey.of(PotionContents.createItemStack(Items.POTION, Potions.POISON));
		check(helper, new HashSet<>(List.of(water, healing, poison)).size() == 3, "two potions share a key");
		check(helper, healing.equals(ItemKey.of(PotionContents.createItemStack(Items.POTION, Potions.HEALING))), "healing differs from healing");
		checkOrdered(helper, water, healing);
		checkOrdered(helper, healing, poison);
		checkOrdered(helper, water, poison);
		helper.succeed();
	}

	/** From a worn, named pickaxe: a new unworn one with the same name, in the count asked. */
	@GameTest
	public void keyGivesBackAnUndamagedStack(GameTestHelper helper) {
		ItemStack worn = worn(Items.IRON_PICKAXE, 40);
		worn.set(DataComponents.CUSTOM_NAME, Component.literal("Old"));
		ItemKey key = ItemKey.of(worn);
		ItemStack back = key.stack(3);
		check(helper, back.is(Items.IRON_PICKAXE) && back.getCount() == 3 && back.getDamageValue() == 0, "the key gives " + back);
		check(helper, back.getHoverName().getString().equals("Old"), "the name is gone");
		back.setCount(1);
		check(helper, key.stack(3).getCount() == 3, "the key hands out one shared stack");
		check(helper, key.item() == Items.IRON_PICKAXE, "the item is " + key.item());
		helper.succeed();
	}

	/** Namespace before path: the mod's items come before the game's, each group by path. */
	@GameTest
	public void orderFollowsTheRegistryId(GameTestHelper helper) {
		List<Item> expected = List.of(LogisticsItems.module(ModuleKind.BLANK), LogisticsItems.REMOTE_ORDERER, Items.APPLE, Items.STONE,
				Items.STONE_AXE);
		List<ItemKey> keys = new ArrayList<>(expected.reversed().stream().map(item -> ItemKey.of(new ItemStack(item))).toList());
		keys.sort(ItemKey.ORDER);
		check(helper, keys.stream().map(ItemKey::item).toList().equals(expected), "sorted as " + keys);
		helper.succeed();
	}

	/** A potion and an enchanted, worn pickaxe, saved and sent: the same keys come back. */
	@GameTest
	public void keySurvivesItsCodec(GameTestHelper helper) {
		RegistryAccess registries = helper.getLevel().registryAccess();
		ItemStack pickaxe = enchanted(helper, 2);
		pickaxe.setDamageValue(12);
		for (ItemStack stack : List.of(PotionContents.createItemStack(Items.POTION, Potions.HEALING), pickaxe)) {
			ItemKey key = ItemKey.of(stack);
			var ops = registries.createSerializationContext(NbtOps.INSTANCE);
			ItemKey saved = ItemKey.CODEC.parse(ops, ItemKey.CODEC.encodeStart(ops, key).getOrThrow()).getOrThrow();
			check(helper, saved.equals(key), "saved " + key + ", loaded " + saved);
			RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
			ItemKey.STREAM_CODEC.encode(buffer, key);
			ItemKey received = ItemKey.STREAM_CODEC.decode(buffer);
			check(helper, received.equals(key), "sent " + key + ", received " + received);
			check(helper, buffer.readableBytes() == 0, buffer.readableBytes() + " bytes left");
		}
		helper.succeed();
	}

	/** Ten on the cursor put ten in the slot and stay on the cursor; a slot of limit 1 takes one; another item replaces. */
	@GameTest
	public void ghostClickCopiesWithoutTakingTheItem(GameTestHelper helper) {
		for (int limit : new int[] {1, 64}) {
			GhostContainer ghosts = new GhostContainer(9, limit);
			int[] changes = {0};
			ghosts.addListener(() -> changes[0]++);
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			TestMenu menu = menu(helper, player, ghosts);
			menu.setCarried(new ItemStack(Items.REDSTONE, 10));
			menu.clicked(4, 0, ContainerInput.PICKUP, player);
			checkGhost(helper, ghosts, 4, Items.REDSTONE, Math.min(limit, 10));
			check(helper, menu.getCarried().is(Items.REDSTONE) && menu.getCarried().getCount() == 10, "the cursor holds " + menu.getCarried());
			check(helper, changes[0] == 1, changes[0] + " changes told");
			menu.setCarried(new ItemStack(Items.GOLD_INGOT, 3));
			menu.clicked(4, 0, ContainerInput.PICKUP, player);
			checkGhost(helper, ghosts, 4, Items.GOLD_INGOT, Math.min(limit, 3));
			check(helper, menu.getCarried().getCount() == 3, "the cursor holds " + menu.getCarried());
			check(helper, player.getInventory().isEmpty(), "the player got an item");
		}
		helper.succeed();
	}

	/** The right button starts an empty slot at one and adds one a click; the left button takes one away. */
	@GameTest
	public void rightClickOnTheSameItemAddsOne(GameTestHelper helper) {
		GhostContainer ghosts = new GhostContainer(9, 64);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		TestMenu menu = menu(helper, player, ghosts);
		menu.setCarried(new ItemStack(Items.REDSTONE, 10));
		menu.clicked(0, 1, ContainerInput.PICKUP, player);
		checkGhost(helper, ghosts, 0, Items.REDSTONE, 1);
		menu.clicked(0, 1, ContainerInput.PICKUP, player);
		menu.clicked(0, 1, ContainerInput.PICKUP, player);
		checkGhost(helper, ghosts, 0, Items.REDSTONE, 3);
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		checkGhost(helper, ghosts, 0, Items.REDSTONE, 2);
		check(helper, menu.getCarried().getCount() == 10, "the cursor holds " + menu.getCarried());
		helper.succeed();
	}

	@GameTest
	public void leftClickWithEmptyHandClears(GameTestHelper helper) {
		GhostContainer ghosts = new GhostContainer(9, 64);
		ghosts.set(2, ItemKey.of(new ItemStack(Items.REDSTONE)), 20);
		ghosts.set(3, ItemKey.of(new ItemStack(Items.REDSTONE)), 5);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		TestMenu menu = menu(helper, player, ghosts);
		menu.clicked(2, 0, ContainerInput.PICKUP, player);
		check(helper, ghosts.get(2) == null, "the slot shows " + ghosts.get(2));
		checkGhost(helper, ghosts, 3, Items.REDSTONE, 5);
		check(helper, menu.getCarried().isEmpty(), "the cursor got " + menu.getCarried());
		helper.succeed();
	}

	/** Counts above a stack, in the first and the last slot, come back; the load replaces what was there and tells nobody. */
	@GameTest
	public void countOfOneHundredTwentySevenSurvivesSaveAndLoad(GameTestHelper helper) {
		RegistryAccess registries = helper.getLevel().registryAccess();
		ItemKey redstone = ItemKey.of(new ItemStack(Items.REDSTONE));
		ItemKey pickaxe = ItemKey.of(enchanted(helper, 2));
		GhostContainer ghosts = new GhostContainer(9, 127);
		ghosts.set(0, redstone, 127);
		ghosts.set(5, pickaxe, 1);
		ghosts.set(8, redstone, 200);
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
		ghosts.save(output, "ghosts");
		CompoundTag tag = output.buildResult();
		check(helper, tag.getListOrEmpty("ghosts").size() == 3, "saved " + tag);

		GhostContainer loaded = new GhostContainer(9, 127);
		loaded.set(1, redstone, 7);
		loaded.addListener(() -> helper.fail("the load told a change"));
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag), "ghosts");
		for (int slot = 0; slot < ghosts.size(); slot++) {
			check(helper, Objects.equals(loaded.get(slot), ghosts.get(slot)), "slot " + slot + " loaded " + loaded.get(slot));
		}
		checkGhost(helper, loaded, 0, Items.REDSTONE, 127);
		checkGhost(helper, loaded, 8, Items.REDSTONE, 127);
		check(helper, loaded.count(redstone) == 254, "counts " + loaded.count(redstone));
		check(helper, List.copyOf(loaded.keys()).equals(List.of(redstone, pickaxe)), "keys " + loaded.keys());
		helper.succeed();
	}

	/** Shift-click on a player slot and on a ghost slot: no item moves; on the ghost the count goes by ten, or doubles. */
	@GameTest
	public void shiftClickMovesNothing(GameTestHelper helper) {
		GhostContainer ghosts = new GhostContainer(9, 127);
		ghosts.set(0, ItemKey.of(new ItemStack(Items.REDSTONE)), 20);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(9, new ItemStack(Items.REDSTONE, 32));
		TestMenu menu = menu(helper, player, ghosts);
		check(helper, menu.getSlot(9).getItem().getCount() == 32, "slot 9 is not the first of the player");
		menu.clicked(9, 0, ContainerInput.QUICK_MOVE, player);
		menu.clicked(0, 1, ContainerInput.QUICK_MOVE, player);
		checkGhost(helper, ghosts, 0, Items.REDSTONE, 40);
		menu.setCarried(new ItemStack(Items.REDSTONE, 2));
		menu.clicked(0, 1, ContainerInput.QUICK_MOVE, player);
		checkGhost(helper, ghosts, 0, Items.REDSTONE, 50);
		menu.clicked(0, 0, ContainerInput.SWAP, player);
		menu.clicked(0, 0, ContainerInput.THROW, player);
		menu.clicked(0, 0, ContainerInput.PICKUP_ALL, player);
		checkGhost(helper, ghosts, 0, Items.REDSTONE, 50);
		check(helper, ghosts.keys().size() == 1 && ghosts.get(1) == null, "another ghost appeared");
		check(helper, player.getInventory().countItem(Items.REDSTONE) == 32, "the player has " + player.getInventory().countItem(Items.REDSTONE));
		check(helper, menu.getCarried().getCount() == 2, "the cursor holds " + menu.getCarried());
		helper.succeed();
	}

	/** The middle button of a creative player, on a shown and on an empty ghost, with the cursor empty and full: no copy is made. */
	@GameTest
	public void creativeCloneLeavesGhostsAlone(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		player.getAbilities().instabuild = true;
		check(helper, player.hasInfiniteMaterials(), "the player is not creative");
		GhostContainer ghosts = guarded(player);
		TestMenu menu = menu(helper, player, ghosts);
		for (ItemStack carried : List.of(ItemStack.EMPTY, new ItemStack(Items.GOLD_INGOT, 5))) {
			menu.setCarried(carried.copy());
			menu.clicked(0, 2, ContainerInput.CLONE, player);
			menu.clicked(1, 2, ContainerInput.CLONE, player);
			checkUntouched(helper, menu, ghosts, player, carried);
		}
		helper.succeed();
	}

	/** The key of a hotbar slot and the one of the off hand, full and empty, over a shown and an empty ghost: nothing changes places. */
	@GameTest
	public void swapLeavesGhostsAlone(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		GhostContainer ghosts = guarded(player);
		TestMenu menu = menu(helper, player, ghosts);
		for (int key : new int[] {0, 1, Inventory.SLOT_OFFHAND}) {
			menu.clicked(0, key, ContainerInput.SWAP, player);
			menu.clicked(1, key, ContainerInput.SWAP, player);
			checkUntouched(helper, menu, ghosts, player, ItemStack.EMPTY);
		}
		player.getInventory().setItem(Inventory.SLOT_OFFHAND, ItemStack.EMPTY);
		menu.clicked(0, Inventory.SLOT_OFFHAND, ContainerInput.SWAP, player);
		check(helper, player.getInventory().getItem(Inventory.SLOT_OFFHAND).isEmpty(), "the off hand got the ghost");
		checkGhost(helper, ghosts, 0, Items.REDSTONE, 20);
		helper.succeed();
	}

	/** A whole drag, start, slots and end, of each kind over one shown and two empty ghosts: nothing is spread. */
	@GameTest
	public void dragLeavesGhostsAlone(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		player.getAbilities().instabuild = true;
		GhostContainer ghosts = guarded(player);
		TestMenu menu = menu(helper, player, ghosts);
		ItemStack carried = new ItemStack(Items.REDSTONE, 30);
		menu.setCarried(carried.copy());
		for (int type : new int[] {AbstractContainerMenu.QUICKCRAFT_TYPE_CHARITABLE, AbstractContainerMenu.QUICKCRAFT_TYPE_GREEDY,
				AbstractContainerMenu.QUICKCRAFT_TYPE_CLONE}) {
			drag(menu, player, AbstractContainerMenu.QUICKCRAFT_HEADER_START, type, AbstractContainerMenu.SLOT_CLICKED_OUTSIDE);
			for (int slot = 0; slot < 3; slot++) {
				drag(menu, player, AbstractContainerMenu.QUICKCRAFT_HEADER_CONTINUE, type, slot);
			}
			drag(menu, player, AbstractContainerMenu.QUICKCRAFT_HEADER_END, type, AbstractContainerMenu.SLOT_CLICKED_OUTSIDE);
			checkUntouched(helper, menu, ghosts, player, carried);
		}
		helper.succeed();
	}

	private static void drag(TestMenu menu, Player player, int header, int type, int slot) {
		menu.clicked(slot, AbstractContainerMenu.getQuickcraftMask(header, type), ContainerInput.QUICK_CRAFT, player);
	}

	/** Twenty redstone in ghost slot 0 and the rest empty; the player gets diamonds in hotbar slot 0 and an apple in the off hand. */
	private static GhostContainer guarded(Player player) {
		GhostContainer ghosts = new GhostContainer(9, 64);
		ghosts.set(0, keyOf(Items.REDSTONE), 20);
		player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 7));
		player.getInventory().setItem(Inventory.SLOT_OFFHAND, new ItemStack(Items.APPLE, 3));
		return ghosts;
	}

	/** The cursor as given, and the ghosts and the inventory as {@link #guarded} left them. */
	private static void checkUntouched(GameTestHelper helper, TestMenu menu, GhostContainer ghosts, Player player, ItemStack carried) {
		check(helper, ItemStack.matches(menu.getCarried(), carried), "the cursor holds " + menu.getCarried() + " instead of " + carried);
		checkGhost(helper, ghosts, 0, Items.REDSTONE, 20);
		for (int slot = 1; slot < ghosts.size(); slot++) {
			check(helper, ghosts.get(slot) == null, "ghost slot " + slot + " shows " + ghosts.get(slot));
		}
		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack expected = slot == 0 ? new ItemStack(Items.DIAMOND, 7)
					: slot == Inventory.SLOT_OFFHAND ? new ItemStack(Items.APPLE, 3) : ItemStack.EMPTY;
			check(helper, ItemStack.matches(inventory.getItem(slot), expected), "inventory slot " + slot + " holds " + inventory.getItem(slot));
		}
	}

	/** A second menu, fed only by what the first one sends, shows the items with the real counts. */
	@GameTest
	public void ghostCountsReachTheClient(GameTestHelper helper) {
		ItemKey redstone = ItemKey.of(new ItemStack(Items.REDSTONE));
		ItemKey gold = ItemKey.of(new ItemStack(Items.GOLD_INGOT));
		GhostContainer ghosts = new GhostContainer(9, 127);
		ghosts.set(0, redstone, 127);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		TestMenu server = menu(helper, player, ghosts);
		GhostContainer shown = new GhostContainer(9, 127);
		TestMenu client = menu(helper, player, shown);
		server.setSynchronizer(new Wire(client));
		checkGhost(helper, shown, 0, Items.REDSTONE, 127);
		check(helper, GhostMenu.ghostCount(client.getSlot(0)) == 127, "the screen reads " + GhostMenu.ghostCount(client.getSlot(0)));

		ghosts.set(0, gold, 127);
		ghosts.set(1, redstone, 1);
		ghosts.set(8, redstone, 90);
		server.broadcastChanges();
		checkGhost(helper, shown, 0, Items.GOLD_INGOT, 127);
		checkGhost(helper, shown, 1, Items.REDSTONE, 1);
		checkGhost(helper, shown, 8, Items.REDSTONE, 90);
		ghosts.set(0, null, 0);
		ghosts.set(8, redstone, 45);
		server.broadcastChanges();
		check(helper, shown.get(0) == null, "the emptied slot shows " + shown.get(0));
		checkGhost(helper, shown, 8, Items.REDSTONE, 45);
		helper.succeed();
	}

	/** The menu holds while the player stands by the block, and ends with the distance or with the block. */
	@GameTest
	public void menuEndsWithItsBlock(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		TestMenu menu = menu(helper, player, new GhostContainer(9, 64));
		BlockPos pos = helper.absolutePos(MENU_BLOCK);
		player.setPos(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5);
		check(helper, menu.stillValid(player), "not valid beside the block");
		player.setPos(pos.getX() + 40.5, pos.getY(), pos.getZ() + 0.5);
		check(helper, !menu.stillValid(player), "valid from 40 blocks away");
		player.setPos(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5);
		helper.setBlock(MENU_BLOCK, Blocks.AIR);
		check(helper, !menu.stillValid(player), "valid without the block");
		helper.succeed();
	}

	/** Items in slots 0, 13 and 26 of a chest are listed at those places. */
	@GameTest
	public void chestSlotsComeInOrder(GameTestHelper helper) {
		ChestBlockEntity chest = chest(helper, PIPE.east());
		chest.setItem(26, new ItemStack(Items.DIAMOND, 2));
		chest.setItem(0, new ItemStack(Items.REDSTONE, 64));
		chest.setItem(13, new ItemStack(Items.GOLD_INGOT, 5));
		List<ProviderRule.Slot<ItemKey>> slots = Inventories.slots(beside(helper, Direction.EAST));
		checkSlot(helper, slots, 0, Items.REDSTONE, 64);
		checkSlot(helper, slots, 13, Items.GOLD_INGOT, 5);
		checkSlot(helper, slots, 26, Items.DIAMOND, 2);
		helper.succeed();
	}

	/** 27 entries for a chest with one item, 26 of them empty; a double chest has 54, the same from either half. */
	@GameTest
	public void emptySlotsAreListed(GameTestHelper helper) {
		chest(helper, PIPE.east()).setItem(3, new ItemStack(Items.REDSTONE));
		Storage<ItemVariant> single = beside(helper, Direction.EAST);
		List<ProviderRule.Slot<ItemKey>> slots = Inventories.slots(single);
		check(helper, slots.size() == 27 && Inventories.slotCount(single) == 27, slots.size() + " slots");
		for (int slot = 0; slot < 27; slot++) {
			check(helper, slot == 3 || slots.get(slot).equals(ProviderRule.Slot.empty()), "slot " + slot + " is " + slots.get(slot));
		}

		BlockPos half = PIPE.west();
		BlockPos otherHalf = half.north();
		var state = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST);
		helper.setBlock(half, state.setValue(ChestBlock.TYPE, ChestType.LEFT));
		helper.setBlock(otherHalf, state.setValue(ChestBlock.TYPE, ChestType.RIGHT));
		helper.getBlockEntity(half, ChestBlockEntity.class).setItem(0, new ItemStack(Items.DIAMOND));
		helper.getBlockEntity(otherHalf, ChestBlockEntity.class).setItem(26, new ItemStack(Items.GOLD_INGOT));
		Storage<ItemVariant> whole = beside(helper, Direction.WEST);
		check(helper, Inventories.slotCount(whole) == 54, "a double chest of " + Inventories.slotCount(whole) + " slots");
		check(helper, Inventories.count(whole, keyOf(Items.DIAMOND)) == 1 && Inventories.count(whole, keyOf(Items.GOLD_INGOT)) == 1,
				"a half is missing: " + Inventories.slots(whole));
		Storage<ItemVariant> fromTheOther = Inventories.at(helper.getLevel(), helper.absolutePos(PIPE.north()), facing(helper, Direction.WEST), null);
		check(helper, Inventories.slots(fromTheOther).equals(Inventories.slots(whole)), "the halves list the slots in two orders");
		helper.succeed();
	}

	/** Three pickaxes of different wear count as three; taking two of them gives one, with the wear it had. */
	@GameTest
	public void countIgnoresWear(GameTestHelper helper) {
		ChestBlockEntity chest = chest(helper, PIPE.east());
		chest.setItem(1, worn(Items.IRON_PICKAXE, 30));
		chest.setItem(2, new ItemStack(Items.IRON_PICKAXE));
		chest.setItem(3, worn(Items.IRON_PICKAXE, 99));
		chest.setItem(4, enchanted(helper, 1));
		Storage<ItemVariant> storage = beside(helper, Direction.EAST);
		ItemKey pickaxe = keyOf(Items.IRON_PICKAXE);
		check(helper, Inventories.count(storage, pickaxe) == 3, "counts " + Inventories.count(storage, pickaxe));
		ItemStack taken = Inventories.take(storage, pickaxe, 2);
		check(helper, taken.is(Items.IRON_PICKAXE) && taken.getCount() == 1 && taken.getDamageValue() == 30, "took " + taken);
		check(helper, chest.getItem(1).isEmpty() && Inventories.count(storage, pickaxe) == 2, "left " + Inventories.slots(storage));
		helper.succeed();
	}

	/** A full chest has room for none, one slot with 60 for four, and an empty slot for a stack; what does not fit comes back. */
	@GameTest
	public void roomOfAFullChestIsZero(GameTestHelper helper) {
		ChestBlockEntity chest = chest(helper, PIPE.east());
		for (int slot = 0; slot < 27; slot++) {
			chest.setItem(slot, new ItemStack(Items.REDSTONE, 64));
		}
		Storage<ItemVariant> storage = beside(helper, Direction.EAST);
		ItemKey redstone = keyOf(Items.REDSTONE);
		check(helper, Inventories.room(storage, redstone) == 0, "room " + Inventories.room(storage, redstone));
		chest.setItem(5, new ItemStack(Items.REDSTONE, 60));
		check(helper, Inventories.room(storage, redstone) == 4, "room " + Inventories.room(storage, redstone));
		check(helper, Inventories.room(storage, keyOf(Items.DIAMOND)) == 0, "room for a diamond");
		ItemStack given = new ItemStack(Items.REDSTONE, 10);
		ItemStack rest = Inventories.insert(storage, given);
		check(helper, rest.is(Items.REDSTONE) && rest.getCount() == 6 && given.getCount() == 10, "left over " + rest + " of " + given);
		check(helper, chest.getItem(5).getCount() == 64, "slot 5 holds " + chest.getItem(5));
		chest.setItem(5, ItemStack.EMPTY);
		check(helper, Inventories.room(storage, keyOf(Items.DIAMOND)) == 64, "room " + Inventories.room(storage, keyOf(Items.DIAMOND)));
		check(helper, chest.getItem(5).isEmpty(), "asking for room put something in");
		helper.succeed();
	}

	/** Four out of slot 7 leave slot 2 alone; by item, the slots are emptied from the first on. */
	@GameTest
	public void takeFromASlotRemovesOnlyThere(GameTestHelper helper) {
		ChestBlockEntity chest = chest(helper, PIPE.east());
		chest.setItem(2, new ItemStack(Items.REDSTONE, 10));
		chest.setItem(7, new ItemStack(Items.REDSTONE, 10));
		Storage<ItemVariant> storage = beside(helper, Direction.EAST);
		ItemStack taken = Inventories.take(storage, 7, 4);
		check(helper, taken.is(Items.REDSTONE) && taken.getCount() == 4, "took " + taken);
		check(helper, chest.getItem(2).getCount() == 10 && chest.getItem(7).getCount() == 6, "left " + Inventories.slots(storage));
		check(helper, Inventories.take(storage, 0, 4).isEmpty(), "an empty slot gave something");
		check(helper, Inventories.take(storage, 27, 4).isEmpty(), "a slot past the end gave something");
		taken = Inventories.take(storage, keyOf(Items.REDSTONE), 12);
		check(helper, taken.getCount() == 12, "took " + taken);
		check(helper, chest.getItem(2).isEmpty() && chest.getItem(7).getCount() == 4, "left " + Inventories.slots(storage));
		check(helper, Inventories.take(storage, keyOf(Items.REDSTONE), 12).getCount() == 4, "the last four did not come");
		helper.succeed();
	}

	/** Taking, putting in and asking for room work while a transaction is open, and are undone when it is aborted. */
	@GameTest
	public void takeWorksInsideAnOpenTransaction(GameTestHelper helper) {
		ChestBlockEntity chest = chest(helper, PIPE.east());
		chest.setItem(2, new ItemStack(Items.REDSTONE, 10));
		Storage<ItemVariant> storage = beside(helper, Direction.EAST);
		ItemKey redstone = keyOf(Items.REDSTONE);
		try (Transaction outer = Transaction.openOuter()) {
			ItemStack taken = Inventories.take(storage, redstone, 4);
			check(helper, taken.is(Items.REDSTONE) && taken.getCount() == 4, "took " + taken);
			check(helper, Inventories.count(storage, redstone) == 6, "left " + Inventories.slots(storage));
			check(helper, Inventories.room(storage, redstone) == 27 * 64 - 6, "room " + Inventories.room(storage, redstone));
			check(helper, Inventories.insert(storage, new ItemStack(Items.DIAMOND, 3)).isEmpty(), "the diamonds did not fit");
			outer.abort();
		}
		check(helper, chest.getItem(2).getCount() == 10 && chest.countItem(Items.DIAMOND) == 0, "after the abort: " + Inventories.slots(storage));
		helper.succeed();
	}

	/**
	 * Containers that reach a liquid supplier while a transaction is open are emptied into the tank,
	 * which is empty again when it is aborted. A fuel bucket is no container of Forestry's, so it is
	 * also drained through its own storage.
	 */
	@GameTest
	public void liquidSupplierPoursInsideAnOpenTransaction(GameTestHelper helper) {
		helper.setBlock(PIPE, LogisticsBlocks.block(LogisticsPipeKind.LIQUID_SUPPLIER));
		helper.setBlock(PIPE.east(), ForestryWorkshop.MOISTENER);
		LiquidSupplierLogic supplier = LogisticsNetworkGameTests.pipe(helper, PIPE).logic(LiquidSupplierLogic.class);
		MoistenerBlockEntity machine = helper.getBlockEntity(PIPE.east(), MoistenerBlockEntity.class);
		for (Item filled : List.of(Items.WATER_BUCKET, BuiltInRegistries.ITEM.getValue(GoodOldTimes.id("fuel_bucket")))) {
			try (Transaction outer = Transaction.openOuter()) {
				TravelingItem<ItemStack> item = new TravelingItem<>(new ItemStack(filled), 0.1F, 1);
				check(helper, supplier.takes(item, facing(helper, Direction.EAST)), filled + " was not taken");
				check(helper, machine.rule().tank().amount() == 1000, "with " + filled + " the tank holds " + machine.rule().tank().amount());
				outer.abort();
			}
			check(helper, machine.rule().tank().amount() == 0, "after the abort of " + filled + " the tank holds " + machine.rule().tank().amount());
		}
		helper.succeed();
	}

	/** A chest, a furnace and an item pipe around: two inventories, in face order; the furnace shows other slots from above. */
	@GameTest
	public void pipesAreNotInventories(GameTestHelper helper) {
		helper.setBlock(PIPE, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(PIPE.above(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(PIPE.below(), Blocks.CHEST);
		helper.setBlock(PIPE.east(), Blocks.FURNACE);
		Level level = helper.getLevel();
		BlockPos pipe = helper.absolutePos(PIPE);
		Direction east = facing(helper, Direction.EAST);
		List<Direction> faces = Inventories.around(level, pipe).stream().map(Inventories.Neighbour::face).toList();
		check(helper, faces.equals(List.of(Direction.DOWN, east)), "inventories at " + faces);
		check(helper, Inventories.at(level, pipe, Direction.UP, null) == null, "the pipe above is an inventory");

		AbstractFurnaceBlockEntity furnace = helper.getBlockEntity(PIPE.east(), AbstractFurnaceBlockEntity.class);
		furnace.setItem(0, new ItemStack(Items.RAW_IRON, 3));
		furnace.setItem(1, new ItemStack(Items.COAL, 2));
		Storage<ItemVariant> touching = Inventories.at(level, pipe, east, null);
		Storage<ItemVariant> top = Inventories.at(level, pipe, east, Direction.UP);
		check(helper, Inventories.count(touching, keyOf(Items.COAL)) == 2 && Inventories.count(touching, keyOf(Items.RAW_IRON)) == 0,
				"the side shows " + Inventories.slots(touching));
		check(helper, Inventories.count(top, keyOf(Items.RAW_IRON)) == 3 && Inventories.count(top, keyOf(Items.COAL)) == 0,
				"the top shows " + Inventories.slots(top));
		helper.succeed();
	}

	/** Where the tests of the neighbours suppose a pipe. */
	private static final BlockPos PIPE = new BlockPos(4, 3, 4);

	private static ChestBlockEntity chest(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Blocks.CHEST);
		return helper.getBlockEntity(pos, ChestBlockEntity.class);
	}

	/** The world's direction of a direction of the test's structure. */
	private static Direction facing(GameTestHelper helper, Direction side) {
		BlockPos step = helper.absolutePos(PIPE.relative(side)).subtract(helper.absolutePos(PIPE));
		return Direction.getNearest(step.getX(), step.getY(), step.getZ(), side);
	}

	private static Storage<ItemVariant> beside(GameTestHelper helper, Direction side) {
		Storage<ItemVariant> storage = Inventories.at(helper.getLevel(), helper.absolutePos(PIPE), facing(helper, side), null);
		check(helper, storage != null, "no inventory " + side);
		return storage;
	}

	private static ItemKey keyOf(Item item) {
		return ItemKey.of(new ItemStack(item));
	}

	private static void checkSlot(GameTestHelper helper, List<ProviderRule.Slot<ItemKey>> slots, int slot, Item item, int count) {
		check(helper, slots.get(slot).equals(new ProviderRule.Slot<>(keyOf(item), count)), "slot " + slot + " is " + slots.get(slot));
	}

	private static final BlockPos MENU_BLOCK = new BlockPos(2, 2, 2);

	private static TestMenu menu(GameTestHelper helper, Player player, GhostContainer ghosts) {
		helper.setBlock(MENU_BLOCK, Blocks.CHEST);
		return new TestMenu(player.getInventory(), helper.absolutePos(MENU_BLOCK), ghosts);
	}

	private static void checkGhost(GameTestHelper helper, GhostContainer ghosts, int slot, Item item, int count) {
		var ghost = ghosts.get(slot);
		check(helper, ghost != null && ghost.item().item() == item && ghost.count() == count, "slot " + slot + " shows " + ghost);
	}

	/** Nine ghost slots in a row, then the player's inventory; no menu type of its own, it is never opened. */
	private static final class TestMenu extends GhostMenu {
		TestMenu(Inventory inventory, BlockPos pos, GhostContainer ghosts) {
			super(MenuType.GENERIC_9x1, 1, inventory, pos);
			addGhostSlots(ghosts, 8, 18, 9, 1);
			addPlayerInventory(inventory, 8, 50);
		}
	}

	/** Hands what a server menu sends straight to another menu, in the order of the packets. */
	private record Wire(AbstractContainerMenu client) implements ContainerSynchronizer {
		@Override
		public void sendInitialData(AbstractContainerMenu menu, List<ItemStack> items, ItemStack carried, int[] data) {
			client.initializeContents(menu.getStateId(), items, carried);
			for (int i = 0; i < data.length; i++) {
				client.setData(i, data[i]);
			}
		}

		@Override
		public void sendSlotChange(AbstractContainerMenu menu, int slot, ItemStack stack) {
			client.setItem(slot, menu.getStateId(), stack);
		}

		@Override
		public void sendCarriedChange(AbstractContainerMenu menu, ItemStack stack) {
			client.setCarried(stack);
		}

		@Override
		public void sendDataChange(AbstractContainerMenu menu, int id, int value) {
			client.setData(id, value);
		}

		@Override
		public RemoteSlot createSlot() {
			return new RemoteSlot() {
				private ItemStack sent = ItemStack.EMPTY;

				@Override
				public void force(ItemStack stack) {
					sent = stack.copy();
				}

				@Override
				public void receive(HashedStack stack) {
				}

				@Override
				public boolean matches(ItemStack stack) {
					return ItemStack.matches(sent, stack);
				}
			};
		}
	}

	private static void checkOrdered(GameTestHelper helper, ItemKey a, ItemKey b) {
		int order = ItemKey.ORDER.compare(a, b);
		check(helper, order != 0 && Integer.signum(order) == -Integer.signum(ItemKey.ORDER.compare(b, a)), a + " against " + b + ": " + order);
	}

	private static ItemStack worn(Item item, int damage) {
		ItemStack stack = new ItemStack(item);
		stack.setDamageValue(damage);
		return stack;
	}

	private static ItemStack enchanted(GameTestHelper helper, int level) {
		ItemStack stack = new ItemStack(Items.IRON_PICKAXE);
		stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING), level);
		return stack;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, Component.literal(message));
	}
}
