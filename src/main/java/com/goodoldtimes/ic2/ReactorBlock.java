package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.item.WrenchRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The nuclear reactor: no facing, {@link #ACTIVE} while it looks on (hull heat from 1000 or any
 * output). Right click opens its screen, except with a reactor chamber in hand, which is placed
 * instead. The hot hull puffs smoke and flames on top. {@link #OUTPUT_LEVEL} is the output band the
 * sounds follow; the models do not depend on it.
 */
public class ReactorBlock extends BaseEntityBlock implements Wrenchable {
	/** The same property as the machines', so {@link MachineBlock#setActive} sets it. */
	public static final BooleanProperty ACTIVE = MachineBlock.ACTIVE;
	/** Band of the reactor's output: 0 none, 1 below 40 EU per tick, 2 below 80, 3 from 80. */
	public static final IntegerProperty OUTPUT_LEVEL = IntegerProperty.create("output_level", 0, 3);
	/** Output, in EU per tick, from which the medium band starts. */
	private static final int MEDIUM_OUTPUT = 40;
	/** Output, in EU per tick, from which the high band starts. */
	private static final int HIGH_OUTPUT = 80;

	/** Hull heat per smoke puff the particles may draw. */
	private static final int HEAT_PER_PUFF = 1000;

	public ReactorBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(ACTIVE, false).setValue(OUTPUT_LEVEL, 0));
	}

	/** The {@link #OUTPUT_LEVEL} of an output in EU per tick. */
	public static int outputLevel(int output) {
		if (output <= 0) {
			return 0;
		}
		return output < MEDIUM_OUTPUT ? 1 : output < HIGH_OUTPUT ? 2 : 3;
	}

	/** Writes the band of {@code output} into the reactor's state at {@code pos} when it changed. */
	static void setOutputLevel(Level level, BlockPos pos, int output) {
		BlockState state = level.getBlockState(pos);
		int band = outputLevel(output);
		if (state.hasProperty(OUTPUT_LEVEL) && state.getValue(OUTPUT_LEVEL) != band) {
			level.setBlock(pos, state.setValue(OUTPUT_LEVEL, band), Block.UPDATE_ALL);
		}
	}

	@Override
	public WrenchRule.Target wrenchTarget() {
		return WrenchRule.Target.NUCLEAR_REACTOR;
	}

	/** A wrench acts before the reactor's screen; a reactor chamber in hand is placed, not used on the reactor. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hitResult) {
		if (stack.is(Ic2Reactor.REACTOR_CHAMBER_ITEM)) {
			return InteractionResult.PASS;
		}
		return Wrenchable.useItemOn(stack, level, pos, player, hand, hitResult);
	}

	/** Right click without sneaking opens the reactor's screen. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel) {
			MenuProvider provider = getMenuProvider(state, level, pos);
			if (provider != null) {
				player.openMenu(provider);
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** Client side: the hull's smoke and flames, by its heat. */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (level.getBlockEntity(pos) instanceof ReactorBlockEntity reactor) {
			heatParticles(level, pos, reactor.heat(), random);
		}
	}

	/**
	 * Smoke and flames on top of the block at {@code pos}, from a reactor hull at {@code heat}: a
	 * random number of puffs below heat ÷ 1000, then as many flames as that number less 3 to 6.
	 * Nothing below 1000 heat.
	 */
	static void heatParticles(Level level, BlockPos pos, int heat, RandomSource random) {
		int bound = heat / HEAT_PER_PUFF;
		if (bound <= 0) {
			return;
		}
		int puffs = random.nextInt(bound);
		for (int n = 0; n < puffs; n++) {
			level.addParticle(ParticleTypes.SMOKE, pos.getX() + random.nextFloat(), pos.getY() + 0.95, pos.getZ() + random.nextFloat(), 0.0, 0.0,
					0.0);
		}
		int flames = puffs - (random.nextInt(4) + 3);
		for (int n = 0; n < flames; n++) {
			level.addParticle(ParticleTypes.FLAME, pos.getX() + random.nextFloat(), pos.getY() + 1.0, pos.getZ() + random.nextFloat(), 0.0, 0.0,
					0.0);
		}
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ReactorBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, Ic2Reactor.REACTOR_BLOCK_ENTITY, ReactorBlockEntity::serverTick);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(ACTIVE, OUTPUT_LEVEL);
	}
}
