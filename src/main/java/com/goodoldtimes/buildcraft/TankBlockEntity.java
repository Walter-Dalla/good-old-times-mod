package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.factory.TankColumn;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * One tank block in the world: one cell of a {@link TankColumn}, the tanks stacked straight above
 * and below it. Every face gives the same fluid storage, which fills the whole column from its
 * bottom and empties it from its top, in whole units ({@link FluidPipeBlockEntity#DROPLETS_PER_UNIT}
 * droplets each). Saves {@code fluid} (absent when empty) and {@code amount} in units; the client
 * gets both when they changed, at most every {@link #SYNC_PERIOD} ticks.
 */
public class TankBlockEntity extends BlockEntity {
	/** Least world ticks between two syncs of a changed tank. */
	static final int SYNC_PERIOD = 20;
	private static final String FLUID_TAG = "fluid";
	private static final String AMOUNT_TAG = "amount";
	private static final long DROPLETS_PER_UNIT = FluidPipeBlockEntity.DROPLETS_PER_UNIT;

	private TankColumn.Cell<FluidVariant> cell = new TankColumn.Cell<>();
	private final CellSnapshots snapshots = new CellSnapshots();
	private final ColumnStorage storage = new ColumnStorage();
	/** Server side: the fluid or the amount changed since the last sync. */
	private boolean unsynced;
	private long lastSync = Long.MIN_VALUE;

	public TankBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftFactoryMachines.TANK_BLOCK_ENTITY, pos, state);
	}

	/** The fluid this block holds; blank when empty. */
	public FluidVariant fluid() {
		FluidVariant fluid = cell.fluid();
		return fluid == null ? FluidVariant.blank() : fluid;
	}

	/** Units this block holds, 0 to {@link TankColumn#CAPACITY}. */
	public int amount() {
		return cell.amount();
	}

	/** The storage of every face: the whole column the block stands in. */
	public Storage<FluidVariant> fluidStorage(@Nullable Direction side) {
		return storage;
	}

	/** Server ticker: sends the client the changed contents, once the sync period passed. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, TankBlockEntity tank) {
		long time = level.getGameTime();
		if (tank.unsynced && (tank.lastSync == Long.MIN_VALUE || time - tank.lastSync >= SYNC_PERIOD || time < tank.lastSync)) {
			tank.unsynced = false;
			tank.lastSync = time;
			level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
		}
	}

	/** The tank blocks of this block's column, bottom to top; only loaded blocks count. */
	private List<TankBlockEntity> column() {
		List<TankBlockEntity> tanks = new ArrayList<>();
		if (level == null) {
			tanks.add(this);
			return tanks;
		}
		BlockPos below = worldPosition.below();
		while (level.isLoaded(below) && level.getBlockEntity(below) instanceof TankBlockEntity tank) {
			tanks.add(tank);
			below = below.below();
		}
		Collections.reverse(tanks);
		tanks.add(this);
		BlockPos above = worldPosition.above();
		while (level.isLoaded(above) && level.getBlockEntity(above) instanceof TankBlockEntity tank) {
			tanks.add(tank);
			above = above.above();
		}
		return tanks;
	}

	private static List<TankColumn.Cell<FluidVariant>> cells(List<TankBlockEntity> tanks) {
		List<TankColumn.Cell<FluidVariant>> cells = new ArrayList<>(tanks.size());
		for (TankBlockEntity tank : tanks) {
			cells.add(tank.cell);
		}
		return cells;
	}

	private static void snapshot(List<TankBlockEntity> tanks, TransactionContext transaction) {
		for (TankBlockEntity tank : tanks) {
			tank.snapshots.updateSnapshots(transaction);
		}
	}

	private static int units(long droplets) {
		return (int) Math.min(droplets / DROPLETS_PER_UNIT, Integer.MAX_VALUE);
	}

	/** The column as one tank seen from outside: fills from the bottom, empties from the top. */
	private final class ColumnStorage implements SingleSlotStorage<FluidVariant> {
		@Override
		public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			int units = units(maxAmount);
			if (units <= 0) {
				return 0;
			}
			List<TankBlockEntity> tanks = column();
			List<TankColumn.Cell<FluidVariant>> cells = cells(tanks);
			int accepted = TankColumn.fill(cells, resource, units, false);
			if (accepted > 0) {
				snapshot(tanks, transaction);
				TankColumn.fill(cells, resource, accepted, true);
			}
			return accepted * DROPLETS_PER_UNIT;
		}

		@Override
		public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			int units = units(maxAmount);
			if (units <= 0) {
				return 0;
			}
			List<TankBlockEntity> tanks = column();
			List<TankColumn.Cell<FluidVariant>> cells = cells(tanks);
			TankColumn.Drained<FluidVariant> drained = TankColumn.empty(cells, units, false);
			if (drained.amount() <= 0 || !resource.equals(drained.fluid())) {
				return 0;
			}
			snapshot(tanks, transaction);
			TankColumn.empty(cells, drained.amount(), true);
			return drained.amount() * DROPLETS_PER_UNIT;
		}

		private TankColumn.Contents<FluidVariant> contents() {
			return TankColumn.contents(cells(column()));
		}

		@Override
		public boolean isResourceBlank() {
			return contents().fluid() == null;
		}

		@Override
		public FluidVariant getResource() {
			FluidVariant fluid = contents().fluid();
			return fluid == null ? FluidVariant.blank() : fluid;
		}

		@Override
		public long getAmount() {
			return contents().amount() * DROPLETS_PER_UNIT;
		}

		@Override
		public long getCapacity() {
			return contents().capacity() * DROPLETS_PER_UNIT;
		}
	}

	/** This block's cell, for a transaction to roll back to. */
	private final class CellSnapshots extends SnapshotParticipant<TankColumn.Cell<FluidVariant>> {
		@Override
		protected TankColumn.Cell<FluidVariant> createSnapshot() {
			return new TankColumn.Cell<>(cell.fluid(), cell.amount());
		}

		@Override
		protected void readSnapshot(TankColumn.Cell<FluidVariant> snapshot) {
			cell = snapshot;
		}

		@Override
		protected void onFinalCommit() {
			unsynced = true;
			setChanged();
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		FluidVariant fluid = input.read(FLUID_TAG, FluidVariant.CODEC).filter(variant -> !variant.isBlank()).orElse(null);
		cell = new TankColumn.Cell<>(fluid, input.getIntOr(AMOUNT_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		FluidVariant fluid = cell.fluid();
		if (fluid != null) {
			output.store(FLUID_TAG, FluidVariant.CODEC, fluid);
		}
		output.putInt(AMOUNT_TAG, cell.amount());
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** The fluid and the amount: all that is saved. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}
}
