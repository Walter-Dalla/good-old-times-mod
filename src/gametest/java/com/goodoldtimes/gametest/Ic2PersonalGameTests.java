package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.Ic2MachineGameTests.check;

import java.util.Optional;

import com.goodoldtimes.ic2.Ic2Explosives;
import com.goodoldtimes.ic2.Ic2Personal;
import com.goodoldtimes.ic2.Ic2Tools;
import com.goodoldtimes.ic2.PersonalBlock;
import com.goodoldtimes.ic2.PersonalSafeBlockEntity;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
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
