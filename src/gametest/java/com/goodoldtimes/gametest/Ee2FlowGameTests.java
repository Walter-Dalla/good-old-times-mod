package com.goodoldtimes.gametest;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import io.netty.channel.embedded.EmbeddedChannel;

import org.apache.commons.io.FileUtils;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.AlchemicalChestBlockEntity;
import com.goodoldtimes.ee2.AlchemicalStorageGeometry;
import com.goodoldtimes.ee2.AlchemicalStorageMenu;
import com.goodoldtimes.ee2.AlchemyBagState;
import com.goodoldtimes.ee2.Ee2Bag;
import com.goodoldtimes.ee2.Ee2Chest;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Emc;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.Ee2Passive;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.Ee2Stone;
import com.goodoldtimes.ee2.Ee2Tablet;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.KleinStarRule;
import com.goodoldtimes.ee2.TransmutationMenu;
import com.goodoldtimes.ee2.TransmutationState;
import com.goodoldtimes.ee2.charge.ChargeRule;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Lock;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the flows across the areas of Equivalent Exchange 2: real menus, clicked as a player would. */
public class Ee2FlowGameTests {
	private static final BlockPos CHEST = new BlockPos(2, 3, 3);
	private static final BlockPos TABLET = new BlockPos(4, 3, 3);
	private static final Vec3 BESIDE = new Vec3(3.5, 4.0, 5.5);
	private static final int LAST = AlchemicalStorageGeometry.SLOTS - 1;
	private static final String IDS = "docs/modpack/ids.md";

	/** From the first cobblestone to condensed gold and a floor of sand, by one player. */
	@GameTest(maxTicks = 40)
	public void fromCobblestoneToGold(GameTestHelper helper) {
		BlockPos low = new BlockPos(1, 1, 1);
		BlockPos high = new BlockPos(5, 3, 5);
		BlockPos.betweenClosed(low, high).forEach(pos -> helper.setBlock(pos, Blocks.DIRT));
		helper.setBlock(TABLET, Ee2Tablet.TRANSMUTATION_TABLET);
		helper.setBlock(CHEST, Ee2Chest.ALCHEMICAL_CHEST);
		ServerPlayer player = join(helper, BESIDE);

		learnAndBuyIron(helper, player);
		choosePrices(helper, player);
		fillAStar(helper, player);
		player.closeContainer();

		AlchemicalChestBlockEntity chest = helper.getBlockEntity(CHEST, AlchemicalChestBlockEntity.class);
		openChest(helper, player, CHEST);
		give(player, new ItemStack(Ee2Passive.GEM_OF_ETERNAL_DENSITY));
		place(helper, player, Ee2Passive.GEM_OF_ETERNAL_DENSITY, LAST);
		int iron = inventorySlot(helper, player, Items.IRON_INGOT);
		click(player, iron, 0, ContainerInput.PICKUP);
		for (int i = 0; i < 16; i++) {
			click(player, 0, 1, ContainerInput.PICKUP);
		}
		click(player, iron, 0, ContainerInput.PICKUP);
		check(helper, chest.countItem(Items.IRON_INGOT) == 16 && held(player, Items.IRON_INGOT) == 112, "carried " + chest.countItem(Items.IRON_INGOT));
		player.closeContainer();

		helper.runAfterDelay(5, () -> {
			check(helper, chest.countItem(Items.GOLD_INGOT) == 2 && chest.countItem(Items.IRON_INGOT) == 0,
					chest.countItem(Items.GOLD_INGOT) + " gold, " + chest.countItem(Items.IRON_INGOT) + " iron");
			check(helper, stored(chest.getItem(LAST)) == 0, "left on the gem " + stored(chest.getItem(LAST)));

			ItemStack stone = new ItemStack(Ee2Stone.PHILOSOPHERS_STONE);
			player.setItemInHand(InteractionHand.MAIN_HAND, stone);
			Ee2Power.handle(player, Ee2Power.KEY_CHARGE);
			for (int tick = 0; tick <= ChargeRule.COUNTED_TICKS; tick++) {
				stone.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
			}
			BlockPos floor = helper.absolutePos(new BlockPos(3, 3, 3));
			player.gameMode.useItemOn(player, helper.getLevel(), stone, InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false));
			// Charge 1 is a cube of 27, of which the chest and the tablet take two places.
			check(helper, count(helper, low, high, Blocks.SAND) == 25, "sand " + count(helper, low, high, Blocks.SAND));
			check(helper, count(helper, low, high, Blocks.DIRT) == 48, "dirt " + count(helper, low, high, Blocks.DIRT));
			helper.assertBlockPresent(Ee2Tablet.TRANSMUTATION_TABLET, TABLET);
			check(helper, helper.getBlockEntity(CHEST, AlchemicalChestBlockEntity.class) == chest && chest.countItem(Items.GOLD_INGOT) == 2, "the chest changed");
			helper.succeed();
		});
	}

	/** Leaves 128 iron ingots in the inventory and 64 EMC on the tablet. */
	private static void learnAndBuyIron(GameTestHelper helper, ServerPlayer player) {
		give(player, new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.IRON_INGOT, 64), new ItemStack(Items.IRON_INGOT, 64));
		TransmutationMenu tablet = openTablet(helper, player, TABLET);
		place(helper, player, Items.COBBLESTONE, 0);
		check(helper, state(player).known().equals(Set.of("minecraft:cobblestone")) && tablet.energy() == 1, "known " + state(player).known());
		result(helper, tablet, Items.COBBLESTONE);

		place(helper, player, Items.IRON_INGOT, TransmutationGrid.BURN);
		place(helper, player, Items.IRON_INGOT, TransmutationGrid.BURN);
		long burned = 2L * 64 * emc(Items.IRON_INGOT) + emc(Items.COBBLESTONE);
		check(helper, burned == 32_769 && tablet.energy() == burned, "energy after burning " + tablet.energy() + ", summed " + burned);

		int offer = result(helper, tablet, Items.IRON_INGOT);
		click(player, offer, 0, ContainerInput.PICKUP);
		check(helper, ItemStack.matches(tablet.getCarried(), new ItemStack(Items.IRON_INGOT)), "one click gave " + tablet.getCarried());
		check(helper, tablet.getSlot(0).getItem().getCount() == 63 && tablet.energy() == 32_514 && state(player).latent() == 32_513,
				"cobblestone " + tablet.getSlot(0).getItem() + ", energy " + tablet.energy() + ", latent " + state(player).latent());
		click(player, TransmutationGrid.SLOTS, 0, ContainerInput.PICKUP);

		// Room for 63 only: 63 are paid, and every cobblestone left pays its part.
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			if (player.getInventory().getItem(slot).isEmpty()) {
				player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
			}
		}
		click(player, offer, 0, ContainerInput.QUICK_MOVE);
		check(helper, held(player, Items.IRON_INGOT) == 64 && tablet.energy() == 32_513 + 63 - 63 * 256 && tablet.getSlot(0).getItem().isEmpty(),
				held(player, Items.IRON_INGOT) + " iron, energy " + tablet.energy());
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			if (player.getInventory().getItem(slot).is(Items.DIRT)) {
				player.getInventory().setItem(slot, ItemStack.EMPTY);
			}
		}
		click(player, offer, 0, ContainerInput.QUICK_MOVE);
		check(helper, held(player, Items.IRON_INGOT) == 128 && tablet.energy() == 64, held(player, Items.IRON_INGOT) + " iron, energy " + tablet.energy());
	}

	/** The target slot limits what is offered; leaves 64 diamonds' worth more on the tablet. */
	private static void choosePrices(GameTestHelper helper, ServerPlayer player) {
		TransmutationMenu tablet = (TransmutationMenu) player.containerMenu;
		give(player, new ItemStack(Items.DIAMOND, 64), new ItemStack(Items.GOLD_INGOT));
		place(helper, player, Items.DIAMOND, TransmutationGrid.BURN);
		result(helper, tablet, Items.DIAMOND);
		place(helper, player, Items.GOLD_INGOT, TransmutationGrid.TARGET);
		check(helper, tablet.getSlot(TransmutationGrid.FIRST_RESULT).getItem().is(Items.GOLD_INGOT), "the target is not offered first");
		result(helper, tablet, Items.IRON_INGOT);
		for (int slot = TransmutationGrid.FIRST_RESULT; slot < TransmutationGrid.SLOTS; slot++) {
			check(helper, Ee2Emc.of(tablet.getSlot(slot).getItem()) <= 2048, "over the target: " + tablet.getSlot(slot).getItem());
		}
		click(player, TransmutationGrid.TARGET, 0, ContainerInput.QUICK_MOVE);

		ItemStack worn = new ItemStack(Items.DIAMOND_PICKAXE);
		worn.setDamageValue(1000);
		give(player, worn.copy());
		place(helper, player, Items.DIAMOND_PICKAXE, TransmutationGrid.TARGET);
		long before = tablet.energy();
		click(player, TransmutationGrid.FIRST_RESULT, 0, ContainerInput.PICKUP);
		check(helper, ItemStack.matches(tablet.getCarried(), worn) && before - tablet.energy() == Ee2Emc.of(worn),
				"bought " + tablet.getCarried() + " for " + (before - tablet.energy()));
		click(player, TransmutationGrid.BURN, 0, ContainerInput.PICKUP);
		check(helper, tablet.energy() == before, "buying and burning changed " + before + " to " + tablet.energy());
		click(player, TransmutationGrid.TARGET, 0, ContainerInput.QUICK_MOVE);
	}

	private static void fillAStar(GameTestHelper helper, ServerPlayer player) {
		TransmutationMenu tablet = (TransmutationMenu) player.containerMenu;
		give(player, new ItemStack(Ee2Klein.KLEIN_STAR_EIN));
		long before = tablet.energy();
		check(helper, before > 50_000, "too little energy to fill the star: " + before);
		place(helper, player, Ee2Klein.KLEIN_STAR_EIN, 0);
		check(helper, KleinStarItem.points(tablet.getSlot(0).getItem()) == 50_000 && tablet.energy() == before && state(player).latent() == before - 50_000,
				"points " + KleinStarItem.points(tablet.getSlot(0).getItem()) + ", energy " + tablet.energy() + ", before " + before);
		click(player, 0, 0, ContainerInput.QUICK_MOVE);
		check(helper, tablet.energy() == before - 50_000, "energy without the star " + tablet.energy());
	}

	/** What the chest repairs the tablet pays for: the pickaxe burns at the value of its new wear. */
	@GameTest(maxTicks = 60)
	public void aToolRepairedInTheChestBurnsForMore(GameTestHelper helper) {
		helper.setBlock(TABLET, Ee2Tablet.TRANSMUTATION_TABLET);
		helper.setBlock(CHEST, Ee2Chest.ALCHEMICAL_CHEST);
		ServerPlayer player = join(helper, BESIDE);
		ItemStack worn = new ItemStack(Items.DIAMOND_PICKAXE);
		worn.setDamageValue(1000);
		int before = Ee2Emc.of(worn);
		give(player, worn, new ItemStack(Ee2Passive.TALISMAN_OF_REPAIR));
		openChest(helper, player, CHEST);
		place(helper, player, Items.DIAMOND_PICKAXE, 0);
		place(helper, player, Ee2Passive.TALISMAN_OF_REPAIR, 1);
		helper.runAfterDelay(30, () -> {
			ItemStack repaired = new ItemStack(Items.DIAMOND_PICKAXE);
			repaired.setDamageValue(999);
			click(player, 0, 0, ContainerInput.QUICK_MOVE);
			player.closeContainer();
			TransmutationMenu tablet = openTablet(helper, player, TABLET);
			place(helper, player, Items.DIAMOND_PICKAXE, TransmutationGrid.BURN);
			check(helper, tablet.energy() == Ee2Emc.of(repaired) && tablet.energy() > before, "burned for " + tablet.energy() + ", worth " + before + " before");
			check(helper, state(player).known().equals(Set.of("minecraft:diamond_pickaxe")), "known " + state(player).known());
			helper.succeed();
		});
	}

	/** The same block opened in one tick: knowledge, energy and, at the end, the stacks stay with their owners. */
	@GameTest
	public void twoPlayersAtOneTabletKeepWhatIsTheirs(GameTestHelper helper) {
		helper.setBlock(TABLET, Ee2Tablet.TRANSMUTATION_TABLET);
		ServerPlayer alice = join(helper, new Vec3(1.5, 3.0, 3.5));
		ServerPlayer bob = join(helper, new Vec3(6.5, 3.0, 3.5));
		give(alice, new ItemStack(Items.COBBLESTONE, 5), new ItemStack(Items.DIAMOND));
		give(bob, new ItemStack(Items.GOLD_INGOT, 3), new ItemStack(Items.LAPIS_LAZULI, 2));
		TransmutationMenu hers = openTablet(helper, alice, TABLET);
		TransmutationMenu his = openTablet(helper, bob, TABLET);
		place(helper, alice, Items.COBBLESTONE, 0);
		place(helper, alice, Items.DIAMOND, TransmutationGrid.BURN);
		place(helper, bob, Items.GOLD_INGOT, 0);
		// Of the original's values: diamond 8192, gold 2048, lapis 864, cobblestone 1; the dearest first, none above the target.
		check(helper, offered(hers).equals(List.of(Items.DIAMOND, Items.COBBLESTONE)), "Alice is offered " + offered(hers));
		check(helper, offered(his).equals(List.of(Items.GOLD_INGOT)), "Bob is offered " + offered(his));
		place(helper, bob, Items.LAPIS_LAZULI, TransmutationGrid.TARGET);
		check(helper, offered(his).equals(List.of(Items.LAPIS_LAZULI)), "Bob, who wants lapis, is offered " + offered(his));
		check(helper, hers.energy() == 8193 && his.energy() == 2048, "energy " + hers.energy() + " and " + his.energy());
		check(helper, state(alice).known().equals(Set.of("minecraft:cobblestone", "minecraft:diamond")), "Alice knows " + state(alice).known());
		check(helper, state(bob).known().equals(Set.of("minecraft:gold_ingot")), "Bob knows " + state(bob).known());
		alice.closeContainer();
		bob.closeContainer();

		List<ItemEntity> thrown = dropped(helper);
		int right = 0;
		for (ItemEntity entity : thrown) {
			ServerPlayer owner = entity.getItem().is(Items.COBBLESTONE) ? alice : bob;
			right += entity.distanceTo(owner) < 2 ? entity.getItem().getCount() : 0;
			entity.discard();
		}
		check(helper, thrown.size() == 3 && right == 10, right + " items at their owner's feet, of " + thrown);
		check(helper, alice.getInventory().isEmpty() && bob.getInventory().isEmpty(), "a copy in an inventory");
		check(helper, state(alice).latent() == 8192 && state(bob).latent() == 0, "latent " + state(alice).latent() + " and " + state(bob).latent());
		helper.succeed();
	}

	/**
	 * A stack between two chests that both pull it: 40 at every tick, wherever they are. This near, both pull with the original's
	 * full speed and hold it in place, until one of the bands is taken out.
	 */
	@GameTest(maxTicks = 200)
	public void twoBandsPullOneStackAndNoneIsLost(GameTestHelper helper) {
		BlockPos.betweenClosed(new BlockPos(0, 1, 1), new BlockPos(7, 1, 5)).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
		AlchemicalChestBlockEntity first = chest(helper, new BlockPos(1, 2, 3));
		AlchemicalChestBlockEntity second = chest(helper, new BlockPos(5, 2, 3));
		first.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		second.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		ItemEntity stack = drop(helper, new ItemStack(Items.EMERALD, 40), new Vec3(3.2, 2.0, 3.5));
		helper.onEachTick(() -> {
			int inChests = first.countItem(Items.EMERALD) + second.countItem(Items.EMERALD);
			int inWorld = stack.isAlive() ? stack.getItem().getCount() : 0;
			check(helper, inChests + inWorld == 40, inChests + " in the chests and " + inWorld + " in the world");
		});
		helper.runAfterDelay(40, () -> second.setItem(0, ItemStack.EMPTY));
		helper.succeedWhen(() -> {
			check(helper, !stack.isAlive() && first.countItem(Items.EMERALD) == 40, "still in the world at " + helper.relativeVec(stack.position()));
			first.setItem(0, ItemStack.EMPTY);
		});
	}

	/** Both click the same slots in the same tick while the gem works on them: the EMC of everything never changes. */
	@GameTest(maxTicks = 60)
	public void twoPlayersAndAGemShareOneChest(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		ServerPlayer alice = join(helper, new Vec3(1.5, 3.0, 5.5));
		ServerPlayer bob = join(helper, new Vec3(4.5, 3.0, 5.5));
		openChest(helper, alice, CHEST);
		openChest(helper, bob, CHEST);
		chest.setItem(0, new ItemStack(Items.IRON_INGOT, 64));
		chest.setItem(1, new ItemStack(Items.IRON_INGOT, 64));
		click(alice, 0, 0, ContainerInput.PICKUP);
		click(bob, 0, 0, ContainerInput.PICKUP);
		click(bob, 1, 0, ContainerInput.QUICK_MOVE);
		click(alice, 1, 0, ContainerInput.QUICK_MOVE);
		check(helper, alice.containerMenu.getCarried().getCount() == 64 && bob.containerMenu.getCarried().isEmpty(), "both hold the first stack");
		check(helper, held(bob, Items.IRON_INGOT) == 64 && held(alice, Items.IRON_INGOT) == 0, "both have the second stack");
		chest.setItem(LAST, new ItemStack(Ee2Passive.GEM_OF_ETERNAL_DENSITY));
		click(alice, 0, 0, ContainerInput.PICKUP);
		click(bob, 0, 0, ContainerInput.PICKUP);
		click(bob, 0, 0, ContainerInput.PICKUP);
		helper.onEachTick(() -> {
			for (int slot = 0; slot < LAST; slot++) {
				if (chest.getItem(slot).is(Items.DIAMOND)) {
					click(alice, slot, 0, ContainerInput.QUICK_MOVE);
					click(bob, slot, 0, ContainerInput.QUICK_MOVE);
				}
			}
			long total = stored(chest.getItem(LAST)) + worth(chest) + worth(alice.getInventory()) + worth(bob.getInventory())
					+ worth(new SimpleContainer(alice.containerMenu.getCarried(), bob.containerMenu.getCarried()));
			check(helper, total == 128 * 256, "the EMC of everything is " + total);
		});
		helper.succeedWhen(() -> check(helper, held(alice, Items.DIAMOND) + held(bob, Items.DIAMOND) == 2 && chest.countItem(Items.IRON_INGOT) == 0,
				held(alice, Items.DIAMOND) + " and " + held(bob, Items.DIAMOND) + " diamonds, " + chest.countItem(Items.IRON_INGOT) + " iron left"));
	}

	/** The input leaves and a result is clicked in one tick, in both orders: the gold is spent once. */
	@GameTest
	public void theSameGoldIsNotSpentTwice(GameTestHelper helper) {
		helper.setBlock(TABLET, Ee2Tablet.TRANSMUTATION_TABLET);
		ServerPlayer player = join(helper, BESIDE);
		give(player, new ItemStack(Items.IRON_INGOT), new ItemStack(Items.GOLD_INGOT));
		TransmutationMenu tablet = openTablet(helper, player, TABLET);
		place(helper, player, Items.IRON_INGOT, TransmutationGrid.TARGET);
		place(helper, player, Items.GOLD_INGOT, 0);
		int iron = result(helper, tablet, Items.IRON_INGOT);
		click(player, 0, 0, ContainerInput.PICKUP);
		click(player, iron, 0, ContainerInput.QUICK_MOVE);
		check(helper, tablet.getCarried().is(Items.GOLD_INGOT) && held(player, Items.IRON_INGOT) == 0 && tablet.energy() == 0, "iron for gold taken back");
		click(player, 0, 0, ContainerInput.PICKUP);
		click(player, iron, 0, ContainerInput.QUICK_MOVE);
		click(player, 0, 0, ContainerInput.PICKUP);
		check(helper, tablet.getCarried().isEmpty() && held(player, Items.IRON_INGOT) == 8 && tablet.energy() == 0,
				"back came " + tablet.getCarried() + " with " + held(player, Items.IRON_INGOT) + " iron, energy " + tablet.energy());
		helper.succeed();
	}

	/** The world is saved while the tablet is open: a second storage reads the same state, and closing gives each stack back once. */
	@GameTest
	public void aSaveWithTheTabletOpenLosesNothing(GameTestHelper helper) throws IOException {
		helper.setBlock(TABLET, Ee2Tablet.TRANSMUTATION_TABLET);
		ServerPlayer player = join(helper, BESIDE);
		TransmutationGrid old = new TransmutationGrid();
		old.setLatent(Integer.MAX_VALUE);
		old.setLock(Lock.FUEL);
		old.learn("minecraft:redstone");
		state(player).keep(old);
		give(player, new ItemStack(Ee2Materials.AETERNALIS_FUEL, 64), new ItemStack(Ee2Tablet.ALCHEMICAL_TOME), new ItemStack(Items.CHARCOAL, 3),
				new ItemStack(Ee2Klein.KLEIN_STAR_EIN));
		openTablet(helper, player, TABLET);
		place(helper, player, Ee2Materials.AETERNALIS_FUEL, TransmutationGrid.BURN);
		place(helper, player, Ee2Tablet.ALCHEMICAL_TOME, TransmutationGrid.BURN);
		place(helper, player, Items.CHARCOAL, 0);
		place(helper, player, Ee2Klein.KLEIN_STAR_EIN, 1);
		long latent = Integer.MAX_VALUE + 64L * emc(Ee2Materials.AETERNALIS_FUEL) - 50_000;
		Set<String> known = Set.of("minecraft:redstone", "minecraft:charcoal", "good-old-times:aeternalis_fuel", "good-old-times:alchemical_tome",
				"good-old-times:klein_star_ein");

		MinecraftServer server = helper.getLevel().getServer();
		Path folder = Files.createTempDirectory("ee2-flow");
		try {
			try (SavedDataStorage storage = new SavedDataStorage(folder, server.getFixerUpper(), server.registryAccess())) {
				storage.set(TransmutationState.TYPE, TransmutationState.of(server));
				storage.saveAndJoin();
			}
			try (SavedDataStorage storage = new SavedDataStorage(folder, server.getFixerUpper(), server.registryAccess())) {
				TransmutationState saved = storage.get(TransmutationState.TYPE);
				check(helper, saved != null && saved != TransmutationState.of(server), "nothing was read from the file");
				TransmutationState.Entry read = saved.entry(player.getUUID());
				check(helper, latent > 1L << 31 && read.latent() == latent, "latent " + read.latent() + ", expected " + latent);
				check(helper, read.lock() == Lock.FUEL && read.tomeRead() && read.known().equals(known),
						read.lock() + ", tome " + read.tomeRead() + ", known " + read.known());
			}
		} finally {
			FileUtils.deleteDirectory(folder.toFile());
		}

		player.closeContainer();
		List<ItemEntity> thrown = dropped(helper);
		thrown.forEach(ItemEntity::discard);
		check(helper, thrown.size() == 2 && thrown.stream().anyMatch(entity -> ItemStack.matches(entity.getItem(), new ItemStack(Items.CHARCOAL, 3)))
				&& thrown.stream().anyMatch(entity -> KleinStarItem.points(entity.getItem()) == 50_000), "thrown " + thrown);
		check(helper, player.getInventory().isEmpty() && state(player).latent() == latent, "latent after closing " + state(player).latent());
		helper.succeed();
	}

	/**
	 * Saved and loaded in the middle of the work, nothing touching the content afterwards: the condensation ends as it would have,
	 * and in the other chest, where no condensing calls {@code setChanged}, the band and the talisman work again.
	 */
	@GameTest(maxTicks = 80)
	public void theChestsGoOnAfterAReload(GameTestHelper helper) {
		BlockPos condensing = new BlockPos(1, 2, 1);
		BlockPos pulling = new BlockPos(5, 2, 5);
		AlchemicalChestBlockEntity condenser = chest(helper, condensing);
		for (int slot = 0; slot < 5; slot++) {
			condenser.setItem(slot, new ItemStack(Items.COBBLESTONE, 60));
		}
		condenser.setItem(LAST, new ItemStack(Ee2Passive.GEM_OF_ETERNAL_DENSITY));
		AlchemicalChestBlockEntity puller = chest(helper, pulling);
		ItemStack trident = new ItemStack(Items.TRIDENT);
		trident.setDamageValue(10);
		puller.setItem(0, trident);
		puller.setItem(1, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		puller.setItem(2, new ItemStack(Ee2Passive.TALISMAN_OF_REPAIR));
		helper.runAfterDelay(10, () -> {
			AlchemicalChestBlockEntity condenserAgain = reload(helper, condenser);
			AlchemicalChestBlockEntity pullerAgain = reload(helper, puller);
			long eaten = stored(condenserAgain.getItem(LAST));
			check(helper, eaten > 0 && eaten < 256 && eaten + condenserAgain.countItem(Items.COBBLESTONE) == 300, "half-way the gem holds " + eaten);
			check(helper, pullerAgain.getItem(0).getDamageValue() == 10, "repaired before the reload");
			ItemEntity item = drop(helper, new ItemStack(Items.EMERALD), new Vec3(5.5, 6.5, 5.5));
			item.setNoGravity(true);
			helper.runAfterDelay(3, () -> {
				check(helper, item.getDeltaMovement().y < 0, "the band does not pull after the reload");
				item.discard();
			});
			helper.runAfterDelay(30, () -> {
				check(helper, pullerAgain.getItem(0).getDamageValue() == 9, "damage after the reload " + pullerAgain.getItem(0).getDamageValue());
				check(helper, condenserAgain.countItem(Items.IRON_INGOT) == 1 && condenserAgain.countItem(Items.COBBLESTONE) == 40
						&& stored(condenserAgain.getItem(LAST)) == 4, condenserAgain.countItem(Items.IRON_INGOT) + " iron, "
						+ condenserAgain.countItem(Items.COBBLESTONE) + " cobblestone, " + stored(condenserAgain.getItem(LAST)) + " EMC");
				pullerAgain.clearContent();
				helper.succeed();
			});
		});
	}

	/** Twenty gold ingots become a star's charge, lie in a working chest across a reload, and become twenty gold ingots again. */
	@GameTest(maxTicks = 40)
	public void aStarKeepsItsEnergyThroughTheChest(GameTestHelper helper) {
		helper.setBlock(TABLET, Ee2Tablet.TRANSMUTATION_TABLET);
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		ServerPlayer player = join(helper, BESIDE);
		give(player, new ItemStack(Items.GOLD_INGOT, 20), new ItemStack(Ee2Klein.KLEIN_STAR_EIN), new ItemStack(Ee2Passive.GEM_OF_ETERNAL_DENSITY),
				new ItemStack(Ee2Passive.TALISMAN_OF_REPAIR));
		TransmutationMenu tablet = openTablet(helper, player, TABLET);
		place(helper, player, Items.GOLD_INGOT, TransmutationGrid.BURN);
		place(helper, player, Ee2Klein.KLEIN_STAR_EIN, 0);
		long energy = 20L * emc(Items.GOLD_INGOT);
		check(helper, tablet.energy() == energy && state(player).latent() == 0, "energy " + tablet.energy() + ", latent " + state(player).latent());
		click(player, 0, 0, ContainerInput.QUICK_MOVE);
		check(helper, tablet.energy() == 0, "energy without the star " + tablet.energy());
		player.closeContainer();

		openChest(helper, player, CHEST);
		place(helper, player, Ee2Klein.KLEIN_STAR_EIN, 0);
		place(helper, player, Ee2Passive.GEM_OF_ETERNAL_DENSITY, 1);
		place(helper, player, Ee2Passive.TALISMAN_OF_REPAIR, 2);
		player.closeContainer();
		helper.runAfterDelay(5, () -> reload(helper, chest));
		helper.runAfterDelay(30, () -> {
			openChest(helper, player, CHEST);
			click(player, 0, 0, ContainerInput.QUICK_MOVE);
			player.closeContainer();
			TransmutationMenu again = openTablet(helper, player, TABLET);
			place(helper, player, Ee2Klein.KLEIN_STAR_EIN, 3);
			check(helper, again.energy() == energy && KleinStarItem.points(again.getSlot(3).getItem()) == energy, "energy after the chest " + again.energy());
			click(player, result(helper, again, Items.GOLD_INGOT), 0, ContainerInput.QUICK_MOVE);
			check(helper, held(player, Items.GOLD_INGOT) == 20 && again.energy() == 0, held(player, Items.GOLD_INGOT) + " gold, energy " + again.energy());
			helper.succeed();
		});
	}

	/** Left in the world by a player who disconnects, the stacks of the tablet are all found by a chest beside it. */
	@GameTest(maxTicks = 200)
	public void aBandGathersWhatALeavingPlayerDropped(GameTestHelper helper) {
		BlockPos.betweenClosed(new BlockPos(0, 1, 0), new BlockPos(7, 1, 7)).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
		BlockPos tabletPos = new BlockPos(4, 2, 3);
		helper.setBlock(tabletPos, Ee2Tablet.TRANSMUTATION_TABLET);
		AlchemicalChestBlockEntity chest = chest(helper, new BlockPos(2, 2, 3));
		ServerPlayer player = join(helper, new Vec3(3.5, 2.0, 4.5));
		ItemStack star = new ItemStack(Ee2Klein.KLEIN_STAR_EIN);
		KleinStarItem.setPoints(star, 1234);
		give(player, star.copy(), new ItemStack(Items.GOLD_INGOT, 3), new ItemStack(Items.IRON_INGOT, 2));
		openTablet(helper, player, tabletPos);
		place(helper, player, Ee2Klein.KLEIN_STAR_EIN, 0);
		place(helper, player, Items.GOLD_INGOT, 1);
		place(helper, player, Items.IRON_INGOT, TransmutationGrid.TARGET);
		player.disconnect();
		player.level().getServer().getPlayerList().remove(player);
		List<ItemEntity> thrown = dropped(helper);
		check(helper, thrown.size() == 3 && player.getInventory().isEmpty(), "in the world " + thrown);
		chest.setItem(LAST, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		helper.succeedWhen(() -> {
			check(helper, thrown.stream().noneMatch(ItemEntity::isAlive), "not gathered yet");
			boolean charged = false;
			for (int slot = 0; slot < LAST; slot++) {
				charged |= ItemStack.matches(chest.getItem(slot), star);
			}
			check(helper, charged && chest.countItem(Items.GOLD_INGOT) == 3 && chest.countItem(Items.IRON_INGOT) == 2, "the chest lacks a stack");
			chest.setItem(LAST, ItemStack.EMPTY);
		});
	}

	/** Charged on the tablet, a star lies in a bag with nothing at work while its player leaves and comes back, and pays the same after. */
	@GameTest
	public void theBagKeepsItsContentForAPlayerWhoComesBack(GameTestHelper helper) {
		helper.setBlock(TABLET, Ee2Tablet.TRANSMUTATION_TABLET);
		ServerPlayer player = join(helper, BESIDE);
		Item bag = Ee2Bag.DYE_ALCHEMY_BAG.get(DyeColor.RED.ordinal());
		ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
		worn.setDamageValue(10);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(bag));
		give(player, new ItemStack(Items.GOLD_INGOT, 3), new ItemStack(Ee2Klein.KLEIN_STAR_EIN), worn.copy(), new ItemStack(Items.CHARCOAL, 7));
		openTablet(helper, player, TABLET);
		place(helper, player, Items.GOLD_INGOT, TransmutationGrid.BURN);
		place(helper, player, Ee2Klein.KLEIN_STAR_EIN, 0);
		click(player, 0, 0, ContainerInput.QUICK_MOVE);
		player.closeContainer();
		openBag(helper, player);
		place(helper, player, Ee2Klein.KLEIN_STAR_EIN, 0);
		place(helper, player, Items.IRON_PICKAXE, 1);
		place(helper, player, Items.CHARCOAL, LAST);
		tickInventory(player, 25);
		player.disconnect();
		player.level().getServer().getPlayerList().remove(player);

		ServerPlayer back = comeBack(helper, player);
		check(helper, held(back, bag) == 1 && back.getInventory().countItem(Items.CHARCOAL) == 0, "the player came back with " + back.getInventory().getNonEquipmentItems());
		tickInventory(back, 25);
		openBag(helper, back);
		for (int slot : new int[] {0, 1, LAST}) {
			click(back, slot, 0, ContainerInput.QUICK_MOVE);
		}
		for (int slot = 0; slot <= LAST; slot++) {
			check(helper, back.containerMenu.getSlot(slot).getItem().isEmpty(), "left in slot " + slot + ": " + back.containerMenu.getSlot(slot).getItem());
		}
		back.closeContainer();
		check(helper, held(back, Items.CHARCOAL) == 7 && held(back, Items.IRON_PICKAXE) == 1 && held(back, Ee2Klein.KLEIN_STAR_EIN) == 1
				&& back.getInventory().contains(stack -> ItemStack.matches(stack, worn)), "came out: " + back.getInventory().getNonEquipmentItems());
		check(helper, dropped(helper).isEmpty(), "in the world " + dropped(helper));
		TransmutationMenu tablet = openTablet(helper, back, TABLET);
		place(helper, back, Ee2Klein.KLEIN_STAR_EIN, 0);
		check(helper, tablet.energy() == 3 * 2048, "the star is worth " + tablet.energy());
		click(back, 0, 0, ContainerInput.QUICK_MOVE);
		helper.succeed();
	}

	private static void openBag(GameTestHelper helper, ServerPlayer player) {
		player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
		check(helper, player.containerMenu instanceof AlchemicalStorageMenu, "the bag did not open: " + player.containerMenu);
	}

	/** What the player carries works for so many ticks; the game does not do it for a mock player. */
	private static void tickInventory(ServerPlayer player, int ticks) {
		for (int tick = 0; tick < ticks; tick++) {
			player.getInventory().tick();
		}
	}

	/** The same account joins again, with what the game saved of the player. */
	private static ServerPlayer comeBack(GameTestHelper helper, ServerPlayer gone) {
		MinecraftServer server = helper.getLevel().getServer();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(gone.getGameProfile(), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		CompoundTag saved = server.getPlayerList().loadPlayerData(player.nameAndId()).orElseThrow();
		player.load(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), saved));
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		helper.runBeforeTestEnd(() -> server.getPlayerList().remove(player));
		return player;
	}

	private static AlchemicalChestBlockEntity chest(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Ee2Chest.ALCHEMICAL_CHEST);
		return helper.getBlockEntity(pos, AlchemicalChestBlockEntity.class);
	}

	/** Puts in the chest's place what its saved data gives. */
	private static AlchemicalChestBlockEntity reload(GameTestHelper helper, AlchemicalChestBlockEntity chest) {
		CompoundTag saved = chest.saveWithFullMetadata(helper.getLevel().registryAccess());
		AlchemicalChestBlockEntity loaded = new AlchemicalChestBlockEntity(chest.getBlockPos(), chest.getBlockState());
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		helper.getLevel().setBlockEntity(loaded);
		return loaded;
	}

	/** A stack without speed at a position of the structure. */
	private static ItemEntity drop(GameTestHelper helper, ItemStack stack, Vec3 at) {
		Vec3 pos = helper.absoluteVec(at);
		ItemEntity entity = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack, 0, 0, 0);
		helper.getLevel().addFreshEntity(entity);
		return entity;
	}

	private static List<ItemEntity> dropped(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2));
	}

	private static long worth(Container container) {
		long worth = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			worth += (long) Ee2Emc.of(container.getItem(slot)) * container.getItem(slot).getCount();
		}
		return worth;
	}

	/** Every id of the shipped table is an item, and a stack of it has the value the file says. */
	@GameTest
	public void everyEntryOfTheTableIsAnItemOfThatValue(GameTestHelper helper) throws IOException {
		JsonObject table = shipped("emc.json");
		List<String> wrong = new ArrayList<>();
		for (String id : table.keySet()) {
			Item item = BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElse(Items.AIR);
			int listed = table.getAsJsonObject(id).get("emc").getAsInt();
			if (item == Items.AIR || emc(item) != listed) {
				wrong.add(id + " is " + item + ", worth " + emc(item) + ", listed " + listed);
			}
		}
		check(helper, table.size() > 300 && wrong.isEmpty(), "of " + table.size() + " entries: " + wrong);
		helper.succeed();
	}

	@GameTest
	public void everythingTheDustsRepairCanBeDamaged(GameTestHelper helper) throws IOException {
		Set<String> repaired = shipped("repair.json").keySet();
		List<String> wrong = repaired.stream()
				.filter(id -> !new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElse(Items.AIR)).isDamageableItem()).toList();
		check(helper, !repaired.isEmpty() && wrong.isEmpty(), "of " + repaired.size() + ", not damageable: " + wrong);
		helper.succeed();
	}

	/** The capacity by level and the one by id; a unit test cannot load the second, which needs the game's registries. */
	@GameTest
	public void theTwoTablesOfStarsAgree(GameTestHelper helper) {
		List<String> names = List.of("ein", "zwei", "drei", "vier", "sphere", "omega");
		check(helper, names.size() == KleinStarRule.MAX_LEVEL, "levels " + KleinStarRule.MAX_LEVEL);
		for (int level = KleinStarRule.MIN_LEVEL; level <= KleinStarRule.MAX_LEVEL; level++) {
			String id = "good-old-times:klein_star_" + names.get(level - 1);
			check(helper, KleinStarRule.capacity(level) == Ee2Emc.kleinCapacity(id), id + " holds " + Ee2Emc.kleinCapacity(id));
		}
		helper.succeed();
	}

	/** A component or a saved-data id that changes breaks saved worlds: each one in the game is in the table of ids. */
	@GameTest
	public void theSavedIdsAreWrittenDown(GameTestHelper helper) throws IOException {
		Set<String> ids = new TreeSet<>();
		for (Identifier id : BuiltInRegistries.DATA_COMPONENT_TYPE.keySet()) {
			if (id.getNamespace().equals(GoodOldTimes.MOD_ID) && id.getPath().startsWith("ee2_")) {
				ids.add(id.toString());
			}
		}
		check(helper, ids.size() >= 8, "components " + ids);
		ids.add(TransmutationState.TYPE.id().toString());
		ids.add(AlchemyBagState.TYPE.id().toString());
		Path folder = Path.of("").toAbsolutePath();
		while (folder != null && !Files.exists(folder.resolve(IDS))) {
			folder = folder.getParent();
		}
		check(helper, folder != null, IDS + " is in no folder above the game's");
		String document = Files.readString(folder.resolve(IDS));
		ids.removeIf(id -> document.contains("`" + id + "`"));
		check(helper, ids.isEmpty(), "not in " + IDS + ": " + ids);
		helper.succeed();
	}

	private static JsonObject shipped(String file) throws IOException {
		try (InputStream stream = Ee2Emc.class.getResourceAsStream("/data/good-old-times/ee2/" + file)) {
			return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}

	/** A player in survival with nothing in the inventory, taken out of the world with the test. */
	@SuppressWarnings("removal")
	private static ServerPlayer join(GameTestHelper helper, Vec3 at) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(at));
		helper.runBeforeTestEnd(() -> {
			if (!player.hasDisconnected()) {
				player.level().getServer().getPlayerList().remove(player);
			}
		});
		return player;
	}

	private static void give(ServerPlayer player, ItemStack... stacks) {
		for (ItemStack stack : stacks) {
			player.getInventory().setItem(player.getInventory().getFreeSlot(), stack);
		}
	}

	private static TransmutationMenu openTablet(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		helper.useBlock(pos, player);
		if (player.containerMenu instanceof TransmutationMenu menu) {
			return menu;
		}
		throw helper.assertionException(Component.literal("the tablet did not open: " + player.containerMenu));
	}

	private static void openChest(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		helper.useBlock(pos, player);
		check(helper, player.containerMenu instanceof AlchemicalStorageMenu, "the chest did not open: " + player.containerMenu);
	}

	private static void click(ServerPlayer player, int slot, int button, ContainerInput input) {
		player.containerMenu.clicked(slot, button, input, player);
	}

	/** Two clicks: a stack of {@code item} from the inventory to {@code slot} of the open menu, which was empty. */
	private static void place(GameTestHelper helper, ServerPlayer player, Item item, int slot) {
		click(player, inventorySlot(helper, player, item), 0, ContainerInput.PICKUP);
		click(player, slot, 0, ContainerInput.PICKUP);
		check(helper, player.containerMenu.getCarried().isEmpty(), "slot " + slot + " left " + player.containerMenu.getCarried() + " in the hand");
	}

	/** The open menu's number of the first inventory slot with {@code item}. */
	private static int inventorySlot(GameTestHelper helper, ServerPlayer player, Item item) {
		for (Slot slot : player.containerMenu.slots) {
			if (slot.container == player.getInventory() && slot.getItem().is(item)) {
				return slot.index;
			}
		}
		throw helper.assertionException(Component.literal("the player has no " + item));
	}

	private static int result(GameTestHelper helper, TransmutationMenu tablet, Item item) {
		for (int slot = TransmutationGrid.FIRST_RESULT; slot < TransmutationGrid.SLOTS; slot++) {
			if (tablet.getSlot(slot).getItem().is(item)) {
				return slot;
			}
		}
		throw helper.assertionException(Component.literal("the tablet does not offer " + item));
	}

	/** What the result slots show, in their order. */
	private static List<Item> offered(TransmutationMenu tablet) {
		return tablet.slots.subList(TransmutationGrid.FIRST_RESULT, TransmutationGrid.SLOTS).stream().filter(Slot::hasItem).map(slot -> slot.getItem().getItem())
				.toList();
	}

	private static TransmutationState.Entry state(ServerPlayer player) {
		return TransmutationState.of(player.level().getServer()).entry(player.getUUID());
	}

	private static int held(ServerPlayer player, Item item) {
		return player.getInventory().countItem(item);
	}

	private static int emc(Item item) {
		return Ee2Emc.of(new ItemStack(item));
	}

	private static long stored(ItemStack gem) {
		return gem.getOrDefault(Ee2Components.STORED_EMC, 0L);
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

	private static void check(GameTestHelper helper, boolean holds, String otherwise) {
		helper.assertTrue(holds, otherwise);
	}
}
