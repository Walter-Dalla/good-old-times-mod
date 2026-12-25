package com.goodoldtimes.ee2.element;

import java.util.List;
import java.util.function.Consumer;

import com.goodoldtimes.ee2.Ee2Sounds;
import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.Shape;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** What the rings of ignition and zero share: a burst by use or release, and switched on, paid by the tick, an effect around the player. */
abstract class ElementRingItem extends ElementItem {
	private static final double MONSTER_RANGE = 5.0;
	private static final int BLOCK_RANGE = 4;

	ElementRingItem(Item.Properties properties) {
		super(properties, 4);
	}

	abstract void burst(ItemStack stack, ServerLevel level, ServerPlayer player);

	@Override
	protected void useInAir(ItemStack stack, ServerLevel level, ServerPlayer player) {
		sound(level, player, Ee2Sounds.WALL, 1.0F, 1.0F);
		burst(stack, level, player);
	}

	@Override
	public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
		useInAir(stack, level, player);
	}

	@Override
	public void onToggle(ItemStack stack, ServerLevel level, ServerPlayer player) {
		toggle(stack, level, player);
	}

	@Override
	public boolean hasDuration() {
		return true;
	}

	static List<Monster> monstersNear(ServerLevel level, ServerPlayer player) {
		return level.getEntitiesOfClass(Monster.class,
				AABB.ofSize(player.position().add(0.0, Shape.EYES, 0.0), 2 * MONSTER_RANGE, 2 * MONSTER_RANGE, 2 * MONSTER_RANGE));
	}

	/** The cells of the effect: a cube around the head, less a cross at its height three wide along both axes. */
	static void around(ServerPlayer player, Consumer<BlockPos> cell) {
		BlockPos head = head(player);
		for (int x = -BLOCK_RANGE; x <= BLOCK_RANGE; x++) {
			for (int y = -BLOCK_RANGE; y <= BLOCK_RANGE; y++) {
				for (int z = -BLOCK_RANGE; z <= BLOCK_RANGE; z++) {
					if (y != 0 || Math.abs(x) > 1 && Math.abs(z) > 1) {
						cell.accept(head.offset(x, y, z));
					}
				}
			}
		}
	}

	static boolean mayChange(ServerLevel level, ServerPlayer player, BlockPos pos, ItemStack stack) {
		return !level.isOutsideBuildHeight(pos) && level.hasChunkAt(pos) && AreaBinding.mayChange(level, player, pos, Direction.UP, stack);
	}

	/** The state at {@code pos}, air where no chunk is loaded. */
	static BlockState look(ServerLevel level, BlockPos pos) {
		return level.hasChunkAt(pos) ? level.getBlockState(pos) : Blocks.AIR.defaultBlockState();
	}
}
