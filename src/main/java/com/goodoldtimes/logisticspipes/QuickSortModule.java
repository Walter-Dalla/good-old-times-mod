package com.goodoldtimes.logisticspipes;

import com.goodoldtimes.logisticspipes.logic.QuickSortRule;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;

import net.minecraft.core.Direction;

/**
 * Sends whole stacks out of a large pointed inventory to the pipes that ask for their item; a
 * default route is not enough. It has no settings. Spec: {@code docs/modpack/logistics-pipes-chassis.md}.
 */
public final class QuickSortModule extends PipeModule {
	private int ticksLeft = QuickSortRule.PERIOD;

	QuickSortModule(Context context) {
		super(context);
	}

	@Override
	public void tick() {
		if (--ticksLeft <= 0) {
			ticksLeft = QuickSortRule.nextDelay(sort());
		}
	}

	private boolean sort() {
		Direction pointed = context.host().target();
		Storage<ItemVariant> storage = context.pointed();
		// Some storages hold more than a stack in one slot.
		return pointed != null && storage != null && ExtractorModule.sendOne(context.host(), pointed, storage, false,
				(slots, wanted) -> QuickSortRule.pick(slots.size(), slots, wanted),
				slot -> Math.min(slot.count(), slot.item().stack(1).getMaxStackSize()));
	}
}
