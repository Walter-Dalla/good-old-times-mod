package com.goodoldtimes.portalgun;

import java.util.Locale;
import java.util.function.Function;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.portalgun.rule.GunRule;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/**
 * Registration of Portal Gun ({@code docs/modpack/portal-gun.md}): the gun, its three components,
 * its sounds, the portal block, the portal spawner, the shot and its sparks.
 */
public final class PortalGun {
	/** The pair of portals the gun opens, by {@link PortalChannel#serialName()}. Saved with the stack and sent to the client. */
	public static final DataComponentType<PortalChannel> CHANNEL = component("portal_gun_channel", PortalChannel.values(),
			PortalChannel::serialName);
	/** Whether the gun fires one colour only, by the lower-case name of {@link GunRule.Single}. Saved and sent. */
	public static final DataComponentType<GunRule.Single> SINGLE = component("portal_gun_single", GunRule.Single.values(),
			single -> single.name().toLowerCase(Locale.ROOT));
	/** The colour the gun fired last, by {@link PortalColour#serialName()}; it picks the gun's look. Saved and sent. */
	public static final DataComponentType<PortalColour> LAST = component("portal_gun_last", PortalColour.values(),
			PortalColour::serialName);

	/** The portal gun, id {@code good-old-times:portal_gun}; a new one is a plain gun of {@link PortalChannel#DEF} that last fired blue. */
	public static final PortalGunItem PORTAL_GUN = CoreItems.register("portal_gun", PortalGunItem::new, new Item.Properties()
			.stacksTo(1)
			.component(CHANNEL, PortalChannel.DEF)
			.component(SINGLE, GunRule.Single.NONE)
			.component(LAST, PortalColour.BLUE));

	/**
	 * One cell of an open portal, id {@code good-old-times:portal}, with no item: no collision, light
	 * 11 (the original's three quarters of 15), hardness 0.5, no drop, popped by a piston. With
	 * {@link PortalBlock#OPEN} false it is a spawner's cell with no portal and gives no light.
	 */
	public static final PortalBlock PORTAL = CoreBlocks.register("portal", PortalBlock::new, BlockBehaviour.Properties.of()
			.noCollision()
			.noOcclusion()
			.lightLevel(state -> state.getValue(PortalBlock.OPEN) ? 11 : 0)
			.strength(0.5F)
			.noLootTable()
			.pushReaction(PushReaction.POPPED), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	/** The data of a portal cell, id {@code good-old-times:portal}; saved and sent to the client. */
	public static final BlockEntityType<PortalBlockEntity> PORTAL_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("portal"),
			FabricBlockEntityTypeBuilder.create(PortalBlockEntity::new, PORTAL).build());

	/** Reserves two cells where a redstone signal opens a chosen portal, id {@code good-old-times:portal_spawner}. */
	public static final PortalSpawnerItem PORTAL_SPAWNER = CoreItems.register("portal_spawner", PortalSpawnerItem::new, new Item.Properties());

	private static final ResourceKey<EntityType<?>> PROJECTILE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("portal_projectile"));
	/** The shot, id {@code good-old-times:portal_projectile}; never saved with the world, sent every tick. */
	public static final EntityType<PortalProjectileEntity> PORTAL_PROJECTILE = Registry.register(BuiltInRegistries.ENTITY_TYPE, PROJECTILE_KEY,
			EntityType.Builder.<PortalProjectileEntity>of(PortalProjectileEntity::new, MobCategory.MISC)
					.sized(0.5f, 0.5f)
					.eyeHeight(0.0f)
					.noSave()
					.noLootTable()
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(PROJECTILE_KEY));
	/** The sparks of a shot that opens no portal, id {@code good-old-times:portal_spark}, tinted with the shot's colour. */
	public static final ParticleType<ColorParticleOption> PORTAL_SPARK = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
			GoodOldTimes.id("portal_spark"), FabricParticleTypes.complex(ColorParticleOption::codec, ColorParticleOption::streamCodec));

	private PortalGun() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}. */
	public static void register() {
		PortalGunSounds.register();
		PortalGunActions.register();
		PortalSpawnerPayloads.register();
		PortalGunGrab.register();
		PortalGunGear.register();
		PortalGunFixtures.register();
		PortalGunCubes.register();
		PortalGunEnergy.register();
		PortalGunTurrets.register();
		CoreCreativeTab.add(CoreCreativeTab.Tab.PORTAL_GUN, PORTAL_GUN, PORTAL_SPAWNER);
	}

	/**
	 * A component holding one of {@code values}, written as its {@code name}; the network sends the
	 * index in {@code values}.
	 */
	private static <E extends Enum<E>> DataComponentType<E> component(String path, E[] values, Function<E, String> name) {
		Codec<E> codec = Codec.stringResolver(name, text -> {
			for (E value : values) {
				if (name.apply(value).equals(text)) {
					return value;
				}
			}
			return null;
		});
		return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, GoodOldTimes.id(path),
				DataComponentType.<E>builder()
						.persistent(codec)
						.networkSynchronized(ByteBufCodecs.idMapper(index -> values[index], Enum::ordinal))
						.build());
	}
}
