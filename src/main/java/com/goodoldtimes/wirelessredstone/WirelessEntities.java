package com.goodoldtimes.wirelessredstone;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;

/** Registration of the thrown devices of Wireless Redstone; the creative tab lists its items in this order. */
public final class WirelessEntities {
	private static final ResourceKey<EntityType<?>> TRACKER_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("wireless_tracker"));
	/** The tracker in the world, id {@code good-old-times:wireless_tracker}. Its moves are sent every tick. */
	public static final EntityType<TrackerEntity> TRACKER = Registry.register(BuiltInRegistries.ENTITY_TYPE, TRACKER_KEY,
			EntityType.Builder.<TrackerEntity>of(TrackerEntity::new, MobCategory.MISC)
					.sized(TrackerEntity.SIZE, TrackerEntity.SIZE)
					.noLootTable()
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(TRACKER_KEY));
	public static final Item WIRELESS_TRACKER = CoreItems.register("wireless_tracker", TrackerItem::new,
			new Item.Properties().stacksTo(1).component(WirelessFrequency.FREQUENCY, 0));

	private WirelessEntities() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.WIRELESS_REDSTONE, WIRELESS_TRACKER);
	}
}
