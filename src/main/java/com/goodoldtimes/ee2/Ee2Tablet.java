package com.goodoldtimes.ee2;

import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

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
	public static final Item PORTABLE_TRANSMUTATION_TABLET = CoreItems.register("portable_transmutation_tablet", Item::new,
			new Item.Properties().stacksTo(1));
	/** Burned on the tablet, it teaches every item. */
	public static final Item ALCHEMICAL_TOME = CoreItems.register("alchemical_tome", Item::new, new Item.Properties().stacksTo(1));

	private Ee2Tablet() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, TRANSMUTATION_TABLET_ITEM, PORTABLE_TRANSMUTATION_TABLET, ALCHEMICAL_TOME);
	}
}
