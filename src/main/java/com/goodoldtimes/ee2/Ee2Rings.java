package com.goodoldtimes.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ee2.ring.ArcaneRingItem;
import com.goodoldtimes.ee2.ring.ArchangelsSmiteItem;
import com.goodoldtimes.ee2.ring.GrimArrowEntity;
import com.goodoldtimes.ee2.ring.HarvestRingItem;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;

/** Registration of the rings of Equivalent Exchange 2; each creative tab lists its items in this order. */
public final class Ee2Rings {
	public static final HarvestRingItem HARVEST_GODDESS_BAND = CoreItems.register("harvest_goddess_band", HarvestRingItem::new, new Item.Properties()
			.stacksTo(1));
	public static final ArchangelsSmiteItem ARCHANGELS_SMITE = CoreItems.register("archangels_smite", ArchangelsSmiteItem::new, new Item.Properties()
			.stacksTo(1));
	public static final ArcaneRingItem RING_OF_ARCANA = CoreItems.register("ring_of_arcana", ArcaneRingItem::new, new Item.Properties()
			.stacksTo(1));

	/** The element of a Ring of Arcana, id {@code good-old-times:ee2_arcane_mode}; absent on one that was never in an inventory. */
	public static final DataComponentType<ArcaneRingItem.Mode> ARCANE_MODE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("ee2_arcane_mode"), DataComponentType.<ArcaneRingItem.Mode>builder()
					.persistent(ArcaneRingItem.Mode.CODEC)
					.networkSynchronized(ByteBufCodecs.idMapper(index -> ArcaneRingItem.Mode.values()[index], ArcaneRingItem.Mode::ordinal))
					.build());

	private static final ResourceKey<EntityType<?>> GRIM_ARROW_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("grim_arrow"));
	/** What the Archangel's Smite shoots, id {@code good-old-times:grim_arrow}; seen from 300 blocks as in the original. */
	public static final EntityType<GrimArrowEntity> GRIM_ARROW = Registry.register(BuiltInRegistries.ENTITY_TYPE, GRIM_ARROW_KEY,
			EntityType.Builder.<GrimArrowEntity>of(GrimArrowEntity::new, MobCategory.MISC)
					.sized(0.5F, 0.5F)
					.eyeHeight(0.0F)
					.noLootTable()
					.clientTrackingRange(19)
					.updateInterval(2)
					.build(GRIM_ARROW_KEY));

	private Ee2Rings() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, HARVEST_GODDESS_BAND, ARCHANGELS_SMITE, RING_OF_ARCANA);
	}
}
