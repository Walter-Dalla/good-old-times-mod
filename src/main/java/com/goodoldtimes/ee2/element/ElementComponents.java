package com.goodoldtimes.ee2.element;

import com.goodoldtimes.GoodOldTimes;
import com.mojang.serialization.Codec;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;

/** The data components only the elemental items have, saved with the stack and sent to the client. */
public final class ElementComponents {
	/** The game time from which a catalyst may be used again; absent = now. Written at a use, removed once it is past. */
	public static final DataComponentType<Long> READY = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, GoodOldTimes.id("ee2_catalyst_ready"),
			DataComponentType.<Long>builder()
					.persistent(ExtraCodecs.NON_NEGATIVE_LONG)
					.networkSynchronized(ByteBufCodecs.VAR_LONG)
					.ignoreSwapAnimation()
					.build());
	/** Whether the ring of the Swiftwolf pushes monsters and shots away, apart from its flight; absent = it does not. */
	public static final DataComponentType<Boolean> PUSHING = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, GoodOldTimes.id("ee2_pushing"),
			DataComponentType.<Boolean>builder()
					.persistent(Codec.BOOL)
					.networkSynchronized(ByteBufCodecs.BOOL)
					.ignoreSwapAnimation()
					.build());

	private ElementComponents() {
	}
}
