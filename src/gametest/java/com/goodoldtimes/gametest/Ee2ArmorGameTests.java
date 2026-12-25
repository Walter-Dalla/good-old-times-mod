package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.ee2.Ee2Armor;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Elements;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.KleinStarItem;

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
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;

/** In-world checks of the armour of Equivalent Exchange 2. */
public class Ee2ArmorGameTests {
	private static final float EPS = 1.0E-4F;
	private static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
	private static final List<Item> DARK = List.of(Ee2Armor.DARK_MATTER_HELMET, Ee2Armor.DARK_MATTER_CHESTPLATE, Ee2Armor.DARK_MATTER_LEGGINGS,
			Ee2Armor.DARK_MATTER_BOOTS);
	private static final List<Item> RED_PLUS = List.of(Ee2Armor.ABYSS_HELMET, Ee2Armor.INFERNAL_ARMOR, Ee2Armor.GRAVITY_GREAVES, Ee2Armor.HURRICANE_BOOTS);

	/** A full dark set holds a hit of 20 whole and lets 1 of 21 through; it shows a full bar and does not wear. */
	@GameTest
	public void aDarkSetHoldsTwenty(GameTestHelper helper) {
		DamageSource cactus = helper.getLevel().damageSources().cactus();
		Player held = wearing(helper, DARK);
		check(helper, held.getArmorValue() == 20, "armour shown " + held.getArmorValue());
		takes(helper, held, cactus, 20.0F, 0.0F);
		takes(helper, wearing(helper, DARK), cactus, 21.0F, 1.0F);
		for (EquipmentSlot slot : SLOTS) {
			check(helper, !held.getItemBySlot(slot).isDamageableItem(), slot + " can wear");
			check(helper, !held.getItemBySlot(slot).isEnchantable(), slot + " can be enchanted");
		}
		helper.succeed();
	}

	/** The void, drowning and hunger pass the game's armour, and a full set holds them all the same. */
	@GameTest
	public void aRedPlusSetHoldsTheVoid(GameTestHelper helper) {
		var sources = helper.getLevel().damageSources();
		for (DamageSource source : List.of(sources.fellOutOfWorld(), sources.drown(), sources.starve())) {
			takes(helper, wearing(helper, RED_PLUS), source, 50.0F, 0.0F);
			takes(helper, wearing(helper, RED_PLUS), source, 51.0F, 1.0F);
		}
		helper.succeed();
	}

	/** On a fall the boots hold 0.2 of a point, and the other three pieces 0.8 of the rest. */
	@GameTest
	public void theBootsHoldLittleOfAFall(GameTestHelper helper) {
		DamageSource fall = helper.getLevel().damageSources().fall();
		Player boots = helper.makeMockPlayer(GameType.SURVIVAL);
		boots.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ee2Armor.DARK_MATTER_BOOTS));
		takes(helper, boots, fall, 10.0F, 9.8F);
		takes(helper, wearing(helper, DARK), fall, 10.0F, 9.8F * 0.2F);
		helper.succeed();
	}

	/** The points a piece shows hold nothing: the chestplate holds 0.3 of a hit with its armour attribute and without it. */
	@GameTest
	public void theShownPointsHoldNothing(GameTestHelper helper) {
		DamageSource cactus = helper.getLevel().damageSources().cactus();
		for (boolean shown : new boolean[] {true, false}) {
			ItemStack chestplate = new ItemStack(Ee2Armor.DARK_MATTER_CHESTPLATE);
			if (!shown) {
				chestplate.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
			}
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setItemSlot(EquipmentSlot.CHEST, chestplate);
			applyAttributes(player);
			check(helper, player.getArmorValue() == (shown ? 6 : 0), "armour shown " + player.getArmorValue());
			takes(helper, player, cactus, 10.0F, 7.0F);
		}
		helper.succeed();
	}

	/** The upgrade asks for a full Klein Star Omega and for rings that are switched off. */
	@GameTest
	public void theUpgradeAsksForAFullStar(GameTestHelper helper) {
		long full = Ee2Klein.KLEIN_STAR_OMEGA.capacity();
		check(helper, boots(helper, full, false).is(Ee2Armor.HURRICANE_BOOTS), "a full star does not make the boots");
		check(helper, boots(helper, full - 1, false).isEmpty(), "a star one point short makes the boots");
		check(helper, boots(helper, full, true).isEmpty(), "a ring switched on makes the boots");
		helper.succeed();
	}

	private static ItemStack boots(GameTestHelper helper, long points, boolean active) {
		ItemStack star = new ItemStack(Ee2Klein.KLEIN_STAR_OMEGA);
		KleinStarItem.setPoints(star, points);
		ItemStack ring = new ItemStack(Ee2Elements.SWIFTWOLFS_RENDING_GALE);
		if (active) {
			ring.set(Ee2Components.ACTIVE, true);
		}
		CraftingInput grid = CraftingInput.of(2, 2, List.of(new ItemStack(Ee2Armor.RED_MATTER_BOOTS), star, ring,
				new ItemStack(Ee2Elements.SWIFTWOLFS_RENDING_GALE)));
		return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel())
				.map(recipe -> recipe.value().assemble(grid)).orElse(ItemStack.EMPTY);
	}

	/** A survival player in the four pieces, helmet first. */
	private static Player wearing(GameTestHelper helper, List<Item> set) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		for (int i = 0; i < SLOTS.size(); i++) {
			player.setItemSlot(SLOTS.get(i), new ItemStack(set.get(i)));
		}
		applyAttributes(player);
		return player;
	}

	/** What the game's equipment check does for a player who ticks, which a mock one does not. */
	private static void applyAttributes(Player player) {
		for (EquipmentSlot slot : SLOTS) {
			player.getItemBySlot(slot).getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
					.forEach(slot, (attribute, modifier) -> player.getAttribute(attribute).addTransientModifier(modifier));
		}
	}

	private static void takes(GameTestHelper helper, Player player, DamageSource source, float hit, float expected) {
		float before = player.getHealth();
		player.hurtServer(helper.getLevel(), source, hit);
		float taken = before - player.getHealth();
		check(helper, Math.abs(taken - expected) < EPS, "took " + taken + " of " + hit + " from " + source.getMsgId() + ", not " + expected);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
