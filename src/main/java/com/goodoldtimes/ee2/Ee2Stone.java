package com.goodoldtimes.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;

/** Registration of the Philosopher's Stone of Equivalent Exchange 2 and of its projectile. */
public final class Ee2Stone {
	/** The game time from which a stone may be used again; absent = now. Written at a use, removed once it is past. */
	public static final DataComponentType<Long> READY = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, GoodOldTimes.id("ee2_stone_ready"),
			DataComponentType.<Long>builder()
					.persistent(ExtraCodecs.NON_NEGATIVE_LONG)
					.networkSynchronized(ByteBufCodecs.VAR_LONG)
					.ignoreSwapAnimation()
					.build());

	public static final PhilosophersStoneItem PHILOSOPHERS_STONE = CoreItems.register("philosophers_stone", PhilosophersStoneItem::new,
			new Item.Properties().stacksTo(1));

	private static final ResourceKey<EntityType<?>> ESSENCE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("philosopher_essence"));
	/** What the release key fires, id {@code good-old-times:philosopher_essence}; never saved, seen from 300 blocks as in the original. */
	public static final EntityType<PhilosopherEssenceEntity> PHILOSOPHER_ESSENCE = Registry.register(BuiltInRegistries.ENTITY_TYPE, ESSENCE_KEY,
			EntityType.Builder.<PhilosopherEssenceEntity>of(PhilosopherEssenceEntity::new, MobCategory.MISC)
					.sized(0.5F, 0.5F)
					.eyeHeight(0.0F)
					.noSave()
					.noLootTable()
					.clientTrackingRange(19)
					.updateInterval(1)
					.build(ESSENCE_KEY));

	private Ee2Stone() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, PHILOSOPHERS_STONE);
	}
}
