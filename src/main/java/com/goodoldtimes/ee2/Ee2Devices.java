package com.goodoldtimes.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ee2.device.DiviningRodItem;
import com.goodoldtimes.ee2.device.DiviningRule;
import com.goodoldtimes.ee2.device.MercurialEyeItem;
import com.goodoldtimes.ee2.device.MercurialMenu;
import com.goodoldtimes.ee2.device.MindStoneItem;
import com.goodoldtimes.ee2.device.StoneItem;
import com.goodoldtimes.ee2.device.WatchItem;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;

/** Registration of the devices of Equivalent Exchange 2: stones, watch, eye and divining rods. The creative tab lists them in this order. */
public final class Ee2Devices {
	/** Points of experience in a mind stone; absent = 0. */
	public static final DataComponentType<Long> STORED_EXPERIENCE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("ee2_stored_experience"), DataComponentType.<Long>builder()
					.persistent(ExtraCodecs.NON_NEGATIVE_LONG)
					.networkSynchronized(ByteBufCodecs.VAR_LONG)
					.ignoreSwapAnimation()
					.build());

	public static final StoneItem BODY_STONE = CoreItems.register("body_stone", properties -> new StoneItem(properties, true, false),
			new Item.Properties()
			.stacksTo(1));
	public static final StoneItem SOUL_STONE = CoreItems.register("soul_stone", properties -> new StoneItem(properties, false, true),
			new Item.Properties()
			.stacksTo(1)
			.attributes(StoneItem.HARMLESS));
	public static final StoneItem LIFE_STONE = CoreItems.register("life_stone", properties -> new StoneItem(properties, true, true),
			new Item.Properties()
			.stacksTo(1)
			.attributes(StoneItem.HARMLESS));
	public static final MindStoneItem MIND_STONE = CoreItems.register("mind_stone", MindStoneItem::new, new Item.Properties()
			.stacksTo(1));
	public static final WatchItem WATCH_OF_FLOWING_TIME = CoreItems.register("watch_of_flowing_time", WatchItem::new, new Item.Properties()
			.stacksTo(1));
	public static final MercurialEyeItem MERCURIAL_EYE = CoreItems.register("mercurial_eye", MercurialEyeItem::new, new Item.Properties()
			.stacksTo(1));
	public static final DiviningRodItem LOW_DIVINING_ROD = CoreItems.register("low_divining_rod",
			properties -> new DiviningRodItem(properties, DiviningRule.LOW), new Item.Properties().stacksTo(1));
	public static final DiviningRodItem MEDIUM_DIVINING_ROD = CoreItems.register("medium_divining_rod",
			properties -> new DiviningRodItem(properties, DiviningRule.MEDIUM), new Item.Properties().stacksTo(1));
	public static final DiviningRodItem HIGH_DIVINING_ROD = CoreItems.register("high_divining_rod",
			properties -> new DiviningRodItem(properties, DiviningRule.HIGH), new Item.Properties().stacksTo(1));

	public static final MenuType<MercurialMenu> MERCURIAL_EYE_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id("mercurial_eye"),
			new MenuType<>(MercurialMenu::new, FeatureFlags.VANILLA_SET));

	private Ee2Devices() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, BODY_STONE, SOUL_STONE, LIFE_STONE, MIND_STONE,
				WATCH_OF_FLOWING_TIME, MERCURIAL_EYE, LOW_DIVINING_ROD, MEDIUM_DIVINING_ROD, HIGH_DIVINING_ROD);
		WatchItem.register();
	}
}
