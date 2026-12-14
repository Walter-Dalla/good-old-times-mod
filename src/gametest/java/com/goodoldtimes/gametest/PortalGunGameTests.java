package com.goodoldtimes.gametest;

import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.portalgun.PortalGunItem;
import com.goodoldtimes.portalgun.rule.GunRule;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** In-world checks of Portal Gun. */
public class PortalGunGameTests {
	/**
	 * A single blue gun in slot 5 and a single orange gun in slot 2: one inventory tick leaves a
	 * plain gun of the default channel that last fired blue in slot 2, and slot 5 empty.
	 */
	@GameTest
	public void singleGunsMergeInTheInventory(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(5, single(PortalColour.BLUE));
		player.getInventory().setItem(2, single(PortalColour.ORANGE));
		player.getInventory().tick();
		ItemStack merged = player.getInventory().getItem(2);
		check(helper, merged.is(PortalGun.PORTAL_GUN), "slot 2 holds " + merged);
		check(helper, PortalGunItem.channel(merged) == PortalChannel.DEF, "merged channel " + PortalGunItem.channel(merged));
		check(helper, PortalGunItem.single(merged) == GunRule.Single.NONE, "merged gun is single " + PortalGunItem.single(merged));
		check(helper, PortalGunItem.last(merged) == PortalColour.BLUE, "merged last colour " + PortalGunItem.last(merged));
		check(helper, player.getInventory().getItem(5).isEmpty(), "slot 5 holds " + player.getInventory().getItem(5));
		helper.succeed();
	}

	/** A single blue gun with no orange one beside it stays as it is. */
	@GameTest
	public void oneSingleGunStaysAsItIs(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(3, single(PortalColour.BLUE));
		player.getInventory().tick();
		ItemStack gun = player.getInventory().getItem(3);
		check(helper, gun.is(PortalGun.PORTAL_GUN), "slot 3 holds " + gun);
		check(helper, PortalGunItem.single(gun) == GunRule.Single.BLUE, "the gun became single " + PortalGunItem.single(gun));
		check(helper, PortalGunItem.last(gun) == PortalColour.BLUE, "last colour " + PortalGunItem.last(gun));
		helper.succeed();
	}

	/** The single gun of {@code colour}, as the furnace makes it. */
	private static ItemStack single(PortalColour colour) {
		ItemStack stack = new ItemStack(PortalGun.PORTAL_GUN);
		stack.set(PortalGun.SINGLE, GunRule.Single.of(colour));
		stack.set(PortalGun.LAST, colour);
		return stack;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
