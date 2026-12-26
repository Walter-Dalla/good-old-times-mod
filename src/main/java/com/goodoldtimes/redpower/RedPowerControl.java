package com.goodoldtimes.redpower;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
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

	public static final BlockEntityType<CpuBlockEntity> CPU_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("redpower_cpu"), FabricBlockEntityTypeBuilder.create(CpuBlockEntity::new, REDPOWER_CPU).build());

	private RedPowerControl() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_CONTROL, REDPOWER_CPU_ITEM);
		BusDevice.LOOKUP.registerForBlockEntity((processor, context) -> processor, CPU_ENTITY);
		RedPowerDisks.register();
	}
}
