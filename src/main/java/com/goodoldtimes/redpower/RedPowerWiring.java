package com.goodoldtimes.redpower;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** RedPower 2's wires and cables. */
public final class RedPowerWiring {
	/** It has no item of its own: each wire is one. */
	public static final WireBlock WIRE_BLOCK = CoreBlocks.register("redpower_wire", WireBlock::new,
			BlockBehaviour.Properties.of().strength(0.1F).noOcclusion().dynamicShape(), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);

	public static final BlockEntityType<WireBlockEntity> WIRE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("redpower_wire"), FabricBlockEntityTypeBuilder.create(WireBlockEntity::new, WIRE_BLOCK).build());

	private RedPowerWiring() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(WireWorld::endOfTick);
		// Not CHUNK_LOAD: a chunk that comes back before it was saved does not send it.
		ServerChunkEvents.FULL_CHUNK_STATUS_CHANGE.register((level, chunk, before, now) -> {
			if (before == FullChunkStatus.INACCESSIBLE) {
				WireWorld.of(level).noteArrived(chunk.getPos());
			} else if (now == FullChunkStatus.INACCESSIBLE) {
				WireWorld.of(level).noteGone(chunk.getPos());
			}
		});
		ServerLevelEvents.UNLOAD.register((server, level) -> WireWorld.forget(level));
		RedPowerWires.register();
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, GoodOldTimes.id("redpower_jacket"), JacketRecipe.SERIALIZER);
	}
}
