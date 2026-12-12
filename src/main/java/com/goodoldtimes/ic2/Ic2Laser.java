package com.goodoldtimes.ic2;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * Registration of the IndustrialCraft 2 mining laser and its beam
 * ({@code docs/modpack/industrialcraft-2-ferramentas.md} § Laser de mineração); called from
 * {@link Ic2#register()}.
 */
public final class Ic2Laser {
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

	private Ic2Laser() {
	}

	public static void register() {
	}
}
