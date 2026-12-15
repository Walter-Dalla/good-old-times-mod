package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerFactory;

/** In-world checks of the RedPower 2 world tweaks (moss, cracked bricks, chiseled brick). */
public class RedPowerTweaksGameTests {
	/** Random ticks given to a block: a conversion of one chance in two fails them all once in 2^64. */
	private static final int TICKS = 64;

	/** The block under test, sunk in a slab of stone so that no liquid beside it runs off. */
	private static final BlockPos SOURCE = new BlockPos(3, 1, 3);
	private static final BlockPos NEIGHBOUR = SOURCE.north();

	@GameTest(maxTicks = 100)
	public void mossSpreadsToWetCobblestoneUnderARoof(GameTestHelper helper) {
		spread(helper, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE, true, true, Blocks.MOSSY_COBBLESTONE);
	}

	@GameTest(maxTicks = 100)
	public void mossSpreadsToWetStoneBricksUnderARoof(GameTestHelper helper) {
		spread(helper, Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS, true, true, Blocks.MOSSY_STONE_BRICKS);
	}

	@GameTest(maxTicks = 100, skyAccess = true)
	public void mossDoesNotSpreadUnderTheSky(GameTestHelper helper) {
		spread(helper, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE, true, false, Blocks.COBBLESTONE);
	}

	@GameTest(maxTicks = 100)
	public void mossDoesNotSpreadToDryCobblestone(GameTestHelper helper) {
		spread(helper, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE, false, true, Blocks.COBBLESTONE);
	}

	@GameTest
	public void stoneBrickCracksBetweenLavaAndWater(GameTestHelper helper) {
		crack(helper, Blocks.LAVA, Blocks.WATER, Blocks.CRACKED_STONE_BRICKS);
	}

	@GameTest
	public void stoneBrickDoesNotCrackWithWaterOnly(GameTestHelper helper) {
		crack(helper, Blocks.WATER, Blocks.WATER, Blocks.STONE_BRICKS);
	}

	@GameTest
	public void stoneBrickDoesNotCrackWithLavaOnly(GameTestHelper helper) {
		crack(helper, Blocks.LAVA, Blocks.LAVA, Blocks.STONE_BRICKS);
	}

	@GameTest
	public void mossyBlocksTickRandomly(GameTestHelper helper) {
		for (Block block : List.of(Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS)) {
			check(helper, block.defaultBlockState().isRandomlyTicking(), block + " does not tick");
		}
		for (Block block : List.of(Blocks.COBBLESTONE, Blocks.CRACKED_STONE_BRICKS, Blocks.CHISELED_STONE_BRICKS)) {
			check(helper, !block.defaultBlockState().isRandomlyTicking(), block + " ticks");
		}
		helper.succeed();
	}

	/**
	 * A section read from a save is built from its blocks alone, as here, and counts them then: the
	 * blocks placed before the mod tick as soon as their chunk loads.
	 */
	@GameTest
	public void savedSectionsCountTheTickedBlocks(GameTestHelper helper) {
		for (Block block : List.of(Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS)) {
			check(helper, sectionWith(helper, block).isRandomlyTickingBlocks(), "a saved section does not count " + block);
		}
		check(helper, !sectionWith(helper, Blocks.COBBLESTONE).isRandomlyTickingBlocks(), "a saved section counts cobblestone");
		helper.succeed();
	}

	/** Four stone bricks in a 2 x 2 match RedPower's recipe and no other of the game or of the mod. */
	@GameTest
	public void fourStoneBricksCraftChiseled(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CraftingInput input = CraftingInput.of(2, 2, Collections.nCopies(4, new ItemStack(Items.STONE_BRICKS)));
		List<String> matching = new ArrayList<>();
		for (RecipeHolder<?> recipe : level.recipeAccess().getRecipes()) {
			if (recipe.value() instanceof CraftingRecipe crafting && crafting.matches(input, level)) {
				matching.add(recipe.id().identifier().toString());
			}
		}
		check(helper, matching.equals(List.of("good-old-times:chiseled_stone_bricks_from_stone_bricks")), "recipes of four stone bricks: " + matching);
		ItemStack result = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level)
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
		check(helper, result.is(Items.CHISELED_STONE_BRICKS) && result.getCount() == 4, "the bricks give " + result);
		helper.succeed();
	}

	private static LevelChunkSection sectionWith(GameTestHelper helper, Block block) {
		PalettedContainerFactory factory = helper.getLevel().palettedContainerFactory();
		PalettedContainer<BlockState> states = factory.createForBlockStates();
		states.set(1, 2, 3, block.defaultBlockState());
		return new LevelChunkSection(states, factory.createForBiomes());
	}

	/** Ticks a stone brick with one liquid at its west and one at its east and expects {@code expected} in its place. */
	private static void crack(GameTestHelper helper, Block west, Block east, Block expected) {
		sinkInStone(helper);
		helper.setBlock(SOURCE, Blocks.STONE_BRICKS);
		helper.setBlock(SOURCE.west(), west);
		helper.setBlock(SOURCE.east(), east);
		tick(helper, SOURCE);
		helper.assertBlockPresent(expected, SOURCE);
		helper.succeed();
	}

	/**
	 * Ticks {@code source} with {@code neighbour} at its north, the latter wet or dry, both with air
	 * above and under a roof or the open sky, and expects {@code expected} in the neighbour's place.
	 */
	private static void spread(GameTestHelper helper, Block source, Block neighbour, boolean wet, boolean roofed, Block expected) {
		sinkInStone(helper);
		if (roofed) {
			for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 4, 0), new BlockPos(6, 4, 6))) {
				helper.setBlock(pos, Blocks.STONE);
			}
		}
		helper.setBlock(NEIGHBOUR, neighbour);
		if (wet) {
			helper.setBlock(NEIGHBOUR.north(), Blocks.WATER);
		}
		helper.setBlock(SOURCE, source);
		ServerLevel level = helper.getLevel();
		helper.startSequence()
				// the sky light follows the blocks a few ticks later
				.thenWaitUntil(() -> {
					for (BlockPos pos : List.of(SOURCE.above(), NEIGHBOUR.above())) {
						check(helper, level.canSeeSky(helper.absolutePos(pos)) != roofed, "the sky light above " + pos);
					}
				})
				.thenExecute(() -> {
					tick(helper, SOURCE);
					helper.assertBlockPresent(expected, NEIGHBOUR);
					helper.assertBlockPresent(source, SOURCE);
				})
				.thenSucceed();
	}

	private static void sinkInStone(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 0, 0), new BlockPos(6, 1, 6))) {
			helper.setBlock(pos, Blocks.STONE);
		}
	}

	/** Gives the block at {@code pos} its random ticks, on the state the level holds at each one. */
	private static void tick(GameTestHelper helper, BlockPos pos) {
		ServerLevel level = helper.getLevel();
		for (int i = 0; i < TICKS; i++) {
			helper.getBlockState(pos).randomTick(level, helper.absolutePos(pos), level.getRandom());
		}
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
