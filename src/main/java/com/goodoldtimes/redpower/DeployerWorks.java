package com.goodoldtimes.redpower;

import java.util.List;
import java.util.stream.IntStream;

import com.goodoldtimes.redpower.MachineBlockEntity.Flag;

import net.minecraft.resources.Identifier;

/** The works of the machines that act on the world by the work face: the deployer, the igniter and the assembler. */
final class DeployerWorks {
	private static final int SLOT_SIZE = 18;
	/** From the end of the redstone until the machine rests. */
	private static final int REST = 5;

	private DeployerWorks() {
	}

	static MachineWork of(MachineKind kind) {
		return switch (kind) {
			case DEPLOYER -> new Deployer();
			default -> MachineWork.IDLE;
		};
	}

	/** A machine that uses an item when it is asked to and rests a while after it no longer is. */
	private abstract static class User implements MachineWork {
		/** Works once if it is at rest and asked to; no longer asked, it rests soon. */
		protected final void ask(MachineBlockEntity machine, boolean asked) {
			if (!asked) {
				if (machine.is(Flag.ACTIVE)) {
					machine.schedule(REST);
				}
			} else if (!machine.is(Flag.ACTIVE)) {
				machine.set(Flag.ACTIVE, true);
				use(machine);
			}
		}

		protected abstract void use(MachineBlockEntity machine);

		@Override
		public void noticed(MachineBlockEntity machine, boolean fed) {
			ask(machine, fed);
		}

		/** It rests even if it is asked again by now: the next use takes another notice. */
		@Override
		public void tick(MachineBlockEntity machine) {
			machine.set(Flag.ACTIVE, false);
		}
	}

	/** Uses the first of its nine stacks that does something. */
	private static final class Deployer extends User {
		private static final int SLOTS = 9;
		private static final int ROW = 3;
		/** The original shows it in the dispenser's screen. */
		private static final Layout LAYOUT = new Layout(Identifier.withDefaultNamespace("dispenser"), 166, 60,
				IntStream.range(0, SLOTS).mapToObj(slot -> new Slot(slot, 62 + SLOT_SIZE * (slot % ROW), 17 + SLOT_SIZE * (slot / ROW), true)).toList(),
				List.of(), List.of(), 8, 84);

		@Override
		protected void use(MachineBlockEntity machine) {
			// What one stack gives to an empty slot waits for the next time.
			int[] filled = IntStream.range(0, SLOTS).filter(slot -> !machine.inventory().getItem(slot).isEmpty()).toArray();
			for (int slot : filled) {
				if (machine.isRemoved() || DeployerHand.use(machine, 0, SLOTS, slot)) {
					return;
				}
			}
		}

		@Override
		public int slots() {
			return SLOTS;
		}

		@Override
		public int[] slotsOf(MachineBlockEntity machine, int side) {
			return side == machine.workFace().get3DDataValue() ? new int[0] : IntStream.range(0, SLOTS).toArray();
		}

		@Override
		public Layout layout() {
			return LAYOUT;
		}
	}
}
