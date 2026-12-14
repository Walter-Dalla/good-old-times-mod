package com.goodoldtimes.buildcraft;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.factory.LiquidPumpRule;
import com.goodoldtimes.buildcraft.gate.GateMachine;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The pump in the world: ties a {@link LiquidPumpRule} to the level. The rule's own MJ store is
 * what the MJ lookup finds on every face, and the rule ticks that store itself. A fluid cell is a
 * {@link LiquidBlock} at any level of its fluid; only its source is taken, and taking it leaves
 * air. What the pump holds goes to the fluid storages of its six neighbours, in whole units
 * ({@link FluidPipeBlockEntity#DROPLETS_PER_UNIT} droplets each). The pump keeps no chunk loaded:
 * a cell or a neighbour that is not loaded is neither read nor changed.
 * <p>
 * Saves {@code mj}, {@code internal} (units held), {@code fluid} (absent while none is held),
 * {@code aimY} and {@code tubeY}. The client gets the tube's height when it moved by
 * {@link #TUBE_SYNC_STEP} since the last sync or reached its aim.
 */
public class FactoryPumpBlockEntity extends BlockEntity implements GateMachine {
	/** Blocks the tube moves between two syncs on its way down. */
	static final double TUBE_SYNC_STEP = 0.1;
	private static final String INTERNAL_TAG = "internal";
	private static final String FLUID_TAG = "fluid";
	private static final String AIM_TAG = "aimY";
	private static final String TUBE_TAG = "tubeY";
	private static final long DROPLETS_PER_UNIT = FluidPipeBlockEntity.DROPLETS_PER_UNIT;

	private final LiquidPumpRule<Fluid> rule;
	private final MjReceiver receiver;
	/** Server side: the tube height the client was last sent. */
	private double syncedTube;

	public FactoryPumpBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftFactoryMachines.PUMP_BLOCK_ENTITY, pos, state);
		this.rule = new LiquidPumpRule<>(pos.getX(), pos.getY(), pos.getZ());
		this.receiver = FactoryMachine.receiver(rule.store(), rule.store()::powerRequest);
		this.syncedTube = rule.tubeY();
	}

	/** What the MJ lookup finds on every face: the rule's store. */
	public MjReceiver mjReceiver() {
		return receiver;
	}

	/** The rule (gametests read it). */
	public LiquidPumpRule<Fluid> rule() {
		return rule;
	}

	/** The machine triggers: the pump always reads active, as in the original. */
	@Override
	public boolean gateActive() {
		return true;
	}

	/** The height of the tube's lower end, for the renderer. */
	public double tubeY() {
		return rule.tubeY();
	}

	/** Server ticker: one tick of the rule over the cells around the pump and its six neighbours. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, FactoryPumpBlockEntity pump) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		LiquidPumpRule<Fluid> rule = pump.rule;
		int before = pump.savedState();
		rule.tick(level.getGameTime(), new Cells(serverLevel), new Neighbours(serverLevel, pos));
		if (pump.savedState() != before) {
			pump.setChanged();
		}
		double tube = rule.tubeY();
		boolean arrived = tube - rule.aimY() <= LiquidPumpRule.TUBE_STEP;
		if (tube != pump.syncedTube && (Math.abs(tube - pump.syncedTube) >= TUBE_SYNC_STEP || arrived)) {
			pump.syncedTube = tube;
			level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
		}
	}

	/** A digest of what is saved, to mark the block changed only when it moved. */
	private int savedState() {
		return Objects.hash(rule.store().stored(), rule.tubeY(), rule.aimY(), rule.internal(), rule.fluid());
	}

	/** The cells of the level as the rule reads and changes them; a cell not loaded is nothing. */
	private record Cells(ServerLevel level) implements LiquidPumpRule.Level<Fluid> {
		private @Nullable BlockState loaded(int x, int y, int z) {
			BlockPos pos = new BlockPos(x, y, z);
			return level.isLoaded(pos) ? level.getBlockState(pos) : null;
		}

		@Override
		public @Nullable Fluid fluid(int x, int y, int z) {
			BlockState state = loaded(x, y, z);
			if (state == null || !(state.getBlock() instanceof LiquidBlock) || state.getFluidState().isEmpty()) {
				return null;
			}
			return state.getFluidState().getType();
		}

		@Override
		public boolean source(int x, int y, int z) {
			BlockState state = loaded(x, y, z);
			return state != null && state.getBlock() instanceof LiquidBlock && state.getFluidState().isSource();
		}

		@Override
		public boolean air(int x, int y, int z) {
			BlockState state = loaded(x, y, z);
			return state != null && state.isAir();
		}

		@Override
		public void remove(int x, int y, int z) {
			BlockPos pos = new BlockPos(x, y, z);
			if (level.isLoaded(pos)) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
		}

		@Override
		public int minY() {
			return level.getMinY();
		}
	}

	/** The fluid storages beside the pump; a neighbour not loaded takes nothing. */
	private record Neighbours(ServerLevel level, BlockPos pos) implements LiquidPumpRule.Outlet<Fluid> {
		@Override
		public int accept(MjSide side, Fluid fluid, int amount) {
			Direction direction = Direction.values()[side.ordinal()];
			BlockPos neighbour = pos.relative(direction);
			if (amount <= 0 || !level.isLoaded(neighbour)) {
				return 0;
			}
			Storage<FluidVariant> storage = FluidStorage.SIDED.find(level, neighbour, direction.getOpposite());
			return storage == null ? 0 : insertWhole(storage, FluidVariant.of(fluid), amount);
		}

		/** Inserts at most {@code units} whole units: a storage that takes part of a unit is asked again for the whole ones. */
		private static int insertWhole(Storage<FluidVariant> storage, FluidVariant fluid, int units) {
			int whole;
			try (Transaction transaction = Transaction.openOuter()) {
				long inserted = storage.insert(fluid, units * DROPLETS_PER_UNIT, transaction);
				whole = (int) (inserted / DROPLETS_PER_UNIT);
				if (inserted == whole * DROPLETS_PER_UNIT) {
					transaction.commit();
					return whole;
				}
			}
			if (whole == 0) {
				return 0;
			}
			try (Transaction transaction = Transaction.openOuter()) {
				if (storage.insert(fluid, whole * DROPLETS_PER_UNIT, transaction) != whole * DROPLETS_PER_UNIT) {
					return 0;
				}
				transaction.commit();
				return whole;
			}
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		FactoryMachine.loadMj(input, rule.store());
		Fluid fluid = input.read(FLUID_TAG, BuiltInRegistries.FLUID.byNameCodec()).filter(read -> read != Fluids.EMPTY).orElse(null);
		rule.load(input.getDoubleOr(TUBE_TAG, worldPosition.getY()), input.getIntOr(AIM_TAG, worldPosition.getY()), fluid,
				input.getIntOr(INTERNAL_TAG, 0));
		syncedTube = rule.tubeY();
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		FactoryMachine.saveMj(output, rule.store());
		output.putInt(INTERNAL_TAG, rule.internal());
		Fluid fluid = rule.fluid();
		if (fluid != null) {
			output.store(FLUID_TAG, BuiltInRegistries.FLUID.byNameCodec(), fluid);
		}
		output.putInt(AIM_TAG, rule.aimY());
		output.putDouble(TUBE_TAG, rule.tubeY());
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** The tube's height and aim only. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			output.putInt(AIM_TAG, rule.aimY());
			output.putDouble(TUBE_TAG, rule.tubeY());
			return output.buildResult();
		}
	}
}
