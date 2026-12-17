package com.goodoldtimes.forestry;

import com.goodoldtimes.forestry.cultivation.GermlingRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A farm germling, planted by a machine in place of a sapling or a mushroom, with no item of its
 * own. Its random ticks follow {@link GermlingRule}; whether it may stay is asked only when a
 * neighbour changes, never on its tick.
 */
public class GermlingBlock extends VegetationBlock {
	/** Whether the next successful tick grows it. */
	public static final BooleanProperty MATURE = BooleanProperty.create("mature");

	/** The outline of the game's saplings. */
	private static final VoxelShape SHAPE = Block.column(12, 0, 12);

	private final GermlingRule.Kind kind;

	public GermlingBlock(GermlingRule.Kind kind, Properties properties) {
		super(properties);
		this.kind = kind;
		registerDefaultState(stateDefinition.any().setValue(MATURE, false));
	}

	public GermlingRule.Kind kind() {
		return kind;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
		return GermlingRule.standsOn(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return super.canSurvive(state, level, pos) && GermlingRule.survives(level.getRawBrightness(pos, 0), level.canSeeSky(pos));
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		// The light above is read as it is now, darker at night and in a storm.
		int light = level.getMaxLocalRawBrightness(pos.above());
		if (GermlingRule.tick(kind, state.getValue(MATURE), light, random::nextInt) == GermlingRule.Step.MATURE) {
			level.setBlock(pos, state.setValue(MATURE, true), UPDATE_ALL);
		}
	}

	/** The item it stands for; for the mushroom, either one. */
	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(GermlingRule.drop(kind, RandomSource.create()::nextInt))));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(MATURE);
	}
}
