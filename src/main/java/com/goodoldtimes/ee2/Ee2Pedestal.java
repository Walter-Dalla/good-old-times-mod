package com.goodoldtimes.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ee2.pedestal.ItemPedestalEffects;
import com.goodoldtimes.ee2.pedestal.PedestalBlock;
import com.goodoldtimes.ee2.pedestal.PedestalBlockEntity;
import com.goodoldtimes.ee2.pedestal.PedestalMenu;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Registration of the pedestal of Equivalent Exchange 2. */
public final class Ee2Pedestal {
	private static final int TORCH_LIGHT = 15;

	public static final PedestalBlock DARK_MATTER_PEDESTAL = CoreBlocks.register("dark_matter_pedestal", PedestalBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.METAL)
					.requiresCorrectToolForDrops()
					.strength(5.0F, 5.0F)
					.lightLevel(state -> state.getValue(PedestalBlock.LIT) ? TORCH_LIGHT : 0)
					.noOcclusion()
					.isRedstoneConductor((state, level, pos) -> false)
					.isSuffocating((state, level, pos) -> false)
					.isViewBlocking((state, level, pos, box) -> false),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem DARK_MATTER_PEDESTAL_ITEM = CoreItems.register("dark_matter_pedestal",
			properties -> new BlockItem(DARK_MATTER_PEDESTAL, properties), new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockEntityType<PedestalBlockEntity> DARK_MATTER_PEDESTAL_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("dark_matter_pedestal"),
			FabricBlockEntityTypeBuilder.create(PedestalBlockEntity::new, DARK_MATTER_PEDESTAL).build());
	public static final MenuType<PedestalMenu> PEDESTAL_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("ee2_pedestal"), new MenuType<>(PedestalMenu::new, FeatureFlags.VANILLA_SET));

	private Ee2Pedestal() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, DARK_MATTER_PEDESTAL_ITEM);
		UseBlockCallback.EVENT.register(PedestalBlock::sneakingClick);
		ItemPedestalEffects.register();
	}
}
