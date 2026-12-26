package com.goodoldtimes.redpower;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.GenericPipeBlockEntity;
import com.goodoldtimes.redpower.machine.TubeItem;
import com.goodoldtimes.redpower.machine.TubeWorld;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

/** The game's level as the rule of the tubes asks about it, one cell at a time. It never loads a chunk: a cell of one that is not there is empty. */
final class TubeLevel implements TubeWorld<BlockPos, ItemStack> {
	private static final double THROWN_SPEED = 0.3;
	private static final int PICKUP_DELAY = 10;

	private final Level level;

	TubeLevel(Level level) {
		this.level = level;
	}

	/** Whether what is at a cell can be read; of a double chest, both halves have to be there. */
	boolean isThere(BlockPos cell) {
		if (!LoadedLevel.isThere(level, cell)) {
			return false;
		}
		BlockState state = level.getBlockState(cell);
		return !(state.getBlock() instanceof ChestBlock) || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE
				|| LoadedLevel.isThere(level, ChestBlock.getConnectedBlockPos(cell, state));
	}

	@Override
	public BlockPos beyond(BlockPos cell, int side) {
		return cell.relative(Direction.from3DDataValue(side));
	}

	// ---- the port at a cell ----

	private @Nullable TubePort port(BlockPos cell) {
		return LoadedLevel.isThere(level, cell) ? TubePort.LOOKUP.find(level, cell, null) : null;
	}

	@Override
	public int sides(BlockPos cell) {
		TubePort port = port(cell);
		return port == null ? 0 : port.sides();
	}

	@Override
	public int tubeClass(BlockPos cell) {
		TubePort port = port(cell);
		return port == null ? 0 : port.tubeClass();
	}

	@Override
	public boolean routes(BlockPos cell) {
		TubePort port = port(cell);
		return port != null && port.routes();
	}

	private static TubePort.Travel travel(TubeItem<ItemStack> item) {
		TubePort.Travel travel = new TubePort.Travel();
		travel.stack = item.stack;
		travel.colour = item.colour;
		travel.power = item.power;
		travel.mode = item.mode;
		return travel;
	}

	/**
	 * A tube in a chunk that is loaded and does not tick says no: it would keep whatever it is given. In the original a
	 * loaded chunk ticks, and past it there is nothing. An inventory there still takes items.
	 */
	@Override
	public boolean canEnter(BlockPos cell, int side, int mode, TubeItem<ItemStack> item) {
		TubePort port = port(cell);
		return port != null && port.canEnter(side, mode, travel(item)) && (!port.routes() || ticks(cell));
	}

	/** What the game asks before it ticks a block entity. */
	private boolean ticks(BlockPos cell) {
		return !(level instanceof ServerLevel server) || server.shouldTickBlocksAt(cell);
	}

	@Override
	public boolean enter(BlockPos cell, int side, int mode, TubeItem<ItemStack> item) {
		TubePort port = port(cell);
		if (port == null) {
			return false;
		}
		TubePort.Travel travel = travel(item);
		boolean taken = port.enter(side, mode, travel);
		item.stack = travel.stack;
		return taken;
	}

	@Override
	public int weight(BlockPos cell, int side, int mode) {
		TubePort port = port(cell);
		return port == null ? 0 : port.weight(side, mode);
	}

	// ---- the inventory at a cell ----

	/**
	 * Whether the cell has a pipe of BuildCraft or of Logistics Pipes. In the original these are inventories of size 0, which
	 * a tube joins and puts nothing into; here an item pipe would take a stack.
	 */
	private boolean isPipe(BlockPos cell) {
		return isThere(cell) && level.getBlockEntity(cell) instanceof GenericPipeBlockEntity;
	}

	private @Nullable Storage<ItemVariant> storage(BlockPos cell, int side) {
		return isThere(cell) && !isPipe(cell) ? ItemStorage.SIDED.find(level, cell, Direction.from3DDataValue(side)) : null;
	}

	@Override
	public boolean showsSlot(BlockPos cell, int side) {
		if (isPipe(cell)) {
			return true;
		}
		Storage<ItemVariant> storage = storage(cell, side);
		// One that only takes has no slot to look into.
		return storage != null && (storage.supportsInsertion() || storage.iterator().hasNext());
	}

	@Override
	public boolean hasRoom(BlockPos cell, int side, ItemStack stack) {
		Storage<ItemVariant> storage = stack.isEmpty() ? null : storage(cell, side);
		return storage != null && StorageUtil.simulateInsert(storage, ItemVariant.of(stack), stack.getCount(), Transaction.getCurrentUnsafe()) > 0;
	}

	@Override
	public boolean fill(BlockPos cell, int side, ItemStack stack) {
		Storage<ItemVariant> storage = storage(cell, side);
		if (storage == null) {
			return false;
		}
		if (!stack.isEmpty()) {
			try (Transaction transaction = Transaction.openOuter()) {
				long taken = storage.insert(ItemVariant.of(stack), stack.getCount(), transaction);
				transaction.commit();
				stack.shrink((int) taken);
			}
		}
		return stack.isEmpty();
	}

	// ---- what the flow does ----

	@Override
	public void hand(BlockPos cell, TubeItem<ItemStack> item) {
		if (TubePort.LOOKUP.find(level, cell, null) instanceof TubeCore tube) {
			tube.add(item);
		} else {
			throw new IllegalStateException("only a tube routes, and there is none at " + cell);
		}
	}

	@Override
	public void throwUp(BlockPos cell, ItemStack stack) {
		if (stack.isEmpty()) {
			return;
		}
		BlockPos above = cell.above();
		ItemEntity thrown = new ItemEntity(level, above.getX() + 0.5, above.getY() + 0.5, above.getZ() + 0.5, stack, 0, THROWN_SPEED, 0);
		thrown.setPickUpDelay(PICKUP_DELAY);
		level.addFreshEntity(thrown);
	}
}
