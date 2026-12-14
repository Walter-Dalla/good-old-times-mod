package com.goodoldtimes.buildcraft;

import java.util.List;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.factory.DigKind;
import com.goodoldtimes.buildcraft.factory.MachineOutput;
import com.goodoldtimes.buildcraft.factory.MiningWellRule;
import com.goodoldtimes.buildcraft.gate.GateMachine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The mining well in the world: its MJ store, found by the MJ lookup on every face, and the
 * {@link MiningWellRule} the store runs each server tick over the column below the well. Only
 * the stored MJ is saved; the stop mark starts over on load.
 */
public class MiningWellBlockEntity extends BlockEntity implements GateMachine {
	private final MjBuffer buffer = MiningWellRule.newBuffer();
	private final MiningWellRule rule = new MiningWellRule();
	private final MjReceiver receiver = FactoryMachine.receiver(buffer, rule::powerRequest);

	public MiningWellBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftFactory.MINING_WELL_BLOCK_ENTITY, pos, state);
	}

	/** What the MJ lookup finds on every face: the store, asking power pipes for MJ only while digging. */
	public MjReceiver mjReceiver() {
		return receiver;
	}

	public MiningWellRule rule() {
		return rule;
	}

	/** The machine triggers: active until the well meets its stop ({@link MiningWellRule#digging()}). */
	@Override
	public boolean gateActive() {
		return rule.digging();
	}

	public MjBuffer buffer() {
		return buffer;
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, MiningWellBlockEntity well) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		float before = well.buffer.stored();
		MachineOutput<ItemStack> output = FactoryMachine.output(serverLevel);
		MachineOutput.Site<ItemStack> site = FactoryMachine.site(serverLevel, pos);
		Shaft shaft = new Shaft(serverLevel, pos);
		well.buffer.tick(level.getGameTime(), () -> well.rule.work(well.buffer, pos.getY(), shaft, stack -> output.deliver(site, stack)));
		if (well.buffer.stored() != before) {
			well.setChanged();
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		FactoryMachine.loadMj(input, buffer);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		FactoryMachine.saveMj(output, buffer);
	}

	/** The column under the well at {@code wellPos}, by height. */
	private record Shaft(ServerLevel level, BlockPos wellPos) implements MiningWellRule.Shaft<ItemStack> {
		private BlockPos at(int y) {
			return new BlockPos(wellPos.getX(), y, wellPos.getZ());
		}

		@Override
		public boolean isPipe(int y) {
			return level.getBlockState(at(y)).is(BuildCraftFactory.MINING_PIPE);
		}

		@Override
		public boolean belowWorld(int y) {
			return y < level.getMinY();
		}

		@Override
		public boolean blocking(int y) {
			return FactoryMachine.digKind(level, at(y)) == DigKind.BLOCKING;
		}

		@Override
		public List<ItemStack> drops(int y) {
			BlockPos pos = at(y);
			return level.getBlockState(pos).isAir() ? List.of() : FactoryMachine.drops(level, pos);
		}

		@Override
		public void placePipe(int y) {
			level.setBlock(at(y), BuildCraftFactory.MINING_PIPE.defaultBlockState(), Block.UPDATE_ALL);
		}
	}
}
