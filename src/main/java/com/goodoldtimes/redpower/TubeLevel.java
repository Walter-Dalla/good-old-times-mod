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
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;

/** The game's level as the rule of the tubes asks about it, one cell at a time. It never loads a chunk: a cell of one that is not there is empty. */
public final class TubeLevel implements TubeWorld<BlockPos, ItemStack> {
	private static final double THROWN_SPEED = 0.3;
	private static final int PICKUP_DELAY = 10;

	private final Level level;
	/** Which chunks are there, for the server's level. */
	private final @Nullable WireWorld wires;

	public TubeLevel(Level level) {
		this.level = level;
		this.wires = level instanceof ServerLevel ? WireWorld.of(level) : null;
	}

	/** Whether what is at a cell can be read; of a double chest, both halves have to be there. */
	boolean isThere(BlockPos cell) {
		LevelChunk chunk = chunkNow(cell);
		return chunk != null && isWhole(cell, chunk.getBlockState(cell));
	}

	/** Whether the other half of a double chest is there too; true for any other block. */
	private boolean isWhole(BlockPos cell, BlockState state) {
		return !(state.getBlock() instanceof ChestBlock) || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE
				|| chunkNow(ChestBlock.getConnectedBlockPos(cell, state)) != null;
	}

	@Override
	public BlockPos beyond(BlockPos cell, int side) {
		return cell.relative(Direction.from3DDataValue(side));
	}

	/** One look at the cell answers all that the rule asks of it: finding the block and its port is the dear part. */
	@Override
	public Look<ItemStack> look(BlockPos cell) {
		LevelChunk chunk = chunkNow(cell);
		if (chunk == null) {
			return NOTHING;
		}
		BlockState state = chunk.getBlockState(cell);
		return state.isAir() ? NOTHING : new Found(cell, state, state.hasBlockEntity() ? level.getBlockEntity(cell) : null);
	}

	private @Nullable LevelChunk chunkNow(BlockPos cell) {
		return wires == null ? LoadedLevel.chunkNow(level, cell)
				: wires.chunkNow(SectionPos.blockToSectionCoord(cell.getX()), SectionPos.blockToSectionCoord(cell.getZ()));
	}

	private static TubePort.Travel travel(TubeItem<ItemStack> item) {
		TubePort.Travel travel = new TubePort.Travel();
		travel.stack = item.stack;
		travel.colour = item.colour;
		travel.power = item.power;
		travel.mode = item.mode;
		return travel;
	}

	/** Air, and a cell of a chunk that is not there. */
	private static final Look<ItemStack> NOTHING = new Look<>() {
		@Override
		public int sides() {
			return 0;
		}

		@Override
		public int tubeClass() {
			return 0;
		}

		@Override
		public boolean routes() {
			return false;
		}

		@Override
		public boolean canEnter(int side, int mode, TubeItem<ItemStack> item) {
			return false;
		}

		@Override
		public int weight(int side, int mode) {
			return 0;
		}

		@Override
		public boolean showsSlot(int side) {
			return false;
		}

		@Override
		public boolean hasRoom(int side, ItemStack stack) {
			return false;
		}
	};

	/** The block of a cell, with the port that it has or not. */
	private final class Found implements Look<ItemStack> {
		private final BlockPos cell;
		private final BlockState state;
		private final @Nullable BlockEntity entity;
		private final @Nullable TubePort port;

		private Found(BlockPos cell, BlockState state, @Nullable BlockEntity entity) {
			this.cell = cell;
			this.state = state;
			this.entity = entity;
			// For a tube the lookup would answer the same.
			this.port = entity instanceof TubeBlockEntity tube ? tube.port() : TubePort.LOOKUP.find(level, cell, state, entity, null);
		}

		@Override
		public int sides() {
			return port == null ? 0 : port.sides();
		}

		@Override
		public int tubeClass() {
			return port == null ? 0 : port.tubeClass();
		}

		@Override
		public boolean routes() {
			return port != null && port.routes();
		}

		/**
		 * A tube in a chunk that is loaded and does not tick says no: it would keep whatever it is given. In the original a
		 * loaded chunk ticks, and past it there is nothing. An inventory there still takes items.
		 */
		@Override
		public boolean canEnter(int side, int mode, TubeItem<ItemStack> item) {
			return port != null && port.canEnter(side, mode, travel(item)) && (!port.routes() || ticks(cell));
		}

		@Override
		public int weight(int side, int mode) {
			return port == null ? 0 : port.weight(side, mode);
		}

		/**
		 * Whether it is a pipe of BuildCraft or of Logistics Pipes. In the original these are inventories of size 0, which a
		 * tube joins and puts nothing into; here an item pipe would take a stack.
		 */
		private boolean isPipe() {
			return entity instanceof GenericPipeBlockEntity;
		}

		/** The inventory of the cell for a face; a tube is none, and of a double chest both halves have to be there. */
		private @Nullable Storage<ItemVariant> storage(int side) {
			if (entity instanceof TubeBlockEntity || isPipe() || !isWhole(cell, state)) {
				return null;
			}
			return ItemStorage.SIDED.find(level, cell, state, entity, Direction.from3DDataValue(side));
		}

		@Override
		public boolean showsSlot(int side) {
			if (isPipe()) {
				return true;
			}
			Storage<ItemVariant> storage = storage(side);
			// One that only takes has no slot to look into.
			return storage != null && (storage.supportsInsertion() || storage.iterator().hasNext());
		}

		@Override
		public boolean hasRoom(int side, ItemStack stack) {
			Storage<ItemVariant> storage = stack.isEmpty() ? null : storage(side);
			return storage != null && StorageUtil.simulateInsert(storage, ItemVariant.of(stack), stack.getCount(), Transaction.getCurrentUnsafe()) > 0;
		}

		private boolean fill(int side, ItemStack stack) {
			Storage<ItemVariant> storage = storage(side);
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
	}

	/** What the game asks before it ticks a block entity. */
	private boolean ticks(BlockPos cell) {
		return !(level instanceof ServerLevel server) || server.shouldTickBlocksAt(cell);
	}

	// ---- one question about a cell ----

	@Override
	public int sides(BlockPos cell) {
		return look(cell).sides();
	}

	@Override
	public int tubeClass(BlockPos cell) {
		return look(cell).tubeClass();
	}

	@Override
	public boolean routes(BlockPos cell) {
		return look(cell).routes();
	}

	@Override
	public boolean canEnter(BlockPos cell, int side, int mode, TubeItem<ItemStack> item) {
		return look(cell).canEnter(side, mode, item);
	}

	@Override
	public int weight(BlockPos cell, int side, int mode) {
		return look(cell).weight(side, mode);
	}

	@Override
	public boolean showsSlot(BlockPos cell, int side) {
		return look(cell).showsSlot(side);
	}

	@Override
	public boolean hasRoom(BlockPos cell, int side, ItemStack stack) {
		return look(cell).hasRoom(side, stack);
	}

	@Override
	public boolean enter(BlockPos cell, int side, int mode, TubeItem<ItemStack> item) {
		if (!(look(cell) instanceof Found found) || found.port == null) {
			return false;
		}
		TubePort.Travel travel = travel(item);
		boolean taken = found.port.enter(side, mode, travel);
		item.stack = travel.stack;
		return taken;
	}

	@Override
	public boolean fill(BlockPos cell, int side, ItemStack stack) {
		return look(cell) instanceof Found found && found.fill(side, stack);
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
