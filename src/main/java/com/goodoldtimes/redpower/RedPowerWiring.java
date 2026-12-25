package com.goodoldtimes.redpower;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** RedPower 2's wires and cables. */
public final class RedPowerWiring {
	/** It has no item of its own: each wire is one. */
	public static final WireBlock WIRE_BLOCK = CoreBlocks.register("redpower_wire", WireBlock::new,
			BlockBehaviour.Properties.of().strength(0.1F).noOcclusion().dynamicShape().noLootTable(), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);

	public static final BlockEntityType<WireBlockEntity> WIRE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("redpower_wire"), FabricBlockEntityTypeBuilder.create(WireBlockEntity::new, WIRE_BLOCK).build());

	private RedPowerWiring() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(WireWorld::endOfTick);
		ServerLevelEvents.UNLOAD.register((server, level) -> WireWorld.forget(level));
	}
}
