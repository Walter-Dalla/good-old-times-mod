package com.goodoldtimes.ic2;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.Vec3;

/**
 * Dynamite and sticky dynamite in the hand ({@code docs/modpack/industrialcraft-2-explosivos.md}
 * § Dinamite). Used on a block, plain dynamite stands a stick next to the face clicked (only in
 * air and next to a solid block) and is never thrown; sticky dynamite is always thrown. Used in
 * the air, both are thrown as a {@link DynamiteEntity}.
 */
public class DynamiteItem extends Item {
	/** Distance from the dispenser's centre to the point a stick leaves it, as in 1.95b. */
	private static final double DISPENSE_REACH = 0.6;

	private final boolean sticky;

	public DynamiteItem(boolean sticky, Properties properties) {
		super(properties);
		this.sticky = sticky;
	}

	public boolean sticky() {
		return sticky;
	}

	/**
	 * Plain dynamite on a block: a stick in the air block beside the face clicked, leaning on the
	 * first solid neighbour (below, west, east, north, south), as 1.95b places it; one item used.
	 * Only where the player may build (spawn protection, adventure mode); silent, as in 1.95b.
	 */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (sticky) {
			return InteractionResult.PASS;
		}
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
		Direction support = DynamiteBlock.firstSupport(level, pos);
		Player player = context.getPlayer();
		boolean allowed = player == null || player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand());
		if (!level.isClientSide() && allowed && level.getBlockState(pos).isAir() && support != null) {
			level.setBlock(pos, Ic2Explosives.DYNAMITE_BLOCK.defaultBlockState().setValue(DynamiteBlock.SUPPORT, support), Block.UPDATE_ALL);
			context.getItemInHand().consume(1, context.getPlayer());
		}
		return InteractionResult.SUCCESS;
	}

	/** Thrown along the look, with the bow sound; one item used outside creative mode. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.5F,
				0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
		if (!level.isClientSide()) {
			level.addFreshEntity(DynamiteEntity.thrown(level, player, sticky));
		}
		stack.consume(1, player);
		return InteractionResult.SUCCESS;
	}

	/**
	 * What a dispenser does with dynamite or sticky dynamite: shoots one lit stick of the same kind
	 * forward and slightly up ({@link DynamiteEntity#dispensed}); a stack of any other item is left
	 * where it is. Registered as the dispense behaviour type {@code good-old-times:throw_dynamite}.
	 */
	public static final class Dispense implements DispenseBehavior {
		public static final Dispense INSTANCE = new Dispense();
		public static final MapCodec<Dispense> MAP_CODEC = MapCodec.unit(INSTANCE);

		private Dispense() {
		}

		@Override
		public DispenseResult execute(BlockSource source, ItemStack stack) {
			if (!(stack.getItem() instanceof DynamiteItem item)) {
				return DispenseResult.failure();
			}
			Direction facing = source.state().getValue(DispenserBlock.FACING);
			Vec3 at = source.center().add(facing.getStepX() * DISPENSE_REACH, facing.getStepY() * DISPENSE_REACH,
					facing.getStepZ() * DISPENSE_REACH);
			source.level().addFreshEntity(DynamiteEntity.dispensed(source.level(), at.x, at.y - 0.3, at.z, facing.getStepX(), facing.getStepZ(),
					item.sticky()));
			stack.shrink(1);
			return DispenseResult.success(stack);
		}

		@Override
		public MapCodec<Dispense> codec() {
			return MAP_CODEC;
		}
	}
}
