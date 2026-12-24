package com.goodoldtimes.portalgun;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.PistonType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A block taken out of the world by {@link #lift}, with its state and the data of its block entity
 * ({@code docs/modpack/portal-gun-portais.md}, section "Bloco agarrado"). Held by a player
 * ({@link GrabHolding}) or pulled ({@link #setPulled}) it only moves with the speed it is given;
 * otherwise it falls and becomes a block again where it collides. Solid to others.
 *
 * <p>Saved keys: {@code state} and {@code block_entity} (absent when the block had none).
 */
public class GrabbedBlockEntity extends Entity {
	/** The side of its box. */
	public static final float SIZE = 0.925F;

	private static final Logger LOGGER = LogUtils.getLogger();
	private static final EntityDataAccessor<BlockState> STATE = SynchedEntityData.defineId(GrabbedBlockEntity.class, EntityDataSerializers.BLOCK_STATE);
	private static final String STATE_TAG = "state";
	private static final String BLOCK_ENTITY_TAG = "block_entity";

	private static final double GRAVITY = 0.04;
	private static final double DRAG = 0.98;
	/** Part of the horizontal speed left by a collision. */
	private static final double COLLISION_DAMPING = 0.7;
	private static final int INTERPOLATION_STEPS = 3;

	private @Nullable CompoundTag blockEntityData;
	private boolean pulled;

	public GrabbedBlockEntity(EntityType<? extends GrabbedBlockEntity> type, Level level) {
		super(type, level);
		this.blocksBuilding = true;
	}

	/**
	 * Takes the block at {@code pos} out of the world, with no drops and its contents kept, and adds
	 * the entity that carries it at the middle of the cell. The water of a waterlogged block stays.
	 *
	 * @return the entity, or null when the level refused it: the block is then still in its place
	 */
	public static @Nullable GrabbedBlockEntity lift(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		BlockEntity blockEntity = level.getBlockEntity(pos);
		GrabbedBlockEntity grabbed = new GrabbedBlockEntity(PortalGunGrab.GRABBED_BLOCK, level);
		grabbed.entityData.set(STATE, state.trySetValue(BlockStateProperties.WATERLOGGED, false));
		if (blockEntity != null) {
			grabbed.blockEntityData = blockEntity.saveWithoutMetadata(level.registryAccess());
		}
		grabbed.setPos(pos.getX() + 0.5, pos.getY() + 0.5 - SIZE / 2.0, pos.getZ() + 0.5);
		if (!level.addFreshEntity(grabbed)) {
			return null;
		}
		clear(level, pos, state);
		return grabbed;
	}

	/**
	 * Empties the cell of {@code state} in two steps, the removal and then the neighbours' update. In one
	 * step the game would also run what the block does when it is removed, where some blocks drop their
	 * item ({@link RemovalDrop}) while the entity carries it. A rail does it here: it tells the cells
	 * around the one below it, and the one above if it slopes. A piston head takes its base along with
	 * no drop: the head it carries leaves the one piston item if it cannot stand where it lands.
	 */
	private static void clear(ServerLevel level, BlockPos pos, BlockState state) {
		Block block = state.getBlock();
		level.setBlock(pos, state.getFluidState().createLegacyBlock(), Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS);
		level.updateNeighborsAt(pos, block);
		if (state.isSignalSource()) {
			// A block that powered the one it is on powered that one's neighbours too.
			for (Direction direction : Direction.values()) {
				level.updateNeighborsAt(pos.relative(direction), block);
			}
		}
		if (state.hasAnalogOutputSignal()) {
			level.updateNeighbourForOutputSignal(pos, block);
		}
		if (block instanceof BaseRailBlock) {
			state.affectNeighborsAfterRemoval(level, pos, false);
		}
		if (block instanceof PistonHeadBlock) {
			Direction facing = state.getValue(PistonHeadBlock.FACING);
			BlockPos basePos = pos.relative(facing.getOpposite());
			BlockState base = level.getBlockState(basePos);
			Block piston = state.getValue(PistonHeadBlock.TYPE) == PistonType.STICKY ? Blocks.STICKY_PISTON : Blocks.PISTON;
			if (base.is(piston) && base.getValue(PistonBaseBlock.EXTENDED) && base.getValue(PistonBaseBlock.FACING) == facing) {
				level.destroyBlock(basePos, false);
			}
		}
	}

	/** The block it carries. */
	public BlockState state() {
		return entityData.get(STATE);
	}

	/** Whether something other than a player moves it, see {@link #setPulled}. */
	public boolean isPulled() {
		return pulled;
	}

	/**
	 * Pulled, it neither falls nor becomes a block: whoever set it gives it its speed, and with none
	 * given it keeps the last one. Not saved: loaded again, it falls.
	 */
	public void setPulled(boolean pulled) {
		this.pulled = pulled;
	}

	@Override
	public void tick() {
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		if (state().isAir()) {
			discard();
			return;
		}
		BlockPos cell = BlockPos.containing(getBoundingBox().getCenter());
		move(MoverType.SELF, getDeltaMovement());
		applyEffectsFromBlocks();
		checkBelowWorld();
		if (isRemoved() || pulled || GrabHolding.isHeld(this)) {
			return;
		}
		setDeltaMovement(getDeltaMovement().add(0.0, -GRAVITY, 0.0).scale(DRAG));
		if (horizontalCollision || verticalCollision) {
			setDeltaMovement(getDeltaMovement().multiply(COLLISION_DAMPING, 1.0, COLLISION_DAMPING));
			becomeBlock(level, cell);
			return;
		}
		Vec3 centre = getBoundingBox().getCenter();
		BlockHitResult hit = level.clip(new ClipContext(centre, centre.add(getDeltaMovement()), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		if (hit.getType() == HitResult.Type.BLOCK) {
			becomeBlock(level, hit.getBlockPos().relative(hit.getDirection()));
		}
	}

	/**
	 * Ends the entity as a block at {@code cell}; what was there drops as if broken. Where the block
	 * cannot be, it drops ({@link #dropAll}) and the cell is left alone. A cell a piston is moving does
	 * not stop it, nor does a launch plate the entity is well placed on, which launches it instead.
	 */
	private void becomeBlock(ServerLevel level, BlockPos cell) {
		BlockState there = level.getBlockState(cell);
		if (there.is(Blocks.MOVING_PISTON) || level.getBlockEntity(cell) instanceof LaunchPlateBlockEntity plate && plate.suits(this)) {
			return;
		}
		discard();
		BlockState placed = state();
		if (level.getFluidState(cell).isSourceOfType(Fluids.WATER)) {
			placed = placed.trySetValue(BlockStateProperties.WATERLOGGED, true);
		}
		placed = Block.updateFromNeighbourShapes(placed, level, cell);
		if (!level.isInWorldBounds(cell) || placed.isAir() || !placed.canSurvive(level, cell)) {
			dropAll(level, cell);
			return;
		}
		if (!there.isAir()) {
			Block.dropResources(there, level, cell, level.getBlockEntity(cell));
			level.removeBlock(cell, false);
		}
		if (!level.setBlock(cell, placed, Block.UPDATE_ALL)) {
			dropAll(level, cell);
			return;
		}
		BlockEntity blockEntity = level.getBlockEntity(cell);
		if (blockEntity != null) {
			restore(level, blockEntity);
			blockEntity.setChanged();
		}
	}

	/**
	 * Drops the block's item here, and beside it what a container held. Any other block entity's data
	 * goes with the item, which gives it back when placed. Half of a block of two cells drops nothing when
	 * the item came from the other half, which went when this one was lifted.
	 */
	private void dropAll(ServerLevel level, BlockPos cell) {
		if (otherHalfGaveTheItem()) {
			return;
		}
		ItemStack stack = state().getCloneItemStack(level, cell, false);
		if (blockEntityData != null && state().getBlock() instanceof EntityBlock block) {
			BlockEntity blockEntity = block.newBlockEntity(cell, state());
			if (blockEntity != null) {
				blockEntity.setLevel(level);
				restore(level, blockEntity);
				if (blockEntity instanceof Container container) {
					Containers.dropContents(level, this, container);
				} else if (!stack.isEmpty()) {
					TagValueOutput data = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
					blockEntity.saveCustomOnly(data);
					blockEntity.removeComponentsFromTag(data);
					BlockItem.setBlockEntityData(stack, blockEntity.getType(), data);
					stack.applyComponents(blockEntity.collectComponents());
				}
			}
		}
		spawnAtLocation(level, stack);
	}

	/**
	 * Whether the block is the half that gives no item when broken: its other half gives the one of both.
	 * A piston head is not one: lifting it removes its base with no drop, so the head gives the piston.
	 */
	private boolean otherHalfGaveTheItem() {
		BlockState state = state();
		if (state.is(PortalGunFixtures.LAUNCH_PLATE)) {
			return blockEntityData == null || !blockEntityData.getBooleanOr("top", false);
		}
		return state.getValueOrElse(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER) == DoubleBlockHalf.UPPER
				|| state.getValueOrElse(BlockStateProperties.BED_PART, BedPart.HEAD) == BedPart.FOOT;
	}

	/** Gives {@code blockEntity} the carried data, over what a new one has. */
	private void restore(ServerLevel level, BlockEntity blockEntity) {
		if (blockEntityData == null) {
			return;
		}
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(blockEntity.problemPath(), LOGGER)) {
			HolderLookup.Provider registries = level.registryAccess();
			CompoundTag merged = blockEntity.saveWithoutMetadata(registries);
			blockEntityData.forEach((name, tag) -> merged.put(name, tag.copy()));
			blockEntity.loadWithComponents(TagValueInput.create(reporter, registries, merged));
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(STATE, Blocks.AIR.defaultBlockState());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		entityData.set(STATE, input.read(STATE_TAG, BlockState.CODEC).orElse(Blocks.AIR.defaultBlockState()));
		blockEntityData = input.read(BLOCK_ENTITY_TAG, CompoundTag.CODEC).orElse(null);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.store(STATE_TAG, BlockState.CODEC, state());
		output.storeNullable(BLOCK_ENTITY_TAG, CompoundTag.CODEC, blockEntityData);
	}

	/** Nothing hurts it. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	public boolean isAttackable() {
		return false;
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public boolean isPushable() {
		return !isRemoved();
	}

	@Override
	public boolean canBeCollidedWith(@Nullable Entity other) {
		return !isRemoved();
	}

	/** Every entity with a body stops it, a creature or an item too, as in the original. */
	@Override
	public boolean canCollideWith(Entity other) {
		return !other.noPhysics && !isPassengerOfSameVehicle(other);
	}

	@Override
	protected Entity.MovementEmission getMovementEmission() {
		return Entity.MovementEmission.NONE;
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, INTERPOLATION_STEPS);
	}
}
