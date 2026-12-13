package com.goodoldtimes.ic2;

import java.util.Random;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;

/**
 * An IC2 explosive block ({@code docs/modpack/industrialcraft-2-explosivos.md}): a redstone
 * signal, flint and steel or an explosion turns it into a {@link PrimedExplosiveEntity} that
 * explodes with the IC2 explosion when its fuse runs out.
 */
public class ExplosiveBlock extends Block {
	/**
	 * What kind of explosive a block is: fuse in ticks, explosion power, drop rate, damage type,
	 * and whether breaking it by hand primes it instead of dropping it.
	 */
	public record Spec(int fuse, float power, float dropRate, ResourceKey<DamageType> damageType, boolean handPrimes) {
		/** The shorter fuse of an explosive set off by another explosion: random(fuse / 4) + fuse / 8. */
		public int chainFuse(Random random) {
			return random.nextInt(fuse / 4) + fuse / 8;
		}
	}

	private final Spec spec;

	public ExplosiveBlock(Spec spec, Properties properties) {
		super(properties);
		this.spec = spec;
	}

	public Spec spec() {
		return spec;
	}

	/** Who set this block off, when known; none for a block that does not remember its placer. */
	protected @Nullable UUID igniter(Level level, BlockPos pos) {
		return null;
	}

	/** An explosive that remembers the player who placed it and passes them on as the igniter. */
	public static class Remembering extends ExplosiveBlock implements EntityBlock {
		public Remembering(Spec spec, Properties properties) {
			super(spec, properties);
		}

		@Override
		public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
			return new Placer(pos, state);
		}

		@Override
		public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
			super.setPlacedBy(level, pos, state, placer, stack);
			if (placer instanceof Player player && level.getBlockEntity(pos) instanceof Placer entity) {
				entity.setPlacer(player.getUUID());
			}
		}

		@Override
		protected @Nullable UUID igniter(Level level, BlockPos pos) {
			return level.getBlockEntity(pos) instanceof Placer entity ? entity.placer() : null;
		}
	}

	/** The player who placed a {@link Remembering} explosive, by UUID; saved with the block. */
	public static class Placer extends BlockEntity {
		private static final String PLACER_TAG = "placer";

		private @Nullable UUID placer;

		public Placer(BlockPos pos, BlockState state) {
			super(Ic2Explosives.PLACER, pos, state);
		}

		public @Nullable UUID placer() {
			return placer;
		}

		public void setPlacer(@Nullable UUID placer) {
			this.placer = placer;
			setChanged();
		}

		@Override
		protected void saveAdditional(ValueOutput output) {
			super.saveAdditional(output);
			output.storeNullable(PLACER_TAG, UUIDUtil.CODEC, placer);
		}

		@Override
		protected void loadAdditional(ValueInput input) {
			super.loadAdditional(input);
			placer = input.read(PLACER_TAG, UUIDUtil.CODEC).orElse(null);
		}
	}

	/** Replaces the block by its primed entity with the full fuse and plays the fuse sound. */
	private void prime(Level level, BlockPos pos, BlockState state) {
		if (level instanceof ServerLevel serverLevel) {
			UUID igniter = igniter(level, pos);
			level.removeBlock(pos, false);
			PrimedExplosiveEntity primed = PrimedExplosiveEntity.prime(serverLevel, pos, state, spec.fuse(), igniter);
			level.playSound(null, primed.getX(), primed.getY(), primed.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
		}
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!oldState.is(state.getBlock()) && level.hasNeighborSignal(pos)) {
			prime(level, pos, state);
		}
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, @Nullable Orientation orientation,
			boolean movedByPiston) {
		if (level.hasNeighborSignal(pos)) {
			prime(level, pos, state);
		}
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit) {
		if (!stack.is(Items.FLINT_AND_STEEL)) {
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		}
		prime(level, pos, state);
		stack.hurtAndBreak(1, player, hand);
		return InteractionResult.SUCCESS;
	}

	@Override
	public void playerDestroy(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity,
			ItemStack tool) {
		if (!spec.handPrimes()) {
			super.playerDestroy(level, player, pos, state, blockEntity, tool);
			return;
		}
		PrimedExplosiveEntity primed = PrimedExplosiveEntity.prime(level, pos, state, spec.fuse(), igniter(level, pos));
		level.playSound(null, primed.getX(), primed.getY(), primed.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
	}

	/** Set off by an explosion: primed with the shorter chain fuse, silently. */
	@Override
	public void wasExploded(ServerLevel level, BlockPos pos, Explosion explosion) {
		int fuse = spec.chainFuse(new Random(level.getRandom().nextLong()));
		PrimedExplosiveEntity.prime(level, pos, defaultBlockState(), fuse, null);
	}

	/** An explosion never drops it: it primes instead. */
	@Override
	public boolean dropFromExplosion(Explosion explosion) {
		return false;
	}
}
