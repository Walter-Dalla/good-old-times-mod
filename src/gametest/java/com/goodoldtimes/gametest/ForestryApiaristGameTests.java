package com.goodoldtimes.gametest;

import java.util.List;
import java.util.Set;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.ApiaristChestBlockEntity;
import com.goodoldtimes.forestry.ApiaristChestMenu;
import com.goodoldtimes.forestry.BackpackItem;
import com.goodoldtimes.forestry.BeeEffects;
import com.goodoldtimes.forestry.BeePages;
import com.goodoldtimes.forestry.BeeTracker;
import com.goodoldtimes.forestry.ForestryApiarist;
import com.goodoldtimes.forestry.ForestryBackpacks;
import com.goodoldtimes.forestry.ForestryBeeAdvancements;
import com.goodoldtimes.forestry.ForestryBeeProducts;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.forestry.storage.BackpackRule.Mode;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the apiarist's gear. */
public class ForestryApiaristGameTests {
	private static final BlockPos CHEST = new BlockPos(2, 1, 2);
	private static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
	/** The first slot of the player in the chest's menu. */
	private static final int PLAYER = BeePages.PAGE_SLOTS;

	/** By hand and by pipe, on every face; and a pipe takes any of them out on every face. */
	@GameTest
	public void apiaristChestTakesOnlyBees(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ApiaristChestBlockEntity chest = chest(helper);
		player.getInventory().setItem(9, new ItemStack(Items.DIRT, 5));
		player.getInventory().setItem(10, bee("forest"));
		ApiaristChestMenu menu = open(helper, player);
		menu.clicked(PLAYER, 0, ContainerInput.QUICK_MOVE, player);
		menu.clicked(PLAYER, 0, ContainerInput.PICKUP, player);
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		menu.clicked(PLAYER, 0, ContainerInput.PICKUP, player);
		check(helper, chest.isEmpty(), "dirt went into the chest");
		equal(helper, 5, player.getInventory().getItem(9).getCount(), "dirt of the player");
		menu.clicked(PLAYER + 1, 0, ContainerInput.QUICK_MOVE, player);
		equal(helper, 1, bees(chest), "bees put in by hand");
		chest.clearContent();
		for (Direction side : Direction.values()) {
			Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(CHEST), side);
			check(helper, storage != null, "no storage on " + side);
			try (Transaction transaction = Transaction.openOuter()) {
				equal(helper, 0L, storage.insert(ItemVariant.of(Items.DIRT), 1, transaction), "dirt piped in from " + side);
				equal(helper, 1L, storage.insert(ItemVariant.of(bee("forest")), 1, transaction), "bees piped in from " + side);
				transaction.commit();
			}
			equal(helper, 1, bees(chest), "bees after a pipe on " + side);
			try (Transaction transaction = Transaction.openOuter()) {
				equal(helper, 1L, storage.extract(ItemVariant.of(bee("forest")), 1, transaction), "bees piped out from " + side);
				transaction.commit();
			}
		}
		check(helper, chest.isEmpty(), "a bee stayed");
		finish(helper, player);
	}

	/** Into the chest, and out of it in the mode that receives. */
	@GameTest
	public void apiaristBagEmptiesIntoTheApiaristChest(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.setShiftKeyDown(true);
		ApiaristChestBlockEntity chest = chest(helper);
		chest.setItem(0, bee("wintry"));
		ItemStack bag = hold(player, bag(bee("forest"), bee("forest"), bee("tropical")));
		equal(helper, true, rightClick(helper, player).consumesAction(), "click on the chest");
		equal(helper, 0, used(bag), "bees in the bag");
		equal(helper, 4, bees(chest), "bees in the chest");
		bag.set(ForestryBackpacks.MODE, Mode.RECEIVE);
		rightClick(helper, player);
		equal(helper, 4, used(bag), "bees back in the bag");
		equal(helper, 0, bees(chest), "bees left in the chest");
		finish(helper, player);
	}

	@GameTest
	public void apiaristChestKeepsItsBeesAfterSaveAndLoad(GameTestHelper helper) {
		ApiaristChestBlockEntity chest = chest(helper);
		ItemStack first = bee("forest");
		ItemStack last = bee("ended");
		chest.setItem(0, first.copy());
		chest.setItem(BeePages.SLOTS - 1, last.copy());
		CompoundTag saved = chest.saveWithFullMetadata(helper.getLevel().registryAccess());
		BlockEntity loaded = BlockEntity.loadStatic(chest.getBlockPos(), chest.getBlockState(), saved, helper.getLevel().registryAccess());
		check(helper, loaded instanceof ApiaristChestBlockEntity, "loaded " + loaded);
		ApiaristChestBlockEntity same = (ApiaristChestBlockEntity) loaded;
		equal(helper, BeePages.SLOTS, same.getContainerSize(), "slots");
		equal(helper, 2, bees(same), "bees");
		check(helper, ItemStack.matches(first, same.getItem(0)), "first slot: " + same.getItem(0));
		check(helper, ItemStack.matches(last, same.getItem(BeePages.SLOTS - 1)), "last slot: " + same.getItem(BeePages.SLOTS - 1));
		helper.succeed();
	}

	@GameTest
	public void brokenApiaristChestDropsItsBees(GameTestHelper helper) {
		ApiaristChestBlockEntity chest = chest(helper);
		chest.setItem(0, bee("forest"));
		chest.setItem(BeePages.SLOTS - 1, bee("ended"));
		helper.getLevel().destroyBlock(helper.absolutePos(CHEST), false);
		int dropped = helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(ForestryBees.BEES))
				.mapToInt(ItemStack::getCount).sum();
		equal(helper, 2, dropped, "bees on the ground");
		helper.succeed();
	}

	/** With the chest open, a bee picked up goes to the player and not to the bag. */
	@GameTest
	public void openApiaristChestStopsTheBag(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		chest(helper);
		ItemStack bag = bag();
		player.getInventory().setItem(20, bag);
		open(helper, player);
		pickUp(helper, player, bee("forest"));
		equal(helper, 0, used(bag), "bees in the bag with the chest open");
		equal(helper, 1, player.getInventory().countItem(ForestryBees.DRONE), "bees of the player");
		player.closeContainer();
		pickUp(helper, player, bee("forest"));
		equal(helper, 1, used(bag), "bees in the bag with the chest closed");
		finish(helper, player);
	}

	/** The bees of the second page stay while the first is open: its slots are not in the menu, whatever the click. */
	@GameTest
	public void hiddenPageSlotCannotBeClicked(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ApiaristChestBlockEntity chest = chest(helper);
		for (int slot = BeePages.PAGE_SLOTS; slot < BeePages.SLOTS; slot++) {
			chest.setItem(slot, bee("forest"));
		}
		int hidden = BeePages.SLOTS - BeePages.PAGE_SLOTS;
		ApiaristChestMenu menu = open(helper, player);
		equal(helper, BeePages.PAGE_SLOTS + 36, menu.slots.size(), "slots of the menu");
		for (int slot = 0; slot < BeePages.PAGE_SLOTS; slot++) {
			menu.clicked(slot, 0, ContainerInput.PICKUP, player);
			check(helper, menu.getCarried().isEmpty(), "a click on slot " + slot + " took a bee of another page");
			menu.clicked(slot, 0, ContainerInput.QUICK_MOVE, player);
			menu.clicked(slot, 0, ContainerInput.THROW, player);
			menu.clicked(slot, 3, ContainerInput.SWAP, player);
		}
		equal(helper, hidden, bees(chest), "bees of the hidden pages");
		equal(helper, 0, player.getInventory().countItem(ForestryBees.DRONE), "bees of the player");
		// a shift-click fills the open page only
		for (int bee = 0; bee < BeePages.PAGE_SLOTS + 1; bee++) {
			player.getInventory().setItem(9 + bee, bee("wintry"));
			menu.clicked(PLAYER + bee, 0, ContainerInput.QUICK_MOVE, player);
		}
		equal(helper, hidden + BeePages.PAGE_SLOTS, bees(chest), "bees with the open page full");
		equal(helper, 1, player.getInventory().countItem(ForestryBees.DRONE), "bees that did not fit");
		menu.clickMenuButton(player, BeePages.BUTTON_NEXT);
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		check(helper, !menu.getCarried().isEmpty() && chest.getItem(BeePages.PAGE_SLOTS).isEmpty(), "the second page does not open its first slot");
		finish(helper, player);
	}

	/** The page, the counts and the mutations found, as the screen reads them on the client from the data slots. */
	@GameTest
	public void apiaristChestMenuValuesAreReadBack(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		chest(helper);
		BeeTracker tracker = BeeTracker.get(helper.getLevel());
		// the record is the world's, shared with the other tests: it only grows
		tracker.registerDrone(Genome.template("leporine"));
		tracker.registerPrincess(Genome.template("forest"));
		tracker.registerQueen(Genome.template("forest"));
		tracker.registerMutation("common_a");
		ApiaristChestMenu menu = open(helper, player);
		menu.clickMenuButton(player, BeePages.BUTTON_NEXT);
		menu.clickMenuButton(player, BeePages.BUTTON_NEXT);
		BeePages client = new BeePages();
		for (int index = 0; index < menu.pages().data().getCount(); index++) {
			client.data().set(index, menu.pages().data().get(index));
		}
		equal(helper, 25, BeePages.SPECIES_TOTAL, "species in the total");
		for (BeePages pages : List.of(menu.pages(), client)) {
			equal(helper, 2, pages.page(), "page");
			equal(helper, tracker.speciesSeen(), pages.speciesSeen(), "species seen");
			equal(helper, tracker.queens(), pages.queens(), "queens");
			equal(helper, tracker.princesses(), pages.princesses(), "princesses");
			equal(helper, tracker.drones(), pages.drones(), "drones");
			for (BeeTables.Mutation mutation : BeeTables.MUTATIONS) {
				boolean shown = mutation.registered() && !mutation.secret();
				for (String parent : List.of(mutation.a(), mutation.b())) {
					String partner = parent.equals(mutation.a()) ? mutation.b() : mutation.a();
					BeePages.Pairing pairing = new BeePages.Pairing(partner, mutation.chance(), tracker.mutations().contains(mutation.id()));
					equal(helper, shown, pages.pairings(parent).contains(pairing), mutation.id() + " under " + parent);
				}
			}
			check(helper, pages.pairings("forest").contains(new BeePages.Pairing("meadows", 15, true)), "forest with meadows was found");
		}
		finish(helper, player);
	}

	/** The numbers of the cloth of 1.2.5, 100 uses on every piece, and an enchantment that fits. */
	@GameTest
	public void apiaristArmourIsAsStrongAsCloth(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		List<Double> defence = List.of(1.0, 3.0, 2.0, 1.0);
		var protection = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.PROTECTION);
		for (int piece = 0; piece < SLOTS.size(); piece++) {
			ItemStack stack = new ItemStack(ForestryApiarist.armor().get(piece));
			equal(helper, 100, stack.getMaxDamage(), "uses of " + stack);
			equal(helper, 15, stack.get(DataComponents.ENCHANTABLE).value(), "enchant value of " + stack);
			equal(helper, SLOTS.get(piece), stack.get(DataComponents.EQUIPPABLE).slot(), "slot of " + stack);
			equal(helper, defence.get(piece), stack.get(DataComponents.ATTRIBUTE_MODIFIERS).compute(Attributes.ARMOR, 0, SLOTS.get(piece)),
					"defence of " + stack);
			check(helper, protection.value().canEnchant(stack), "no protection on " + stack);
			check(helper, stack.isValidRepairItem(new ItemStack(ForestryBeeProducts.WOVEN_SILK)), "woven silk does not repair " + stack);
		}
		finish(helper, player);
	}

	@GameTest
	public void fullApiaristSuitStopsTheAggressiveEffect(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		wear(player, 4);
		equal(helper, 0.0F, stung(helper, player), "damage with four pieces");
		wear(player, 0);
		equal(helper, 4.0F, stung(helper, player), "damage with none");
		finish(helper, player);
	}

	@GameTest
	public void twoPiecesHalveIt(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		wear(player, 2);
		equal(helper, 2.0F, stung(helper, player), "damage with two pieces");
		finish(helper, player);
	}

	/** One chance in twenty per firing, so it takes a few; with the whole suit none of them does. */
	@GameTest
	public void apiaristSuitShortensThePoison(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		wear(player, 4);
		for (int firing = 0; firing < 2000; firing++) {
			effect(helper, "effect_miasmic", 49);
		}
		check(helper, !player.hasEffect(MobEffects.POISON), "poisoned through the whole suit");
		wear(player, 2);
		for (int firing = 0; firing < 2000 && !player.hasEffect(MobEffects.POISON); firing++) {
			effect(helper, "effect_miasmic", 49);
		}
		check(helper, player.hasEffect(MobEffects.POISON), "never poisoned with two pieces");
		equal(helper, 800, player.getEffect(MobEffects.POISON).getDuration(), "ticks of poison with two pieces");
		finish(helper, player);
	}

	/** Crafting the scoop gives the first; no bee gives hers before it. */
	@GameTest
	public void pickingABeeUpGrantsItsAdvancement(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		List<String> bees = List.of("first_bee", "tropical_bee", "wintry_bee", "modest_bee", "ended_bee", "valiant_bee");
		pickUp(helper, player, bee("tropical"));
		check(helper, !has(player, "tropical_bee"), "given before the scoop");
		check(helper, !has(player, "craft_scoop"), "scoop given for a bee");
		player.triggerRecipeCrafted(helper.getLevel().getServer().getRecipeManager()
				.byKey(ResourceKey.create(Registries.RECIPE, GoodOldTimes.id("scoop"))).orElseThrow(), List.of());
		check(helper, has(player, "craft_scoop"), "scoop crafted and not given");
		pickUp(helper, player, bee("common"));
		pickUp(helper, player, new ItemStack(ForestryBeeProducts.HONEY_COMB));
		for (String name : bees) {
			check(helper, !has(player, name), name + " given for a bee without one");
		}
		pickUp(helper, player, bee("meadows"));
		check(helper, has(player, "first_bee"), "nothing for a meadows bee");
		for (String species : List.of("tropical", "wintry", "modest", "ended", "valiant")) {
			check(helper, !has(player, species + "_bee"), species + "_bee given too soon");
			pickUp(helper, player, bee(species));
			check(helper, has(player, species + "_bee"), "nothing for a bee " + species);
		}
		finish(helper, player);
	}

	/** Into the bag as into the inventory, and even when there is no room and the bee stays on the ground. */
	@GameTest
	public void beeWithoutRoomStillGrantsItsAdvancement(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.getAdvancements().award(helper.getLevel().getServer().getAdvancements().get(ForestryBeeAdvancements.id("craft_scoop")), "crafted");
		ItemStack bag = bag();
		player.getInventory().setItem(20, bag);
		pickUp(helper, player, ForestryBees.stack(ForestryBees.PRINCESS, Genome.template("forest")));
		equal(helper, 1, used(bag), "bees in the bag");
		check(helper, has(player, "first_bee"), "nothing for a bee that went into the bag");
		for (int slot = 0; slot < 36; slot++) {
			player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
		}
		ItemEntity refused = pickUp(helper, player, bee("wintry"));
		check(helper, refused.isAlive() && refused.getItem().getCount() == 1, "the bee was taken with no room");
		check(helper, has(player, "wintry_bee"), "nothing for a bee without room");
		refused.discard();
		finish(helper, player);
	}

	private static boolean has(ServerPlayer player, String name) {
		return player.getAdvancements().getOrStartProgress(player.level().getServer().getAdvancements().get(ForestryBeeAdvancements.id(name))).isDone();
	}

	/**
	 * Each value travels in shorts: counts past 65535 use both halves, and the mutations found here are the last
	 * bit of the first two slots and the first of the third. The world's record is swapped only within this tick.
	 */
	@GameTest
	public void largeCountsAndLateMutationsReachTheClient(GameTestHelper helper) {
		List<String> happened = List.of("noble_a", "exotic_a", "edenic_a");
		equal(helper, List.of(15, 31, 32), happened.stream().map(id -> BeeTables.MUTATIONS.stream().map(BeeTables.Mutation::id).toList().indexOf(id))
				.toList(), "places of the mutations");
		// the pair of noble_a also makes diligent_a
		Set<String> found = Set.of("noble_a", "diligent_a", "exotic_a", "edenic_a");
		JsonObject saved = new JsonObject();
		saved.addProperty("queens", 70000);
		saved.addProperty("princesses", 65536);
		saved.addProperty("drones", 40000);
		saved.add("species", new JsonArray());
		saved.add("mutations", new JsonArray());
		happened.forEach(saved.getAsJsonArray("mutations")::add);
		ServerPlayer player = player(helper);
		chest(helper);
		var storage = helper.getLevel().getServer().overworld().getDataStorage();
		BeeTracker world = BeeTracker.get(helper.getLevel());
		ApiaristChestMenu client = (ApiaristChestMenu) ForestryApiarist.CHEST_MENU.create(1, player.getInventory());
		storage.set(BeeTracker.TYPE, BeeTracker.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
		try {
			ApiaristChestMenu server = open(helper, player);
			for (int index = 0; index < server.pages().data().getCount(); index++) {
				// what the packet carries
				client.setData(index, (short) server.pages().data().get(index));
			}
		} finally {
			storage.set(BeeTracker.TYPE, world);
		}
		BeePages pages = client.pages();
		equal(helper, 70000, pages.queens(), "queens");
		equal(helper, 65536, pages.princesses(), "princesses");
		equal(helper, 40000, pages.drones(), "drones");
		equal(helper, 0, pages.speciesSeen(), "species seen");
		for (BeeTables.Mutation mutation : BeeTables.MUTATIONS) {
			if (mutation.registered() && !mutation.secret()) {
				check(helper, pages.pairings(mutation.a()).contains(new BeePages.Pairing(mutation.b(), mutation.chance(), found.contains(mutation.id()))),
						mutation.id() + " is not found=" + found.contains(mutation.id()));
			}
		}
		finish(helper, player);
	}

	/** What is not a bee drops when the screen closes, from the open page and from a hidden one; the bees stay. */
	@GameTest
	public void closingTheChestDropsWhatIsNotABee(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ApiaristChestBlockEntity chest = chest(helper);
		int hidden = 2 * BeePages.PAGE_SLOTS + 3;
		chest.setItem(0, new ItemStack(Items.DIRT, 5));
		chest.setItem(1, bee("forest"));
		chest.setItem(hidden, new ItemStack(Items.DIRT, 7));
		chest.setItem(hidden + 1, bee("wintry"));
		open(helper, player);
		equal(helper, 5, chest.getItem(0).getCount(), "dirt with the screen open");
		player.closeContainer();
		check(helper, chest.getItem(0).isEmpty() && chest.getItem(hidden).isEmpty(), "dirt stayed in the chest");
		check(helper, chest.getItem(1).is(ForestryBees.BEES) && chest.getItem(hidden + 1).is(ForestryBees.BEES) && bees(chest) == 2, "a bee left");
		equal(helper, 0, player.getInventory().countItem(Items.DIRT), "dirt of the player");
		int dropped = helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(Items.DIRT))
				.mapToInt(ItemStack::getCount).sum();
		equal(helper, 12, dropped, "dirt on the ground");
		finish(helper, player);
	}

	/** Puts on the first {@code pieces} of the armour, from head to feet, and takes off the others. */
	private static void wear(ServerPlayer player, int pieces) {
		for (int piece = 0; piece < SLOTS.size(); piece++) {
			player.setItemSlot(SLOTS.get(piece), piece < pieces ? new ItemStack(ForestryApiarist.armor().get(piece)) : ItemStack.EMPTY);
		}
	}

	/** What one firing of the aggressive effect takes from the player. */
	private static float stung(GameTestHelper helper, ServerPlayer player) {
		float before = player.getHealth();
		effect(helper, "effect_aggressive", 39);
		return before - player.getHealth();
	}

	/** One tick of a bee's effect, whose count stands at {@code ticks}, around the place of the player. */
	private static void effect(GameTestHelper helper, String effect, int ticks) {
		BeeEffects.apply(helper.getLevel(), helper.absolutePos(new BlockPos(2, 1, 0)), null, effect, "effect_none", new int[] {3, 3, 3},
				new int[] {ticks, 0, 0, 0, 0, 0, 0, 0});
	}

	private static ApiaristChestBlockEntity chest(GameTestHelper helper) {
		helper.setBlock(CHEST, ForestryApiarist.CHEST);
		return helper.getBlockEntity(CHEST, ApiaristChestBlockEntity.class);
	}

	private static int bees(ApiaristChestBlockEntity chest) {
		int bees = 0;
		for (int slot = 0; slot < chest.getContainerSize(); slot++) {
			bees += chest.getItem(slot).is(ForestryBees.BEES) ? chest.getItem(slot).getCount() : 0;
		}
		return bees;
	}

	/** A drone of a pure species. */
	private static ItemStack bee(String species) {
		return ForestryBees.stack(ForestryBees.DRONE, Genome.template(species));
	}

	private static ItemStack bag(ItemStack... bees) {
		ItemStack bag = new ItemStack(ForestryBackpacks.APIARIST_BAG);
		if (bees.length > 0) {
			bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(bees)));
		}
		return bag;
	}

	private static int used(ItemStack bag) {
		NonNullList<ItemStack> items = NonNullList.withSize(BackpackItem.APIARIST_SLOTS, ItemStack.EMPTY);
		bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
		return (int) items.stream().filter(stack -> !stack.isEmpty()).count();
	}

	/** Opens the chest with a click of the empty hand. */
	private static ApiaristChestMenu open(GameTestHelper helper, ServerPlayer player) {
		rightClick(helper, player);
		check(helper, player.containerMenu instanceof ApiaristChestMenu, "the chest did not open");
		return (ApiaristChestMenu) player.containerMenu;
	}

	/** A survival player of the server's list, inside the structure. */
	private static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
		// until its client says it has loaded, the game hurts no player
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.snapTo(helper.absoluteVec(new Vec3(2.5, 1, 0.5)));
		player.getInventory().clearContent();
		return player;
	}

	private static ItemStack hold(ServerPlayer player, ItemStack stack) {
		player.getInventory().setItem(player.getInventory().getSelectedSlot(), stack);
		return stack;
	}

	/** The server's handling of a right-click on the chest with what the player holds. */
	private static InteractionResult rightClick(GameTestHelper helper, ServerPlayer player) {
		BlockPos pos = helper.absolutePos(CHEST);
		return player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
	}

	/** The player touches this stack on the ground, with no delay. */
	private static ItemEntity pickUp(GameTestHelper helper, ServerPlayer player, ItemStack stack) {
		Vec3 pos = helper.absoluteVec(new Vec3(5.5, 1, 5.5));
		ItemEntity item = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack);
		helper.getLevel().addFreshEntity(item);
		item.playerTouch(player);
		return item;
	}

	private static void finish(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	private static void equal(GameTestHelper helper, Object expected, Object actual, String what) {
		check(helper, expected.equals(actual), what + ": expected " + expected + ", was " + actual);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
