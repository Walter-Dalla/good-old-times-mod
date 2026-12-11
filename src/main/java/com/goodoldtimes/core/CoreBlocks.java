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
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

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

	/**
	 * Tin ore, the one of the whole mod (the pack had IndustrialCraft 2's and RedPower 2's). Stone
	 * ore values: hardness 3, resistance 3 (1.2.5's 5 on today's scale, as for the iron ore), a stone pickaxe,
	 * the bass drum under a note block; it drops itself.
	 */
	public static final Block TIN_ORE = register("tin_ore", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(3.0F, 3.0F), Tool.PICKAXE, Tier.STONE);

	/** Block of nine tin ingots: hardness 4, resistance 4, metal sound, any pickaxe. */
	public static final Block TIN_BLOCK = register("tin_block", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.METAL)
			.requiresCorrectToolForDrops()
			.strength(4.0F, 4.0F)
			.sound(BlockSoundSets.METAL), Tool.PICKAXE, Tier.ANY);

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

	/** Forces the static registration of the core blocks above. */
	static void init() {
	}
}
