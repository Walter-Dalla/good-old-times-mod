package com.goodoldtimes.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.device.PumpRule;
import com.goodoldtimes.ic2.item.WrenchRule;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of the IndustrialCraft 2 mining; called from {@link Ic2#register()}. The pump: its
 * block, item and block entity type.
 */
public final class Ic2Mining {
	/** The pump: takes the water or lava source below it; drops a machine casing. */
	public static final MachineBlock PUMP = CoreBlocks.register("ic2_pump",
			properties -> new MachineBlock(PumpBlockEntity::new, properties) {
				@Override
				public WrenchRule.Target wrenchTarget() {
					return WrenchRule.Target.PUMP;
				}
			}, machineProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem PUMP_ITEM = CoreItems.register("ic2_pump",
			properties -> new MachineBlock.MachineItem(PUMP, PumpRule.MAX_INPUT, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The pump's block entity type, id {@code good-old-times:ic2_pump}. */
	public static final BlockEntityType<PumpBlockEntity> PUMP_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("ic2_pump"),
			FabricBlockEntityTypeBuilder.create(PumpBlockEntity::new, PUMP).build());

	private Ic2Mining() {
	}

	static void register() {
		CoreCreativeTab.add(PUMP_ITEM);
		Ic2Energy.EU.registerSelf(PUMP_ENTITY);
	}

	/** The machines of 1.2.5: hardness 2 (blast resistance following it), metal, dropped only when mined with a pickaxe. */
	private static BlockBehaviour.Properties machineProperties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(2.0F)
				.sound(BlockSoundSets.METAL)
				.requiresCorrectToolForDrops();
	}
}
