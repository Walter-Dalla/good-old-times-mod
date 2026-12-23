package com.goodoldtimes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.goodoldtimes.core.CoreEvents;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Fires {@link CoreEvents#ITEM_BROKEN}: the game calls this method on the server, with the stack already shrunk. */
@Mixin(LivingEntity.class)
abstract class ItemBrokenMixin {
	@Inject(method = "onEquippedItemBroken", at = @At("RETURN"))
	private void goodOldTimes$itemBroken(ItemStack broken, EquipmentSlot slot, CallbackInfo info) {
		CoreEvents.ITEM_BROKEN.invoker().broken((LivingEntity) (Object) this, broken, slot);
	}
}
