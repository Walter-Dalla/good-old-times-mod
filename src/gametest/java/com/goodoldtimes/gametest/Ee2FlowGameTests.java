package com.goodoldtimes.gametest;

import java.util.Set;

import com.goodoldtimes.ee2.AlchemicalChestBlockEntity;
import com.goodoldtimes.ee2.AlchemicalStorageGeometry;
import com.goodoldtimes.ee2.AlchemicalStorageMenu;
import com.goodoldtimes.ee2.Ee2Chest;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Emc;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Passive;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.Ee2Stone;
import com.goodoldtimes.ee2.Ee2Tablet;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.TransmutationMenu;
import com.goodoldtimes.ee2.TransmutationState;
import com.goodoldtimes.ee2.charge.ChargeRule;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the flows across the areas of Equivalent Exchange 2: real menus, clicked as a player would. */
public class Ee2FlowGameTests {
	private static final BlockPos CHEST = new BlockPos(2, 3, 3);
	private static final BlockPos TABLET = new BlockPos(4, 3, 3);
	private static final Vec3 BESIDE = new Vec3(3.5, 4.0, 5.5);
	private static final int LAST = AlchemicalStorageGeometry.SLOTS - 1;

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
