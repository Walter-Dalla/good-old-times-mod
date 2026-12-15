package com.goodoldtimes.buildcraft;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.factory.RefineryRecipe;
import com.goodoldtimes.buildcraft.factory.RefineryRule;
import com.goodoldtimes.buildcraft.gate.GateMachine;
import com.goodoldtimes.forestry.ForestryFluids;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The refinery in the world: ties a {@link RefineryRule} to the level. The rule's own MJ store is
 * what the MJ lookup finds, asking power pipes for {@link RefineryRule#powerRequest()}, and the
 * rule ticks that store itself. Every face gives one fluid storage that fills the two input slots
 * (through the filters) and empties the result slot only, in whole units
 * ({@link FluidPipeBlockEntity#DROPLETS_PER_UNIT} droplets each).
 * <p>
 * Saves {@code slot1}, {@code slot2} and {@code result} (each a {@code fluid}, absent when empty,
 * and an {@code amount} in units), {@code filter1} and {@code filter2} (absent when unset),
 * {@code animationSpeed}, {@code animationStage} and {@code mj}. The client gets the three slots and
 * the animation speed when they changed, at most every {@link #SYNC_PERIOD} ticks; on the client the
 * tick only steps the animation.
 */
public class RefineryBlockEntity extends BlockEntity implements GateMachine {
	/** Least world ticks between two syncs of a changed refinery. */
	static final int SYNC_PERIOD = 20;
	/**
	 * The refinery's recipes, one batch a tick for 10 MJ: 1 unit of oil makes 1 of fuel and, from
	 * Forestry, 4 units of biomass make 1 of biofuel.
	 */
	public static final List<RefineryRecipe<FluidVariant>> RECIPES = List.of(
			new RefineryRecipe<>(FluidVariant.of(BuildCraftFluids.OIL), 1, null, 0, 10, FluidVariant.of(BuildCraftFluids.FUEL), 1, 1),
			new RefineryRecipe<>(FluidVariant.of(ForestryFluids.BIOMASS), 4, null, 0, 10, FluidVariant.of(ForestryFluids.BIOFUEL), 1, 1));
	/** Index of the result slot for {@link #fluid(int)} and {@link #amount(int)}; the inputs are 0 and 1. */
	public static final int RESULT = 2;
	private static final String[] SLOT_TAGS = {"slot1", "slot2", "result"};
	static final String[] FILTER_TAGS = {"filter1", "filter2"};
	private static final String FLUID_TAG = "fluid";
	private static final String AMOUNT_TAG = "amount";
	private static final String SPEED_TAG = "animationSpeed";
	private static final String STAGE_TAG = "animationStage";
	private static final long DROPLETS_PER_UNIT = FluidPipeBlockEntity.DROPLETS_PER_UNIT;

	private final RefineryRule<FluidVariant> rule = new RefineryRule<>(RECIPES);
	private final MjReceiver receiver = FactoryMachine.receiver(rule.store(), rule::powerRequest);
	private final SlotSnapshots snapshots = new SlotSnapshots();
	private final Storage<FluidVariant> storage = new RefineryStorage();
	private final Storage<FluidVariant> fillOnly = new FillOnlyStorage();
	/** Server side: what the client was last sent, and when. */
	private int syncedState;
	private long lastSync = Long.MIN_VALUE;
	private int savedState;

	public RefineryBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftFactoryMachines.REFINERY_BLOCK_ENTITY, pos, state);
		this.syncedState = syncState();
		this.savedState = savedState();
	}

	/** The rule (the menu and the gametests read it). */
	public RefineryRule<FluidVariant> rule() {
		return rule;
	}

	/** The machine triggers: a recipe matched last tick ({@link RefineryRule#active()}). */
	@Override
	public boolean gateActive() {
		return rule.active();
	}

	/** What the MJ lookup finds on every face: the rule's store, asking what the rule asks. */
	public MjReceiver mjReceiver() {
		return receiver;
	}

	/** The storage of every face: fills the input slots, empties the result slot. */
	public Storage<FluidVariant> fluidStorage(@Nullable Direction side) {
		return storage;
	}

	/** The same filling as {@link #fluidStorage}, with nothing to take out: what a click with a filled container pours into. */
	public Storage<FluidVariant> fillOnlyStorage() {
		return fillOnly;
	}

	/**
	 * The fluid of a slot, for the renderer.
	 *
	 * @param index 0 and 1 the inputs, {@link #RESULT} the result
	 * @return the fluid, blank when the slot is empty
	 */
	public FluidVariant fluid(int index) {
		FluidVariant fluid = slot(index).fluid();
		return fluid == null ? FluidVariant.blank() : fluid;
	}

	/** Units a slot holds (index as in {@link #fluid(int)}), 0 to {@link RefineryRule#SLOT_CAPACITY}. */
	public int amount(int index) {
		return slot(index).amount();
	}

	public int animationStage() {
		return rule.animationStage();
	}

	public float animationSpeed() {
		return rule.animationSpeed();
	}

	private RefineryRule.Slot<FluidVariant> slot(int index) {
		return switch (index) {
			case 0 -> rule.slot1();
			case 1 -> rule.slot2();
			default -> rule.result();
		};
	}

	/** Server ticker: one tick of the rule, then the client gets the changed slots once the sync period passed. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, RefineryBlockEntity refinery) {
		long time = level.getGameTime();
		refinery.rule.tick(time);
		int saved = refinery.savedState();
		if (saved != refinery.savedState) {
			refinery.savedState = saved;
			refinery.setChanged();
		}
		int synced = refinery.syncState();
		if (synced != refinery.syncedState
				&& (refinery.lastSync == Long.MIN_VALUE || time - refinery.lastSync >= SYNC_PERIOD || time < refinery.lastSync)) {
			refinery.syncedState = synced;
			refinery.lastSync = time;
			level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
		}
	}

	/** Client ticker: the animation's own step. */
	public static void clientTick(Level level, BlockPos pos, BlockState state, RefineryBlockEntity refinery) {
		refinery.rule.simpleAnimationIterate();
	}

	/** A digest of what the client is sent. */
	private int syncState() {
		return Objects.hash(rule.slot1().fluid(), rule.slot1().amount(), rule.slot2().fluid(), rule.slot2().amount(),
				rule.result().fluid(), rule.result().amount(), rule.animationSpeed());
	}

	/** A digest of what is saved, to mark the block changed only when it moved. */
	private int savedState() {
		return Objects.hash(syncState(), rule.animationStage(), rule.filter(0), rule.filter(1), rule.store().stored());
	}

	/** Sets or clears ({@code null}) the filter of an input slot (0 or 1); server side. */
	public void setFilter(int index, @Nullable FluidVariant fluid) {
		rule.setFilter(index, fluid);
		setChanged();
	}

	private static int units(long droplets) {
		return (int) Math.min(droplets / DROPLETS_PER_UNIT, Integer.MAX_VALUE);
	}

	/** Fills the input slots through the filters; returns the droplets taken. */
	private long insertUnits(FluidVariant resource, long maxAmount, TransactionContext transaction) {
		StoragePreconditions.notBlankNotNegative(resource, maxAmount);
		int units = units(maxAmount);
		if (units <= 0) {
			return 0;
		}
		int accepted = rule.fill(resource, units, false);
		if (accepted > 0) {
			snapshots.updateSnapshots(transaction);
			rule.fill(resource, accepted, true);
		}
		return accepted * DROPLETS_PER_UNIT;
	}

	/** The face storage: insertion goes to the inputs, extraction and the one view are the result slot. */
	private final class RefineryStorage implements SingleSlotStorage<FluidVariant> {
		@Override
		public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			return insertUnits(resource, maxAmount, transaction);
		}

		@Override
		public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			int units = units(maxAmount);
			if (units <= 0) {
				return 0;
			}
			RefineryRule.Drained<FluidVariant> drained = rule.empty(units, false);
			if (drained.amount() <= 0 || !resource.equals(drained.fluid())) {
				return 0;
			}
			snapshots.updateSnapshots(transaction);
			rule.empty(drained.amount(), true);
			return drained.amount() * DROPLETS_PER_UNIT;
		}

		@Override
		public boolean isResourceBlank() {
			return rule.result().fluid() == null;
		}

		@Override
		public FluidVariant getResource() {
			return fluid(RESULT);
		}

		@Override
		public long getAmount() {
			return rule.result().amount() * DROPLETS_PER_UNIT;
		}

		@Override
		public long getCapacity() {
			return RefineryRule.SLOT_CAPACITY * DROPLETS_PER_UNIT;
		}
	}

	/** The inputs alone, for a click with a filled container: the container is emptied, never filled. */
	private final class FillOnlyStorage implements InsertionOnlyStorage<FluidVariant> {
		@Override
		public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			return insertUnits(resource, maxAmount, transaction);
		}
	}

	/** One slot as a transaction keeps it. */
	private record SlotState(@Nullable FluidVariant fluid, int amount) {
		static SlotState of(RefineryRule.Slot<FluidVariant> slot) {
			return new SlotState(slot.fluid(), slot.amount());
		}

		void restore(RefineryRule.Slot<FluidVariant> slot) {
			slot.set(fluid, amount);
		}
	}

	/** The three slots, for a transaction to roll back to. */
	private final class SlotSnapshots extends SnapshotParticipant<SlotState[]> {
		@Override
		protected SlotState[] createSnapshot() {
			return new SlotState[] {SlotState.of(rule.slot1()), SlotState.of(rule.slot2()), SlotState.of(rule.result())};
		}

		@Override
		protected void readSnapshot(SlotState[] snapshot) {
			snapshot[0].restore(rule.slot1());
			snapshot[1].restore(rule.slot2());
			snapshot[2].restore(rule.result());
		}

		@Override
		protected void onFinalCommit() {
			setChanged();
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		for (int i = 0; i < SLOT_TAGS.length; i++) {
			ValueInput section = input.childOrEmpty(SLOT_TAGS[i]);
			slot(i).set(readFluid(section, FLUID_TAG), section.getIntOr(AMOUNT_TAG, 0));
		}
		for (int i = 0; i < FILTER_TAGS.length; i++) {
			rule.setFilter(i, readFluid(input, FILTER_TAGS[i]));
		}
		// The client's update carries no stage: it keeps the one its own animation step reached.
		int stage = input.getInt(STAGE_TAG).orElse(rule.animationStage());
		rule.setAnimation(input.getFloatOr(SPEED_TAG, 1.0F), stage);
		FactoryMachine.loadMj(input, rule.store());
	}

	private static @Nullable FluidVariant readFluid(ValueInput input, String tag) {
		return input.read(tag, FluidVariant.CODEC).filter(variant -> !variant.isBlank()).orElse(null);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		writeSlots(output);
		for (int i = 0; i < FILTER_TAGS.length; i++) {
			FluidVariant filter = rule.filter(i);
			if (filter != null) {
				output.store(FILTER_TAGS[i], FluidVariant.CODEC, filter);
			}
		}
		output.putFloat(SPEED_TAG, rule.animationSpeed());
		output.putInt(STAGE_TAG, rule.animationStage());
		FactoryMachine.saveMj(output, rule.store());
	}

	private void writeSlots(ValueOutput output) {
		for (int i = 0; i < SLOT_TAGS.length; i++) {
			ValueOutput section = output.child(SLOT_TAGS[i]);
			RefineryRule.Slot<FluidVariant> slot = slot(i);
			if (slot.fluid() != null) {
				section.store(FLUID_TAG, FluidVariant.CODEC, slot.fluid());
			}
			section.putInt(AMOUNT_TAG, slot.amount());
		}
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** The three slots and the animation speed only. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			writeSlots(output);
			output.putFloat(SPEED_TAG, rule.animationSpeed());
			return output.buildResult();
		}
	}
}
