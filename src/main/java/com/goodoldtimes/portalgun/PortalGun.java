package com.goodoldtimes.portalgun;

import java.util.Locale;
import java.util.function.Function;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.portalgun.rule.GunRule;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.mojang.serialization.Codec;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.Item;

/**
 * Registration of Portal Gun ({@code docs/modpack/portal-gun.md}): the gun, its three components
 * and its sounds.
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

	private PortalGun() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}. */
	public static void register() {
		PortalGunSounds.register();
		CoreCreativeTab.add(PORTAL_GUN);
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
