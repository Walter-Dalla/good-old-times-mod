package com.goodoldtimes.portalgun;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.portalgun.rule.BulletRule;
import com.goodoldtimes.portalgun.rule.TurretRule;
import com.goodoldtimes.portalgun.rule.TurretRule.Kind;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;

/** Registration of the turrets and their bullet. Called from {@link PortalGun#register()}. */
public final class PortalGunTurrets {
	private static final ResourceKey<EntityType<?>> TURRET_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("test_turret"));
	/** The three turrets, id {@code good-old-times:test_turret}; which one it is, is in its data. Its moves are sent every tick. */
	public static final EntityType<TurretEntity> TEST_TURRET = Registry.register(BuiltInRegistries.ENTITY_TYPE, TURRET_KEY,
			EntityType.Builder.<TurretEntity>of(TurretEntity::new, MobCategory.MISC)
					.sized(TurretRule.WIDTH, TurretRule.HEIGHT)
					.eyeHeight(TurretRule.EYE_HEIGHT)
					.noLootTable()
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(TURRET_KEY));

	private static final ResourceKey<EntityType<?>> BULLET_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("turret_bullet"));
	/** A guard turret's bullet, id {@code good-old-times:turret_bullet}; never saved with the world, sent every tick. */
	public static final EntityType<TurretBulletEntity> TURRET_BULLET = Registry.register(BuiltInRegistries.ENTITY_TYPE, BULLET_KEY,
			EntityType.Builder.<TurretBulletEntity>of(TurretBulletEntity::new, MobCategory.MISC)
					.sized(BulletRule.WIDTH, BulletRule.HEIGHT)
					.eyeHeight(0.0F)
					.noSave()
					.noLootTable()
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(BULLET_KEY));

	/** Places a guard turret, 1 time in 11 a singing one. */
	public static final PlacedDeviceItem GUARD_TURRET = turretItem("guard_turret", Kind.GUARD);
	/** Places a singing turret. */
	public static final PlacedDeviceItem SINGING_TURRET = turretItem("singing_turret", Kind.SINGING);
	/** Places a faulty turret. */
	public static final PlacedDeviceItem FAULTY_TURRET = turretItem("faulty_turret", Kind.FAULTY);

	private PortalGunTurrets() {
	}

	private static PlacedDeviceItem turretItem(String path, Kind kind) {
		return CoreItems.register(path, properties -> new PlacedDeviceItem(properties, (level, cell, face, context) -> {
			TurretEntity.place(level, cell, kind, context.getRotation(), level.getRandom().nextInt(TurretRule.DIFFERENT_CHANCE + 1));
			return true;
		}), new Item.Properties());
	}

	/** The item that places, and is left by, a turret of {@code kind}. */
	public static Item item(Kind kind) {
		return switch (kind) {
			case GUARD -> GUARD_TURRET;
			case SINGING -> SINGING_TURRET;
			case FAULTY -> FAULTY_TURRET;
		};
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(TEST_TURRET, TurretEntity.createAttributes());
		CoreCreativeTab.add(CoreCreativeTab.Tab.PORTAL_GUN, GUARD_TURRET, SINGING_TURRET, FAULTY_TURRET);
	}
}
