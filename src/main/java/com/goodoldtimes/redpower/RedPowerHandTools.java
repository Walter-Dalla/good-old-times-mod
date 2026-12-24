package com.goodoldtimes.redpower;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.redpower.micro.ScrewdriverRule;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Weapon;

/**
 * Registration of RedPower 2's screwdriver ({@code docs/modpack/redpower-2-chave-de-fenda.md}).
 * Called from {@link RedPower#register()}.
 */
public final class RedPowerHandTools {
	public static final ScrewdriverItem SCREWDRIVER = CoreItems.register("screwdriver", ScrewdriverItem::new, screwdriver());

	private RedPowerHandTools() {
	}

	/** Hits at the hand's speed; the hand's own 1 of damage is part of the number of the rule. */
	private static Item.Properties screwdriver() {
		return new Item.Properties().durability(ScrewdriverRule.USES)
				.attributes(ItemAttributeModifiers.builder()
						.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, ScrewdriverRule.ATTACK_DAMAGE - 1.0,
								AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
						.build())
				.component(DataComponents.WEAPON, new Weapon(ScrewdriverRule.HIT_COST));
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_CORE, SCREWDRIVER);
		UseBlockCallback.EVENT.register(ScrewdriverItem::onUseBlock);
	}
}
