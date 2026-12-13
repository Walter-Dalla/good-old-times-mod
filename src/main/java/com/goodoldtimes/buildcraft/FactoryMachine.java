package com.goodoldtimes.buildcraft;

import java.util.List;
import java.util.function.IntSupplier;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.factory.DigKind;
import com.goodoldtimes.buildcraft.factory.MachineOutput;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What the machines of BuildCraft Factory share in the world: how a digging machine treats a
 * block, what a block drops, where a dug stack goes ({@link MachineOutput} over the world), the MJ
 * receiver over a store and the saving of the stored MJ. It owns no tick: each machine ticks its
 * own store.
 */
public final class FactoryMachine {
	/** The saved stored MJ, under the same name the pipes use. */
	public static final String MJ_TAG = "mj";
	/** A tossed stack starts this far inside the block on each axis, at least. */
	private static final float TOSS_MARGIN = 0.1F;
	/** The span of the toss's random start inside the block. */
	private static final float TOSS_SPAN = 0.8F;
	/** A tossed stack starts this much higher than its random point. */
	private static final double TOSS_LIFT = 0.5;
	/** Scale of the random speed of a tossed stack on each axis. */
	private static final double TOSS_SPREAD = 0.05;
	/** Upward speed added to a tossed stack. */
	private static final double TOSS_UP = 1.0;

	private FactoryMachine() {
	}

	/**
	 * How a digging machine treats the block at {@code pos}: bedrock, lava and every block that
	 * cannot be broken block; air, any fluid but lava, anything a placed block replaces and the
	 * snow layer are soft; the rest is solid. A position that is not loaded blocks.
	 */
	public static DigKind digKind(Level level, BlockPos pos) {
		if (!level.isLoaded(pos)) {
			return DigKind.BLOCKING;
		}
		BlockState state = level.getBlockState(pos);
		if (state.is(Blocks.BEDROCK) || state.getFluidState().is(FluidTags.LAVA) || state.getDestroySpeed(level, pos) < 0) {
			return DigKind.BLOCKING;
		}
		if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.canBeReplaced() || state.is(Blocks.SNOW)) {
			return DigKind.SOFT;
		}
		return DigKind.SOLID;
	}

	/** What the block at {@code pos} drops as it is now, broken with no tool and no luck. */
	public static List<ItemStack> drops(ServerLevel level, BlockPos pos) {
		return Block.getDrops(level.getBlockState(pos), level, pos, level.getBlockEntity(pos), null, ItemStack.EMPTY);
	}

	/** The way a machine hands out a stack, drawing from the level's random. */
	public static MachineOutput<ItemStack> output(ServerLevel level) {
		RandomSource random = level.getRandom();
		return new MachineOutput<>(ItemStack::getCount, random::nextInt);
	}

	/**
	 * The machine at {@code pos} as {@link MachineOutput} sees it. An inventory is a neighbour with
	 * an item storage that is not a pipe; a pipe is a neighbour pipe whose item storage takes the
	 * stack. A side is the index of a {@link Direction}.
	 */
	public static MachineOutput.Site<ItemStack> site(ServerLevel level, BlockPos pos) {
		return new WorldSite(level, pos);
	}

	/** An MJ receiver over {@code buffer} that asks power pipes for what {@code request} says. */
	public static MjReceiver receiver(MjBuffer buffer, IntSupplier request) {
		return new MjReceiver() {
			@Override
			public int minReceived() {
				return buffer.minReceived();
			}

			@Override
			public int maxReceived() {
				return buffer.maxReceived();
			}

			@Override
			public int powerRequest() {
				return request.getAsInt();
			}

			@Override
			public void receive(float quantity, MjSide from) {
				buffer.receive(quantity, from);
			}
		};
	}

	/** Writes the MJ {@code buffer} holds. */
	public static void saveMj(ValueOutput output, MjBuffer buffer) {
		output.putFloat(MJ_TAG, buffer.stored());
	}

	/** Reads back what {@link #saveMj} wrote; none saved = empty. */
	public static void loadMj(ValueInput input, MjBuffer buffer) {
		buffer.setStored(input.getFloatOr(MJ_TAG, 0.0F));
	}

	private record WorldSite(ServerLevel level, BlockPos pos) implements MachineOutput.Site<ItemStack> {
		@Override
		public boolean inventoryAccepts(int side, ItemStack stack) {
			Storage<ItemVariant> storage = inventory(side);
			return storage != null && StorageUtil.simulateInsert(storage, ItemVariant.of(stack), 1, null) > 0;
		}

		@Override
		public ItemStack insertIntoInventory(int side, ItemStack stack) {
			Storage<ItemVariant> storage = inventory(side);
			if (storage == null) {
				return stack;
			}
			return stack.copyWithCount(stack.getCount() - (int) insert(storage, stack));
		}

		@Override
		public boolean pipeAccepts(int side, ItemStack stack) {
			Storage<ItemVariant> storage = pipe(side);
			return storage != null && StorageUtil.simulateInsert(storage, ItemVariant.of(stack), stack.getCount(), null) > 0;
		}

		@Override
		public void sendIntoPipe(int side, ItemStack stack) {
			Storage<ItemVariant> storage = pipe(side);
			if (storage != null) {
				insert(storage, stack);
			}
		}

		/** Thrown upwards from a random point inside the machine, half a block higher. */
		@Override
		public void toss(ItemStack stack) {
			RandomSource random = level.getRandom();
			double x = pos.getX() + random.nextFloat() * TOSS_SPAN + TOSS_MARGIN;
			double y = pos.getY() + random.nextFloat() * TOSS_SPAN + TOSS_MARGIN + TOSS_LIFT;
			double z = pos.getZ() + random.nextFloat() * TOSS_SPAN + TOSS_MARGIN;
			ItemEntity entity = new ItemEntity(level, x, y, z, stack.copy(), random.nextGaussian() * TOSS_SPREAD,
					random.nextGaussian() * TOSS_SPREAD + TOSS_UP, random.nextGaussian() * TOSS_SPREAD);
			level.addFreshEntity(entity);
		}

		private @Nullable Storage<ItemVariant> inventory(int side) {
			Direction direction = Direction.values()[side];
			BlockPos neighbour = pos.relative(direction);
			if (level.getBlockState(neighbour).getBlock() instanceof GenericPipeBlock) {
				return null;
			}
			return ItemStorage.SIDED.find(level, neighbour, direction.getOpposite());
		}

		private @Nullable Storage<ItemVariant> pipe(int side) {
			Direction direction = Direction.values()[side];
			BlockPos neighbour = pos.relative(direction);
			if (!(level.getBlockState(neighbour).getBlock() instanceof GenericPipeBlock)) {
				return null;
			}
			return ItemStorage.SIDED.find(level, neighbour, direction.getOpposite());
		}

		private static long insert(Storage<ItemVariant> storage, ItemStack stack) {
			long inserted;
			try (Transaction transaction = Transaction.openOuter()) {
				inserted = storage.insert(ItemVariant.of(stack), stack.getCount(), transaction);
				transaction.commit();
			}
			return inserted;
		}
	}
}
