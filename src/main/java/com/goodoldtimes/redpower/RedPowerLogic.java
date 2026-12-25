package com.goodoldtimes.redpower;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** RedPower 2's logic gates. */
public final class RedPowerLogic {
	/** It has no item of its own: each kind of gate is one. */
	public static final GateBlock GATE_BLOCK = CoreBlocks.register("redpower_gate", GateBlock::new,
			BlockBehaviour.Properties.of().strength(0.1F).noOcclusion().dynamicShape(), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);

	public static final BlockEntityType<GateBlockEntity> GATE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("redpower_gate"), FabricBlockEntityTypeBuilder.create(GateBlockEntity::new, GATE_BLOCK).build());

	private RedPowerLogic() {
	}

	public static void register() {
		RedPowerClock.register();
		GatePayloads.register();
		RedPowerGates.register();
	}
}
