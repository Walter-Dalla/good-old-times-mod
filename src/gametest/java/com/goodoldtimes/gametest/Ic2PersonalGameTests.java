package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.Ic2MachineGameTests.check;

import java.util.List;
import java.util.Optional;

import com.goodoldtimes.ic2.Ic2Crops;
import com.goodoldtimes.ic2.Ic2Explosives;
import com.goodoldtimes.ic2.Ic2Personal;
import com.goodoldtimes.ic2.Ic2Tools;
import com.goodoldtimes.ic2.PersonalBlock;
import com.goodoldtimes.ic2.PersonalSafeBlockEntity;
import com.goodoldtimes.ic2.TradeOMatBlockEntity;
import com.goodoldtimes.ic2.TradeOMatMenu;
import com.goodoldtimes.ic2.WrenchItem;
import com.goodoldtimes.ic2.device.TradeRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * In-world checks of the IndustrialCraft 2 personal area
 * ({@code docs/modpack/industrialcraft-2-pessoais.md}).
 */
public class Ic2PersonalGameTests {
	/** Where the safe stands. */
	private static final BlockPos SAFE = new BlockPos(3, 2, 3);
	/** Centre of the dirt box of {@link #safeSurvivesAnExplosionBesideIt}, which spans x and z 0 to 6, y 1 to 7. */
	private static final BlockPos BLAST = new BlockPos(3, 4, 3);
	/** Ticks given to the hoppers: two of their 8-tick cooldowns. */
	private static final int HOPPER_WAIT = 16;
	/** Ticks given to a trade-o-mat to trade: it tries every tick. */
	private static final int TRADE_WAIT = 2;

	/**
	 * The first player to open a new safe becomes its owner and sees the large chest screen;
	 * another player is refused; sneaking, even the owner is not let in; the owner opens it again.
	 */
	@GameTest
	public void safeOpensOnlyForItsOwner(GameTestHelper helper) {
		helper.setBlock(SAFE, Ic2Personal.PERSONAL_SAFE);
		PersonalSafeBlockEntity safe = helper.getBlockEntity(SAFE, PersonalSafeBlockEntity.class);
		ServerPlayer owner = player(helper);
		ServerPlayer other = player(helper);
		check(helper, safe.owner() == null, "a new safe has an owner");

		helper.useBlock(SAFE, owner);
		check(helper, owner.getUUID().equals(safe.owner()), "owner " + safe.owner());
		check(helper, owner.getScoreboardName().equals(safe.ownerName()), "owner name " + safe.ownerName());
		check(helper, owner.containerMenu instanceof ChestMenu menu && menu.getContainer() == safe, "the owner's screen " + owner.containerMenu);
		owner.closeContainer();

		helper.useBlock(SAFE, other);
		check(helper, other.containerMenu == other.inventoryMenu, "the other player opened " + other.containerMenu);
		check(helper, owner.getUUID().equals(safe.owner()), "the owner changed to " + safe.owner());

		owner.setShiftKeyDown(true);
		helper.useBlock(SAFE, owner);
		check(helper, owner.containerMenu == owner.inventoryMenu, "sneaking opened " + owner.containerMenu);
		owner.setShiftKeyDown(false);

		helper.useBlock(SAFE, owner);
		check(helper, owner.containerMenu instanceof ChestMenu menu && menu.getRowCount() == 6, "the owner's second screen " + owner.containerMenu);
		owner.closeContainer();

		remove(helper, owner, other);
		helper.succeed();
	}

	/** An operator of the server who is not the owner opens the safe and leaves the owner as it was. */
	@GameTest
	public void operatorOpensASafeOwnedByAnother(GameTestHelper helper) {
		helper.setBlock(SAFE, Ic2Personal.PERSONAL_SAFE);
		PersonalSafeBlockEntity safe = helper.getBlockEntity(SAFE, PersonalSafeBlockEntity.class);
		ServerPlayer owner = player(helper);
		ServerPlayer operator = player(helper);
		helper.useBlock(SAFE, owner);
		owner.closeContainer();
		PlayerList players = helper.getLevel().getServer().getPlayerList();
		check(helper, !PersonalBlock.isOwner(operator, safe.owner()), "a plain player counts as the owner");
		players.op(operator.nameAndId(), Optional.of(LevelBasedPermissionSet.GAMEMASTER), Optional.empty());
		try {
			check(helper, PersonalBlock.isOwner(operator, safe.owner()), "the operator does not count as the owner");
			helper.useBlock(SAFE, operator);
			check(helper, operator.containerMenu instanceof ChestMenu menu && menu.getContainer() == safe, "the operator's screen " + operator.containerMenu);
			operator.closeContainer();
			check(helper, owner.getUUID().equals(safe.owner()), "the owner changed to " + safe.owner());
		} finally {
			players.deop(operator.nameAndId());
		}
		remove(helper, owner, operator);
		helper.succeed();
	}

	/** The owner's account id and name are saved with the content and read back; a safe nobody opened reads back with no owner. */
	@GameTest
	public void safeKeepsItsOwnerAcrossSaveAndLoad(GameTestHelper helper) {
		helper.setBlock(SAFE, Ic2Personal.PERSONAL_SAFE);
		PersonalSafeBlockEntity safe = helper.getBlockEntity(SAFE, PersonalSafeBlockEntity.class);
		CompoundTag unowned = safe.saveWithoutMetadata(helper.getLevel().registryAccess());
		PersonalSafeBlockEntity bare = reload(helper, unowned);
		check(helper, bare.owner() == null && bare.ownerName().isEmpty(), "an unowned safe read back owned by " + bare.owner() + " " + bare.ownerName());

		ServerPlayer owner = player(helper);
		helper.useBlock(SAFE, owner);
		owner.closeContainer();
		safe.setItem(5, new ItemStack(Items.DIAMOND, 3));
		CompoundTag tag = safe.saveWithoutMetadata(helper.getLevel().registryAccess());
		PersonalSafeBlockEntity loaded = reload(helper, tag);
		check(helper, owner.getUUID().equals(loaded.owner()), "owner read back " + loaded.owner());
		check(helper, owner.getScoreboardName().equals(loaded.ownerName()), "owner name read back " + loaded.ownerName());
		check(helper, loaded.getItem(5).is(Items.DIAMOND) && loaded.getItem(5).getCount() == 3, "slot 5 read back " + loaded.getItem(5));
		remove(helper, owner);
		helper.succeed();
	}

	private static PersonalSafeBlockEntity reload(GameTestHelper helper, CompoundTag tag) {
		PersonalSafeBlockEntity loaded = new PersonalSafeBlockEntity(helper.absolutePos(SAFE), helper.getBlockState(SAFE));
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		return loaded;
	}

	/**
	 * The owner's wrench leaves a safe with something inside where it is, at no cost; emptied, the
	 * safe comes out whole for the owner. Another player's wrench never takes it out.
	 */
	@GameTest
	public void wrenchRefusesANonEmptySafe(GameTestHelper helper) {
		helper.setBlock(SAFE, Ic2Personal.PERSONAL_SAFE);
		PersonalSafeBlockEntity safe = helper.getBlockEntity(SAFE, PersonalSafeBlockEntity.class);
		ServerPlayer owner = player(helper);
		ServerPlayer other = player(helper);
		helper.useBlock(SAFE, owner);
		owner.closeContainer();
		safe.setItem(0, new ItemStack(Items.DIAMOND));

		ItemStack wrench = new ItemStack(Ic2Tools.WRENCH);
		owner.setItemInHand(InteractionHand.MAIN_HAND, wrench);
		InteractionResult full = wrench(helper, wrench, owner);
		check(helper, full == InteractionResult.PASS, "a non-empty safe: " + full);
		helper.assertBlockPresent(Ic2Personal.PERSONAL_SAFE, SAFE);
		check(helper, wrench.getDamageValue() == 0, "the refused wrench paid " + wrench.getDamageValue());

		safe.removeItemNoUpdate(0);
		ItemStack otherWrench = new ItemStack(Ic2Tools.WRENCH);
		other.setItemInHand(InteractionHand.MAIN_HAND, otherWrench);
		InteractionResult stranger = wrench(helper, otherWrench, other);
		check(helper, stranger == InteractionResult.PASS, "another player's wrench: " + stranger);
		helper.assertBlockPresent(Ic2Personal.PERSONAL_SAFE, SAFE);
		check(helper, otherWrench.getDamageValue() == 0, "another player's wrench paid " + otherWrench.getDamageValue());

		InteractionResult empty = wrench(helper, wrench, owner);
		check(helper, empty == InteractionResult.SUCCESS, "the owner's wrench on the empty safe: " + empty);
		helper.assertBlockPresent(Blocks.AIR, SAFE);
		helper.assertItemEntityPresent(Ic2Personal.PERSONAL_SAFE_ITEM, SAFE, 2.0);

		remove(helper, owner, other);
		helper.succeed();
	}

	/**
	 * Another player's wrench on an empty safe, used as a click on the block: the wrench does nothing
	 * and pays nothing, the safe stays its owner's and does not open. The client, which cannot know
	 * the owner, does not swing the arm for a personal block; for any other block it does.
	 */
	@GameTest
	public void strangerWrenchOnASafeDoesNotRemoveIt(GameTestHelper helper) {
		helper.setBlock(SAFE, Ic2Personal.PERSONAL_SAFE);
		PersonalSafeBlockEntity safe = helper.getBlockEntity(SAFE, PersonalSafeBlockEntity.class);
		ServerPlayer owner = player(helper);
		ServerPlayer stranger = player(helper);
		helper.useBlock(SAFE, owner);
		owner.closeContainer();

		ItemStack wrench = new ItemStack(Ic2Tools.WRENCH);
		stranger.setItemInHand(InteractionHand.MAIN_HAND, wrench);
		InteractionResult result = wrench(helper, wrench, stranger);
		check(helper, !(result instanceof InteractionResult.Success), "the stranger's wrench: " + result);
		helper.useBlock(SAFE, stranger);
		helper.assertBlockPresent(Ic2Personal.PERSONAL_SAFE, SAFE);
		check(helper, wrench.getDamageValue() == 0, "the stranger's wrench paid " + wrench.getDamageValue());
		check(helper, stranger.containerMenu == stranger.inventoryMenu, "the stranger opened " + stranger.containerMenu);
		check(helper, owner.getUUID().equals(safe.owner()), "the owner changed to " + safe.owner());

		check(helper, WrenchItem.clientAnswer(helper.getBlockState(SAFE)) == InteractionResult.CONSUME, "the client swings the arm on a safe");
		check(helper, WrenchItem.clientAnswer(Ic2Personal.TRADE_O_MAT.defaultBlockState()) == InteractionResult.CONSUME, "the client swings the arm on a trade-o-mat");
		check(helper, WrenchItem.clientAnswer(Ic2Crops.CROPMATRON.defaultBlockState()) == InteractionResult.SUCCESS, "the client does not swing the arm on a crop-matron");
		remove(helper, owner, stranger);
		helper.succeed();
	}

	/**
	 * On a safe and on a trade-o-mat, the server swings the arm of the owner whose wrench takes the
	 * block out, since the client did not; a stranger's refused wrench swings nothing.
	 */
	@GameTest
	public void ownerWrenchSwingsTheArmOnAPersonalBlock(GameTestHelper helper) {
		for (Block block : List.of(Ic2Personal.PERSONAL_SAFE, Ic2Personal.TRADE_O_MAT)) {
			helper.setBlock(SAFE, block);
			ServerPlayer owner = player(helper);
			ServerPlayer stranger = player(helper);
			helper.useBlock(SAFE, owner);
			owner.closeContainer();
			for (ServerPlayer player : List.of(owner, stranger)) {
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ic2Tools.WRENCH));
				check(helper, !player.isSwinging(), block + ": an arm swings before the wrench");
			}

			wrench(helper, stranger.getMainHandItem(), stranger);
			helper.assertBlockPresent(block, SAFE);
			check(helper, !stranger.isSwinging(), block + ": the stranger's arm swings");

			wrench(helper, owner.getMainHandItem(), owner);
			helper.assertBlockPresent(Blocks.AIR, SAFE);
			check(helper, owner.isSwinging(), block + ": the owner's arm does not swing");
			remove(helper, owner, stranger);
		}
		helper.succeed();
	}

	/**
	 * A hopper above the safe keeps its item, and a hopper below takes nothing out: no side of the
	 * safe is open to them.
	 */
	@GameTest
	public void hopperCannotReachTheSafe(GameTestHelper helper) {
		helper.setBlock(SAFE, Ic2Personal.PERSONAL_SAFE);
		PersonalSafeBlockEntity safe = helper.getBlockEntity(SAFE, PersonalSafeBlockEntity.class);
		safe.setItem(0, new ItemStack(Items.DIAMOND));
		helper.setBlock(SAFE.above(), Blocks.HOPPER);
		helper.setBlock(SAFE.below(), Blocks.HOPPER);
		HopperBlockEntity above = helper.getBlockEntity(SAFE.above(), HopperBlockEntity.class);
		HopperBlockEntity below = helper.getBlockEntity(SAFE.below(), HopperBlockEntity.class);
		above.setItem(0, new ItemStack(Items.COBBLESTONE));
		helper.runAfterDelay(HOPPER_WAIT, () -> {
			check(helper, above.getItem(0).is(Items.COBBLESTONE), "the hopper above lost its item");
			check(helper, below.isEmpty(), "the hopper below took " + below.getItem(0));
			check(helper, safe.getItem(0).is(Items.DIAMOND), "the safe's slot 0 holds " + safe.getItem(0));
			for (int slot = 1; slot < PersonalSafeBlockEntity.SLOTS; slot++) {
				check(helper, safe.getItem(slot).isEmpty(), "the safe's slot " + slot + " holds " + safe.getItem(slot));
			}
			helper.succeed();
		});
	}

	/**
	 * An IC2 explosion of power 5.5 inside a dirt box, beside the safe: the dirt around the centre
	 * goes, the safe and what it holds stay.
	 */
	@GameTest
	public void safeSurvivesAnExplosionBesideIt(GameTestHelper helper) {
		for (int x = 0; x <= 6; x++) {
			for (int y = 1; y <= 7; y++) {
				for (int z = 0; z <= 6; z++) {
					helper.setBlock(new BlockPos(x, y, z), Blocks.DIRT);
				}
			}
		}
		BlockPos beside = BLAST.east();
		helper.setBlock(beside, Ic2Personal.PERSONAL_SAFE);
		helper.getBlockEntity(beside, PersonalSafeBlockEntity.class).setItem(0, new ItemStack(Items.DIAMOND));
		BlockPos at = helper.absolutePos(BLAST);
		Ic2Explosives.explode(helper.getLevel(), readAs(at.getX()), readAs(at.getY()), readAs(at.getZ()), 5.5F, 1.0F);
		helper.assertBlockPresent(Blocks.AIR, BLAST);
		helper.assertBlockPresent(Blocks.AIR, BLAST.west());
		helper.assertBlockPresent(Ic2Personal.PERSONAL_SAFE, beside);
		PersonalSafeBlockEntity safe = helper.getBlockEntity(beside, PersonalSafeBlockEntity.class);
		check(helper, safe.getItem(0).is(Items.DIAMOND), "the safe holds " + safe.getItem(0));
		helper.assertItemEntityNotPresent(Ic2Personal.PERSONAL_SAFE_ITEM, beside, 5.0);
		helper.succeed();
	}

	/**
	 * Two coins buy one diamond, ten coins are paid, and the chest beside the machine holds three
	 * diamonds: three trades in one tick, limited by the stock. Four coins stay in the payment slot,
	 * three diamonds come out, six coins go into the chest, the counter reads three and the stock
	 * none; the counter is saved.
	 */
	@GameTest
	public void tradeOMatSwapsPaymentForGoodsFromTheChestBesideIt(GameTestHelper helper) {
		helper.setBlock(SAFE, Ic2Personal.TRADE_O_MAT);
		helper.setBlock(SAFE.east(), Blocks.CHEST);
		TradeOMatBlockEntity machine = helper.getBlockEntity(SAFE, TradeOMatBlockEntity.class);
		ChestBlockEntity chest = helper.getBlockEntity(SAFE.east(), ChestBlockEntity.class);
		chest.setItem(4, new ItemStack(Items.DIAMOND, 3));
		machine.setItem(TradeRule.DEMAND, new ItemStack(Ic2Personal.COIN, 2));
		machine.setItem(TradeRule.OFFER, new ItemStack(Items.DIAMOND));
		machine.setItem(TradeRule.PAYMENT, new ItemStack(Ic2Personal.COIN, 10));
		helper.runAfterDelay(TRADE_WAIT, () -> {
			check(helper, machine.getItem(TradeRule.PAYMENT).is(Ic2Personal.COIN) && machine.getItem(TradeRule.PAYMENT).getCount() == 4,
					"payment left " + machine.getItem(TradeRule.PAYMENT));
			check(helper, machine.getItem(TradeRule.GOODS).is(Items.DIAMOND) && machine.getItem(TradeRule.GOODS).getCount() == 3,
					"goods " + machine.getItem(TradeRule.GOODS));
			check(helper, machine.getItem(TradeRule.DEMAND).getCount() == 2 && machine.getItem(TradeRule.OFFER).getCount() == 1,
					"the samples changed");
			check(helper, chest.countItem(Items.DIAMOND) == 0, "the chest kept " + chest.countItem(Items.DIAMOND) + " diamonds");
			check(helper, chest.countItem(Ic2Personal.COIN) == 6, "the chest got " + chest.countItem(Ic2Personal.COIN) + " coins");
			check(helper, machine.totalTrades() == 3, "trades " + machine.totalTrades());
			check(helper, machine.stock() == 0, "stock " + machine.stock());
			CompoundTag tag = machine.saveWithoutMetadata(helper.getLevel().registryAccess());
			TradeOMatBlockEntity loaded = new TradeOMatBlockEntity(helper.absolutePos(SAFE), helper.getBlockState(SAFE));
			loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
			check(helper, loaded.totalTrades() == 3, "trades read back " + loaded.totalTrades());
			check(helper, loaded.getItem(TradeRule.GOODS).getCount() == 3, "goods read back " + loaded.getItem(TradeRule.GOODS));
			helper.succeed();
		});
	}

	/**
	 * A safe of another owner beside the machine is no stock: nothing is traded from it. A safe of
	 * the machine's own owner on the other side is, and the trade comes from that one.
	 */
	@GameTest
	public void tradeOMatIgnoresASafeOfAnotherOwner(GameTestHelper helper) {
		helper.setBlock(SAFE, Ic2Personal.TRADE_O_MAT);
		helper.setBlock(SAFE.west(), Ic2Personal.PERSONAL_SAFE);
		TradeOMatBlockEntity machine = helper.getBlockEntity(SAFE, TradeOMatBlockEntity.class);
		PersonalSafeBlockEntity foreign = helper.getBlockEntity(SAFE.west(), PersonalSafeBlockEntity.class);
		ServerPlayer owner = player(helper);
		ServerPlayer other = player(helper);
		check(helper, machine.canAccess(owner), "the first user is not the owner");
		check(helper, foreign.canAccess(other), "the other player did not claim the safe");
		foreign.setItem(0, new ItemStack(Items.DIAMOND, 5));
		machine.setItem(TradeRule.DEMAND, new ItemStack(Ic2Personal.COIN, 1));
		machine.setItem(TradeRule.OFFER, new ItemStack(Items.DIAMOND));
		machine.setItem(TradeRule.PAYMENT, new ItemStack(Ic2Personal.COIN, 2));
		helper.runAfterDelay(TRADE_WAIT, () -> {
			check(helper, machine.getItem(TradeRule.PAYMENT).getCount() == 2, "paid from a foreign safe: " + machine.getItem(TradeRule.PAYMENT));
			check(helper, machine.getItem(TradeRule.GOODS).isEmpty(), "goods from a foreign safe: " + machine.getItem(TradeRule.GOODS));
			check(helper, foreign.getItem(0).getCount() == 5, "the foreign safe lost diamonds: " + foreign.getItem(0));
			helper.setBlock(SAFE.east(), Ic2Personal.PERSONAL_SAFE);
			PersonalSafeBlockEntity own = helper.getBlockEntity(SAFE.east(), PersonalSafeBlockEntity.class);
			check(helper, own.canAccess(owner), "the owner did not claim the second safe");
			own.setItem(0, new ItemStack(Items.DIAMOND, 5));
			helper.runAfterDelay(TRADE_WAIT, () -> {
				check(helper, machine.getItem(TradeRule.GOODS).getCount() == 2, "goods from the owner's safe: " + machine.getItem(TradeRule.GOODS));
				check(helper, own.getItem(0).getCount() == 3, "the owner's safe holds " + own.getItem(0));
				check(helper, foreign.getItem(0).getCount() == 5, "the foreign safe holds " + foreign.getItem(0));
				remove(helper, owner, other);
				helper.succeed();
			});
		});
	}

	/** Only the owner's wrench takes the machine out; a customer's wrench leaves it, at no cost. */
	@GameTest
	public void tradeOMatLeavesOnlyForItsOwnersWrench(GameTestHelper helper) {
		helper.setBlock(SAFE, Ic2Personal.TRADE_O_MAT);
		TradeOMatBlockEntity machine = helper.getBlockEntity(SAFE, TradeOMatBlockEntity.class);
		ServerPlayer owner = player(helper);
		ServerPlayer other = player(helper);
		check(helper, machine.canAccess(owner), "the first user is not the owner");
		ItemStack otherWrench = new ItemStack(Ic2Tools.WRENCH);
		other.setItemInHand(InteractionHand.MAIN_HAND, otherWrench);
		InteractionResult stranger = wrench(helper, otherWrench, other);
		check(helper, stranger == InteractionResult.PASS, "a customer's wrench: " + stranger);
		helper.assertBlockPresent(Ic2Personal.TRADE_O_MAT, SAFE);
		check(helper, otherWrench.getDamageValue() == 0, "a customer's wrench paid " + otherWrench.getDamageValue());
		ItemStack wrench = new ItemStack(Ic2Tools.WRENCH);
		owner.setItemInHand(InteractionHand.MAIN_HAND, wrench);
		InteractionResult removed = wrench(helper, wrench, owner);
		check(helper, removed == InteractionResult.SUCCESS, "the owner's wrench: " + removed);
		helper.assertBlockPresent(Blocks.AIR, SAFE);
		helper.assertItemEntityPresent(Ic2Personal.TRADE_O_MAT_ITEM, SAFE, 2.0);
		remove(helper, owner, other);
		helper.succeed();
	}

	/**
	 * The owner opens the owner's screen and a customer the customer's, which counts the stock
	 * beside the machine. No click of the customer takes, throws, swaps or replaces a sample; the
	 * owner picks a sample up.
	 */
	@GameTest
	public void customerCannotTakeTheDisplaySamples(GameTestHelper helper) {
		helper.setBlock(SAFE, Ic2Personal.TRADE_O_MAT);
		helper.setBlock(SAFE.east(), Blocks.CHEST);
		TradeOMatBlockEntity machine = helper.getBlockEntity(SAFE, TradeOMatBlockEntity.class);
		helper.getBlockEntity(SAFE.east(), ChestBlockEntity.class).setItem(0, new ItemStack(Items.DIAMOND, 7));
		machine.setItem(TradeRule.DEMAND, new ItemStack(Ic2Personal.COIN, 2));
		machine.setItem(TradeRule.OFFER, new ItemStack(Items.DIAMOND));
		ServerPlayer owner = player(helper);
		ServerPlayer customer = player(helper);

		helper.useBlock(SAFE, owner);
		check(helper, owner.containerMenu instanceof TradeOMatMenu menu && menu.owner(), "the owner's screen " + owner.containerMenu);
		owner.closeContainer();

		customer.getInventory().setItem(0, new ItemStack(Items.DIRT));
		helper.useBlock(SAFE, customer);
		if (!(customer.containerMenu instanceof TradeOMatMenu menu) || menu.owner()) {
			throw helper.assertionException(Component.literal("the customer's screen " + customer.containerMenu));
		}
		check(helper, menu.stock() == 7, "stock shown " + menu.stock());
		for (int slot : new int[] {TradeRule.DEMAND, TradeRule.OFFER}) {
			for (ContainerInput input : new ContainerInput[] {ContainerInput.PICKUP, ContainerInput.QUICK_MOVE, ContainerInput.THROW,
					ContainerInput.SWAP, ContainerInput.PICKUP_ALL}) {
				menu.clicked(slot, 0, input, customer);
				check(helper, menu.getCarried().isEmpty(), input + " on sample " + slot + " carried " + menu.getCarried());
			}
			menu.setCarried(new ItemStack(Items.COBBLESTONE));
			menu.clicked(slot, 0, ContainerInput.PICKUP, customer);
			check(helper, menu.getCarried().is(Items.COBBLESTONE), "the cobblestone went into sample " + slot);
			menu.setCarried(ItemStack.EMPTY);
		}
		check(helper, machine.getItem(TradeRule.DEMAND).is(Ic2Personal.COIN) && machine.getItem(TradeRule.DEMAND).getCount() == 2,
				"demand sample " + machine.getItem(TradeRule.DEMAND));
		check(helper, machine.getItem(TradeRule.OFFER).is(Items.DIAMOND) && machine.getItem(TradeRule.OFFER).getCount() == 1,
				"offer sample " + machine.getItem(TradeRule.OFFER));
		check(helper, customer.getInventory().countItem(Ic2Personal.COIN) == 0 && customer.getInventory().countItem(Items.DIAMOND) == 0,
				"the customer got a sample");
		check(helper, customer.getInventory().getItem(0).is(Items.DIRT), "the hotbar's dirt was swapped");
		helper.assertItemEntityNotPresent(Ic2Personal.COIN, SAFE, 3.0);
		helper.assertItemEntityNotPresent(Items.DIAMOND, SAFE, 3.0);
		customer.closeContainer();

		helper.useBlock(SAFE, owner);
		if (!(owner.containerMenu instanceof TradeOMatMenu ownerMenu)) {
			throw helper.assertionException(Component.literal("the owner's second screen " + owner.containerMenu));
		}
		ownerMenu.clicked(TradeRule.DEMAND, 0, ContainerInput.PICKUP, owner);
		check(helper, ownerMenu.getCarried().is(Ic2Personal.COIN) && machine.getItem(TradeRule.DEMAND).isEmpty(),
				"the owner could not pick the demand sample up: carried " + ownerMenu.getCarried());
		owner.closeContainer();
		remove(helper, owner, customer);
		helper.succeed();
	}

	/**
	 * Hoppers on the trade-o-mat: the one above and the one beside it pointing in put their
	 * cobblestone into the payment slot only; the one below takes the goods and nothing else. The
	 * samples are reached by none. No stock is beside it (a hopper is too small), so nothing trades.
	 */
	@GameTest
	public void tradeOMatHopperFacesReachOnlyPaymentAndGoods(GameTestHelper helper) {
		helper.setBlock(SAFE, Ic2Personal.TRADE_O_MAT);
		TradeOMatBlockEntity machine = helper.getBlockEntity(SAFE, TradeOMatBlockEntity.class);
		machine.setItem(TradeRule.DEMAND, new ItemStack(Items.DIRT));
		machine.setItem(TradeRule.OFFER, new ItemStack(Items.DIAMOND));
		machine.setItem(TradeRule.GOODS, new ItemStack(Items.EMERALD, 2));
		helper.setBlock(SAFE.above(), Blocks.HOPPER);
		helper.setBlock(SAFE.west(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
		helper.setBlock(SAFE.below(), Blocks.HOPPER);
		HopperBlockEntity above = helper.getBlockEntity(SAFE.above(), HopperBlockEntity.class);
		HopperBlockEntity beside = helper.getBlockEntity(SAFE.west(), HopperBlockEntity.class);
		HopperBlockEntity below = helper.getBlockEntity(SAFE.below(), HopperBlockEntity.class);
		above.setItem(0, new ItemStack(Items.COBBLESTONE));
		beside.setItem(0, new ItemStack(Items.COBBLESTONE));
		helper.runAfterDelay(HOPPER_WAIT, () -> {
			check(helper, above.isEmpty() && beside.isEmpty(), "a hopper kept its cobblestone: above " + above.getItem(0) + ", beside " + beside.getItem(0));
			ItemStack payment = machine.getItem(TradeRule.PAYMENT);
			check(helper, payment.is(Items.COBBLESTONE) && payment.getCount() == 2, "payment slot " + payment);
			check(helper, machine.getItem(TradeRule.GOODS).isEmpty(), "goods left " + machine.getItem(TradeRule.GOODS));
			check(helper, below.countItem(Items.EMERALD) == 2, "the hopper below took " + below.countItem(Items.EMERALD) + " emeralds");
			check(helper, below.countItem(Items.COBBLESTONE) == 0 && below.countItem(Items.DIRT) == 0 && below.countItem(Items.DIAMOND) == 0,
					"the hopper below took something besides the goods");
			check(helper, machine.getItem(TradeRule.DEMAND).is(Items.DIRT) && machine.getItem(TradeRule.OFFER).is(Items.DIAMOND),
					"a sample moved: " + machine.getItem(TradeRule.DEMAND) + ", " + machine.getItem(TradeRule.OFFER));
			helper.succeed();
		});
	}

	/**
	 * A coordinate the IC2 explosion reads as block {@code block}: it truncates toward zero, so a
	 * negative block is read from half a block below it.
	 */
	private static double readAs(int block) {
		return block >= 0 ? block + 0.5 : block - 0.5;
	}

	private static InteractionResult wrench(GameTestHelper helper, ItemStack wrench, ServerPlayer player) {
		return Ic2Tools.WRENCH.wrench(wrench, helper.getLevel(), helper.absolutePos(SAFE), player, InteractionHand.MAIN_HAND, Direction.UP);
	}

	/** A test player in survival, with a connection, so that screens open. */
	static ServerPlayer player(GameTestHelper helper) {
		@SuppressWarnings("removal")
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		return player;
	}

	private static void remove(GameTestHelper helper, ServerPlayer... players) {
		for (ServerPlayer player : players) {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
	}
}
