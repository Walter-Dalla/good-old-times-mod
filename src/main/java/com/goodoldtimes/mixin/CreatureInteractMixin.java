package com.goodoldtimes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import com.goodoldtimes.core.HandRefill;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The player's side of the hand refill ({@link HandRefill}): the item used on a creature, and the
 * attack. Both methods write to the hands after the item acts, so a refill inside them waits for
 * their return.
 */
@Mixin(Player.class)
abstract class CreatureInteractMixin {
	@WrapMethod(method = "interactOn")
	private InteractionResult goodOldTimes$holdWhileUsedOnACreature(Entity target, InteractionHand hand, Vec3 at,
			Operation<InteractionResult> original) {
		return (Object) this instanceof ServerPlayer player
				? HandRefill.holding(player, () -> original.call(target, hand, at)) : original.call(target, hand, at);
	}

	/** Dyeing a sheep was the dye's own action in 1.2.5; today the sheep does it. */
	@WrapOperation(method = "interactOn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/Entity;interact(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/InteractionResult;"))
	private InteractionResult goodOldTimes$refillAfterDyeingASheep(Entity target, Player user, InteractionHand hand, Vec3 at,
			Operation<InteractionResult> original) {
		return user instanceof ServerPlayer player && target instanceof Sheep && user.getItemInHand(hand).is(ItemTags.SHEEP_WOOL_DYES)
				? HandRefill.watching(player, () -> original.call(target, user, hand, at)) : original.call(target, user, hand, at);
	}

	/** After a weapon breaks, this method empties the off hand if the main hand holds another stack by then. */
	@WrapMethod(method = "itemAttackInteraction")
	private void goodOldTimes$holdWhileAttacking(Entity target, ItemStack weapon, DamageSource source, boolean applyEffects,
			Operation<Void> original) {
		if ((Object) this instanceof ServerPlayer player) {
			HandRefill.holding(player, () -> original.call(target, weapon, source, applyEffects));
		} else {
			original.call(target, weapon, source, applyEffects);
		}
	}
}
