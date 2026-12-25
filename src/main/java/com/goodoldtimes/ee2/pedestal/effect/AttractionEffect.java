package com.goodoldtimes.ee2.pedestal.effect;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.AlchemicalChestBlockEntity;
import com.goodoldtimes.ee2.LootBallEntity;
import com.goodoldtimes.ee2.pedestal.PedestalContext;
import com.goodoldtimes.ee2.pedestal.PedestalEffect;
import com.goodoldtimes.ee2.storage.AttractRule;
import com.goodoldtimes.ee2.storage.AttractRule.Vec;
import com.goodoldtimes.ee2.storage.StorageAdapter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Black Hole Band on a pedestal: creatures, dropped items and loot balls fly to it, and what arrives goes into a chest
 * beside it. Without a chest it only pulls.
 */
public final class AttractionEffect implements PedestalEffect {
	/** The first chest in this order is the only one tried, full or not. */
	private static final Direction[] CHEST_ORDER = {Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};
	private static final double GRAB_MIN = -0.5;
	private static final double GRAB_MAX = 1.25;
	/** A creature is pulled sideways harder than an item, whose pull is multiplied by 1.2 on each axis, and up as hard. */
	private static final double CREATURE_SIDEWAYS = 1.4 / 1.2;

	@Override
	public void tick(PedestalContext context) {
		if (context.justActivated() || context.justDeactivated()) {
			context.setCooldown(ItemReach.COOLDOWN);
		}
		if (!context.activated()) {
			return;
		}
		ServerLevel level = context.level();
		BlockPos pos = context.pos();
		Vec3 corner = Vec3.atLowerCornerOf(pos);
		for (LivingEntity creature : level.getEntitiesOfClass(LivingEntity.class, ItemReach.box(pos), AttractionEffect::isPulled)) {
			pull(creature, corner);
		}
		// With no slot to put them in, this pulls the items and the balls and takes nothing.
		StorageAdapter.attract(level, corner, new SimpleContainer(0), AttractRule.CHEST);
		Container chest = chestBeside(level, pos);
		if (chest != null) {
			grab(level, corner, chest);
		}
	}

	private static boolean isPulled(LivingEntity creature) {
		return creature.isAlive() && !(creature instanceof Player) && !(creature instanceof ArmorStand);
	}

	/** Measured from the creature's feet. */
	private static void pull(Entity creature, Vec3 corner) {
		Vec3 offset = creature.position().subtract(corner);
		Vec speed = AttractRule.CHEST.pull(offset.x, offset.y, offset.z);
		if (speed != null) {
			creature.addDeltaMovement(speed.x() * CREATURE_SIDEWAYS, speed.y(), speed.z() * CREATURE_SIDEWAYS);
			creature.needsSync = true;
		}
	}

	private static void grab(ServerLevel level, Vec3 corner, Container chest) {
		AABB box = new AABB(corner.add(GRAB_MIN, GRAB_MIN, GRAB_MIN), corner.add(GRAB_MAX, GRAB_MAX, GRAB_MAX));
		for (LootBallEntity ball : level.getEntitiesOfClass(LootBallEntity.class, box, LootBallEntity::isAlive)) {
			ball.empty(stack -> {
				if (store(chest, stack)) {
					stack.setCount(0);
				}
			});
		}
		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box, ItemEntity::isAlive)) {
			storeOneByOne(chest, item);
		}
	}

	/** Unlike the stacks of a ball, a dropped stack goes in as far as there is room; the rest stays in the world. */
	private static void storeOneByOne(Container chest, ItemEntity item) {
		ItemStack left = item.getItem().copy();
		while (!left.isEmpty() && store(chest, left.copyWithCount(1))) {
			left.shrink(1);
		}
		if (left.isEmpty()) {
			item.discard();
		} else if (left.getCount() != item.getItem().getCount()) { // a stack set again is sent again to every player near
			item.setItem(left);
		}
	}

	private static @Nullable Container chestBeside(ServerLevel level, BlockPos pedestal) {
		for (Direction side : CHEST_ORDER) {
			BlockPos pos = pedestal.relative(side);
			if (level.hasChunkAt(pos)) {
				BlockEntity there = level.getBlockEntity(pos);
				if (there instanceof ChestBlockEntity || there instanceof AlchemicalChestBlockEntity) {
					return (Container) there;
				}
			}
		}
		return null;
	}

	/**
	 * Puts a copy of the whole stack on the first equal one with room for it, else in the first empty slot. Of a double
	 * chest only the half beside the pedestal counts.
	 *
	 * @return false when nothing of it went in
	 */
	private static boolean store(Container chest, ItemStack stack) {
		int empty = -1;
		for (int slot = 0; slot < chest.getContainerSize(); slot++) {
			ItemStack there = chest.getItem(slot);
			if (there.isEmpty()) {
				empty = empty < 0 && chest.canPlaceItem(slot, stack) ? slot : empty;
			} else if (ItemStack.isSameItemSameComponents(there, stack) && there.getCount() + stack.getCount() <= chest.getMaxStackSize(there)) {
				there.grow(stack.getCount());
				chest.setChanged();
				return true;
			}
		}
		if (empty >= 0) {
			chest.setItem(empty, stack.copy());
		}
		return empty >= 0;
	}
}
