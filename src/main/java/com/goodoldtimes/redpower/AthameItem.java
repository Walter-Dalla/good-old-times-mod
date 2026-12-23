package com.goodoldtimes.redpower;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;

/**
 * The athame ({@code docs/modpack/redpower-2-ferramentas.md}, section Athame): a silver dagger that hits
 * for 1, and for 25 an enderman. The ender dragon takes the 1: in 1.2.5 a player hit a part of its body,
 * which the bonus did not know.
 */
public class AthameItem extends Item {
	/** What a full hit deals to an enderman beyond the athame's own 1. */
	private static final float ENDERMAN_BONUS = 24.0F;

	public AthameItem(Properties properties) {
		super(properties);
	}

	/**
	 * The game adds this after scaling {@code damage} by the attack strength, so the bonus takes the
	 * same scale: what is left of the attacker's whole attack damage. Strength does not multiply it.
	 */
	@Override
	public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
		if (target.getType() != EntityTypes.ENDERMAN) {
			return 0.0F;
		}
		double whole = source.getEntity() instanceof LivingEntity attacker ? attacker.getAttributeValue(Attributes.ATTACK_DAMAGE) : damage;
		return whole > 0.0 ? (float) (ENDERMAN_BONUS * damage / whole) : 0.0F;
	}
}
