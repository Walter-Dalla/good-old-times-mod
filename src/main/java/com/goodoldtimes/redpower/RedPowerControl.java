package com.goodoldtimes.redpower;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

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

/** Registration of RedPower 2's computer and its peripherals; the creative tab lists the items in this order. */
public final class RedPowerControl {
	public static final CpuBlock REDPOWER_CPU = CoreBlocks.register("redpower_cpu", CpuBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.requiresCorrectToolForDrops()
			.strength(1.0F, 2.0F)
			.isRedstoneConductor((state, level, pos) -> false)
			.isSuffocating((state, level, pos) -> false)
			.isViewBlocking((state, level, pos, box) -> false), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockItem REDPOWER_CPU_ITEM = CoreItems.register("redpower_cpu", properties -> new BlockItem(REDPOWER_CPU, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	/** With a memory module or without: one block, whose item is the empty backplane. */
	public static final BackplaneBlock BACKPLANE = CoreBlocks.register("backplane", BackplaneBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(1.0F, 1.0F)
			.noOcclusion()
			.isRedstoneConductor((state, level, pos) -> false)
			.isSuffocating((state, level, pos) -> false)
			.isViewBlocking((state, level, pos, box) -> false), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);

	public static final BlockItem BACKPLANE_ITEM = CoreItems.register("backplane", properties -> new BlockItem(BACKPLANE, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	/** Goes into a backplane that is in its place. */
	public static final BackplaneBlock.ModuleItem RAM_MODULE = CoreItems.register("ram_module", BackplaneBlock.ModuleItem::new, new Item.Properties());

	public static final DisplayBlock REDPOWER_MONITOR = CoreBlocks.register("redpower_monitor", DisplayBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.requiresCorrectToolForDrops()
			.strength(1.0F, 2.0F)
			.isRedstoneConductor((state, level, pos) -> false)
			.isSuffocating((state, level, pos) -> false)
			.isViewBlocking((state, level, pos, box) -> false), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockItem REDPOWER_MONITOR_ITEM = CoreItems.register("redpower_monitor", properties -> new BlockItem(REDPOWER_MONITOR, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final ExpanderBlock IO_EXPANDER = CoreBlocks.register("io_expander", ExpanderBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.strength(1.0F, 1.0F)
			.noOcclusion()
			.isRedstoneConductor((state, level, pos) -> false)
			.isSuffocating((state, level, pos) -> false)
			.isViewBlocking((state, level, pos, box) -> false), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);

	public static final BlockItem IO_EXPANDER_ITEM = CoreItems.register("io_expander", properties -> new BlockItem(IO_EXPANDER, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final BlockEntityType<CpuBlockEntity> CPU_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("redpower_cpu"), FabricBlockEntityTypeBuilder.create(CpuBlockEntity::new, REDPOWER_CPU).build());

	public static final BlockEntityType<BackplaneBlockEntity> BACKPLANE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("backplane"), FabricBlockEntityTypeBuilder.create(BackplaneBlockEntity::new, BACKPLANE).build());

	public static final BlockEntityType<DisplayBlockEntity> MONITOR_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("redpower_monitor"), FabricBlockEntityTypeBuilder.create(DisplayBlockEntity::new, REDPOWER_MONITOR).build());

	public static final BlockEntityType<ExpanderBlockEntity> EXPANDER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("io_expander"), FabricBlockEntityTypeBuilder.create(ExpanderBlockEntity::new, IO_EXPANDER).build());

	public static final MenuType<DisplayMenu> MONITOR_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("redpower_monitor"), new MenuType<>(DisplayMenu::client, FeatureFlags.VANILLA_SET));

	public static final MenuType<CpuMenu> CPU_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("redpower_cpu"), new MenuType<>(CpuMenu::client, FeatureFlags.VANILLA_SET));

	/** Of any device of the bus. */
	public static final MenuType<BusIdMenu> BUS_ID_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("redpower_bus_id"), new MenuType<>(BusIdMenu::client, FeatureFlags.VANILLA_SET));

	private RedPowerControl() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_CONTROL, REDPOWER_CPU_ITEM, BACKPLANE_ITEM, RAM_MODULE, REDPOWER_MONITOR_ITEM,
				IO_EXPANDER_ITEM);
		BusDevice.LOOKUP.registerForBlockEntity((processor, context) -> processor, CPU_ENTITY);
		BusDevice.LOOKUP.registerForBlockEntity((monitor, context) -> monitor, MONITOR_ENTITY);
		BusDevice.LOOKUP.registerForBlockEntity((expander, context) -> expander, EXPANDER_ENTITY);
		CpuMenu.register();
		BusIdMenu.register();
		DisplayPayloads.register();
		BackplaneBlock.register();
		RedPowerDisks.register();
	}
}
