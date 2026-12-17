package com.goodoldtimes.portalgun;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.FieldRule;
import com.goodoldtimes.portalgun.rule.PortalColour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One cell of the veil between two emitters ({@code docs/modpack/portal-gun-dispositivos.md}, section
 * "Campo de desintegração"). {@link DissolvingFieldEmitterBlock} places it; it goes away when either of
 * its two neighbours along its axis is neither a veil cell nor an emitter, so a row collapses cell
 * by cell. What it does to an entity inside ({@link #closePortals}) an emitter that is on does too.
 */
public class DissolvingFieldBlock extends Block {
	/** The line from emitter to emitter. */
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

	private static final VoxelShape ALONG_X = box(0.0, 0.0, 7.2, 16.0, 16.0, 8.8);
	private static final VoxelShape ALONG_Z = box(7.2, 0.0, 0.0, 8.8, 16.0, 16.0);

	public DissolvingFieldBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS);
	}

	/** The thin upright plane of a field along {@code axis}. */
	static VoxelShape plane(Direction.Axis axis) {
		return axis == Direction.Axis.X ? ALONG_X : ALONG_Z;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return plane(state.getValue(AXIS));
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		boolean quarter = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
		return quarter ? state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) : state;
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, @Nullable Orientation orientation,
			boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighbor, orientation, movedByPiston);
		if (level.isClientSide()) {
			return;
		}
		Direction.Axis axis = state.getValue(AXIS);
		BlockState before = level.getBlockState(pos.relative(axis, -1));
		BlockState after = level.getBlockState(pos.relative(axis, 1));
		if (!FieldRule.fieldStays(isFieldOrEmitter(before) && isFieldOrEmitter(after))) {
			if (isEmitter(before, axis) || isEmitter(after, axis)) {
				sound(level, pos, PortalGunSounds.FIELD_STOP, PortalGunSounds.VOLUME_FIELD_STOP);
			}
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), UPDATE_ALL);
		}
		FallingAbove.drop(level, pos);
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects,
			boolean intersects) {
		closePortals(level, entity);
	}

	/** Whether {@code state} is an emitter whose field runs along {@code axis}. */
	static boolean isEmitter(BlockState state, Direction.Axis axis) {
		return state.is(PortalGunFixtures.DISSOLVING_FIELD_EMITTER)
				&& state.getValue(DissolvingFieldEmitterBlock.FACING).getAxis() == axis;
	}

	/** Whether {@code state} is an emitter or a veil cell of {@code axis}. */
	static boolean isOfAxis(BlockState state, Direction.Axis axis) {
		return isEmitter(state, axis) || state.is(PortalGunFixtures.DISSOLVING_FIELD) && state.getValue(AXIS) == axis;
	}

	private static boolean isFieldOrEmitter(BlockState state) {
		return state.is(PortalGunFixtures.DISSOLVING_FIELD) || state.is(PortalGunFixtures.DISSOLVING_FIELD_EMITTER);
	}

	static void sound(Level level, BlockPos pos, SoundEvent sound, float volume) {
		level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound, SoundSource.BLOCKS, volume, 1.0F);
	}

	/**
	 * What the field does to {@code entity}: closes the open portals of every gun a player carries, or
	 * of a gun lying as an item, with the reset sound when one closed. A gun with one pair per player
	 * has no player while it lies on the ground, so it closes nothing. Nothing else is touched.
	 */
	static void closePortals(Level level, Entity entity) {
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		boolean closed = false;
		if (entity instanceof Player player) {
			Inventory inventory = player.getInventory();
			for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
				ItemStack stack = inventory.getItem(slot);
				if (stack.getItem() instanceof PortalGunItem) {
					closed |= closePair(server, stack, PortalGunItem.key(stack, player));
				}
			}
		} else if (entity instanceof ItemEntity item && item.getItem().getItem() instanceof PortalGunItem) {
			closed = closePair(server, item.getItem(), ChannelKey.of(PortalGunItem.channel(item.getItem()), ""));
		}
		if (closed) {
			level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), PortalGunSounds.RESET, entity.getSoundSource(),
					PortalGunSounds.VOLUME_RESET, 1.0F);
		}
	}

	/** Closes the open portals of {@code key} that {@code gun} may fire; whether there was one. */
	private static boolean closePair(ServerLevel level, ItemStack gun, ChannelKey key) {
		PortalNetwork network = PortalNetwork.of(level);
		int open = network.mask(key);
		boolean closed = false;
		for (PortalColour colour : PortalColour.values()) {
			if ((open & colour.bit()) != 0 && FieldRule.closes(PortalGunItem.single(gun), colour)) {
				network.closeColour(level, key, colour);
				closed = true;
			}
		}
		return closed;
	}
}
