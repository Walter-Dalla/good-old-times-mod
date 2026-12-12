package com.goodoldtimes.gametest;

import java.util.List;
import java.util.Map;

import com.goodoldtimes.ic2.Ic2Armor;
import com.goodoldtimes.ic2.Ic2Electric;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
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

	/**
	 * A charged nano suit holds a cactus hit of 10 (a source the game's armour counts) whole: the helmet holds 1.5 and pays 1 x 40 EU, the
	 * chestplate 4 x 40, the leggings 3 x 40, the boots 1 x 40. A charged chestplate alone holds 4
	 * of it; the other 6 go to the game's step, which does not count the chestplate's 8 shown points
	 * again, so the player takes 6.
	 */
	@GameTest
	public void chargedNanoSuitAbsorbsTheWholeHit(GameTestHelper helper) {
		Player suited = helper.makeMockPlayer(GameType.SURVIVAL);
		Map<EquipmentSlot, Item> suit = nanoSuit();
		suit.forEach((slot, item) -> suited.setItemSlot(slot, Ic2Electric.charged(item)));
		applyArmour(suited);
		check(helper, suited.getArmorValue() == 20, "armour shown " + suited.getArmorValue());
		hurt(helper, suited, helper.getLevel().damageSources().cactus(), 10.0F);
		check(helper, suited.getHealth() == 20.0F, "health in a charged suit: " + suited.getHealth());
		Map<EquipmentSlot, Integer> spent = Map.of(EquipmentSlot.HEAD, 40, EquipmentSlot.CHEST, 160, EquipmentSlot.LEGS, 120, EquipmentSlot.FEET, 40);
		spent.forEach((slot, eu) -> {
			int charge = Ic2Electric.charge(suited.getItemBySlot(slot));
			check(helper, charge == 100000 - eu, slot + " charge " + charge);
		});

		Player chest = wearing(helper, EquipmentSlot.CHEST, Ic2Electric.charged(Ic2Armor.NANO_CHESTPLATE));
		applyArmour(chest);
		hurt(helper, chest, helper.getLevel().damageSources().cactus(), 10.0F);
		check(helper, chest.getHealth() == 14.0F, "health with a charged chestplate: " + chest.getHealth());
		helper.succeed();
	}

	/** An empty nano suit holds nothing, spends nothing, and its shown armour does not reduce the hit either. */
	@GameTest
	public void emptyNanoSuitAbsorbsNothing(GameTestHelper helper) {
		Player suited = helper.makeMockPlayer(GameType.SURVIVAL);
		nanoSuit().forEach((slot, item) -> suited.setItemSlot(slot, new ItemStack(item)));
		applyArmour(suited);
		hurt(helper, suited, helper.getLevel().damageSources().cactus(), 10.0F);
		check(helper, suited.getHealth() == 10.0F, "health in an empty suit: " + suited.getHealth());
		for (EquipmentSlot slot : nanoSuit().keySet()) {
			check(helper, Ic2Electric.charge(suited.getItemBySlot(slot)) == 0, slot + " charge " + Ic2Electric.charge(suited.getItemBySlot(slot)));
		}
		helper.succeed();
	}

	private static Map<EquipmentSlot, Item> nanoSuit() {
		return Map.of(EquipmentSlot.HEAD, Ic2Armor.NANO_HELMET, EquipmentSlot.CHEST, Ic2Armor.NANO_CHESTPLATE,
				EquipmentSlot.LEGS, Ic2Armor.NANO_LEGGINGS, EquipmentSlot.FEET, Ic2Armor.NANO_BOOTS);
	}

	/**
	 * A mock player never ticks, so the game never moves its worn pieces' attributes onto it: this
	 * does, for the armour slots, as the game's equipment check would.
	 */
	private static void applyArmour(Player player) {
		for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
			ItemAttributeModifiers modifiers = player.getItemBySlot(slot).getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
			modifiers.forEach(slot, (attribute, modifier) -> player.getAttribute(attribute).addTransientModifier(modifier));
		}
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
