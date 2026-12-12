package com.goodoldtimes.buildcraft;

import java.util.EnumMap;
import java.util.Map;

import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * The pipes of BuildCraft Transport 3.1.5 in the world: one block and item per {@link PipeKind},
 * under the kind's id, and the pipe waterproof item.
 * Called last from {@link BuildCraft#register()}.
 */
public final class BuildCraftTransport {
	private static final Map<PipeKind, GenericPipeBlock> BLOCKS = new EnumMap<>(PipeKind.class);
	private static final Map<PipeKind, BlockItem> ITEMS = new EnumMap<>(PipeKind.class);

	static {
		for (PipeKind kind : PipeKind.values()) {
			GenericPipeBlock block = CoreBlocks.register(kind.id(), properties -> new GenericPipeBlock(kind, properties),
					pipeProperties(), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
			BLOCKS.put(kind, block);
			ITEMS.put(kind, CoreItems.register(kind.id(), properties -> new BlockItem(block, properties),
					new Item.Properties().useBlockDescriptionPrefix()));
		}
	}

	/** Made from green dye; above a transport pipe it makes the waterproof pipe of the same material. */
	public static final Item PIPE_WATERPROOF = CoreItems.register("pipe_waterproof", Item::new, new Item.Properties());

	private BuildCraftTransport() {
	}

	static void register() {
		for (PipeKind kind : PipeKind.values()) {
			CoreCreativeTab.add(ITEMS.get(kind));
		}
		CoreCreativeTab.add(PIPE_WATERPROOF);
	}

	public static GenericPipeBlock block(PipeKind kind) {
		return BLOCKS.get(kind);
	}

	public static BlockItem item(PipeKind kind) {
		return ITEMS.get(kind);
	}

	/**
	 * The pipe of 3.1.5: glass, with no hardness set, so broken at once by hand; not a full cube, so
	 * it hides none of its neighbours' faces and carries no redstone through it.
	 */
	private static BlockBehaviour.Properties pipeProperties() {
		return BlockBehaviour.Properties.of()
				.instabreak()
				.sound(BlockSoundSets.GLASS)
				.noOcclusion()
				.isRedstoneConductor((state, level, pos) -> false);
	}
}
