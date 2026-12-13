package com.goodoldtimes.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.brew.BarrelRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The booze barrel's contents: a {@link BarrelRule}, aged once per server tick and saved field by
 * field. The same fields go to the client after each fill, draw or treetap change, so it can tell
 * a refused fill beforehand; the age it sees is the one of the last change.
 */
public class BarrelBlockEntity extends BlockEntity {
	private BarrelRule rule = new BarrelRule();

	public BarrelBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Brewing.BARREL_ENTITY, pos, state);
	}

	public BarrelRule rule() {
		return rule;
	}

	/** Replaces the contents, as a barrel item put down does. */
	public void setRule(BarrelRule rule) {
		this.rule = rule;
		changed();
	}

	/** Marks the contents changed and, on the server, sends them to the client. */
	public void changed() {
		setChanged();
		if (level != null && !level.isClientSide()) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** Ages a filled, untapped barrel by one tick. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, BarrelBlockEntity barrel) {
		if (barrel.rule.isEmpty() || barrel.rule.hasTreetap()) {
			return;
		}
		barrel.rule.tick();
		barrel.setChanged();
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		write(output);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			write(output);
			return output.buildResult();
		}
	}

	private void write(ValueOutput output) {
		output.putInt("type", rule.type());
		output.putInt("amount", rule.amount());
		output.putInt("age", rule.age());
		output.putBoolean("detailed", rule.detailed());
		output.putInt("treetap_side", rule.treetapSide());
		output.putInt("wheat", rule.wheat());
		output.putInt("hops", rule.hops());
		output.putInt("solid_ratio", rule.solidRatio());
		output.putInt("hops_ratio", rule.hopsRatio());
		output.putInt("time_ratio", rule.timeRatio());
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		rule = BarrelRule.restore(input.getIntOr("type", BarrelRule.EMPTY), input.getIntOr("amount", 0),
				input.getIntOr("age", 0), input.getBooleanOr("detailed", true), input.getIntOr("treetap_side", 0),
				input.getIntOr("wheat", 0), input.getIntOr("hops", 0), input.getIntOr("solid_ratio", 0),
				input.getIntOr("hops_ratio", 0), input.getIntOr("time_ratio", 0));
	}
}
