package com.goodoldtimes.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ee2.pedestal.PedestalEffects;
import com.goodoldtimes.ee2.torch.InterdictionTorchBlock;
import com.goodoldtimes.ee2.torch.InterdictionTorchBlockEntity;
import com.goodoldtimes.ee2.torch.InterdictionWallTorchBlock;
import com.goodoldtimes.ee2.torch.TorchPedestalEffect;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** Registration of the interdiction torch of Equivalent Exchange 2: standing or on a wall, one item for both. */
public final class Ee2Torch {
	private static final int LIGHT = 15;

	public static final InterdictionTorchBlock INTERDICTION_TORCH = CoreBlocks.register("interdiction_torch", InterdictionTorchBlock::new,
			properties(), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final InterdictionWallTorchBlock INTERDICTION_WALL_TORCH = CoreBlocks.register("interdiction_wall_torch",
			InterdictionWallTorchBlock::new,
			properties().overrideLootTable(INTERDICTION_TORCH.getLootTable()).overrideDescription(INTERDICTION_TORCH.getDescriptionId()),
			CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final BlockItem INTERDICTION_TORCH_ITEM = CoreItems.register("interdiction_torch",
			properties -> new StandingAndWallBlockItem(INTERDICTION_TORCH, INTERDICTION_WALL_TORCH, Direction.DOWN, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockEntityType<InterdictionTorchBlockEntity> INTERDICTION_TORCH_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("interdiction_torch"),
			FabricBlockEntityTypeBuilder.create(InterdictionTorchBlockEntity::new, INTERDICTION_TORCH, INTERDICTION_WALL_TORCH).build());

	private Ee2Torch() {
	}

	/** The original sets no hardness and no sound: broken at once, with the sound of stone. */
	private static BlockBehaviour.Properties properties() {
		return BlockBehaviour.Properties.of()
				.noCollision()
				.instabreak()
				.randomTicks()
				.lightLevel(state -> LIGHT)
				.pushReaction(PushReaction.POPPED);
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, INTERDICTION_TORCH_ITEM);
		PedestalEffects.register(INTERDICTION_TORCH_ITEM, new TorchPedestalEffect());
	}
}
