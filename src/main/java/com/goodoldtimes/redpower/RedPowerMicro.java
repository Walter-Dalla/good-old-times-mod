package com.goodoldtimes.redpower;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.micro.MicroMaterials;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** RedPower 2: the microblocks, one block and one item for every shape and material. */
public final class RedPowerMicro {
	/** What a {@code microblock} item is. */
	public static final DataComponentType<MicroPart> PART = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("microblock"), DataComponentType.<MicroPart>builder()
					.persistent(MicroPart.CODEC).networkSynchronized(MicroPart.STREAM_CODEC).build());

	/** It has no item of its own: its parts are the items. */
	public static final MicroHostBlock BLOCK = CoreBlocks.register("microblock", MicroHostBlock::new,
			BlockBehaviour.Properties.of().strength(0.1F).noOcclusion().dynamicShape(), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);

	public static final MicroItem ITEM = CoreItems.register("microblock", MicroItem::new, new Item.Properties());

	public static final BlockEntityType<MicroHostBlockEntity> PARTS = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("microblock"), FabricBlockEntityTypeBuilder.create(MicroHostBlockEntity::new, BLOCK).build());

	private RedPowerMicro() {
	}

	/** Items of a shape in a material ({@link MicroMaterials.Material#id}). */
	public static ItemStack stack(Micro.Shape shape, String material, int count) {
		ItemStack stack = new ItemStack(ITEM, count);
		stack.set(PART, new MicroPart(shape, material));
		return stack;
	}

	/** Every shape in every material, in the order of the two tables. Not before the game has its registries. */
	private static List<ItemStack> all() {
		List<ItemStack> stacks = new ArrayList<>();
		for (MicroMaterials.Material material : MicroMaterials.all()) {
			for (Micro.Shape shape : Micro.SHAPES) {
				stacks.add(stack(shape, material.id(), 1));
			}
		}
		return stacks;
	}

	static void register() {
		CoreCreativeTab.addSearchOnly(CoreCreativeTab.Tab.REDPOWER_CORE, RedPowerMicro::all);
		MicroBreaking.register();
		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, level) -> {
			if (blockEntity instanceof MicroHostBlockEntity host) {
				host.loadedInto();
			}
		});
		ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((blockEntity, level) -> {
			if (blockEntity instanceof MicroHostBlockEntity host) {
				host.unloadedFrom(level);
			}
		});
	}
}
