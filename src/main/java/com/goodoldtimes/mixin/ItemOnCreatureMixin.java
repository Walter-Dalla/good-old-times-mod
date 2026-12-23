package com.goodoldtimes.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import com.goodoldtimes.core.HandRefill;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Refills the hand when the item's own action on a creature ends the stack ({@link HandRefill}). In
 * the item and not in {@code Player.interactOn}: a saddle, for one, is put on by the pig, which calls
 * this from its own interaction.
 */
@Mixin(ItemStack.class)
abstract class ItemOnCreatureMixin {
	@WrapMethod(method = "interactLivingEntity")
	private InteractionResult goodOldTimes$refillAfterUseOnACreature(Player user, LivingEntity target, InteractionHand hand,
			Operation<InteractionResult> original) {
		return user instanceof ServerPlayer player
				? HandRefill.watching(player, () -> original.call(user, target, hand)) : original.call(user, target, hand);
	}
}
