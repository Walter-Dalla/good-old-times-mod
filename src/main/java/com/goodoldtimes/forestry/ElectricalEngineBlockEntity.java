package com.goodoldtimes.forestry;

import java.util.Objects;

import com.goodoldtimes.forestry.energy.ElectricalEngineRule;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSink;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The electrical engine in the world: a node of the EU network that takes EU on every face and
 * sends none, under its own block entity type ({@link ForestryEnergy#ELECTRICAL_ENGINE_BLOCK_ENTITY}:
 * the network announces a node by its class). It asks for and takes EU only while the block has a
 * redstone signal, as its rule says, and never explodes, whatever the packet. A battery used on it
 * fills its store further. Saves its EU store as {@code eu}, besides the keys every engine saves.
 */
public class ElectricalEngineBlockEntity extends ForestryEngineBlockEntity implements EuSink {
	/** The battery drain works as a sink of this tier, the battery's own limit ignored. */
	public static final int BATTERY_TIER = 2;
	private static final String EU_TAG = "eu";

	public ElectricalEngineBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryEnergy.ELECTRICAL_ENGINE_BLOCK_ENTITY, pos, state);
	}

	private ElectricalEngineRule electrical() {
		return (ElectricalEngineRule) rule();
	}

	private boolean powered() {
		return level != null && level.hasNeighborSignal(worldPosition);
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
		return electrical().demands(powered());
	}

	@Override
	public int inject(EuSide from, int amount) {
		int before = electrical().eu();
		int rest = electrical().inject(amount, powered());
		if (!isRemoved() && electrical().eu() != before) {
			setChanged();
		}
		return rest;
	}

	/** A battery used on the engine: drained as a tier-2 sink, up to what the store has room for. */
	public void drainBattery(ItemStack battery) {
		int before = electrical().eu();
		electrical().drainBattery(space -> Ic2Electric.discharge(battery, space, BATTERY_TIER, true, false));
		if (electrical().eu() != before) {
			setChanged();
		}
	}

	@Override
	protected int savedState() {
		return Objects.hash(super.savedState(), electrical().eu());
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		electrical().setEu(input.getIntOr(EU_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(EU_TAG, electrical().eu());
	}
}
