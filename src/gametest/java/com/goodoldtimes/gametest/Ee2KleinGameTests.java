package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.KleinStarRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;

/** In-world checks of the Klein stars of Equivalent Exchange 2. */
public class Ee2KleinGameTests {
	private static final BlockPos CHEST = new BlockPos(2, 2, 2);

	@GameTest
	public void aNewStarIsEmptyAndHasNoWear(GameTestHelper helper) {
		for (KleinStarItem star : Ee2Klein.KLEIN_STARS) {
			ItemStack stack = new ItemStack(star);
			check(helper, KleinStarItem.points(stack) == 0 && !stack.has(Ee2Components.KLEIN_POINTS), star + " is born with points");
			check(helper, !stack.isBarVisible(), star + " shows a bar while empty");
			check(helper, !stack.isDamageableItem() && stack.getMaxStackSize() == 1, star + " wears or stacks");
		}
		helper.succeed();
	}

	@GameTest
	public void theBarShowsTheChargeAndAnEmptiedStarIsAsNew(GameTestHelper helper) {
		ItemStack star = star(Ee2Klein.KLEIN_STAR_EIN, KleinStarRule.capacity(1));
		check(helper, star.isBarVisible() && star.getBarWidth() == Item.MAX_BAR_WIDTH, "full star, bar " + star.getBarWidth());
		KleinStarItem.setPoints(star, 25_000);
		check(helper, star.getBarWidth() == 6, "half a star, bar " + star.getBarWidth());
		KleinStarItem.setPoints(star, 0);
		check(helper, ItemStack.isSameItemSameComponents(star, new ItemStack(Ee2Klein.KLEIN_STAR_EIN)), "emptied star differs from a new one");
		helper.succeed();
	}

	@GameTest
	public void fourStarsMergeIntoTheNextWithTheirPoints(GameTestHelper helper) {
		KleinStarItem ein = Ee2Klein.KLEIN_STAR_EIN;
		for (int corner : new int[] {0, 1, 3, 4}) {
			ItemStack merged = craft(helper, square(corner, star(ein, 10), star(ein, 20), star(ein, 30), star(ein, 0)));
			checkStar(helper, merged, Ee2Klein.KLEIN_STAR_ZWEI, 60);
		}
		helper.succeed();
	}

	/** Every level but the last, from empty stars and from full ones. */
	@GameTest
	public void eachLevelMergesIntoTheNext(GameTestHelper helper) {
		for (int level = KleinStarRule.MIN_LEVEL; level < KleinStarRule.MAX_LEVEL; level++) {
			KleinStarItem from = Ee2Klein.KLEIN_STARS.get(level - 1);
			KleinStarItem to = Ee2Klein.KLEIN_STARS.get(level);
			long full = from.capacity();
			checkStar(helper, craft(helper, square(0, star(from, 0), star(from, 0), star(from, 0), star(from, 0))), to, 0);
			checkStar(helper, craft(helper, square(0, star(from, full), star(from, full), star(from, full), star(from, full))), to, to.capacity());
		}
		helper.succeed();
	}

	@GameTest
	public void whatIsNotFourEqualStarsInASquareMergesNothing(GameTestHelper helper) {
		KleinStarItem ein = Ee2Klein.KLEIN_STAR_EIN;
		KleinStarItem omega = Ee2Klein.KLEIN_STAR_OMEGA;
		ItemStack omegas = craft(helper, square(0, star(omega, 1), star(omega, 1), star(omega, 1), star(omega, 1)));
		check(helper, omegas.isEmpty(), "four Omega give " + omegas);
		ItemStack mixed = craft(helper, square(0, star(ein, 1), star(ein, 1), star(ein, 1), star(Ee2Klein.KLEIN_STAR_ZWEI, 1)));
		check(helper, mixed.isEmpty(), "three Ein and one Zwei give " + mixed);
		ItemStack three = craft(helper, square(0, star(ein, 1), star(ein, 1), star(ein, 1), ItemStack.EMPTY));
		check(helper, three.isEmpty(), "three Ein give " + three);
		List<ItemStack> grid = square(0, star(ein, 1), star(ein, 1), star(ein, 1), star(ein, 1));
		grid.set(8, new ItemStack(Items.STICK));
		check(helper, craft(helper, grid).isEmpty(), "four Ein beside a stick give " + craft(helper, grid));
		List<ItemStack> corners = square(0, star(ein, 1), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
		corners.set(2, star(ein, 1));
		corners.set(6, star(ein, 1));
		corners.set(8, star(ein, 1));
		check(helper, craft(helper, corners).isEmpty(), "four Ein in the corners give " + craft(helper, corners));
		helper.succeed();
	}

	/** At a crafting table: the result shows the charge before it is taken, a shift-click keeps it and the four stars are used. */
	@GameTest
	public void aShiftClickTakesTheMergedStarWithItsPoints(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
			CraftingMenu menu = new CraftingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(CHEST)));
			List<ItemStack> grid = square(0, star(Ee2Klein.KLEIN_STAR_EIN, 10), star(Ee2Klein.KLEIN_STAR_EIN, 20),
					star(Ee2Klein.KLEIN_STAR_EIN, 30), star(Ee2Klein.KLEIN_STAR_EIN, 0));
			for (int slot = 0; slot < grid.size(); slot++) {
				menu.getInputGridSlots().get(slot).set(grid.get(slot));
			}
			checkStar(helper, menu.getResultSlot().getItem(), Ee2Klein.KLEIN_STAR_ZWEI, 60);
			menu.quickMoveStack(player, CraftingMenu.RESULT_SLOT);
			List<ItemStack> taken = new ArrayList<>();
			for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
				if (!player.getInventory().getItem(slot).isEmpty()) {
					taken.add(player.getInventory().getItem(slot));
				}
			}
			check(helper, taken.size() == 1, "the player took " + taken);
			checkStar(helper, taken.getFirst(), Ee2Klein.KLEIN_STAR_ZWEI, 60);
			check(helper, menu.getInputGridSlots().stream().noneMatch(slot -> slot.hasItem()), "a star was left in the grid");
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	@GameTest
	public void aStarInAChestKeepsItsPointsThroughSaveAndLoad(GameTestHelper helper) {
		helper.setBlock(CHEST, Blocks.CHEST);
		long points = KleinStarRule.capacity(KleinStarRule.MAX_LEVEL);
		ChestBlockEntity chest = helper.getBlockEntity(CHEST, ChestBlockEntity.class);
		chest.setItem(0, star(Ee2Klein.KLEIN_STAR_OMEGA, points));
		chest.setItem(1, star(Ee2Klein.KLEIN_STAR_EIN, 0));
		CompoundTag saved = chest.saveWithFullMetadata(helper.getLevel().registryAccess());
		ChestBlockEntity loaded = new ChestBlockEntity(helper.absolutePos(CHEST), helper.getBlockState(CHEST));
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		helper.getLevel().setBlockEntity(loaded);
		ChestBlockEntity again = helper.getBlockEntity(CHEST, ChestBlockEntity.class);
		check(helper, again != chest, "the chest was not loaded again");
		checkStar(helper, again.getItem(0), Ee2Klein.KLEIN_STAR_OMEGA, points);
		checkStar(helper, again.getItem(1), Ee2Klein.KLEIN_STAR_EIN, 0);
		helper.succeed();
	}

	private static ItemStack star(KleinStarItem star, long points) {
		ItemStack stack = new ItemStack(star);
		KleinStarItem.setPoints(stack, points);
		return stack;
	}

	/** A 3 × 3 grid with the four stacks in the square whose top left cell is {@code corner}. */
	private static List<ItemStack> square(int corner, ItemStack topLeft, ItemStack topRight, ItemStack bottomLeft, ItemStack bottomRight) {
		List<ItemStack> grid = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
		grid.set(corner, topLeft);
		grid.set(corner + 1, topRight);
		grid.set(corner + 3, bottomLeft);
		grid.set(corner + 4, bottomRight);
		return grid;
	}

	/** What the game's recipes make of the grid. */
	private static ItemStack craft(GameTestHelper helper, List<ItemStack> grid) {
		CraftingInput input = CraftingInput.of(3, 3, grid);
		return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	private static void checkStar(GameTestHelper helper, ItemStack stack, KleinStarItem star, long points) {
		check(helper, stack.is(star) && stack.getCount() == 1 && KleinStarItem.points(stack) == points,
				"expected " + star + " with " + points + ", got " + stack + " with " + KleinStarItem.points(stack));
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
