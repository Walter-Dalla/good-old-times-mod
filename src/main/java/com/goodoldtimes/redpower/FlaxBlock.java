package com.goodoldtimes.redpower;

import com.goodoldtimes.redpower.world.FlaxRule;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Flax in the world: {@link #AGE} is the stage of {@link FlaxRule}, which decides everything else. */
public class FlaxBlock extends VegetationBlock implements BonemealableBlock {
	/** 0 to 3 growing in one block, 4 the lower half of the grown plant, 5 its upper half. */
	public static final IntegerProperty AGE = BlockStateProperties.AGE_5;

	private static final VoxelShape[] SHAPES = new VoxelShape[FlaxRule.UPPER_HALF + 1];

	static {
		for (int age = 0; age < SHAPES.length; age++) {
			SHAPES[age] = Block.box(0.0, 0.0, 0.0, 16.0, 16.0 * FlaxRule.height(age), 16.0);
		}
	}

	public FlaxBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(AGE, FlaxRule.PLANTED));
	}

	/** Whether the block at {@code pos} is farmland with any moisture. */
	static boolean isMoistFarmland(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.is(Blocks.FARMLAND) && state.getValue(FarmlandBlock.MOISTURE) > 0;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AGE);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES[state.getValue(AGE)];
	}

	/** Checked at every change beside the plant; what does not survive breaks and drops. */
	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		BlockState below = level.getBlockState(pos.below());
		return FlaxRule.survives(state.getValue(AGE), below.is(Blocks.FARMLAND),
				below.is(this) && below.getValue(AGE) == FlaxRule.LOWER_HALF, level.isEmptyBlock(pos.above()));
	}

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return state.getValue(AGE) < FlaxRule.LOWER_HALF;
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		int age = state.getValue(AGE);
		if (FlaxRule.grows(age, lightAbove(level, pos), isMoistFarmland(level, pos.below()), level.isEmptyBlock(pos.above()),
				random::nextInt)) {
			growTo(age + 1, state, level, pos);
		}
	}

	/** Refuses the bone meal, and so does not use it up, when the plant would not grow. */
	@Override
	public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
		return FlaxRule.fertilize(state.getValue(AGE), lightAbove(level, pos), isMoistFarmland(level, pos.below()),
				level.isEmptyBlock(pos.above()));
	}

	@Override
	public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
		return true;
	}

	@Override
	public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
		growTo(FlaxRule.LOWER_HALF, state, level, pos);
	}

	/**
	 * Both halves give string and seeds, each by its own draws. Computed here and not by a loot
	 * table, so whatever breaks the plant gives the same.
	 */
	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		ServerLevel level = params.getLevel();
		ItemInstance tool = params.getOptionalParameter(LootContextParams.TOOL);
		int fortune = tool == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(
				level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), tool);
		int age = state.getValue(AGE);
		FlaxRule.Dice dice = level.getRandom()::nextInt;
		List<ItemStack> drops = new ArrayList<>();
		int strings = FlaxRule.strings(age, fortune, dice);
		if (strings > 0) {
			drops.add(new ItemStack(Items.STRING, strings));
		}
		int seeds = FlaxRule.seeds(age, fortune, dice);
		if (seeds > 0) {
			drops.add(new ItemStack(RedPowerPlants.FLAX_SEEDS, seeds));
		}
		return drops;
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return new ItemStack(RedPowerPlants.FLAX_SEEDS);
	}

	/** The light above the plant with the night taken off the sky's, as in 1.2.5; the game's own crops do not count the night. */
	public static int lightAbove(LevelReader level, BlockPos pos) {
		return lightAbove(level, pos, level.dimensionType().skybox() == DimensionType.Skybox.END);
	}

	/**
	 * With {@code endSky}, only the light of torches and other blocks: the End of 1.2.5 had no sky
	 * light, and today's is always full.
	 */
	public static int lightAbove(LevelReader level, BlockPos pos, boolean endSky) {
		return endSky ? level.getBrightness(LightLayer.BLOCK, pos.above()) : level.getRawBrightness(pos.above(), level.getSkyDarken());
	}

	/** The lower block first: the upper half stands only on a lower half. */
	private void growTo(int age, BlockState state, ServerLevel level, BlockPos pos) {
		level.setBlock(pos, state.setValue(AGE, age), Block.UPDATE_ALL);
		if (FlaxRule.placesUpperHalf(age)) {
			level.setBlock(pos.above(), defaultBlockState().setValue(AGE, FlaxRule.UPPER_HALF), Block.UPDATE_ALL);
		}
	}
}
