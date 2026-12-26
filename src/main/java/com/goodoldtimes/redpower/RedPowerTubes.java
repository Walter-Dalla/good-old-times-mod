package com.goodoldtimes.redpower;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.redpower.machine.TubeKind;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Registration of RedPower 2's three pneumatic tubes; the creative tab lists them in this order. */
public final class RedPowerTubes {
	/**
	 * It has no item of its own: each kind of tube is one. A pickaxe is what the original's machine block, whose hardness a
	 * tube has, is mined with; the resistance is the one of every block of covers.
	 */
	public static final TubeBlock TUBE_BLOCK = CoreBlocks.register("redpower_tube", TubeBlock::new,
			BlockBehaviour.Properties.of().strength(0.1F).noOcclusion().dynamicShape(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockEntityType<TubeBlockEntity> TUBE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("redpower_tube"), FabricBlockEntityTypeBuilder.create(TubeBlockEntity::new, TUBE_BLOCK).build());

	public static final TubeBlockItem PNEUMATIC_TUBE = CoreItems.register("pneumatic_tube",
			properties -> new TubeBlockItem(properties, TubeKind.PNEUMATIC), new Item.Properties());
	public static final TubeBlockItem REDSTONE_TUBE = CoreItems.register("redstone_tube",
			properties -> new TubeBlockItem(properties, TubeKind.REDSTONE), new Item.Properties());
	public static final TubeBlockItem RESTRICTION_TUBE = CoreItems.register("restriction_tube",
			properties -> new TubeBlockItem(properties, TubeKind.RESTRICTION), new Item.Properties());

	private RedPowerTubes() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_MACHINE, PNEUMATIC_TUBE, REDSTONE_TUBE, RESTRICTION_TUBE);
		TubePort.LOOKUP.registerForBlockEntity((tube, none) -> tube.port(), TUBE_ENTITY);
	}
}
