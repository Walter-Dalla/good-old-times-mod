package com.goodoldtimes.gametest;

import com.goodoldtimes.ic2.Ic2Armor;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** In-world checks of the IndustrialCraft 2 armour. */
public class Ic2ArmorGameTests {
	/**
	 * A fall of 5 is held whole by the rubber boots, which lose (5 + 1) / 2 = 3 durability; a fall of
	 * 10 is held for 8.75, so 1.25 gets through and the boots lose (8 + 1) / 2 = 4. A hit that is
	 * not a fall goes through untouched and leaves the boots as they were.
	 */
	@GameTest
	public void rubberBootsAbsorbAShortFall(GameTestHelper helper) {
		Player shortFall = wearing(helper, EquipmentSlot.FEET, new ItemStack(Ic2Armor.RUBBER_BOOTS));
		hurt(helper, shortFall, helper.getLevel().damageSources().fall(), 5.0F);
		check(helper, shortFall.getHealth() == 20.0F, "health after a short fall: " + shortFall.getHealth());
		int wear = shortFall.getItemBySlot(EquipmentSlot.FEET).getDamageValue();
		check(helper, wear == 3, "boots worn by " + wear);

		Player longFall = wearing(helper, EquipmentSlot.FEET, new ItemStack(Ic2Armor.RUBBER_BOOTS));
		hurt(helper, longFall, helper.getLevel().damageSources().fall(), 10.0F);
		check(helper, Math.abs(longFall.getHealth() - 18.75F) < 1.0E-4F, "health after a long fall: " + longFall.getHealth());
		wear = longFall.getItemBySlot(EquipmentSlot.FEET).getDamageValue();
		check(helper, wear == 4, "boots worn by " + wear);

		Player hit = wearing(helper, EquipmentSlot.FEET, new ItemStack(Ic2Armor.RUBBER_BOOTS));
		hurt(helper, hit, helper.getLevel().damageSources().generic(), 4.0F);
		check(helper, hit.getHealth() == 16.0F, "health after a plain hit: " + hit.getHealth());
		wear = hit.getItemBySlot(EquipmentSlot.FEET).getDamageValue();
		check(helper, wear == 0, "a plain hit wore the boots by " + wear);
		helper.succeed();
	}

	/** With nothing worn, a hit and a fall take what the game takes: all of it. */
	@GameTest
	public void damageHookLeavesAnUnarmouredPlayerAlone(GameTestHelper helper) {
		Player hit = helper.makeMockPlayer(GameType.SURVIVAL);
		hurt(helper, hit, helper.getLevel().damageSources().generic(), 4.0F);
		check(helper, hit.getHealth() == 16.0F, "health after a hit: " + hit.getHealth());
		Player fall = helper.makeMockPlayer(GameType.SURVIVAL);
		hurt(helper, fall, helper.getLevel().damageSources().fall(), 7.0F);
		check(helper, fall.getHealth() == 13.0F, "health after a fall: " + fall.getHealth());
		helper.succeed();
	}

	private static Player wearing(GameTestHelper helper, EquipmentSlot slot, ItemStack stack) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemSlot(slot, stack);
		return player;
	}

	private static void hurt(GameTestHelper helper, Player player, DamageSource source, float amount) {
		player.hurtServer(helper.getLevel(), source, amount);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
