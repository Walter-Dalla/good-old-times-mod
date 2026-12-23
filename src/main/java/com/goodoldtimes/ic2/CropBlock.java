package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.crop.CropCard;
import com.goodoldtimes.ic2.crop.CropSpecies;
import com.goodoldtimes.ic2.crop.CropState;
import com.goodoldtimes.ic2.crop.ModernCropSpecies;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The crop sticks of IndustrialCraft 2: they stand only on farmland, nothing collides with them, and
 * the plant on them lives in {@link CropBlockEntity}. What the player sees is in the block state:
 * the species ({@link #SPECIES}), its size and whether the empty stick is double; the light and the
 * redstone signal of the plant are read from the same state.
 */
public class CropBlock extends BaseEntityBlock {
	/** 0 = no plant; otherwise the species id of {@link CropSpecies} plus one. Built from every registered species. */
	public static final IntegerProperty SPECIES = IntegerProperty.create("species", 0, CropSpecies.all().size());
	/** The size of the plant, 1 up to the largest size of any species; 1 on an empty stick. */
	public static final IntegerProperty SIZE = IntegerProperty.create("size", 1, largestSize());
	/** The upgraded (double) stick, where two plants beside it cross. */
	public static final BooleanProperty DOUBLE = BooleanProperty.create("double");

	/** Where the player can aim at the sticks: the whole block but the top pixel, as the plant is drawn. */
	private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 15.0, 16.0);
	/** How a pricking sweet berry slows what is inside it: the game's sweet berry bush. */
	private static final Vec3 BERRY_SLOW = new Vec3(0.8, 0.75, 0.8);
	/** The movement in a tick, along x or z, from which that bush pricks. */
	private static final double BERRY_PRICK_MOVEMENT = 0.003F;

	public CropBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(SPECIES, 0).setValue(SIZE, 1).setValue(DOUBLE, false));
	}

	/** The largest size any registered species reaches. */
	public static int largestSize() {
		int largest = 1;
		for (CropCard card : CropSpecies.all()) {
			largest = Math.max(largest, card.maxSize());
		}
		return largest;
	}

	/** The look of {@code crop}: the state's species, size and double stick set from it. */
	public static BlockState look(BlockState state, CropState crop) {
		boolean planted = crop.species >= 0 && CropSpecies.exists(crop.species);
		int size = planted ? Math.clamp(crop.size, 1, largestSize()) : 1;
		return state.setValue(SPECIES, planted ? crop.species + 1 : 0)
				.setValue(SIZE, size)
				.setValue(DOUBLE, !planted && crop.upgraded);
	}

	/** The plant a state shows, with only its species and size: what light and redstone depend on. */
	public static CropState shown(BlockState state) {
		CropState crop = new CropState();
		crop.species = state.getValue(SPECIES) - 1;
		crop.size = crop.species >= 0 ? state.getValue(SIZE) : 0;
		crop.upgraded = state.getValue(DOUBLE);
		return crop;
	}

	/** Light the plant of the state gives off; none from an empty stick. */
	public static int lightOf(BlockState state) {
		CropState crop = shown(state);
		return crop.hasPlant() ? crop.card().lightEmitted(crop) : 0;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(SPECIES, SIZE, DOUBLE);
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return level.getBlockState(pos.below()).is(Blocks.FARMLAND);
	}

	/** Without farmland below, the sticks break and drop. */
	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		if (directionToNeighbour == Direction.DOWN && !canSurvive(state, level, pos)) {
			return Blocks.AIR.defaultBlockState();
		}
		return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected boolean isSignalSource(BlockState state) {
		return true;
	}

	/** Full strength on every side while the plant emits redstone (the ripe redwheat). */
	@Override
	protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		CropState crop = shown(state);
		return crop.hasPlant() && crop.card().emitsRedstone(crop) ? 15 : 0;
	}

	/**
	 * A right click, with or without an item: what the stick does with it ({@link CropBlockEntity#rightClick}).
	 * When it does nothing, the item is used as usual (a seed bag plants itself).
	 */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hitResult) {
		if (level.isClientSide()) {
			return CropBlockEntity.mayUse(state, stack) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		return level.getBlockEntity(pos) instanceof CropBlockEntity stick && stick.rightClick(player, stack)
				? InteractionResult.SUCCESS
				: InteractionResult.PASS;
	}

	/** A left click picks the plant, or takes the second stick back from an empty double stick. */
	@Override
	protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CropBlockEntity stick) {
			stick.leftClick(player);
		}
	}

	/**
	 * Something walking through the plant may trample it. A sweet berry big enough to prick, which
	 * nothing tramples, acts as the game's bush: foxes and bees pass free, any other living thing is
	 * slowed, on both sides, and is pricked only while it moves.
	 */
	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier,
			boolean isPrecise) {
		if (ModernCropSpecies.pricks(shown(state))) {
			if (!(entity instanceof LivingEntity) || entity.is(EntityTypes.FOX) || entity.is(EntityTypes.BEE)) {
				return;
			}
			entity.makeStuckInBlock(state, BERRY_SLOW);
			if (!movedEnoughToBePricked(entity)) {
				return;
			}
		}
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CropBlockEntity stick) {
			stick.walkedThrough(entity);
		}
	}

	/** Whether {@code entity} moved sideways since the last tick as much as the bush asks for. */
	private static boolean movedEnoughToBePricked(Entity entity) {
		Vec3 movement = entity.isClientAuthoritative() ? entity.getKnownMovement() : entity.oldPosition().subtract(entity.position());
		return Math.abs(movement.x()) >= BERRY_PRICK_MOVEMENT || Math.abs(movement.z()) >= BERRY_PRICK_MOVEMENT;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new CropBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, Ic2Crops.CROP_BLOCK_ENTITY, CropBlockEntity::serverTick);
	}
}
