package com.goodoldtimes.forestry;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.FactoryMachine;
import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.forestry.energy.BioGeneratorRule;
import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import com.goodoldtimes.forestry.factory.LiquidContainers;
import com.goodoldtimes.ic2.FilledFuelCanItem;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What every Forestry processing machine shares in the world; a subclass adds its pure rule, its
 * fields and its menu. It holds the MJ store, the slots and up to two tanks (those of the rule),
 * seen from every face alike. Each server tick runs the store first, whose work is {@link #work()}
 * and which loses exactly the activation MJ when that answers true, and then {@link #update()}.
 * <p>
 * Saves the slots in the vanilla container form, the stored MJ, and each tank under the original's
 * names, {@code ResourceTank} and {@code ProductTank}, each with {@code liquidId} (absent while it
 * never held a fluid) and {@code quantity}. The client gets how the tanks look (level and fluid) in
 * the update tag whenever that changes. The slots spill when the block goes; the tanks are lost.
 */
public abstract class FactoryMachineBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	/** Droplets in one unit of a tank (1000 units to the bucket). */
	public static final long DROPLETS_PER_UNIT = FluidConstants.BUCKET / LiquidContainers.UNITS;
	private static final String RESOURCE_TANK_TAG = "ResourceTank";
	private static final String PRODUCT_TANK_TAG = "ProductTank";
	private static final String LIQUID_TAG = "liquidId";
	private static final String QUANTITY_TAG = "quantity";
	private static final String RESOURCE_LOOK_TAG = "resourceLook";
	private static final String PRODUCT_LOOK_TAG = "productLook";
	private static final String LEVEL_TAG = "level";
	private static final String FLUID_TAG = "fluid";

	/** How a tank looks from outside: its level, 0 to 4, and its fluid's id (null while it never held one). */
	public record TankLook(int level, @Nullable String fluid) {
		/** A tank that never held fluid, or no tank. */
		public static final TankLook EMPTY = new TankLook(0, null);

		/** Level 0 is below 5 percent of the tank, 1 below 30, 2 below 60, 3 below 90, 4 the rest. */
		private static TankLook of(@Nullable Tank tank) {
			if (tank == null) {
				return EMPTY;
			}
			int percent = tank.amount() * 100 / tank.capacity();
			return new TankLook(BioGeneratorRule.tankLevel(percent * (BioGeneratorRule.TANK_CAPACITY / 100)), tank.fluid());
		}
	}

	private final MjBuffer mj;
	private final MjReceiver receiver;
	private final int[] slots;
	private NonNullList<ItemStack> items;
	/** The tanks seen from outside; made on first use, once the subclass has its rule. */
	private @Nullable Storage<FluidVariant> fluids;
	/** Client side: the looks of the last sync. */
	private TankLook syncedResource = TankLook.EMPTY;
	private TankLook syncedProduct = TankLook.EMPTY;
	/** Server side: the looks the clients were last sent (null before the first tick). */
	private @Nullable TankLook sentResource;
	private @Nullable TankLook sentProduct;

	/**
	 * @param slotCount how many slots the machine has
	 * @param mj its store, with the machine's own minimum, maximum, activation and capacity
	 */
	protected FactoryMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slotCount, MjBuffer mj) {
		super(type, pos, state);
		this.mj = mj;
		this.receiver = FactoryMachine.receiver(mj, mj::maxReceived);
		this.slots = IntStream.range(0, slotCount).toArray();
		this.items = NonNullList.withSize(slotCount, ItemStack.EMPTY);
	}

	/** Opens a machine type's MJ store, tanks and slots to its neighbours. */
	static void registerLookups(BlockEntityType<? extends FactoryMachineBlockEntity> type) {
		BuildCraftEnergy.MJ.registerForBlockEntity((machine, context) -> machine.mjReceiver(), type);
		FluidStorage.SIDED.registerForBlockEntity(FactoryMachineBlockEntity::fluidStorage, type);
		ItemStorage.SIDED.registerForBlockEntity(ContainerStorage::of, type);
	}

	/** The rule's work step; only a step that answers true uses energy. */
	protected abstract boolean work();

	/** The rule's tick, without energy, after the work step. */
	protected abstract void update();

	/** A digest of the rule's saved fields other than its tanks, to mark the block changed only when they move. */
	protected abstract int workState();

	/** The tank of what the machine uses, or null when it has none. */
	public @Nullable Tank resourceTank() {
		return null;
	}

	/** The tank of what the machine makes, which pipes may drain, or null when it has none. */
	public @Nullable Tank productTank() {
		return null;
	}

	/** Why the machine does nothing, for its screen. */
	public ForestryError error() {
		return ForestryError.OK;
	}

	/**
	 * Fluid offered to the resource tank by a pipe; none is taken unless the machine says so.
	 *
	 * @param doFill false only asks: the tank does not change
	 * @return the units taken
	 */
	protected int fillResource(String fluid, int units, boolean doFill) {
		return 0;
	}

	/** Whether pipes may also drain the resource tank. */
	protected boolean drainsResource() {
		return false;
	}

	/** Server ticker. */
	static void serverTick(Level level, BlockPos pos, BlockState state, FactoryMachineBlockEntity machine) {
		int savedBefore = machine.savedState();
		MjBuffer mj = machine.mj;
		mj.tick(level.getGameTime(), () -> {
			if (machine.work()) {
				mj.use(mj.minActivation(), mj.minActivation(), true);
			}
		});
		machine.update();
		if (machine.savedState() != savedBefore) {
			machine.setChanged();
		}
		// also catches a fill from a pipe between two ticks
		TankLook resource = TankLook.of(machine.resourceTank());
		TankLook product = TankLook.of(machine.productTank());
		if (!resource.equals(machine.sentResource) || !product.equals(machine.sentProduct)) {
			machine.sentResource = resource;
			machine.sentProduct = product;
			level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
		}
	}

	private int savedState() {
		return Objects.hash(mj.stored(), tankState(resourceTank()), tankState(productTank()), workState());
	}

	private static int tankState(@Nullable Tank tank) {
		return tank == null ? 0 : Objects.hash(tank.fluid(), tank.amount());
	}

	/** The MJ store (gametests read and fill it). */
	public MjBuffer mj() {
		return mj;
	}

	/** The store as engines and power pipes see it, the same on every face. */
	public MjReceiver mjReceiver() {
		return receiver;
	}

	/** How the resource tank looks: as it is on the server, as last synced on the client. */
	public TankLook resourceLook() {
		return level != null && level.isClientSide() ? syncedResource : TankLook.of(resourceTank());
	}

	/** How the product tank looks: as it is on the server, as last synced on the client. */
	public TankLook productLook() {
		return level != null && level.isClientSide() ? syncedProduct : TankLook.of(productTank());
	}

	/** The registry id of {@code fluid}'s fluid. */
	private static String fluidId(FluidVariant fluid) {
		return BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString();
	}

	/** The tanks as every face shows them, or null when the machine has none. */
	public @Nullable Storage<FluidVariant> fluidStorage(@Nullable Direction side) {
		if (fluids == null) {
			List<TankStorage> parts = new ArrayList<>();
			Tank resource = resourceTank();
			if (resource != null) {
				parts.add(new TankStorage(resource, true, drainsResource()));
			}
			Tank product = productTank();
			if (product != null) {
				parts.add(new TankStorage(product, false, true));
			}
			if (parts.isEmpty()) {
				return null;
			}
			fluids = new CombinedStorage<>(parts);
		}
		return fluids;
	}

	/** What a tank held, for a transaction to roll back to. */
	private record TankSnapshot(@Nullable String fluid, int amount) {
	}

	/** One tank seen from outside, counted in whole units rounded down. */
	private final class TankStorage extends SnapshotParticipant<TankSnapshot> implements SingleSlotStorage<FluidVariant> {
		private final Tank tank;
		private final boolean fills;
		private final boolean drains;

		TankStorage(Tank tank, boolean fills, boolean drains) {
			this.tank = tank;
			this.fills = fills;
			this.drains = drains;
		}

		@Override
		public boolean supportsInsertion() {
			return fills;
		}

		@Override
		public boolean supportsExtraction() {
			return drains;
		}

		@Override
		public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			int units = (int) Math.min(maxAmount / DROPLETS_PER_UNIT, tank.capacity());
			if (!fills || units <= 0) {
				return 0;
			}
			String id = fluidId(resource);
			int accepted = fillResource(id, units, false);
			if (accepted <= 0) {
				return 0;
			}
			updateSnapshots(transaction);
			return fillResource(id, accepted, true) * DROPLETS_PER_UNIT;
		}

		@Override
		public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			int units = (int) Math.min(maxAmount / DROPLETS_PER_UNIT, tank.amount());
			if (!drains || units <= 0 || !resource.equals(getResource())) {
				return 0;
			}
			updateSnapshots(transaction);
			tank.setAmount(tank.amount() - units);
			return units * DROPLETS_PER_UNIT;
		}

		@Override
		public boolean isResourceBlank() {
			return getResource().isBlank();
		}

		@Override
		public FluidVariant getResource() {
			if (tank.amount() <= 0 || tank.fluid() == null) {
				return FluidVariant.blank();
			}
			return FluidVariant.of(BuiltInRegistries.FLUID.getValue(Identifier.parse(tank.fluid())));
		}

		@Override
		public long getAmount() {
			return tank.amount() * DROPLETS_PER_UNIT;
		}

		@Override
		public long getCapacity() {
			return tank.capacity() * DROPLETS_PER_UNIT;
		}

		@Override
		protected TankSnapshot createSnapshot() {
			return new TankSnapshot(tank.fluid(), tank.amount());
		}

		@Override
		protected void readSnapshot(TankSnapshot snapshot) {
			tank.setFluid(snapshot.fluid());
			tank.setAmount(snapshot.amount());
		}

		@Override
		protected void onFinalCommit() {
			setChanged();
		}
	}

	/**
	 * The id a stack goes by in the rules, or null when it is empty: its item's registry id, except
	 * that a bottle of water goes by {@link LiquidContainers#WATER_BOTTLE}.
	 */
	protected static @Nullable String idOf(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		if (stack.is(Items.POTION) && stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER)) {
			return LiquidContainers.WATER_BOTTLE;
		}
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	/** A stack of what {@link #idOf} calls {@code id}; a filled fuel can comes with the value the bottler gives it. */
	protected static ItemStack stackOf(String id, int count) {
		if (LiquidContainers.WATER_BOTTLE.equals(id)) {
			return PotionContents.createItemStack(Items.POTION, Potions.WATER).copyWithCount(count);
		}
		Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
		return item instanceof FilledFuelCanItem ? FilledFuelCanItem.filled(item, FilledFuelCanItem.CREATIVE_VALUE).copyWithCount(count)
				: new ItemStack(item, count);
	}

	/**
	 * The machine's slots as the rules' hosts ask for them, items by {@link #idOf}. A subclass's host
	 * extends it, implements its rule's interface and adds what only that machine asks.
	 */
	protected class Slots {
		/** The id of the item in the slot, or null when it is empty. */
		public @Nullable String itemAt(int slot) {
			return idOf(getItem(slot));
		}

		/** How many items the slot holds. */
		public int countAt(int slot) {
			return getItem(slot).getCount();
		}

		/** The stack limit of the item in the slot. */
		public int maxAt(int slot) {
			return getItem(slot).getMaxStackSize();
		}

		/** How many of this item one slot holds. */
		public int limitOf(String id) {
			return stackOf(id, 1).getMaxStackSize();
		}

		/** Takes {@code count} items out of the slot. */
		public void remove(int slot, int count) {
			removeItem(slot, count);
		}

		/** Puts all the items in the slot, or none when they do not all fit; answers whether it did. */
		protected boolean put(int slot, String id, int count) {
			ItemStack there = getItem(slot);
			if (there.isEmpty()) {
				if (count > limitOf(id)) {
					return false;
				}
				setItem(slot, stackOf(id, count));
				return true;
			}
			if (!id.equals(idOf(there)) || there.getCount() + count > there.getMaxStackSize()) {
				return false;
			}
			there.grow(count);
			setChanged();
			return true;
		}

		/**
		 * The fluid of {@link LiquidContainers#UNITS} units that a container in the slot can pour, or
		 * null when none can. Read from the stack itself, since an item's liquid may be in its components.
		 */
		public @Nullable String fluidIn(int slot) {
			return container(slot).fluid();
		}

		/** Whether the item is an empty container of some liquid. */
		public boolean isEmptyContainer(String id) {
			return LiquidContainers.isEmpty(id);
		}

		/** Empties a filled container of the slot into the tank, only when all of it fits. */
		public void pour(int slot, Tank tank) {
			String fluid = fluidIn(slot);
			if (fluid != null && tank.fill(fluid, LiquidContainers.UNITS, false) >= LiquidContainers.UNITS) {
				tank.fill(fluid, LiquidContainers.UNITS, true);
				emptyContainer(slot);
			}
		}

		/** A tank took the liquid of a filled container in the slot: leaves what is left of it, or uses it up. */
		public void emptyContainer(int slot) {
			container(slot).empty();
		}

		/** The slot as the engines empty theirs: the table first, then any item that gives exactly one bucket. */
		private ForestryEngineBlockEntity.ContainerSlot container(int slot) {
			return new ForestryEngineBlockEntity.ContainerSlot(FactoryMachineBlockEntity.this, slot);
		}

		/** Fills one empty container of {@code from} with the tank's liquid into {@code to}, if it can. */
		public void bottle(int from, int to, Tank tank) {
			LiquidContainers.Row row = LiquidContainers.byEmpty(itemAt(from), tank.fluid());
			if (row != null && LiquidContainers.bottle(row, tank, itemAt(to), countAt(to), limitOf(row.filled()))) {
				removeItem(from, 1);
				put(to, row.filled(), 1);
			}
		}

		/** A random number from 0 to {@code bound - 1}. */
		public int random(int bound) {
			return Objects.requireNonNull(level).getRandom().nextInt(bound);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(slots.length, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		FactoryMachine.loadMj(input, mj);
		loadTank(input.childOrEmpty(RESOURCE_TANK_TAG), resourceTank());
		loadTank(input.childOrEmpty(PRODUCT_TANK_TAG), productTank());
		// only in the update tag
		syncedResource = loadLook(input.childOrEmpty(RESOURCE_LOOK_TAG));
		syncedProduct = loadLook(input.childOrEmpty(PRODUCT_LOOK_TAG));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		FactoryMachine.saveMj(output, mj);
		saveTank(output, RESOURCE_TANK_TAG, resourceTank());
		saveTank(output, PRODUCT_TANK_TAG, productTank());
	}

	private static void loadTank(ValueInput input, @Nullable Tank tank) {
		if (tank != null) {
			tank.setFluid(input.getString(LIQUID_TAG).orElse(null));
			tank.setAmount(input.getIntOr(QUANTITY_TAG, 0));
		}
	}

	private static void saveTank(ValueOutput output, String name, @Nullable Tank tank) {
		if (tank != null) {
			ValueOutput child = output.child(name);
			if (tank.fluid() != null) {
				child.putString(LIQUID_TAG, tank.fluid());
			}
			child.putInt(QUANTITY_TAG, tank.amount());
		}
	}

	private static TankLook loadLook(ValueInput input) {
		return new TankLook(input.getIntOr(LEVEL_TAG, 0), input.getString(FLUID_TAG).orElse(null));
	}

	private static void saveLook(ValueOutput output, TankLook look) {
		output.putInt(LEVEL_TAG, look.level());
		if (look.fluid() != null) {
			output.putString(FLUID_TAG, look.fluid());
		}
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			saveLook(output.child(RESOURCE_LOOK_TAG), TankLook.of(resourceTank()));
			saveLook(output.child(PRODUCT_LOOK_TAG), TankLook.of(productTank()));
			return output.buildResult();
		}
	}

	/** Every slot from every face; the subclass says which take and give what. */
	@Override
	public int[] getSlotsForFace(Direction side) {
		return slots;
	}

	@Override
	public int getContainerSize() {
		return slots.length;
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	/** {@code container.good-old-times.<id>}, by the id of the block entity type. */
	@Override
	protected Component getDefaultName() {
		return Component.translatable(Objects.requireNonNull(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(getType())).toLanguageKey("container"));
	}
}
