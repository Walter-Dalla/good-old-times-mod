package com.goodoldtimes.ic2;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * IndustrialCraft 2's iron fence. It joins other iron fences like a fence (and shows a rail
 * toward a wooden fence); with no iron fence on any of its four sides it is a pole: a thin post
 * a player can climb when it is charged and the boots are metal, or slide down slowly when
 * sneaking. The magnetizer charges it through {@link #POWER}.
 */
public class IronFenceBlock extends Block {
	/** Charge of the pole, 0 to 15: each tick a player in metal boots climbs costs 1. */
	public static final IntegerProperty POWER = BlockStateProperties.POWER;
	public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
	public static final BooleanProperty EAST = BlockStateProperties.EAST;
	public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
	public static final BooleanProperty WEST = BlockStateProperties.WEST;

	/** The pole: a post from 0.375 to 0.625 across, one block high. */
	private static final VoxelShape POLE = Shapes.box(0.375, 0.0, 0.375, 0.625, 1.0, 0.625);
	/** A fence joined to another collides as a whole cell one and a half blocks high. */
	private static final VoxelShape JOINED_COLLISION = Shapes.box(0.0, 0.0, 0.0, 1.0, 1.5, 1.0);

	/** Upward speed a charged pole adds each tick. */
	static final double LIFT = 0.075F;
	/** A rising player's speed is multiplied by this each tick. */
	static final double RISE_FACTOR = 1.03F;
	/** Highest rising speed, and the highest while sneaking. */
	static final double MAX_RISE = 1.5;
	static final double MAX_RISE_SNEAKING = 0.3F;
	/** A sneaking player falling faster than this on an uncharged pole is slowed by {@link #SLIDE_FACTOR}. */
	static final double SLIDE_SPEED = -0.25;
	static final double SLIDE_FACTOR = 0.9F;

	/** The game's boots the original counted as metal. */
	private static final Set<Item> METAL_BOOTS = Set.of(Items.IRON_BOOTS, Items.GOLDEN_BOOTS, Items.CHAINMAIL_BOOTS);

	public IronFenceBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(POWER, 0)
				.setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false).setValue(WEST, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(POWER, NORTH, EAST, SOUTH, WEST);
	}

	/** True when none of the four sides holds an iron fence (a wooden fence beside it does not count). */
	public boolean isPole(BlockGetter level, BlockPos pos) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (level.getBlockState(pos.relative(side)).is(this)) {
				return false;
			}
		}
		return true;
	}

	/** Boots the pole lifts: the game's iron, golden and chainmail boots and IC2's metal ones. */
	public static boolean isMetalBoots(Item boots) {
		return METAL_BOOTS.contains(boots) || boots == Ic2Armor.BRONZE_BOOTS || boots == Ic2Armor.NANO_BOOTS
				|| boots == Ic2Armor.QUANTUM_BOOTS || boots == Ic2Armor.STATIC_BOOTS;
	}

	private boolean joins(BlockState neighbour) {
		return neighbour.is(this) || neighbour.is(BlockTags.WOODEN_FENCES);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockGetter level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		return defaultBlockState()
				.setValue(NORTH, joins(level.getBlockState(pos.north())))
				.setValue(EAST, joins(level.getBlockState(pos.east())))
				.setValue(SOUTH, joins(level.getBlockState(pos.south())))
				.setValue(WEST, joins(level.getBlockState(pos.west())));
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
			BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
		return switch (direction) {
			case NORTH -> state.setValue(NORTH, joins(neighbour));
			case EAST -> state.setValue(EAST, joins(neighbour));
			case SOUTH -> state.setValue(SOUTH, joins(neighbour));
			case WEST -> state.setValue(WEST, joins(neighbour));
			default -> state;
		};
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return isPole(level, pos) ? POLE : Shapes.block();
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return isPole(level, pos) ? POLE : JOINED_COLLISION;
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean intersects) {
		if (!(entity instanceof Player player) || !isPole(level, pos)) {
			return;
		}
		int power = state.getValue(POWER);
		Vec3 motion = player.getDeltaMovement();
		double up = motion.y;
		if (power > 0 && isMetalBoots(player.getItemBySlot(EquipmentSlot.FEET).getItem())) {
			if (level instanceof ServerLevel) {
				level.setBlock(pos, state.setValue(POWER, power - 1), Block.UPDATE_CLIENTS);
			}
			up += LIFT;
			if (up > 0.0) {
				up *= RISE_FACTOR;
				player.resetFallDistance();
			}
			up = Math.min(up, player.isShiftKeyDown() ? MAX_RISE_SNEAKING : MAX_RISE);
		} else if (player.isShiftKeyDown()) {
			if (up < SLIDE_SPEED) {
				up *= SLIDE_FACTOR;
			} else {
				player.resetFallDistance();
			}
		}
		if (up != motion.y) {
			player.setDeltaMovement(motion.x, up, motion.z);
		}
	}
}
