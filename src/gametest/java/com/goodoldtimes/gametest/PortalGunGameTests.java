package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.portalgun.PortalGunItem;
import com.goodoldtimes.portalgun.rule.GunRule;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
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

	/**
	 * The recipes match a gun that only has its item defaults (no component patch): a fresh gun and
	 * light blue dye give the {@code coop_a} gun that last fired blue; a fresh gun with orange as its
	 * last colour and a porkchop give the orange {@code self} gun; the furnace turns a fresh gun into
	 * the single blue gun. A dyed gun is no input of a second dye.
	 */
	@GameTest
	public void recipesMatchAGunWithItsDefaults(GameTestHelper helper) {
		ItemStack fresh = new ItemStack(PortalGun.PORTAL_GUN);
		check(helper, fresh.getComponentsPatch().isEmpty(), "a fresh gun has a patch " + fresh.getComponentsPatch());
		ItemStack coopA = craft(helper, fresh, new ItemStack(Items.DYE.pick(DyeColor.LIGHT_BLUE)));
		checkGun(helper, coopA, PortalChannel.COOP_A, GunRule.Single.NONE, PortalColour.BLUE, "fresh gun + light blue dye");
		ItemStack orange = new ItemStack(PortalGun.PORTAL_GUN);
		orange.set(PortalGun.LAST, PortalColour.ORANGE);
		checkGun(helper, craft(helper, orange, new ItemStack(Items.PORKCHOP)), PortalChannel.SELF, GunRule.Single.NONE, PortalColour.ORANGE,
				"orange gun + porkchop");
		check(helper, craft(helper, coopA, new ItemStack(Items.DYE.pick(DyeColor.YELLOW))).isEmpty(), "a dyed gun took a second dye");
		SingleRecipeInput input = new SingleRecipeInput(new ItemStack(PortalGun.PORTAL_GUN));
		ItemStack smelted = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.SMELTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
		checkGun(helper, smelted, PortalChannel.DEF, GunRule.Single.BLUE, PortalColour.BLUE, "fresh gun in the furnace");
		helper.succeed();
	}

	/** The merge runs while the player holds something that is not a gun. */
	@GameTest
	public void singleGunsMergeWhileAnotherItemIsHeld(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setSelectedSlot(0);
		player.getInventory().setItem(0, new ItemStack(Items.STICK));
		player.getInventory().setItem(20, single(PortalColour.ORANGE));
		player.getInventory().setItem(12, single(PortalColour.BLUE));
		player.getInventory().tick();
		check(helper, player.getMainHandItem().is(Items.STICK), "held item " + player.getMainHandItem());
		checkGun(helper, player.getInventory().getItem(12), PortalChannel.DEF, GunRule.Single.NONE, PortalColour.BLUE, "slot 12");
		check(helper, player.getInventory().getItem(20).isEmpty(), "slot 20 holds " + player.getInventory().getItem(20));
		helper.succeed();
	}

	/** A change of the held gun's components never asks for the equip animation again. */
	@GameTest
	public void aComponentChangeDoesNotReplayTheEquipAnimation(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack before = new ItemStack(PortalGun.PORTAL_GUN);
		ItemStack after = before.copy();
		after.set(PortalGun.LAST, PortalColour.ORANGE);
		check(helper, !PortalGun.PORTAL_GUN.allowComponentsUpdateAnimation(player, InteractionHand.MAIN_HAND, before, after),
				"the gun asked for the equip animation");
		helper.succeed();
	}

	private static ItemStack craft(GameTestHelper helper, ItemStack gun, ItemStack extra) {
		CraftingInput input = CraftingInput.of(2, 1, List.of(gun, extra));
		return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	private static void checkGun(GameTestHelper helper, ItemStack stack, PortalChannel channel, GunRule.Single single, PortalColour last,
			String what) {
		check(helper, stack.is(PortalGun.PORTAL_GUN), what + " gave " + stack);
		check(helper, PortalGunItem.channel(stack) == channel, what + ": channel " + PortalGunItem.channel(stack));
		check(helper, PortalGunItem.single(stack) == single, what + ": single " + PortalGunItem.single(stack));
		check(helper, PortalGunItem.last(stack) == last, what + ": last colour " + PortalGunItem.last(stack));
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
