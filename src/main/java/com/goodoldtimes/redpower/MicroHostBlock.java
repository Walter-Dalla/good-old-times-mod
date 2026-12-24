package com.goodoldtimes.redpower;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.micro.MicroAim;
import com.goodoldtimes.wirelessredstone.BoltServer.SpecialResistance;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The block that holds microblocks; everything about it comes from the parts in its {@link MicroHostBlockEntity}.
 * A kind of core extends it with a block of its own: see {@link HostCore}.
 */
public class MicroHostBlock extends BaseEntityBlock implements SpecialResistance {
	private static final float EXPLOSION_DROP_CHANCE = 0.3F;
	/** The game's: ticks to break, by hand, a block of hardness 1 that needs no tool. */
	private static final float TICKS_BY_HARDNESS = 30.0F;

	public MicroHostBlock(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new MicroHostBlockEntity(pos, state);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return level.getBlockEntity(pos) instanceof MicroHostBlockEntity host ? host.aimShape() : Shapes.empty();
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return level.getBlockEntity(pos) instanceof MicroHostBlockEntity host ? host.collisionShape() : Shapes.empty();
	}

	/** Asked for every face shaded near this block: the block entity knows the answer already. */
	@Override
	protected boolean isCollisionShapeFullBlock(BlockState state, BlockGetter level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof MicroHostBlockEntity host && host.fillsBlock();
	}

	/**
	 * A block with no part and no core, which only a command makes, leaves without a drop: a tick later, since a
	 * builder sets the block first and loads what is in it after, and a neighbour may answer in between.
	 */
	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, @Nullable Orientation orientation,
			boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighbour, orientation, movedByPiston);
		if (isEmpty(level, pos)) {
			level.scheduleTick(pos, this, 1);
		} else if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MicroHostBlockEntity host) {
			host.neighbourChanged();
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (isEmpty(level, pos)) {
			level.removeBlock(pos, false);
		}
	}

	private static boolean isEmpty(Level level, BlockPos pos) {
		return !(level.getBlockEntity(pos) instanceof MicroHostBlockEntity host) || host.isEmpty();
	}

	/** The time of the material's block, or the one of the core, for the part the player looks at. */
	@Override
	protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
		if (!(level.getBlockEntity(pos) instanceof MicroHostBlockEntity host) || host.isEmpty()) {
			return super.getDestroyProgress(state, player, level, pos);
		}
		MicroAim.Hit hit = host.aimedBy(player);
		if (hit == null) {
			return 0;
		}
		if (host.isCorePart(hit.place())) {
			float time = host.core().destroyTime(hit.place());
			return time < 0 ? 0 : player.getDestroySpeed(state) / time / TICKS_BY_HARDNESS;
		}
		Block material = materialAt(host, hit);
		return material == null ? super.getDestroyProgress(state, player, level, pos)
				: material.defaultBlockState().getDestroyProgress(player, level, pos);
	}

	private static @Nullable Block materialAt(MicroHostBlockEntity host, MicroAim.Hit hit) {
		MicroPart part = host.coverAt(hit.place());
		return part == null ? null : part.block();
	}

	/** Every part, one item each, and the core's, for whatever breaks the whole block; a player's break never comes here. */
	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		if (!(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MicroHostBlockEntity host)) {
			return List.of();
		}
		List<ItemStack> drops = new ArrayList<>();
		host.parts().values().forEach(part -> drops.add(RedPowerMicro.stack(part.shape(), part.material(), 1)));
		if (host.core() != null) {
			drops.addAll(host.core().drops());
		}
		return drops;
	}

	/**
	 * The resistance of the material that the way from {@code from} to the middle of the block meets first; the
	 * block's own when that is the core.
	 */
	@Override
	public float blastResistance(BlockGetter level, BlockPos pos, Vec3 from) {
		if (level.getBlockEntity(pos) instanceof MicroHostBlockEntity host) {
			MicroAim.Hit hit = host.aimed(from, Vec3.atCenterOf(pos));
			Block material = hit == null ? null : materialAt(host, hit);
			if (material != null) {
				return material.getExplosionResistance();
			}
		}
		return getExplosionResistance();
	}

	/** Each part is drawn by itself, whatever the size of the explosion and the world's rule for its drops. */
	@Override
	protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> drops) {
		super.onExplosionHit(state, level, pos, explosion, (stack, at) -> {
			if (level.getRandom().nextFloat() <= EXPLOSION_DROP_CHANCE) {
				drops.accept(stack, at);
			}
		});
	}

	/** Light passes, whatever the parts are: the state does not know them. */
	@Override
	protected boolean propagatesSkylightDown(BlockState state) {
		return true;
	}
}
