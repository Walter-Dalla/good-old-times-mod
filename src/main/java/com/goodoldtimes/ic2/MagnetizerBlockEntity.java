package com.goodoldtimes.ic2;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.ic2.device.SmallDeviceRules;
import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSink;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The magnetizer ({@code docs/modpack/industrialcraft-2-aparelhos.md} § Magnetizador), over
 * {@link SmallDeviceRules.Magnetizer}: fills {@link IronFenceBlock#POWER} of the iron fence columns
 * right below and above it. A sink of the EU network on every face; a packet above
 * {@link SmallDeviceRules.Magnetizer#MAX_INPUT} blows it up. Saves {@code energy}.
 */
public class MagnetizerBlockEntity extends BlockEntity implements EuSink, MachineBlock.Ticking {
	private static final String ENERGY_TAG = "energy";

	private final SmallDeviceRules.Magnetizer rule = new SmallDeviceRules.Magnetizer();

	public MagnetizerBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Devices.MAGNETIZER_ENTITY, pos, state);
	}

	public SmallDeviceRules.Magnetizer rule() {
		return rule;
	}

	@Override
	public void serverTick(ServerLevel level) {
		if (!rule.due()) {
			return;
		}
		List<BlockPos> belowAt = column(level, Direction.DOWN);
		List<BlockPos> aboveAt = column(level, Direction.UP);
		int[] below = powers(level, belowAt);
		int[] above = powers(level, aboveAt);
		int before = rule.energy();
		if (rule.pass(below, above)) {
			write(level, belowAt, below);
			write(level, aboveAt, above);
		}
		if (rule.energy() != before) {
			setChanged();
		}
	}

	/** The iron fences in a row from the block next to the magnetizer towards {@code direction}, at most the rule's reach. */
	private List<BlockPos> column(ServerLevel level, Direction direction) {
		List<BlockPos> fences = new ArrayList<>();
		BlockPos at = worldPosition.relative(direction);
		while (fences.size() < SmallDeviceRules.Magnetizer.REACH && level.isInsideBuildHeight(at)
				&& level.getBlockState(at).is(Ic2Construction.IRON_FENCE)) {
			fences.add(at);
			at = at.relative(direction);
		}
		return fences;
	}

	private static int[] powers(ServerLevel level, List<BlockPos> fences) {
		int[] powers = new int[fences.size()];
		for (int i = 0; i < powers.length; i++) {
			powers[i] = level.getBlockState(fences.get(i)).getValue(IronFenceBlock.POWER);
		}
		return powers;
	}

	private static void write(ServerLevel level, List<BlockPos> fences, int[] powers) {
		for (int i = 0; i < powers.length; i++) {
			BlockState state = level.getBlockState(fences.get(i));
			if (state.getValue(IronFenceBlock.POWER) != powers[i]) {
				level.setBlock(fences.get(i), state.setValue(IronFenceBlock.POWER, powers[i]), Block.UPDATE_CLIENTS);
			}
		}
	}

	@Override
	public boolean emitsTo(EuSide side, EuNode receiver) {
		return false;
	}

	@Override
	public boolean acceptsFrom(EuSide side, EuNode emitter) {
		return true;
	}

	@Override
	public boolean demands() {
		return rule.demands();
	}

	@Override
	public int inject(EuSide from, int amount) {
		if (SmallDeviceRules.Magnetizer.explodes(amount)) {
			if (!isRemoved() && level instanceof ServerLevel serverLevel) {
				Ic2Energy.explodeMachine(serverLevel, worldPosition);
			}
			return 0;
		}
		int rest = rule.inject(amount);
		setChanged();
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
