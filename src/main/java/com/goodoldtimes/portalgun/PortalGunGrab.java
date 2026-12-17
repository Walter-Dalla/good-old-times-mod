package com.goodoldtimes.portalgun;

import com.goodoldtimes.GoodOldTimes;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Registration of the grabbed block and the holding state of the grab key. Called from {@link PortalGun#register()}. */
public final class PortalGunGrab {
	private static final ResourceKey<EntityType<?>> GRABBED_BLOCK_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("grabbed_block"));
	/** A block out of its place, id {@code good-old-times:grabbed_block}; saved with the world, its moves are sent every tick. */
	public static final EntityType<GrabbedBlockEntity> GRABBED_BLOCK = Registry.register(BuiltInRegistries.ENTITY_TYPE, GRABBED_BLOCK_KEY,
			EntityType.Builder.<GrabbedBlockEntity>of(GrabbedBlockEntity::new, MobCategory.MISC)
					.sized(GrabbedBlockEntity.SIZE, GrabbedBlockEntity.SIZE)
					.fireImmune()
					.noLootTable()
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(GRABBED_BLOCK_KEY));

	private PortalGunGrab() {
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(GrabHolding.GrabPayload.TYPE, GrabHolding.GrabPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(GrabHolding.HoldingPayload.TYPE, GrabHolding.HoldingPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(GrabHolding.GrabPayload.TYPE, GrabHolding::grab);
		ServerTickEvents.END_SERVER_TICK.register(GrabHolding::tick);
		ServerPlayConnectionEvents.DISCONNECT.register(GrabHolding::onDisconnect);
		ServerLifecycleEvents.SERVER_STOPPED.register(GrabHolding::onServerStopped);
	}
}
