package com.goodoldtimes.redpower;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.MachineBlockEntity.Flag;
import com.goodoldtimes.redpower.machine.AssemblerRule;
import com.goodoldtimes.redpower.wiring.SignalEngine;
import com.goodoldtimes.redpower.wiring.SignalNode;
import com.goodoldtimes.redpower.wiring.SignalWorld.Cell;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.redpower.wiring.WireMask;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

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
			case IGNITER -> new Igniter();
			case ASSEMBLER -> new Assembler();
			default -> MachineWork.IDLE;
		};
	}

	/** A machine that uses an item when it is asked to and rests a while after it no longer is. */
	private abstract static class User implements MachineWork {
		/** Whether it is to use an item now: it was at rest and is asked to. No longer asked, it rests soon. */
		protected static boolean begins(MachineBlockEntity machine, boolean asked) {
			boolean busy = machine.is(Flag.ACTIVE);
			if (asked) {
				machine.set(Flag.ACTIVE, true);
			} else if (busy) {
				machine.schedule(REST);
			}
			return asked && !busy;
		}

		/** It rests even if it is asked again by now: the next use takes another notice. */
		@Override
		public void tick(MachineBlockEntity machine) {
			machine.set(Flag.ACTIVE, false);
		}

		/** The slots a face shows: all of them but by the work face. */
		protected static int[] beside(MachineBlockEntity machine, int side, int first, int count) {
			return side == machine.workFace().get3DDataValue() ? new int[0] : IntStream.range(first, first + count).toArray();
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
		public void noticed(MachineBlockEntity machine, boolean fed) {
			if (!begins(machine, fed)) {
				return;
			}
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
			return beside(machine, side, 0, SLOTS);
		}

		@Override
		public Layout layout() {
			return LAYOUT;
		}
	}

	/** Lights a fire in front when the redstone comes on and puts it out when it goes off, at most once in five ticks. */
	private static final class Igniter implements MachineWork {
		@Override
		public void noticed(MachineBlockEntity machine, boolean fed) {
			if (fed == machine.is(Flag.POWERED)) {
				return;
			}
			machine.set(Flag.POWERED, fed);
			if (machine.is(Flag.DELAY)) {
				return;
			}
			if (machine.is(Flag.ACTIVE) != fed) {
				machine.set(Flag.DELAY, true);
				turn(machine, fed);
				machine.schedule(REST);
			}
		}

		/** What the redstone did meanwhile is done now, with no other wait. */
		@Override
		public void tick(MachineBlockEntity machine) {
			machine.set(Flag.DELAY, false);
			if (machine.is(Flag.ACTIVE) != machine.is(Flag.POWERED)) {
				turn(machine, machine.is(Flag.POWERED));
			}
		}

		/** Fire goes only where there is air; a portal is put out as fire is. */
		private static void turn(MachineBlockEntity machine, boolean on) {
			machine.set(Flag.ACTIVE, on);
			ServerLevel level = machine.server();
			BlockPos front = machine.getBlockPos().relative(machine.workFace());
			if (!LoadedLevel.isThere(level, front)) {
				return;
			}
			BlockState ahead = level.getBlockState(front);
			if (on && ahead.isAir()) {
				level.setBlockAndUpdate(front, BaseFireBlock.getState(level, front));
			} else if (!on && (ahead.is(BlockTags.FIRE) || ahead.is(Blocks.NETHER_PORTAL))) {
				level.removeBlock(front, false);
			}
		}
	}

	/**
	 * A deployer that a pattern tells which item of its stock to use. In sequence it goes from place to place of the
	 * pattern, one for each pulse; by channel it is a node of the bundled cable, and the lowest lit channel picks the place.
	 *
	 * <p>Saves {@code mode}, {@code current} (the place of the next pulse) and {@code skipped} (one bit per place).
	 */
	private static final class Assembler extends User {
		private static final AssemblerRule<ItemStack> RULE = new AssemblerRule<>(SorterWorks.Stacks.MATCH, ItemStack::isEmpty);
		private static final String MODE = "mode";
		private static final String CURRENT = "current";
		private static final String SKIPPED = "skipped";
		private static final int IN_SEQUENCE = 0;
		private static final int BY_CHANNEL = 1;
		private static final int STOCK = 18;
		private static final int CHANNELS = 16;
		private static final int PATTERN_ROW = 8;
		private static final int STOCK_ROW = 9;
		private static final int PLACE_SIZE = 16;
		/** The ids of the layout; a place that may be skipped has its own number, 1 to 15. */
		private static final int MODE_BUTTON = 0;
		private static final int CURRENT_MARK = AssemblerRule.PLACES;
		/** A state of {@link #CURRENT_MARK} that draws nothing. */
		private static final int NOWHERE = AssemblerRule.PLACES;
		private static final Layout LAYOUT = layoutOfBothModes();

		private int mode = IN_SEQUENCE;
		private int current;
		private int skipped = AssemblerRule.SKIPPED_AT_FIRST;

		private static Layout layoutOfBothModes() {
			Identifier sheet = GoodOldTimes.id("redpower_assembler");
			int height = 195;
			List<Slot> slots = new ArrayList<>();
			List<Button> buttons = new ArrayList<>();
			List<Mark> marks = new ArrayList<>();
			buttons.add(new Button(MODE_BUTTON, 152, 37, 14, 14, 2, "gui.good-old-times.redpower.assembler_mode", 196, 0));
			// By channel the whole background is another sheet, with each place in the colour of its channel.
			marks.add(new Mark(MODE_BUTTON, BY_CHANNEL, 0, 0, 176, height, GoodOldTimes.id("redpower_assembler_channels"), 0, 0));
			for (int place = 0; place < AssemblerRule.PLACES; place++) {
				int x = 8 + SLOT_SIZE * (place % PATTERN_ROW);
				int y = 18 + SLOT_SIZE * (place / PATTERN_ROW);
				slots.add(new Slot(place, x, y, false));
				marks.add(new Mark(CURRENT_MARK, place, x - 2, y - 2, 20, 20, sheet, 176, 0));
			}
			for (int place = 1; place < AssemblerRule.PLACES; place++) {
				Slot slot = slots.get(place);
				buttons.add(new Button(place, slot.x(), slot.y(), PLACE_SIZE, PLACE_SIZE, 2, "gui.good-old-times.redpower.assembler_skip", -1, 0));
				marks.add(new Mark(place, 1, slot.x(), slot.y(), PLACE_SIZE, PLACE_SIZE, sheet, 176, 20));
			}
			for (int slot = 0; slot < STOCK; slot++) {
				slots.add(new Slot(AssemblerRule.PLACES + slot, 8 + SLOT_SIZE * (slot % STOCK_ROW), 63 + SLOT_SIZE * (slot / STOCK_ROW), true));
			}
			return new Layout(sheet, height, 65, slots, buttons, marks, 8, 113);
		}

		private static List<ItemStack> pattern(MachineBlockEntity machine) {
			return machine.inventory().getItems().subList(0, AssemblerRule.PLACES);
		}

		private static List<ItemStack> stock(MachineBlockEntity machine) {
			return machine.inventory().getItems().subList(AssemblerRule.PLACES, AssemblerRule.PLACES + STOCK);
		}

		private static void useStock(MachineBlockEntity machine, int slot) {
			if (slot != AssemblerRule.NONE) {
				DeployerHand.use(machine, AssemblerRule.PLACES, STOCK, AssemblerRule.PLACES + slot);
			}
		}

		/**
		 * The marks as they are now. An item takes the mark of its place away for good; only a player with the screen open
		 * puts one there, and the screen asks this all the time.
		 */
		private int marks(MachineBlockEntity machine) {
			int marks = RULE.marks(pattern(machine), skipped);
			if (marks != skipped) {
				skipped = marks;
				machine.setChanged();
			}
			return skipped;
		}

		@Override
		public void noticed(MachineBlockEntity machine, boolean fed) {
			if (mode == BY_CHANNEL) {
				readChannels(machine);
			} else if (begins(machine, fed)) {
				AssemblerRule.Step step = RULE.pulse(pattern(machine), stock(machine), current, marks(machine));
				useStock(machine, step.stock());
				current = step.next();
				machine.setChanged();
			}
		}

		private void readChannels(MachineBlockEntity machine) {
			WireWorld world = WireWorld.of(machine.server());
			Cell cell = WireWorld.cell(machine.getBlockPos());
			int lit = 0;
			for (int channel = 0; channel < CHANNELS; channel++) {
				if (SignalEngine.powered(world, cell, WireMask.ALL_EDGES | WireMask.ALL_CENTRES, channel + 1) > 0) {
					lit |= 1 << channel;
				}
			}
			int place = AssemblerRule.picked(lit);
			if (begins(machine, place != AssemblerRule.NONE)) {
				useStock(machine, RULE.find(pattern(machine).get(place), stock(machine)));
			}
		}

		/** On the cable at all faces but the work face; it reads the sixteen channels and gives none. */
		private record Reader(Assembler work, MachineBlockEntity machine) implements SignalNode {
			@Override
			public int offered() {
				return (WireMask.ALL_EDGES | WireMask.ALL_CENTRES) & ~WireMask.toward(machine.workFace().get3DDataValue());
			}

			@Override
			public int connectClass(int face) {
				return WireClass.CABLE;
			}

			@Override
			public int cornerMode() {
				return 0;
			}

			@Override
			public int powering(int channel) {
				return 0;
			}

			@Override
			public void inputChanged() {
				if (!machine.isRemoved()) {
					work.readChannels(machine);
				}
			}
		}

		@Override
		public @Nullable SignalNode node(MachineBlockEntity machine) {
			return mode == BY_CHANNEL ? new Reader(this, machine) : null;
		}

		@Override
		public int button(MachineBlockEntity machine, int id) {
			if (id == MODE_BUTTON) {
				return mode;
			}
			if (id == CURRENT_MARK) {
				return mode == IN_SEQUENCE ? current : NOWHERE;
			}
			// Asked in both modes: by channel too, an item takes the mark away.
			boolean isSkipped = AssemblerRule.isSkipped(id, marks(machine));
			return mode == IN_SEQUENCE && isSkipped ? 1 : 0;
		}

		/** The marks change only in sequence, and not under an item. */
		@Override
		public void press(MachineBlockEntity machine, int id, int state) {
			if (id == MODE_BUTTON) {
				mode = state;
				machine.setChanged();
				machine.nodeChanged();
			} else if (mode == IN_SEQUENCE && machine.inventory().getItem(id).isEmpty()) {
				skipped = state == 0 ? skipped & ~(1 << id) : skipped | 1 << id;
				machine.setChanged();
			}
		}

		@Override
		public int slots() {
			return AssemblerRule.PLACES + STOCK;
		}

		@Override
		public int[] slotsOf(MachineBlockEntity machine, int side) {
			return beside(machine, side, AssemblerRule.PLACES, STOCK);
		}

		@Override
		public Layout layout() {
			return LAYOUT;
		}

		@Override
		public void save(ValueOutput output) {
			output.putInt(MODE, mode);
			output.putInt(CURRENT, current);
			output.putInt(SKIPPED, skipped);
		}

		@Override
		public void load(ValueInput input) {
			mode = input.getIntOr(MODE, IN_SEQUENCE) == BY_CHANNEL ? BY_CHANNEL : IN_SEQUENCE;
			current = Math.floorMod(input.getIntOr(CURRENT, 0), AssemblerRule.PLACES);
			skipped = input.getIntOr(SKIPPED, AssemblerRule.SKIPPED_AT_FIRST);
		}
	}
}
