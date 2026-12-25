package com.goodoldtimes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.world.entity.player.Player;

/**
 * Experience gained pays first what the player owes to a mind stone, a progress below 0 at level 0. The game would forgive
 * the rest of the debt, and with it the total, at the first point; what the stone holds would then be free.
 */
@Mixin(Player.class)
abstract class ExperienceDebtMixin {
	@Shadow
	public int experienceLevel;
	@Shadow
	public int totalExperience;
	@Shadow
	public float experienceProgress;

	@Shadow
	public abstract int getXpNeededForNextLevel();

	@WrapMethod(method = "giveExperiencePoints")
	private void goodOldTimes$payTheDebtFirst(int points, Operation<Void> original) {
		float progress = experienceProgress + (float) points / getXpNeededForNextLevel();
		boolean stillOwes = experienceLevel == 0 && experienceProgress < 0.0F && points > 0 && progress < 0.0F;
		int total = Math.clamp((long) totalExperience + points, 0, Integer.MAX_VALUE);
		original.call(points);
		if (stillOwes) {
			experienceProgress = progress;
			totalExperience = total;
		}
	}
}
