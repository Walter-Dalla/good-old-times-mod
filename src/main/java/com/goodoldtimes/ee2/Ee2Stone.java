package com.goodoldtimes.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;

/** Registration of the Philosopher's Stone of Equivalent Exchange 2. */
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

	private Ee2Stone() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, PHILOSOPHERS_STONE);
	}
}
