package com.goodoldtimes.gametest;

import com.goodoldtimes.redpower.CraftToolItem;
import com.goodoldtimes.redpower.RedPowerMaterials;
import com.goodoldtimes.redpower.RedPowerMicro;
import com.goodoldtimes.redpower.RedPowerPaint;
import com.goodoldtimes.redpower.RedPowerSaws;
import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.micro.MicroMaterials;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

/** In-world checks of the saws and of the microblocks in the crafting grid; what a cut gives is read from {@link Micro}. */
public class RedPowerSawGameTests {
	private static final ItemStack NONE = ItemStack.EMPTY;

	/** Above or below, the diamond saw cuts the thickness of the whole block of each of the materials. */
	@GameTest
	public void aDiamondSawAboveOrBelowCutsEveryBlock(GameTestHelper helper) {
		Micro.Result cut = Micro.cut(null, false);
		for (MicroMaterials.Material material : MicroMaterials.all()) {
			checkGives(helper, expected(cut, material.id()), 1, saw(RedPowerSaws.DIAMOND_HANDSAW), block(material.id()));
			checkGives(helper, expected(cut, material.id()), 1, block(material.id()), saw(RedPowerSaws.DIAMOND_HANDSAW));
		}
		helper.succeed();
	}

	/** Beside, on either side, it cuts the length: not of a whole block, but of a panel. */
	@GameTest
	public void aDiamondSawBesideCutsTheLength(GameTestHelper helper) {
		checkGives(helper, expected(Micro.cut(null, true), "stone"), 2, saw(RedPowerSaws.DIAMOND_HANDSAW), block("stone"));
		ItemStack panel = piece("cover_2", "stone");
		ItemStack strips = expected(Micro.cut(shape("cover_2"), true), "stone");
		check(helper, !strips.isEmpty(), "the rule cuts no panel");
		checkGives(helper, strips, 2, saw(RedPowerSaws.DIAMOND_HANDSAW), panel);
		checkGives(helper, strips, 2, panel, saw(RedPowerSaws.DIAMOND_HANDSAW));
		// The same panel under the saw is cut the other way.
		checkGives(helper, expected(Micro.cut(shape("cover_2"), false), "stone"), 1, saw(RedPowerSaws.DIAMOND_HANDSAW), panel);
		helper.succeed();
	}

	/** Each saw cuts what is no harder than itself, whole or in pieces. */
	@GameTest
	public void aSawCutsOnlyWhatIsNoHarder(GameTestHelper helper) {
		Micro.Result cut = Micro.cut(null, false);
		checkGives(helper, expected(cut, "dirt"), 1, saw(RedPowerSaws.IRON_HANDSAW), block("dirt"));
		checkGives(helper, NONE, 1, saw(RedPowerSaws.IRON_HANDSAW), block("stone"));
		checkGives(helper, NONE, 1, saw(RedPowerSaws.IRON_HANDSAW), piece("cover_4", "stone"));
		for (Item gem : List.of(RedPowerSaws.RUBY_HANDSAW, RedPowerSaws.EMERALD_HANDSAW, RedPowerSaws.SAPPHIRE_HANDSAW)) {
			checkGives(helper, expected(cut, "stone"), 1, saw(gem), block("stone"));
			checkGives(helper, NONE, 1, saw(gem), block("obsidian"));
		}
		helper.succeed();
	}

	/** The saw and one piece, touching, and nothing else. */
	@GameTest
	public void aSawCutsOnePieceThatTouchesIt(GameTestHelper helper) {
		ItemStack saw = saw(RedPowerSaws.DIAMOND_HANDSAW);
		checkGives(helper, NONE, 2, saw, NONE, NONE, block("stone"));
		checkGives(helper, NONE, 1, saw, NONE, block("stone"));
		checkGives(helper, NONE, 3, saw, NONE, piece("cover_2", "stone"));
		// The last cell of a row and the first of the next one are not neighbours.
		checkGives(helper, NONE, 3, NONE, NONE, saw, piece("cover_2", "stone"), NONE, NONE);
		checkGives(helper, NONE, 1, saw, block("stone"), block("stone"));
		checkGives(helper, NONE, 1, saw, block("stone"), saw);
		checkGives(helper, NONE, 1, saw, new ItemStack(Items.STICK));
		helper.succeed();
	}

	/** In any cells, with a gap too; pieces of another material or family do not join. */
	@GameTest
	public void piecesOfOneKindJoin(GameTestHelper helper) {
		ItemStack panel = piece("cover_2", "stone");
		ItemStack slab = expected(Micro.join(Micro.Family.COVER, 2, 4, 2, false), "stone");
		check(helper, !slab.isEmpty(), "the rule joins no panels");
		checkGives(helper, slab, 2, panel, panel);
		checkGives(helper, slab, 2, panel, NONE, NONE, panel);
		checkGives(helper, expected(Micro.join(Micro.Family.COVER, 3, 8, 4, false), "stone"), 3, piece("cover_4", "stone"), panel, panel);
		checkGives(helper, block("stone"), 1, piece("cover_4", "stone"), piece("cover_4", "stone"));
		checkGives(helper, NONE, 2, panel, piece("cover_2", "dirt"));
		checkGives(helper, NONE, 2, panel, piece("hollow_2", "stone"));
		checkGives(helper, NONE, 2, panel, block("stone"));
		helper.succeed();
	}

	/** A ring of the thinnest covers opens eight holes; of panels it gives nothing, and with the middle filled it is a join. */
	@GameTest
	public void aRingOfEightCoversGivesHollowOnes(GameTestHelper helper) {
		ItemStack hollow = expected(Micro.join(Micro.Family.COVER, 8, 8, 1, true), "stone");
		check(helper, hollow.getCount() == 8, "the rule gives " + hollow);
		checkGives(helper, hollow, 3, ring(piece("cover_1", "stone")));
		checkGives(helper, expected(Micro.join(Micro.Family.COVER, 8, 16, 2, true), "stone"), 3, ring(piece("cover_2", "stone")));
		ItemStack[] filled = ring(piece("cover_1", "stone"));
		filled[4] = filled[0];
		filled[8] = NONE;
		checkGives(helper, block("stone"), 3, filled);
		helper.succeed();
	}

	/** A strip alone turns into a column and back; a cover alone stays what it is. */
	@GameTest
	public void aStripAloneTurnsIntoAColumn(GameTestHelper helper) {
		ItemStack column = expected(Micro.turn(shape("strip_2")), "stone");
		check(helper, ItemStack.matches(column, piece("column_1", "stone")), "the rule gives " + column);
		checkGives(helper, column, 1, piece("strip_2", "stone"));
		checkGives(helper, piece("strip_2", "stone"), 1, column);
		checkGives(helper, NONE, 1, piece("strip_1", "stone"));
		checkGives(helper, NONE, 1, piece("cover_2", "stone"));
		helper.succeed();
	}

	/** A piece of a material that this version does not know, or of none, stays as it is. */
	@GameTest
	public void aPieceOfAnUnknownMaterialGivesNothing(GameTestHelper helper) {
		ItemStack unknown = piece("cover_2", "of_another_version");
		checkGives(helper, NONE, 1, saw(RedPowerSaws.DIAMOND_HANDSAW), unknown);
		checkGives(helper, NONE, 2, unknown, unknown);
		checkGives(helper, NONE, 1, piece("strip_2", "of_another_version"));
		checkGives(helper, NONE, 1, saw(RedPowerSaws.DIAMOND_HANDSAW), new ItemStack(RedPowerMicro.ITEM));
		helper.succeed();
	}

	/** A cut spends one use of the saw, which stays in its cell; the block is gone. */
	@GameTest
	public void theSawStaysWithOneUseLess(GameTestHelper helper) {
		for (int damage : new int[] {0, 100}) {
			List<ItemStack> left = leftBy(helper, 1, worn(RedPowerSaws.DIAMOND_HANDSAW, damage), block("stone"));
			check(helper, ItemStack.matches(left.get(0), worn(RedPowerSaws.DIAMOND_HANDSAW, damage + 1)), "the saw became " + left.get(0));
			check(helper, left.get(1).isEmpty(), "the block left " + left.get(1));
		}
		List<ItemStack> beside = leftBy(helper, 2, piece("cover_2", "stone"), saw(RedPowerSaws.RUBY_HANDSAW));
		check(helper, beside.get(0).isEmpty() && CraftToolItem.damage(beside.get(1)) == 1, "the grid was left with " + beside);
		helper.succeed();
	}

	/** Cut by cut, each saw lasts the uses of 1.2.5 plus one: the iron one cuts 321 times and its cell is then empty. */
	@GameTest
	public void aSawIsGoneAfterItsLastCut(GameTestHelper helper) {
		checkLasts(helper, RedPowerSaws.IRON_HANDSAW, 321);
		checkLasts(helper, RedPowerSaws.RUBY_HANDSAW, 641);
		checkLasts(helper, RedPowerSaws.EMERALD_HANDSAW, 641);
		checkLasts(helper, RedPowerSaws.SAPPHIRE_HANDSAW, 641);
		checkLasts(helper, RedPowerSaws.DIAMOND_HANDSAW, 1281);
		helper.succeed();
	}

	/** Two worn saws are not mended into one, neither in the grid nor by an anvil or a grindstone, which ask for the maximum damage. */
	@GameTest
	public void twoWornSawsDoNotJoin(GameTestHelper helper) {
		for (Item saw : List.of(RedPowerSaws.IRON_HANDSAW, RedPowerSaws.RUBY_HANDSAW, RedPowerSaws.EMERALD_HANDSAW, RedPowerSaws.SAPPHIRE_HANDSAW,
				RedPowerSaws.DIAMOND_HANDSAW)) {
			checkGives(helper, NONE, 2, worn(saw, 10), worn(saw, 10));
			check(helper, !worn(saw, 10).has(DataComponents.MAX_DAMAGE), saw + " can be repaired");
		}
		helper.succeed();
	}

	/** Four iron strips of 2 eighths around a diamond cover of 2; one piece of another thickness, shape or material spoils it. */
	@GameTest
	public void theDrawplateTakesItsPiecesOnly(GameTestHelper helper) {
		ItemStack strip = piece("strip_2", "iron");
		ItemStack panel = piece("cover_2", "diamond");
		checkGives(helper, new ItemStack(RedPowerPaint.DIAMOND_DRAWPLATE), 3, NONE, strip, NONE, strip, panel, strip, NONE, strip, NONE);
		for (ItemStack wrong : List.of(piece("strip_1", "iron"), piece("strip_4", "iron"), piece("cover_2", "iron"), piece("strip_2", "gold"))) {
			checkGives(helper, NONE, 3, NONE, wrong, NONE, strip, panel, strip, NONE, strip, NONE);
		}
		for (ItemStack wrong : List.of(piece("cover_1", "diamond"), piece("cover_4", "diamond"), piece("cover_2", "iron"))) {
			checkGives(helper, NONE, 3, NONE, strip, NONE, strip, wrong, strip, NONE, strip, NONE);
		}
		helper.succeed();
	}

	/** A diamond saw, new or worn, gives sixteen wafers and stays with one use less; no other saw does it. */
	@GameTest
	public void onlyTheDiamondSawCutsWafers(GameTestHelper helper) {
		ItemStack boule = new ItemStack(RedPowerMaterials.SILICON_BOULE);
		for (int damage : new int[] {0, 700}) {
			ItemStack saw = worn(RedPowerSaws.DIAMOND_HANDSAW, damage);
			checkGives(helper, new ItemStack(RedPowerMaterials.SILICON_WAFER, 16), 2, boule, saw);
			List<ItemStack> left = leftBy(helper, 2, boule, saw);
			check(helper, left.get(0).isEmpty(), "the boule left " + left.get(0));
			check(helper, ItemStack.matches(left.get(1), worn(RedPowerSaws.DIAMOND_HANDSAW, damage + 1)), "the saw became " + left.get(1));
		}
		for (Item saw : List.of(RedPowerSaws.IRON_HANDSAW, RedPowerSaws.RUBY_HANDSAW, RedPowerSaws.EMERALD_HANDSAW, RedPowerSaws.SAPPHIRE_HANDSAW)) {
			checkGives(helper, NONE, 2, boule, saw(saw));
		}
		helper.succeed();
	}

	/** One thin piece of diamond or iron alone gives its material back; a thicker one does not. */
	@GameTest
	public void thinPiecesGiveTheirMaterialBack(GameTestHelper helper) {
		checkGives(helper, new ItemStack(Items.DIAMOND, 2), 1, piece("cover_2", "diamond"));
		checkGives(helper, new ItemStack(Items.DIAMOND), 1, piece("cover_1", "diamond"));
		checkGives(helper, new ItemStack(Items.IRON_INGOT, 2), 1, piece("cover_2", "iron"));
		checkGives(helper, new ItemStack(Items.IRON_INGOT), 1, piece("cover_1", "iron"));
		checkGives(helper, NONE, 1, piece("cover_4", "diamond"));
		checkGives(helper, NONE, 1, piece("cover_1", "gold"));
		// Two of them are a join, not two ways back.
		checkGives(helper, piece("cover_2", "diamond"), 2, piece("cover_1", "diamond"), piece("cover_1", "diamond"));
		helper.succeed();
	}

	private static void checkLasts(GameTestHelper helper, Item kind, int uses) {
		ItemStack saw = saw(kind);
		for (int cut = 1; cut <= uses; cut++) {
			check(helper, !saw.isEmpty(), kind + " was gone before cut " + cut);
			saw = leftBy(helper, 1, saw, block("dirt")).get(0);
		}
		check(helper, saw.isEmpty(), kind + " is left after " + uses + " cuts: " + saw);
	}

	private static ItemStack worn(Item saw, int damage) {
		ItemStack stack = new ItemStack(saw);
		stack.set(DataComponents.DAMAGE, damage);
		return stack;
	}

	/** What a craft leaves in each cell of the grid. */
	private static List<ItemStack> leftBy(GameTestHelper helper, int width, ItemStack... cells) {
		CraftingInput input = CraftingInput.of(width, cells.length / width, List.of(cells));
		return recipe(helper, input).orElseThrow(() -> helper.assertionException(Component.literal("no recipe takes " + List.of(cells))))
				.value().getRemainingItems(input);
	}

	private static ItemStack saw(Item saw) {
		return new ItemStack(saw);
	}

	private static Micro.Shape shape(String name) {
		return Micro.Shape.parse(name);
	}

	private static ItemStack piece(String shape, String material) {
		return RedPowerMicro.stack(shape(shape), material, 1);
	}

	/** The whole block of a material. */
	private static ItemStack block(String material) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(MicroMaterials.byId(material).block())));
	}

	/** The items of a result of the rule; none for no result. */
	private static ItemStack expected(Micro.@Nullable Result result, String material) {
		if (result == null) {
			return NONE;
		}
		return result.shape() == null ? block(material).copyWithCount(result.count()) : RedPowerMicro.stack(result.shape(), material, result.count());
	}

	/** A 3 × 3 grid with {@code piece} in every cell but the middle one. */
	private static ItemStack[] ring(ItemStack piece) {
		ItemStack[] cells = Collections.nCopies(9, piece).toArray(new ItemStack[0]);
		cells[4] = NONE;
		return cells;
	}

	/** Checks what the game's crafting table gives for a grid of that width; {@link #NONE} for no recipe. */
	private static void checkGives(GameTestHelper helper, ItemStack expected, int width, ItemStack... cells) {
		CraftingInput input = CraftingInput.of(width, cells.length / width, List.of(cells));
		ItemStack made = recipe(helper, input).map(recipe -> recipe.value().assemble(input)).orElse(NONE);
		check(helper, ItemStack.matches(made, expected), List.of(cells) + " in rows of " + width + " give " + describe(made) + " instead of "
				+ describe(expected));
	}

	private static String describe(ItemStack stack) {
		return stack + " " + stack.get(RedPowerMicro.PART);
	}

	private static Optional<RecipeHolder<CraftingRecipe>> recipe(GameTestHelper helper, CraftingInput input) {
		return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
