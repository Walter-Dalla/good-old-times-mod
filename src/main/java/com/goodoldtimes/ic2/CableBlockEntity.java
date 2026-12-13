package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.energy.EuConductor;
import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The conductor of a cable block: the values of its block's {@link CableType}, linked through
 * every face but towards a cable of another colour. Saves {@code cable_color}, the paint kept
 * while foam covers the cable (absent = none).
 */
public class CableBlockEntity extends BlockEntity implements EuConductor {
	/** Smoke puffs over a burnt cable. */
	private static final int SMOKE_PUFFS = 8;
	private static final String COLOUR_UNDER_FOAM_TAG = "cable_color";
	private static final Codec<CableBlock.Colour> COLOUR_CODEC = StringRepresentable.fromEnum(CableBlock.Colour::values);

	private CableBlock.Colour colourUnderFoam = CableBlock.Colour.NONE;

	public CableBlockEntity(BlockPos pos, BlockState state) {
		this(Ic2.EU_CABLE, pos, state);
	}

	protected CableBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public CableType cableType() {
		return getBlockState().getBlock() instanceof CableBlock cable ? cable.type() : CableType.COPPER_CABLE;
	}

	/** The cable's paint while foam covers it ({@link CableBlock#COLOR} is then the foam's). */
	public CableBlock.Colour colourUnderFoam() {
		return colourUnderFoam;
	}

	public void setColourUnderFoam(CableBlock.Colour colour) {
		this.colourUnderFoam = colour;
		setChanged();
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		colourUnderFoam = input.read(COLOUR_UNDER_FOAM_TAG, COLOUR_CODEC).orElse(CableBlock.Colour.NONE);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (colourUnderFoam != CableBlock.Colour.NONE) {
			output.store(COLOUR_UNDER_FOAM_TAG, COLOUR_CODEC, colourUnderFoam);
		}
	}

	/** The colour that decides this cable's links ({@link CableBlock#cableColour}). */
	public CableBlock.Colour colour() {
		BlockState state = getBlockState();
		return state.hasProperty(CableBlock.COLOR) ? CableBlock.cableColour(level, worldPosition, state) : CableBlock.Colour.NONE;
	}

	/** Every face, except towards a cable whose colour does not link with this one's. */
	@Override
	public boolean emitsTo(EuSide side, EuNode receiver) {
		return linksWith(receiver);
	}

	/** As {@link #emitsTo}. */
	@Override
	public boolean acceptsFrom(EuSide side, EuNode emitter) {
		return linksWith(emitter);
	}

	private boolean linksWith(EuNode node) {
		return !(node instanceof CableBlockEntity cable) || CableBlock.linked(colour(), cable.colour());
	}

	@Override
	public double loss() {
		return cableType().loss();
	}

	@Override
	public int insulationAbsorption() {
		return cableType().insulationAbsorption();
	}

	@Override
	public int insulationBreakdown() {
		return CableType.INSULATION_BREAKDOWN;
	}

	@Override
	public int conductorBreakdown() {
		return cableType().conductorBreakdown();
	}

	/** No cable of this run loses its insulation: the breakdown is above any packet that exists. */
	@Override
	public void removeInsulation() {
	}

	/** The cable burnt: it fizzes, smokes and is gone, leaving nothing behind. */
	@Override
	public void removeConductor() {
		if (isRemoved() || !(level instanceof ServerLevel serverLevel)) {
			return;
		}
		BlockPos pos = worldPosition;
		serverLevel.removeBlock(pos, false);
		float pitch = 2.6F + (serverLevel.getRandom().nextFloat() - serverLevel.getRandom().nextFloat()) * 0.8F;
		serverLevel.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, pitch);
		for (int puff = 0; puff < SMOKE_PUFFS; puff++) {
			serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + serverLevel.getRandom().nextDouble(), pos.getY() + 1.2,
					pos.getZ() + serverLevel.getRandom().nextDouble(), 1, 0.0, 0.0, 0.0, 0.0);
		}
	}
}
