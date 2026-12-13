package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSink;
import com.goodoldtimes.ic2.machine.MachineBuffer;
import com.goodoldtimes.ic2.machine.MachineKind;
import com.goodoldtimes.ic2.machine.ProcessCycle;
import com.goodoldtimes.ic2.machine.RecyclerRule;
import com.goodoldtimes.ic2.machine.Upgrades;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * An electric machine of the common cycle ({@link MachineKind}): its energy ({@link MachineBuffer}),
 * its cycle ({@link ProcessCycle}) and seven slots: 0 input, 1 the lower slot (energy items), 2
 * output, 3 to 6 upgrades. A sink of the EU network on every face. Hoppers reach the input through
 * the top, the lower slot through the bottom and the output through the four sides. Saves
 * {@code energy}, {@code progress} and the slots in the vanilla container form.
 */
public class ElectricMachineBlockEntity extends BaseContainerBlockEntity implements EuSink, WorldlyContainer, MachineBlock.Ticking {
	public static final int INPUT_SLOT = 0;
	public static final int LOWER_SLOT = 1;
	public static final int OUTPUT_SLOT = 2;
	public static final int FIRST_UPGRADE_SLOT = 3;
	public static final int UPGRADE_SLOTS = 4;
	public static final int SLOTS = FIRST_UPGRADE_SLOT + UPGRADE_SLOTS;
	private static final String ENERGY_TAG = "energy";
	private static final String PROGRESS_TAG = "progress";
	/** The 1.2.5 rule: the screen stays open while the player is within 8 blocks of the block's centre. */
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;
	private static final int[] TOP = {INPUT_SLOT};
	private static final int[] BOTTOM = {LOWER_SLOT};
	private static final int[] SIDES = {OUTPUT_SLOT};

	private final MachineKind kind;
	private final MachineBuffer buffer;
	private final ProcessCycle cycle;
	private final RecipeManager.@Nullable CachedCheck<SingleRecipeInput, MachineRecipe> recipes;
	private final RecipeManager.@Nullable CachedCheck<SingleRecipeInput, SmeltingRecipe> smelting;
	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
	/** The level the current tick runs in; the cycle's callbacks read it. */
	private @Nullable ServerLevel tickLevel;
	/** Whether an operation reached its end in the current tick. */
	private boolean finished;

	public ElectricMachineBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Machines.ELECTRIC_MACHINE, pos, state);
		this.kind = Ic2Machines.electricKind(state.getBlock());
		this.buffer = kind.buffer(this::explode);
		this.cycle = kind.cycle();
		MachineRecipe.Process process = Ic2Machines.process(kind);
		this.recipes = process == null ? null : RecipeManager.createCheck(process.type());
		this.smelting = kind == MachineKind.ELECTRIC_FURNACE ? RecipeManager.createCheck(RecipeType.SMELTING) : null;
	}

	public MachineKind kind() {
		return kind;
	}

	public MachineBuffer buffer() {
		return buffer;
	}

	public ProcessCycle cycle() {
		return cycle;
	}

	private void explode() {
		if (!isRemoved() && level instanceof ServerLevel serverLevel) {
			Ic2Energy.explodeMachine(serverLevel, worldPosition);
		}
	}

	/** The upgrades in the four upgrade slots, counted by type (a stack counts its size). */
	public Upgrades upgrades() {
		int overclockers = 0;
		int transformers = 0;
		int storages = 0;
		for (int slot = FIRST_UPGRADE_SLOT; slot < SLOTS; slot++) {
			ItemStack stack = items.get(slot);
			if (stack.is(Ic2Materials.OVERCLOCKER_UPGRADE)) {
				overclockers += stack.getCount();
			} else if (stack.is(Ic2Materials.TRANSFORMER_UPGRADE)) {
				transformers += stack.getCount();
			} else if (stack.is(Ic2Materials.ENERGY_STORAGE_UPGRADE)) {
				storages += stack.getCount();
			}
		}
		return new Upgrades(overclockers, transformers, storages);
	}

	@Override
	public boolean emitsTo(EuSide side, EuNode receiver) {
		return false;
	}

	@Override
	public boolean acceptsFrom(EuSide side, EuNode emitter) {
		return true;
	}

	@Override
	public boolean demands() {
		return buffer.demands();
	}

	/** The upgrades are counted again first: a transformer upgrade lets a larger packet in. */
	@Override
	public int inject(EuSide from, int amount) {
		buffer.upgrades(upgrades());
		int before = buffer.energy();
		int rest = buffer.inject(amount);
		if (!isRemoved() && buffer.energy() != before) {
			setChanged();
		}
		return rest;
	}

	@Override
	public void serverTick(ServerLevel level) {
		tickLevel = level;
		int energy = buffer.energy();
		int progress = cycle.progress();
		boolean wasActive = getBlockState().getValue(MachineBlock.ACTIVE);
		finished = false;
		boolean active = cycle.tick(buffer, upgrades(), wasActive, new Work());
		tickLevel = null;
		if (isRemoved()) {
			return;
		}
		operationSounds(level, wasActive, progress, active);
		if (active != wasActive) {
			MachineBlock.setActive(level, worldPosition, active);
		}
		if (buffer.energy() != energy || cycle.progress() != progress) {
			setChanged();
		}
	}

	/**
	 * The operation events of the tick (industrialcraft-2-maquinas.md, § Sons): an end when the
	 * progress reached the operation length; a cut when a working machine with progress stopped
	 * without that end; a start when it works now and was idle, just ended or had no progress.
	 */
	private void operationSounds(ServerLevel level, boolean wasActive, int progressBefore, boolean active) {
		if (finished) {
			Ic2Sounds.operation(level, worldPosition, Ic2Sounds.OPERATION_END);
		} else if (wasActive && progressBefore != 0 && !active) {
			Ic2Sounds.operation(level, worldPosition, Ic2Sounds.OPERATION_INTERRUPT);
		}
		if (active && (finished || !wasActive || progressBefore == 0)) {
			Ic2Sounds.operation(level, worldPosition, Ic2Sounds.OPERATION_START);
		}
	}

	/** Operation events reach the clients and, there, the operation sound. */
	@Override
	public boolean triggerEvent(int id, int value) {
		if (level != null && Ic2Sounds.operationEvent(level, worldPosition, id, value)) {
			return true;
		}
		return super.triggerEvent(id, value);
	}

	/** The world side of the cycle, for one tick. */
	private final class Work implements ProcessCycle.Work {
		@Override
		public boolean canWork() {
			return tickLevel != null && hasWork(tickLevel);
		}

		/**
		 * Redstone dust is taken here and its energy added by the cycle; an electric item or a
		 * single-use battery adds its own energy, at the tier the upgrades give.
		 */
		@Override
		public boolean feed() {
			ItemStack lower = items.get(LOWER_SLOT);
			if (lower.is(Items.REDSTONE)) {
				lower.shrink(1);
				setChanged();
				return true;
			}
			if (drawFromItem(lower, buffer, buffer.upgrades().tier())) {
				setChanged();
			}
			return false;
		}

		@Override
		public void finish() {
			finished = true;
			if (tickLevel == null || !hasWork(tickLevel)) {
				return;
			}
			if (kind == MachineKind.RECYCLER) {
				recycle(tickLevel);
			} else {
				operate(tickLevel);
			}
			setChanged();
		}
	}

	/**
	 * There is an input, it has a result and the output has room for it. The recycler takes any
	 * input while its output is empty or holds scrap below a full stack.
	 */
	private boolean hasWork(ServerLevel level) {
		ItemStack input = items.get(INPUT_SLOT);
		if (input.isEmpty()) {
			return false;
		}
		if (kind == MachineKind.RECYCLER) {
			ItemStack output = items.get(OUTPUT_SLOT);
			return output.isEmpty() || output.is(Ic2Materials.SCRAP) && output.getCount() < output.getMaxStackSize();
		}
		Operation operation = operation(level, input);
		return operation != null && fits(operation.result());
	}

	/** One operation: how many of the input it takes and what it makes. */
	private record Operation(int count, ItemStack result) {
	}

	/**
	 * The machine recipe of the input, or for the electric furnace the game's smelting recipe (one
	 * item in, the recipe's result out, no experience: 1.2.5 furnaces gave none); null when the
	 * input has none.
	 */
	private @Nullable Operation operation(ServerLevel level, ItemStack input) {
		SingleRecipeInput recipeInput = new SingleRecipeInput(input);
		if (recipes != null) {
			RecipeHolder<MachineRecipe> recipe = recipes.getRecipeFor(recipeInput, level).orElse(null);
			return recipe == null ? null : new Operation(recipe.value().count(), recipe.value().assemble(recipeInput));
		}
		if (smelting != null) {
			RecipeHolder<SmeltingRecipe> recipe = smelting.getRecipeFor(recipeInput, level).orElse(null);
			if (recipe == null) {
				return null;
			}
			ItemStack result = recipe.value().assemble(recipeInput);
			return result.isEmpty() ? null : new Operation(1, result);
		}
		return null;
	}

	/** The output slot is empty, or holds the same item with room for {@code result}. */
	private boolean fits(ItemStack result) {
		ItemStack output = items.get(OUTPUT_SLOT);
		return output.isEmpty()
				|| ItemStack.isSameItemSameComponents(output, result) && output.getCount() + result.getCount() <= output.getMaxStackSize();
	}

	/** Consumes the input and adds the result; a crafting remainder as {@link MachineBlock#consume} says. */
	private void operate(ServerLevel level) {
		Operation operation = operation(level, items.get(INPUT_SLOT));
		if (operation == null) {
			return;
		}
		MachineBlock.consume(level, worldPosition, items, INPUT_SLOT, operation.count());
		addToOutput(operation.result());
	}

	/** One input item is eaten; one time in {@link RecyclerRule#CHANCE} a scrap comes out, never for a blacklisted item. */
	private void recycle(ServerLevel level) {
		ItemStack input = items.get(INPUT_SLOT);
		boolean blacklisted = input.is(Ic2Machines.RECYCLER_BLACKLIST);
		input.shrink(1);
		if (RecyclerRule.makesScrap(level.getRandom().nextInt(RecyclerRule.CHANCE), blacklisted)) {
			addToOutput(new ItemStack(Ic2Materials.SCRAP));
		}
	}

	private void addToOutput(ItemStack result) {
		ItemStack output = items.get(OUTPUT_SLOT);
		if (output.isEmpty()) {
			items.set(OUTPUT_SLOT, result);
		} else {
			output.grow(result.getCount());
		}
	}

	/**
	 * Energy from an item in a machine's lower slot, other than redstone dust: a providing electric
	 * item is discharged by up to the room left under the ceiling, as a sink of {@code tier} and
	 * within its transfer limit; a single-use battery adds {@link SingleUseBatteryItem#ENERGY} and is
	 * spent. An electric item that provides nothing gives nothing.
	 *
	 * @return whether energy was added
	 */
	public static boolean drawFromItem(ItemStack lower, MachineBuffer buffer, int tier) {
		if (Ic2Electric.provides(lower)) {
			int gain = Ic2Electric.discharge(lower, buffer.ceiling() - buffer.energy(), tier, false, false);
			buffer.add(gain);
			return gain > 0;
		}
		if (lower.is(Ic2ElectricItems.SINGLE_USE_BATTERY)) {
			buffer.add(SingleUseBatteryItem.ENERGY);
			lower.shrink(1);
			return true;
		}
		return false;
	}

	/**
	 * What a machine's lower slot takes: redstone dust, a single-use battery, or an electric item
	 * that provides energy, of {@code maxTier} at most.
	 */
	public static boolean takesInLowerSlot(ItemStack stack, int maxTier) {
		if (stack.is(Items.REDSTONE) || stack.is(Ic2ElectricItems.SINGLE_USE_BATTERY)) {
			return true;
		}
		return Ic2Electric.provides(stack) && stack.getItem() instanceof ElectricItem item && item.spec().tier() <= maxTier;
	}

	/**
	 * What a slot takes: anything in the input; in the lower slot redstone dust, a single-use
	 * battery or a providing electric item of any tier (the tier counts only when it is
	 * discharged); nothing in the output; the three upgrades in the upgrade slots.
	 */
	public static boolean acceptsInSlot(int slot, ItemStack stack) {
		if (slot == INPUT_SLOT) {
			return true;
		}
		if (slot == LOWER_SLOT) {
			return takesInLowerSlot(stack, Integer.MAX_VALUE);
		}
		if (slot >= FIRST_UPGRADE_SLOT && slot < SLOTS) {
			return isUpgrade(stack);
		}
		return false;
	}

	public static boolean isUpgrade(ItemStack stack) {
		return stack.is(Ic2Materials.OVERCLOCKER_UPGRADE) || stack.is(Ic2Materials.TRANSFORMER_UPGRADE)
				|| stack.is(Ic2Materials.ENERGY_STORAGE_UPGRADE);
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return acceptsInSlot(slot, stack);
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return switch (side) {
			case UP -> TOP.clone();
			case DOWN -> BOTTOM.clone();
			default -> SIDES.clone();
		};
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return true;
	}

	@Override
	public boolean stillValid(Player player) {
		return level != null && level.getBlockEntity(worldPosition) == this
				&& player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= MAX_USE_DISTANCE_SQR;
	}

	@Override
	public int getContainerSize() {
		return SLOTS;
	}

	@Override
	protected Component getDefaultName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return ElectricMachineMenu.server(containerId, inventory, this);
	}

	/** The upgrades are applied before the energy: the saved energy loads whole, even above the ceiling. */
	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		buffer.upgrades(upgrades());
		buffer.setEnergy(input.getIntOr(ENERGY_TAG, 0));
		cycle.setProgress(input.getIntOr(PROGRESS_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(ENERGY_TAG, buffer.energy());
		output.putInt(PROGRESS_TAG, cycle.progress());
	}
}
