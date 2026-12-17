package com.goodoldtimes.portalgun;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.portalgun.rule.CubeRule;
import com.goodoldtimes.portalgun.rule.CubeRule.Kind;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;

/** Registration of the test cubes, their vents, the radio and the music discs. Called from {@link PortalGun#register()}. */
public final class PortalGunCubes {
	private static final ResourceKey<EntityType<?>> CUBE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("test_cube"));
	/** The three cubes, id {@code good-old-times:test_cube}; which one it is, is in its data. Its moves are sent every tick. */
	public static final EntityType<CubeEntity> TEST_CUBE = Registry.register(BuiltInRegistries.ENTITY_TYPE, CUBE_KEY,
			EntityType.Builder.<CubeEntity>of(CubeEntity::new, MobCategory.MISC)
					.sized(CubeRule.SIZE, CubeRule.SIZE)
					.eyeHeight(CubeRule.SIZE / 2)
					.fireImmune()
					.noLootTable()
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(CUBE_KEY));

	/** Places a weight cube. */
	public static final PlacedDeviceItem WEIGHT_CUBE = cubeItem("weight_cube", Kind.WEIGHT);
	/** Places a friendly cube. */
	public static final PlacedDeviceItem FRIENDLY_CUBE = cubeItem("friendly_cube", Kind.FRIENDLY);
	/** Places a prism cube. */
	public static final PlacedDeviceItem PRISM_CUBE = cubeItem("prism_cube", Kind.PRISM);

	private PortalGunCubes() {
	}

	private static PlacedDeviceItem cubeItem(String path, Kind kind) {
		return CoreItems.register(path, properties -> new PlacedDeviceItem(properties, (level, cell, face, context) -> {
			CubeEntity.place(level, cell, kind, context.getRotation());
			return true;
		}), new Item.Properties().stacksTo(1));
	}

	/** The item that places, and is left by, a cube of {@code kind}. */
	public static Item cube(Kind kind) {
		return switch (kind) {
			case WEIGHT -> WEIGHT_CUBE;
			case FRIENDLY -> FRIENDLY_CUBE;
			case PRISM -> PRISM_CUBE;
		};
	}

	public static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.PORTAL_GUN, WEIGHT_CUBE, FRIENDLY_CUBE, PRISM_CUBE);
		ServerTickEvents.END_SERVER_TICK.register(PortalGunCubes::healCarriers);
	}

	/** Every {@link CubeRule#HEAL_PERIOD} ticks, whoever carries a friendly cube, or several, heals {@link CubeRule#HEAL}. */
	private static void healCarriers(MinecraftServer server) {
		if (server.getTickCount() % CubeRule.HEAL_PERIOD != 0) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.getInventory().contains(stack -> stack.is(FRIENDLY_CUBE))) {
				player.heal(CubeRule.HEAL);
			}
		}
	}
}
