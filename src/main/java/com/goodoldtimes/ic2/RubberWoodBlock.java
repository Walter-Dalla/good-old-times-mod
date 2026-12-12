package com.goodoldtimes.ic2;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * The rubber tree's wood. A grown trunk block is {@link Resin#NATURAL} or carries a resin hole on
 * one horizontal side, {@link #FACING}: a {@link Resin#WET} hole gives resin to the treetap and
 * turns {@link Resin#DRY}; a dry hole is looked at every {@link #DRY_LOOK_TICKS} ticks (and on the
 * block's random ticks, as in 1.2.5) and fills up again on one chance in {@link #REFILL_CHANCE}. A
 * block placed by a player is {@link Resin#NONE}: no hole, and no resin when mined.
 */
public class RubberWoodBlock extends Block {
	/** Ticks between two looks at a dry hole. */
	public static final int DRY_LOOK_TICKS = 100;
	/** A dry hole turns wet on one chance in this many per look. */
	public static final int REFILL_CHANCE = 200;

	public static final EnumProperty<Resin> RESIN = EnumProperty.create("resin", Resin.class);
	/** The side of the hole; meaningless for {@link Resin#NONE} and {@link Resin#NATURAL}. */
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

	/** What the block holds in place of the 1.2.5 metadata. */
	public enum Resin implements StringRepresentable {
		/** Placed by a player: no hole. */
		NONE("none"),
		/** Grown with the tree, no hole (or a hole closed for good by the treetap). */
		NATURAL("natural"),
		/** A hole full of resin. */
		WET("wet"),
		/** A hole the treetap emptied. */
		DRY("dry");

		private final String name;

		Resin(String name) {
			this.name = name;
		}

		@Override
		public String getSerializedName() {
			return name;
		}

		/** A hole on {@link #FACING}: wet or dry. */
		public boolean hasHole() {
			return this == WET || this == DRY;
		}
	}

	public RubberWoodBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(RESIN, Resin.NONE).setValue(FACING, Direction.NORTH));
	}

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return state.getValue(RESIN) == Resin.DRY;
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		look(state, level, pos, random);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		look(state, level, pos, random);
	}

	/** A dry hole turns wet on one chance in {@link #REFILL_CHANCE}; otherwise the next look is scheduled. */
	private void look(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (state.getValue(RESIN) != Resin.DRY) {
			return;
		}
		if (random.nextInt(REFILL_CHANCE) == 0) {
			level.setBlock(pos, state.setValue(RESIN, Resin.WET), UPDATE_ALL);
		} else {
			level.scheduleTick(pos, this, DRY_LOOK_TICKS);
		}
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
		builder.add(RESIN, FACING);
	}
}
