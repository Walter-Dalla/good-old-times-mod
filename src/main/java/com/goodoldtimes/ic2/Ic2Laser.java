package com.goodoldtimes.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.item.LaserRule;
import com.mojang.serialization.Codec;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;

/**
 * Registration of the IndustrialCraft 2 mining laser and its beam
 * ({@code docs/modpack/industrialcraft-2-ferramentas.md} § Laser de mineração); called from
 * {@link Ic2#register()}.
 */
public final class Ic2Laser {
	/** The laser's mode, the index of a {@link LaserRule.Mode}; absent = the first. Saved with the stack and sent to the client. */
	public static final DataComponentType<Integer> LASER_MODE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, GoodOldTimes.id("laser_mode"),
			DataComponentType.<Integer>builder()
					.persistent(Codec.intRange(0, LaserRule.Mode.values().length - 1))
					.networkSynchronized(ByteBufCodecs.VAR_INT)
					.build());

	private static final ResourceKey<EntityType<?>> BEAM_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("mining_laser"));
	/** The beam, id {@code good-old-times:mining_laser}; never saved with the world. */
	public static final EntityType<MiningLaserEntity> BEAM = Registry.register(BuiltInRegistries.ENTITY_TYPE, BEAM_KEY,
			EntityType.Builder.<MiningLaserEntity>of(MiningLaserEntity::new, MobCategory.MISC)
					.sized(0.8f, 0.8f)
					.eyeHeight(0.0f)
					.noSave()
					.noLootTable()
					.clientTrackingRange(4)
					.updateInterval(20)
					.build(BEAM_KEY));
	/** The mining laser, id {@code good-old-times:mining_laser}. */
	public static final MiningLaserItem MINING_LASER = CoreItems.register("mining_laser", MiningLaserItem::new, new Item.Properties().stacksTo(1));

	private Ic2Laser() {
	}

	public static void register() {
		Ic2Electric.addToCreativeTab(CoreCreativeTab.Tab.IC2, MINING_LASER);
	}
}
