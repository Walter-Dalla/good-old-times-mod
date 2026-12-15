package com.goodoldtimes.gametest;

import com.goodoldtimes.redpower.CraftToolItem;
import com.goodoldtimes.redpower.RedPowerMaterials;
import com.goodoldtimes.redpower.RedPowerPaint;
import com.goodoldtimes.redpower.world.PaintRule;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;

/** In-world checks of the RedPower 2 paint cans, paint brushes and wool card. */
public class RedPowerPaintGameTests {
	private static final Item RED_CAN = RedPowerPaint.paintCans().get(DyeColor.RED);
	private static final Item RED_BRUSH = RedPowerPaint.paintBrushes().get(DyeColor.RED);
	/** The first slot of a player's inventory that is not in the hotbar. */
	private static final int AFTER_THE_HOTBAR = 9;

	/** A new and a worn drawplate both draw wire, and each stays in its place of the grid with one use less. */
	@GameTest
	public void drawplateStaysWithOneUseLess(GameTestHelper helper) {
		for (int damage : new int[] {0, 100}) {
			Crafted copper = craft(helper, worn(RedPowerPaint.DIAMOND_DRAWPLATE, damage), new ItemStack(Items.COPPER_INGOT));
			checkStack(helper, copper.result(), RedPowerMaterials.FINE_COPPER_WIRE, 1, 0);
			checkStack(helper, copper.left().get(0), RedPowerPaint.DIAMOND_DRAWPLATE, 1, damage + 1);
			check(helper, copper.left().get(1).isEmpty(), "the ingot left " + copper.left().get(1));
			Crafted iron = craft(helper, new ItemStack(Items.IRON_INGOT), worn(RedPowerPaint.DIAMOND_DRAWPLATE, damage));
			checkStack(helper, iron.result(), RedPowerMaterials.FINE_IRON_WIRE, 1, 0);
			checkStack(helper, iron.left().get(1), RedPowerPaint.DIAMOND_DRAWPLATE, 1, damage + 1);
		}
		helper.succeed();
	}

	/** Wool of any colour gives four string, and the card stays worn by one. */
	@GameTest
	public void woolCardGivesFourString(GameTestHelper helper) {
		for (Item wool : List.of(Items.WOOL.white(), Items.WOOL.black())) {
			Crafted string = craft(helper, new ItemStack(RedPowerPaint.WOOL_CARD), new ItemStack(wool));
			checkStack(helper, string.result(), Items.STRING, 4, 0);
			checkStack(helper, string.left().get(0), RedPowerPaint.WOOL_CARD, 1, 1);
		}
		helper.succeed();
	}

	/** On its last use the tool still crafts and leaves nothing. */
	@GameTest
	public void wornDrawplateBreaksOnTheLastCraft(GameTestHelper helper) {
		Crafted wire = craft(helper, worn(RedPowerPaint.DIAMOND_DRAWPLATE, PaintRule.DRAWPLATE_USES - 1), new ItemStack(Items.IRON_INGOT));
		checkStack(helper, wire.result(), RedPowerMaterials.FINE_IRON_WIRE, 1, 0);
		check(helper, wire.left().get(0).isEmpty(), "the drawplate left " + wire.left().get(0));
		Crafted string = craft(helper, worn(RedPowerPaint.WOOL_CARD, PaintRule.WOOL_CARD_USES - 1), new ItemStack(Items.WOOL.white()));
		checkStack(helper, string.result(), Items.STRING, 4, 0);
		check(helper, string.left().get(0).isEmpty(), "the wool card left " + string.left().get(0));
		helper.succeed();
	}

	/** Two of a tool do not join in the grid, where both would also stay: that would give one for free. */
	@GameTest
	public void twoToolsDoNotJoinIntoOne(GameTestHelper helper) {
		checkDoNotJoin(helper, RedPowerPaint.DIAMOND_DRAWPLATE);
		checkDoNotJoin(helper, RedPowerPaint.WOOL_CARD);
		checkDoNotJoin(helper, RED_CAN);
		checkDoNotJoin(helper, RED_BRUSH);
		helper.succeed();
	}

	/** The can in the hand paints the first dry brush, one per use, and those outside the hotbar stay dry. */
	@GameTest
	public void canPaintsTheFirstDryBrushOfTheHotbar(GameTestHelper helper) {
		Player player = withCan(helper, GameType.SURVIVAL);
		for (int slot : new int[] {3, 6, AFTER_THE_HOTBAR}) {
			player.getInventory().setItem(slot, new ItemStack(RedPowerPaint.PAINT_BRUSH));
		}
		check(helper, useCan(helper, player).consumesAction(), "the can did nothing");
		checkStack(helper, player.getInventory().getItem(3), RED_BRUSH, 1, 0);
		checkStack(helper, player.getInventory().getItem(6), RedPowerPaint.PAINT_BRUSH, 1, 0);
		checkStack(helper, player.getMainHandItem(), RED_CAN, 1, 1);
		useCan(helper, player);
		checkStack(helper, player.getInventory().getItem(6), RED_BRUSH, 1, 0);
		checkStack(helper, player.getMainHandItem(), RED_CAN, 1, 2);
		check(helper, !useCan(helper, player).consumesAction(), "the can painted with no dry brush in the hotbar");
		checkStack(helper, player.getInventory().getItem(AFTER_THE_HOTBAR), RedPowerPaint.PAINT_BRUSH, 1, 0);
		checkStack(helper, player.getMainHandItem(), RED_CAN, 1, 2);
		helper.succeed();
	}

	/** Two dry brushes in one slot are passed over, and alone they leave the can as it was. */
	@GameTest
	public void canIgnoresAStackOfTwoBrushes(GameTestHelper helper) {
		Player player = withCan(helper, GameType.SURVIVAL);
		player.getInventory().setItem(2, new ItemStack(RedPowerPaint.PAINT_BRUSH, 2));
		check(helper, !useCan(helper, player).consumesAction(), "the can painted a stack of two");
		checkStack(helper, player.getMainHandItem(), RED_CAN, 1, 0);
		player.getInventory().setItem(5, new ItemStack(RedPowerPaint.PAINT_BRUSH));
		useCan(helper, player);
		checkStack(helper, player.getInventory().getItem(2), RedPowerPaint.PAINT_BRUSH, 2, 0);
		checkStack(helper, player.getInventory().getItem(5), RED_BRUSH, 1, 0);
		helper.succeed();
	}

	/** A new can paints fifteen brushes, and the fifteenth leaves the empty can in the hand. */
	@GameTest
	public void canBecomesEmptyAfterFifteenUses(GameTestHelper helper) {
		Player player = withCan(helper, GameType.SURVIVAL);
		for (int use = 1; use <= 15; use++) {
			checkStack(helper, player.getMainHandItem(), RED_CAN, 1, use - 1);
			player.getInventory().setItem(4, new ItemStack(RedPowerPaint.PAINT_BRUSH));
			useCan(helper, player);
			checkStack(helper, player.getInventory().getItem(4), RED_BRUSH, 1, 0);
		}
		checkStack(helper, player.getMainHandItem(), RedPowerPaint.PAINT_CAN, 1, 0);
		helper.succeed();
	}

	/** A can, new or worn, paints a dry brush in the grid and stays with one use less; the last use leaves the empty can. */
	@GameTest
	public void canStaysInTheGridWhenABrushIsCrafted(GameTestHelper helper) {
		for (int damage : new int[] {0, 7}) {
			Crafted brush = craft(helper, worn(RED_CAN, damage), new ItemStack(RedPowerPaint.PAINT_BRUSH));
			checkStack(helper, brush.result(), RED_BRUSH, 1, 0);
			checkStack(helper, brush.left().get(0), RED_CAN, 1, damage + 1);
			check(helper, brush.left().get(1).isEmpty(), "the dry brush left " + brush.left().get(1));
		}
		Crafted last = craft(helper, worn(RED_CAN, PaintRule.CAN_USES - 1), new ItemStack(RedPowerPaint.PAINT_BRUSH));
		checkStack(helper, last.result(), RED_BRUSH, 1, 0);
		checkStack(helper, last.left().get(0), RedPowerPaint.PAINT_CAN, 1, 0);
		helper.succeed();
	}

	/** In creative mode the brush is painted and the can keeps its uses. */
	@GameTest
	public void canIsNotSpentInCreativeMode(GameTestHelper helper) {
		Player player = withCan(helper, GameType.CREATIVE);
		player.getInventory().setItem(4, new ItemStack(RedPowerPaint.PAINT_BRUSH));
		useCan(helper, player);
		checkStack(helper, player.getInventory().getItem(4), RED_BRUSH, 1, 0);
		checkStack(helper, player.getMainHandItem(), RED_CAN, 1, 0);
		helper.succeed();
	}

	/** A player with a new red can in the hand, in the first slot of the hotbar. */
	private static Player withCan(GameTestHelper helper, GameType mode) {
		Player player = helper.makeMockPlayer(mode);
		mode.updatePlayerAbilities(player.getAbilities());
		player.getInventory().setSelectedSlot(0);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RED_CAN));
		return player;
	}

	/** A right click with the held item, which is then what the use made of it, as the game does. */
	private static InteractionResult useCan(GameTestHelper helper, Player player) {
		ItemStack held = player.getMainHandItem();
		InteractionResult result = held.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		if (result instanceof InteractionResult.Success success) {
			player.setItemInHand(InteractionHand.MAIN_HAND, Objects.requireNonNullElse(success.heldItemTransformedTo(), held));
		}
		return result;
	}

	/** What a recipe gives, and what it leaves in each place of the grid. */
	private record Crafted(ItemStack result, List<ItemStack> left) {
	}

	private static Crafted craft(GameTestHelper helper, ItemStack... row) {
		CraftingInput input = CraftingInput.of(row.length, 1, List.of(row));
		CraftingRecipe recipe = recipe(helper, input)
				.orElseThrow(() -> helper.assertionException(Component.literal("no recipe takes " + List.of(row)))).value();
		return new Crafted(recipe.assemble(input), recipe.getRemainingItems(input));
	}

	private static Optional<RecipeHolder<CraftingRecipe>> recipe(GameTestHelper helper, CraftingInput input) {
		return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
	}

	private static void checkDoNotJoin(GameTestHelper helper, Item tool) {
		CraftingInput two = CraftingInput.of(2, 1, List.of(worn(tool, 10), worn(tool, 10)));
		check(helper, recipe(helper, two).isEmpty(), "two worn " + tool + " join in the grid");
	}

	private static ItemStack worn(Item tool, int damage) {
		ItemStack stack = new ItemStack(tool);
		stack.set(DataComponents.DAMAGE, damage);
		return stack;
	}

	private static void checkStack(GameTestHelper helper, ItemStack stack, Item item, int count, int damage) {
		check(helper, stack.is(item) && stack.getCount() == count && CraftToolItem.damage(stack) == damage,
				stack + " with damage " + CraftToolItem.damage(stack) + " instead of " + count + " " + item + " with damage " + damage);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
