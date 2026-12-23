package com.goodoldtimes.core;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Events of the shared core, for what the Fabric API has no event for. */
public final class CoreEvents {
	/** Fired on the server when an equipped item breaks, after its stack is gone from the slot. */
	public static final Event<ItemBroken> ITEM_BROKEN = EventFactory.createArrayBacked(ItemBroken.class, listeners -> (holder, brokenCopy, slot) -> {
		for (ItemBroken listener : listeners) {
			listener.broken(holder, brokenCopy.copyWithCount(1), slot);
		}
	});

	private CoreEvents() {
	}

	/** A listener of {@link #ITEM_BROKEN}. */
	@FunctionalInterface
	public interface ItemBroken {
		/** {@code brokenCopy} is a copy, of count 1, of what {@code holder} had in {@code slot}; it belongs to the listener. */
		void broken(LivingEntity holder, ItemStack brokenCopy, EquipmentSlot slot);
	}
}
