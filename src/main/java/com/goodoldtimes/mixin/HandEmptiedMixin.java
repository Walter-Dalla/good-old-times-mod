package com.goodoldtimes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import com.goodoldtimes.core.HandRefill;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Refills the main hand when the player's use of the item in it ends the stack ({@link HandRefill}):
 * the item used in the air, on a block or on a creature. A block or a creature that takes the item
 * itself does not refill, as in the original. The methods wrapped whole write to the hands after the
 * item acts, so a refill inside them waits for their return.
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

	/** The part in the player's own class: the item used on a creature, and the attack. */
	@Mixin(Player.class)
	abstract static class OnCreature {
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

	/**
	 * The item's own action on a creature. In the item and not in {@code Player.interactOn}: a saddle,
	 * for one, is put on by the pig, which calls this from its own interaction.
	 */
	@Mixin(ItemStack.class)
	abstract static class ItemOnCreature {
		@WrapMethod(method = "interactLivingEntity")
		private InteractionResult goodOldTimes$refillAfterUseOnACreature(Player user, LivingEntity target, InteractionHand hand,
				Operation<InteractionResult> original) {
			return user instanceof ServerPlayer player
					? HandRefill.watching(player, () -> original.call(user, target, hand)) : original.call(user, target, hand);
		}
	}
}
