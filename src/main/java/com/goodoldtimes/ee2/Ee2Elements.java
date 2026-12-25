package com.goodoldtimes.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ee2.element.CatalyticLensItem;
import com.goodoldtimes.ee2.element.DestructionCatalystItem;
import com.goodoldtimes.ee2.element.EssenceEntity;
import com.goodoldtimes.ee2.element.EvertideItem;
import com.goodoldtimes.ee2.element.Flight;
import com.goodoldtimes.ee2.element.HotbarGift;
import com.goodoldtimes.ee2.element.HyperkinesisEntity;
import com.goodoldtimes.ee2.element.HyperkineticLensItem;
import com.goodoldtimes.ee2.element.IgnitionRingItem;
import com.goodoldtimes.ee2.element.LavaEssenceEntity;
import com.goodoldtimes.ee2.element.PyrokinesisEntity;
import com.goodoldtimes.ee2.element.SwiftwolfItem;
import com.goodoldtimes.ee2.element.VolcaniteItem;
import com.goodoldtimes.ee2.element.WaterEssenceEntity;
import com.goodoldtimes.ee2.element.WindEssenceEntity;
import com.goodoldtimes.ee2.element.ZeroRingItem;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;

/** Registration of the elemental items of Equivalent Exchange 2 and of their projectiles; the creative tab lists the items in this order. */
public final class Ee2Elements {
	public static final DestructionCatalystItem DESTRUCTION_CATALYST = CoreItems.register("destruction_catalyst", DestructionCatalystItem::new, new Item.Properties()
			.stacksTo(1));
	public static final HyperkineticLensItem HYPERKINETIC_LENS = CoreItems.register("hyperkinetic_lens", HyperkineticLensItem::new, new Item.Properties()
			.stacksTo(1));
	public static final CatalyticLensItem CATALYTIC_LENS = CoreItems.register("catalytic_lens", CatalyticLensItem::new, new Item.Properties()
			.stacksTo(1));
	public static final EvertideItem EVERTIDE_AMULET = CoreItems.register("evertide_amulet", EvertideItem::new, new Item.Properties()
			.stacksTo(1));
	public static final VolcaniteItem VOLCANITE_AMULET = CoreItems.register("volcanite_amulet", VolcaniteItem::new, new Item.Properties()
			.stacksTo(1));
	public static final SwiftwolfItem SWIFTWOLFS_RENDING_GALE = CoreItems.register("swiftwolfs_rending_gale", SwiftwolfItem::new, new Item.Properties()
			.stacksTo(1));
	public static final IgnitionRingItem RING_OF_IGNITION = CoreItems.register("ring_of_ignition", IgnitionRingItem::new, new Item.Properties()
			.stacksTo(1));
	public static final ZeroRingItem ZERO_RING = CoreItems.register("zero_ring", ZeroRingItem::new, new Item.Properties()
			.stacksTo(1));

	/** The shot of the two lenses, id {@code good-old-times:hyperkinesis}. */
	public static final EntityType<HyperkinesisEntity> HYPERKINESIS = essence("hyperkinesis", HyperkinesisEntity::new);
	/** The shot of the Evertide Amulet, id {@code good-old-times:water_essence}. */
	public static final EntityType<WaterEssenceEntity> WATER_ESSENCE = essence("water_essence", WaterEssenceEntity::new);
	/** The shot of the Volcanite Amulet, id {@code good-old-times:lava_essence}. */
	public static final EntityType<LavaEssenceEntity> LAVA_ESSENCE = essence("lava_essence", LavaEssenceEntity::new);
	/** The shot of the Swiftwolf's Rending Gale, id {@code good-old-times:wind_essence}. */
	public static final EntityType<WindEssenceEntity> WIND_ESSENCE = essence("wind_essence", WindEssenceEntity::new);
	/** The flash of the Ring of Ignition, id {@code good-old-times:pyrokinesis}. */
	public static final EntityType<PyrokinesisEntity> PYROKINESIS = essence("pyrokinesis", PyrokinesisEntity::new);

	private Ee2Elements() {
	}

	/** Never saved, and seen from 300 blocks as in the original. */
	private static <T extends EssenceEntity> EntityType<T> essence(String id, EntityType.EntityFactory<T> factory) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id(id));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.of(factory, MobCategory.MISC)
				.sized(0.5F, 0.5F)
				.eyeHeight(0.0F)
				.noSave()
				.noLootTable()
				.clientTrackingRange(19)
				.updateInterval(1)
				.build(key));
	}

	static void register() {
		HotbarGift.register();
		Flight.register();
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, DESTRUCTION_CATALYST, HYPERKINETIC_LENS, CATALYTIC_LENS,
				EVERTIDE_AMULET, VOLCANITE_AMULET, SWIFTWOLFS_RENDING_GALE, RING_OF_IGNITION, ZERO_RING);
	}
}
