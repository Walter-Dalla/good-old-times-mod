package com.goodoldtimes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import com.goodoldtimes.core.HandRefill;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Refills the main hand when the player's use of the item in it ends the stack ({@link HandRefill}):
 * the item used in the air or on a block; on a creature, {@link CreatureInteractMixin} and
 * {@link ItemOnCreatureMixin}. A block or a creature that takes the item itself does not refill, as in
 * the original. The methods wrapped whole write to the hands after the item acts, so a refill inside
 * them waits for their return.
 */
@Mixin(ServerPlayerGameMode.class)
abstract class HandEmptiedMixin {
	@WrapMethod(method = "useItem")
	private InteractionResult goodOldTimes$refillAfterUse(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
			Operation<InteractionResult> original) {
		return HandRefill.holding(player, () -> HandRefill.watching(player, () -> original.call(player, level, stack, hand)));
	}

	@WrapMethod(method = "useItemOn")
	private InteractionResult goodOldTimes$holdWhileUsedOnABlock(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
			BlockHitResult hit, Operation<InteractionResult> original) {
		return HandRefill.holding(player, () -> original.call(player, level, stack, hand, hit));
	}

	@WrapOperation(method = "useItemOn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;"))
	private InteractionResult goodOldTimes$refillAfterUseOnABlock(ItemStack stack, UseOnContext context, Operation<InteractionResult> original) {
		return context.getPlayer() instanceof ServerPlayer player
				? HandRefill.watching(player, () -> original.call(stack, context)) : original.call(stack, context);
	}
}
