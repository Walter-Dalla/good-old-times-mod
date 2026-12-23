package com.goodoldtimes.forestry;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.MjSides;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.core.FluidContainers;
import com.goodoldtimes.forestry.energy.BiogasEngineRule;
import com.goodoldtimes.forestry.energy.EngineFuels;
import com.goodoldtimes.forestry.energy.ForestryEngineRule;
import com.goodoldtimes.forestry.energy.HeatStage;
import com.goodoldtimes.forestry.energy.PeatEngineRule;
import com.goodoldtimes.forestry.factory.LiquidContainers;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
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
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A Forestry engine in the world: carries the rule of its {@link ForestryEngineKind} and ties it to
 * the level (the redstone signal, the world time, the receiver in front, the slots, the pipes
 * around it). The rule decides; this class only feeds it and saves it.
 * <p>
 * Saves {@code energy}, {@code heat}, {@code progress} and {@code mj} (the store that takes MJ from
 * other engines) for every kind, the slots in the vanilla container form and, for the peat-fired
 * engine, {@code burnTime}, {@code totalBurnTime}, {@code fuelItem} (absent while nothing burnt) and
 * {@code ash}; for the biogas engine, {@code burnTime}, {@code totalBurnTime}, {@code fuel} (the
 * fuel tank's fluid id, absent while it never held one), {@code fuelQty}, {@code heatingQty} and
 * {@code shutdown}. The client gets the heat, the stage, the stroke, the piston speed and the
 * burning look in the update tag when a stroke starts and every {@link #SYNC_PERIOD} ticks; between
 * two, it moves the stroke on by itself.
 * <p>
 * Each slot takes only what the engine uses there ({@link #accepts}), by hand and by automation
 * alike. Automation reaches the slots on every face but the front: the peat-fired engine takes its
 * fuels and gives only ash from the waste slots; the biogas engine takes full containers of its
 * liquids and gives nothing, and its tanks take fluids ({@link #fluidStorage}). The slots spill when
 * the block goes.
 */
public class ForestryEngineBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	/** The peat-fired engine's fuel slot and the biogas engine's container slot. */
	public static final int FUEL_SLOT = 0;
	/** The peat-fired engine's first waste slot. */
	public static final int FIRST_WASTE_SLOT = 1;
	/** The peat-fired engine's slots, all open to automation. */
	private static final int[] PEAT_SLOTS = {0, 1, 2, 3, 4};
	/** The biogas engine's slot, open to automation. */
	private static final int[] BIOGAS_SLOTS = {FUEL_SLOT};
	private static final int[] NO_SLOTS = {};
	/** World ticks between two syncs when no stroke starts. */
	static final int SYNC_PERIOD = 20;
	/** Droplets in one unit of the biogas engine's tanks (1000 units to the bucket). */
	public static final long DROPLETS_PER_UNIT = FluidConstants.BUCKET / EngineFuels.UNITS_PER_CYCLE;
	private static final String ENERGY_TAG = "energy";
	private static final String HEAT_TAG = "heat";
	private static final String PROGRESS_TAG = "progress";
	private static final String MJ_TAG = "mj";
	private static final String BURN_TIME_TAG = "burnTime";
	private static final String TOTAL_BURN_TIME_TAG = "totalBurnTime";
	private static final String FUEL_ITEM_TAG = "fuelItem";
	private static final String ASH_TAG = "ash";
	private static final String FUEL_TAG = "fuel";
	private static final String FUEL_QTY_TAG = "fuelQty";
	private static final String HEATING_QTY_TAG = "heatingQty";
	private static final String SHUTDOWN_TAG = "shutdown";
	private static final String STAGE_TAG = "stage";
	private static final String STROKE_TAG = "strokePart";
	private static final String SPEED_TAG = "pistonSpeed";
	private static final String BURNING_TAG = "burning";

	private final ForestryEngineKind kind;
	private final ForestryEngineRule rule;
	private NonNullList<ItemStack> items;
	/** The biogas engine's tanks as a fluid storage; null for the other kinds. */
	private final @Nullable Tanks tanks;
	/** Client side: what the last sync said. */
	private HeatStage syncedStage = HeatStage.COOL;
	private float syncedSpeed;
	private boolean syncedBurning;

	public ForestryEngineBlockEntity(BlockPos pos, BlockState state) {
		this(ForestryEnergy.ENGINE_BLOCK_ENTITY, pos, state);
	}

	protected ForestryEngineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		this.kind = state.getBlock() instanceof ForestryEngineBlock block ? block.kind() : ForestryEngineKind.PEAT_FIRED;
		this.items = NonNullList.withSize(kind.slots(), ItemStack.EMPTY);
		this.rule = kind.createRule(this);
		rule.setFacing(side(state.getValue(ForestryEngineBlock.FACING)));
		this.tanks = rule instanceof BiogasEngineRule biogas ? new Tanks(biogas) : null;
	}

	public ForestryEngineKind kind() {
		return kind;
	}

	/** The rule of the engine's kind (gametests read and push it). */
	public ForestryEngineRule rule() {
		return rule;
	}

	private boolean client() {
		return level != null && level.isClientSide();
	}

	/** How hot the engine looks: the rule's on the server, the last synced one on the client. */
	public HeatStage stage() {
		return client() ? syncedStage : rule.stage();
	}

	/** Where the piston is in its stroke, 0 to 1. */
	public float progress() {
		return rule.progress();
	}

	/** The piston speed: the rule's on the server, the last synced one on the client. */
	public float pistonSpeed() {
		return client() ? syncedSpeed : rule.pistonSpeed();
	}

	/** Whether the engine looks lit: the rule's on the server, the last synced one on the client. */
	public boolean burning() {
		return client() ? syncedBurning : rule.burning();
	}

	/** Server ticker: one tick of the rule with the level's signal, time and receiver in front. */
	@SuppressWarnings("deprecation")
	public static void serverTick(Level level, BlockPos pos, BlockState state, ForestryEngineBlockEntity engine) {
		if (engine.getBlockState() != state) {
			// turned inside its own placement: the chunk handed the block entity the state from before the turn
			engine.setBlockState(state);
		}
		Direction facing = state.getValue(ForestryEngineBlock.FACING);
		MjReceiver front = BuildCraftEnergy.MJ.find(level, pos.relative(facing), null);
		int savedBefore = engine.savedState();
		boolean started = engine.rule.tick(level.hasNeighborSignal(pos), level.getGameTime(), front);
		if (engine.savedState() != savedBefore) {
			engine.setChanged();
		}
		if (started || level.getGameTime() % SYNC_PERIOD == 0) {
			level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
		}
	}

	/** Client ticker: the stroke goes on at the synced speed and stops past the end. */
	public static void clientTick(Level level, BlockPos pos, BlockState state, ForestryEngineBlockEntity engine) {
		ForestryEngineRule rule = engine.rule;
		if (rule.strokePart() != ForestryEngineRule.IDLE) {
			rule.setProgress(rule.progress() + engine.syncedSpeed);
			if (rule.progress() > 1.0F) {
				rule.setStrokePart(ForestryEngineRule.IDLE);
			}
		}
	}

	/** A digest of what is saved besides the slots, to mark the block changed only when it moved. */
	protected int savedState() {
		int state = Objects.hash(rule.energy(), rule.heat(), rule.progress(), rule.buffer().stored());
		if (rule instanceof PeatEngineRule peat) {
			state = Objects.hash(state, peat.burnTime(), peat.totalBurnTime(), peat.fuelItem(), peat.ashProgress());
		} else if (rule instanceof BiogasEngineRule biogas) {
			state = Objects.hash(state, biogas.burnTime(), biogas.totalBurnTime(), biogas.shutdown(), biogas.fuelTank().fluid(),
					biogas.fuelTank().amount(), biogas.heatingTank().amount());
		}
		return state;
	}

	/** The peat-fired rule's view of the slots and of the pipes around the engine. */
	PeatEngineRule.Inventory peatInventory() {
		return new PeatSlots();
	}

	/** The biogas rule's view of the container slot. */
	BiogasEngineRule.ContainerSlot containerSlot() {
		return new ContainerSlot(this, FUEL_SLOT);
	}

	/** The registry id of {@code stack}'s item, or null for an empty stack. */
	private static @Nullable String itemId(ItemStack stack) {
		return stack.isEmpty() ? null : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	/** The registry id of {@code fluid}'s fluid. */
	static String fluidId(FluidVariant fluid) {
		return BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString();
	}

	/**
	 * The fuel slot (0) and the four waste slots (1 to 4): one fuel item taken at a time, ash into
	 * the first waste slot with room, the waste pushed into the item pipes around the engine.
	 */
	private final class PeatSlots implements PeatEngineRule.Inventory {
		@Override
		public @Nullable String fuelItem() {
			return itemId(items.get(FUEL_SLOT));
		}

		@Override
		public void takeFuel() {
			removeItem(FUEL_SLOT, 1);
		}

		@Override
		public boolean hasFreeWasteSlot() {
			return freeWasteSlot() >= 0;
		}

		@Override
		public void offerAsh() {
			int slot = freeWasteSlot();
			if (slot < 0) {
				return;
			}
			ItemStack stack = items.get(slot);
			if (stack.isEmpty()) {
				items.set(slot, new ItemStack(ForestryResources.ASH));
			} else {
				stack.grow(1);
			}
			setChanged();
		}

		/** The first waste slot that is empty or holds ash below a full stack, or -1. */
		private int freeWasteSlot() {
			for (int slot = FIRST_WASTE_SLOT; slot < items.size(); slot++) {
				ItemStack stack = items.get(slot);
				if (stack.isEmpty() || stack.is(ForestryResources.ASH) && stack.getCount() < stack.getMaxStackSize()) {
					return slot;
				}
			}
			return -1;
		}

		/** Each waste stack goes, as far as they take it, into the item pipes beside every face but the front. */
		@Override
		public void dumpStash() {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			Direction front = getBlockState().getValue(ForestryEngineBlock.FACING);
			for (Direction direction : Direction.values()) {
				BlockPos neighbour = worldPosition.relative(direction);
				if (direction == front || !(serverLevel.getBlockState(neighbour).getBlock() instanceof GenericPipeBlock)) {
					continue;
				}
				Storage<ItemVariant> pipe = ItemStorage.SIDED.find(serverLevel, neighbour, direction.getOpposite());
				if (pipe == null) {
					continue;
				}
				for (int slot = FIRST_WASTE_SLOT; slot < items.size(); slot++) {
					ItemStack stack = items.get(slot);
					if (stack.isEmpty()) {
						continue;
					}
					try (Transaction transaction = Transaction.openOuter()) {
						long inserted = pipe.insert(ItemVariant.of(stack), stack.getCount(), transaction);
						transaction.commit();
						stack.shrink((int) inserted);
					}
				}
			}
			setChanged();
		}
	}

	/**
	 * The id of the liquid one item of {@code stack} pours into a Forestry tank, always
	 * {@link EngineFuels#UNITS_PER_CYCLE} units at a time, or null when it pours none. The table
	 * {@link LiquidContainers} speaks first, for the items it lists (there a bottle of water counts as
	 * a bucket); any other item is asked for its own liquid and must give exactly one bucket of it.
	 */
	static @Nullable String pouredFluid(ItemStack stack) {
		LiquidContainers.Row row = LiquidContainers.byFilled(FactoryMachineBlockEntity.idOf(stack));
		if (row != null) {
			return row.fluid();
		}
		FluidContainers.Held held = FluidContainers.held(stack);
		if (held == null || FluidContainers.drained(stack, held.fluid(), FluidConstants.BUCKET) == null) {
			return null;
		}
		return BuiltInRegistries.FLUID.getKey(held.fluid()).toString();
	}

	/**
	 * A slot whose containers pour into a tank ({@link #pouredFluid}), for the biogas engine, the bio
	 * generator and the factory machines. Emptied, a container of the table {@link LiquidContainers}
	 * leaves its empty one when the table says so (bucket, bottle) and is used up otherwise (can,
	 * capsule); any other item leaves what its own fluid storage says, the last of a pile only.
	 */
	record ContainerSlot(Container container, int slot) implements BiogasEngineRule.ContainerSlot {
		/** What the slot holds after one container poured, or null when none can. */
		private @Nullable ItemStack poured() {
			ItemStack stack = container.getItem(slot);
			LiquidContainers.Row row = LiquidContainers.byFilled(FactoryMachineBlockEntity.idOf(stack));
			if (row == null) {
				FluidContainers.Held held = FluidContainers.held(stack);
				return held == null ? null : FluidContainers.poured(stack, held.fluid(), FluidConstants.BUCKET);
			}
			if (row.bucket()) {
				// the original puts one empty container in the place of the whole stack
				return FactoryMachineBlockEntity.stackOf(row.empty(), 1);
			}
			return stack.getCount() == 1 ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - 1);
		}

		@Override
		public @Nullable String fluid() {
			return poured() == null ? null : pouredFluid(container.getItem(slot));
		}

		@Override
		public void empty() {
			ItemStack left = poured();
			if (left != null) {
				container.setItem(slot, left);
			}
		}
	}

	/**
	 * The fluid storage of the face {@code side} (null = no particular face): the biogas engine's
	 * tanks on every face but the one it points to; nothing for the other kinds.
	 */
	public @Nullable Storage<FluidVariant> fluidStorage(@Nullable Direction side) {
		if (tanks == null || front(side)) {
			return null;
		}
		return tanks;
	}

	/** What the biogas engine's tanks held, for a transaction to roll back to. */
	private record TankSnapshot(@Nullable String fuel, int fuelQty, @Nullable String heating, int heatingQty) {
	}

	/**
	 * The biogas engine's two tanks seen from outside: insert only. Its fuels go to the fuel tank,
	 * the heating fluid to the heating tank, each refused by a tank that holds another fluid.
	 * Inserts are counted in whole units, rounded down.
	 */
	private final class Tanks extends SnapshotParticipant<TankSnapshot> implements InsertionOnlyStorage<FluidVariant> {
		private final BiogasEngineRule biogas;

		Tanks(BiogasEngineRule biogas) {
			this.biogas = biogas;
		}

		@Override
		public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			int units = (int) Math.min(maxAmount / DROPLETS_PER_UNIT, BiogasEngineRule.TANK_CAPACITY);
			if (units <= 0) {
				return 0;
			}
			String id = fluidId(resource);
			int accepted = biogas.fill(id, units, false);
			if (accepted > 0) {
				updateSnapshots(transaction);
				biogas.fill(id, accepted, true);
			}
			return accepted * DROPLETS_PER_UNIT;
		}

		@Override
		protected TankSnapshot createSnapshot() {
			return new TankSnapshot(biogas.fuelTank().fluid(), biogas.fuelTank().amount(), biogas.heatingTank().fluid(),
					biogas.heatingTank().amount());
		}

		@Override
		protected void readSnapshot(TankSnapshot snapshot) {
			biogas.fuelTank().setFluid(snapshot.fuel());
			biogas.fuelTank().setAmount(snapshot.fuelQty());
			biogas.heatingTank().setFluid(snapshot.heating());
			biogas.heatingTank().setAmount(snapshot.heatingQty());
		}

		@Override
		protected void onFinalCommit() {
			setChanged();
		}
	}

	/** The facing is a block state property: every change reaches the rule. */
	@Override
	@SuppressWarnings("deprecation")
	public void setBlockState(BlockState state) {
		super.setBlockState(state);
		rule.setFacing(side(state.getValue(ForestryEngineBlock.FACING)));
	}

	static MjSide side(Direction direction) {
		return MjSides.of(direction);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(kind.slots(), ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		rule.setEnergy(input.getIntOr(ENERGY_TAG, 0));
		rule.setHeat(input.getIntOr(HEAT_TAG, 0));
		rule.setProgress(input.getFloatOr(PROGRESS_TAG, 0.0F));
		rule.buffer().setStored(input.getFloatOr(MJ_TAG, 0.0F));
		rule.setFacing(side(getBlockState().getValue(ForestryEngineBlock.FACING)));
		if (rule instanceof PeatEngineRule peat) {
			peat.setBurnTime(input.getIntOr(BURN_TIME_TAG, 0));
			peat.setTotalBurnTime(input.getIntOr(TOTAL_BURN_TIME_TAG, 0));
			peat.setFuelItem(input.getString(FUEL_ITEM_TAG).orElse(null));
			peat.setAshProgress(input.getIntOr(ASH_TAG, 0));
		} else if (rule instanceof BiogasEngineRule biogas) {
			biogas.setBurnTime(input.getIntOr(BURN_TIME_TAG, 0));
			biogas.setTotalBurnTime(input.getIntOr(TOTAL_BURN_TIME_TAG, 0));
			biogas.fuelTank().setFluid(input.getString(FUEL_TAG).orElse(null));
			biogas.fuelTank().setAmount(input.getIntOr(FUEL_QTY_TAG, 0));
			int heating = input.getIntOr(HEATING_QTY_TAG, 0);
			biogas.heatingTank().setFluid(heating > 0 ? EngineFuels.HEATING_FLUID : null);
			biogas.heatingTank().setAmount(heating);
			biogas.setShutdown(input.getBooleanOr(SHUTDOWN_TAG, false));
		}
		// only in the update tag
		rule.setStrokePart(input.getIntOr(STROKE_TAG, ForestryEngineRule.IDLE));
		syncedStage = input.getString(STAGE_TAG).map(ForestryEngineBlockEntity::stageNamed).orElse(HeatStage.COOL);
		syncedSpeed = input.getFloatOr(SPEED_TAG, 0.0F);
		syncedBurning = input.getBooleanOr(BURNING_TAG, false);
	}

	private static HeatStage stageNamed(String name) {
		for (HeatStage stage : HeatStage.values()) {
			if (stage.name().equals(name)) {
				return stage;
			}
		}
		return HeatStage.COOL;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(ENERGY_TAG, rule.energy());
		output.putInt(HEAT_TAG, rule.heat());
		output.putFloat(PROGRESS_TAG, rule.progress());
		output.putFloat(MJ_TAG, rule.buffer().stored());
		ContainerHelper.saveAllItems(output, items);
		if (rule instanceof PeatEngineRule peat) {
			output.putInt(BURN_TIME_TAG, peat.burnTime());
			output.putInt(TOTAL_BURN_TIME_TAG, peat.totalBurnTime());
			if (peat.fuelItem() != null) {
				output.putString(FUEL_ITEM_TAG, peat.fuelItem());
			}
			output.putInt(ASH_TAG, peat.ashProgress());
		} else if (rule instanceof BiogasEngineRule biogas) {
			output.putInt(BURN_TIME_TAG, biogas.burnTime());
			output.putInt(TOTAL_BURN_TIME_TAG, biogas.totalBurnTime());
			if (biogas.fuelTank().fluid() != null) {
				output.putString(FUEL_TAG, biogas.fuelTank().fluid());
			}
			output.putInt(FUEL_QTY_TAG, biogas.fuelTank().amount());
			output.putInt(HEATING_QTY_TAG, biogas.heatingTank().amount());
			output.putBoolean(SHUTDOWN_TAG, biogas.shutdown());
		}
	}

	/** Whether {@code side} is the face the engine points to (null, no particular face, is not). */
	private boolean front(@Nullable Direction side) {
		return side == getBlockState().getValue(ForestryEngineBlock.FACING);
	}

	/**
	 * Whether {@code slot} of an engine of {@code kind} takes {@code stack}: a fuel in the peat-fired
	 * engine's fuel slot, a full container of a liquid the engine uses (fuel or heating) in the biogas
	 * engine's; nothing in a waste slot. Asked by the menus on both sides and by automation.
	 */
	static boolean accepts(ForestryEngineKind kind, int slot, ItemStack stack) {
		if (slot != FUEL_SLOT) {
			return false;
		}
		return switch (kind) {
			case PEAT_FIRED -> EngineFuels.item(itemId(stack)) != null;
			case BIOGAS -> {
				String fluid = pouredFluid(stack);
				yield EngineFuels.isHeating(fluid) || EngineFuels.fluid(fluid) != null;
			}
			default -> false;
		};
	}

	/** Whether {@code slot} of this engine takes {@code stack}. */
	boolean accepts(int slot, ItemStack stack) {
		return accepts(kind, slot, stack);
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return accepts(slot, stack);
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		if (front(side)) {
			return NO_SLOTS;
		}
		return switch (kind) {
			case PEAT_FIRED -> PEAT_SLOTS;
			case BIOGAS -> BIOGAS_SLOTS;
			default -> NO_SLOTS;
		};
	}

	/** What the slot takes by hand, from every face but the front. */
	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return !front(side) && accepts(slot, stack);
	}

	/** Only ash, only from the peat-fired engine's waste slots. */
	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return kind == ForestryEngineKind.PEAT_FIRED && !front(side) && slot >= FIRST_WASTE_SLOT && stack.is(ForestryResources.ASH);
	}

	@Override
	public int getContainerSize() {
		return items.size();
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	/** {@code container.good-old-times.<kind>}. */
	@Override
	protected Component getDefaultName() {
		return Component.translatable("container." + GoodOldTimes.MOD_ID + "." + kind.id());
	}

	@Override
	protected @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return switch (kind) {
			case PEAT_FIRED -> PeatEngineMenu.server(containerId, inventory, this);
			case BIOGAS -> BiogasEngineMenu.server(containerId, inventory, this);
			default -> null;
		};
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			output.putInt(HEAT_TAG, rule.heat());
			output.putString(STAGE_TAG, rule.stage().name());
			output.putFloat(PROGRESS_TAG, rule.progress());
			output.putInt(STROKE_TAG, rule.strokePart());
			output.putFloat(SPEED_TAG, rule.pistonSpeed());
			output.putBoolean(BURNING_TAG, rule.burning());
			return output.buildResult();
		}
	}
}
