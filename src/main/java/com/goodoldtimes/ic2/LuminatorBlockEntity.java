package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.device.SmallDeviceRules;
import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSink;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The energy of a luminator ({@code docs/modpack/industrialcraft-2-aparelhos.md} § Luminador),
 * over {@link SmallDeviceRules.Luminator}: lit while it holds energy, one EU less every four ticks.
 * A sink of the EU network that takes energy only from a cable, and only through its back face (the
 * one against its support); a packet above {@link SmallDeviceRules.Luminator#MAX_INPUT} pops it.
 * Saves {@code energy}.
 */
public class LuminatorBlockEntity extends BlockEntity implements EuSink {
	private static final String ENERGY_TAG = "energy";

	private final SmallDeviceRules.Luminator rule = new SmallDeviceRules.Luminator();

	public LuminatorBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Devices.LUMINATOR_ENTITY, pos, state);
	}

	public SmallDeviceRules.Luminator rule() {
		return rule;
	}

	void serverTick(ServerLevel level) {
		if (!getBlockState().getValue(LuminatorBlock.LIT)) {
			return;
		}
		int before = rule.energy();
		rule.tick();
		if (rule.energy() != before) {
			setChanged();
		}
		showLight(level);
	}

	/** Adds what an electric item gave and lights the lamp. */
	void charge(int amount) {
		if (amount <= 0) {
			return;
		}
		rule.charge(amount);
		setChanged();
		if (level instanceof ServerLevel serverLevel) {
			showLight(serverLevel);
		}
	}

	/** Sets {@link LuminatorBlock#LIT} on the block when it differs from the energy. */
	private void showLight(ServerLevel level) {
		BlockState state = getBlockState();
		if (state.getValue(LuminatorBlock.LIT) != rule.lit()) {
			level.setBlock(worldPosition, state.setValue(LuminatorBlock.LIT, rule.lit()), Block.UPDATE_ALL);
		}
	}

	@Override
	public boolean emitsTo(EuSide side, EuNode receiver) {
		return false;
	}

	/** Only a cable, and only the one behind the lamp. */
	@Override
	public boolean acceptsFrom(EuSide side, EuNode emitter) {
		return emitter instanceof CableBlockEntity
				&& side == Ic2Energy.euSide(getBlockState().getValue(LuminatorBlock.FACING).getOpposite());
	}

	@Override
	public boolean demands() {
		return rule.demands();
	}

	@Override
	public int inject(EuSide from, int amount) {
		if (SmallDeviceRules.Luminator.pops(amount)) {
			if (!isRemoved() && level instanceof ServerLevel serverLevel) {
				serverLevel.removeBlock(worldPosition, false);
				Ic2Explosives.explode(serverLevel, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
						SmallDeviceRules.Luminator.EXPLOSION_POWER, SmallDeviceRules.Luminator.EXPLOSION_DROP_RATE);
			}
			return 0;
		}
		int rest = rule.inject(amount);
		setChanged();
		if (level instanceof ServerLevel serverLevel) {
			showLight(serverLevel);
		}
		return rest;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		rule.setEnergy(input.getIntOr(ENERGY_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(ENERGY_TAG, rule.energy());
	}
}
