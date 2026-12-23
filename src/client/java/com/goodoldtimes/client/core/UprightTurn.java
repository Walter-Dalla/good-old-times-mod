package com.goodoldtimes.client.core;

import com.mojang.math.Quadrant;

import net.minecraft.client.renderer.block.dispatch.VariantMutator;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/**
 * The turn that takes an engine modelled pointing up to its facing, as the BuildCraft 3.1.5 and
 * Forestry engine renderers turned theirs: straight over, about x to north and south and about z to
 * the other facings. {@link #variant} turns the block model and {@link #rotation} the parts the
 * block entity renderer draws, the same way, so the two read their sheets in step.
 */
public final class UprightTurn {
	private UprightTurn() {
	}

	/** The turn of the parts a renderer draws, about the block's centre. */
	public static Quaternionf rotation(Direction facing) {
		return switch (facing) {
			case UP -> new Quaternionf();
			case DOWN -> new Quaternionf().rotationZ(Mth.PI);
			case NORTH -> new Quaternionf().rotationX(-Mth.HALF_PI);
			case SOUTH -> new Quaternionf().rotationX(Mth.HALF_PI);
			case WEST -> new Quaternionf().rotationZ(Mth.HALF_PI);
			case EAST -> new Quaternionf().rotationZ(-Mth.HALF_PI);
		};
	}

	/** The turn of the block model, for the block state. */
	public static VariantMutator variant(Direction facing) {
		return switch (facing) {
			case UP -> variant -> variant;
			case DOWN -> VariantMutator.Z_ROT.withValue(Quadrant.R180);
			case NORTH -> VariantMutator.X_ROT.withValue(Quadrant.R90);
			case SOUTH -> VariantMutator.X_ROT.withValue(Quadrant.R270);
			case WEST -> VariantMutator.Z_ROT.withValue(Quadrant.R270);
			case EAST -> VariantMutator.Z_ROT.withValue(Quadrant.R90);
		};
	}
}
