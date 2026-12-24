package com.goodoldtimes.wirelessredstone;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.wirelessredstone.ether.RepRule;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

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

	private static final ResourceKey<EntityType<?>> REP_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("rep"));
	/** The redstone ether pulse in the air, id {@code good-old-times:rep}. */
	public static final EntityType<RepEntity> REP_ENTITY = Registry.register(BuiltInRegistries.ENTITY_TYPE, REP_KEY,
			EntityType.Builder.<RepEntity>of(RepEntity::new, MobCategory.MISC)
					.sized(RepEntity.SIZE, RepEntity.SIZE)
					.noLootTable()
					.clientTrackingRange(4)
					.updateInterval(10)
					.build(REP_KEY));
	public static final Item REP = CoreItems.register("rep", RepItem::new, new Item.Properties().stacksTo(RepRule.STACK));

	private WirelessEntities() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.WIRELESS_REDSTONE, WIRELESS_TRACKER, REP);
		// A tracker goes with its target at once: the chunk it is in may not tick again. No event tells of a teleport inside a level.
		ServerTickEvents.START_SERVER_TICK.register(TrackerEntity::keepUp);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> TrackerEntity.clear());
		ServerEntityLevelChangeEvents.AFTER_ENTITY_CHANGE_LEVEL.register((old, entity, origin, level) -> TrackerEntity.bringTo(entity));
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, level) -> TrackerEntity.bringTo(player));
		// Who dies, or leaves the End, comes back as another entity with the same UUID.
		ServerPlayerEvents.AFTER_RESPAWN.register((old, player, isAlive) -> TrackerEntity.bringTo(player));
	}
}
