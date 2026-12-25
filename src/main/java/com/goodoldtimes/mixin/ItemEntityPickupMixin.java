package com.goodoldtimes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import com.goodoldtimes.ee2.LootBallItem;
import com.goodoldtimes.forestry.ForestryBackpacks;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Opens a loot ball a player touches, room in the inventory or not ({@link LootBallItem#open}), and offers any
 * other item to the backpacks first ({@link ForestryBackpacks#onPickup}). It is past
 * the game's checks of the delay and of the owner, and what comes after stays the game's: the animation, the
 * statistic and the end of an item with nothing left.
 */
@Mixin(ItemEntity.class)
abstract class ItemEntityPickupMixin {
	@WrapOperation(method = "playerTouch", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Inventory;add(Lnet/minecraft/world/item/ItemStack;)Z"))
	private boolean goodOldTimes$offerToTheBackpacks(Inventory inventory, ItemStack stack, Operation<Boolean> original) {
		if (!(inventory.player instanceof ServerPlayer player)) {
			return original.call(inventory, stack);
		}
		if (stack.getItem() instanceof LootBallItem) {
			LootBallItem.open(stack, player);
			return true;
		}
		int left = ForestryBackpacks.onPickup(player, stack);
		if (left == stack.getCount()) {
			return original.call(inventory, stack);
		}
		stack.setCount(left);
		if (left > 0) {
			original.call(inventory, stack);
		}
		return true;
	}
}
