package com.goodoldtimes.ic2;

import java.util.Optional;

import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;

/**
 * The rubber tree's leaves: the game's leaves, which decay away from any block of
 * {@code minecraft:logs} (the rubber wood is one). 1.2.5 drew them in the birch foliage colour
 * everywhere; here the texture is already that green, so the block takes no biome tint, and the
 * leaves that sometimes fall from it are of the same fixed green.
 */
public class RubberLeavesBlock extends UntintedParticleLeavesBlock {
	/** Chance per animation tick that a leaf falls, the game's value for its leaves. */
	private static final float LEAF_PARTICLE_CHANCE = 0.01F;

	public RubberLeavesBlock(Properties properties) {
		super(LEAF_PARTICLE_CHANCE, ColorParticleOption.create(ParticleTypes.TINTED_LEAVES,
				channel(FoliageColor.FOLIAGE_BIRCH, 16), channel(FoliageColor.FOLIAGE_BIRCH, 8), channel(FoliageColor.FOLIAGE_BIRCH, 0)),
				Optional.empty(), properties);
	}

	private static float channel(int rgb, int shift) {
		return ((rgb >> shift) & 0xFF) / 255.0F;
	}
}
