package com.goodoldtimes.forestry;

import com.goodoldtimes.forestry.cultivation.GermlingRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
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

	/** As many as the game's bone meal shows. */
	private static final int GROWTH_PARTICLES = 15;
	/** Wide enough to be seen around the trunk that takes the germling's place. */
	private static final double PARTICLE_SPREAD = 0.5;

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
		switch (GermlingRule.tick(kind, state.getValue(MATURE), light, random::nextInt)) {
			case MATURE -> level.setBlock(pos, state.setValue(MATURE, true), UPDATE_ALL);
			case GROW -> FarmGrowth.grow(level, pos, random);
			case NOTHING -> {
			}
		}
	}

	/**
	 * A bone meal grows it at once, and is used up only then. It is answered here and not as a
	 * {@code BonemealableBlock}, whose bone meal is spent before the growth is known to fit.
	 */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hitResult) {
		if (!stack.is(Items.BONE_MEAL) || !player.mayUseItemAt(pos, hitResult.getDirection(), stack)) {
			return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
		}
		if (!(level instanceof ServerLevel server)) {
			return InteractionResult.SUCCESS;
		}
		if (!FarmGrowth.growWithBoneMeal(server, pos, server.getRandom())) {
			return InteractionResult.PASS;
		}
		stack.consume(1, player);
		// BoneMealItem.addGrowthParticles shows nothing on a block that is not a BonemealableBlock.
		server.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, GROWTH_PARTICLES,
				PARTICLE_SPREAD, PARTICLE_SPREAD, PARTICLE_SPREAD, 0.0);
		return InteractionResult.SUCCESS;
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
