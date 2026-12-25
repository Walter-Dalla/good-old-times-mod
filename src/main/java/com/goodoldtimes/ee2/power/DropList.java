package com.goodoldtimes.ee2.power;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.ee2.LootBallItem;
import com.goodoldtimes.ee2.power.DropListRule.Pile;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Collects what one action of an item of power produces and leaves it in the world as one loot ball
 * ({@code docs/modpack/equivalent-exchange-2-poder.md} § Trouxa). The explosions make a
 * {@link com.goodoldtimes.ee2.LootBallEntity} instead.
 */
public final class DropList {
	private static final int PICK_UP_DELAY = 10;
	/** Half the height of a dropped item: the original places its centre, the game its feet. */
	private static final double HALF_ITEM = 0.125;

	/** One stack of each kind seen, of any count; its index is the kind in the piles. */
	private final List<ItemStack> kinds = new ArrayList<>();
	private List<Pile> piles = List.of();

	/** Adds a copy of {@code drop}; an empty one adds nothing. */
	public void add(ItemStack drop) {
		if (!drop.isEmpty()) {
			piles = DropListRule.add(piles, new Pile(kindOf(drop), drop.getCount(), drop.getMaxStackSize()));
		}
	}

	public void addAll(Iterable<ItemStack> drops) {
		drops.forEach(this::add);
	}

	public boolean isEmpty() {
		return piles.isEmpty();
	}

	/** Copies of the stacks collected, in the order the ball gives them. */
	public List<ItemStack> stacks() {
		// As in the original, the ball is filled one stack at a time in its turn, which joins them once more.
		List<Pile> inBall = List.of();
		for (Pile pile : piles) {
			inBall = DropListRule.add(inBall, pile);
		}
		return inBall.stream().map(pile -> kinds.get(pile.kind()).copyWithCount(pile.count())).toList();
	}

	/**
	 * Drops everything collected as one loot ball, also when it is a single stack, half a block above the point given,
	 * and starts again empty. Does nothing when nothing was collected.
	 */
	public void release(ServerLevel level, double x, double y, double z) {
		if (isEmpty()) {
			return;
		}
		RandomSource random = level.getRandom();
		double angle = random.nextDouble() * Math.PI * 2.0;
		double push = 0.02 * random.nextDouble();
		ItemEntity ball = new ItemEntity(level, x, y + 0.5 - HALF_ITEM, z, LootBallItem.of(stacks()),
				random.nextDouble() * 0.2 - 0.1 + Math.cos(angle) * push,
				0.2 + (random.nextDouble() - random.nextDouble()) * 0.1,
				random.nextDouble() * 0.2 - 0.1 + Math.sin(angle) * push);
		ball.setPickUpDelay(PICK_UP_DELAY);
		if (level.addFreshEntity(ball)) {
			piles = List.of();
			kinds.clear();
		}
	}

	private int kindOf(ItemStack stack) {
		for (int kind = 0; kind < kinds.size(); kind++) {
			if (ItemStack.isSameItemSameComponents(kinds.get(kind), stack)) {
				return kind;
			}
		}
		kinds.add(stack.copy());
		return kinds.size() - 1;
	}
}
