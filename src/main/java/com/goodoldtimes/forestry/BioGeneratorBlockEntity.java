package com.goodoldtimes.forestry;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.forestry.energy.BioGeneratorRule;
import com.goodoldtimes.forestry.energy.BiogasEngineRule;
import com.goodoldtimes.ic2.Ic2Energy;
import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSource;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The bio generator in the world: a source of the EU network that sends on every face and takes on
 * none, fed by its {@link BioGeneratorRule}. Its tank takes biomass and biofuel from any face
 * ({@link #fluidStorage}), insert only; its one slot takes a full container of either fluid, from
 * the player or from automation on any face, and keeps the empty container. Engines may face it:
 * its MJ receiver ({@link #NO_MJ}) takes nothing, so they never stroke.
 * <p>
 * Saves the store as {@code eu}, the tank's fluid id as {@code fuel} (absent while it never held
 * one) and its units as {@code fuelQty}, the half-tick mark as {@code halfTick} and the slot in the
 * vanilla container form. The client gets the tank level ({@code tankLevel}, 0 to 4) in the update
 * tag whenever it changes. The slot spills when the block goes.
 */
public class BioGeneratorBlockEntity extends BaseContainerBlockEntity implements EuSource, WorldlyContainer {
	/** The container slot. */
	public static final int CONTAINER_SLOT = 0;
	private static final int SLOT_COUNT = 1;
	private static final int[] SLOTS = {CONTAINER_SLOT};
	/** Droplets in one unit of the tank (1000 units to the bucket). */
	public static final long DROPLETS_PER_UNIT = FluidConstants.BUCKET / BioGeneratorRule.CONTAINER_UNITS;
	private static final String EU_TAG = "eu";
	private static final String FUEL_TAG = "fuel";
	private static final String FUEL_QTY_TAG = "fuelQty";
	private static final String HALF_TICK_TAG = "halfTick";
	private static final String TANK_LEVEL_TAG = "tankLevel";

	/**
	 * The generator's MJ receiver, the same on every face: it takes nothing and asks for nothing,
	 * so an engine pointed at it finds it but never starts a stroke.
	 */
	public static final MjReceiver NO_MJ = new MjReceiver() {
		@Override
		public int minReceived() {
			return 0;
		}

		@Override
		public int maxReceived() {
			return 0;
		}

		@Override
		public int powerRequest() {
			return 0;
		}

		@Override
		public void receive(float quantity, MjSide from) {
		}
	};

	private final BioGeneratorRule rule;
	private final Tank tank = new Tank();
	private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
	/** Client side: the tank level of the last sync. */
	private int syncedTankLevel;
	/** Server side: the tank level the clients were last sent (-1 before the first tick). */
	private int sentTankLevel = -1;

	public BioGeneratorBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryGenerator.BLOCK_ENTITY, pos, state);
		this.rule = new BioGeneratorRule(new ContainerSlot());
	}

	/** The rule (gametests read and push it). */
	public BioGeneratorRule rule() {
		return rule;
	}

	/**
	 * How full the tank looks, 0 empty, 1 low, 2 medium, 3 high, 4 maximum (below 5, 30, 60 and 90
	 * percent of the tank): the rule's on the server, the last synced one on the client.
	 */
	public int tankLevel() {
		return level != null && level.isClientSide() ? syncedTankLevel : rule.tankLevel();
	}

	@Override
	public boolean emitsTo(EuSide side, EuNode receiver) {
		return true;
	}

	@Override
	public boolean acceptsFrom(EuSide side, EuNode emitter) {
		return false;
	}

	/** The packet the generator declares; its biofuel packets are larger, as in the original. */
	@Override
	public int maxOutput() {
		return BioGeneratorRule.MAX_OUTPUT;
	}

	/** Server ticker: one tick of the rule, its packets sent into the EU network from here. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, BioGeneratorBlockEntity generator) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		int savedBefore = generator.savedState();
		generator.rule.tick(amount -> Ic2Energy.network(serverLevel).emit(Ic2Energy.euPos(pos), amount));
		if (generator.isRemoved()) {
			return;
		}
		if (generator.savedState() != savedBefore) {
			generator.setChanged();
		}
		// also catches a fill from a pipe between two ticks
		if (generator.rule.tankLevel() != generator.sentTankLevel) {
			generator.sentTankLevel = generator.rule.tankLevel();
			level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
		}
	}

	/** A digest of what is saved besides the slot, to mark the block changed only when it moved. */
	private int savedState() {
		return Objects.hash(rule.stored(), rule.halfTick(), rule.tank().fluid(), rule.tank().amount());
	}

	/** The registry id of {@code fluid}'s fluid. */
	private static String fluidId(FluidVariant fluid) {
		return BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString();
	}

	/**
	 * The bucket of biomass or biofuel that the container in {@code storage} gives whole, extracted
	 * in {@code transaction}; null when it gives none.
	 */
	private static @Nullable ResourceAmount<FluidVariant> bucketOf(Storage<FluidVariant> storage, Transaction transaction) {
		ResourceAmount<FluidVariant> content = StorageUtil.findExtractableContent(storage,
				fluid -> BioGeneratorRule.takes(fluidId(fluid)), transaction);
		if (content == null || storage.extract(content.resource(), FluidConstants.BUCKET, transaction) != FluidConstants.BUCKET) {
			return null;
		}
		return content;
	}

	/** Whether {@code stack} is a container holding a whole bucket of biomass or biofuel. */
	static boolean isFuelContainer(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		Storage<FluidVariant> storage = ContainerItemContext.withConstant(stack).find(FluidStorage.ITEM);
		if (storage == null) {
			return false;
		}
		try (Transaction transaction = Transaction.openOuter()) {
			return bucketOf(storage, transaction) != null;
		}
	}

	/**
	 * The rule's view of the slot: the stack in it is asked, through its fluid storage (bound to
	 * the slot, so it leaves the empty container there), for exactly one bucket of biomass or biofuel.
	 */
	private final class ContainerSlot implements BiogasEngineRule.ContainerSlot {
		@Override
		public @Nullable String fluid() {
			ResourceAmount<FluidVariant> content = bucket(false);
			return content == null ? null : fluidId(content.resource());
		}

		@Override
		public void empty() {
			bucket(true);
		}

		/** The bucket the container gives whole, drained when {@code drain}; else null. */
		private @Nullable ResourceAmount<FluidVariant> bucket(boolean drain) {
			if (items.get(CONTAINER_SLOT).isEmpty()) {
				return null;
			}
			ContainerItemContext context = ContainerItemContext.ofSingleSlot(ContainerStorage.of(BioGeneratorBlockEntity.this, null)
					.getSlot(CONTAINER_SLOT));
			Storage<FluidVariant> storage = context.find(FluidStorage.ITEM);
			if (storage == null) {
				return null;
			}
			try (Transaction transaction = Transaction.openOuter()) {
				ResourceAmount<FluidVariant> content = bucketOf(storage, transaction);
				if (content != null && drain) {
					transaction.commit();
				}
				return content;
			}
		}
	}

	/** The fluid storage of every face: the tank, insert only. */
	public Storage<FluidVariant> fluidStorage(@Nullable Direction side) {
		return tank;
	}

	/** What the tank held, for a transaction to roll back to. */
	private record TankSnapshot(@Nullable String fluid, int amount) {
	}

	/** The tank seen from outside: insert only, biomass and biofuel, counted in whole units rounded down. */
	private final class Tank extends SnapshotParticipant<TankSnapshot> implements InsertionOnlyStorage<FluidVariant> {
		@Override
		public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			int units = (int) Math.min(maxAmount / DROPLETS_PER_UNIT, BioGeneratorRule.TANK_CAPACITY);
			if (units <= 0) {
				return 0;
			}
			String id = fluidId(resource);
			int accepted = rule.fill(id, units, false);
			if (accepted > 0) {
				updateSnapshots(transaction);
				rule.fill(id, accepted, true);
			}
			return accepted * DROPLETS_PER_UNIT;
		}

		@Override
		protected TankSnapshot createSnapshot() {
			return new TankSnapshot(rule.tank().fluid(), rule.tank().amount());
		}

		@Override
		protected void readSnapshot(TankSnapshot snapshot) {
			rule.tank().setFluid(snapshot.fluid());
			rule.tank().setAmount(snapshot.amount());
		}

		@Override
		protected void onFinalCommit() {
			setChanged();
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		rule.setStored(input.getIntOr(EU_TAG, 0));
		rule.tank().setFluid(input.getString(FUEL_TAG).orElse(null));
		rule.tank().setAmount(input.getIntOr(FUEL_QTY_TAG, 0));
		rule.setHalfTick(input.getBooleanOr(HALF_TICK_TAG, false));
		// only in the update tag
		syncedTankLevel = input.getIntOr(TANK_LEVEL_TAG, 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(EU_TAG, rule.stored());
		if (rule.tank().fluid() != null) {
			output.putString(FUEL_TAG, rule.tank().fluid());
		}
		output.putInt(FUEL_QTY_TAG, rule.tank().amount());
		output.putBoolean(HALF_TICK_TAG, rule.halfTick());
		ContainerHelper.saveAllItems(output, items);
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return SLOTS;
	}

	/** Only a full container of biomass or biofuel. */
	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return slot == CONTAINER_SLOT && isFuelContainer(stack);
	}

	/** Nothing leaves through automation, the empty container included (as the original). */
	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return false;
	}

	@Override
	public int getContainerSize() {
		return SLOT_COUNT;
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	/** {@code container.good-old-times.bio_generator}. */
	@Override
	protected Component getDefaultName() {
		return Component.translatable("container." + GoodOldTimes.MOD_ID + "." + ForestryGenerator.ID);
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return BioGeneratorMenu.server(containerId, inventory, this);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			output.putInt(TANK_LEVEL_TAG, rule.tankLevel());
			return output.buildResult();
		}
	}
}
