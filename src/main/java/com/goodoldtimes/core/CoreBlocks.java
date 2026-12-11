package com.goodoldtimes.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * The one way a recreated mod registers a block: the id, the registration and the tool that mines
 * it. The datagen reads {@link #mined()} to write the mining tags; the block item stays with
 * {@link CoreItems#register}.
 */
public final class CoreBlocks {
	/** Tool that mines the block fast (and, with {@code requiresCorrectToolForDrops}, the one that drops it). */
	public enum Tool { PICKAXE, AXE, SHOVEL, HOE, NONE }

	/** Lowest tool tier that drops the block; {@code ANY} = any tier of the tool. */
	public enum Tier { ANY, STONE, IRON, DIAMOND }

	/** A registered block with its mining tool and tier. */
	public record Mined(Block block, Tool tool, Tier tier) {
	}

	private static final List<Mined> MINED = new ArrayList<>();

	private CoreBlocks() {
	}

	/**
	 * Registers a block under {@code good-old-times:<path>}; the id is set on the properties first,
	 * and the block is recorded with its tool and tier for the mining tags.
	 */
	public static <T extends Block> T register(String path, Function<BlockBehaviour.Properties, T> factory,
			BlockBehaviour.Properties properties, Tool tool, Tier tier) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, GoodOldTimes.id(path));
		T block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
		MINED.add(new Mined(block, tool, tier));
		return block;
	}

	/** Every block registered through {@link #register}, in registration order. */
	public static List<Mined> mined() {
		return List.copyOf(MINED);
	}

	/** Forces the static registration of the core blocks (none yet). */
	static void init() {
	}
}
