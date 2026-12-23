package com.goodoldtimes.forestry;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * One try at a wild hive. The biome is read where the try starts; the spot then moves by up to {@link #REACH} blocks
 * sideways and {@link #REACH_Y} up or down, more often a little than a lot, and gets the hive if it fits there.
 *
 * @param temperature the biome is in one of these tags; empty for any temperature
 * @param humidity the biome is in one of these tags; empty for any humidity
 * @param biomes the biome is one of these; absent for any
 */
public record HiveFeature(Block hive, List<TagKey<Biome>> temperature, List<TagKey<Biome>> humidity, Optional<HolderSet<Biome>> biomes,
		Support support) implements Feature {
	private static final Codec<List<TagKey<Biome>>> TAGS = TagKey.hashedCodec(Registries.BIOME).listOf();
	public static final MapCodec<HiveFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BuiltInRegistries.BLOCK.byNameCodec().fieldOf("hive").forGetter(HiveFeature::hive),
			TAGS.optionalFieldOf("temperature", List.of()).forGetter(HiveFeature::temperature),
			TAGS.optionalFieldOf("humidity", List.of()).forGetter(HiveFeature::humidity),
			RegistryCodecs.holderSet(Registries.BIOME).optionalFieldOf("biomes").forGetter(HiveFeature::biomes),
			Support.CODEC.fieldOf("support").forGetter(HiveFeature::support)).apply(instance, HiveFeature::new));

	/** Farthest a spot moves from where the try started, along x and z. */
	public static final int REACH = 7;
	/** The same, up or down. */
	public static final int REACH_Y = 3;

	/** What a hive needs around it. */
	public enum Support implements StringRepresentable {
		/** Under leaves other than the jungle's, with one block of air below. */
		FOREST_LEAVES,
		/** Under any leaves, with two blocks of air below. */
		JUNGLE_LEAVES,
		/** On a grass block, with air above. */
		GRASS,
		/** On sand of either colour, with air above. */
		SAND,
		/** On end stone, with air above. */
		END_STONE,
		/** In the place of a layer of snow on dirt or grass, with air above. */
		SNOW;

		public static final Codec<Support> CODEC = StringRepresentable.fromEnum(Support::values);

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	@Override
	public MapCodec<HiveFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		return livesIn(level.getBiome(origin)) && placeAt(level, moved(random, origin));
	}

	/** Whether the biome has the climate, or is one of the biomes, this hive asks for. */
	public boolean livesIn(Holder<Biome> biome) {
		return (temperature.isEmpty() || temperature.stream().anyMatch(biome::is))
				&& (humidity.isEmpty() || humidity.stream().anyMatch(biome::is))
				&& (biomes.isEmpty() || biomes.get().contains(biome));
	}

	/** The spot of a try that started at {@code origin}: the difference of two draws along each axis. */
	public static BlockPos moved(RandomSource random, BlockPos origin) {
		int x = random.nextInt(REACH + 1) - random.nextInt(REACH + 1);
		int y = random.nextInt(REACH_Y + 1) - random.nextInt(REACH_Y + 1);
		int z = random.nextInt(REACH + 1) - random.nextInt(REACH + 1);
		return origin.offset(x, y, z);
	}

	/** Puts the hive at {@code spot} if it fits there. A hive that takes the place of snow gets the snow on top. */
	public boolean placeAt(WorldGenLevel level, BlockPos spot) {
		if (!fits(support, level, spot)) {
			return false;
		}
		setBlock(level, spot, hive.defaultBlockState());
		if (support == Support.SNOW) {
			setBlock(level, spot.above(), Blocks.SNOW.defaultBlockState());
			// the grass is no longer right under snow
			BlockState ground = level.getBlockState(spot.below());
			if (ground.hasProperty(BlockStateProperties.SNOWY)) {
				setBlock(level, spot.below(), ground.setValue(BlockStateProperties.SNOWY, false));
			}
		}
		return true;
	}

	/** Whether a hive with this support fits at {@code spot}. */
	public static boolean fits(Support support, BlockGetter level, BlockPos spot) {
		BlockState here = level.getBlockState(spot);
		BlockState above = level.getBlockState(spot.above());
		BlockState below = level.getBlockState(spot.below());
		return switch (support) {
			case FOREST_LEAVES -> here.isAir() && above.is(BlockTags.LEAVES) && !above.is(Blocks.JUNGLE_LEAVES) && below.isAir();
			case JUNGLE_LEAVES -> here.isAir() && above.is(BlockTags.LEAVES) && below.isAir() && level.getBlockState(spot.below(2)).isAir();
			case GRASS -> here.isAir() && above.isAir() && below.is(Blocks.GRASS_BLOCK);
			case SAND -> here.isAir() && above.isAir() && below.is(BlockTags.SAND);
			case END_STONE -> here.isAir() && above.isAir() && below.is(Blocks.END_STONE);
			case SNOW -> here.is(Blocks.SNOW) && above.isAir() && (below.is(BlockTags.DIRT) || below.is(BlockTags.GRASS_BLOCKS));
		};
	}
}
