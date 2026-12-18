package com.goodoldtimes.portalgun;

import java.util.OptionalInt;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.FieldRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The emitter of the dissolving field ({@code docs/modpack/portal-gun-dispositivos.md}, section "Campo de
 * desintegração"): it hangs on the side of a solid block and, when placed, fills the gap to an
 * emitter of the same axis in front of it with {@link DissolvingFieldBlock}. While it is on
 * ({@link FieldRule#emitterOn}) it acts on what touches it as a veil cell does.
 */
public class DissolvingFieldEmitterBlock extends HorizontalDirectionalBlock {
	public DissolvingFieldEmitterBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return DissolvingFieldBlock.plane(state.getValue(FACING).getAxis());
	}

	/**
	 * Facing away from the clicked side; null, so nothing is placed, on a top or bottom face, on
	 * leaves and on a block that is not solid.
	 */
	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction face = context.getClickedFace();
		if (face.getAxis().isVertical()) {
			return null;
		}
		BlockPos wall = context.getClickedPos().relative(face.getOpposite());
		if (context.getLevel().getBlockState(wall).is(BlockTags.LEAVES) || !isSolid(context.getLevel(), wall)) {
			return null;
		}
		return defaultBlockState().setValue(FACING, face);
	}

	/** The gap to the emitter in front, if there is one, becomes veil, with the start sound at both ends. */
	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (level.isClientSide()) {
			return;
		}
		Direction facing = state.getValue(FACING);
		OptionalInt span = FieldRule.span(steps -> cell(level.getBlockState(pos.relative(facing, steps)), facing.getAxis()));
		if (span.isEmpty()) {
			return;
		}
		int gap = span.getAsInt();
		BlockState veil = PortalGunFixtures.DISSOLVING_FIELD.defaultBlockState().setValue(DissolvingFieldBlock.AXIS, facing.getAxis());
		DissolvingFieldBlock.sound(level, pos.relative(facing, gap + 1), PortalGunSounds.FIELD_START, PortalGunSounds.VOLUME_FIELD_START);
		// From the far end: a cell hears of a change only when the next one is placed, and then both its sides hold.
		for (int steps = gap; steps >= 1; steps--) {
			level.setBlock(pos.relative(facing, steps), veil, UPDATE_ALL);
		}
		DissolvingFieldBlock.sound(level, pos, PortalGunSounds.FIELD_START, PortalGunSounds.VOLUME_FIELD_START);
	}

	private static FieldRule.Cell cell(BlockState state, Direction.Axis axis) {
		if (state.isAir() || state.is(BlockTags.FIRE) || state.is(Blocks.SNOW)) {
			return FieldRule.Cell.EMPTY;
		}
		return DissolvingFieldBlock.isEmitter(state, axis) ? FieldRule.Cell.EMITTER_SAME_AXIS : FieldRule.Cell.OTHER;
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, @Nullable Orientation orientation,
			boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighbor, orientation, movedByPiston);
		if (level.isClientSide()) {
			return;
		}
		Direction facing = state.getValue(FACING);
		if (!FieldRule.emitterStays(isSolid(level, pos.relative(facing)) || isSolid(level, pos.relative(facing.getOpposite())))) {
			if (isOn(state, level, pos)) {
				DissolvingFieldBlock.sound(level, pos, PortalGunSounds.FIELD_STOP, PortalGunSounds.VOLUME_FIELD_STOP);
			}
			dropResources(state, level, pos);
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), UPDATE_ALL);
		}
		FallingAbove.drop(level, pos);
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects,
			boolean intersects) {
		if (isOn(state, level, pos)) {
			DissolvingFieldBlock.closePortals(level, entity);
		}
	}

	private static boolean isOn(BlockState state, Level level, BlockPos pos) {
		Direction facing = state.getValue(FACING);
		BlockPos front = pos.relative(facing);
		BlockPos back = pos.relative(facing.getOpposite());
		return FieldRule.emitterOn(
				DissolvingFieldBlock.isOfAxis(level.getBlockState(front), facing.getAxis())
						|| DissolvingFieldBlock.isOfAxis(level.getBlockState(back), facing.getAxis()),
				isSolid(level, front) && isSolid(level, back));
	}

	/** An opaque full cube, the original's solid block: today's redstone conductors, which leave out glass and leaves as it did. */
	private static boolean isSolid(Level level, BlockPos pos) {
		return level.getBlockState(pos).isRedstoneConductor(level, pos);
	}
}
