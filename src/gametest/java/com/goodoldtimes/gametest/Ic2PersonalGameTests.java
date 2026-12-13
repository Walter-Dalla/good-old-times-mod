package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.Ic2MachineGameTests.check;

import com.goodoldtimes.ic2.Ic2Personal;
import com.goodoldtimes.ic2.PersonalSafeBlockEntity;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.GameType;

/**
 * In-world checks of the IndustrialCraft 2 personal area
 * ({@code docs/modpack/industrialcraft-2-pessoais.md}).
 */
public class Ic2PersonalGameTests {
	/** Where the safe stands. */
	private static final BlockPos SAFE = new BlockPos(3, 2, 3);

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
