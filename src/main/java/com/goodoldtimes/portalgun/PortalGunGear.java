package com.goodoldtimes.portalgun;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.portalgun.rule.PedestalRule;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

/** Registration of the gun pedestal and the fall boots. Called from {@link PortalGun#register()}. */
public final class PortalGunGear {
	private static final ResourceKey<EntityType<?>> PEDESTAL_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("portal_gun_pedestal"));
	/** The gun pedestal, id {@code good-old-times:portal_gun_pedestal}. */
	public static final EntityType<GunPedestalEntity> PEDESTAL = Registry.register(BuiltInRegistries.ENTITY_TYPE, PEDESTAL_KEY,
			EntityType.Builder.<GunPedestalEntity>of(GunPedestalEntity::new, MobCategory.MISC)
					.sized(PedestalRule.WIDTH, PedestalRule.HEIGHT)
					.eyeHeight(1.3F)
					.fireImmune()
					.noLootTable()
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(PEDESTAL_KEY));

	/** Places a gun pedestal. */
	public static final PlacedDeviceItem PEDESTAL_ITEM = CoreItems.register("portal_gun_pedestal",
			properties -> new PlacedDeviceItem(properties, GunPedestalEntity::place), new Item.Properties().stacksTo(1));

	/** Half of a pair of {@link #FALL_BOOTS}, of no use alone. */
	public static final Item FALL_BOOT = CoreItems.register("fall_boot", Item::new, new Item.Properties().stacksTo(2));
	/** Worn look of the fall boots (body layer). */
	public static final ResourceKey<EquipmentAsset> FALL_BOOTS_ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID, GoodOldTimes.id("fall_boots"));
	/**
	 * Boots that cancel every fall: the armour of the diamond ones, with no toughness (1.2.5 had
	 * none), no durability and so no enchanting at the table. The wearer's fall distance is cleared
	 * each tick, save with a mace in the main hand, whose smash needs it; the critical hit of a falling
	 * wearer is refused with any item ({@code FallBootsCriticalMixin}).
	 */
	public static final Item FALL_BOOTS = CoreItems.register("fall_boots", Item::new, new Item.Properties()
			.stacksTo(1)
			.component(DataComponents.EQUIPPABLE,
					Equippable.builder(EquipmentSlot.FEET).noEquidSound().setAsset(FALL_BOOTS_ASSET).setDamageOnHurt(false).build())
			.attributes(ItemAttributeModifiers.builder()
					.add(Attributes.ARMOR, new AttributeModifier(GoodOldTimes.id("fall_boots"),
							ArmorMaterials.DIAMOND.defense().get(ArmorType.BOOTS), AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.FEET)
					.build()));

	private PortalGunGear() {
	}

	public static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.PORTAL_GUN, PEDESTAL_ITEM, FALL_BOOT, FALL_BOOTS);
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().stream()
				.filter(player -> wearsFallBoots(player) && !(player.getMainHandItem().getItem() instanceof MaceItem))
				.forEach(Entity::resetFallDistance));
		// With a mace the distance is kept; without one, a late server may read several moves of a falling
		// player in one tick, the landing included.
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
				!(isFall(source) && entity instanceof Player player && wearsFallBoots(player)));
	}

	/** Whether {@code source} is a landing. The game counts the ender pearl's blow as one too, but in 1.2.5 it hurt a wearer. */
	private static boolean isFall(DamageSource source) {
		return source.is(DamageTypeTags.IS_FALL) && !source.is(DamageTypes.ENDER_PEARL);
	}

	/** Whether {@code player} has the {@link #FALL_BOOTS} on. */
	public static boolean wearsFallBoots(Player player) {
		return player.getItemBySlot(EquipmentSlot.FEET).is(FALL_BOOTS);
	}
}
