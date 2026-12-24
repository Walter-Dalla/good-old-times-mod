package com.goodoldtimes.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Registration of the transmutation tablet of Equivalent Exchange 2, its portable form and the tome it reads. */
public final class Ee2Tablet {
	/** No blast resistance: the original gives the block its hardness by variant, which never sets one. */
	public static final TransmutationTabletBlock TRANSMUTATION_TABLET = CoreBlocks.register("transmutation_tablet", TransmutationTabletBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.STONE)
					.requiresCorrectToolForDrops()
					.strength(1.5F, 0.0F)
					.noOcclusion()
					.pushReaction(PushReaction.IMMOVEABLE),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem TRANSMUTATION_TABLET_ITEM = CoreItems.register("transmutation_tablet",
			properties -> new BlockItem(TRANSMUTATION_TABLET, properties), new Item.Properties().useBlockDescriptionPrefix());
	public static final Item PORTABLE_TRANSMUTATION_TABLET = CoreItems.register("portable_transmutation_tablet", PortableTabletItem::new,
			new Item.Properties().stacksTo(1));
	/** Burned on the tablet, it teaches every item. */
	public static final Item ALCHEMICAL_TOME = CoreItems.register("alchemical_tome", Item::new, new Item.Properties().stacksTo(1));
	/** The menu of the block and of the portable tablet. */
	public static final MenuType<TransmutationMenu> TRANSMUTATION_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id("ee2_transmutation"),
			new MenuType<>(TransmutationMenu::client, FeatureFlags.VANILLA_SET));

	private Ee2Tablet() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, TRANSMUTATION_TABLET_ITEM, PORTABLE_TRANSMUTATION_TABLET, ALCHEMICAL_TOME);
	}
}
