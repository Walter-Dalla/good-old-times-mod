package com.goodoldtimes.forestry;

import java.util.EnumSet;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.transport.PipeTransport;
import com.goodoldtimes.forestry.cultivation.FarmOutputRule;
import com.goodoldtimes.forestry.cultivation.FarmOutputRule.Face;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/** Sends what a planter or a harvester has to give into the pipes or the inventories around it, by {@link FarmOutputRule}. */
public final class FarmOutput {
	private FarmOutput() {
	}

	/**
	 * Sends one stack. A pipe takes items only from a block that offers {@link ItemStorage#SIDED} on
	 * the face that looks at it, so the machine at {@code machine} has to.
	 *
	 * @param stack what to send; never changed here, the caller puts the answer back in its slot
	 * @return what is left, empty when everything went
	 */
	public static ItemStack push(ServerLevel level, BlockPos machine, ItemStack stack, FarmOutputRule.Source source, RandomSource random) {
		if (stack.isEmpty()) {
			return ItemStack.EMPTY;
		}
		Set<Face> pipes = EnumSet.noneOf(Face.class);
		Set<Face> inventories = EnumSet.noneOf(Face.class);
		for (Face face : Face.values()) {
			if (isItemPipe(level, machine, face)) {
				pipes.add(face);
			} else if (isInventory(level, machine, face)) {
				inventories.add(face);
			}
		}
		return switch (FarmOutputRule.plan(source, pipes, inventories, stack.getCount(), random::nextInt)) {
			case FarmOutputRule.Plan.ToPipes plan -> {
				int left = stack.getCount();
				for (Face face : plan.units()) {
					if (insert(level, machine, face, stack, 1) == 0) {
						break;
					}
					left--;
				}
				yield stack.copyWithCount(left);
			}
			case FarmOutputRule.Plan.ToInventories plan -> {
				int left = stack.getCount();
				for (Face face : plan.inOrder()) {
					left -= insert(level, machine, face, stack, left);
					if (left == 0) {
						break;
					}
				}
				yield stack.copyWithCount(left);
			}
		};
	}

	/** Whatever its transport is ready to take now: a pipe that refuses still rules the inventories out. */
	private static boolean isItemPipe(ServerLevel level, BlockPos machine, Face face) {
		return level.getBlockState(machine.relative(direction(face))).getBlock() instanceof GenericPipeBlock pipe
				&& pipe.kind().transport() == PipeTransport.ITEMS;
	}

	/** A block with items that receives no MJ: the original passed over every machine on power, the planters too. */
	private static boolean isInventory(ServerLevel level, BlockPos machine, Face face) {
		return storage(level, machine, face) != null && BuildCraftEnergy.MJ.find(level, machine.relative(direction(face)), null) == null;
	}

	private static @Nullable Storage<ItemVariant> storage(ServerLevel level, BlockPos machine, Face face) {
		Direction direction = direction(face);
		return ItemStorage.SIDED.find(level, machine.relative(direction), direction.getOpposite());
	}

	/** How many of {@code count} items like {@code stack} the neighbour on {@code face} took. */
	private static int insert(ServerLevel level, BlockPos machine, Face face, ItemStack stack, int count) {
		Storage<ItemVariant> storage = storage(level, machine, face);
		if (storage == null) {
			return 0;
		}
		try (Transaction transaction = Transaction.openOuter()) {
			int inserted = (int) storage.insert(ItemVariant.of(stack), count, transaction);
			transaction.commit();
			return inserted;
		}
	}

	private static Direction direction(Face face) {
		return switch (face) {
			case DOWN -> Direction.DOWN;
			case UP -> Direction.UP;
			case NORTH -> Direction.NORTH;
			case SOUTH -> Direction.SOUTH;
			case WEST -> Direction.WEST;
			case EAST -> Direction.EAST;
		};
	}
}
