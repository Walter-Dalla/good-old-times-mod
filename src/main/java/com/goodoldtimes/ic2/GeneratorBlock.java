package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.generator.GeneratorKind;
import com.goodoldtimes.ic2.item.WrenchRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * One of the five generators, by its {@link GeneratorKind}. Its {@link #FACING} is horizontal,
 * turned to the player at placement; it is {@link #ACTIVE} while it looks lit. Right click opens
 * its screen. The lit fuel generator shows flame and smoke on its front.
 */
public class GeneratorBlock extends BaseEntityBlock implements Wrenchable {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

	/** How far in front of the face the flame sits, from the block's centre. */
	private static final double FLAME_OFFSET = 0.52;
	/** The flame rises up to 6 pixels above the bottom of the front. */
	private static final double FLAME_HEIGHT = 6.0 / 16.0;
	/** Half the width of the strip of the front the flame wanders over. */
	private static final double FLAME_SPREAD = 0.3;

	private final GeneratorKind kind;

	public GeneratorBlock(GeneratorKind kind, Properties properties) {
		super(properties);
		this.kind = kind;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ACTIVE, false));
	}

	public GeneratorKind kind() {
		return kind;
	}

	/** The front faces the player: placed while looking north, it faces south. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public WrenchRule.Target wrenchTarget() {
		return switch (kind) {
			case GENERATOR -> WrenchRule.Target.GENERATOR;
			case GEOTHERMAL -> WrenchRule.Target.GEOTHERMAL_GENERATOR;
			case WATER_MILL -> WrenchRule.Target.WATER_MILL;
			case SOLAR_PANEL -> WrenchRule.Target.SOLAR_PANEL;
			case WIND_MILL -> WrenchRule.Target.WIND_MILL;
		};
	}

	@Override
	public EnumProperty<Direction> wrenchFacing() {
		return FACING;
	}

	/** A wrench acts before the generator's screen. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hitResult) {
		return Wrenchable.useItemOn(stack, level, pos, player, hand, hitResult);
	}

	/** Right click without sneaking opens the generator's screen. */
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

	/** Client side: the lit fuel generator puffs smoke and a flame on its front, low on the face. */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (kind != GeneratorKind.GENERATOR || !state.getValue(ACTIVE)) {
			return;
		}
		Direction front = state.getValue(FACING);
		double along = random.nextDouble() * 2.0 * FLAME_SPREAD - FLAME_SPREAD;
		double x = pos.getX() + 0.5 + front.getStepX() * FLAME_OFFSET + front.getStepZ() * along;
		double y = pos.getY() + random.nextDouble() * FLAME_HEIGHT;
		double z = pos.getZ() + 0.5 + front.getStepZ() * FLAME_OFFSET + front.getStepX() * along;
		level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.0, 0.0);
		level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0, 0.0, 0.0);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new GeneratorBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, Ic2Generators.BLOCK_ENTITY, GeneratorBlockEntity::serverTick);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, ACTIVE);
	}
}
