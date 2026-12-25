package com.goodoldtimes.ee2;

import java.util.function.BiConsumer;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.nova.BlastBinding;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;

/**
 * A nova catalyst or cataclysm. Redstone, fire beside it and a left click with flint and steel light it: a
 * {@link NovaPrimedEntity} takes its place. An explosion lights it with no fuse left. Broken by hand it drops itself.
 */
public class NovaBlock extends BaseEntityBlock implements BlastBinding.Ignitable {
	private final NovaLevel nova;

	public NovaBlock(NovaLevel nova, Properties properties) {
		super(properties);
		this.nova = nova;
	}

	/** Replaces the block by its lit form, with a fuse drawn now. */
	void light(ServerLevel level, BlockPos pos) {
		ServerPlayer placer = placer(level, pos);
		level.removeBlock(pos, false);
		NovaPrimedEntity.light(level, pos, nova, nova.drawFuse(level.getRandom()::nextInt), placer);
	}

	private static @Nullable ServerPlayer placer(ServerLevel level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof NovaBlockEntity entity ? entity.placer(level) : null;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (placer instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof NovaBlockEntity entity) {
			entity.setPlacer(player);
		}
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (level instanceof ServerLevel server && !oldState.is(this) && level.hasNeighborSignal(pos)) {
			light(server, pos);
		}
	}

	/**
	 * Only the change of a source of redstone counts: beside powered stone, another change does not light it. The game of
	 * today names the block that was there before the change, so a source that was just put there is looked for.
	 */
	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, @Nullable Orientation orientation, boolean movedByPiston) {
		if (level instanceof ServerLevel server && (neighbour.defaultBlockState().isSignalSource() || sourceBeside(server, pos))
				&& level.hasNeighborSignal(pos)) {
			light(server, pos);
		}
	}

	private static boolean sourceBeside(ServerLevel level, BlockPos pos) {
		for (Direction side : Direction.values()) {
			BlockPos beside = pos.relative(side);
			if (level.hasChunkAt(beside) && level.getBlockState(beside).isSignalSource()) {
				return true;
			}
		}
		return false;
	}

	/** The start of a left click. A creative player breaks the block without it, as in the original. */
	@Override
	protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
		if (level instanceof ServerLevel server && player.getMainHandItem().is(Items.FLINT_AND_STEEL)) {
			light(server, pos);
		}
	}

	/** In the original it drops itself also to a creative player; to the others the loot table gives it. */
	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (level instanceof ServerLevel server && player.preventsBlockDrops()) {
			popResource(server, pos, new ItemStack(this));
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	/** An explosion of Equivalent Exchange 2, which removes the block itself. */
	@Override
	public void ignitedByBlast(ServerLevel level, BlockPos pos, BlockState state) {
		NovaPrimedEntity.light(level, pos, nova, 0, placer(level, pos));
	}

	/** An explosion of the game: lit while its block entity still tells who placed it. */
	@Override
	protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> drops) {
		if (explosion.getBlockInteraction() == Explosion.BlockInteraction.TRIGGER_BLOCK) {
			super.onExplosionHit(state, level, pos, explosion, drops);
			return;
		}
		ignitedByBlast(level, pos, state);
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), UPDATE_ALL);
	}

	/** An explosion of another mod, which has usually removed the block before: then nobody is known as its placer. */
	@Override
	public void wasExploded(ServerLevel level, BlockPos pos, Explosion explosion) {
		NovaPrimedEntity.light(level, pos, nova, 0, placer(level, pos));
	}

	@Override
	public boolean dropFromExplosion(Explosion explosion) {
		return false;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new NovaBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, Ee2Nova.NOVA_BLOCK_ENTITY, NovaBlockEntity::serverTick);
	}
}
