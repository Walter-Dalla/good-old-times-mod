package com.goodoldtimes.portalgun;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.portalgun.rule.PedestalRule;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;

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

	private PortalGunGear() {
	}

	public static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.PORTAL_GUN, PEDESTAL_ITEM);
	}
}
