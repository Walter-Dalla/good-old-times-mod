package com.goodoldtimes.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ee2.element.CatalyticLensItem;
import com.goodoldtimes.ee2.element.DestructionCatalystItem;
import com.goodoldtimes.ee2.element.EssenceEntity;
import com.goodoldtimes.ee2.element.HyperkinesisEntity;
import com.goodoldtimes.ee2.element.HyperkineticLensItem;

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
	public static final Item EVERTIDE_AMULET = CoreItems.register("evertide_amulet", Item::new, new Item.Properties()
			.stacksTo(1));
	public static final Item VOLCANITE_AMULET = CoreItems.register("volcanite_amulet", Item::new, new Item.Properties()
			.stacksTo(1));
	public static final Item SWIFTWOLFS_RENDING_GALE = CoreItems.register("swiftwolfs_rending_gale", Item::new, new Item.Properties()
			.stacksTo(1));
	public static final Item RING_OF_IGNITION = CoreItems.register("ring_of_ignition", Item::new, new Item.Properties()
			.stacksTo(1));
	public static final Item ZERO_RING = CoreItems.register("zero_ring", Item::new, new Item.Properties()
			.stacksTo(1));

	/** The shot of the two lenses, id {@code good-old-times:hyperkinesis}. */
	public static final EntityType<HyperkinesisEntity> HYPERKINESIS = essence("hyperkinesis", HyperkinesisEntity::new);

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
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, DESTRUCTION_CATALYST, HYPERKINETIC_LENS, CATALYTIC_LENS,
				EVERTIDE_AMULET, VOLCANITE_AMULET, SWIFTWOLFS_RENDING_GALE, RING_OF_IGNITION, ZERO_RING);
	}
}
