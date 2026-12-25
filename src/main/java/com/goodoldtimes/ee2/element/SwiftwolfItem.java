package com.goodoldtimes.ee2.element;

import com.goodoldtimes.ee2.Ee2Sounds;
import com.goodoldtimes.ee2.area.Shape;
import com.goodoldtimes.ee2.element.PushRule.Push;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Swiftwolf's Rending Gale: on the hotbar no fall hurts and its player flies, paid while in the air; its second mode pushes
 * monsters and shots away ({@code docs/modpack/equivalent-exchange-2-elementos.md}, Vendaval).
 */
public class SwiftwolfItem extends ElementItem implements HotbarGift {
	private static final double PUSH_RANGE = 5.0;

	public SwiftwolfItem(Item.Properties properties) {
		super(properties, 0);
	}

	@Override
	protected void useInAir(ItemStack stack, ServerLevel level, ServerPlayer player) {
		sound(level, player, Ee2Sounds.GUST, 0.6F, 1.0F);
		WindEssenceEntity.fire(level, player);
	}

	@Override
	public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
		useInAir(stack, level, player);
	}

	/** Off, the player falls, unless an amulet had them flying in a liquid. */
	@Override
	public void onToggle(ItemStack stack, ServerLevel level, ServerPlayer player) {
		toggle(stack, level, player);
		if (!isOn(stack) && player.gameMode.isSurvival() && player.getAbilities().flying && !Flight.inWater(player) && !Flight.inLava(player)) {
			player.getAbilities().flying = false;
			player.onUpdateAbilities();
		}
	}

	/** As in the original the sound tells the flying mode, not the one that changes. */
	@Override
	public void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
		if (secondMode(stack)) {
			stack.remove(ElementComponents.PUSHING);
		} else {
			stack.set(ElementComponents.PUSHING, true);
		}
		switchSound(level, player, !isOn(stack));
	}

	@Override
	public boolean hasDuration() {
		return true;
	}

	@Override
	public boolean secondMode(ItemStack stack) {
		return stack.getOrDefault(ElementComponents.PUSHING, false);
	}

	@Override
	public void switchOffSecondMode(ItemStack stack, ServerLevel level, ServerPlayer player) {
		stack.remove(ElementComponents.PUSHING);
	}

	/** A mace needs the height of the fall for its smash. */
	@Override
	public void passive(ItemStack stack, ServerLevel level, ServerPlayer player) {
		if (!(player.getMainHandItem().getItem() instanceof MaceItem)) {
			player.resetFallDistance();
		}
	}

	/** With both modes on this runs twice a tick, and pushes twice. */
	@Override
	public void active(ItemStack stack, ServerLevel level, ServerPlayer player) {
		if (!secondMode(stack)) {
			return;
		}
		Vec3 eyes = player.position().add(0.0, Shape.EYES, 0.0);
		AABB box = AABB.ofSize(eyes, 2 * PUSH_RANGE, 2 * PUSH_RANGE, 2 * PUSH_RANGE);
		for (Entity entity : level.getEntitiesOfClass(Entity.class, box,
				near -> near instanceof Monster || near instanceof AbstractArrow || near instanceof AbstractHurtingProjectile)) {
			// The middle of the push is half a block off the eyes on each axis.
			Vec3 away = entity.position().subtract(eyes.add(0.5, 0.5, 0.5));
			Push push = PushRule.push(away.x, away.y, away.z);
			if (!push.equals(Push.NONE)) {
				entity.addDeltaMovement(new Vec3(push.x(), push.y(), push.z()));
				entity.needsSync = true;
			}
		}
	}

	@Override
	public boolean softLanding() {
		return true;
	}

	@Override
	public Lift lift(ServerPlayer player) {
		return Lift.PAID;
	}
}
