package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.core.FeatureStepArea;
import com.goodoldtimes.redpower.MarbleFeature;
import com.goodoldtimes.redpower.RedPowerStone;
import com.goodoldtimes.redpower.VolcanoFeature;
import com.goodoldtimes.redpower.world.MarbleVein;
import com.goodoldtimes.redpower.world.Volcano;
import com.mojang.serialization.MapCodec;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelWriter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.Fluids;

/** In-world checks of the RedPower 2 marble and basalt blocks and the volcano. */
public class RedPowerStoneGameTests {
	/** Marble budget of {@link #marbleVeinLinesACave}. */
	private static final int VEIN = 50;

	/** The three basalts resist explosions with 12, the two marbles with 6. */
	@GameTest
	public void basaltResistsTwiceTheMarble(GameTestHelper helper) {
		for (Block basalt : List.of(RedPowerStone.BASALT, RedPowerStone.BASALT_COBBLESTONE, RedPowerStone.BASALT_BRICK)) {
			helper.assertValueEqual(12.0F, basalt.getExplosionResistance(), "explosion resistance of " + basalt);
		}
		for (Block marble : List.of(RedPowerStone.MARBLE, RedPowerStone.MARBLE_BRICK)) {
			helper.assertValueEqual(6.0F, marble.getExplosionResistance(), "explosion resistance of " + marble);
		}
		helper.succeed();
	}

	/** Basalt mined with a pickaxe drops its cobblestone; with Silk Touch, itself. */
	@GameTest
	public void basaltDropsCobblestone(GameTestHelper helper) {
		BlockPos basalt = new BlockPos(2, 1, 2);
		helper.setBlock(basalt, RedPowerStone.BASALT);
		ServerLevel level = helper.getLevel();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack silk = new ItemStack(Items.IRON_PICKAXE);
		silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
		List<ItemStack> mined = Block.getDrops(helper.getBlockState(basalt), level, helper.absolutePos(basalt), null, player, new ItemStack(Items.WOODEN_PICKAXE));
		check(helper, mined.size() == 1 && mined.getFirst().is(RedPowerStone.BASALT_COBBLESTONE_ITEM) && mined.getFirst().getCount() == 1, "mined: " + mined);
		List<ItemStack> silked = Block.getDrops(helper.getBlockState(basalt), level, helper.absolutePos(basalt), null, player, silk);
		check(helper, silked.size() == 1 && silked.getFirst().is(RedPowerStone.BASALT_ITEM), "with Silk Touch: " + silked);
		helper.succeed();
	}

	@GameTest
	public void basaltCobblestoneSmeltsToBasalt(GameTestHelper helper) {
		SingleRecipeInput input = new SingleRecipeInput(new ItemStack(RedPowerStone.BASALT_COBBLESTONE_ITEM));
		ItemStack smelted = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.SMELTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
		check(helper, smelted.is(RedPowerStone.BASALT_ITEM) && smelted.getCount() == 1, "smelted: " + smelted);
		helper.succeed();
	}

	/**
	 * A box of stone with one air cell in it: the vein starts over the cell and lines its roof and its
	 * four walls, and turns exactly its budget into marble. The floor of the cell is four steps from
	 * the start, beyond what this budget reaches.
	 */
	@GameTest
	public void marbleVeinLinesACave(GameTestHelper helper) {
		BlockPos cell = new BlockPos(3, 3, 3);
		BlockPos low = new BlockPos(0, 0, 0);
		BlockPos high = new BlockPos(6, 7, 6);
		for (BlockPos pos : BlockPos.betweenClosed(low, high)) {
			helper.setBlock(pos, pos.equals(cell) ? Blocks.AIR : Blocks.STONE);
		}
		BlockPos at = helper.absolutePos(cell);
		MarbleFeature.LevelWorld world = new MarbleFeature.LevelWorld(helper.getLevel(), new MarbleFeature(), at);
		check(helper, MarbleVein.place(world, at.getX(), at.getY(), at.getZ(), VEIN), "no vein");

		check(helper, helper.getBlockState(cell).isAir(), "the cell holds " + helper.getBlockState(cell));
		for (Direction side : Direction.values()) {
			if (side != Direction.DOWN) {
				helper.assertBlockPresent(RedPowerStone.MARBLE, cell.relative(side));
			}
		}
		int marble = 0;
		int stone = 0;
		for (BlockPos pos : BlockPos.betweenClosed(low, high)) {
			BlockState state = helper.getBlockState(pos);
			marble += state.is(RedPowerStone.MARBLE) ? 1 : 0;
			stone += state.is(Blocks.STONE) ? 1 : 0;
		}
		check(helper, marble == VEIN, marble + " marble");
		check(helper, stone == 7 * 8 * 7 - 1 - VEIN, stone + " stone left");
		helper.succeed();
	}

	/**
	 * A stone column over a lava source, with a tree on top: the chimney takes the column up to its
	 * surface under the tree, lava cased in basalt on its four sides, and one lava more closes it.
	 */
	@GameTest(skyAccess = true)
	public void volcanoRisesFromLava(GameTestHelper helper) {
		BlockPos lava = new BlockPos(3, 1, 3);
		int height = 4;
		for (BlockPos pos : BlockPos.betweenClosed(lava.offset(-1, 0, -1), lava.offset(1, height - 1, 1))) {
			helper.setBlock(pos, Blocks.STONE);
		}
		helper.setBlock(lava, Blocks.LAVA);
		helper.setBlock(lava.above(height), Blocks.OAK_LOG);
		helper.setBlock(lava.above(height + 1), Blocks.OAK_LEAVES);
		BlockPos at = helper.absolutePos(lava);
		VolcanoFeature.LevelWorld world = new VolcanoFeature.LevelWorld(helper.getLevel(), new VolcanoFeature(), at);
		check(helper, !Volcano.place(world, bound -> 0, at.getX(), at.getY() + 1, at.getZ(), 0), "a volcano rose from stone");
		check(helper, Volcano.place(world, bound -> 0, at.getX(), at.getY(), at.getZ(), 0), "no volcano");

		for (int y = 0; y < height; y++) {
			check(helper, world.isStillLava(at.getX(), at.getY() + y, at.getZ()), "no lava at step " + y);
			for (Direction side : Direction.Plane.HORIZONTAL) {
				helper.assertBlockPresent(RedPowerStone.BASALT, lava.above(y).relative(side));
			}
			helper.assertBlockPresent(Blocks.STONE, lava.offset(1, y, 1));
		}
		check(helper, world.isStillLava(at.getX(), at.getY() + height, at.getZ()), "the lava does not close the top");
		helper.assertBlockPresent(Blocks.OAK_LEAVES, lava.above(height + 1));
		// no lava runs off before the next run
		helper.setBlock(lava.above(height), Blocks.AIR);
		helper.succeed();
	}

	/** What the volcano's world reads from the level, and that its lava tick reaches the level. */
	@GameTest(skyAccess = true)
	public void volcanoWorldReadsTheLevel(GameTestHelper helper) {
		BlockPos spot = new BlockPos(3, 2, 3);
		helper.setBlock(spot.below(), Blocks.GRASS_BLOCK);
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(spot);
		int x = at.getX();
		int y = at.getY();
		int z = at.getZ();
		VolcanoFeature.LevelWorld world = new VolcanoFeature.LevelWorld(level, new VolcanoFeature(), at);
		for (Block block : List.of(Blocks.AIR, Blocks.WATER, Blocks.BIRCH_LOG, Blocks.SPRUCE_LEAVES, Blocks.VINE, Blocks.SNOW, Blocks.ICE, Blocks.DANDELION, Blocks.SHORT_GRASS)) {
			level.setBlock(at, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			check(helper, world.isReplaceable(x, y, z), block + " is not replaceable");
			check(helper, world.isTreePart(x, y, z) == (block == Blocks.BIRCH_LOG || block == Blocks.SPRUCE_LEAVES || block == Blocks.VINE), block + " as a tree part");
			check(helper, world.isSnowLayer(x, y, z) == (block == Blocks.SNOW), block + " as a snow layer");
		}
		for (Block block : List.of(Blocks.STONE, Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.LAVA, RedPowerStone.BASALT)) {
			level.setBlock(at, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			check(helper, !world.isReplaceable(x, y, z), block + " is replaceable");
		}
		check(helper, world.surface(x, z) == y + 1, "surface " + world.surface(x, z) + ", highest block at " + y);
		check(helper, world.bottom() == level.getMinY(), "bottom " + world.bottom());
		check(helper, world.top() == level.getMaxY() - 2, "top " + world.top() + ", highest block of the world " + level.getMaxY());
		check(helper, !world.isReplaceable(x + 32, y + 8, z), "air two chunks away is replaceable");
		// on the air above: lava placed in the level schedules a tick of its own
		check(helper, !level.getFluidTicks().hasScheduledTick(at.above(), Fluids.LAVA), "a lava tick before any");
		world.tickLava(x, y + 1, z);
		check(helper, level.getFluidTicks().hasScheduledTick(at.above(), Fluids.LAVA), "no lava tick scheduled");
		helper.succeed();
	}

	/**
	 * The largest budget, far more than fits in a free cone: the basalt fills up to the edge of the
	 * nine chunks around the origin and none stands on the columns just outside. The cone leaves the
	 * structure, so the padding keeps it off the neighbouring tests and it is removed at the end.
	 */
	@GameTest(skyAccess = true, padding = 40)
	public void volcanoStaysInsideNineChunks(GameTestHelper helper) {
		BlockPos lava = new BlockPos(3, 1, 3);
		helper.setBlock(lava, Blocks.LAVA);
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(lava);
		int minX = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(at.getX()) - 1);
		int minZ = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(at.getZ()) - 1);
		int maxX = minX + 47;
		int maxZ = minZ + 47;
		VolcanoFeature.LevelWorld world = new VolcanoFeature.LevelWorld(level, new VolcanoFeature(), at);
		try {
			RandomSource random = RandomSource.create(1);
			check(helper, Volcano.place(world, random::nextInt, at.getX(), at.getY(), at.getZ(), VolcanoFeature.BUDGET_DRAW - 1), "no volcano");
			int atTheEdge = 0;
			for (int x = minX - 1; x <= maxX + 1; x++) {
				for (int z = minZ - 1; z <= maxZ + 1; z++) {
					if (x < minX || x > maxX || z < minZ || z > maxZ) {
						check(helper, basaltIn(level, x, z) == 0, "basalt outside the nine chunks, at " + x + " " + z);
					} else if (x == minX || x == maxX || z == minZ || z == maxZ) {
						atTheEdge += basaltIn(level, x, z);
					}
				}
			}
			check(helper, atTheEdge > 0, "the cone never reached the edge");
		} finally {
			removeVolcano(level, minX, minZ, maxX, maxZ);
		}
		helper.succeed();
	}

	/**
	 * The feature itself, with a seed whose first draw is a budget of 31: from the air cell of a box of
	 * stone it turns that many blocks into marble, the one over the cell first.
	 */
	@GameTest
	public void marbleFeaturePlacesItsDrawnBudget(GameTestHelper helper) {
		long seed = 5136L;
		int budget = 31;
		check(helper, RandomSource.create(seed).nextInt(MarbleFeature.BUDGET_DRAW) == budget, "the seed draws another budget");
		BlockPos cell = new BlockPos(3, 3, 3);
		BlockPos low = new BlockPos(0, 0, 0);
		BlockPos high = new BlockPos(6, 7, 6);
		for (BlockPos pos : BlockPos.betweenClosed(low, high)) {
			helper.setBlock(pos, pos.equals(cell) ? Blocks.AIR : Blocks.STONE);
		}
		ServerLevel level = helper.getLevel();
		check(helper, new MarbleFeature().place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed), helper.absolutePos(cell)), "no vein");
		helper.assertBlockPresent(RedPowerStone.MARBLE, cell.above());
		int marble = 0;
		for (BlockPos pos : BlockPos.betweenClosed(low, high)) {
			marble += helper.getBlockState(pos).is(RedPowerStone.MARBLE) ? 1 : 0;
		}
		check(helper, marble == budget, marble + " marble");
		helper.succeed();
	}

	/**
	 * The feature itself, with a seed whose first draw is a budget of 15: over the lava source the
	 * column is lava cased in basalt, and the cone around it has 15 blocks of basalt. The barrier
	 * walls hold the small cone inside the structure.
	 */
	@GameTest(skyAccess = true)
	public void volcanoFeaturePlacesItsDrawnBudget(GameTestHelper helper) {
		long seed = 110348L;
		int budget = 15;
		check(helper, RandomSource.create(seed).nextInt(VolcanoFeature.BUDGET_DRAW) == budget, "the seed draws another budget");
		BlockPos lava = new BlockPos(3, 1, 3);
		helper.setBlock(lava, Blocks.LAVA);
		helper.setBlock(lava.above(), Blocks.STONE);
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(lava);
		try {
			check(helper, new VolcanoFeature().place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed), at), "no volcano");
			for (BlockPos pos : List.of(lava, lava.above())) {
				helper.assertBlockPresent(Blocks.LAVA, pos);
				for (Direction side : Direction.Plane.HORIZONTAL) {
					helper.assertBlockPresent(RedPowerStone.BASALT, pos.relative(side));
				}
			}
			int basalt = 0;
			for (int x = at.getX() - 3; x <= at.getX() + 4; x++) {
				for (int z = at.getZ() - 3; z <= at.getZ() + 4; z++) {
					basalt += basaltIn(level, x, z);
				}
			}
			check(helper, basalt == 2 * 4 + budget, basalt + " basalt in the structure");
		} finally {
			// no lava runs off before the next run; one column past the structure on each side
			removeVolcano(level, at.getX() - 4, at.getZ() - 4, at.getX() + 5, at.getZ() + 5);
		}
		helper.succeed();
	}

	private static int basaltIn(ServerLevel level, int x, int z) {
		int found = 0;
		for (int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1; y >= level.getMinY(); y--) {
			found += level.getBlockState(new BlockPos(x, y, z)).is(RedPowerStone.BASALT) ? 1 : 0;
		}
		return found;
	}

	/** Takes the basalt and the lava out of the columns from one corner to the other, with no neighbour update. */
	private static void removeVolcano(ServerLevel level, int minX, int minZ, int maxX, int maxZ) {
		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				for (int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1; y >= level.getMinY(); y--) {
					BlockPos pos = new BlockPos(x, y, z);
					BlockState state = level.getBlockState(pos);
					if (state.is(RedPowerStone.BASALT) || state.is(Blocks.LAVA)) {
						level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
					}
				}
			}
		}
	}

	/**
	 * A feature step reaches the chunk of its origin and the eight around it. The block stays in the
	 * structure and the origin moves, on each side of each axis, from the last column that reaches
	 * the block to the next one: out of reach the block reads as the outside state and is not written.
	 */
	@GameTest
	public void featureStepAreaEndsOneChunkAway(GameTestHelper helper) {
		BlockPos spot = new BlockPos(3, 2, 3);
		BlockPos at = helper.absolutePos(spot);
		int minX = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(at.getX()));
		int minZ = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(at.getZ()));
		for (boolean checksHeight : List.of(true, false)) {
			checkReach(helper, spot, new BlockPos(minX - 16, at.getY(), at.getZ()), checksHeight, true);
			checkReach(helper, spot, new BlockPos(minX - 17, at.getY(), at.getZ()), checksHeight, false);
			checkReach(helper, spot, new BlockPos(minX + 31, at.getY(), at.getZ()), checksHeight, true);
			checkReach(helper, spot, new BlockPos(minX + 32, at.getY(), at.getZ()), checksHeight, false);
			checkReach(helper, spot, new BlockPos(at.getX(), at.getY(), minZ - 16), checksHeight, true);
			checkReach(helper, spot, new BlockPos(at.getX(), at.getY(), minZ - 17), checksHeight, false);
			checkReach(helper, spot, new BlockPos(at.getX(), at.getY(), minZ + 31), checksHeight, true);
			checkReach(helper, spot, new BlockPos(at.getX(), at.getY(), minZ + 32), checksHeight, false);
		}
		helper.succeed();
	}

	private static void checkReach(GameTestHelper helper, BlockPos spot, BlockPos origin, boolean checksHeight, boolean reached) {
		helper.setBlock(spot, Blocks.STONE);
		BlockPos at = helper.absolutePos(spot);
		String where = "from the origin " + origin + " the block at " + at + ", checksHeight " + checksHeight + ", ";
		FeatureStepArea area = new FeatureStepArea(helper.getLevel(), new MarbleFeature(), origin, Blocks.SPONGE.defaultBlockState(), checksHeight);
		check(helper, area.inReach(at.getX(), at.getZ()) == reached, where + "inReach is " + !reached);
		BlockState read = area.state(at.getX(), at.getY(), at.getZ());
		check(helper, read.is(reached ? Blocks.STONE : Blocks.SPONGE), where + "reads as " + read);
		area.set(at.getX(), at.getY(), at.getZ(), RedPowerStone.MARBLE.defaultBlockState());
		check(helper, helper.getBlockState(spot).is(reached ? RedPowerStone.MARBLE : Blocks.STONE), where + "is " + helper.getBlockState(spot) + " after the write");
	}

	/**
	 * The lowest and the highest block of the world are read and written, the ones past them never
	 * written; those read as the outside state with {@code checksHeight} and as the level's answer
	 * without it. The writes are only noted down: they would fall outside the structure.
	 */
	@GameTest
	public void featureStepAreaEndsAtTheBuildHeight(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(new BlockPos(3, 2, 3));
		int x = at.getX();
		int z = at.getZ();
		BlockState outside = Blocks.SPONGE.defaultBlockState();
		for (boolean checksHeight : List.of(true, false)) {
			NotedWrites writes = new NotedWrites(new ArrayList<>());
			FeatureStepArea area = new FeatureStepArea(level, writes, at, outside, checksHeight);
			for (int y : new int[] {level.getMinY() - 1, level.getMinY(), level.getMaxY(), level.getMaxY() + 1}) {
				boolean inside = y >= level.getMinY() && y <= level.getMaxY();
				BlockState expected = inside || !checksHeight ? level.getBlockState(new BlockPos(x, y, z)) : outside;
				BlockState read = area.state(x, y, z);
				check(helper, read == expected, "Y " + y + ", checksHeight " + checksHeight + ", reads as " + read + ", not " + expected);
				area.set(x, y, z, RedPowerStone.MARBLE.defaultBlockState());
			}
			List<BlockPos> expected = List.of(new BlockPos(x, level.getMinY(), z), new BlockPos(x, level.getMaxY(), z));
			check(helper, writes.positions().equals(expected), "checksHeight " + checksHeight + ", written: " + writes.positions());
		}
		helper.succeed();
	}

	/** A feature that notes where it is told to write and changes nothing. */
	private record NotedWrites(List<BlockPos> positions) implements Feature {
		@Override
		public MapCodec<MarbleFeature> codec() {
			return MarbleFeature.CODEC;
		}

		@Override
		public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
			return false;
		}

		@Override
		public void setBlock(LevelWriter level, BlockPos pos, BlockState state) {
			positions.add(pos);
		}
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
