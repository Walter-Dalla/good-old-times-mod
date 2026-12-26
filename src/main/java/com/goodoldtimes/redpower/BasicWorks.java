package com.goodoldtimes.redpower;

import java.util.List;

import com.goodoldtimes.redpower.MachineBlockEntity.Flag;
import com.goodoldtimes.redpower.machine.MachineBuffer;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecartContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** The works of the transposer and of the block breaker. */
final class BasicWorks {
	private BasicWorks() {
	}

	/**
	 * Takes items in by the work face and puts them out by the other: one from an inventory or all that lie there when it
	 * gets a pulse; with no redstone, what touches it and what a tube brings. The filter is one that chooses.
	 */
	static class Transposer implements MachineWork {
		/** How far the box of what it takes begins inside the block. */
		private static final double INSIDE = -0.05;
		/** Half the width, and the length outside the block, of the box a pulse empties. */
		private static final double PULSE_WIDTH = 1.55;
		private static final double PULSE_LENGTH = 2.05;
		private static final double TOUCH_WIDTH = 0.55;
		private static final double TOUCH_LENGTH = 0.05;
		private static final double CART_WIDTH = 0.8;
		private static final double CART_LENGTH = 1.05;
		private static final int SEEKING = 1;

		/** Whether it takes a stack that lies there or comes by tube. */
		protected boolean accepts(MachineBlockEntity machine, ItemStack stack) {
			return true;
		}

		/** The colour of what it puts out: 0 for none, 1-16. */
		protected int colour(MachineBlockEntity machine) {
			return 0;
		}

		/** Takes out of an inventory what one pulse takes: here one item of the first slot that gives any. Empty when there is nothing. */
		protected List<ItemStack> take(MachineBlockEntity machine, Storage<ItemVariant> from) {
			for (StorageView<ItemVariant> slot : from.nonEmptyViews()) {
				ItemVariant item = slot.getResource();
				try (Transaction transaction = Transaction.openOuter()) {
					if (slot.extract(item, 1, transaction) == 1) {
						transaction.commit();
						return List.of(item.toStack());
					}
				}
			}
			return List.of();
		}

		@Override
		public void pulse(MachineBlockEntity machine) {
			machine.set(Flag.ACTIVE, true);
			ServerLevel level = machine.server();
			BlockPos front = machine.getBlockPos().relative(machine.workFace());
			if (!LoadedLevel.isThere(level, front)) {
				return;
			}
			if (canSuck(machine, level, front)) {
				suck(machine, level, machine.before(machine.workFace(), PULSE_WIDTH, INSIDE, PULSE_LENGTH));
			} else if (extract(machine, ItemStorage.SIDED.find(level, front, machine.outputFace()))) {
				machine.drain();
			}
		}

		/** Whether what is in front leaves room for items to lie there. */
		private static boolean canSuck(MachineBlockEntity machine, ServerLevel level, BlockPos front) {
			return !level.getBlockState(front).isFaceSturdy(level, front, machine.outputFace())
					&& !MachineBlockEntity.holdsItems(level, front, machine.outputFace());
		}

		private boolean extract(MachineBlockEntity machine, @Nullable Storage<ItemVariant> from) {
			List<ItemStack> taken = from == null ? List.of() : take(machine, from);
			taken.forEach(stack -> machine.queue(stack, colour(machine)));
			return !taken.isEmpty();
		}

		/** Takes the stacks that lie in a box; from a minecart too, but only when it is not active, and nothing after it. */
		private void suck(MachineBlockEntity machine, ServerLevel level, AABB box) {
			boolean took = false;
			for (Entity entity : level.getEntitiesOfClass(Entity.class, box)) {
				if (entity instanceof ItemEntity item && !item.getItem().isEmpty() && accepts(machine, item.getItem())) {
					machine.queue(item.getItem().copy(), colour(machine));
					item.discard();
					took = true;
				} else if (entity instanceof AbstractMinecartContainer cart && !machine.is(Flag.ACTIVE) && extract(machine, ContainerStorage.of(cart, null))) {
					took = true;
					break;
				}
			}
			if (took) {
				machine.set(Flag.ACTIVE, true);
				machine.drain();
				machine.schedule(MachineBuffer.EMPTIED_DELAY);
			}
		}

		@Override
		public void touched(MachineBlockEntity machine) {
			if (isOpen(machine)) {
				suck(machine, machine.server(), machine.before(machine.workFace(), TOUCH_WIDTH, INSIDE, TOUCH_LENGTH));
			}
		}

		/** With redstone it is a closed valve, and it takes nothing while something waits to go out. */
		private static boolean isOpen(MachineBlockEntity machine) {
			return !machine.is(Flag.POWERED) && !machine.isWaiting();
		}

		/** A storage minecart on a rail before the output takes the stack first. */
		@Override
		public ItemStack putOut(MachineBlockEntity machine, ItemStack stack, int colour) {
			ServerLevel level = machine.server();
			BlockPos front = machine.getBlockPos().relative(machine.outputFace());
			ItemStack left = stack;
			if (LoadedLevel.isThere(level, front) && level.getBlockState(front).getBlock() instanceof BaseRailBlock) {
				AABB box = machine.before(machine.outputFace(), CART_WIDTH, INSIDE, CART_LENGTH);
				for (AbstractMinecartContainer cart : level.getEntitiesOfClass(AbstractMinecartContainer.class, box)) {
					left = MachineBlockEntity.insert(ContainerStorage.of(cart, null), left);
				}
			}
			return machine.send(left, colour);
		}

		@Override
		public int tubeSides(MachineBlockEntity machine) {
			return 1 << machine.rotation() | 1 << (machine.rotation() ^ 1);
		}

		@Override
		public boolean canEnter(MachineBlockEntity machine, int side, int mode, TubePort.Travel item) {
			return side == (machine.rotation() ^ 1) && mode == SEEKING && isOpen(machine) && accepts(machine, item.stack);
		}

		@Override
		public boolean enter(MachineBlockEntity machine, int side, int mode, TubePort.Travel item) {
			if (!canEnter(machine, side, mode, item)) {
				return false;
			}
			machine.queue(item.stack, colour(machine));
			machine.set(Flag.ACTIVE, true);
			machine.schedule(MachineBuffer.EMPTIED_DELAY);
			machine.drain();
			return true;
		}
	}

	/** Breaks the block at its work face when it gets a pulse, whatever it is made of, and puts out what it drops. */
	static final class Breaker implements MachineWork {
		/** Water and lava go too, and drop nothing; air and what no tool breaks stay, and the machine at rest with them. */
		@Override
		public void pulse(MachineBlockEntity machine) {
			ServerLevel level = machine.server();
			BlockPos front = machine.getBlockPos().relative(machine.workFace());
			if (!LoadedLevel.isThere(level, front)) {
				return;
			}
			BlockState state = level.getBlockState(front);
			if (state.isAir() || state.getDestroySpeed(level, front) < 0) {
				return;
			}
			machine.set(Flag.ACTIVE, true);
			// The loot itself asks for no tool: that a block needs one is asked only of a player who mines it.
			machine.queueDrops(Block.getDrops(state, level, front, level.getBlockEntity(front), null, ItemStack.EMPTY));
			level.setBlock(front, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			machine.drain();
			if (machine.isWaiting()) {
				machine.schedule(MachineBuffer.EMPTIED_DELAY);
			}
		}

		@Override
		public int tubeSides(MachineBlockEntity machine) {
			return 1 << machine.rotation();
		}
	}
}
