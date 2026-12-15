package com.goodoldtimes.redpower;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;

/**
 * The athame ({@code docs/modpack/redpower-2-ferramentas.md}, section Athame): a silver dagger that hits
 * for 1, and for 25 the creatures of the End.
 */
public class AthameItem extends Item {
	/** What a full hit deals to an enderman or the ender dragon beyond the athame's own 1. */
	private static final float END_BONUS = 24.0F;

	public AthameItem(Properties properties) {
		super(properties);
	}

	/**
	 * The game adds this after scaling {@code damage} by the attack strength, so the bonus takes the
	 * same scale: what is left of the attacker's whole attack damage. Strength does not multiply it.
	 */
	@Override
	public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
		if (!isOfTheEnd(target)) {
			return 0.0F;
		}
		double whole = source.getEntity() instanceof LivingEntity attacker ? attacker.getAttributeValue(Attributes.ATTACK_DAMAGE) : damage;
		return whole > 0.0 ? (float) (END_BONUS * damage / whole) : 0.0F;
	}

	/** The parts of the dragon, which are what a player hits, are of its entity type. */
	private static boolean isOfTheEnd(Entity target) {
		return target.getType() == EntityTypes.ENDERMAN
				|| target.getType() == EntityTypes.ENDER_DRAGON;
	}
}
